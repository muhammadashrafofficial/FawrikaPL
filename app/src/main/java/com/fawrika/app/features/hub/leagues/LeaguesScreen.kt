package com.fawrika.app.features.hub.leagues

import androidx.activity.compose.BackHandler
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import com.fawrika.app.core.data.fetchLeagueStandingsByPhase
import com.fawrika.app.core.model.GameweekDto
import com.fawrika.app.core.model.LeagueCategory
import com.fawrika.app.core.model.LeagueSortMode
import com.fawrika.app.core.model.LeagueStandingEntryDto
import com.fawrika.app.core.model.LeagueSummaryDto
import com.fawrika.app.core.model.ManagerDto
import com.fawrika.app.core.model.MatchStatus
import com.fawrika.app.core.model.PlayerDto
import java.util.Calendar
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

data class FplMonthPhase(val phaseId: Int, val nameAr: String)

val fplMonthsList = listOf(
    FplMonthPhase(2, "Aug"),
    FplMonthPhase(3, "Sep "),
    FplMonthPhase(4, "Oct"),
    FplMonthPhase(5, "Nov"),
    FplMonthPhase(6, "Dec"),
    FplMonthPhase(7, "Jan"),
    FplMonthPhase(8, "Feb"),
    FplMonthPhase(9, "Mar"),
    FplMonthPhase(10, "Apr"),
    FplMonthPhase(11, "May ")
)

fun getCurrentDefaultMonthPhase(): FplMonthPhase {
    val currentMonth = Calendar.getInstance().get(Calendar.MONTH)
    val phaseId = when (currentMonth) {
        Calendar.AUGUST -> 2
        Calendar.SEPTEMBER -> 3
        Calendar.OCTOBER -> 4
        Calendar.NOVEMBER -> 5
        Calendar.DECEMBER -> 6
        Calendar.JANUARY -> 7
        Calendar.FEBRUARY -> 8
        Calendar.MARCH -> 9
        Calendar.APRIL -> 10
        Calendar.MAY -> 11
        else -> 2
    }
    return fplMonthsList.find { it.phaseId == phaseId } ?: fplMonthsList.first()
}

@Composable
fun LeaguesScreen(
    managerInfo: ManagerDto?,
    onGoToAccount: () -> Unit,
    onManagerClick: (Int) -> Unit,
    currentGw: GameweekDto? = null,
    players: List<PlayerDto> = emptyList(),
    teamStatuses: Map<Int, MatchStatus> = emptyMap()
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var selectedLeague by remember { mutableStateOf<LeagueSummaryDto?>(null) }
    var rawStandings by remember { mutableStateOf<List<LeagueStandingEntryDto>>(emptyList()) }
    var liveWeeklyStandings by remember { mutableStateOf<List<LeagueStandingEntryDto>>(emptyList()) }
    var isLiveGwCalculated by remember { mutableStateOf(false) }
    var isCalculatingLiveGw by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }

    BackHandler(enabled = selectedLeague != null) {
        selectedLeague = null
        searchQuery = ""
    }

    var isLoadingStandings by remember { mutableStateOf(false) }
    var standingsError by remember { mutableStateOf<String?>(null) }

    var loadJob by remember { mutableStateOf<Job?>(null) }
    var liveGwJob by remember { mutableStateOf<Job?>(null) }

    var standingsComplete by remember { mutableStateOf(true) }
    var hasFailedPages by remember { mutableStateOf(false) }
    var sortMode by remember { mutableStateOf(LeagueSortMode.OVERALL) }
    var selectedMonth by remember { mutableStateOf(getCurrentDefaultMonthPhase()) }

    val activeGwId = remember(currentGw?.id, managerInfo?.currentEvent) {
        (currentGw?.id ?: managerInfo?.currentEvent ?: 0).coerceAtLeast(0)
    }

    fun computeLiveWeekly(entries: List<LeagueStandingEntryDto>, forceRefresh: Boolean) {
        liveGwJob?.cancel()
        if (entries.isEmpty()) {
            liveWeeklyStandings = emptyList()
            isLiveGwCalculated = false
            isCalculatingLiveGw = false
            return
        }
        liveGwJob = scope.launch {
            isCalculatingLiveGw = true
            try {
                val outcome = LeagueLiveGwEngine.calculateLeagueGwStandings(
                    context = context,
                    rawEntries = entries,
                    gwId = activeGwId,
                    players = players,
                    teamStatuses = teamStatuses,
                    forceLiveRefresh = forceRefresh
                )
                liveWeeklyStandings = outcome.entries
                isLiveGwCalculated = outcome.isLiveCalculated
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                isLiveGwCalculated = false
            } finally {
                if (isActive) isCalculatingLiveGw = false
            }
        }
    }

    fun loadLeagueData(
        league: LeagueSummaryDto,
        mode: LeagueSortMode,
        monthPhase: FplMonthPhase,
        forceLiveRefresh: Boolean = false
    ) {
        loadJob?.cancel()
        liveGwJob?.cancel()
        loadJob = scope.launch {
            isLoadingStandings = true
            standingsError = null
            hasFailedPages = false
            try {
                val phaseToFetch = if (mode == LeagueSortMode.MONTHLY) monthPhase.phaseId else 1
                // الدوريات الخاصة تحمّل بالكامل (حتى 5000 فريق)، والعامة العملاقة Top 100
                val maxPages = if (league.category == LeagueCategory.INVITATIONAL) 500 else 2

                val result = fetchLeagueStandingsByPhase(
                    leagueId = league.id,
                    phaseId = phaseToFetch,
                    maxPages = maxPages,
                    onBatchLoaded = { partialList ->
                        if (partialList.isNotEmpty()) {
                            rawStandings = partialList
                            isLoadingStandings = false
                        }
                    }
                )

                if (result.entries.isEmpty() && !result.isComplete) {
                    standingsError = "تعذر تحميل ترتيب الدوري."
                } else {
                    rawStandings = result.entries
                    standingsComplete = result.isComplete
                    hasFailedPages = result.hasFailedPages
                    liveWeeklyStandings = emptyList()
                    isLiveGwCalculated = false

                    if (mode == LeagueSortMode.WEEKLY) {
                        isLoadingStandings = false
                        computeLiveWeekly(result.entries, forceRefresh = forceLiveRefresh)
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                android.util.Log.e("Leagues", "standings failed", e)
                standingsError = "تعذر تحميل ترتيب الدوري (${e.javaClass.simpleName})."
            } finally {
                if (isActive) isLoadingStandings = false
            }
        }
    }

    LaunchedEffect(managerInfo?.id) {
        loadJob?.cancel()
        liveGwJob?.cancel()
        selectedLeague = null
        rawStandings = emptyList()
        liveWeeklyStandings = emptyList()
        isLiveGwCalculated = false
        isCalculatingLiveGw = false
        searchQuery = ""
        standingsError = null
        standingsComplete = true
        isLoadingStandings = false
    }

    val displayedStandings = remember(rawStandings, liveWeeklyStandings, sortMode) {
        if (sortMode == LeagueSortMode.WEEKLY) {
            if (liveWeeklyStandings.isNotEmpty()) {
                liveWeeklyStandings
            } else {
                rawStandings
                    .sortedWith(
                        compareByDescending<LeagueStandingEntryDto> { it.eventPoints }
                            .thenByDescending { it.totalPoints }
                    )
                    .let { sorted ->
                        var previousPoints: Int? = null
                        var rank = 0
                        sorted.mapIndexed { idx, item ->
                            if (previousPoints != item.eventPoints) rank = idx + 1
                            previousPoints = item.eventPoints
                            item.copy(rank = rank)
                        }
                    }
            }
        } else {
            rawStandings
        }
    }

    val filteredStandings = remember(displayedStandings, searchQuery) {
        val query = searchQuery.trim()
        if (query.isEmpty()) {
            displayedStandings
        } else {
            displayedStandings.filter { entry ->
                entry.teamName.contains(query, ignoreCase = true) ||
                    entry.playerName.contains(query, ignoreCase = true)
            }
        }
    }

    if (managerInfo == null) {
        LeaguesNoManagerCard(onGoToAccount = onGoToAccount)
        return
    }

    val currentLeague = selectedLeague
    if (currentLeague != null) {
        LeagueStandingsDetailView(
            currentLeague = currentLeague,
            managerId = managerInfo.id,
            activeGwId = activeGwId,
            rawStandingsCount = rawStandings.size,
            displayedStandings = displayedStandings,
            filteredStandings = filteredStandings,
            sortMode = sortMode,
            selectedMonth = selectedMonth,
            searchQuery = searchQuery,
            isLoadingStandings = isLoadingStandings,
            standingsError = standingsError,
            standingsComplete = standingsComplete,
            hasFailedPages = hasFailedPages,
            isCalculatingLiveGw = isCalculatingLiveGw,
            isLiveGwCalculated = isLiveGwCalculated,
            onBack = {
                selectedLeague = null
                searchQuery = ""
            },
            onRefresh = {
                if (sortMode == LeagueSortMode.WEEKLY && rawStandings.isNotEmpty()) {
                    computeLiveWeekly(rawStandings, forceRefresh = true)
                } else {
                    loadLeagueData(currentLeague, sortMode, selectedMonth, forceLiveRefresh = true)
                }
            },
            onSelectSortMode = { mode ->
                if (sortMode != mode) {
                    val prevMode = sortMode
                    sortMode = mode
                    if (mode == LeagueSortMode.MONTHLY || prevMode == LeagueSortMode.MONTHLY) {
                        loadLeagueData(currentLeague, mode, selectedMonth)
                    } else if (mode == LeagueSortMode.WEEKLY && liveWeeklyStandings.isEmpty() && rawStandings.isNotEmpty()) {
                        computeLiveWeekly(rawStandings, forceRefresh = false)
                    }
                }
            },
            onSelectMonth = { monthItem ->
                selectedMonth = monthItem
                loadLeagueData(currentLeague, LeagueSortMode.MONTHLY, monthItem)
            },
            onSearchQueryChange = { searchQuery = it },
            onRetry = { loadLeagueData(currentLeague, sortMode, selectedMonth) },
            onManagerClick = onManagerClick
        )
    } else {
        LeaguesOverviewList(
            managerInfo = managerInfo,
            onGoToAccount = onGoToAccount,
            onSelectLeague = { league ->
                selectedLeague = league
                searchQuery = ""
                sortMode = LeagueSortMode.OVERALL
                loadLeagueData(league, LeagueSortMode.OVERALL, selectedMonth)
            }
        )
    }
}
