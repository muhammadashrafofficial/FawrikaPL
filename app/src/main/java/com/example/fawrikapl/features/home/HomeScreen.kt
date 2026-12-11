package com.example.fawrikapl.features.home

import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.edit
import com.example.fawrikapl.core.data.FixturesRepository
import com.example.fawrikapl.core.designsystem.bottomBarContentPadding
import com.example.fawrikapl.core.localization.AppLanguage
import com.example.fawrikapl.core.localization.LocalAppLanguage
import com.example.fawrikapl.core.localization.LocalAppStrings
import com.example.fawrikapl.core.model.FixtureDto
import com.example.fawrikapl.core.model.GameweekDto
import com.example.fawrikapl.core.model.ManagerDto
import com.example.fawrikapl.core.model.MatchStatus
import com.example.fawrikapl.core.model.PickDto
import com.example.fawrikapl.core.model.PlayerDto
import com.example.fawrikapl.core.model.SquadDisplayMode
import com.example.fawrikapl.core.model.TeamDto
import com.example.fawrikapl.core.model.calculateSquadPoints
import com.example.fawrikapl.core.model.resolveGwPoints
import com.example.fawrikapl.core.network.RetrofitClient
import com.example.fawrikapl.core.network.fetchAllSeasonFixtures
import com.example.fawrikapl.core.network.fetchEventLivePoints
import com.example.fawrikapl.core.notification.FplNotificationHelper
import com.example.fawrikapl.features.home.analysis.AnalyzeRoute
import com.example.fawrikapl.features.home.home_cards.BenchRowView
import com.example.fawrikapl.features.home.home_cards.CaptainRadarCard
import com.example.fawrikapl.features.home.home_cards.FootballPitchView
import com.example.fawrikapl.features.home.home_cards.LiveMatchCenterCard
import com.example.fawrikapl.features.home.home_cards.buildSquadForMode
import com.example.fawrikapl.features.home.live.LivePointsEngine
import com.example.fawrikapl.features.home.live.LiveRankHeaderCard
import com.example.fawrikapl.features.home.live.PlayerLiveBreakdown
import com.example.fawrikapl.features.home.live.PlayerLiveBreakdownSheet
import com.example.fawrikapl.features.home.live.PreGwContext
import com.example.fawrikapl.features.planner.PlannerDraftStore
import com.example.fawrikapl.features.planner.PlannerScreen
import com.example.fawrikapl.ui.theme.FplCyan
import com.example.fawrikapl.ui.theme.FplDarkBg
import com.example.fawrikapl.ui.theme.FplGradientTop
import com.example.fawrikapl.ui.theme.FplGreen
import com.example.fawrikapl.ui.theme.FplPink
import com.example.fawrikapl.ui.theme.FplPurple
import com.example.fawrikapl.ui.theme.FplSilver
import com.example.fawrikapl.ui.theme.FplSurface
import com.example.fawrikapl.ui.theme.FplText
import com.example.fawrikapl.widget.LiveWidgetStorage
import java.util.Locale
import kotlin.coroutines.cancellation.CancellationException
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun HomeScreen(
    players: List<PlayerDto>,
    teamsMap: Map<Int, TeamDto>,
    teamStatuses: Map<Int, MatchStatus>,
    currentGw: GameweekDto?,
    nextGw: GameweekDto? = null,
    managerInfo: ManagerDto?,
    managerPicks: List<PickDto>,
    activeMode: SquadDisplayMode,
    onSelectMode: (SquadDisplayMode) -> Unit,
    onGoToAccount: () -> Unit,
    onSearchClick: () -> Unit = {},
    showSquadsPage: Boolean,
    onShowSquadsPageChange: (Boolean) -> Unit,
    onPlayerClick: (PlayerDto) -> Unit,
    onHighestManagerClick: (Int) -> Unit = {},
    onUpcomingDeadlineResolved: (Int, String) -> Unit = { _, _ -> },
    bankTenths: Int = 0
) {
    val context = LocalContext.current
    val baseGwId = currentGw?.id ?: 1
    var showTeamAnalysis by remember { mutableStateOf(false) }

    val playersById = remember(players) { players.associateBy { it.id } }
    val playerNamesById = remember(players) { players.associate { it.id to it.name } }
    val currentSquadIds = remember(managerPicks) { managerPicks.map { it.playerId }.toSet() }

    BackHandler(enabled = showTeamAnalysis) {
        showTeamAnalysis = false
    }

    if (showTeamAnalysis && managerInfo != null) {
        AnalyzeRoute(
            managerId = managerInfo.id,
            gameweek = managerInfo.currentEvent,
            onBack = { showTeamAnalysis = false },
            onPlayerClick = { id -> playersById[id]?.let(onPlayerClick) }
        )
        return
    }

    var fixturesByGw by remember { mutableStateOf(emptyMap<Int, Map<Int, String>>()) }
    var isLoadingFixtures by remember { mutableStateOf(false) }
    var fixturesError by remember { mutableStateOf<String?>(null) }
    var fixturesReloadKey by remember { mutableIntStateOf(0) }

    LaunchedEffect(currentSquadIds) {
        if (currentSquadIds.isNotEmpty()) {
            context.getSharedPreferences("fawrika_match_alerts", Context.MODE_PRIVATE)
                .edit {
                    putStringSet(
                        "latest_squad_cache",
                        currentSquadIds.map { it.toString() }.toSet()
                    )
                }
        }
    }

    LaunchedEffect(showSquadsPage, teamsMap, fixturesReloadKey) {
        if (showSquadsPage && teamsMap.isNotEmpty() && fixturesByGw.isEmpty()) {
            isLoadingFixtures = true
            fixturesError = null
            try {
                fixturesByGw = fetchAllSeasonFixtures(teamsMap)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                fixturesError = "تعذر تحميل جدول المباريات القادمة"
            } finally {
                isLoadingFixtures = false
            }
        }
    }

    BackHandler(enabled = showSquadsPage) {
        onShowSquadsPageChange(false)
    }

    if (showSquadsPage) {
        SquadsScreen(
            players = players,
            teamsMap = teamsMap,
            teamStatuses = teamStatuses,
            baseGwId = baseGwId,
            currentGw = currentGw,
            nextGw = nextGw,
            managerInfo = managerInfo,
            managerPicks = managerPicks,
            bankTenths = bankTenths,
            activeMode = activeMode,
            fixturesByGw = fixturesByGw,
            isLoadingFixtures = isLoadingFixtures,
            fixturesError = fixturesError,
            onRetryFixtures = { fixturesReloadKey++ },
            onSelectMode = onSelectMode,
            onPlayerClick = onPlayerClick,
            onGoToAccount = onGoToAccount,
            onAnalyze = { showTeamAnalysis = true },
            onBack = { onShowSquadsPageChange(false) }
        )
        return
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .padding(bottom = bottomBarContentPadding())
    ) {
        HomeTopHeader(
            managerInfo = managerInfo,
            onGoToAccount = onGoToAccount,
            onSearchClick = onSearchClick
        )

        Spacer(modifier = Modifier.height(12.dp))

        val upcomingGw = nextGw ?: currentGw
        val upcomingGwId = upcomingGw?.id ?: baseGwId
        val upcomingDeadlineIso = upcomingGw?.deadlineTime.orEmpty()

        var activeMatchCenterGw by remember(baseGwId) {
            mutableIntStateOf(baseGwId)
        }

        DeadlineCountdownBanner(
            gwId = upcomingGwId,
            deadlineIso = upcomingDeadlineIso,
            onDeadlineResolved = onUpcomingDeadlineResolved,
            onDeadlineReached = { reachedGwId ->
                if (reachedGwId >= activeMatchCenterGw) {
                    activeMatchCenterGw = reachedGwId
                }
            }
        )

        Spacer(modifier = Modifier.height(12.dp))

        var livePointsByPlayerId: Map<Int, Int> by remember(activeMatchCenterGw) {
            mutableStateOf(emptyMap())
        }
        val hasAnyLiveMatch = remember(teamStatuses) {
            teamStatuses.values.any { it == MatchStatus.LIVE }
        }

        LaunchedEffect(activeMatchCenterGw, managerInfo?.id, hasAnyLiveMatch) {
            if (managerInfo != null) {
                while (true) {
                    val freshPoints = fetchEventLivePoints(activeMatchCenterGw)
                    if (freshPoints.isNotEmpty()) {
                        livePointsByPlayerId = freshPoints
                    }
                    if (!hasAnyLiveMatch) break
                    delay(45_000L.milliseconds)
                }
            }
        }

        // جلب سياق ما قبل الجولة مرة واحدة فقط لكل مدير/جولة
        var homePreGwContext by remember(managerInfo?.id, baseGwId) {
            mutableStateOf(PreGwContext(preGwOverallRank = null, transferHitsCost = 0))
        }

        LaunchedEffect(managerInfo?.id, baseGwId) {
            val mId = managerInfo?.id ?: return@LaunchedEffect
            if (mId > 0 && baseGwId > 0) {
                homePreGwContext = LivePointsEngine.fetchPreGwContext(
                    managerId = mId,
                    currentGwId = baseGwId
                )
            }
        }

        // مزامنة بيانات الويدجت مباشرة من الشاشة الرئيسية دون إعادة طلب سياق ما قبل الجولة
        LaunchedEffect(
            managerInfo?.id,
            baseGwId,
            livePointsByPlayerId,
            managerPicks,
            homePreGwContext,
            hasAnyLiveMatch
        ) {
            val mInfo = managerInfo ?: return@LaunchedEffect
            if (managerPicks.isEmpty() || players.isEmpty()) return@LaunchedEffect
            try {
                val homeFixtures = FixturesRepository.getGameweek(baseGwId, force = hasAnyLiveMatch)
                val homeInsights = LivePointsEngine.calculate(
                    players = players,
                    managerInfo = mInfo,
                    managerPicks = managerPicks,
                    teamStatuses = teamStatuses,
                    fixtures = homeFixtures,
                    currentGw = currentGw,
                    livePointsOverride = livePointsByPlayerId,
                    preGameweekOverallRank = homePreGwContext.preGwOverallRank,
                    transferHitsCost = homePreGwContext.transferHitsCost,
                    sampledTierEntries = homePreGwContext.sampledPeerPicks
                )
                if (homeInsights != null) {
                    LiveWidgetStorage.saveFromApp(
                        context = context,
                        managerId = mInfo.id,
                        gwId = baseGwId,
                        insights = homeInsights,
                        picks = managerPicks,
                        playerNamesById = playerNamesById
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
            }
        }

        val liveCalculatedGwPoints: Int? =
            remember(managerPicks, livePointsByPlayerId, managerInfo) {
                if (managerInfo == null || managerPicks.isEmpty() || livePointsByPlayerId.isEmpty()) {
                    null
                } else {
                    calculateSquadPoints(managerPicks, livePointsByPlayerId)
                }
            }

        GameweekBanner(
            gw = currentGw,
            manager = managerInfo,
            liveEventPoints = liveCalculatedGwPoints,
            onYourPointsClick = { onShowSquadsPageChange(true) },
            onHighestClick = onHighestManagerClick
        )

        Spacer(modifier = Modifier.height(14.dp))

        if (teamsMap.isNotEmpty()) {
            LiveMatchCenterCard(
                currentGwId = activeMatchCenterGw,
                players = players,
                teamsMap = teamsMap,
                myTeamPlayerIds = currentSquadIds,
                nextGwId = nextGw?.id,
                onPlayerClick = onPlayerClick
            )
            Spacer(modifier = Modifier.height(14.dp))
        }

        if (players.isNotEmpty()) {
            CaptainRadarCard(
                players = players,
                teamsMap = teamsMap,
                currentGwId = baseGwId,
                targetGwId = nextGw?.id,
                myTeamPlayerIds = currentSquadIds,
                onPlayerClick = onPlayerClick
            )
            Spacer(modifier = Modifier.height(14.dp))
        }
    }
}

@Composable
private fun HomeTopHeader(
    managerInfo: ManagerDto?,
    onGoToAccount: () -> Unit,
    onSearchClick: () -> Unit
) {
    val strings = LocalAppStrings.current

    if (managerInfo != null) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = managerInfo.teamName,
                    color = FplText,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${strings.overallRank}: ${
                        String.format(Locale.US, "%,d", managerInfo.overallRank)
                    }",
                    color = FplGreen,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(modifier = Modifier.width(8.dp))

            IconButton(
                onClick = onSearchClick,
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(FplSurface)
                    .border(1.dp, FplText.copy(alpha = 0.15f), CircleShape)
            ) {
                Icon(
                    imageVector = Icons.Default.Search,
                    contentDescription = "Search Players",
                    tint = FplGreen
                )
            }
        }
    } else {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(16.dp))
                    .background(FplSurface)
                    .padding(14.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = strings.idBadge,
                        color = FplText,
                        fontSize = 13.sp
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Button(
                        onClick = onGoToAccount,
                        colors = ButtonDefaults.buttonColors(containerColor = FplGreen)
                    ) {
                        Text("Add Team ID", color = FplPurple, fontWeight = FontWeight.Bold)
                    }
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            IconButton(
                onClick = onSearchClick,
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(FplSurface)
                    .border(1.dp, FplText.copy(alpha = 0.15f), CircleShape)
            ) {
                Icon(
                    imageVector = Icons.Default.Search,
                    contentDescription = "Search Players",
                    tint = FplGreen
                )
            }
        }
    }
}

private fun modeToPitchPage(mode: SquadDisplayMode): Int = when (mode) {
    SquadDisplayMode.MY_TEAM -> 0
    SquadDisplayMode.TEAM_OF_THE_WEEK -> 2
    SquadDisplayMode.DREAM_TEAM -> 3
}

private fun pitchPageToMode(page: Int): SquadDisplayMode? = when (page) {
    0 -> SquadDisplayMode.MY_TEAM
    2 -> SquadDisplayMode.TEAM_OF_THE_WEEK
    3 -> SquadDisplayMode.DREAM_TEAM
    else -> null
}

@Composable
fun SquadsScreen(
    players: List<PlayerDto>,
    teamsMap: Map<Int, TeamDto>,
    teamStatuses: Map<Int, MatchStatus>,
    baseGwId: Int,
    currentGw: GameweekDto? = null,
    nextGw: GameweekDto? = null,
    managerInfo: ManagerDto?,
    managerPicks: List<PickDto>,
    bankTenths: Int = 0,
    activeMode: SquadDisplayMode,
    fixturesByGw: Map<Int, Map<Int, String>>,
    isLoadingFixtures: Boolean = false,
    fixturesError: String? = null,
    onRetryFixtures: () -> Unit = {},
    onSelectMode: (SquadDisplayMode) -> Unit,
    onPlayerClick: (PlayerDto) -> Unit,
    onGoToAccount: () -> Unit = {},
    onBack: () -> Unit,
    onAnalyze: () -> Unit = {}
) {
    val playerNamesById = remember(players) { players.associate { it.id to it.name } }
    val squadsContext = LocalContext.current

    // 0: My Team | 1: Planner | 2: GW Team | 3: Dream Team
    val pagerState = rememberPagerState(
        initialPage = modeToPitchPage(activeMode),
        pageCount = { 4 }
    )
    val coroutineScope = rememberCoroutineScope()
    var futureGwOffset by remember { mutableIntStateOf(0) }
    var gwFixtures by remember(baseGwId) { mutableStateOf<List<FixtureDto>>(emptyList()) }
    var seasonFixtures by remember { mutableStateOf<List<FixtureDto>>(emptyList()) }

    var preGwContext by remember(managerInfo?.id, baseGwId) {
        mutableStateOf(PreGwContext(preGwOverallRank = null, transferHitsCost = 0))
    }
    var livePointsMap by remember(baseGwId) { mutableStateOf(emptyMap<Int, Int>()) }
    var liveBreakdownMap by remember(baseGwId) { mutableStateOf(emptyMap<Int, PlayerLiveBreakdown>()) }
    var selectedLivePlayer by remember { mutableStateOf<PlayerDto?>(null) }

    val hasLiveMatches = remember(teamStatuses) {
        teamStatuses.values.any { it == MatchStatus.LIVE }
    }

    val nextGwIdForPlanner = nextGw?.id ?: (baseGwId + 1)
    val hasPlannerDraft = remember(managerInfo?.id, nextGwIdForPlanner, pagerState.settledPage) {
        val mId = managerInfo?.id ?: 0
        if (mId > 0 && nextGwIdForPlanner > 0) {
            PlannerDraftStore(squadsContext)
                .load(mId, nextGwIdForPlanner)
                ?.actionsByGw
                ?.any { !it.value.isEmpty } == true
        } else {
            false
        }
    }

    LaunchedEffect(Unit) {
        try {
            seasonFixtures = FixturesRepository.getSeason()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
        }
    }

    LaunchedEffect(managerInfo?.id, baseGwId) {
        val mId = managerInfo?.id
        preGwContext = if (mId != null && mId > 0 && baseGwId > 0) {
            LivePointsEngine.fetchPreGwContext(
                managerId = mId,
                currentGwId = baseGwId
            )
        } else {
            PreGwContext(preGwOverallRank = null, transferHitsCost = 0)
        }
    }

    LaunchedEffect(baseGwId, hasLiveMatches) {
        while (true) {
            try {
                gwFixtures = FixturesRepository.getGameweek(baseGwId, force = hasLiveMatches)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
            }
            val freshPts = fetchEventLivePoints(baseGwId)
            if (freshPts.isNotEmpty()) {
                livePointsMap = freshPts
            }
            val freshBreakdown = LivePointsEngine.fetchEventLiveBreakdown(baseGwId)
            if (freshBreakdown.isNotEmpty()) {
                liveBreakdownMap = freshBreakdown
            }
            if (!hasLiveMatches) break
            delay(45_000L.milliseconds)
        }
    }

    val liveInsights = remember(
        players,
        managerInfo,
        managerPicks,
        teamStatuses,
        gwFixtures,
        currentGw,
        livePointsMap,
        preGwContext
    ) {
        LivePointsEngine.calculate(
            players = players,
            managerInfo = managerInfo,
            managerPicks = managerPicks,
            teamStatuses = teamStatuses,
            fixtures = gwFixtures,
            currentGw = currentGw,
            livePointsOverride = livePointsMap,
            preGameweekOverallRank = preGwContext.preGwOverallRank,
            transferHitsCost = preGwContext.transferHitsCost,
            sampledTierEntries = preGwContext.sampledPeerPicks
        )
    }

    LaunchedEffect(liveInsights, managerInfo?.id, baseGwId) {
        val mInfo = managerInfo
        if (liveInsights != null && mInfo != null) {
            LiveWidgetStorage.saveFromApp(
                context = squadsContext,
                managerId = mInfo.id,
                gwId = baseGwId,
                insights = liveInsights,
                picks = managerPicks,
                playerNamesById = playerNamesById
            )
        }
    }

    LaunchedEffect(pagerState.settledPage) {
        val swipedMode = pitchPageToMode(pagerState.settledPage)
        if (swipedMode != null && swipedMode != activeMode) {
            onSelectMode(swipedMode)
        }
    }

    LaunchedEffect(activeMode) {
        if (!pagerState.isScrollInProgress && pagerState.settledPage != 1) {
            val targetPage = modeToPitchPage(activeMode)
            if (pagerState.settledPage != targetPage) {
                pagerState.animateScrollToPage(targetPage)
            }
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // شريط عنوان الصفحة مع زر الرجوع
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(FplSurface)
                    .border(1.dp, FplText.copy(alpha = 0.15f), CircleShape)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back to Home",
                    tint = FplGreen,
                    modifier = Modifier.size(20.dp)
                )
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = managerInfo?.teamName ?: "Squads Overview",
                    color = FplText,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = if (managerInfo != null) {
                        "GW$baseGwId Points: ${resolveGwPoints(liveInsights?.liveGwPoints, managerInfo.eventPoints)} pts"
                    } else {
                        "Gameweek $baseGwId Lineups"
                    },
                    color = FplGreen,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            if (pagerState.currentPage == 0 && managerInfo != null) {
                TextButton(onClick = onAnalyze, enabled = managerPicks.isNotEmpty()) {
                    Text(
                        text = if (LocalAppLanguage.current == AppLanguage.ARABIC) "تحليل" else "Analyze",
                        color = FplGreen,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp
                    )
                }
            }
        }

        // التبويبات الأربعة: My Team | Planner | GW Team | Dream Team
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(FplSurface)
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            SquadModeTab(
                title = "My Team",
                isSelected = pagerState.currentPage == 0,
                onClick = { coroutineScope.launch { pagerState.animateScrollToPage(0) } },
                modifier = Modifier.weight(1f)
            )
            SquadModeTab(
                title = "Planner",
                isSelected = pagerState.currentPage == 1,
                accentColor = FplCyan,
                showIndicatorDot = hasPlannerDraft,
                onClick = { coroutineScope.launch { pagerState.animateScrollToPage(1) } },
                modifier = Modifier.weight(1f)
            )
            SquadModeTab(
                title = "GW Team",
                isSelected = pagerState.currentPage == 2,
                onClick = { coroutineScope.launch { pagerState.animateScrollToPage(2) } },
                modifier = Modifier.weight(1f)
            )
            SquadModeTab(
                title = "Dream Team",
                isSelected = pagerState.currentPage == 3,
                onClick = { coroutineScope.launch { pagerState.animateScrollToPage(3) } },
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        HorizontalPager(
            state = pagerState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            verticalAlignment = Alignment.Top
        ) { page ->
            if (page == 1) {
                // تاب Planner التفاعلي للجولات القادمة
                PlannerScreen(
                    allPlayers = players,
                    teamsMap = teamsMap,
                    fixtures = seasonFixtures,
                    managerPicks = managerPicks,
                    managerInfo = managerInfo,
                    bankTenths = bankTenths,
                    onPlayerClick = onPlayerClick,
                    onGoToAccount = onGoToAccount
                )
            } else {
                val pageMode = pitchPageToMode(page) ?: SquadDisplayMode.MY_TEAM
                val squad = remember(pageMode, players, managerPicks, teamStatuses, managerInfo?.activeChip) {
                    buildSquadForMode(
                        players = players,
                        managerPicks = managerPicks,
                        mode = pageMode,
                        teamStatuses = teamStatuses,
                        activeChip = if (pageMode == SquadDisplayMode.MY_TEAM) managerInfo?.activeChip else null
                    )
                }
                val effectiveOffset = if (pageMode == SquadDisplayMode.MY_TEAM) futureGwOffset else 0
                val handlePlayerLongClick: ((PlayerDto) -> Unit)? = if (effectiveOffset == 0) {
                    { clickedPlayer -> selectedLivePlayer = clickedPlayer }
                } else {
                    null
                }

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp)
                        .padding(bottom = bottomBarContentPadding())
                ) {
                    if (pageMode == SquadDisplayMode.MY_TEAM) {
                        if (liveInsights != null) {
                            LiveRankHeaderCard(
                                insights = liveInsights,
                                gwId = baseGwId
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                        }

                        FutureGwSelectorBar(
                            baseGwId = baseGwId,
                            futureGwOffset = futureGwOffset,
                            onOffsetChange = { futureGwOffset = it }
                        )

                        if (fixturesError != null) {
                            Spacer(modifier = Modifier.height(10.dp))
                            FixturesErrorBanner(
                                errorMessage = fixturesError,
                                isLoading = isLoadingFixtures,
                                onRetry = onRetryFixtures
                            )
                        }

                        Spacer(modifier = Modifier.height(12.dp))
                    }

                    FootballPitchView(
                        squad = squad,
                        teamsMap = teamsMap,
                        teamStatuses = teamStatuses,
                        viceCaptainId = squad.viceCaptainId,
                        currentGwId = baseGwId,
                        futureGwOffset = effectiveOffset,
                        activeChip = if (pageMode == SquadDisplayMode.MY_TEAM) managerInfo?.activeChip else null,
                        fixturesByGw = fixturesByGw,
                        liveInsights = if (pageMode == SquadDisplayMode.MY_TEAM) liveInsights else null,
                        onPlayerClick = onPlayerClick,
                        onPlayerLongClick = handlePlayerLongClick
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    // عرض دكة البدلاء كاملة أسفل الملعب
                    if (pageMode == SquadDisplayMode.MY_TEAM && squad.bench.isNotEmpty()) {
                        BenchRowView(
                            benchPlayers = squad.bench,
                            teamsMap = teamsMap,
                            teamStatuses = teamStatuses,
                            showGwPoints = squad.showGwPoints,
                            viceCaptainId = squad.viceCaptainId,
                            currentGwId = baseGwId,
                            futureGwOffset = effectiveOffset,
                            fixturesByGw = fixturesByGw,
                            liveInsights = liveInsights,
                            onPlayerClick = onPlayerClick,
                            onPlayerLongClick = handlePlayerLongClick
                        )
                    }
                }
            }
        }
    }

    selectedLivePlayer?.let { player ->
        val teamShort = teamsMap[player.teamId]?.shortName
        val title = if (!teamShort.isNullOrBlank()) "${player.name} ($teamShort)" else player.name
        PlayerLiveBreakdownSheet(
            player = player,
            playerTitle = title,
            badgeInfo = liveInsights?.playerInsights?.get(player.id),
            breakdown = liveBreakdownMap[player.id],
            fixtures = gwFixtures,
            onDismiss = { selectedLivePlayer = null }
        )
    }
}

@Composable
private fun FutureGwSelectorBar(
    baseGwId: Int,
    futureGwOffset: Int,
    onOffsetChange: (Int) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(FplSurface)
            .border(
                width = 1.dp,
                color = if (futureGwOffset > 0) FplCyan.copy(alpha = 0.6f) else FplText.copy(alpha = 0.1f),
                shape = RoundedCornerShape(14.dp)
            )
            .padding(horizontal = 8.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(
            onClick = { if (futureGwOffset > 0) onOffsetChange(futureGwOffset - 1) },
            enabled = futureGwOffset > 0,
            modifier = Modifier.size(36.dp)
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                contentDescription = "Previous GW",
                tint = if (futureGwOffset > 0) FplGreen else FplText.copy(alpha = 0.25f)
            )
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = if (futureGwOffset == 0) {
                    "Gameweek $baseGwId (Current Points)"
                } else {
                    "Gameweek ${baseGwId + futureGwOffset} (Upcoming +$futureGwOffset)"
                },
                color = if (futureGwOffset == 0) FplText else FplSilver,
                fontSize = 13.sp,
                fontWeight = FontWeight.ExtraBold
            )
        }

        IconButton(
            onClick = { if (futureGwOffset < 3) onOffsetChange(futureGwOffset + 1) },
            enabled = futureGwOffset < 3,
            modifier = Modifier.size(36.dp)
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = "Next GW",
                tint = if (futureGwOffset < 3) FplGreen else FplText.copy(alpha = 0.25f)
            )
        }
    }
}

@Composable
private fun FixturesErrorBanner(
    errorMessage: String,
    isLoading: Boolean,
    onRetry: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(FplPink.copy(alpha = 0.15f))
            .border(1.dp, FplPink.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
            .padding(horizontal = 12.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = errorMessage,
            color = FplText,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.weight(1f)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = if (isLoading) "جاري التحميل..." else "إعادة المحاولة",
            color = FplGreen,
            fontSize = 11.sp,
            fontWeight = FontWeight.ExtraBold,
            modifier = Modifier
                .clip(RoundedCornerShape(8.dp))
                .clickable(enabled = !isLoading) { onRetry() }
                .padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}

@Composable
fun DeadlineCountdownBanner(
    gwId: Int,
    deadlineIso: String,
    onDeadlineReached: (Int) -> Unit = {},
    onDeadlineResolved: (Int, String) -> Unit = { _, _ -> }
) {
    val strings = LocalAppStrings.current

    var resolvedGwId by remember(gwId) { mutableIntStateOf(gwId) }
    var resolvedIso by remember(deadlineIso) { mutableStateOf(deadlineIso) }

    val context = LocalContext.current

    LaunchedEffect(deadlineIso) {
        val initialMillis = FplNotificationHelper.parseIsoDeadlineMillis(deadlineIso)
        if (initialMillis in 1..System.currentTimeMillis()) {
            val cached = FplNotificationHelper.savedNextDeadline(context)
                ?.takeIf {
                    FplNotificationHelper.parseIsoDeadlineMillis(it.second) > System.currentTimeMillis()
                }
            val next = cached ?: fetchNextUpcomingDeadline()
            next?.let { (nextId, nextIso) ->
                resolvedGwId = nextId
                resolvedIso = nextIso
                onDeadlineResolved(nextId, nextIso)
            }
        }
    }

    val targetMillis = remember(resolvedIso) {
        FplNotificationHelper.parseIsoDeadlineMillis(resolvedIso)
    }

    var remainingMillis by remember(targetMillis) {
        mutableLongStateOf((targetMillis - System.currentTimeMillis()).coerceAtLeast(0L))
    }

    LaunchedEffect(targetMillis, resolvedGwId) {
        if (targetMillis > 0L) {
            var notified = false
            while (true) {
                val diff = (targetMillis - System.currentTimeMillis()).coerceAtLeast(0L)
                remainingMillis = diff
                if (diff == 0L) {
                    if (!notified) {
                        notified = true
                        onDeadlineReached(resolvedGwId)
                    }
                    break
                }
                val msToNextMinute = 60_000L - (System.currentTimeMillis() % 60_000L)
                delay(minOf(msToNextMinute, diff).coerceAtLeast(1L).milliseconds)
            }
        }
    }

    val totalSeconds = remainingMillis / 1000
    val days = totalSeconds / (24 * 3600)
    val hours = (totalSeconds % (24 * 3600)) / 3600
    val minutes = (totalSeconds % 3600) / 60

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(FplSurface)
            .border(1.dp, FplCyan.copy(alpha = 0.35f), RoundedCornerShape(18.dp))
            .padding(horizontal = 14.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(FplCyan.copy(alpha = 0.15f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Timer,
                    contentDescription = "Deadline",
                    tint = FplCyan,
                    modifier = Modifier.size(18.dp)
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            Column {
                Text(
                    text = "GW$resolvedGwId Deadline",
                    color = FplText,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    text = if (remainingMillis > 0L) "Transfers lock soon" else "Gameweek Locked / Live",
                    color = FplText.copy(alpha = 0.6f),
                    fontSize = 10.sp
                )
            }
        }

        if (remainingMillis > 0L) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                TimeUnitPill(value = String.format(Locale.US, "%02d", days), unit = "Day")
                TimeUnitPill(value = String.format(Locale.US, "%02d", hours), unit = "Hour")
                TimeUnitPill(value = String.format(Locale.US, "%02d", minutes), unit = "Min")
            }
        } else {
            Surface(
                color = FplGreen.copy(alpha = 0.2f),
                shape = RoundedCornerShape(8.dp)
            ) {
                Text(
                    text = strings.liveNowBadge,
                    color = FplGreen,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.ExtraBold,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
        }
    }
}

@Composable
private fun TimeUnitPill(
    value: String,
    unit: String,
    highlight: Boolean = false
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(if (highlight) FplGreen.copy(alpha = 0.2f) else FplDarkBg)
            .padding(horizontal = 7.dp, vertical = 4.dp)
    ) {
        Text(
            text = value,
            color = if (highlight) FplGreen else FplText,
            fontSize = 12.sp,
            fontWeight = FontWeight.ExtraBold
        )
        Text(
            text = unit,
            color = FplText.copy(alpha = 0.5f),
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

private suspend fun fetchNextUpcomingDeadline(): Pair<Int, String>? {
    return try {
        val bootstrap = RetrofitClient.api.getBootstrap()
        val now = System.currentTimeMillis()
        val nextEvent = bootstrap.events.firstOrNull { ev ->
            val deadlineMillis =
                FplNotificationHelper.parseIsoDeadlineMillis(ev.deadlineTime)
            deadlineMillis > now
        }

        nextEvent?.let { Pair(it.id, it.deadlineTime) }
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        android.util.Log.e("FplDeadline", "Failed to fetch upcoming deadline", e)
        null
    }
}

@Composable
fun GameweekBanner(
    gw: GameweekDto?,
    manager: ManagerDto?,
    liveEventPoints: Int? = null,
    onYourPointsClick: () -> Unit = {},
    onHighestClick: (Int) -> Unit = {}
) {
    val gwNumber = gw?.id
    val averageScore = gw?.averageScore ?: 0
    val highestScore = gw?.highestScore ?: 0
    val highestManagerId = gw?.highestScoringEntry
    val baseSavedPoints = manager?.eventPoints ?: 0
    val myPoints = liveEventPoints ?: baseSavedPoints
    val pointsDelta = myPoints - baseSavedPoints
    val diffFromAvg = myPoints - averageScore

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        FplGradientTop,
                        FplSurface,
                        FplSurface
                    )
                )
            )
            .border(
                width = 1.dp,
                color = FplGreen.copy(alpha = 0.35f),
                shape = RoundedCornerShape(24.dp)
            )
            .padding(16.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // 1. الجزء العلوي: نقاط الجولة (قابلة للضغط) + زر فتح الملعب
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .clickable {
                            if (manager != null) {
                                onYourPointsClick()
                            } else if (highestManagerId != null && highestManagerId > 0) {
                                onHighestClick(highestManagerId)
                            } else {
                                onYourPointsClick()
                            }
                        },
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = if (manager != null) {
                                if (gwNumber != null) "GW$gwNumber Points" else "Your Points"
                            } else {
                                "Highest Score"
                            },
                            color = FplText.copy(alpha = 0.78f),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )

                        // شارة الفرق مقارنة بمتوسط الجولة
                        if (manager != null && averageScore > 0) {
                            val isAboveAvg = diffFromAvg >= 0
                            val deltaColor = if (isAboveAvg) FplGreen else FplPink
                            val deltaText =
                                if (isAboveAvg) "+$diffFromAvg vs Avg" else "$diffFromAvg vs Avg"

                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(deltaColor.copy(alpha = 0.16f))
                                    .border(0.7.dp, deltaColor.copy(alpha = 0.6f), CircleShape)
                                    .padding(horizontal = 7.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = deltaText,
                                    color = deltaColor,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.Bottom,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = if (manager != null) "$myPoints" else "$highestScore",
                            color = FplGreen,
                            fontSize = 36.sp,
                            fontWeight = FontWeight.ExtraBold,
                            lineHeight = 42.sp
                        )
                        Text(
                            text = "PTS",
                            color = FplGreen.copy(alpha = 0.75f),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier.padding(bottom = 6.dp)
                        )
                    }
                }

                // زر فتح التشكيلة (View Pitch)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .background(FplGreen)
                        .clickable { onYourPointsClick() }
                        .padding(horizontal = 12.dp, vertical = 9.dp)
                ) {
                    Text(
                        text = "View Pitch",
                        color = FplDarkBg,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Spacer(modifier = Modifier.width(2.dp))
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = null,
                        tint = FplDarkBg,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            // 2. الشريط السفلي للإحصائيات (المتوسط | الأعلى | الإجمالي)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(FplDarkBg.copy(alpha = 0.6f))
                    .border(1.dp, FplText.copy(alpha = 0.08f), RoundedCornerShape(16.dp))
                    .padding(vertical = 10.dp, horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                BannerMiniStat(
                    label = "Average",
                    value = "$averageScore",
                    valueColor = FplText,
                    modifier = Modifier.weight(1f)
                )

                BannerVerticalDivider()

                BannerMiniStat(
                    label = "Highest",
                    value = "$highestScore",
                    valueColor = FplCyan,
                    modifier = Modifier.weight(1f),
                    onClick = if (highestManagerId != null && highestManagerId > 0) {
                        { onHighestClick(highestManagerId) }
                    } else null
                )

                BannerVerticalDivider()

                BannerMiniStat(
                    label = if (manager != null) "Total Pts" else "Status",
                    value = if (manager != null) {
                        String.format(Locale.US, "%,d", manager.overallPoints + pointsDelta)
                    } else {
                        "Live"
                    },
                    valueColor = if (manager != null) FplText else FplGreen,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun BannerMiniStat(
    label: String,
    value: String,
    valueColor: Color,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .then(
                if (onClick != null) Modifier.clickable { onClick() } else Modifier
            )
            .padding(vertical = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            text = label,
            color = FplText.copy(alpha = 0.6f),
            fontSize = 10.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1
        )
        Text(
            text = value,
            color = valueColor,
            fontSize = 16.sp,
            fontWeight = FontWeight.ExtraBold,
            maxLines = 1
        )
    }
}

@Composable
private fun BannerVerticalDivider() {
    Box(
        modifier = Modifier
            .width(1.dp)
            .height(26.dp)
            .background(FplText.copy(alpha = 0.12f))
    )
}

@Composable
fun SquadModeTab(
    title: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    accentColor: Color = FplGreen,
    showIndicatorDot: Boolean = false
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(if (isSelected) accentColor else Color.Transparent)
            .clickable { onClick() }
            .padding(horizontal = 4.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            color = if (isSelected) FplPurple else FplText,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 11.sp,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis
        )
        if (showIndicatorDot) {
            Spacer(modifier = Modifier.width(4.dp))
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(if (isSelected) FplPurple else accentColor)
            )
        }
    }
}