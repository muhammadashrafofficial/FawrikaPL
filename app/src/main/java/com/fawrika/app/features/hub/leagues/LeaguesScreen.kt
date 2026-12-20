package com.fawrika.app.features.hub.leagues

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fawrika.app.core.data.fetchLeagueStandingsByPhase
import com.fawrika.app.core.designsystem.FplGreen
import com.fawrika.app.core.designsystem.FplPurple
import com.fawrika.app.core.designsystem.FplSurface
import com.fawrika.app.core.designsystem.FplText
import com.fawrika.app.core.localization.tr
import com.fawrika.app.core.model.CupMatchDto
import com.fawrika.app.core.model.CupSummaryDto
import com.fawrika.app.core.model.GameweekDto
import com.fawrika.app.core.model.LeagueCategory
import com.fawrika.app.core.model.LeagueSortMode
import com.fawrika.app.core.model.LeagueStandingEntryDto
import com.fawrika.app.core.model.LeagueSummaryDto
import com.fawrika.app.core.model.ManagerDto
import com.fawrika.app.core.model.MatchStatus
import com.fawrika.app.core.model.PlayerDto
import com.fawrika.app.core.network.FplNativeNetwork
import java.util.Calendar
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

data class FplMonthPhase(val phaseId: Int, val nameAr: String, val titleAr: String = nameAr)

val fplMonthsList = listOf(
    FplMonthPhase(2, "Aug", "أغسطس"),
    FplMonthPhase(3, "Sep", "سبتمبر"),
    FplMonthPhase(4, "Oct", "أكتوبر"),
    FplMonthPhase(5, "Nov", "نوفمبر"),
    FplMonthPhase(6, "Dec", "ديسمبر"),
    FplMonthPhase(7, "Jan", "يناير"),
    FplMonthPhase(8, "Feb", "فبراير"),
    FplMonthPhase(9, "Mar", "مارس"),
    FplMonthPhase(10, "Apr", "أبريل"),
    FplMonthPhase(11, "May", "مايو")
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
    val pagerState = rememberPagerState(initialPage = 0, pageCount = { 2 })
    var selectedLeague by remember { mutableStateOf<LeagueSummaryDto?>(null) }
    var selectedCup by remember { mutableStateOf<CupSummaryDto?>(null) }
    var cupRoundMatches by remember { mutableStateOf<List<CupMatchDto>>(emptyList()) }
    var isLoadingCupMatches by remember { mutableStateOf(false) }
    var rawStandings by remember { mutableStateOf<List<LeagueStandingEntryDto>>(emptyList()) }
    var liveWeeklyStandings by remember { mutableStateOf<List<LeagueStandingEntryDto>>(emptyList()) }
    var isLiveGwCalculated by remember { mutableStateOf(false) }
    var isCalculatingLiveGw by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }

    BackHandler(enabled = selectedLeague != null || selectedCup != null) {
        if (selectedCup != null) {
            selectedCup = null
            cupRoundMatches = emptyList()
        } else {
            selectedLeague = null
            searchQuery = ""
        }
    }

    var isLoadingStandings by remember { mutableStateOf(false) }
    var standingsError by remember { mutableStateOf<String?>(null) }

    var loadJob by remember { mutableStateOf<Job?>(null) }
    var liveGwJob by remember { mutableStateOf<Job?>(null) }
    var cupJob by remember { mutableStateOf<Job?>(null) }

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
                    standingsError = tr(context, "تعذر تحميل ترتيب الدوري.", "Could not load league standings.")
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
                standingsError = tr(context, "تعذر تحميل ترتيب الدوري (${e.javaClass.simpleName}).", "Could not load league standings (${e.javaClass.simpleName}).")
            } finally {
                if (isActive) isLoadingStandings = false
            }
        }
    }

    fun loadCupMatches(cup: CupSummaryDto) {
        cupJob?.cancel()
        if (cup.cupLeagueId <= 0) {
            cupRoundMatches = emptyList()
            isLoadingCupMatches = false
            return
        }
        cupJob = scope.launch {
            isLoadingCupMatches = true
            try {
                cupRoundMatches = FplNativeNetwork.fetchCupRoundMatches(
                    cupLeagueId = cup.cupLeagueId,
                    event = cup.latestMatch?.event
                )
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                cupRoundMatches = emptyList()
            } finally {
                if (isActive) isLoadingCupMatches = false
            }
        }
    }

    LaunchedEffect(managerInfo?.id) {
        loadJob?.cancel()
        liveGwJob?.cancel()
        cupJob?.cancel()
        selectedLeague = null
        selectedCup = null
        cupRoundMatches = emptyList()
        isLoadingCupMatches = false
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
    val currentCup = selectedCup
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
    } else if (currentCup != null) {
        CupDetailView(
            cup = currentCup,
            managerId = managerInfo.id,
            roundMatches = cupRoundMatches,
            isLoadingRoundMatches = isLoadingCupMatches,
            onBack = {
                cupJob?.cancel()
                selectedCup = null
                cupRoundMatches = emptyList()
            },
            onRefresh = { loadCupMatches(currentCup) },
            onManagerClick = onManagerClick
        )
    } else {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(FplSurface)
                    .border(1.dp, FplText.copy(alpha = 0.08f), RoundedCornerShape(14.dp))
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                val tabs = listOf(
                    tr("الدوريات (${managerInfo.classicLeagues.size})", "Leagues (${managerInfo.classicLeagues.size})"),
                    tr("الكؤوس (${managerInfo.cups.size})", "Cups (${managerInfo.cups.size})")
                )
                tabs.forEachIndexed { index, label ->
                    val isSelected = pagerState.targetPage == index
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (isSelected) FplGreen else Color.Transparent)
                            .clickable {
                                scope.launch { pagerState.animateScrollToPage(index) }
                            }
                            .padding(vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = label,
                            color = if (isSelected) Color.White else FplText.copy(alpha = 0.72f),
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 12.5.sp
                        )
                    }
                }
            }

            HorizontalPager(
                state = pagerState,
                modifier = Modifier.weight(1f),
                beyondViewportPageCount = 0,
                flingBehavior = com.fawrika.app.core.designsystem.rememberSmoothPagerFlingBehavior(pagerState)
            ) { page ->
                when (page) {
                    0 -> LeaguesOverviewList(
                        managerInfo = managerInfo,
                        onGoToAccount = onGoToAccount,
                        onSelectLeague = { league ->
                            selectedLeague = league
                            searchQuery = ""
                            sortMode = LeagueSortMode.OVERALL
                            loadLeagueData(league, LeagueSortMode.OVERALL, selectedMonth)
                        }
                    )
                    else -> CupsOverviewList(
                        managerInfo = managerInfo,
                        onGoToAccount = onGoToAccount,
                        onSelectCup = { cup ->
                            selectedCup = cup
                            cupRoundMatches = emptyList()
                            loadCupMatches(cup)
                        }
                    )
                }
            }
        }
    }
}
