package com.fawrika.app.features.home

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.fawrika.app.core.designsystem.FplGreen
import com.fawrika.app.core.designsystem.FplPurple
import com.fawrika.app.core.designsystem.FplSurface
import com.fawrika.app.core.designsystem.FplText
import com.fawrika.app.core.designsystem.bottomBarContentPadding
import com.fawrika.app.core.localization.LocalAppStrings
import com.fawrika.app.core.localization.tr
import com.fawrika.app.core.model.GameweekDto
import com.fawrika.app.core.model.ManagerDto
import com.fawrika.app.core.model.MatchStatus
import com.fawrika.app.core.model.PickDto
import com.fawrika.app.core.model.PlayerDto
import com.fawrika.app.core.model.SquadDisplayMode
import com.fawrika.app.core.model.TeamDto
import com.fawrika.app.features.home.analysis.AnalyzeRoute
import com.fawrika.app.features.home.cards.CaptainRadarCard
import com.fawrika.app.features.home.matchcenter.MatchCenterCard
import java.util.Locale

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
    bankTenths: Int = 0,
    homeViewModel: HomeViewModel = viewModel()
) {
    val uiState by homeViewModel.uiState.collectAsStateWithLifecycle()
    val baseGwId = currentGw?.id ?: 1
    var showTeamAnalysis by remember { mutableStateOf(false) }

    val playersById = remember(players) { players.associateBy { it.id } }
    val currentSquadIds = remember(managerPicks) { managerPicks.map { it.playerId }.toSet() }

    LaunchedEffect(players, teamStatuses, currentGw, managerInfo, managerPicks) {
        homeViewModel.syncInputs(
            players = players,
            teamStatuses = teamStatuses,
            currentGw = currentGw,
            managerInfo = managerInfo,
            managerPicks = managerPicks
        )
    }

    LaunchedEffect(showSquadsPage, teamsMap) {
        if (showSquadsPage && teamsMap.isNotEmpty()) {
            homeViewModel.ensureSeasonFixturesListLoaded()
            homeViewModel.ensureSeasonFixturesMapLoaded(teamsMap)
        }
    }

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

    BackHandler(enabled = showSquadsPage) {
        onShowSquadsPageChange(false)
    }

    if (showSquadsPage) {
        SquadsScreen(
            players = players,
            teamsMap = teamsMap,
            teamStatuses = teamStatuses,
            baseGwId = baseGwId,
            nextGw = nextGw,
            managerInfo = managerInfo,
            managerPicks = managerPicks,
            bankTenths = bankTenths,
            activeMode = activeMode,
            liveInsights = uiState.liveInsights,
            liveBreakdownMap = uiState.liveBreakdownMap,
            gwFixtures = uiState.gwFixtures,
            seasonFixtures = uiState.seasonFixtures,
            fixturesByGw = uiState.fixturesByGw,
            isLoadingFixtures = uiState.isLoadingFixtures,
            fixturesError = uiState.fixturesError,
            onRetryFixtures = { homeViewModel.ensureSeasonFixturesMapLoaded(teamsMap, force = true) },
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

        DeadlineCountdownBanner(
            gwId = upcomingGwId,
            deadlineIso = upcomingDeadlineIso,
            onCheckNextDeadline = { id, iso, onResolved ->
                homeViewModel.resolveUpcomingDeadlineIfNeeded(id, iso, onResolved)
            },
            onDeadlineResolved = onUpcomingDeadlineResolved,
            onDeadlineReached = { reachedGwId ->
                homeViewModel.onDeadlineReached(reachedGwId)
            }
        )

        Spacer(modifier = Modifier.height(12.dp))

        val effectiveLivePoints = uiState.liveInsights?.liveGwPoints
            ?: uiState.liveCalculatedGwPoints?.let { it - uiState.transferHitsCost }

        GameweekBanner(
            gw = currentGw,
            manager = managerInfo,
            liveEventPoints = effectiveLivePoints,
            transferHitsCost = uiState.transferHitsCost,
            onYourPointsClick = { onShowSquadsPageChange(true) },
            onHighestClick = onHighestManagerClick
        )

        Spacer(modifier = Modifier.height(14.dp))

        if (teamsMap.isNotEmpty()) {
            MatchCenterCard(
                currentGwId = uiState.activeMatchCenterGw,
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
                    contentDescription = tr("بحث عن اللاعبين", "Search Players"),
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
                        Text(tr("إضافة رقم الفريق", "Add Team ID"), color = FplPurple, fontWeight = FontWeight.Bold)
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
                    contentDescription = tr("بحث عن اللاعبين", "Search Players"),
                    tint = FplGreen
                )
            }
        }
    }
}
