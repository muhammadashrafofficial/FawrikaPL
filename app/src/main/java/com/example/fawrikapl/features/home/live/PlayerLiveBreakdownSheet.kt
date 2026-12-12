package com.example.fawrikapl.features.home.live

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.fawrikapl.core.model.FixtureDto
import com.example.fawrikapl.core.model.PlayerDto
import com.example.fawrikapl.ui.theme.FplCyan
import com.example.fawrikapl.ui.theme.FplDarkBg
import com.example.fawrikapl.ui.theme.FplGreen
import com.example.fawrikapl.ui.theme.FplPink
import com.example.fawrikapl.ui.theme.FplSurface
import com.example.fawrikapl.ui.theme.FplText
import java.util.Locale


@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlayerLiveBreakdownSheet(
    player: PlayerDto,
    playerTitle: String,
    badgeInfo: LivePlayerBadgeInfo?,
    breakdown: PlayerLiveBreakdown?,
    fixtures: List<FixtureDto>,
    onDismiss: () -> Unit
) {
    val bpsRankInfo = remember(player.id, player.teamId, fixtures) {
        val match = fixtures.find { it.teamH == player.teamId || it.teamA == player.teamId }
        val bpsGroup = match?.stats?.find { it.identifier == "bps" }
        val allBps = (bpsGroup?.home.orEmpty() + bpsGroup?.away.orEmpty()).sortedByDescending { it.value }
        val idx = allBps.indexOfFirst { it.element == player.id }
        if (idx != -1) Pair(idx + 1, allBps[idx].value) else null
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = FplSurface,
        contentColor = FplText,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = playerTitle,
                        color = FplText,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Black
                    )
                    if (bpsRankInfo != null) {
                        Text(
                            text = "Match BPS Rank: #${bpsRankInfo.first} (${bpsRankInfo.second} BPS)",
                            color = FplCyan,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .background(FplGreen.copy(alpha = 0.18f))
                        .border(1.dp, FplGreen.copy(alpha = 0.6f), RoundedCornerShape(14.dp))
                        .padding(horizontal = 14.dp, vertical = 8.dp)
                ) {
                    val total = badgeInfo?.totalLivePoints ?: breakdown?.totalPoints ?: player.gwPoints
                    Text(
                        text = "$total PTS",
                        color = FplGreen,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Black
                    )
                }
            }

            if (badgeInfo != null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(FplDarkBg.copy(alpha = 0.75f))
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "EFFECTIVE OWNERSHIP (EO)",
                        color = FplText.copy(alpha = 0.65f),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = String.format(Locale.US, "%.1f%%", badgeInfo.effectiveOwnershipPercent),
                        color = FplCyan,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }

            Text(
                text = "POINTS BREAKDOWN",
                color = FplText.copy(alpha = 0.65f),
                fontSize = 11.sp,
                fontWeight = FontWeight.ExtraBold
            )

            val statRows = breakdown?.stats.orEmpty()
            if (statRows.isEmpty()) {
                Text(
                    text = "No live match events recorded yet.",
                    color = FplText.copy(alpha = 0.6f),
                    fontSize = 13.sp
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    statRows.forEach { item ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(FplDarkBg.copy(alpha = 0.55f))
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = item.label,
                                color = FplText,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            val ptsColor = if (item.points >= 0) FplGreen else FplPink
                            Text(
                                text = "${if (item.points > 0) "+" else ""}${item.points} pts",
                                color = ptsColor,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }
                }
            }

            if (badgeInfo != null && badgeInfo.pendingBonus > 0) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(FplCyan.copy(alpha = 0.14f))
                        .border(0.8.dp, FplCyan.copy(alpha = 0.5f), RoundedCornerShape(10.dp))
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Projected Live Bonus (BPS)",
                        color = FplCyan,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "+${badgeInfo.pendingBonus} pts",
                        color = FplCyan,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }
        }
    }
}