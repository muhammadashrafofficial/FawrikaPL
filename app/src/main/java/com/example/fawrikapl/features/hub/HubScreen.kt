// ==========================================
// File: HubScreen.kt
// ==========================================

package com.example.fawrikapl.features.hub

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.SubcomposeAsyncImage
import com.example.fawrikapl.core.designsystem.EmptyState
import com.example.fawrikapl.core.designsystem.FdrPalette
import com.example.fawrikapl.core.designsystem.USE_SAFE_MODE
import com.example.fawrikapl.core.designsystem.bottomBarContentPadding
import com.example.fawrikapl.core.model.FixtureDto
import com.example.fawrikapl.core.model.ManagerDto
import com.example.fawrikapl.core.model.PlayerDto
import com.example.fawrikapl.core.model.TeamDto
import com.example.fawrikapl.features.home.home_cards.TeamProfileBottomSheet
import com.example.fawrikapl.features.hub.leagues.LeaguesScreen
import com.example.fawrikapl.features.hub.pricetracker.PriceTrackerScreen
import com.example.fawrikapl.features.hub.threats.RankThreatsTabScreen
import com.example.fawrikapl.ui.theme.FplCyan
import com.example.fawrikapl.ui.theme.FplDarkBg
import com.example.fawrikapl.ui.theme.FplGreen
import com.example.fawrikapl.ui.theme.FplPink
import com.example.fawrikapl.ui.theme.FplPurple
import com.example.fawrikapl.ui.theme.FplSurface
import com.example.fawrikapl.ui.theme.FplText
import java.util.Locale

private enum class HubSection(val title: String, val weight: Float) {
    PRICES("Prices", 1f),
    LEAGUES("Leagues", 1f),
    THREATS("Threats", 1f),
    FDR("FDR", 0.85f)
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
    var selectedSection by remember { mutableStateOf(HubSection.PRICES) }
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
            HubSection.entries.forEach { section ->
                HubSectionButton(
                    title = section.title,
                    isSelected = selectedSection == section,
                    onClick = { selectedSection = section },
                    modifier = Modifier.weight(section.weight)
                )
            }
        }

        Spacer(modifier = Modifier.height(4.dp))

        Box(modifier = Modifier.fillMaxSize()) {
            when (selectedSection) {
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
            .filter { it.event != null }
            .groupBy { it.event!! }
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
                title = "No upcoming fixtures available."
            )
        } else {
            LazyColumn(
                contentPadding = PaddingValues(bottom = bottomBarContentPadding()),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                items(teamSchedules, key = { it.team.id }) { row ->
                    FdrTeamScheduleRow(
                        row = row,
                        allUpcomingGws = allUpcomingGws,
                        scrollState = horizontalScrollState,
                        onTeamClick = { onTeamClick(row.team) }
                    )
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
                text = "FDR ($gwCount GWs):",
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
                text = if (sortByEasiest) "Sort: Easiest ⚡" else "Sort: A-Z 🔤",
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
            text = "CLUB",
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
private fun FdrTeamScheduleRow(
    row: TeamFdrRowUi,
    allUpcomingGws: List<Int>,
    scrollState: ScrollState,
    onTeamClick: () -> Unit = {}
) {
    val avgFormatted = remember(row.avgDifficulty) {
        String.format(Locale.US, "%.1f", row.avgDifficulty)
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(FplSurface)
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            modifier = Modifier
                .width(FdrClubColumnWidth)
                .clip(RoundedCornerShape(8.dp))
                .clickable { onTeamClick() }
                .padding(vertical = 4.dp, horizontal = 2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ClubLogoImage(
                teamCode = row.team.code,
                teamShortName = row.team.shortName,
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
                    text = "Avg $avgFormatted",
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

        Row(
            modifier = Modifier
                .weight(1f)
                .horizontalScroll(scrollState),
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

@Composable
private fun ClubLogoImage(
    teamCode: Int,
    teamShortName: String,
    modifier: Modifier = Modifier
) {
    val badgeUrl = "https://resources.premierleague.com/premierleague/badges/70/t$teamCode.png"

    Box(
        modifier = modifier
            .clip(CircleShape)
            .background(FplDarkBg)
            .border(1.dp, FplText.copy(alpha = 0.12f), CircleShape)
            .padding(4.dp),
        contentAlignment = Alignment.Center
    ) {
        if (!USE_SAFE_MODE && teamCode > 0) {
            SubcomposeAsyncImage(
                model = badgeUrl,
                contentDescription = teamShortName,
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxSize(),
                error = {
                    FallbackClubShield(teamShortName = teamShortName)
                }
            )
        } else {
            FallbackClubShield(teamShortName = teamShortName)
        }
    }
}

@Composable
private fun FallbackClubShield(teamShortName: String) {
    val (primary, secondary) = remember(teamShortName) {
        when (teamShortName.uppercase(Locale.US)) {
            "ARS" -> Color(0xFFEF0107) to Color.White
            "AVL" -> Color(0xFF670E36) to Color(0xFF95BFE5)
            "CHE" -> Color(0xFF034694) to Color.White
            "LIV" -> Color(0xFFC8102E) to Color(0xFFF6EB61)
            "MCI" -> Color(0xFF6CABDD) to Color.White
            "MUN" -> Color(0xFFDA291C) to Color(0xFFFBE122)
            "NEW" -> Color(0xFF241F20) to Color.White
            "TOT" -> Color(0xFF132257) to Color.White
            else -> FplPurple to FplCyan
        }
    }
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val path = Path().apply {
                moveTo(w * 0.5f, 0f)
                lineTo(w, h * 0.22f)
                lineTo(w * 0.85f, h * 0.75f)
                lineTo(w * 0.5f, h)
                lineTo(w * 0.15f, h * 0.75f)
                lineTo(0f, h * 0.22f)
                close()
            }
            drawPath(path, color = primary)
            drawPath(path, color = secondary, style = Stroke(width = 2.5f))
        }
        Text(
            text = teamShortName.take(3),
            color = Color.White,
            fontSize = 9.sp,
            fontWeight = FontWeight.ExtraBold
        )
    }
}