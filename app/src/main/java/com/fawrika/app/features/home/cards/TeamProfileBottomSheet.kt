package com.fawrika.app.features.home.cards

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fawrika.app.core.data.FixturesRepository
import com.fawrika.app.core.data.SetPieceNotesRepository
import com.fawrika.app.core.designsystem.FdrPalette
import com.fawrika.app.core.designsystem.FplOrange
import com.fawrika.app.core.designsystem.TeamBadgeIcon
import com.fawrika.app.core.designsystem.TeamKitIcon
import com.fawrika.app.core.model.FixtureDto
import com.fawrika.app.core.model.PlayerDto
import com.fawrika.app.core.model.TeamDto
import com.fawrika.app.features.home.matchcenter.formatFixtureTime12h
import com.fawrika.app.core.designsystem.FplCyan
import com.fawrika.app.core.designsystem.FplDarkBg
import com.fawrika.app.core.designsystem.FplGreen
import com.fawrika.app.core.designsystem.FplPink
import com.fawrika.app.core.designsystem.FplPurple
import com.fawrika.app.core.designsystem.FplSurface
import com.fawrika.app.core.designsystem.FplText
import kotlinx.coroutines.CancellationException
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone

private data class TeamStandingRow(
    val rank: Int,
    val team: TeamDto,
    val played: Int,
    val won: Int,
    val drawn: Int,
    val lost: Int,
    val gf: Int,
    val ga: Int,
    val points: Int,
    val recentForm: List<String>
) {
    val gd: Int get() = gf - ga
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TeamProfileBottomSheet(
    team: TeamDto,
    teamsMap: Map<Int, TeamDto>,
    players: List<PlayerDto>,
    myTeamPlayerIds: Set<Int> = emptySet(),
    onTeamClick: (TeamDto) -> Unit = {},
    onPlayerClick: (PlayerDto) -> Unit,
    canGoBack: Boolean = false,
    onBack: () -> Unit = {},
    onDismiss: () -> Unit
) {

    val resolvedTeam = remember(team, teamsMap) {
        teamsMap[team.id]?.takeIf { it.code > 0 } ?: team
    }

    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    // 0 = Upcoming Matches, 1 = League Table, 2 = Squad, 3 = Set Pieces
    var selectedTab by remember(team.id) { mutableIntStateOf(0) }

    var allSeasonFixtures by remember {
        mutableStateOf(FixturesRepository.peekSeason() ?: emptyList())
    }
    var isLoading by remember { mutableStateOf(FixturesRepository.peekSeason() == null) }

    var setPieceNotes by remember(team.id) {
        mutableStateOf(SetPieceNotesRepository.peekTeamNotes(team.id) ?: emptyList())
    }
    var isLoadingSetPieceNotes by remember(team.id) {
        mutableStateOf(false)
    }

    LaunchedEffect(Unit) {
        try {
            allSeasonFixtures = FixturesRepository.getSeason()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
        } finally {
            isLoading = false
        }
    }

    LaunchedEffect(team.id, selectedTab) {
        if (selectedTab == 3 && SetPieceNotesRepository.peekTeamNotes(team.id) == null) {
            isLoadingSetPieceNotes = true
            try {
                setPieceNotes = SetPieceNotesRepository.getTeamNotes(team.id)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
            } finally {
                isLoadingSetPieceNotes = false
            }
        }
    }

    // حساب ترتيب الدوري الكامل من نتائج الموسم
    val standings = remember(allSeasonFixtures, teamsMap) {
        computePremierLeagueStandings(allSeasonFixtures, teamsMap)
    }
    val currentTeamStanding = remember(standings, team.id) {
        standings.find { it.team.id == team.id }
    }

    val upcomingMatches = remember(allSeasonFixtures, team.id) {
        allSeasonFixtures
            .filter { !it.finished && !it.finishedProvisional && (it.teamH == team.id || it.teamA == team.id) }
            .sortedWith(compareBy({ it.event ?: 99 }, { it.kickoffTime ?: "9999" }))
    }

    // استخراج اسكواد الفريق مقسماً حسب المركز
    val teamSquad = remember(players, team.id, resolvedTeam.code) {
        players
            .filter { it.teamId == team.id || (resolvedTeam.code > 0 && it.teamCode == resolvedTeam.code) }
            .sortedByDescending { it.totalPoints }
    }

    val teamSetPieces = remember(teamSquad) {
        extractTeamSetPieces(teamSquad)
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = FplDarkBg,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(top = 10.dp, bottom = 4.dp)
                    .width(40.dp)
                    .height(4.dp)
                    .clip(CircleShape)
                    .background(FplText.copy(alpha = 0.25f))
            )
        }
    ) {
        BackHandler(enabled = canGoBack) {
            onBack()
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // 1. الهيدر العلوي
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(FplSurface)
                        .border(1.dp, Color.White.copy(alpha = 0.12f), CircleShape)
                        .clickable { if (canGoBack) onBack() else onDismiss() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (canGoBack) Icons.AutoMirrored.Filled.ArrowBack else Icons.Default.Close,
                        contentDescription = if (canGoBack) "Back" else "Close",
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                }

                Text(
                    text = "Club Profile",
                    color = Color.White,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.ExtraBold
                )

                if (canGoBack) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(FplSurface)
                            .border(1.dp, Color.White.copy(alpha = 0.12f), CircleShape)
                            .clickable { onDismiss() },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close",
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                } else {
                    Spacer(modifier = Modifier.size(38.dp))
                }
            }

            // 2. بطاقة النادي الرئيسية (الشعار + الترتيب + النقاط + الفورم)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(
                        Brush.linearGradient(
                            colors = listOf(
                                FplPurple.copy(alpha = 0.92f),
                                FplSurface,
                                FplDarkBg
                            )
                        )
                    )
                    .border(1.dp, FplCyan.copy(alpha = 0.35f), RoundedCornerShape(24.dp))
                    .padding(16.dp)
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TeamBadgeIcon(
                            teamCode = team.code,
                            teamShort = team.shortName,
                            modifier = Modifier.size(62.dp)
                        )

                        Spacer(modifier = Modifier.width(14.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = team.name,
                                color = FplText,
                                fontSize = 19.sp,
                                fontWeight = FontWeight.Black,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                // شارة الترتيب في الدوري
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(FplGreen.copy(alpha = 0.2f))
                                        .border(0.8.dp, FplGreen, RoundedCornerShape(6.dp))
                                        .padding(horizontal = 8.dp, vertical = 2.dp)
                                ) {
                                    Text(
                                        text = if (currentTeamStanding != null) "Rank #${currentTeamStanding.rank}" else "Premier League",
                                        color = FplGreen,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }

                                if (currentTeamStanding != null) {
                                    Text(
                                        text = "${currentTeamStanding.points} PTS • ${currentTeamStanding.played} PL",
                                        color = FplCyan,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }

                    // شريط آخر 5 نتائج (Form)
                    if (currentTeamStanding != null && currentTeamStanding.recentForm.isNotEmpty()) {
                        HorizontalDivider(color = FplText.copy(alpha = 0.08f))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Recent Form",
                                color = FplText.copy(alpha = 0.7f),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                currentTeamStanding.recentForm.forEach { res ->
                                    FormBadge(res)
                                }                            }
                        }
                    }
                }
            }

            // 2b. الماتش القادم (أهم معلومة)
            upcomingMatches.firstOrNull()?.let { next ->
                NextMatchCard(
                    fixture = next,
                    teamId = team.id,
                    teamsMap = teamsMap,
                    onClick = { selectedTab = 0 }
                )
            }

            // 3. التابات الأربعة (Fixtures | Table | Squad | Set Pieces)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                TeamProfilePillTab(
                    title = "Fixtures",
                    isSelected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    modifier = Modifier.weight(1f)
                )
                TeamProfilePillTab(
                    title = "Table",
                    isSelected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    modifier = Modifier.weight(1f)
                )
                TeamProfilePillTab(
                    title = "Squad",
                    isSelected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    modifier = Modifier.weight(1f)
                )
                TeamProfilePillTab(
                    title = "Set Pieces",
                    isSelected = selectedTab == 3,
                    onClick = { selectedTab = 3 },
                    modifier = Modifier.weight(1f)
                )
            }

            // 4. محتوى التاب المختار
            if (isLoading && (selectedTab == 0 || selectedTab == 1)) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(140.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = FplGreen, strokeWidth = 2.5.dp)
                }
            } else {
                when (selectedTab) {
                    0 -> TeamUpcomingFixturesSection(
                        teamId = team.id,
                        upcomingMatches = upcomingMatches,
                        teamsMap = teamsMap,
                        onTeamClick = onTeamClick
                    )

                    1 -> TeamStandingsTableSection(
                        highlightedTeamId = team.id,
                        standings = standings
                    )

                    2 -> TeamSquadSection(
                        teamShort = team.shortName,
                        squad = teamSquad,
                        myTeamPlayerIds = myTeamPlayerIds,
                        onPlayerClick = onPlayerClick
                    )

                    3 -> TeamSetPiecesSection(
                        teamShort = team.shortName,
                        setPieces = teamSetPieces,
                        notes = setPieceNotes,
                        isLoadingNotes = isLoadingSetPieceNotes,
                        myTeamPlayerIds = myTeamPlayerIds,
                        onPlayerClick = onPlayerClick
                    )
                }
            }
        }
    }
}

@Composable
private fun TeamProfilePillTab(
    title: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .height(38.dp)
            .clip(CircleShape)
            .background(
                if (isSelected) {
                    Brush.horizontalGradient(listOf(FplPurple, FplPurple.copy(alpha = 0.75f)))
                } else {
                    Brush.horizontalGradient(listOf(FplSurface, FplSurface))
                }
            )
            .border(
                width = 1.dp,
                color = if (isSelected) FplGreen.copy(alpha = 0.75f) else FplText.copy(alpha = 0.08f),
                shape = CircleShape
            )
            .clickable { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = title,
            color = if (isSelected) FplText else FplText.copy(alpha = 0.65f),
            fontSize = 11.sp,
            fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.SemiBold,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 4.dp)
        )
    }
}

@Composable
private fun TeamUpcomingFixturesSection(
    teamId: Int,
    upcomingMatches: List<FixtureDto>,
    teamsMap: Map<Int, TeamDto>,
    onTeamClick: (TeamDto) -> Unit
) {
    if (upcomingMatches.isEmpty()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 24.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "No upcoming fixtures remaining this season",
                color = FplText.copy(alpha = 0.6f),
                fontSize = 12.sp
            )
        }
        return
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = "Upcoming Fixtures (${upcomingMatches.size})",
            color = FplCyan,
            fontSize = 13.sp,
            fontWeight = FontWeight.ExtraBold
        )

        upcomingMatches.forEach { fix ->
            val isHome = fix.teamH == teamId
            val opponentId = if (isHome) fix.teamA else fix.teamH
            val opponent = teamsMap[opponentId]
            val difficulty = if (isHome) fix.teamHDifficulty else fix.teamADifficulty

            val fdrBg = FdrPalette.bg(difficulty)
            val fdrText = FdrPalette.text(difficulty)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(FplSurface)
                    .border(1.dp, Color.White.copy(alpha = 0.07f), RoundedCornerShape(14.dp))
                    .clickable(enabled = opponent != null) {
                        opponent?.let { onTeamClick(it) }
                    }
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                // الجولة + المنافس
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(FplDarkBg)
                            .padding(horizontal = 7.dp, vertical = 3.dp)
                    ) {
                        Text(
                            text = if (fix.event != null) "GW${fix.event}" else "TBD",
                            color = FplCyan,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }

                    Spacer(modifier = Modifier.width(10.dp))

                    TeamBadgeIcon(
                        teamCode = opponent?.code,
                        teamShort = opponent?.shortName ?: "OPP",
                        modifier = Modifier.size(28.dp)
                    )

                    Spacer(modifier = Modifier.width(8.dp))

                    Column {
                        Text(
                            text = "${opponent?.name ?: opponent?.shortName ?: "Opponent"} (${if (isHome) "H" else "A"})",
                            color = FplText,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = formatFixtureTime12h(fix.kickoffTime),
                            color = FplText.copy(alpha = 0.55f),
                            fontSize = 10.sp
                        )
                    }
                }

                // شارة الصعوبة FDR
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(fdrBg)
                        .padding(horizontal = 9.dp, vertical = 4.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "FDR $difficulty",
                        color = fdrText,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }
        }
    }
}

private const val CL_SPOTS = 4
private const val EL_SPOTS = 1
private const val CONF_SPOTS = 1
private const val RELEGATION_SPOTS = 3

private enum class TableZone(val color: Color, val label: String) {
    CHAMPIONS_LEAGUE(Color(0xFF3B82F6), "Champions League"),
    EUROPA(Color(0xFFF59E0B), "Europa League"),
    CONFERENCE(Color(0xFF14B8A6), "Conference League"),
    RELEGATION(Color(0xFFEF4444), "Relegation")
}

private fun zoneFor(rank: Int, totalTeams: Int): TableZone? = when {
    rank < 1 || rank > totalTeams -> null
    rank <= CL_SPOTS -> TableZone.CHAMPIONS_LEAGUE
    rank <= CL_SPOTS + EL_SPOTS -> TableZone.EUROPA
    rank <= CL_SPOTS + EL_SPOTS + CONF_SPOTS -> TableZone.CONFERENCE
    rank > totalTeams - RELEGATION_SPOTS -> TableZone.RELEGATION
    else -> null
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TeamStandingsTableSection(
    highlightedTeamId: Int,
    standings: List<TeamStandingRow>
) {
    val totalTeams = standings.size

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(FplSurface)
            .border(1.dp, FplText.copy(alpha = 0.08f), RoundedCornerShape(18.dp))
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        // رأس الجدول
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val head = FplText.copy(alpha = 0.5f)
            Text("#", color = head, fontSize = 11.sp, fontWeight = FontWeight.Bold, modifier = Modifier.width(22.dp))
            Text("Club", color = head, fontSize = 11.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
            Text("PL", color = head, fontSize = 11.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, modifier = Modifier.width(26.dp))
            Text("W", color = head, fontSize = 11.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, modifier = Modifier.width(24.dp))
            Text("D", color = head, fontSize = 11.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, modifier = Modifier.width(24.dp))
            Text("L", color = head, fontSize = 11.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, modifier = Modifier.width(24.dp))
            Text("GD", color = head, fontSize = 11.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, modifier = Modifier.width(30.dp))
            Text("PTS", color = FplCyan, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, textAlign = TextAlign.End, modifier = Modifier.width(30.dp))
            Spacer(modifier = Modifier.width(10.dp)) // مكان شريط المنطقة
        }

        HorizontalDivider(color = FplText.copy(alpha = 0.08f))

        standings.forEach { row ->
            val isTarget = row.team.id == highlightedTeamId
            val zone = zoneFor(row.rank, totalTeams)
            val nextZone = zoneFor(row.rank + 1, totalTeams)
            val rankColor = zone?.color ?: FplText.copy(alpha = 0.65f)

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (isTarget) FplGreen.copy(alpha = 0.16f) else Color.Transparent)
                    .border(
                        width = if (isTarget) 1.dp else 0.dp,
                        color = if (isTarget) FplGreen.copy(alpha = 0.55f) else Color.Transparent,
                        shape = RoundedCornerShape(10.dp)
                    )
                    .padding(horizontal = 8.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${row.rank}",
                    color = rankColor,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.ExtraBold,
                    modifier = Modifier.width(22.dp)
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    TeamBadgeIcon(
                        teamCode = row.team.code,
                        teamShort = row.team.shortName,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = row.team.shortName,
                        color = if (isTarget) FplGreen else FplText,
                        fontSize = 12.sp,
                        fontWeight = if (isTarget) FontWeight.ExtraBold else FontWeight.SemiBold
                    )
                }

                Text("${row.played}", color = FplText.copy(alpha = 0.8f), fontSize = 11.sp, textAlign = TextAlign.Center, modifier = Modifier.width(26.dp))
                Text("${row.won}", color = FplText.copy(alpha = 0.7f), fontSize = 11.sp, textAlign = TextAlign.Center, modifier = Modifier.width(24.dp))
                Text("${row.drawn}", color = FplText.copy(alpha = 0.7f), fontSize = 11.sp, textAlign = TextAlign.Center, modifier = Modifier.width(24.dp))
                Text("${row.lost}", color = FplText.copy(alpha = 0.7f), fontSize = 11.sp, textAlign = TextAlign.Center, modifier = Modifier.width(24.dp))

                val gdText = if (row.gd > 0) "+${row.gd}" else "${row.gd}"
                Text(gdText, color = FplText.copy(alpha = 0.8f), fontSize = 11.sp, textAlign = TextAlign.Center, modifier = Modifier.width(30.dp))

                Text(
                    text = "${row.points}",
                    color = if (isTarget) FplGreen else FplText,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.ExtraBold,
                    textAlign = TextAlign.End,
                    modifier = Modifier.width(30.dp)
                )

                // شريط المنطقة على يمين الصف
                Spacer(modifier = Modifier.width(6.dp))
                Box(
                    modifier = Modifier
                        .width(4.dp)
                        .height(20.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(zone?.color ?: Color.Transparent)
                )
            }

            // خط فاصل ملون عند حدود المناطق
            if (zone != nextZone && row.rank < totalTeams) {
                val lineColor = (zone ?: nextZone)?.color
                if (lineColor != null) {
                    HorizontalDivider(color = lineColor.copy(alpha = 0.6f), thickness = 1.dp)
                }
            }
        }

        // مفتاح الألوان
        FlowRow(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 8.dp, top = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            TableZone.entries.forEach { z ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(z.color)
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(z.label, color = FplText.copy(alpha = 0.7f), fontSize = 11.sp)
                }
            }
        }
    }
}
@Composable
private fun TeamSquadSection(
    teamShort: String,
    squad: List<PlayerDto>,
    myTeamPlayerIds: Set<Int>,
    onPlayerClick: (PlayerDto) -> Unit
) {
    val groups = listOf(
        "Goalkeepers" to squad.filter { it.position == 1 },
        "Defenders" to squad.filter { it.position == 2 },
        "Midfielders" to squad.filter { it.position == 3 },
        "Forwards" to squad.filter { it.position == 4 }
    ).filter { it.second.isNotEmpty() }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        groups.forEach { (posTitle, posPlayers) ->
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "$posTitle (${posPlayers.size})",
                    color = FplCyan,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.ExtraBold
                )

                posPlayers.forEach { player ->
                    val isMine = player.id in myTeamPlayerIds
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (isMine) FplGreen.copy(alpha = 0.13f) else FplSurface)
                            .border(
                                width = 1.dp,
                                color = if (isMine) FplGreen.copy(alpha = 0.45f) else FplText.copy(alpha = 0.06f),
                                shape = RoundedCornerShape(12.dp)
                            )
                            .clickable { onPlayerClick(player) }
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            TeamKitIcon(
                                teamCode = player.teamCode.takeIf { it > 0 },
                                teamShort = teamShort,
                                isGoalkeeper = player.position == 1,
                                modifier = Modifier.size(32.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = player.name,
                                        color = if (isMine) FplGreen else FplText,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (player.news.isNotBlank()) {
                                        Spacer(modifier = Modifier.width(5.dp))
                                        Text(text = "⚠️", fontSize = 11.sp)
                                    }
                                    if (isMine) {
                                        Spacer(modifier = Modifier.width(5.dp))
                                        Text(
                                            text = "★ IN SQUAD",
                                            color = FplGreen,
                                            fontSize = 8.sp,
                                            fontWeight = FontWeight.ExtraBold
                                        )
                                    }
                                }
                                Text(
                                    text = "Form: ${player.form} • Sel: ${player.ownership}%",
                                    color = FplText.copy(alpha = 0.55f),
                                    fontSize = 10.sp
                                )
                            }
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "£${player.price}m",
                                color = FplCyan,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(FplGreen.copy(alpha = 0.16f))
                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = "${player.totalPoints} pts",
                                    color = FplGreen,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

internal data class SetPieceTaker(
    val order: Int,
    val player: PlayerDto
)

internal data class TeamSetPiecesData(
    val penalties: List<SetPieceTaker>,
    val directFreeKicks: List<SetPieceTaker>,
    val cornersAndIndirect: List<SetPieceTaker>
) {
    val isEmpty: Boolean
        get() = penalties.isEmpty() && directFreeKicks.isEmpty() && cornersAndIndirect.isEmpty()
}

internal fun extractTeamSetPieces(squad: List<PlayerDto>): TeamSetPiecesData {
    fun rankedBy(selector: (PlayerDto) -> Int?): List<SetPieceTaker> =
        squad.mapNotNull { p ->
            val order = selector(p)?.takeIf { it > 0 } ?: return@mapNotNull null
            SetPieceTaker(order = order, player = p)
        }.sortedWith(
            compareBy<SetPieceTaker> { it.order }
                .thenByDescending { it.player.totalPoints }
        )

    return TeamSetPiecesData(
        penalties = rankedBy { it.penaltiesOrder },
        directFreeKicks = rankedBy { it.directFreekicksOrder },
        cornersAndIndirect = rankedBy { it.cornersAndIndirectFreekicksOrder }
    )
}

@Composable
private fun TeamSetPiecesSection(
    teamShort: String,
    setPieces: TeamSetPiecesData,
    notes: List<String>,
    isLoadingNotes: Boolean,
    myTeamPlayerIds: Set<Int>,
    onPlayerClick: (PlayerDto) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (setPieces.isEmpty && !isLoadingNotes && notes.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(FplSurface)
                    .border(1.dp, FplText.copy(alpha = 0.08f), RoundedCornerShape(16.dp))
                    .padding(vertical = 24.dp, horizontal = 16.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Set piece data is not available yet. Pull to refresh to sync latest FPL data.",
                    color = FplText.copy(alpha = 0.65f),
                    fontSize = 12.sp,
                    textAlign = TextAlign.Center
                )
            }
            return
        }

        SetPieceCategoryCard(
            title = "Penalties",
            emoji = "⚽",
            accentColor = FplGreen,
            takers = setPieces.penalties,
            teamShort = teamShort,
            myTeamPlayerIds = myTeamPlayerIds,
            onPlayerClick = onPlayerClick
        )

        SetPieceCategoryCard(
            title = "Direct Free Kicks",
            emoji = "🎯",
            accentColor = FplCyan,
            takers = setPieces.directFreeKicks,
            teamShort = teamShort,
            myTeamPlayerIds = myTeamPlayerIds,
            onPlayerClick = onPlayerClick
        )

        SetPieceCategoryCard(
            title = "Corners & Indirect FKs",
            emoji = "🚩",
            accentColor = FplOrange,
            takers = setPieces.cornersAndIndirect,
            teamShort = teamShort,
            myTeamPlayerIds = myTeamPlayerIds,
            onPlayerClick = onPlayerClick
        )

        if (isLoadingNotes) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(FplSurface)
                    .border(1.dp, FplText.copy(alpha = 0.08f), RoundedCornerShape(16.dp))
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                CircularProgressIndicator(
                    color = FplCyan,
                    strokeWidth = 2.dp,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = "Loading FPL set-piece notes...",
                    color = FplText.copy(alpha = 0.65f),
                    fontSize = 11.sp
                )
            }
        } else if (notes.isNotEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(FplSurface)
                    .border(1.dp, FplCyan.copy(alpha = 0.25f), RoundedCornerShape(16.dp))
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "FPL Scout Notes",
                    color = FplCyan,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.ExtraBold
                )
                notes.forEach { note ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Box(
                            modifier = Modifier
                                .padding(top = 6.dp)
                                .size(5.dp)
                                .clip(CircleShape)
                                .background(FplCyan)
                        )
                        Text(
                            text = note,
                            color = FplText.copy(alpha = 0.82f),
                            fontSize = 11.5.sp,
                            lineHeight = 16.sp,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SetPieceCategoryCard(
    title: String,
    emoji: String,
    accentColor: Color,
    takers: List<SetPieceTaker>,
    teamShort: String,
    myTeamPlayerIds: Set<Int>,
    onPlayerClick: (PlayerDto) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(FplSurface)
            .border(1.dp, accentColor.copy(alpha = 0.28f), RoundedCornerShape(16.dp))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                Text(text = emoji, fontSize = 14.sp)
                Text(
                    text = title,
                    color = accentColor,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }
            if (takers.isNotEmpty()) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(accentColor.copy(alpha = 0.16f))
                        .padding(horizontal = 7.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = "${takers.size} ${if (takers.size == 1) "taker" else "takers"}",
                        color = accentColor,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        if (takers.isEmpty()) {
            Text(
                text = "No takers listed yet",
                color = FplText.copy(alpha = 0.5f),
                fontSize = 11.sp,
                modifier = Modifier.padding(vertical = 4.dp)
            )
        } else {
            takers.forEach { taker ->
                val player = taker.player
                val isFirstChoice = taker.order == 1
                val isMine = player.id in myTeamPlayerIds

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(
                            when {
                                isMine -> FplGreen.copy(alpha = 0.14f)
                                isFirstChoice -> accentColor.copy(alpha = 0.08f)
                                else -> FplDarkBg.copy(alpha = 0.55f)
                            }
                        )
                        .border(
                            width = 1.dp,
                            color = when {
                                isMine -> FplGreen.copy(alpha = 0.45f)
                                isFirstChoice -> accentColor.copy(alpha = 0.32f)
                                else -> FplText.copy(alpha = 0.06f)
                            },
                            shape = RoundedCornerShape(12.dp)
                        )
                        .clickable { onPlayerClick(player) }
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(26.dp)
                                .clip(CircleShape)
                                .background(
                                    if (isFirstChoice) accentColor else FplText.copy(alpha = 0.12f)
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "#${taker.order}",
                                color = if (isFirstChoice) Color.White else FplText.copy(alpha = 0.8f),
                                fontSize = 10.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }

                        Spacer(modifier = Modifier.width(8.dp))

                        TeamKitIcon(
                            teamCode = player.teamCode.takeIf { it > 0 },
                            teamShort = teamShort,
                            isGoalkeeper = player.position == 1,
                            modifier = Modifier.size(30.dp)
                        )

                        Spacer(modifier = Modifier.width(8.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = player.name,
                                    color = if (isMine) FplGreen else FplText,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (player.news.isNotBlank()) {
                                    Spacer(modifier = Modifier.width(5.dp))
                                    Text(text = "⚠️", fontSize = 11.sp)
                                }
                                if (isMine) {
                                    Spacer(modifier = Modifier.width(5.dp))
                                    Text(
                                        text = "★ IN SQUAD",
                                        color = FplGreen,
                                        fontSize = 8.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }
                            }
                            Text(
                                text = "${player.positionName} • £${player.price}m • ${player.totalPoints} pts",
                                color = FplText.copy(alpha = 0.58f),
                                fontSize = 10.sp
                            )
                        }
                    }

                    if (isFirstChoice) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(accentColor.copy(alpha = 0.18f))
                                .padding(horizontal = 7.dp, vertical = 3.dp)
                        ) {
                            Text(
                                text = "1ST",
                                color = accentColor,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun computePremierLeagueStandings(
    fixtures: List<FixtureDto>,
    teamsMap: Map<Int, TeamDto>
): List<TeamStandingRow> {
    if (teamsMap.isEmpty()) return emptyList()

    data class MutableStats(
        var played: Int = 0,
        var won: Int = 0,
        var drawn: Int = 0,
        var lost: Int = 0,
        var gf: Int = 0,
        var ga: Int = 0,
        var points: Int = 0,
        val form: MutableList<String> = mutableListOf()
    )

    val statsMap = teamsMap.keys.associateWith { MutableStats() }

    val completedFixtures = fixtures
        .filter { (it.finished || it.finishedProvisional) && it.teamHScore != null && it.teamAScore != null }
        .sortedWith(compareBy({ it.event ?: 0 }, { it.kickoffTime ?: "" }))

    for (fix in completedFixtures) {
        val hGoals = fix.teamHScore ?: continue
        val aGoals = fix.teamAScore ?: continue
        val hStats = statsMap[fix.teamH]
        val aStats = statsMap[fix.teamA]

        if (hStats != null) {
            hStats.played++
            hStats.gf += hGoals
            hStats.ga += aGoals
            when {
                hGoals > aGoals -> {
                    hStats.won++
                    hStats.points += 3
                    hStats.form.add("W")
                }
                hGoals == aGoals -> {
                    hStats.drawn++
                    hStats.points += 1
                    hStats.form.add("D")
                }
                else -> {
                    hStats.lost++
                    hStats.form.add("L")
                }
            }
        }

        if (aStats != null) {
            aStats.played++
            aStats.gf += aGoals
            aStats.ga += hGoals
            when {
                aGoals > hGoals -> {
                    aStats.won++
                    aStats.points += 3
                    aStats.form.add("W")
                }
                aGoals == hGoals -> {
                    aStats.drawn++
                    aStats.points += 1
                    aStats.form.add("D")
                }
                else -> {
                    aStats.lost++
                    aStats.form.add("L")
                }
            }
        }
    }

    val sorted = teamsMap.values.sortedWith(
        compareByDescending<TeamDto> { statsMap[it.id]?.points ?: 0 }
            .thenByDescending { (statsMap[it.id]?.gf ?: 0) - (statsMap[it.id]?.ga ?: 0) }
            .thenByDescending { statsMap[it.id]?.gf ?: 0 }
            .thenBy { it.name }
    )

    return sorted.mapIndexed { index, teamDto ->
        val s = statsMap[teamDto.id] ?: MutableStats()
        TeamStandingRow(
            rank = index + 1,
            team = teamDto,
            played = s.played,
            won = s.won,
            drawn = s.drawn,
            lost = s.lost,
            gf = s.gf,
            ga = s.ga,
            points = s.points,
            recentForm = s.form.takeLast(5)
        )
    }
}

private val DiamondShape = GenericShape { size, _ ->
    moveTo(size.width / 2f, 0f)
    lineTo(size.width, size.height / 2f)
    lineTo(size.width / 2f, size.height)
    lineTo(0f, size.height / 2f)
    close()
}

@Composable
private fun FormBadge(result: String) {
    val color = when (result) {
        "W" -> FplGreen
        "D" -> Color(0xFF94A3B8)
        else -> FplPink
    }
    val shape: Shape = when (result) {
        "W" -> CircleShape
        "D" -> RoundedCornerShape(5.dp)
        else -> DiamondShape
    }
    Box(
        modifier = Modifier
            .size(24.dp)
            .clip(shape)
            .background(color.copy(alpha = 0.22f))
            .border(1.dp, color, shape),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = result,
            color = color,
            fontSize = 11.sp,
            fontWeight = FontWeight.ExtraBold
        )
    }
}


@Composable
private fun NextMatchCard(
    fixture: FixtureDto,
    teamId: Int,
    teamsMap: Map<Int, TeamDto>,
    onClick: () -> Unit
) {
    val isHome = fixture.teamH == teamId
    val opponent = teamsMap[if (isHome) fixture.teamA else fixture.teamH]
    val difficulty = if (isHome) fixture.teamHDifficulty else fixture.teamADifficulty
    val isLive = fixture.started == true && !fixture.finished && !fixture.finishedProvisional

    val subtitle = remember(fixture.id, fixture.kickoffTime, fixture.teamHScore, fixture.teamAScore) {
        val h = fixture.teamHScore
        val a = fixture.teamAScore
        if (isLive && h != null && a != null) {
            "Score: $h - $a"
        } else {
            val kickoff = parseKickoffMillis(fixture.kickoffTime)
            val abs = formatFixtureTime12h(fixture.kickoffTime)
            if (kickoff != null) "$abs • ${relativeKickoffLabel(kickoff)}" else abs
        }
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(FplSurface)
            .border(
                1.dp,
                (if (isLive) FplGreen else FplCyan).copy(alpha = 0.4f),
                RoundedCornerShape(18.dp)
            )
            .clickable { onClick() }
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f)
        ) {
            TeamBadgeIcon(
                teamCode = opponent?.code,
                teamShort = opponent?.shortName ?: "OPP",
                modifier = Modifier.size(40.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column {
                Text(
                    text = if (isLive) "LIVE NOW" else "NEXT MATCH",
                    color = if (isLive) FplGreen else FplCyan,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    text = "${if (isHome) "vs" else "@"} ${opponent?.name ?: opponent?.shortName ?: "Opponent"}",
                    color = FplText,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    color = FplText.copy(alpha = 0.65f),
                    fontSize = 11.sp
                )
            }
        }

        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(8.dp))
                .background(FdrPalette.bg(difficulty))
                .padding(horizontal = 9.dp, vertical = 4.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "FDR $difficulty",
                color = FdrPalette.text(difficulty),
                fontSize = 11.sp,
                fontWeight = FontWeight.ExtraBold
            )
        }
    }
}

private fun parseKickoffMillis(iso: String?): Long? {
    if (iso.isNullOrBlank()) return null
    return try {
        SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US)
            .apply { timeZone = TimeZone.getTimeZone("UTC") }
            .parse(iso)?.time
    } catch (_: Exception) {
        null
    }
}

private fun relativeKickoffLabel(kickoffMillis: Long): String {
    val diff = kickoffMillis - System.currentTimeMillis()
    if (diff <= 0) return "starting soon"
    val minutes = diff / 60_000
    val hours = minutes / 60
    val days = hours / 24
    return when {
        days >= 1 -> "in ${days}d ${hours % 24}h"
        hours >= 1 -> "in ${hours}h ${minutes % 60}m"
        else -> "in ${minutes}m"
    }
}