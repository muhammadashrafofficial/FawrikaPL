package com.example.fawrikapl.features.home

import android.app.Application
import android.content.Context
import android.util.Log
import androidx.core.content.edit
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.fawrikapl.core.data.FixturesRepository
import com.example.fawrikapl.core.model.FixtureDto
import com.example.fawrikapl.core.model.GameweekDto
import com.example.fawrikapl.core.model.ManagerDto
import com.example.fawrikapl.core.model.MatchStatus
import com.example.fawrikapl.core.model.PickDto
import com.example.fawrikapl.core.model.PlayerDto
import com.example.fawrikapl.core.model.TeamDto
import com.example.fawrikapl.core.model.calculateSquadPoints
import com.example.fawrikapl.core.network.RetrofitClient
import com.example.fawrikapl.core.network.fetchAllSeasonFixtures
import com.example.fawrikapl.core.network.fetchEventLivePoints
import com.example.fawrikapl.core.notifications.FplNotificationHelper
import com.example.fawrikapl.features.home.live.LivePointsEngine
import com.example.fawrikapl.features.home.live.LiveTeamInsights
import com.example.fawrikapl.features.home.live.PlayerLiveBreakdown
import com.example.fawrikapl.features.home.live.PreGwContext
import com.example.fawrikapl.widget.LiveWidgetStorage
import kotlin.coroutines.cancellation.CancellationException
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class HomeUiState(
    val activeMatchCenterGw: Int = 1,
    val matchCenterLivePoints: Map<Int, Int> = emptyMap(),
    val baseGwLivePoints: Map<Int, Int> = emptyMap(),
    val liveBreakdownMap: Map<Int, PlayerLiveBreakdown> = emptyMap(),
    val gwFixtures: List<FixtureDto> = emptyList(),
    val seasonFixtures: List<FixtureDto> = emptyList(),
    val fixturesByGw: Map<Int, Map<Int, String>> = emptyMap(),
    val isLoadingFixtures: Boolean = false,
    val fixturesError: String? = null,
    val preGwContext: PreGwContext = PreGwContext(preGwOverallRank = null, transferHitsCost = 0),
    val liveInsights: LiveTeamInsights? = null,
    val liveCalculatedGwPoints: Int? = null
) {
    val transferHitsCost: Int
        get() = preGwContext.transferHitsCost
}

class HomeViewModel(application: Application) : AndroidViewModel(application) {

    val uiState: StateFlow<HomeUiState>
        field = MutableStateFlow(
            HomeUiState(
                seasonFixtures = FixturesRepository.peekSeason().orEmpty()
            )
        )

    private var latestPlayers: List<PlayerDto> = emptyList()
    private var latestTeamStatuses: Map<Int, MatchStatus> = emptyMap()
    private var latestCurrentGw: GameweekDto? = null
    private var latestManagerInfo: ManagerDto? = null
    private var latestManagerPicks: List<PickDto> = emptyList()

    private var lastSyncedSquadIds: Set<Int> = emptySet()
    private var lastPreGwKey: Pair<Int, Int>? = null
    private var lastPollingKey: PollingKey? = null
    private var lastSavedWidgetSnapshot: Triple<Int, Int, LiveTeamInsights>? = null
    private var hasSyncedSeasonFixturesList: Boolean = false

    private var pollingJob: Job? = null
    private var preGwJob: Job? = null
    private var recalculateJob: Job? = null
    private var seasonFixturesListJob: Job? = null
    private var seasonFixturesMapJob: Job? = null

    private data class PollingKey(
        val baseGwId: Int,
        val matchCenterGwId: Int,
        val hasAnyLiveMatch: Boolean
    )

    init {
        ensureSeasonFixturesListLoaded()
    }

    fun syncInputs(
        players: List<PlayerDto>,
        teamStatuses: Map<Int, MatchStatus>,
        currentGw: GameweekDto?,
        managerInfo: ManagerDto?,
        managerPicks: List<PickDto>
    ) {
        val prevBaseGwId = latestCurrentGw?.id ?: 1
        val newBaseGwId = currentGw?.id ?: 1

        latestPlayers = players
        latestTeamStatuses = teamStatuses
        latestCurrentGw = currentGw
        latestManagerInfo = managerInfo
        latestManagerPicks = managerPicks

        if (prevBaseGwId != newBaseGwId) {
            uiState.update {
                it.copy(
                    activeMatchCenterGw = newBaseGwId,
                    matchCenterLivePoints = emptyMap(),
                    baseGwLivePoints = emptyMap(),
                    liveBreakdownMap = emptyMap(),
                    gwFixtures = FixturesRepository.peekGameweek(newBaseGwId).orEmpty()
                )
            }
        }

        // 1. حفظ آخر تشكيلة في التخزين المحلي للتنبيهات
        val squadIds = managerPicks.map { it.playerId }.toSet()
        if (squadIds.isNotEmpty() && squadIds != lastSyncedSquadIds) {
            lastSyncedSquadIds = squadIds
            getApplication<Application>()
                .getSharedPreferences("fawrika_match_alerts", Context.MODE_PRIVATE)
                .edit {
                    putStringSet("latest_squad_cache", squadIds.map { it.toString() }.toSet())
                }
        }

        // 2. جلب سياق ما قبل الجولة (تكلفة الماينص) مرة واحدة لكل (مدير + جولة)
        val managerId = managerInfo?.id ?: 0
        if (managerId > 0 && newBaseGwId > 0) {
            val preGwKey = managerId to newBaseGwId
            if (preGwKey != lastPreGwKey) {
                lastPreGwKey = preGwKey
                preGwJob?.cancel()
                preGwJob = viewModelScope.launch {
                    val contextData = LivePointsEngine.fetchPreGwContext(
                        managerId = managerId,
                        currentGwId = newBaseGwId
                    )
                    uiState.update { it.copy(preGwContext = contextData) }
                    recalculateInsights()
                }
            }
        } else if (lastPreGwKey != null) {
            lastPreGwKey = null
            preGwJob?.cancel()
            uiState.update {
                it.copy(preGwContext = PreGwContext(preGwOverallRank = null, transferHitsCost = 0))
            }
        }

        // 3. إدارة حلقة التحديث الحي الموحدة
        val hasLive = teamStatuses.values.any { it == MatchStatus.LIVE }
        val matchCenterGw = uiState.value.activeMatchCenterGw
        val newPollingKey = PollingKey(
            baseGwId = newBaseGwId,
            matchCenterGwId = matchCenterGw,
            hasAnyLiveMatch = hasLive
        )
        if (newPollingKey != lastPollingKey) {
            startPolling(newPollingKey)
        }

        recalculateInsights()
    }

    fun onDeadlineReached(reachedGwId: Int) {
        val currentActive = uiState.value.activeMatchCenterGw
        if (reachedGwId >= currentActive) {
            uiState.update { it.copy(activeMatchCenterGw = reachedGwId) }
            val newKey = PollingKey(
                baseGwId = latestCurrentGw?.id ?: 1,
                matchCenterGwId = reachedGwId,
                hasAnyLiveMatch = latestTeamStatuses.values.any { it == MatchStatus.LIVE }
            )
            if (newKey != lastPollingKey) {
                startPolling(newKey)
            }
        }
    }

    fun resolveUpcomingDeadlineIfNeeded(
        gwId: Int,
        deadlineIso: String,
        onResolved: (Int, String) -> Unit
    ) {
        val initialMillis = FplNotificationHelper.parseIsoDeadlineMillis(deadlineIso)
        if (initialMillis !in 1..System.currentTimeMillis()) return

        viewModelScope.launch {
            val cached = FplNotificationHelper.savedNextDeadline(getApplication())
                ?.takeIf {
                    FplNotificationHelper.parseIsoDeadlineMillis(it.second) > System.currentTimeMillis()
                }
            val next = cached ?: fetchNextUpcomingDeadline()
            next?.let { (nextId, nextIso) ->
                onResolved(nextId, nextIso)
            }
        }
    }

    fun ensureSeasonFixturesListLoaded() {
        if (hasSyncedSeasonFixturesList || seasonFixturesListJob?.isActive == true) return
        seasonFixturesListJob = viewModelScope.launch {
            try {
                val list = FixturesRepository.getSeason()
                hasSyncedSeasonFixturesList = true
                uiState.update { it.copy(seasonFixtures = list) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w("HomeViewModel", "Failed to load season fixtures list", e)
            }
        }
    }

    fun ensureSeasonFixturesMapLoaded(teamsMap: Map<Int, TeamDto>, force: Boolean = false) {
        if (teamsMap.isEmpty()) return
        if (!force && (uiState.value.fixturesByGw.isNotEmpty() || seasonFixturesMapJob?.isActive == true)) {
            return
        }
        seasonFixturesMapJob?.cancel()
        seasonFixturesMapJob = viewModelScope.launch {
            uiState.update { it.copy(isLoadingFixtures = true, fixturesError = null) }
            try {
                val map = fetchAllSeasonFixtures(teamsMap)
                uiState.update {
                    it.copy(
                        fixturesByGw = map,
                        isLoadingFixtures = false,
                        fixturesError = null
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w("HomeViewModel", "Failed to load season fixtures map", e)
                uiState.update {
                    it.copy(
                        isLoadingFixtures = false,
                        fixturesError = "تعذر تحميل جدول المباريات القادمة"
                    )
                }
            }
        }
    }

    private fun startPolling(key: PollingKey) {
        lastPollingKey = key
        pollingJob?.cancel()
        pollingJob = viewModelScope.launch {
            if (uiState.value.gwFixtures.isEmpty()) {
                FixturesRepository.peekGameweek(key.baseGwId)?.let { cachedFixtures ->
                    uiState.update { it.copy(gwFixtures = cachedFixtures) }
                    recalculateInsights()
                }
            }

            while (true) {
                try {
                    coroutineScope {
                        val fixturesDeferred = async {
                            try {
                                FixturesRepository.getGameweek(key.baseGwId, force = key.hasAnyLiveMatch)
                            } catch (e: CancellationException) {
                                throw e
                            } catch (e: Exception) {
                                Log.w("HomeViewModel", "Failed to fetch GW${key.baseGwId} fixtures", e)
                                null
                            }
                        }

                        val baseLivePtsDeferred = async {
                            fetchEventLivePoints(key.baseGwId)
                        }

                        val matchCenterLivePtsDeferred = if (key.matchCenterGwId == key.baseGwId) {
                            baseLivePtsDeferred
                        } else {
                            async { fetchEventLivePoints(key.matchCenterGwId) }
                        }

                        val breakdownDeferred = async {
                            LivePointsEngine.fetchEventLiveBreakdown(key.baseGwId)
                        }

                        val freshFixtures = fixturesDeferred.await()
                        val freshBasePts = baseLivePtsDeferred.await()
                        val freshMatchCenterPts = matchCenterLivePtsDeferred.await()
                        val freshBreakdown = breakdownDeferred.await()

                        uiState.update { current ->
                            current.copy(
                                gwFixtures = freshFixtures ?: current.gwFixtures,
                                baseGwLivePoints = freshBasePts.ifEmpty { current.baseGwLivePoints },
                                matchCenterLivePoints = freshMatchCenterPts.ifEmpty { current.matchCenterLivePoints },
                                liveBreakdownMap = freshBreakdown.ifEmpty { current.liveBreakdownMap }
                            )
                        }
                    }
                    recalculateInsights()
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    Log.w("HomeViewModel", "Live polling cycle failed", e)
                }

                if (!key.hasAnyLiveMatch) break
                delay(45_000L.milliseconds)
            }
        }
    }

    private fun recalculateInsights() {
        val players = latestPlayers
        val managerInfo = latestManagerInfo
        val managerPicks = latestManagerPicks
        val teamStatuses = latestTeamStatuses
        val currentGw = latestCurrentGw
        val state = uiState.value

        val bannerPoints: Int? = if (
            managerInfo == null ||
            managerPicks.isEmpty() ||
            state.matchCenterLivePoints.isEmpty()
        ) {
            null
        } else {
            calculateSquadPoints(managerPicks, state.matchCenterLivePoints)
        }

        if (managerInfo == null || managerPicks.isEmpty() || players.isEmpty()) {
            recalculateJob?.cancel()
            uiState.update {
                it.copy(
                    liveInsights = null,
                    liveCalculatedGwPoints = bannerPoints
                )
            }
            return
        }

        recalculateJob?.cancel()
        recalculateJob = viewModelScope.launch {
            val computedInsights = withContext(Dispatchers.Default) {
                LivePointsEngine.calculate(
                    players = players,
                    managerInfo = managerInfo,
                    managerPicks = managerPicks,
                    teamStatuses = teamStatuses,
                    fixtures = state.gwFixtures,
                    currentGw = currentGw,
                    livePointsOverride = state.baseGwLivePoints,
                    preGameweekOverallRank = null,
                    transferHitsCost = state.preGwContext.transferHitsCost,
                    sampledTierEntries = emptyList()
                )
            }

            uiState.update {
                it.copy(
                    liveInsights = computedInsights,
                    liveCalculatedGwPoints = bannerPoints
                )
            }

            val baseGwId = currentGw?.id ?: 1
            if (computedInsights != null) {
                val snapshot = Triple(managerInfo.id, baseGwId, computedInsights)
                if (snapshot != lastSavedWidgetSnapshot) {
                    lastSavedWidgetSnapshot = snapshot
                    val namesById = players.associate { it.id to it.name }
                    LiveWidgetStorage.saveFromApp(
                        context = getApplication(),
                        managerId = managerInfo.id,
                        gwId = baseGwId,
                        insights = computedInsights,
                        picks = managerPicks,
                        playerNamesById = namesById
                    )
                }
            }
        }
    }

    private suspend fun fetchNextUpcomingDeadline(): Pair<Int, String>? {
        return try {
            val bootstrap = RetrofitClient.api.getBootstrap()
            val now = System.currentTimeMillis()
            val nextEvent = bootstrap.events.firstOrNull { ev ->
                FplNotificationHelper.parseIsoDeadlineMillis(ev.deadlineTime) > now
            }
            nextEvent?.let { Pair(it.id, it.deadlineTime) }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e("FplDeadline", "Failed to fetch upcoming deadline", e)
            null
        }
    }
}