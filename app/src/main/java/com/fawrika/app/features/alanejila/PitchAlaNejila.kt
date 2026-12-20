package com.fawrika.app.features.alanejila

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fawrika.app.core.designsystem.FplCyan
import com.fawrika.app.core.designsystem.FplGradientTop
import com.fawrika.app.core.designsystem.FplGreen
import com.fawrika.app.core.designsystem.FplOrange
import com.fawrika.app.core.designsystem.FplPurple
import com.fawrika.app.core.designsystem.FplSurface
import com.fawrika.app.core.designsystem.FplText
import com.fawrika.app.core.designsystem.TeamKitIcon
import com.fawrika.app.core.localization.tr
import com.fawrika.app.core.model.PlayerDto
import com.fawrika.app.core.model.TeamDto

@Composable
fun DraftPitchRow(
    slotIndices: List<Int>,
    slotPositions: List<Int>,
    slotPlayerIds: List<Int?>,
    playersById: Map<Int, PlayerDto>,
    teamsMap: Map<Int, TeamDto>,
    nextOpponentByTeam: Map<Int, String> = emptyMap(),
    captainId: Int?,
    viceCaptainId: Int?,
    swapSourceIndex: Int?,
    benchSwapSourceIndex: Int? = null,
    isReadOnly: Boolean = false,
    getPoints: (PlayerDto) -> Int,
    onSlotClick: (Int) -> Unit,
    onBenchBadgeClick: ((Int) -> Unit)? = null
) {
    val isFive = slotIndices.size >= 5
    val haptic = LocalHapticFeedback.current

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        slotIndices.forEach { slotIdx ->
            val player = slotPlayerIds.getOrNull(slotIdx)?.let { playersById[it] }
            val team = player?.let { teamsMap[it.teamId] }
            val pos = slotPositions.getOrNull(slotIdx) ?: 1
            val isBench = slotIdx >= 11
            val isReorderableBenchSlot = !isReadOnly && slotIdx in 12..14 && onBenchBadgeClick != null
            val benchOrderLabel = when (slotIdx) {
                11 -> "GK"
                12 -> "1"
                13 -> "2"
                14 -> "3"
                else -> null
            }

            val isBenchSelected = !isReadOnly && benchSwapSourceIndex == slotIdx
            val isBenchTarget = !isReadOnly && benchSwapSourceIndex != null &&
                slotIdx in 12..14 && benchSwapSourceIndex != slotIdx

            val animatedScale by animateFloatAsState(
                targetValue = if (isBenchSelected) 1.05f else 1f,
                label = "benchSwapScale"
            )

            Column(
                modifier = Modifier
                    .weight(1f)
                    .graphicsLayer {
                        scaleX = animatedScale
                        scaleY = animatedScale
                    },
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                DraftPitchNode(
                    positionLabel = positionLabelOf(pos),
                    player = player,
                    teamShort = team?.shortName ?: "PL",
                    teamCode = team?.code,
                    nextOpponent = player?.let { nextOpponentByTeam[it.teamId] },
                    isCaptain = player != null && player.id == captainId && !isBench,
                    isViceCaptain = player != null && player.id == viceCaptainId && !isBench,
                    benchOrderLabel = benchOrderLabel,
                    isSwapSelected = swapSourceIndex == slotIdx || isBenchSelected,
                    isBenchSwapTarget = isBenchTarget,
                    isReadOnly = isReadOnly,
                    points = player?.let { getPoints(it) } ?: 0,
                    isFiveInRow = isFive,
                    onClick = { onSlotClick(slotIdx) },
                    onBenchBadgeClick = if (isReorderableBenchSlot) {
                        {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onBenchBadgeClick.invoke(slotIdx)
                        }
                    } else null
                )
            }
        }
    }
}

@Composable
fun DraftPitchNode(
    positionLabel: String,
    player: PlayerDto?,
    teamShort: String,
    teamCode: Int?,
    nextOpponent: String? = null,
    isCaptain: Boolean,
    isViceCaptain: Boolean,
    benchOrderLabel: String? = null,
    isSwapSelected: Boolean,
    isBenchSwapTarget: Boolean = false,
    isReadOnly: Boolean = false,
    points: Int,
    isFiveInRow: Boolean = false,
    onClick: () -> Unit,
    onBenchBadgeClick: (() -> Unit)? = null
) {
    val borderMod = when {
        isSwapSelected -> Modifier
            .border(2.dp, FplOrange, RoundedCornerShape(10.dp))
            .background(FplOrange.copy(alpha = 0.2f), RoundedCornerShape(10.dp))
        isBenchSwapTarget -> Modifier
            .border(1.5.dp, FplCyan.copy(alpha = 0.85f), RoundedCornerShape(10.dp))
            .background(FplCyan.copy(alpha = 0.12f), RoundedCornerShape(10.dp))
        else -> Modifier
    }

    val cardWidth = if (isFiveInRow) 62.dp else 70.dp

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .width(cardWidth)
            .then(borderMod)
            .clickable { onClick() }
            .padding(1.dp)
    ) {
        if (player == null) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 3.dp)
                    .height(48.dp)
                    .clip(RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp))
                    .background(Color.Black.copy(alpha = 0.22f)),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color.Black.copy(alpha = 0.25f))
                        .border(
                            1.5.dp,
                            if (isReadOnly) FplText.copy(alpha = 0.3f) else FplGreen.copy(alpha = 0.8f),
                            RoundedCornerShape(10.dp)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isReadOnly) Icons.Default.Lock else Icons.Default.Add,
                        contentDescription = if (isReadOnly) tr("مقفل", "Locked") else tr("إضافة لاعب", "Add Player"),
                        tint = if (isReadOnly) FplText.copy(alpha = 0.4f) else FplGreen,
                        modifier = Modifier.size(16.dp)
                    )
                }

                benchOrderLabel?.let { orderLbl ->
                    BenchOrderBadge(
                        orderLbl = orderLbl,
                        isSelected = isSwapSelected,
                        onClick = onBenchBadgeClick,
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(3.dp)
                    )
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .offset(y = (-2).dp)
                    .clip(RoundedCornerShape(6.dp))
                    .border(0.5.dp, Color.Black.copy(alpha = 0.1f), RoundedCornerShape(6.dp))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(FplText)
                        .padding(vertical = 2.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = positionLabel,
                        color = FplPurple,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0xFFF3EFF6))
                        .padding(vertical = 2.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (isReadOnly) tr("فارغ", "Empty") else tr("+ إضافة", "+ Add"),
                        color = FplPurple.copy(alpha = 0.7f),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        } else {
            val displayedPoints = if (isCaptain) points * 2 else points

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 3.dp)
                    .height(48.dp)
                    .clip(RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp))
                    .background(Color.Black.copy(alpha = 0.22f))
                    .clipToBounds()
            ) {
                TeamKitIcon(
                    teamCode = teamCode,
                    teamShort = teamShort,
                    isGoalkeeper = player.position == 1,
                    modifier = Modifier
                        .size(54.dp)
                        .align(Alignment.BottomCenter)
                        .offset(y = 13.dp)
                )

                benchOrderLabel?.let { orderLbl ->
                    BenchOrderBadge(
                        orderLbl = orderLbl,
                        isSelected = isSwapSelected,
                        onClick = onBenchBadgeClick,
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(3.dp)
                    )
                }

                val badgeText = when {
                    isCaptain -> "C"
                    isViceCaptain -> "V"
                    else -> null
                }

                badgeText?.let { badge ->
                    val isCap = badge == "C"
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(3.dp)
                            .size(18.dp)
                            .clip(CircleShape)
                            .background(if (isCap) FplCyan else FplSurface)
                            .border(
                                width = 1.dp,
                                color = if (isCap) Color.White.copy(alpha = 0.65f) else FplCyan.copy(alpha = 0.8f),
                                shape = CircleShape
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = badge,
                            color = if (isCap) FplPurple else FplCyan,
                            fontSize = 10.sp,
                            lineHeight = 10.sp,
                            fontWeight = FontWeight.Black,
                            textAlign = TextAlign.Center,
                            style = TextStyle(
                                platformStyle = PlatformTextStyle(
                                    includeFontPadding = false
                                )
                            )
                        )
                    }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .offset(y = (-2).dp)
                    .clip(RoundedCornerShape(6.dp))
                    .border(0.5.dp, Color.Black.copy(alpha = 0.12f), RoundedCornerShape(6.dp))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(FplSurface)
                        .padding(horizontal = 2.dp, vertical = 1.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = player.name,
                        color = FplText,
                        fontSize = if (isFiveInRow) 9.sp else 10.sp,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center
                    )
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(0.6.dp)
                        .background(FplSurface)
                )

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(if (isCaptain) FplCyan else FplText)
                        .padding(horizontal = 2.dp, vertical = 1.dp),
                    contentAlignment = Alignment.Center
                ) {
                    val ptsUnit = tr("ن", "pts")
                    val bottomText = nextOpponent?.let { "$displayedPoints $ptsUnit • $it" }
                        ?: "$displayedPoints $ptsUnit • £${player.price}m"
                    Text(
                        text = bottomText,
                        color = if (isCaptain) FplPurple else FplGradientTop,
                        fontSize = when {
                            bottomText.length > 16 -> 7.sp
                            isFiveInRow || bottomText.length > 13 -> 8.sp
                            else -> 9.sp
                        },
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

@Composable
private fun BenchOrderBadge(
    orderLbl: String,
    isSelected: Boolean,
    onClick: (() -> Unit)?,
    modifier: Modifier = Modifier
) {
    val isGk = orderLbl == "GK"
    val bgColor = when {
        isGk -> FplPurple.copy(alpha = 0.9f)
        isSelected -> FplOrange
        else -> FplCyan.copy(alpha = 0.95f)
    }
    val textColor = if (isGk) FplGreen else FplPurple
    val isClickable = !isGk && onClick != null

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(6.dp))
            .background(bgColor)
            .then(
                if (isClickable) {
                    Modifier
                        .border(
                            width = 0.8.dp,
                            color = if (isSelected) Color.White.copy(alpha = 0.85f) else Color.White.copy(alpha = 0.45f),
                            shape = RoundedCornerShape(6.dp)
                        )
                        .clickable { onClick?.invoke() }
                        .padding(horizontal = 6.dp, vertical = 2.5.dp)
                } else {
                    Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                }
            ),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = orderLbl,
            color = textColor,
            fontSize = if (isClickable) 9.5.sp else 8.5.sp,
            lineHeight = 10.sp,
            fontWeight = FontWeight.Black,
            style = TextStyle(
                platformStyle = PlatformTextStyle(
                    includeFontPadding = false
                )
            )
        )
    }
}

fun positionLabelOf(pos: Int): String = when (pos) {
    1 -> "GKP"
    2 -> "DEF"
    3 -> "MID"
    else -> "FWD"
}
