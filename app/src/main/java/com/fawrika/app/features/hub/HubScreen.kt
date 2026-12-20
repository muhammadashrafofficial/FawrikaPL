// ==========================================
// File: HubScreen.kt
// ==========================================

package com.fawrika.app.features.hub

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import kotlin.math.abs
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fawrika.app.core.designsystem.EmptyState
import com.fawrika.app.core.designsystem.FdrPalette
import com.fawrika.app.core.designsystem.TeamBadgeIcon
import com.fawrika.app.core.designsystem.bottomBarContentPadding
import com.fawrika.app.core.localization.tr
import com.fawrika.app.core.model.FixtureDto
import com.fawrika.app.core.model.ManagerDto
import com.fawrika.app.core.model.PlayerDto
import com.fawrika.app.core.model.TeamDto
import com.fawrika.app.features.home.cards.TeamProfileBottomSheet
import com.fawrika.app.features.hub.leagues.LeaguesScreen
import com.fawrika.app.features.hub.pricetracker.PriceTrackerScreen
import com.fawrika.app.features.hub.threats.RankThreatsTabScreen
import com.fawrika.app.core.designsystem.FplCyan
import com.fawrika.app.core.designsystem.FplDarkBg
import com.fawrika.app.core.designsystem.FplGreen
import com.fawrika.app.core.designsystem.FplPink
import com.fawrika.app.core.designsystem.FplPurple
import com.fawrika.app.core.designsystem.FplSurface
import com.fawrika.app.core.designsystem.FplText
import java.util.Locale

private enum class HubSection(val titleAr: String, val titleEn: String, val weight: Float) {
    PRICES("الأسعار", "Prices", 1f),
    LEAGUES("الدوريات", "Leagues", 1f),
    THREATS("التهديدات", "Threats", 1f),
    FDR("الصعوبة", "FDR", 0.85f)
}

private data class FdrCellUi(
    val event: Int,
    val opponentShort: String,
    val isHome: Boolean,
    val difficulty: Int
)

private data class TeamFdrRowUi(
    val team: TeamDto,
    val fixturesByGw: Map<Int, List<FdrCellUi>>,
    val avgDifficulty: Double
)

private val FdrCellWidth = 58.dp
private val FdrCellHeight = 42.dp
private val FdrClubColumnWidth = 105.dp

@Composable
fun HubScreen(
    players: List<PlayerDto>,
    teamsMap: Map<Int, TeamDto>,
    upcomingFixtures: List<FixtureDto> = emptyList(),
    managerInfo: ManagerDto?,
    onGoToAccount: () -> Unit,
    onLeagueClick: (Int) -> Unit,
    onPlayerClick: (PlayerDto) -> Unit
) {
    val sections = HubSection.entries
    val pagerState = rememberPagerState(initialPage = 0, pageCount = { sections.size })
    val selectedIndex by remember { derivedStateOf { pagerState.targetPage } }
    val scope = rememberCoroutineScope()
    var selectedTeamForProfile by remember { mutableStateOf<TeamDto?>(null) }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(FplSurface)
                .border(1.dp, FplText.copy(alpha = 0.08f), RoundedCornerShape(16.dp))
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            sections.forEachIndexed { index, section ->
                HubSectionButton(
                    title = tr(section.titleAr, section.titleEn),
                    isSelected = selectedIndex == index,
                    onClick = {
                        scope.launch {
                            if (abs(pagerState.currentPage - index) > 1) {
                                pagerState.scrollToPage(index)
                            } else {
                                pagerState.animateScrollToPage(
                                    page = index,
                                    animationSpec = tween(
                                        durationMillis = 220,
                                        easing = FastOutSlowInEasing
                                    )
                                )
                            }
                        }
                    },
                    modifier = Modifier.weight(section.weight)
                )
            }
        }

        Spacer(modifier = Modifier.height(4.dp))

        HorizontalPager(
            state = pagerState,
            modifier = Modifier.fillMaxSize(),
            beyondViewportPageCount = 0,
            flingBehavior = com.fawrika.app.core.designsystem.rememberSmoothPagerFlingBehavior(pagerState),
            key = { page -> sections[page].name }
        ) { page ->
            when (sections[page]) {
                HubSection.PRICES -> PriceTrackerScreen(
                    players = players,
                    teamsMap = teamsMap,
                    onPlayerClick = onPlayerClick
                )
                HubSection.LEAGUES -> LeaguesScreen(
                    managerInfo = managerInfo,
                    onGoToAccount = onGoToAccount,
                    onManagerClick = onLeagueClick
                )
                HubSection.THREATS -> RankThreatsTabScreen(
                    players = players,
                    teamsMap = teamsMap,
                    managerInfo = managerInfo,
                    onGoToAccount = onGoToAccount,
                    onPlayerClick = onPlayerClick
                )
                HubSection.FDR -> FdrMatrixSection(
                    teamsMap = teamsMap,
                    upcomingFixtures = upcomingFixtures,
                    onTeamClick = { clickedTeam ->
                        selectedTeamForProfile = clickedTeam
                    }
                )
            }
        }
    }

    selectedTeamForProfile?.let { team ->
        TeamProfileBottomSheet(
            team = team,
            teamsMap = teamsMap,
            players = players,
            onTeamClick = { nextTeam ->
                selectedTeamForProfile = nextTeam
            },
            onPlayerClick = { clickedPlayer ->
                selectedTeamForProfile = null
                onPlayerClick(clickedPlayer)
            },
            onDismiss = {
                selectedTeamForProfile = null
            }
        )
    }
}

@Composable
private fun HubSectionButton(
    title: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(if (isSelected) FplCyan else Color.Transparent)
            .clickable { onClick() }
            .padding(vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = title,
            color = if (isSelected) FplPurple else FplText.copy(alpha = 0.7f),
            fontWeight = FontWeight.ExtraBold,
            fontSize = 12.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

// ==============================================
//                  (FDR Table)
// ==============================================
@Composable
private fun FdrMatrixSection(
    teamsMap: Map<Int, TeamDto>,
    upcomingFixtures: List<FixtureDto>,
    onTeamClick: (TeamDto) -> Unit = {}
) {
    var sortByEasiest by remember { mutableStateOf(true) }
    val horizontalScrollState = rememberScrollState()

    val fixturesByEvent = remember(upcomingFixtures) {
        upcomingFixtures
            .mapNotNull { f -> f.event?.let { it to f } }
            .groupBy({ it.first }, { it.second })
    }

    val allUpcomingGws = remember(fixturesByEvent) {
        fixturesByEvent.keys.sorted()
    }

    val teamSchedules = remember(teamsMap, fixturesByEvent, allUpcomingGws, sortByEasiest) {
        if (teamsMap.isEmpty() || allUpcomingGws.isEmpty()) {
            emptyList()
        } else {
            val next5Gws = allUpcomingGws.take(5)

            val rows = teamsMap.values.map { team ->
                val byGw = LinkedHashMap<Int, List<FdrCellUi>>(allUpcomingGws.size)

                allUpcomingGws.forEach { gw ->
                    val gwMatches = fixturesByEvent[gw].orEmpty()
                    val cells = gwMatches.mapNotNull { fix ->
                        when (team.id) {
                            fix.teamH -> FdrCellUi(
                                event = gw,
                                opponentShort = teamsMap[fix.teamA]?.shortName ?: "OPP",
                                isHome = true,
                                difficulty = fix.teamHDifficulty
                            )
                            fix.teamA -> FdrCellUi(
                                event = gw,
                                opponentShort = teamsMap[fix.teamH]?.shortName ?: "OPP",
                                isHome = false,
                                difficulty = fix.teamADifficulty
                            )
                            else -> null
                        }
                    }
                    if (cells.isNotEmpty()) {
                        byGw[gw] = cells
                    }
                }

                val next5Diffs = next5Gws.flatMap { gw -> byGw[gw].orEmpty() }.map { it.difficulty }
                val allDiffs = byGw.values.flatten().map { it.difficulty }
                val avg = when {
                    next5Diffs.isNotEmpty() -> next5Diffs.average()
                    allDiffs.isNotEmpty() -> allDiffs.average()
                    else -> 3.5
                }

                TeamFdrRowUi(
                    team = team,
                    fixturesByGw = byGw,
                    avgDifficulty = avg
                )
            }

            if (sortByEasiest) {
                rows.sortedBy { it.avgDifficulty }
            } else {
                rows.sortedBy { it.team.name }
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 12.dp)
    ) {
        FdrLegendAndSortHeader(
            gwCount = allUpcomingGws.size,
            sortByEasiest = sortByEasiest,
            onToggleSort = { sortByEasiest = !sortByEasiest }
        )

        Spacer(modifier = Modifier.height(8.dp))

        if (allUpcomingGws.isNotEmpty()) {
            FdrStickyGwHeader(
                allUpcomingGws = allUpcomingGws,
                scrollState = horizontalScrollState
            )
        }

        Spacer(modifier = Modifier.height(6.dp))

        if (teamSchedules.isEmpty()) {
            EmptyState(
                icon = Icons.Default.CalendarMonth,
                title = tr("لا توجد مباريات قادمة متاحة حالياً.", "No upcoming fixtures available.")
            )
        } else {
            val verticalScrollState = rememberScrollState()
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(verticalScrollState)
                    .padding(bottom = bottomBarContentPadding())
            ) {
                Column(
                    modifier = Modifier.width(FdrClubColumnWidth),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    teamSchedules.forEach { row ->
                        FdrTeamClubCell(
                            row = row,
                            onTeamClick = { onTeamClick(row.team) }
                        )
                    }
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .horizontalScroll(horizontalScrollState),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    teamSchedules.forEach { row ->
                        FdrTeamFixturesStrip(
                            row = row,
                            allUpcomingGws = allUpcomingGws
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FdrLegendAndSortHeader(
    gwCount: Int,
    sortByEasiest: Boolean,
    onToggleSort: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(FplSurface)
            .border(1.dp, FplText.copy(alpha = 0.08f), RoundedCornerShape(14.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = tr("الصعوبة ($gwCount جولات):", "FDR ($gwCount GWs):"),
                color = FplText.copy(alpha = 0.7f),
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold
            )
            (1..5).forEach { diff ->
                val bg = FdrPalette.bg(diff)
                val txt = FdrPalette.text(diff)
                Box(
                    modifier = Modifier
                        .size(20.dp)
                        .clip(RoundedCornerShape(5.dp))
                        .background(bg),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "$diff",
                        color = txt,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }
        }

        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(8.dp))
                .background(FplDarkBg)
                .border(1.dp, FplGreen.copy(alpha = 0.45f), RoundedCornerShape(8.dp))
                .clickable { onToggleSort() }
                .padding(horizontal = 10.dp, vertical = 5.dp)
        ) {
            Text(
                text = if (sortByEasiest) tr("الترتيب: الأسهل ⚡", "Sort: Easiest ⚡") else tr("الترتيب: أ-ي 🔤", "Sort: A-Z 🔤"),
                color = FplGreen,
                fontSize = 11.sp,
                fontWeight = FontWeight.ExtraBold
            )
        }
    }
}

@Composable
private fun FdrStickyGwHeader(
    allUpcomingGws: List<Int>,
    scrollState: ScrollState
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(FplDarkBg)
            .padding(horizontal = 8.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = tr("النادي", "CLUB"),
            color = FplCyan,
            fontSize = 11.sp,
            fontWeight = FontWeight.ExtraBold,
            modifier = Modifier.width(FdrClubColumnWidth)
        )

        Row(
            modifier = Modifier
                .weight(1f)
                .horizontalScroll(scrollState),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            allUpcomingGws.forEach { gw ->
                Text(
                    text = "GW$gw",
                    color = FplText.copy(alpha = 0.85f),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.ExtraBold,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.width(FdrCellWidth)
                )
            }
        }
    }
}

@Composable
private fun FdrTeamClubCell(
    row: TeamFdrRowUi,
    onTeamClick: () -> Unit = {}
) {
    val avgFormatted = remember(row.avgDifficulty) {
        String.format(Locale.US, "%.1f", row.avgDifficulty)
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(FdrCellHeight + 12.dp)
            .clip(RoundedCornerShape(topStart = 10.dp, bottomStart = 10.dp))
            .background(FplSurface)
            .clickable { onTeamClick() }
            .padding(start = 8.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        TeamBadgeIcon(
            teamCode = row.team.code,
            teamShort = row.team.shortName,
            modifier = Modifier.size(32.dp)
        )
        Spacer(modifier = Modifier.width(7.dp))
        Column {
            Text(
                text = row.team.shortName,
                color = FplText,
                fontSize = 13.sp,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 1
            )
            Text(
                text = tr("معدل $avgFormatted", "Avg $avgFormatted"),
                color = when {
                    row.avgDifficulty <= 2.6 -> FplGreen
                    row.avgDifficulty >= 3.6 -> FplPink
                    else -> FplText.copy(alpha = 0.55f)
                },
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun FdrTeamFixturesStrip(
    row: TeamFdrRowUi,
    allUpcomingGws: List<Int>
) {
    Row(
        modifier = Modifier
            .height(FdrCellHeight + 12.dp)
            .clip(RoundedCornerShape(topEnd = 10.dp, bottomEnd = 10.dp))
            .background(FplSurface)
            .padding(start = 4.dp, end = 8.dp, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        allUpcomingGws.forEach { gw ->
            FdrScheduleCell(
                fixtures = row.fixturesByGw[gw].orEmpty(),
                modifier = Modifier.width(FdrCellWidth)
            )
        }
    }
}

@Composable
private fun FdrScheduleCell(
    fixtures: List<FdrCellUi>,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier,
        contentAlignment = Alignment.Center
    ) {
        when {
            fixtures.isEmpty() -> {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(FdrCellHeight)
                        .clip(RoundedCornerShape(7.dp))
                        .background(FplDarkBg.copy(alpha = 0.65f)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "BGW",
                        color = FplText.copy(alpha = 0.35f),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            fixtures.size == 1 -> {
                val fix = fixtures.first()
                val bg = FdrPalette.bg(fix.difficulty)
                val txt = FdrPalette.text(fix.difficulty)

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(FdrCellHeight)
                        .clip(RoundedCornerShape(7.dp))
                        .background(bg),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "${fix.opponentShort}(${if (fix.isHome) "H" else "A"})",
                        color = txt,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        softWrap = false
                    )
                    if (FdrPalette.showNumbers) {
                        Text(
                            text = "${fix.difficulty}",
                            color = txt.copy(alpha = 0.85f),
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Black,
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(end = 3.dp, top = 1.dp)
                        )
                    }
                }
            }

            else -> {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(FdrCellHeight)
                        .clip(RoundedCornerShape(7.dp)),
                    verticalArrangement = Arrangement.spacedBy(1.dp)
                ) {
                    fixtures.take(3).forEach { fix ->
                        val bg = FdrPalette.bg(fix.difficulty)
                        val txt = FdrPalette.text(fix.difficulty)
                        val label = "${fix.opponentShort}(${if (fix.isHome) "H" else "A"})"

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                                .background(bg)
                                .padding(horizontal = 3.dp),
                            contentAlignment = if (FdrPalette.showNumbers) {
                                Alignment.CenterStart
                            } else {
                                Alignment.Center
                            }
                        ) {
                            Text(
                                text = label,
                                color = txt,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.ExtraBold,
                                lineHeight = 10.sp,
                                maxLines = 1,
                                softWrap = false
                            )
                            if (FdrPalette.showNumbers) {
                                Text(
                                    text = "${fix.difficulty}",
                                    color = txt.copy(alpha = 0.85f),
                                    fontSize = 8.sp,
                                    fontWeight = FontWeight.Black,
                                    lineHeight = 9.sp,
                                    modifier = Modifier.align(Alignment.CenterEnd)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}