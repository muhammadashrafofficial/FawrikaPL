package com.example.fawrikapl.main_activity

import android.app.Application
import android.os.SystemClock
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.fawrikapl.core.data.FixturesRepository
import com.example.fawrikapl.core.data.FplRepository
import com.example.fawrikapl.core.data.UserPrefs
import com.example.fawrikapl.core.data.cacheMyTeamIds
import com.example.fawrikapl.core.model.MatchStatus
import com.example.fawrikapl.core.network.FplNativeNetwork
import com.example.fawrikapl.core.notification.FplNotificationHelper
import com.example.fawrikapl.core.notification.NotificationCoordinator
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import retrofit2.HttpException
import java.io.IOException

/**
 * بيمسك بيانات الشبكة (bootstrap / fixtures / المدير).
 * بيعيش أكتر من الـ Activity، فالـ Rotation مبقاش بيعمل تحميل من الأول.
 */
class MainViewModel(app: Application) : AndroidViewModel(app) {

    private val repository = FplRepository(app)
    private val userPrefs = UserPrefs(app)

    private val _state = MutableStateFlow(MainUiState(savedManagerId = userPrefs.savedManagerId))
    val state: StateFlow<MainUiState> = _state.asStateFlow()

    private val _events = Channel<UiEvent>(Channel.BUFFERED)
    val events: Flow<UiEvent> = _events.receiveAsFlow()

    private var loadJob: Job? = null
    private var lastLiveSync = SystemClock.elapsedRealtime()

    init {
        loadInitialData()
    }

    // ------------------------------------------------------------------
    // Initial load (كاش أولاً ثم الشبكة)
    // ------------------------------------------------------------------
    fun loadInitialData() {
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            _state.update { it.copy(errorMessage = null, isLoading = it.players.isEmpty()) }

            val cached = try {
                repository.getCachedBootstrap()
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                null
            }

            if (cached != null) {
                val (cachedPlayers, cachedTeams, cachedGw) = cached
                _state.update {
                    it.copy(
                        players = cachedPlayers,
                        teamsMap = cachedTeams,
                        currentGw = cachedGw,
                        isLoading = false
                    )
                }

                if (repository.isBootstrapCacheFresh(10)) {
                    val gwId = cachedGw?.id ?: 1
                    loadFixtures(gwId)
                    val storedId = _state.value.savedManagerId
                    if (storedId != null && _state.value.managerInfo == null) {
                        refreshManager(storedId, gwId)
                    }
                    return@launch
                }
            }

            try {
                val (players, teams, gw) = repository.refreshBootstrapFromNetwork()
                _state.update {
                    it.copy(players = players, teamsMap = teams, currentGw = gw, isLoading = false)
                }
                val gwId = gw?.id ?: 1

                loadFixtures(gwId)
                _state.value.savedManagerId?.let { refreshManager(it, gwId) }

                NotificationCoordinator.evaluate(
                    context = getApplication(),
                    players = players,
                    currentGwId = gwId,
                    fetchMissingTeamIds = false
                )

                if (userPrefs.myTeamNotificationsEnabled || userPrefs.watchedPlayerIds.isNotEmpty()) {
                    FplNotificationHelper.schedulePeriodicChecks(getApplication())
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "initial load failed", e)
                _state.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = if (it.players.isEmpty()) {
                            "Connection failed: ${e.localizedMessage ?: e.javaClass.simpleName}\n" +
                                    "Check that you have an internet connection"
                        } else null
                    )
                }
            }
        }
    }

    // ------------------------------------------------------------------
    // Pull to refresh
    // ------------------------------------------------------------------
    fun refreshData() {
        if (_state.value.isRefreshing) return
        viewModelScope.launch {
            _state.update { it.copy(isRefreshing = true) }
            try {
                FixturesRepository.invalidate()
                val (players, teams, gw) = repository.refreshBootstrapFromNetwork()
                _state.update { it.copy(players = players, teamsMap = teams, currentGw = gw) }
                val gwId = gw?.id ?: 1
                loadFixtures(gwId)
                _state.value.savedManagerId?.let { refreshManager(it, gwId) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "refresh failed", e)
                _events.trySend(UiEvent.Toast("تعذر التحديث، تحقق من الاتصال"))
            } finally {
                _state.update { it.copy(isRefreshing = false) }
            }
        }
    }

    // ------------------------------------------------------------------
    // Manager (حساب المستخدم)
    // ------------------------------------------------------------------
    fun loadManager(codeText: String, navigateHomeOnSuccess: Boolean = true) {
        val id = codeText.trim().toIntOrNull()
        if (id == null || id <= 0) {
            _state.update {
                it.copy(managerError = "Please enter a valid team code using English numerals.")
            }
            return
        }
        viewModelScope.launch {
            _state.update { it.copy(isManagerLoading = true, managerError = null) }
            try {
                val gwId = _state.value.currentGw?.id ?: 1
                val (mgr, picks) = FplNativeNetwork.fetchManagerAndPicks(id, gwId)

                userPrefs.savedManagerId = id
                cacheMyTeamIds(getApplication(), id, gwId, picks)
                _state.update {
                    it.copy(
                        savedManagerId = id,
                        managerInfo = mgr,
                        managerPicks = picks,
                        isManagerLoading = false
                    )
                }
                if (navigateHomeOnSuccess) _events.trySend(UiEvent.NavigateHome)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "loadManager failed for $id", e)
                val message = when {
                    e is HttpException && e.code() == 404 -> "No team with this code was found ($id)"
                    e is IOException -> "Connection problem. Check your internet and try again."
                    else -> "Couldn't load this team right now. Try again later."
                }
                _state.update { it.copy(isManagerLoading = false, managerError = message) }
            }
        }
    }

    fun clearSavedManager() {
        userPrefs.savedManagerId = null
        _state.update {
            it.copy(
                savedManagerId = null,
                managerInfo = null,
                managerPicks = emptyList(),
                managerError = null
            )
        }
    }

    // ------------------------------------------------------------------
    // Live polling (والتطبيق ظاهر بس)
    // ------------------------------------------------------------------

    /**
     * بتتنادى من الـ UI جوه repeatOnLifecycle(STARTED): بتشتغل لما الشاشة ظاهرة وتتلغي لما تروح للخلفية.
     * أول دورة بتستنى باقي المدة من آخر تحديث، فالرجوع للتطبيق مش بيضيّع طلب زيادة.
     */
    suspend fun runLivePolling() {
        while (true) {
            val sinceLast = SystemClock.elapsedRealtime() - lastLiveSync
            delay((LIVE_POLL_MS - sinceLast).coerceAtLeast(0L))
            refreshLive()
            lastLiveSync = SystemClock.elapsedRealtime()
        }
    }

    /**
     * تحديث خفيف: حالات الماتشات (من كاش الجولة بـ TTL قصير، فمش كل دورة بتروح للشبكة)،
     * ولو فيه ماتش جاري (أو لسه منتهي من آخر دورة) نجيب نقاط/دقائق اللايف بس بدل bootstrap كامل.
     */
    private suspend fun refreshLive() {
        val snapshot = _state.value
        if (snapshot.isLoading || snapshot.isRefreshing || snapshot.players.isEmpty()) return
        val gwId = snapshot.currentGw?.id ?: return

        val statuses = FplNativeNetwork.fetchTeamMatchStatuses(gwId)
        if (statuses.isEmpty()) return // فشل الطلب: نسيب اللي معانا

        val wasLive = snapshot.teamStatuses.containsValue(MatchStatus.LIVE)
        val isLive = statuses.containsValue(MatchStatus.LIVE)
        _state.update { it.copy(teamStatuses = statuses) }

        if (wasLive || isLive) {
            val updated = repository.overlayLiveStats(snapshot.players, gwId) ?: return
            // لو المستخدم عمل refresh كامل في الأثناء، منكتبش فوق بيانات أحدث
            _state.update { current ->
                if (current.players === snapshot.players) current.copy(players = updated) else current
            }
        }
    }

    // ------------------------------------------------------------------
    // Helpers
    // ------------------------------------------------------------------
    private suspend fun loadFixtures(gwId: Int) {
        val bundle = FplNativeNetwork.fetchFixturesBundle(gwId)
        _state.update {
            it.copy(teamStatuses = bundle.statuses, upcomingFixtures = bundle.upcoming)
        }
        lastLiveSync = SystemClock.elapsedRealtime()
    }

    /** فشل جلب المدير مش لازم يوقف باقي التحميل. */
    private suspend fun refreshManager(managerId: Int, gwId: Int) {
        try {
            val (mgr, picks) = FplNativeNetwork.fetchManagerAndPicks(managerId, gwId)
            _state.update { it.copy(managerInfo = mgr, managerPicks = picks) }
            cacheMyTeamIds(getApplication(), managerId, gwId, picks)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "manager refresh failed", e)
        }
    }

    private companion object {
        const val TAG = "MainViewModel"
        const val LIVE_POLL_MS = 50_000L // أكبر من TTL اللايف (45 ث) عشان كل دورة تلاقي كاش منتهي
    }
}