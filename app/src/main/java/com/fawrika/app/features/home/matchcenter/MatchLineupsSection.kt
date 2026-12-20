package com.fawrika.app.features.home.matchcenter

import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fawrika.app.core.data.LineupSlot
import com.fawrika.app.core.data.OfficialLineupRepository
import com.fawrika.app.core.data.OfficialMatchLineupResult
import com.fawrika.app.core.designsystem.PlayerKitOrPhoto
import com.fawrika.app.core.designsystem.TeamKitIcon
import com.fawrika.app.core.model.FixtureDto
import com.fawrika.app.core.model.PlayerDto
import com.fawrika.app.core.model.TeamDto
import com.fawrika.app.core.designsystem.FplCyan
import com.fawrika.app.core.designsystem.FplDarkBg
import com.fawrika.app.core.designsystem.FplGreen
import com.fawrika.app.core.designsystem.FplPurple
import com.fawrika.app.core.designsystem.FplSurface
import com.fawrika.app.core.designsystem.FplText
import com.fawrika.app.core.localization.tr
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
internal fun MatchOfficialLineupsSection(
    fixture: FixtureDto,
    homeTeam: TeamDto?,
    awayTeam: TeamDto?,
    playersById: Map<Int, PlayerDto>,
    myTeamPlayerIds: Set<Int>,
    showHomeLineup: Boolean,
    onToggleTeamLineup: (Boolean) -> Unit,
    onPlayerClick: (PlayerDto) -> Unit
) {
    val allPlayersList = remember(playersById) { playersById.values.toList() }
    var lineupResult by remember(fixture.id) {
        mutableStateOf<OfficialMatchLineupResult?>(null)
    }
    var isLoadingLineup by remember(fixture.id) { mutableStateOf(true) }

    LaunchedEffect(fixture.id, homeTeam, awayTeam, allPlayersList) {
        isLoadingLineup = true
        do {
            lineupResult = OfficialLineupRepository.getOfficialLineup(
                fixture = fixture,
                homeTeam = homeTeam,
                awayTeam = awayTeam,
                allPlayers = allPlayersList
            )
            isLoadingLineup = false
            if (lineupResult?.isOfficial == true || fixture.finished) break
            delay(60_000L)
        } while (true)
    }

    val pagerState = rememberPagerState(
        initialPage = if (showHomeLineup) 0 else 1,
        pageCount = { 2 }
    )
    val scope = rememberCoroutineScope()

    LaunchedEffect(showHomeLineup) {
        val targetPage = if (showHomeLineup) 0 else 1
        if (pagerState.currentPage != targetPage) {
            pagerState.animateScrollToPage(targetPage)
        }
    }

    LaunchedEffect(pagerState.currentPage) {
        val isHome = pagerState.currentPage == 0
        if (isHome != showHomeLineup) {
            onToggleTeamLineup(isHome)
        }
    }

    val homeFallbackPool = remember(allPlayersList, homeTeam?.code) {
        allPlayersList
            .filter { it.teamCode == homeTeam?.code }
            .sortedByDescending { it.totalPoints }
    }
    val awayFallbackPool = remember(allPlayersList, awayTeam?.code) {
        allPlayersList
            .filter { it.teamCode == awayTeam?.code }
            .sortedByDescending { it.totalPoints }
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        LineupTeamToggleBar(
            homeLabel = homeTeam?.name ?: tr("تشكيلة الأرض", "Home XI"),
            awayLabel = awayTeam?.name ?: tr("تشكيلة الضيف", "Away XI"),
            showHomeLineup = pagerState.currentPage == 0,
            onToggleTeamLineup = { isHome ->
                onToggleTeamLineup(isHome)
                scope.launch { pagerState.animateScrollToPage(if (isHome) 0 else 1) }
            }
        )

        if (isLoadingLineup) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(280.dp),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = FplGreen)
            }
            return@Column
        }

        val result = lineupResult
        val probableAmber = Color(0xFFFFB703)

        HorizontalPager(
            state = pagerState,
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top
        ) { page ->
            val isHomePage = page == 0
            val activeTeam = if (isHomePage) homeTeam else awayTeam

            if (result?.isOfficial == true) {
                val starters = if (isHomePage) result.homeStarters else result.awayStarters
                val subs = if (isHomePage) result.homeSubs else result.awaySubs
                val formation = if (isHomePage) result.homeFormation else result.awayFormation
                val slots = (if (isHomePage) result.homeSlots else result.awaySlots).orEmpty()

                val teamTag = activeTeam?.shortName ?: tr("رسمي", "Official")
                val formTag = formation?.let { " ($it)" } ?: ""
                LineupDisplayContent(
                    title = tr("تشكيلة $teamTag$formTag", "$teamTag Line-up$formTag"),
                    titleColor = FplGreen,
                    badgeText = tr("تشكيلة رسمية ✓", "OFFICIAL XI ✓"),
                    badgeBg = FplGreen,
                    badgeFg = FplPurple,
                    badgeBorderColor = null,
                    starters = starters,
                    subs = subs,
                    team = activeTeam,
                    myTeamPlayerIds = myTeamPlayerIds,
                    slots = slots,
                    formation = formation,
                    approximateNote = tr(
                        "مراكز تقريبية (خطة اللعب الدقيقة غير متاحة)",
                        "Approximate positions (exact formation slots unavailable)"
                    ),
                    onPlayerClick = onPlayerClick
                )
            } else {
                val fallbackPool = if (isHomePage) homeFallbackPool else awayFallbackPool
                val teamTag = activeTeam?.shortName ?: tr("متوقعة", "Probable")

                LineupDisplayContent(
                    title = tr("تشكيلة $teamTag المتوقعة", "$teamTag Line-up"),
                    titleColor = FplCyan,
                    badgeText = tr("تشكيلة متوقعة", "PROBABLE XI"),
                    badgeBg = FplDarkBg,
                    badgeFg = probableAmber,
                    badgeBorderColor = probableAmber,
                    starters = fallbackPool.take(11),
                    subs = fallbackPool.drop(11).take(7),
                    team = activeTeam,
                    myTeamPlayerIds = myTeamPlayerIds,
                    slots = emptyMap(),
                    formation = null,
                    approximateNote = tr(
                        "مراكز تقريبية (تشكيلة متوقعة وليست رسمية)",
                        "Approximate positions (probable XI, not an official formation)"
                    ),
                    onPlayerClick = onPlayerClick
                )
            }
        }
    }
}

@Composable
private fun LineupTeamToggleBar(
    homeLabel: String,
    awayLabel: String,
    showHomeLineup: Boolean,
    onToggleTeamLineup: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(FplSurface)
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        LineupTeamToggleTab(
            label = homeLabel,
            isSelected = showHomeLineup,
            selectedBg = FplGreen,
            onClick = { onToggleTeamLineup(true) },
            modifier = Modifier.weight(1f)
        )
        LineupTeamToggleTab(
            label = awayLabel,
            isSelected = !showHomeLineup,
            selectedBg = FplCyan,
            onClick = { onToggleTeamLineup(false) },
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun LineupTeamToggleTab(
    label: String,
    isSelected: Boolean,
    selectedBg: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(if (isSelected) selectedBg else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = if (isSelected) FplPurple else FplText,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 12.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun LineupDisplayContent(
    title: String,
    titleColor: Color,
    badgeText: String,
    badgeBg: Color,
    badgeFg: Color,
    badgeBorderColor: Color?,
    starters: List<PlayerDto>,
    subs: List<PlayerDto>,
    team: TeamDto?,
    myTeamPlayerIds: Set<Int>,
    slots: Map<Int, LineupSlot>,
    formation: String?,
    approximateNote: String,
    onPlayerClick: (PlayerDto) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = title,
                color = titleColor,
                fontSize = 13.sp,
                fontWeight = FontWeight.ExtraBold
            )
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(badgeBg)
                    .then(
                        if (badgeBorderColor != null) {
                            Modifier.border(1.dp, badgeBorderColor, RoundedCornerShape(6.dp))
                        } else {
                            Modifier
                        }
                    )
                    .padding(horizontal = 8.dp, vertical = 3.dp)
            ) {
                Text(
                    text = badgeText,
                    color = badgeFg,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }
        }

        LineupPitchView(
            starters = starters,
            team = team,
            myTeamPlayerIds = myTeamPlayerIds,
            onPlayerClick = onPlayerClick,
            slots = slots,
            formation = formation,
            approximateNote = approximateNote
        )

        if (subs.isNotEmpty()) {
            LineupBenchCard(
                benchPlayers = subs,
                team = team,
                myTeamPlayerIds = myTeamPlayerIds,
                onPlayerClick = onPlayerClick
            )
        }
    }
}

private fun slotDepth(abbr: String): Int? = when (abbr) {
    "CD", "CD-L", "CD-R", "LB", "RB", "LWB", "RWB", "SW" -> 1
    "DM", "DM-L", "DM-R" -> 2
    "CM", "CM-L", "CM-R", "LM", "RM" -> 3
    "AM", "AM-L", "AM-R" -> 4
    "CF", "CF-L", "CF-R", "LF", "RF" -> 5
    "F" -> 6
    else -> null
}

private fun slotLateral(abbr: String): Int = when {
    abbr == "RB" || abbr == "RM" || abbr == "RF" || abbr == "RWB" -> 0
    abbr.endsWith("-R") -> 1
    abbr == "LB" || abbr == "LM" || abbr == "LF" || abbr == "LWB" -> 4
    abbr.endsWith("-L") -> 3
    else -> 2
}

private fun lineupRowsFromSlots(
    starters: List<PlayerDto>,
    slots: Map<Int, LineupSlot>,
    formation: String?
): List<List<PlayerDto>>? {
    if (formation.isNullOrBlank() || starters.size != 11) return null
    val tokens = formation.split("-").map { it.trim() }
    val counts = tokens.mapNotNull { it.toIntOrNull() }
    if (counts.size != tokens.size || counts.size !in 3..6) return null
    if (counts.any { it <= 0 } || counts.sum() != 10) return null
    if (starters.any { slots[it.id] == null }) return null

    val gk = starters.filter { slots[it.id]?.abbreviation == "G" }
    if (gk.size != 1) return null
    val outfield = starters.filter { slots[it.id]?.abbreviation != "G" }
    if (outfield.any { slotDepth(slots[it.id]!!.abbreviation) == null }) return null

    val sorted = outfield.sortedWith(
        compareBy<PlayerDto>(
            { slotDepth(slots[it.id]!!.abbreviation)!! },
            { slots[it.id]!!.place }
        )
    )

    val rows = mutableListOf(gk)
    var start = 0
    for ((lineIndex, n) in counts.withIndex()) {
        if (lineIndex > 0 &&
            slotDepth(slots[sorted[start - 1].id]!!.abbreviation)!! >=
            slotDepth(slots[sorted[start].id]!!.abbreviation)!!
        ) return null
        rows.add(
            sorted.subList(start, start + n).sortedWith(
                compareBy<PlayerDto>(
                    { slotLateral(slots[it.id]!!.abbreviation) },
                    { slots[it.id]!!.place }
                )
            )
        )
        start += n
    }
    return rows
}

@Composable
private fun LineupPitchView(
    starters: List<PlayerDto>,
    team: TeamDto?,
    myTeamPlayerIds: Set<Int>,
    onPlayerClick: (PlayerDto) -> Unit,
    slots: Map<Int, LineupSlot> = emptyMap(),
    formation: String? = null,
    approximateNote: String = "Approximate positions (exact formation slots unavailable)"
) {
    val slotRows = remember(starters, slots, formation) {
        lineupRowsFromSlots(starters, slots, formation)
    }
    val isExactFormation = slotRows != null
    val rows: List<List<PlayerDto>> = slotRows ?: remember(starters) {
        listOf(
            starters.filter { it.position == 1 },
            starters.filter { it.position == 2 },
            starters.filter { it.position == 3 },
            starters.filter { it.position == 4 }
        )
    }

    val grassDark = Color(0xFF14532D)
    val grassLight = Color(0xFF1B6B38)
    val lineColor = Color.White.copy(alpha = 0.55f)

    Column {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(440.dp)
                .clip(RoundedCornerShape(22.dp))
                .background(grassDark)
                .border(2.dp, Color.White.copy(alpha = 0.35f), RoundedCornerShape(22.dp))
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val stripes = 10
                val stripeH = size.height / stripes
                for (i in 0 until stripes) {
                    if (i % 2 == 1) {
                        drawRect(
                            color = grassLight,
                            topLeft = Offset(0f, i * stripeH),
                            size = Size(size.width, stripeH)
                        )
                    }
                }

                val strokeWidth = 3f
                drawLine(lineColor, Offset(0f, size.height / 2), Offset(size.width, size.height / 2), strokeWidth)
                drawCircle(lineColor, 100f, Offset(size.width / 2, size.height / 2), style = Stroke(strokeWidth))

                val rectWidth = size.width * 0.54f
                val rectX = (size.width - rectWidth) / 2f
                drawRect(lineColor, Offset(rectX, 0f), Size(rectWidth, 120f), style = Stroke(strokeWidth))
                drawRect(lineColor, Offset(rectX, size.height - 120f), Size(rectWidth, 120f), style = Stroke(strokeWidth))
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(vertical = 12.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                rows.forEach { rowPlayers ->
                    LineupPitchRow(rowPlayers, team, myTeamPlayerIds, onPlayerClick)
                }
            }
        }

        if (!isExactFormation) {
            Text(
                text = approximateNote,
                color = FplText.copy(alpha = 0.65f),
                fontSize = 10.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(top = 6.dp, start = 4.dp)
            )
        }
    }
}

@Composable
private fun LineupPitchRow(
    rowPlayers: List<PlayerDto>,
    team: TeamDto?,
    myTeamPlayerIds: Set<Int>,
    onPlayerClick: (PlayerDto) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically
    ) {
        rowPlayers.forEach { player ->
            val isMine = player.id in myTeamPlayerIds
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .width(if (rowPlayers.size >= 5) 58.dp else 66.dp)
                    .clickable { onPlayerClick(player) }
            ) {
                PlayerKitOrPhoto(
                    playerCode = player.code,
                    teamCode = player.teamCode.takeIf { it > 0 } ?: team?.code,
                    teamShort = team?.shortName ?: "PL",
                    isGoalkeeper = player.position == 1,
                    modifier = Modifier.size(38.dp)
                )

                Spacer(modifier = Modifier.height(3.dp))

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(6.dp))
                        .background(if (isMine) FplGreen else FplSurface)
                        .padding(horizontal = 2.dp, vertical = 2.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = player.name,
                        color = if (isMine) FplPurple else FplText,
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}

@Composable
private fun LineupBenchCard(
    benchPlayers: List<PlayerDto>,
    team: TeamDto?,
    myTeamPlayerIds: Set<Int>,
    onPlayerClick: (PlayerDto) -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = FplSurface)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(
                text = tr("دكة البدلاء (${benchPlayers.size})", "Substitutes Bench (${benchPlayers.size})"),
                color = FplText.copy(alpha = 0.7f),
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(bottom = 8.dp)
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                benchPlayers.forEach { player ->
                    val isMine = player.id in myTeamPlayerIds
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .width(68.dp)
                            .clickable { onPlayerClick(player) }
                    ) {
                        TeamKitIcon(
                            teamCode = player.teamCode.takeIf { it > 0 } ?: team?.code,
                            teamShort = team?.shortName ?: "PL",
                            isGoalkeeper = player.position == 1,
                            modifier = Modifier.size(36.dp)
                        )
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            text = player.name,
                            color = if (isMine) FplGreen else FplText,
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }
    }
}
