package com.example.fawrikapl.features.home.home_cards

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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.fawrikapl.core.data.FixturesRepository
import com.example.fawrikapl.core.designsystem.FdrPalette
import com.example.fawrikapl.core.designsystem.TeamKitIcon
import com.example.fawrikapl.core.localization.LocalAppStrings
import com.example.fawrikapl.core.model.FixtureDto
import com.example.fawrikapl.core.model.PlayerDto
import com.example.fawrikapl.core.model.TeamDto
import com.example.fawrikapl.ui.theme.FplCyan
import com.example.fawrikapl.ui.theme.FplDarkBg
import com.example.fawrikapl.ui.theme.FplGreen
import com.example.fawrikapl.ui.theme.FplOrange
import com.example.fawrikapl.ui.theme.FplPurple
import com.example.fawrikapl.ui.theme.FplSurface
import com.example.fawrikapl.ui.theme.FplText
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
    var onlyMySquad by remember { mutableStateOf(false) }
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

    val topCaptains = remember(players, matchesByTeam, upcomingFixtures, myTeamPlayerIds, onlyMySquad, fixturesLoaded) {

        if (!fixturesLoaded) return@remember emptyList<CaptainCandidateUi>()

        if (upcomingFixtures.isEmpty() || upcomingFixtures.all { it.finished || it.finishedProvisional }) {
            return@remember emptyList<CaptainCandidateUi>()
        }
        val hasFixtureData = true

        class Scored(
            val player: PlayerDto,
            val raw: Double,
            val label: String,
            val difficulty: Int,
            val reason: String
        )

        val pool = players
            .asSequence()
            .filter { it.status == "a" && it.minutes >= 180 }
            .filter { !onlyMySquad || myTeamPlayerIds.isEmpty() || it.id in myTeamPlayerIds }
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

        pool.mapIndexed { idx, s ->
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

    if (topCaptains.isEmpty()) return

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

                 if (myTeamPlayerIds.isNotEmpty()) {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(FplDarkBg)
                            .padding(2.dp),
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        listOf(false to "All", true to "My Team").forEach { (isMine, label) ->
                            val active = onlyMySquad == isMine
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (active) FplGreen else Color.Transparent)
                                    .clickable { onlyMySquad = isMine }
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

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                topCaptains.forEachIndexed { index, candidate ->
                    val player = candidate.player
                    val team = teamsMap[player.teamId]
                    val rankBadgeColor = when (index) {
                        0 -> FplGreen
                        1 -> FplCyan
                        else -> FplOrange
                    }
                    val fdrBg = FdrPalette.bg(candidate.difficulty)
                    val fdrFg = FdrPalette.text(candidate.difficulty)

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(14.dp))
                            .background(FplDarkBg.copy(alpha = 0.75f))
                            .border(
                                width = if (index == 0) 1.5.dp else 1.dp,
                                color = rankBadgeColor.copy(alpha = if (index == 0) 0.85f else 0.35f),
                                shape = RoundedCornerShape(14.dp)
                            )
                            .clickable { onPlayerClick(player) }
                            .padding(vertical = 10.dp, horizontal = 6.dp)
                    ) {
                         Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(rankBadgeColor.copy(alpha = 0.18f))
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = candidate.tag,
                                color = rankBadgeColor,
                                fontSize = 8.sp,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1
                            )
                        }

                        Spacer(modifier = Modifier.height(6.dp))

                        Box(contentAlignment = Alignment.TopEnd) {
                            TeamKitIcon(
                                teamCode = team?.code,
                                teamShort = team?.shortName ?: "PL",
                                isGoalkeeper = player.position == 1,
                                modifier = Modifier.size(40.dp)
                            )
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .size(18.dp)
                                    .clip(CircleShape)
                                    .background(rankBadgeColor),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "#${index + 1}",
                                    color = FplPurple,
                                    lineHeight = 9.sp,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    style = TextStyle(
                                        platformStyle = PlatformTextStyle(
                                            includeFontPadding = false
                                        )
                                    )
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(6.dp))

                        Text(
                            text = player.name,
                            color = if (candidate.isInMyTeam) FplGreen else FplText,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )

                        Spacer(modifier = Modifier.height(4.dp))

                         Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(fdrBg)
                                .padding(horizontal = 6.dp, vertical = 2.dp)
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

                        Spacer(modifier = Modifier.height(4.dp))

                        Text(
                            text = "Form ${player.form} • ${candidate.score}%",
                            color = FplText.copy(alpha = 0.7f),
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )

                        Spacer(modifier = Modifier.height(3.dp))

                        Text(
                            text = candidate.reason,
                            color = FplCyan.copy(alpha = 0.85f),
                            fontSize = 8.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}
