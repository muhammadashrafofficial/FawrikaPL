package com.fawrika.app.features.home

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
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fawrika.app.core.designsystem.FplCyan
import com.fawrika.app.core.designsystem.FplGreen
import com.fawrika.app.core.designsystem.FplPink
import com.fawrika.app.core.designsystem.FplPurple
import com.fawrika.app.core.designsystem.FplSilver
import com.fawrika.app.core.designsystem.FplSurface
import com.fawrika.app.core.designsystem.FplText
import com.fawrika.app.core.designsystem.bottomBarContentPadding
import com.fawrika.app.core.localization.AppLanguage
import com.fawrika.app.core.localization.LocalAppLanguage
import com.fawrika.app.core.localization.tr
import com.fawrika.app.core.model.FixtureDto
import com.fawrika.app.core.model.GameweekDto
import com.fawrika.app.core.model.ManagerDto
import com.fawrika.app.core.model.MatchStatus
import com.fawrika.app.core.model.PickDto
import com.fawrika.app.core.model.PlayerDto
import com.fawrika.app.core.model.SquadDisplayMode
import com.fawrika.app.core.model.TeamDto
import com.fawrika.app.core.model.resolveGwPoints
import com.fawrika.app.features.home.cards.BenchRowView
import com.fawrika.app.features.home.cards.FootballPitchView
import com.fawrika.app.features.home.cards.buildSquadForMode
import com.fawrika.app.features.home.live.LiveTeamInsights
import com.fawrika.app.features.home.live.PlayerLiveBreakdown
import com.fawrika.app.features.home.live.PlayerLiveBreakdownSheet
import com.fawrika.app.features.planner.PlannerDraftStore
import com.fawrika.app.features.planner.PlannerScreen
import kotlinx.coroutines.launch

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
    nextGw: GameweekDto? = null,
    managerInfo: ManagerDto?,
    managerPicks: List<PickDto>,
    bankTenths: Int = 0,
    activeMode: SquadDisplayMode,
    liveInsights: LiveTeamInsights?,
    liveBreakdownMap: Map<Int, PlayerLiveBreakdown>,
    gwFixtures: List<FixtureDto>,
    seasonFixtures: List<FixtureDto>,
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
    val squadsContext = LocalContext.current

    // 0: My Team | 1: Planner | 2: GW Team | 3: Dream Team
    val pagerState = rememberPagerState(
        initialPage = modeToPitchPage(activeMode),
        pageCount = { 4 }
    )
    val coroutineScope = rememberCoroutineScope()
    var futureGwOffset by remember { mutableIntStateOf(0) }
    var selectedLivePlayer by remember { mutableStateOf<PlayerDto?>(null) }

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
                    contentDescription = tr("رجوع للرئيسية", "Back to Home"),
                    tint = FplGreen,
                    modifier = Modifier.size(20.dp)
                )
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = managerInfo?.teamName ?: tr("نظرة على التشكيلات", "Squads Overview"),
                    color = FplText,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                val resolvedPts = managerInfo?.let { resolveGwPoints(liveInsights?.liveGwPoints, it.eventPoints) }
                Text(
                    text = if (resolvedPts != null) {
                        tr("نقاط الجولة $baseGwId: $resolvedPts نقطة", "GW$baseGwId Points: $resolvedPts pts")
                    } else {
                        tr("تشكيلات الجولة $baseGwId", "Gameweek $baseGwId Lineups")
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
                title = tr("فريقي", "My Team"),
                isSelected = pagerState.currentPage == 0,
                onClick = { coroutineScope.launch { pagerState.animateScrollToPage(0) } },
                modifier = Modifier.weight(1f)
            )
            SquadModeTab(
                title = tr("المخطط", "Planner"),
                isSelected = pagerState.currentPage == 1,
                accentColor = FplCyan,
                showIndicatorDot = hasPlannerDraft,
                onClick = { coroutineScope.launch { pagerState.animateScrollToPage(1) } },
                modifier = Modifier.weight(1f)
            )
            SquadModeTab(
                title = tr("تشكيلة الجولة", "GW Team"),
                isSelected = pagerState.currentPage == 2,
                onClick = { coroutineScope.launch { pagerState.animateScrollToPage(2) } },
                modifier = Modifier.weight(1f)
            )
            SquadModeTab(
                title = tr("فريق الأحلام", "Dream Team"),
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
            verticalAlignment = Alignment.Top,
            beyondViewportPageCount = 0,
            flingBehavior = com.fawrika.app.core.designsystem.rememberSmoothPagerFlingBehavior(pagerState)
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
                        .padding(horizontal = 16.dp)
                        .padding(bottom = bottomBarContentPadding())
                ) {
                    if (pageMode == SquadDisplayMode.MY_TEAM) {
                        FutureGwSelectorBar(
                            baseGwId = baseGwId,
                            futureGwOffset = futureGwOffset,
                            onOffsetChange = { futureGwOffset = it }
                        )

                        if (fixturesError != null) {
                            Spacer(modifier = Modifier.height(8.dp))
                            FixturesErrorBanner(
                                errorMessage = fixturesError,
                                isLoading = isLoadingFixtures,
                                onRetry = onRetryFixtures
                            )
                        }

                        Spacer(modifier = Modifier.height(8.dp))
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
                        modifier = Modifier.weight(1f),
                        fillAvailableHeight = true,
                        onPlayerClick = onPlayerClick,
                        onPlayerLongClick = handlePlayerLongClick
                    )

                    // كبسولة دكة البدلاء القابلة للتوسيع أسفل الملعب
                    if (pageMode == SquadDisplayMode.MY_TEAM && squad.bench.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(8.dp))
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
                contentDescription = tr("الجولة السابقة", "Previous GW"),
                tint = if (futureGwOffset > 0) FplGreen else FplText.copy(alpha = 0.25f)
            )
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = if (futureGwOffset == 0) {
                    tr("الجولة $baseGwId (النقاط الحالية)", "Gameweek $baseGwId (Current Points)")
                } else {
                    tr("الجولة ${baseGwId + futureGwOffset} (القادمة +$futureGwOffset)", "Gameweek ${baseGwId + futureGwOffset} (Upcoming +$futureGwOffset)")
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
                contentDescription = tr("الجولة القادمة", "Next GW"),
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
            text = if (isLoading) tr("جاري التحميل...", "Loading...") else tr("إعادة المحاولة", "Retry"),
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
