package com.example.fawrikapl.features.alanejila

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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.fawrikapl.core.designsystem.TeamKitIcon
import com.example.fawrikapl.core.model.PlayerDto
import com.example.fawrikapl.core.model.TeamDto
import com.example.fawrikapl.ui.theme.FplGradientTop
import com.example.fawrikapl.ui.theme.FplGreen
import com.example.fawrikapl.ui.theme.FplOrange
import com.example.fawrikapl.ui.theme.FplPurple
import com.example.fawrikapl.ui.theme.FplSurface
import com.example.fawrikapl.ui.theme.FplText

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
    isReadOnly: Boolean = false,
    getPoints: (PlayerDto) -> Int,
    onSlotClick: (Int) -> Unit,
    showManagerSlot: Boolean = false,
    manager: FplManager? = null,
    managerTeamCode: Int? = null,
    managerPoints: Int? = null,
    onManagerClick: (() -> Unit)? = null
) {
    val totalCells = slotIndices.size + if (showManagerSlot) 1 else 0
    val isFive = totalCells >= 5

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

            Box(
                modifier = Modifier.weight(1f),
                contentAlignment = Alignment.Center
            ) {
                DraftPitchNode(
                    positionLabel = positionLabelOf(pos),
                    player = player,
                    teamShort = team?.shortName ?: "PL",
                    teamCode = team?.code,
                    nextOpponent = player?.let { nextOpponentByTeam[it.teamId] },
                    isCaptain = player != null && player.id == captainId && !isBench,
                    isViceCaptain = player != null && player.id == viceCaptainId && !isBench,
                    isSwapSelected = swapSourceIndex == slotIdx,
                    isReadOnly = isReadOnly,
                    points = player?.let { getPoints(it) } ?: 0,
                    isFiveInRow = isFive,
                    onClick = { onSlotClick(slotIdx) }
                )
            }
        }

        // الخانة الخامسة: مدرب الجولة
        if (showManagerSlot) {
            Box(
                modifier = Modifier.weight(1f),
                contentAlignment = Alignment.Center
            ) {
                ManagerPitchNode(
                    manager = manager,
                    teamCode = managerTeamCode,
                    isReadOnly = isReadOnly,
                    points = managerPoints,
                    isFiveInRow = isFive,
                    onClick = { onManagerClick?.invoke() }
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
    isSwapSelected: Boolean,
    isReadOnly: Boolean = false,
    points: Int,
    isFiveInRow: Boolean = false,
    onClick: () -> Unit
) {
    val borderMod = if (isSwapSelected) {
        Modifier
            .border(2.dp, FplOrange, RoundedCornerShape(10.dp))
            .background(FplOrange.copy(alpha = 0.2f), RoundedCornerShape(10.dp))
    } else Modifier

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
                        contentDescription = if (isReadOnly) "Locked" else "Add Player",
                        tint = if (isReadOnly) FplText.copy(alpha = 0.4f) else FplGreen,
                        modifier = Modifier.size(16.dp)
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
                        text = if (isReadOnly) "Empty" else "+ Add",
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

                val badgeText = when {
                    isCaptain -> "C"
                    isViceCaptain -> "V"
                    else -> null
                }

                badgeText?.let { badge ->
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(3.dp)
                            .size(17.dp)
                            .clip(CircleShape)
                            .background(FplSurface),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = badge,
                            color = FplText,
                            fontSize = 10.sp,
                            lineHeight = 9.sp,
                            fontWeight = FontWeight.ExtraBold,
                            textAlign = TextAlign.Center,
                            style = TextStyle(
                                platformStyle = PlatformTextStyle(
                                    includeFontPadding = false
                                )
                            ),
                            modifier = Modifier.offset(y = (-0.5).dp)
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
                        .background(if (isCaptain) FplText.copy(0.7f) else FplText)
                        .padding(horizontal = 1.dp, vertical = 1.dp),
                    contentAlignment = Alignment.Center
                ) {
                    // سطر الكارت السفلي: النقط + الفريق اللي هيلاقيه اللاعب في الجولة الجاية بدل السعر
                    val bottomText = nextOpponent?.let { "$displayedPoints pts • $it" }
                        ?: "$displayedPoints pts • £${player.price}m"
                    Text(
                        text = bottomText,
                        color = FplGradientTop,
                        fontSize = when {
                            bottomText.length > 16 -> 7.sp
                            isFiveInRow || bottomText.length > 13 -> 8.sp
                            else -> 9.sp
                        },
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Clip,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}

fun positionLabelOf(pos: Int): String = when (pos) {
    1 -> "GKP"
    2 -> "DEF"
    3 -> "MID"
    else -> "FWD"
}

