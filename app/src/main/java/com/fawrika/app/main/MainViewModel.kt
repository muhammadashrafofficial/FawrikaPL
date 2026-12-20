package com.fawrika.app.main

import android.app.Application
import android.os.SystemClock
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.fawrika.app.core.data.AppDataStores
import com.fawrika.app.core.data.BootstrapRepository
import com.fawrika.app.core.data.FawrikaLocalDb
import com.fawrika.app.core.data.FixturesRepository
import com.fawrika.app.core.data.FplRepository
import com.fawrika.app.core.data.MainPrefsKeys
import com.fawrika.app.core.data.UserPrefs
import com.fawrika.app.core.data.cacheMyTeamIds
import com.fawrika.app.core.di.AppContainer
import com.fawrika.app.core.diagnostics.AppDiagnostics
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import com.fawrika.app.core.localization.tr
import com.fawrika.app.core.model.MatchStatus
import com.fawrika.app.core.network.FplNativeNetwork
import com.fawrika.app.core.notifications.FplNotificationHelper
import com.fawrika.app.core.notifications.NotificationCoordinator
import java.io.IOException
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import retrofit2.HttpException

class MainViewModel(app: Application) : AndroidViewModel(app) {

    private val repository: BootstrapRepository = if (AppContainer.isInitialized()) AppContainer.bootstrapRepository else FplRepository(app)
    private val userPrefs: UserPrefs = if (AppContainer.isInitialized()) AppContainer.userPrefs else UserPrefs(app)
    private val localDb: FawrikaLocalDb? get() = AppContainer.localDbOrNull()

    val state: StateFlow<MainUiState>
        field = MutableStateFlow(
            MainUiState(
                isPrefsLoaded = userPrefs.isLoaded,
                savedManagerId = userPrefs.savedManagerId
            )
        )

    private val _events = Channel<UiEvent>(Channel.BUFFERED)
    val events: Flow<UiEvent> = _events.receiveAsFlow()

    private var loadJob: Job? = null
    private var managerJob: Job? = null
    private var managerGeneration = 0L
    private var lastLiveSync = SystemClock.elapsedRealtime()
    private var lastDeadlineRefresh = 0L
    private var lastLiveEndedAt = 0L
    private var lastManagerPoll = 0L

    init {
        loadInitialData()
    }

    // ------------------------------------------------------------------
    //               Initial load (كاش أولاً ثم الشبكة)
    // ------------------------------------------------------------------
    fun loadInitialData() {
        if (state.value.isRefreshing) return
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            state.update { it.copy(errorMessage = null, isLoading = it.players.isEmpty()) }

            userPrefs.awaitLoaded()
            val persistedManagerId = userPrefs.savedManagerId
            state.update { current ->
                current.copy(
                    isPrefsLoaded = true,
                    savedManagerId = if (managerGeneration == 0L) persistedManagerId else current.savedManagerId
                )
            }

            val cached = try {
                repository.getCachedBootstrap()
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                null
            }

            if (cached != null) {
                val (cachedPlayers, cachedTeams, cachedGw) = cached
                state.update {
                    it.copy(
                        players = cachedPlayers,
                        teamsMap = cachedTeams,
                        currentGw = cachedGw,
                        isLoading = false
                    )
                }

                val cachedGwId = cachedGw?.id ?: 1
                state.value.savedManagerId?.let { hydrateCachedManager(it, cachedGwId) }

                if (repository.isBootstrapCacheFresh(10)) {
                    loadFixtures(cachedGwId)
                    val storedId = state.value.savedManagerId
                    if (storedId != null) {
                        refreshManager(storedId, cachedGwId)
                    }
                    return@launch
                }
            }

            try {
                val (players, teams, gw) = AppDiagnostics.trace("bootstrap_refresh") {
                    repository.refreshBootstrapFromNetwork()
                }
                withContext(Dispatchers.IO) {
                    localDb?.recordDailyPriceSnapshots(players)
                }
                state.update {
                    it.copy(
                        players = players,
                        teamsMap = teams,
                        currentGw = gw,
                        isLoading = false,
                        managerPicks = if (it.currentGw?.id == gw?.id) it.managerPicks else emptyList(),
                        managerInfo = if (it.currentGw?.id == gw?.id) it.managerInfo else null
                    )
                }
                val gwId = gw?.id ?: 1

                state.value.savedManagerId?.let { hydrateCachedManager(it, gwId) }
                loadFixtures(gwId)
                state.value.savedManagerId?.let { refreshManager(it, gwId) }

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
                state.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = if (it.players.isEmpty()) {
                            tr(
                                getApplication(),
                                "فشل الاتصال: ${e.localizedMessage ?: e.javaClass.simpleName}\nتأكد من اتصالك بالإنترنت",
                                "Connection failed: ${e.localizedMessage ?: e.javaClass.simpleName}\nCheck that you have an internet connection"
                            )
                        } else null
                    )
                }
            }
        }
    }

    // ------------------------------------------------------------------
    //                         Pull to refresh
    // ------------------------------------------------------------------

    fun refreshData() {
        if (state.value.isRefreshing || loadJob?.isActive == true) return
        state.update { it.copy(isRefreshing = true) }
        viewModelScope.launch {
            try {
                FixturesRepository.invalidate()
                val (players, teams, gw) = repository.refreshBootstrapFromNetwork()
                state.update {
                    it.copy(
                        players = players,
                        teamsMap = teams,
                        currentGw = gw,
                        managerPicks = if (it.currentGw?.id == gw?.id) it.managerPicks else emptyList(),
                        managerInfo = if (it.currentGw?.id == gw?.id) it.managerInfo else null
                    )
                }
                val gwId = gw?.id ?: 1
                loadFixtures(gwId)
                state.value.savedManagerId?.let { refreshManager(it, gwId) }

                try {
                    NotificationCoordinator.evaluate(
                        context = getApplication(),
                        players = players,
                        currentGwId = gwId,
                        fetchMissingTeamIds = false
                    )
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    Log.w(TAG, "notification evaluate after refresh failed", e)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "refresh failed", e)
                _events.trySend(UiEvent.Toast(tr(getApplication(), "تعذر التحديث، تحقق من الاتصال", "Refresh failed, check your connection")))
            } finally {
                state.update { it.copy(isRefreshing = false) }
            }
        }
    }

    // ------------------------------------------------------------------
    //                   Manager (حساب المستخدم)
    // ------------------------------------------------------------------

    fun loadManager(codeText: String, navigateHomeOnSuccess: Boolean = true) {
        val id = codeText.trim().toIntOrNull()
        if (id == null || id <= 0) {
            state.update {
                it.copy(
                    managerError = tr(
                        getApplication(),
                        "يرجى إدخال رقم فريق صحيح بالأرقام الإنجليزية.",
                        "Please enter a valid team code using English numerals."
                    )
                )
            }
            return
        }
        managerJob?.cancel()
        val generation = ++managerGeneration
        managerJob = viewModelScope.launch {
            state.update { it.copy(isManagerLoading = true, managerError = null) }
            try {
                var attempts = 0
                while (true) {
                    attempts++
                    val gwId = state.value.currentGw?.id ?: 1
                    val (mgr, picks) = FplNativeNetwork.fetchManagerAndPicks(id, gwId)

                    if (generation != managerGeneration) return@launch
                    if ((state.value.currentGw?.id ?: 1) != gwId) {
                        // الجولة اتغيّرت والطلب لسه جاي: نعيد بالجولة الجديدة بحد أقصى
                        if (attempts >= MAX_MANAGER_LOAD_ATTEMPTS) {
                            state.update { it.copy(isManagerLoading = false) }
                            return@launch
                        }
                        continue
                    }
                    userPrefs.savedManagerId = id
                    lastManagerPoll = SystemClock.elapsedRealtime()
                    cacheMyTeamIds(getApplication(), id, gwId, picks)
                    withContext(Dispatchers.IO) {
                        localDb?.saveManagerSnapshot(id, gwId, mgr, picks)
                    }
                    state.update {
                        it.copy(
                            savedManagerId = id,
                            managerInfo = mgr,
                            managerPicks = picks,
                            isManagerLoading = false
                        )
                    }
                    if (navigateHomeOnSuccess) _events.trySend(UiEvent.NavigateHome)
                    return@launch
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "loadManager failed for $id", e)
                val message = when {
                    e is HttpException && e.code() == 404 -> tr(getApplication(), "لم يتم العثور على فريق بهذا الرقم ($id)", "No team with this code was found ($id)")
                    e is IOException -> tr(getApplication(), "مشكلة في الاتصال. تحقق من الإنترنت وحاول مرة أخرى.", "Connection problem. Check your internet and try again.")
                    else -> tr(getApplication(), "تعذر تحميل هذا الفريق الآن. حاول لاحقاً.", "Couldn't load this team right now. Try again later.")
                }
                state.update { it.copy(isManagerLoading = false, managerError = message) }
            }
        }
    }

    fun clearSavedManager() {
        val oldId = state.value.savedManagerId
        managerGeneration++
        managerJob?.cancel()
        lastManagerPoll = 0L
        userPrefs.savedManagerId = null
        userPrefs.clearManagerCache()
        viewModelScope.launch(Dispatchers.IO) {
            localDb?.clearManagerSnapshots(oldId)
        }
        state.update {
            it.copy(
                savedManagerId = null,
                managerInfo = null,
                managerPicks = emptyList(),
                managerError = null,
                isManagerLoading = false
            )
        }
    }

    // ------------------------------------------------------------------
    //                Live polling (والتطبيق ظاهر بس)
    // ------------------------------------------------------------------

    suspend fun runLivePolling() {
        while (true) {
            val sinceLast = SystemClock.elapsedRealtime() - lastLiveSync
            delay((LIVE_POLL_MS - sinceLast).coerceAtLeast(0L).milliseconds)
            refreshLive()
            lastLiveSync = SystemClock.elapsedRealtime()
        }
    }

    private suspend fun refreshLive() {
        val prefs = AppDataStores.main.awaitLoaded(getApplication())
        val deadline = FplNotificationHelper.parseIsoDeadlineMillis(
            prefs[MainPrefsKeys.NEXT_DEADLINE_ISO].orEmpty()
        )
        val elapsed = SystemClock.elapsedRealtime()
        if (deadline > 0L && deadline <= System.currentTimeMillis() && elapsed - lastDeadlineRefresh >= 60_000L) {
            lastDeadlineRefresh = elapsed
            refreshData()
            return
        }
        val snapshot = state.value
        if (snapshot.isLoading || snapshot.isRefreshing || snapshot.players.isEmpty()) return
        val gwId = snapshot.currentGw?.id ?: return

        val statuses = FplNativeNetwork.fetchTeamMatchStatuses(gwId)
        if (statuses.isEmpty()) return

        val wasLive = snapshot.teamStatuses.containsValue(MatchStatus.LIVE)
        val isLive = statuses.containsValue(MatchStatus.LIVE)
        state.update { it.copy(teamStatuses = statuses) }

        if (wasLive && !isLive) {
            lastLiveEndedAt = elapsed
        }

        if (wasLive || isLive) {
            val updated = repository.overlayLiveStats(snapshot.players, gwId)
            if (updated != null) {
                state.update { current ->
                    if (current.players === snapshot.players && current.currentGw?.id == gwId)
                        current.copy(players = updated) else current
                }
                if (state.value.players === updated) {
                    NotificationCoordinator.evaluate(getApplication(), updated, gwId, false)
                }
            }
        }

        // تحديث صامت لبيانات المدير (الترتيب العام والنقاط) أثناء المباريات ولمدة ساعة بعدها
        val managerId = snapshot.savedManagerId
        val inPostMatchWindow = lastLiveEndedAt > 0L && (elapsed - lastLiveEndedAt) <= POST_MATCH_RANK_WINDOW_MS
        if (managerId != null && (isLive || wasLive || inPostMatchWindow)) {
            val pollInterval = if (isLive || wasLive) LIVE_POLL_MS else POST_MATCH_MANAGER_POLL_MS
            if (elapsed - lastManagerPoll >= pollInterval) {
                lastManagerPoll = elapsed
                refreshManager(managerId, gwId)
            }
        }
    }

    // ------------------------------------------------------------------
    //                            Helpers
    // ------------------------------------------------------------------

    private suspend fun loadFixtures(gwId: Int) {
        val bundle = FplNativeNetwork.fetchFixturesBundle(gwId)
        state.update {
            it.copy(teamStatuses = bundle.statuses, upcomingFixtures = bundle.upcoming)
        }
        lastLiveSync = SystemClock.elapsedRealtime()
    }

    private suspend fun hydrateCachedManager(managerId: Int, gwId: Int) {
        if (state.value.managerInfo != null && state.value.managerPicks.isNotEmpty()) return
        val snapshot = withContext(Dispatchers.IO) {
            localDb?.loadLatestManagerSnapshot(managerId, preferredGw = gwId)
        } ?: return
        if (state.value.savedManagerId != managerId) return
        state.update { current ->
            if (current.managerInfo != null && current.managerPicks.isNotEmpty()) current
            else current.copy(managerInfo = snapshot.manager, managerPicks = snapshot.picks)
        }
    }

    private suspend fun refreshManager(managerId: Int, gwId: Int) {
        val generation = managerGeneration
        try {
            val (mgr, picks) = FplNativeNetwork.fetchManagerAndPicks(managerId, gwId)
            if (generation != managerGeneration || state.value.savedManagerId != managerId ||
                state.value.currentGw?.id != gwId) return
            lastManagerPoll = SystemClock.elapsedRealtime()
            state.update { it.copy(managerInfo = mgr, managerPicks = picks) }
            cacheMyTeamIds(getApplication(), managerId, gwId, picks)
            withContext(Dispatchers.IO) {
                localDb?.saveManagerSnapshot(managerId, gwId, mgr, picks)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            AppDiagnostics.recordNonFatal(TAG, e, "manager refresh failed")
        }
    }

    private companion object {
        const val TAG = "MainViewModel"
        const val LIVE_POLL_MS = 50_000L
        const val POST_MATCH_MANAGER_POLL_MS = 120_000L
        const val POST_MATCH_RANK_WINDOW_MS = 60 * 60_000L
        const val MAX_MANAGER_LOAD_ATTEMPTS = 2
    }
}