package com.fawrika.app.features.home.cards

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fawrika.app.core.data.FixturesRepository
import com.fawrika.app.core.designsystem.FdrPalette
import com.fawrika.app.core.designsystem.TeamKitIcon
import com.fawrika.app.core.localization.LocalAppStrings
import com.fawrika.app.core.localization.tr
import com.fawrika.app.core.model.FixtureDto
import com.fawrika.app.core.model.PlayerDto
import com.fawrika.app.core.model.TeamDto
import com.fawrika.app.core.designsystem.FplCyan
import com.fawrika.app.core.designsystem.FplDarkBg
import com.fawrika.app.core.designsystem.FplGreen
import com.fawrika.app.core.designsystem.FplOrange
import com.fawrika.app.core.designsystem.FplPurple
import com.fawrika.app.core.designsystem.FplSurface
import com.fawrika.app.core.designsystem.FplText
import kotlinx.coroutines.launch
import kotlin.coroutines.cancellation.CancellationException

private data class CaptainCandidateUi(
    val player: PlayerDto,
    val score: Int,
    val opponentLabel: String,
    val difficulty: Int,
    val tag: String,
    val isInMyTeam: Boolean,
    val reason: String
)

@Composable
fun CaptainRadarCard(
    players: List<PlayerDto>,
    teamsMap: Map<Int, TeamDto>,
    currentGwId: Int = 1,
    targetGwId: Int? = null,
    myTeamPlayerIds: Set<Int> = emptySet(),
    onPlayerClick: (PlayerDto) -> Unit
) {
    val strings = LocalAppStrings.current
    val hasMyTeam = myTeamPlayerIds.isNotEmpty()
    val pagerState = rememberPagerState(initialPage = 0, pageCount = { if (hasMyTeam) 2 else 1 })
    val pagerScope = rememberCoroutineScope()
    var upcomingFixtures by remember { mutableStateOf<List<FixtureDto>>(emptyList()) }
     var fixturesLoaded by remember { mutableStateOf(false) }
    val targetGw = (targetGwId ?: currentGwId).coerceIn(1, 38)

    LaunchedEffect(targetGw) {
        fixturesLoaded = false
        try {
            upcomingFixtures = FixturesRepository.getGameweek(targetGw, force = false)
            fixturesLoaded = true
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
        }
    }

    val matchesByTeam = remember(upcomingFixtures, teamsMap) {
        val map = mutableMapOf<Int, MutableList<Triple<String, Boolean, Int>>>()
        for (f in upcomingFixtures) {
            val oppForHome = teamsMap[f.teamA]?.shortName ?: "OPP"
            val oppForAway = teamsMap[f.teamH]?.shortName ?: "OPP"
            map.getOrPut(f.teamH) { mutableListOf() }
                .add(Triple(oppForHome, true, f.teamHDifficulty))
            map.getOrPut(f.teamA) { mutableListOf() }
                .add(Triple(oppForAway, false, f.teamADifficulty))
        }
        map
    }

    val (allTopCaptains, myTeamTopCaptains) = remember(players, matchesByTeam, upcomingFixtures, myTeamPlayerIds, fixturesLoaded) {
        if (!fixturesLoaded) return@remember emptyList<CaptainCandidateUi>() to emptyList<CaptainCandidateUi>()

        if (upcomingFixtures.isEmpty() || upcomingFixtures.all { it.finished || it.finishedProvisional }) {
            return@remember emptyList<CaptainCandidateUi>() to emptyList<CaptainCandidateUi>()
        }
        val hasFixtureData = true

        class Scored(
            val player: PlayerDto,
            val raw: Double,
            val label: String,
            val difficulty: Int,
            val reason: String
        )

        fun buildTopList(onlyMine: Boolean): List<CaptainCandidateUi> {
            val pool = players
                .asSequence()
                .filter { it.status == "a" && it.minutes >= 180 }
                .filter { !onlyMine || myTeamPlayerIds.isEmpty() || it.id in myTeamPlayerIds }
            .mapNotNull { player ->
                val matches = matchesByTeam[player.teamId].orEmpty()

                if (hasFixtureData && matches.isEmpty()) return@mapNotNull null

                val formVal = player.form.toDoubleOrNull() ?: 0.0
                val ppgVal = player.pointsPerGame.toDoubleOrNull() ?: 0.0
                val xgiVal = player.expectedGoalInvolvements.toDoubleOrNull() ?: 0.0
                val ictVal = player.ictIndex.toDoubleOrNull() ?: 0.0

                val base = (formVal * 9.5) +
                        (ppgVal * 6.0) +
                        (xgiVal * 3.2) +
                        (ictVal * 0.08) +
                        ((player.goalsScored + player.assists) * 1.4)

                fun matchFactor(m: Triple<String, Boolean, Int>): Double {
                    val fdr = when (m.third) {
                        1 -> 1.25
                        2 -> 1.15
                        3 -> 1.00
                        4 -> 0.85
                        else -> 0.72
                    }
                    return fdr * (if (m.second) 1.10 else 0.96)
                }

                val raw = matches.sumOf { base * matchFactor(it) }

                val label = matches.joinToString("+") { "${it.first}(${if (it.second) "H" else "A"})" }
                val difficulty = matches.map { it.third }.average().let { Math.round(it).toInt() }.coerceIn(1, 5)

                val reasons = mutableListOf<String>()
                if (matches.size > 1) reasons += "DGW"
                if (formVal >= 6.0) reasons += "Strong form"
                if (matches.isNotEmpty() && matches.map { it.third }.average() <= 2.5) reasons += "Easy fixture"
                if (matches.size == 1 && matches[0].second) reasons += "Home"
                if (xgiVal >= 3.0) reasons += "High xGI"
                if (reasons.isEmpty()) reasons += "Steady returns"

                Scored(player, raw, label, difficulty, reasons.take(2).joinToString(" • "))
            }

            .sortedWith(
                compareByDescending<Scored> { it.raw }
                    .thenByDescending { it.player.pointsPerGame.toDoubleOrNull() ?: 0.0 }
                    .thenBy { it.player.id }
            )
            .take(3)
            .toList()

        return pool.mapIndexed { idx, s ->
            val player = s.player
            val ownershipVal = player.ownership.toDoubleOrNull() ?: 0.0
            val tag = when {
                idx == 0 -> "TOP PICK"
                ownershipVal < 15.0 -> "DIFF ${ownershipVal.toInt()}%"
                else -> "SAFE ${ownershipVal.toInt()}%"
            }
            CaptainCandidateUi(
                player = player,

                score = s.raw.toInt().coerceIn(50, 99),
                opponentLabel = s.label,
                difficulty = s.difficulty,
                tag = tag,
                isInMyTeam = player.id in myTeamPlayerIds,
                reason = s.reason
                )
            }
        }

        buildTopList(false) to if (myTeamPlayerIds.isNotEmpty()) buildTopList(true) else emptyList()
    }

    if (allTopCaptains.isEmpty()) return

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = FplSurface)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Star,
                        contentDescription = null,
                        tint = FplGreen,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Column {
                        Text(
                            text = strings.captainRadarTitle,
                            color = FplText,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            text = strings.captainRadarSubtitle,
                            color = FplCyan,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                if (hasMyTeam) {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(FplDarkBg)
                            .padding(2.dp),
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        listOf(0 to "All", 1 to "My Team").forEach { (pageIndex, label) ->
                            val active = pagerState.currentPage == pageIndex
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (active) FplGreen else Color.Transparent)
                                    .clickable { pagerScope.launch { pagerState.animateScrollToPage(pageIndex) } }
                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = label,
                                    color = if (active) FplPurple else FplText.copy(alpha = 0.7f),
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            HorizontalPager(
                state = pagerState,
                modifier = Modifier.fillMaxWidth(),
                pageSpacing = 10.dp,
                verticalAlignment = Alignment.Top
            ) { page ->
                val pageCaptains = if (page == 0) allTopCaptains else myTeamTopCaptains
                if (pageCaptains.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(FplDarkBg.copy(alpha = 0.75f))
                            .padding(vertical = 24.dp, horizontal = 12.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = tr("لا يوجد لاعبون متاحون من فريقك لهذه الجولة", "No eligible players from your squad this GW"),
                            color = FplText.copy(alpha = 0.7f),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        pageCaptains.forEachIndexed { index, candidate ->
                    val player = candidate.player
                    val team = teamsMap[player.teamId]
                    val rankBadgeColor = when (index) {
                        0 -> FplGreen
                        1 -> FplCyan
                        else -> FplOrange
                    }
                    val fdrBg = FdrPalette.bg(candidate.difficulty)
                    val fdrFg = FdrPalette.text(candidate.difficulty)

                    val shortReason = candidate.reason.substringBefore(" • ").let { r ->
                        when (r) {
                            "Strong form" -> "FORM+"
                            "Easy fixture" -> "EASY"
                            "High xGI" -> "xGI+"
                            "Steady returns" -> "STEADY"
                            else -> r.uppercase()
                        }
                    }

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(14.dp))
                            .background(FplDarkBg.copy(alpha = 0.88f))
                            .border(
                                width = if (index == 0) 1.5.dp else 1.dp,
                                color = rankBadgeColor.copy(alpha = if (index == 0) 0.88f else 0.52f),
                                shape = RoundedCornerShape(14.dp)
                            )
                            .clickable { onPlayerClick(player) }
                    ) {
                        // النصف العلوي: التقييم الكبير + التصنيف على اليسار، والقميص على اليمين
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    Brush.verticalGradient(
                                        colors = listOf(
                                            rankBadgeColor.copy(alpha = 0.22f),
                                            rankBadgeColor.copy(alpha = 0.04f)
                                        )
                                    )
                                )
                                .padding(horizontal = 7.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                horizontalAlignment = Alignment.Start
                            ) {
                                Text(
                                    text = "${candidate.score}",
                                    color = Color.White,
                                    fontSize = 22.sp,
                                    lineHeight = 22.sp,
                                    fontWeight = FontWeight.Black,
                                    maxLines = 1,
                                    style = TextStyle(
                                        platformStyle = PlatformTextStyle(
                                            includeFontPadding = false
                                        )
                                    )
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Box(
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(rankBadgeColor.copy(alpha = 0.18f))
                                        .border(
                                            width = 0.6.dp,
                                            color = rankBadgeColor.copy(alpha = 0.45f),
                                            shape = CircleShape
                                        )
                                        .padding(horizontal = 5.dp, vertical = 1.5.dp)
                                ) {
                                    Text(
                                        text = candidate.tag,
                                        color = rankBadgeColor,
                                        fontSize = 7.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }

                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .background(
                                        Brush.radialGradient(
                                            colors = listOf(
                                                rankBadgeColor.copy(alpha = 0.26f),
                                                Color.Transparent
                                            )
                                        )
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                TeamKitIcon(
                                    teamCode = team?.code,
                                    teamShort = team?.shortName ?: "PL",
                                    isGoalkeeper = player.position == 1,
                                    modifier = Modifier.size(36.dp)
                                )
                            }
                        }

                        // خط فاصل ناعم بلون الترتيب
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 8.dp)
                                .height(1.dp)
                                .background(
                                    Brush.horizontalGradient(
                                        colors = listOf(
                                            Color.Transparent,
                                            rankBadgeColor.copy(alpha = 0.5f),
                                            Color.Transparent
                                        )
                                    )
                                )
                        )

                        // النصف السفلي: اسم اللاعب، شريحة الخصم (FDR)، وشريط الإحصاء المقسّم
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 6.dp, vertical = 8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = player.name,
                                color = if (candidate.isInMyTeam) FplGreen else Color.White,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )

                            Spacer(modifier = Modifier.height(5.dp))

                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(fdrBg)
                                    .padding(horizontal = 8.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = candidate.opponentLabel,
                                    color = fdrFg,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            Spacer(modifier = Modifier.height(6.dp))

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(7.dp))
                                    .background(Color.White.copy(alpha = 0.05f))
                                    .border(
                                        width = 0.6.dp,
                                        color = Color.White.copy(alpha = 0.12f),
                                        shape = RoundedCornerShape(7.dp)
                                    )
                                    .padding(horizontal = 4.dp, vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "F ${player.form}",
                                    color = FplText.copy(alpha = 0.85f),
                                    fontSize = 8.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.weight(1f)
                                )
                                Box(
                                    modifier = Modifier
                                        .width(0.8.dp)
                                        .height(10.dp)
                                        .background(Color.White.copy(alpha = 0.16f))
                                )
                                Text(
                                    text = shortReason,
                                    color = FplCyan.copy(alpha = 0.9f),
                                    fontSize = 7.5.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
                    }
                }
            }
        }
    }
}
