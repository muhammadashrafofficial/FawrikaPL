package com.fawrika.app.features.hub.leagues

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
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fawrika.app.core.designsystem.FplCyan
import com.fawrika.app.core.designsystem.FplDarkBg
import com.fawrika.app.core.designsystem.FplGreen
import com.fawrika.app.core.designsystem.FplPink
import com.fawrika.app.core.designsystem.FplPurple
import com.fawrika.app.core.designsystem.FplSurface
import com.fawrika.app.core.designsystem.FplText
import com.fawrika.app.core.designsystem.TeamKitIcon
import com.fawrika.app.core.localization.tr
import com.fawrika.app.core.model.MatchStatus
import com.fawrika.app.core.model.PlayerDto
import com.fawrika.app.core.model.TeamDto

private fun formatChipLabel(chip: String?): String? = when (chip?.lowercase()) {
    "3xc" -> "TC 3x"
    "bboost" -> "BB"
    "freehit" -> "FH"
    "wildcard" -> "WC"
    else -> chip?.uppercase()?.takeIf { it.isNotBlank() }
}

@Composable
internal fun ManagerSheetHeader(
    entryName: String,
    playerName: String,
    currentGwId: Int,
    totalGwPts: Int,
    transferHitsCost: Int = 0,
    activeChip: String?,
    onDismiss: () -> Unit
) {
    val chipLabel = remember(activeChip) { formatChipLabel(activeChip) }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = entryName,
                    color = FplText,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                if (chipLabel != null) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(FplCyan.copy(alpha = 0.18f))
                            .border(1.dp, FplCyan.copy(alpha = 0.6f), RoundedCornerShape(6.dp))
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = chipLabel,
                            color = FplCyan,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            }
            Text(
                text = tr("$playerName • الجولة $currentGwId", "$playerName • GW $currentGwId"),
                color = FplCyan,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium
            )
        }

        Spacer(modifier = Modifier.width(8.dp))

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(FplDarkBg)
                    .border(1.dp, FplGreen.copy(alpha = 0.4f), RoundedCornerShape(10.dp))
                    .padding(horizontal = 12.dp, vertical = 6.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "$totalGwPts",
                        color = FplGreen,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                    if (transferHitsCost > 0) {
                        Text(
                            text = "(-$transferHitsCost)",
                            color = FplPink,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
                Text(
                    text = tr("نقاط الجولة", "GW PTS"),
                    color = FplText.copy(alpha = 0.6f),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            IconButton(
                onClick = onDismiss,
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(FplDarkBg)
            ) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = tr("إغلاق", "Close"),
                    tint = FplText,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
internal fun SquadViewModeToggle(
    showRivalComparison: Boolean,
    onModeChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(FplDarkBg)
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        val pitchSelected = !showRivalComparison
        Box(
            modifier = Modifier
                .weight(1f)
                .clip(RoundedCornerShape(10.dp))
                .background(if (pitchSelected) FplGreen else Color.Transparent)
                .clickable { onModeChange(false) }
                .padding(vertical = 8.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = tr("ملعب التشكيلة", "Squad Pitch"),
                color = if (pitchSelected) FplPurple else FplText,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 12.sp
            )
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .clip(RoundedCornerShape(10.dp))
                .background(if (showRivalComparison) FplCyan else Color.Transparent)
                .clickable { onModeChange(true) }
                .padding(vertical = 8.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = tr("ضد فريقي", "VS My Team"),
                color = if (showRivalComparison) FplPurple else FplText,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 12.sp
            )
        }
    }
}

@Composable
internal fun RivalBenchSection(
    benchPlayers: List<PlayerDto>,
    teamsMap: Map<Int, TeamDto>,
    teamStatuses: Map<Int, MatchStatus>,
    activeChip: String?,
    onPlayerClick: (PlayerDto) -> Unit
) {
    if (benchPlayers.isEmpty()) return

    val totalBenchPoints = remember(benchPlayers) {
        benchPlayers.sumOf { it.gwPoints }
    }
    val isBenchBoost = activeChip == "bboost"

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(FplDarkBg)
            .border(
                width = 1.dp,
                color = if (isBenchBoost) FplCyan.copy(alpha = 0.6f) else FplText.copy(alpha = 0.08f),
                shape = RoundedCornerShape(14.dp)
            )
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = if (isBenchBoost) {
                    tr("دكة البدلاء (بنش بوست ⚡)", "Substitutes Bench (Bench Boost ⚡)")
                } else {
                    tr("دكة البدلاء", "Substitutes Bench")
                },
                color = if (isBenchBoost) FplCyan else FplText.copy(alpha = 0.8f),
                fontSize = 12.sp,
                fontWeight = FontWeight.ExtraBold
            )
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(FplSurface)
                    .border(
                        1.dp,
                        if (totalBenchPoints >= 10) FplPink.copy(alpha = 0.5f) else FplGreen.copy(alpha = 0.4f),
                        RoundedCornerShape(8.dp)
                    )
                    .padding(horizontal = 8.dp, vertical = 3.dp)
            ) {
                Text(
                    text = tr("نقاط الدكة: $totalBenchPoints", "Bench Pts: $totalBenchPoints"),
                    color = if (totalBenchPoints >= 10) FplPink else FplGreen,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }
        }

        HorizontalDivider(color = FplText.copy(alpha = 0.08f))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            benchPlayers.forEachIndexed { index, player ->
                val team = teamsMap[player.teamId]
                val status = teamStatuses[player.teamId] ?: MatchStatus.UPCOMING
                val subLabel = when {
                    index == 0 || player.position == 1 -> tr("حارس", "GKP")
                    index == 1 -> tr("بديل 1", "1st Sub")
                    index == 2 -> tr("بديل 2", "2nd Sub")
                    else -> tr("بديل 3", "3rd Sub")
                }

                val ptsBg = when {
                    player.gwPoints >= 10 -> FplCyan
                    player.gwPoints >= 6 -> FplGreen
                    status == MatchStatus.LIVE -> Color(0xFFFFB703)
                    else -> FplPurple
                }
                val ptsTextColor = when {
                    player.gwPoints >= 6 || status == MatchStatus.LIVE -> FplPurple
                    else -> FplText
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .background(FplSurface.copy(alpha = 0.6f))
                        .clickable { onPlayerClick(player) }
                        .padding(vertical = 6.dp, horizontal = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = subLabel,
                        color = FplText.copy(alpha = 0.55f),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                    TeamKitIcon(
                        teamCode = player.teamCode.takeIf { it > 0 } ?: team?.code,
                        teamShort = team?.shortName ?: "FPL",
                        isGoalkeeper = player.position == 1,
                        modifier = Modifier.size(38.dp)
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = player.name,
                        color = FplText,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(5.dp))
                            .background(ptsBg)
                            .padding(vertical = 2.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = tr("${player.gwPoints} ن", "${player.gwPoints} pts"),
                            color = ptsTextColor,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            }
        }
    }
}
