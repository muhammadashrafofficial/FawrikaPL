package com.fawrika.app.features.home.cards

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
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
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fawrika.app.core.data.FixturesRepository
import com.fawrika.app.core.data.SetPieceNotesRepository
import com.fawrika.app.core.designsystem.FdrPalette
import com.fawrika.app.core.designsystem.FplCyan
import com.fawrika.app.core.designsystem.FplDarkBg
import com.fawrika.app.core.designsystem.FplGreen
import com.fawrika.app.core.designsystem.FplPink
import com.fawrika.app.core.designsystem.FplPurple
import com.fawrika.app.core.designsystem.FplSurface
import com.fawrika.app.core.designsystem.FplText
import com.fawrika.app.core.designsystem.TeamBadgeIcon
import com.fawrika.app.core.localization.AppLanguage
import com.fawrika.app.core.localization.LocalAppLanguage
import com.fawrika.app.core.localization.tr
import com.fawrika.app.core.model.FixtureDto
import com.fawrika.app.core.model.PlayerDto
import com.fawrika.app.core.model.TeamDto
import com.fawrika.app.features.home.matchcenter.formatFixtureTime12h
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone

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
    val pagerState = rememberPagerState(initialPage = 0, pageCount = { 4 })
    val scope = rememberCoroutineScope()
    val selectedTab = pagerState.currentPage

    LaunchedEffect(team.id) {
        pagerState.scrollToPage(0)
    }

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

    val teamCleanSheets = remember(allSeasonFixtures, team.id) {
        allSeasonFixtures.count { fix ->
            (fix.finished || fix.finishedProvisional) &&
                ((fix.teamH == team.id && fix.teamAScore == 0) ||
                    (fix.teamA == team.id && fix.teamHScore == 0))
        }
    }

    val teamTotalXg = remember(teamSquad) {
        teamSquad.sumOf { it.expectedGoals.toDoubleOrNull() ?: 0.0 }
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
                        contentDescription = if (canGoBack) tr("رجوع", "Back") else tr("إغلاق", "Close"),
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                }

                Text(
                    text = tr("ملف النادي", "Club Profile"),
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
                            contentDescription = tr("إغلاق", "Close"),
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                } else {
                    Spacer(modifier = Modifier.size(38.dp))
                }
            }

            // 2. هيدر النادي بالأسلوب الرياضي النظيف (علامة مائية شفافة + معلومات أساسية + الفورمة)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color(0xFF1A1233),
                                FplSurface.copy(alpha = 0.92f),
                                FplDarkBg
                            )
                        )
                    )
                    .border(1.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(24.dp))
            ) {
                // علامة مائية شفافة لشعار النادي في الخلفية
                TeamBadgeIcon(
                    teamCode = resolvedTeam.code,
                    teamShort = resolvedTeam.shortName,
                    modifier = Modifier
                        .size(138.dp)
                        .align(Alignment.TopEnd)
                        .offset(x = 24.dp, y = (-12).dp)
                        .alpha(0.11f)
                )

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TeamBadgeIcon(
                            teamCode = resolvedTeam.code,
                            teamShort = resolvedTeam.shortName,
                            modifier = Modifier.size(66.dp)
                        )

                        Spacer(modifier = Modifier.width(14.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = resolvedTeam.name,
                                color = FplText,
                                fontSize = 22.sp,
                                fontWeight = FontWeight.Black,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(Color.White.copy(alpha = 0.09f))
                                        .border(0.8.dp, Color.White.copy(alpha = 0.16f), CircleShape)
                                        .padding(horizontal = 10.dp, vertical = 3.dp)
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Box(
                                            modifier = Modifier
                                                .size(6.dp)
                                                .clip(CircleShape)
                                                .background(FplCyan)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = if (currentTeamStanding != null) {
                                                tr(
                                                    "المركز #${currentTeamStanding.rank} • ${currentTeamStanding.points} نقطة",
                                                    "#${currentTeamStanding.rank} • ${currentTeamStanding.points} pts"
                                                )
                                            } else {
                                                tr("الدوري الإنجليزي", "Premier League")
                                            },
                                            color = FplText,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.ExtraBold
                                        )
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(5.dp))
                            Text(
                                text = if (currentTeamStanding != null) {
                                    tr(
                                        "الدوري الإنجليزي الممتاز • ${currentTeamStanding.played} مباراة",
                                        "Premier League • ${currentTeamStanding.played} played"
                                    )
                                } else {
                                    tr("الدوري الإنجليزي الممتاز", "Premier League")
                                },
                                color = FplText.copy(alpha = 0.55f),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }

                    // شريط أرقام الموسم الأفقي (GF | GA | xG | CS)
                    if (currentTeamStanding != null) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(FplDarkBg.copy(alpha = 0.62f))
                                .border(1.dp, Color.White.copy(alpha = 0.07f), RoundedCornerShape(14.dp))
                                .padding(vertical = 10.dp, horizontal = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            EditorialSeasonStat(
                                label = tr("له (GF)", "GF"),
                                value = "${currentTeamStanding.gf}",
                                modifier = Modifier.weight(1f)
                            )
                            Box(modifier = Modifier.width(1.dp).height(26.dp).background(Color.White.copy(alpha = 0.1f)))
                            EditorialSeasonStat(
                                label = tr("عليه (GA)", "GA"),
                                value = "${currentTeamStanding.ga}",
                                modifier = Modifier.weight(1f)
                            )
                            Box(modifier = Modifier.width(1.dp).height(26.dp).background(Color.White.copy(alpha = 0.1f)))
                            EditorialSeasonStat(
                                label = "xG",
                                value = String.format(Locale.US, "%.1f", teamTotalXg),
                                modifier = Modifier.weight(1f)
                            )
                            Box(modifier = Modifier.width(1.dp).height(26.dp).background(Color.White.copy(alpha = 0.1f)))
                            EditorialSeasonStat(
                                label = tr("شباك (CS)", "CS"),
                                value = "$teamCleanSheets",
                                valueColor = FplGreen,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    // شريط آخر 5 نتائج (Form)
                    if (currentTeamStanding != null && currentTeamStanding.recentForm.isNotEmpty()) {
                        HorizontalDivider(color = Color.White.copy(alpha = 0.07f))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = tr("الفورمة الأخيرة", "Recent Form"),
                                color = FplText.copy(alpha = 0.65f),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                currentTeamStanding.recentForm.forEach { res ->
                                    FormBadge(res)
                                }
                            }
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
                    onClick = { scope.launch { pagerState.animateScrollToPage(0) } }
                )
            }

            // 3. التابات الأربعة داخل كبسولة نظيفة (Fixtures | Table | Squad | Set Pieces)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(CircleShape)
                    .background(FplSurface)
                    .border(1.dp, Color.White.copy(alpha = 0.08f), CircleShape)
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                TeamProfilePillTab(
                    title = tr("المباريات", "Fixtures"),
                    isSelected = selectedTab == 0,
                    onClick = { scope.launch { pagerState.animateScrollToPage(0) } },
                    modifier = Modifier.weight(1f)
                )
                TeamProfilePillTab(
                    title = tr("الترتيب", "Table"),
                    isSelected = selectedTab == 1,
                    onClick = { scope.launch { pagerState.animateScrollToPage(1) } },
                    modifier = Modifier.weight(1f)
                )
                TeamProfilePillTab(
                    title = tr("التشكيلة", "Squad"),
                    isSelected = selectedTab == 2,
                    onClick = { scope.launch { pagerState.animateScrollToPage(2) } },
                    modifier = Modifier.weight(1f)
                )
                TeamProfilePillTab(
                    title = tr("الكرات الثابتة", "Set Pieces"),
                    isSelected = selectedTab == 3,
                    onClick = { scope.launch { pagerState.animateScrollToPage(3) } },
                    modifier = Modifier.weight(1f)
                )
            }

            // 4. محتوى التاب المختار مع التنقل بالسحب
            HorizontalPager(
                state = pagerState,
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top
            ) { page ->
                if (isLoading && (page == 0 || page == 1)) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(140.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = FplGreen, strokeWidth = 2.5.dp)
                    }
                } else {
                    when (page) {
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
}

@Composable
private fun EditorialSeasonStat(
    label: String,
    value: String,
    valueColor: Color = FplText,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = label,
            color = FplText.copy(alpha = 0.55f),
            fontSize = 10.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1
        )
        Spacer(modifier = Modifier.height(3.dp))
        Text(
            text = value,
            color = valueColor,
            fontSize = 16.sp,
            fontWeight = FontWeight.Black,
            maxLines = 1
        )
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
            .height(34.dp)
            .clip(CircleShape)
            .background(if (isSelected) FplGreen else Color.Transparent)
            .clickable { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = title,
            color = if (isSelected) FplPurple else FplText.copy(alpha = 0.7f),
            fontSize = 11.sp,
            fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.SemiBold,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 4.dp)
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

    val isArabic = LocalAppLanguage.current == AppLanguage.ARABIC
    val subtitle = remember(fixture.id, fixture.kickoffTime, fixture.teamHScore, fixture.teamAScore, isArabic) {
        val h = fixture.teamHScore
        val a = fixture.teamAScore
        if (isLive && h != null && a != null) {
            if (isArabic) "النتيجة: $h - $a" else "Score: $h - $a"
        } else {
            val kickoff = parseKickoffMillis(fixture.kickoffTime)
            val abs = formatFixtureTime12h(fixture.kickoffTime)
            if (kickoff != null) "$abs • ${relativeKickoffLabel(kickoff, isArabic)}" else abs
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
                    text = if (isLive) tr("مباشر الآن", "LIVE NOW") else tr("المباراة القادمة", "NEXT MATCH"),
                    color = if (isLive) FplGreen else FplCyan,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    text = "${if (isHome) "vs" else "@"} ${opponent?.name ?: opponent?.shortName ?: tr("الخصم", "Opponent")}",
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

private fun parseKickoffMillis(iso: String?): Long? =
    if (iso.isNullOrBlank()) null
    else try {
        SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US)
            .apply { timeZone = TimeZone.getTimeZone("UTC") }
            .parse(iso)?.time
    } catch (_: Exception) {
        null
    }

private fun relativeKickoffLabel(kickoffMillis: Long, isArabic: Boolean): String {
    val diff = kickoffMillis - System.currentTimeMillis()
    if (diff <= 0) return if (isArabic) "تبدأ قريباً" else "starting soon"
    val minutes = diff / 60_000
    val hours = minutes / 60
    val days = hours / 24
    return if (isArabic) {
        when {
            days >= 1 -> "بعد ${days}ي ${hours % 24}س"
            hours >= 1 -> "بعد ${hours}س ${minutes % 60}د"
            else -> "بعد ${minutes}د"
        }
    } else {
        when {
            days >= 1 -> "in ${days}d ${hours % 24}h"
            hours >= 1 -> "in ${hours}h ${minutes % 60}m"
            else -> "in ${minutes}m"
        }
    }
}
