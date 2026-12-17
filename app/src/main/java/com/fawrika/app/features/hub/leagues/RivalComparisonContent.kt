package com.fawrika.app.features.hub.leagues

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fawrika.app.core.designsystem.FplCyan
import com.fawrika.app.core.designsystem.FplDarkBg
import com.fawrika.app.core.designsystem.FplGreen
import com.fawrika.app.core.designsystem.FplPink
import com.fawrika.app.core.designsystem.FplSurface
import com.fawrika.app.core.designsystem.FplText
import com.fawrika.app.core.model.PickDto
import com.fawrika.app.core.model.PlayerDto
import com.fawrika.app.core.model.TeamDto

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RivalComparisonContent(
    myPicks: List<PickDto>,
    rivalPicks: List<PickDto>,
    allPlayers: List<PlayerDto>,
    teamsMap: Map<Int, TeamDto>,
    onPlayerClick: (PlayerDto) -> Unit,
    playersById: Map<Int, PlayerDto> = emptyMap()
) {
    val resolvedPlayersById = remember(playersById, allPlayers) {
        playersById.ifEmpty { allPlayers.associateBy { it.id } }
    }
    val myPicksById = remember(myPicks) { myPicks.associateBy { it.element } }
    val rivalPicksById = remember(rivalPicks) { rivalPicks.associateBy { it.element } }

    val myIds = remember(myPicks) { myPicks.map { it.element }.toSet() }
    val rivalIds = remember(rivalPicks) { rivalPicks.map { it.element }.toSet() }

    val sharedIds = remember(myIds, rivalIds) { myIds.intersect(rivalIds) }
    val rivalDiffIds = remember(myIds, rivalIds) { rivalIds.subtract(myIds) }
    val myDiffIds = remember(myIds, rivalIds) { myIds.subtract(rivalIds) }

    val myCapPick = remember(myPicks) {
        myPicks.find { it.isCaptain && it.multiplier > 0 }
            ?: myPicks.find { it.isViceCaptain && it.multiplier >= 2 }
            ?: myPicks.find { it.isCaptain }
    }
    val myCaptain = remember(myCapPick, resolvedPlayersById) {
        myCapPick?.let { resolvedPlayersById[it.element] }
    }
    val myCapMultiplier = myCapPick?.multiplier ?: 0

    val rivalCapPick = remember(rivalPicks) {
        rivalPicks.find { it.isCaptain && it.multiplier > 0 }
            ?: rivalPicks.find { it.isViceCaptain && it.multiplier >= 2 }
            ?: rivalPicks.find { it.isCaptain }
    }
    val rivalCaptain = remember(rivalCapPick, resolvedPlayersById) {
        rivalCapPick?.let { resolvedPlayersById[it.element] }
    }
    val rivalCapMultiplier = rivalCapPick?.multiplier ?: 0

    val similarityPercent = remember(sharedIds) { ((sharedIds.size / 15.0) * 100).toInt() }

    val myDiffPoints = remember(myDiffIds, myPicksById, resolvedPlayersById) {
        myDiffIds.sumOf { id ->
            val pick = myPicksById[id]
            val p = resolvedPlayersById[id]
            if (pick != null && p != null && pick.multiplier > 0) {
                p.gwPoints * pick.multiplier
            } else 0
        }
    }

    val rivalDiffPoints = remember(rivalDiffIds, rivalPicksById, resolvedPlayersById) {
        rivalDiffIds.sumOf { id ->
            val pick = rivalPicksById[id]
            val p = resolvedPlayersById[id]
            if (pick != null && p != null && pick.multiplier > 0) {
                p.gwPoints * pick.multiplier
            } else 0
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 1. بطاقة نسبة التشابه ومواجهة الكابتن
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(FplDarkBg)
                .border(1.dp, FplText.copy(alpha = 0.08f), RoundedCornerShape(14.dp))
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Squad Similarity",
                    color = FplText.copy(alpha = 0.7f),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "$similarityPercent% (${sharedIds.size}/15 Shared)",
                    color = FplGreen,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }

            LinearProgressIndicator(
                progress = { (similarityPercent / 100f).coerceIn(0f, 1f) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(CircleShape),
                color = FplGreen,
                trackColor = FplSurface
            )

            HorizontalDivider(color = FplText.copy(alpha = 0.08f))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = when {
                            myCapMultiplier >= 3 -> "My Captain (3xC)"
                            myCapPick?.isViceCaptain == true && myCapMultiplier >= 2 -> "My Captain (VC)"
                            else -> "My Captain"
                        },
                        color = FplGreen,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${myCaptain?.name ?: "-"} (${(myCaptain?.gwPoints ?: 0) * myCapMultiplier} pts)",
                        color = FplText,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Text(
                    text = if (myCaptain?.id == rivalCaptain?.id) "SAME (C)" else "VS (C)",
                    color = if (myCaptain?.id == rivalCaptain?.id) FplText.copy(alpha = 0.5f) else FplPink,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.ExtraBold,
                    modifier = Modifier.padding(horizontal = 6.dp)
                )
                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.End
                ) {
                    Text(
                        text = when {
                            rivalCapMultiplier >= 3 -> "Rival Captain (3xC)"
                            rivalCapPick?.isViceCaptain == true && rivalCapMultiplier >= 2 -> "Rival Captain (VC)"
                            else -> "Rival Captain"
                        },
                        color = FplCyan,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${rivalCaptain?.name ?: "-"} (${(rivalCaptain?.gwPoints ?: 0) * rivalCapMultiplier} pts)",
                        color = FplText,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        // 2. جدول الفروقات جنباً إلى جنب (فروقاتي vs مخاطر المنافس)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            DifferentialColumn(
                title = "My Differentials (${myDiffIds.size})",
                subTitle = "XI Pts: $myDiffPoints",
                accentColor = FplGreen,
                playerIds = myDiffIds.toList(),
                picksById = myPicksById,
                playersById = resolvedPlayersById,
                teamsMap = teamsMap,
                onPlayerClick = onPlayerClick,
                modifier = Modifier.weight(1f)
            )

            DifferentialColumn(
                title = "Rival Threats (${rivalDiffIds.size})",
                subTitle = "XI Pts: $rivalDiffPoints",
                accentColor = FplPink,
                playerIds = rivalDiffIds.toList(),
                picksById = rivalPicksById,
                playersById = resolvedPlayersById,
                teamsMap = teamsMap,
                onPlayerClick = onPlayerClick,
                modifier = Modifier.weight(1f)
            )
        }

        // 3. قائمة اللاعبين المشتركين بين الفريقين
        if (sharedIds.isNotEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(FplDarkBg)
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Shared Players (${sharedIds.size})",
                    color = FplCyan,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.ExtraBold
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    sharedIds.mapNotNull { resolvedPlayersById[it] }
                        .sortedByDescending { it.gwPoints }
                        .forEach { p ->
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(FplSurface)
                                    .clickable { onPlayerClick(p) }
                                    .padding(horizontal = 8.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = p.name,
                                    color = FplText,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "${p.gwPoints}pts",
                                    color = FplGreen,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                        }
                }
            }
        }
    }
}

@Composable
private fun DifferentialColumn(
    title: String,
    subTitle: String,
    accentColor: Color,
    playerIds: List<Int>,
    picksById: Map<Int, PickDto>,
    playersById: Map<Int, PlayerDto>,
    teamsMap: Map<Int, TeamDto>,
    onPlayerClick: (PlayerDto) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(FplDarkBg)
            .border(1.dp, accentColor.copy(alpha = 0.3f), RoundedCornerShape(14.dp))
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = title,
                color = accentColor,
                fontSize = 10.sp,
                fontWeight = FontWeight.ExtraBold,
                modifier = Modifier.weight(1f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subTitle,
                color = FplText.copy(alpha = 0.7f),
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold
            )
        }
        HorizontalDivider(color = FplText.copy(alpha = 0.08f))

        playerIds.mapNotNull { playersById[it] }
            .sortedWith(
                compareBy<PlayerDto> { (picksById[it.id]?.multiplier ?: 0) == 0 }
                    .thenBy { (picksById[it.id]?.position ?: 15) > 11 }
                    .thenByDescending { it.gwPoints * (picksById[it.id]?.multiplier ?: 1).coerceAtLeast(1) }
            )
            .forEach { p ->
                val team = teamsMap[p.teamId]
                val pick = picksById[p.id]
                val multiplier = pick?.multiplier ?: 1
                val isBench = multiplier == 0 || (pick?.position ?: 12) > 11 && multiplier <= 1
                val isTripleCap = pick?.isCaptain == true && multiplier >= 3
                val isCap = pick?.isCaptain == true && multiplier == 2
                val isActiveViceCap = pick?.isViceCaptain == true && multiplier >= 2
                val effectivePts = if (multiplier > 0) p.gwPoints * multiplier else p.gwPoints

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (isBench) FplSurface.copy(alpha = 0.35f) else FplSurface.copy(alpha = 0.75f))
                        .clickable { onPlayerClick(p) }
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = p.name,
                                color = if (isBench) FplText.copy(alpha = 0.6f) else FplText,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            when {
                                isTripleCap -> {
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = "(3xC)",
                                        color = FplCyan,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }
                                isCap -> {
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = "(C)",
                                        color = FplGreen,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }
                                isActiveViceCap -> {
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = "(VC)",
                                        color = FplGreen,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }
                                isBench -> {
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = "BENCH",
                                        color = FplText.copy(alpha = 0.45f),
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                        Text(
                            text = "${team?.shortName ?: ""} • ${p.positionName}",
                            color = FplText.copy(alpha = 0.55f),
                            fontSize = 10.sp
                        )
                    }
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "$effectivePts pts",
                        color = if (isBench) FplText.copy(alpha = 0.5f) else accentColor,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }
    }
}
