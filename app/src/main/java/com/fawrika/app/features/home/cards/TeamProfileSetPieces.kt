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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import com.fawrika.app.core.designsystem.FplOrange
import com.fawrika.app.core.designsystem.FplSurface
import com.fawrika.app.core.designsystem.FplText
import com.fawrika.app.core.designsystem.TeamKitIcon
import com.fawrika.app.core.localization.tr
import com.fawrika.app.core.model.PlayerDto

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
internal fun TeamSetPiecesSection(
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
                    text = tr(
                        "بيانات الكرات الثابتة غير متاحة حالياً. اسحب للتحديث لمزامنة أحدث بيانات الفانتازي.",
                        "Set piece data is not available yet. Pull to refresh to sync latest FPL data."
                    ),
                    color = FplText.copy(alpha = 0.65f),
                    fontSize = 12.sp,
                    textAlign = TextAlign.Center
                )
            }
            return
        }

        SetPieceCategoryCard(
            title = tr("ركلات الجزاء", "Penalties"),
            emoji = "⚽",
            accentColor = FplGreen,
            takers = setPieces.penalties,
            teamShort = teamShort,
            myTeamPlayerIds = myTeamPlayerIds,
            onPlayerClick = onPlayerClick
        )

        SetPieceCategoryCard(
            title = tr("الركلات الحرة المباشرة", "Direct Free Kicks"),
            emoji = "🎯",
            accentColor = FplCyan,
            takers = setPieces.directFreeKicks,
            teamShort = teamShort,
            myTeamPlayerIds = myTeamPlayerIds,
            onPlayerClick = onPlayerClick
        )

        SetPieceCategoryCard(
            title = tr("الركنيات والحرة غير المباشرة", "Corners & Indirect FKs"),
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
                    text = tr("جاري تحميل ملاحظات الكرات الثابتة...", "Loading FPL set-piece notes..."),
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
                    text = tr("ملاحظات الكشافين", "FPL Scout Notes"),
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
                        text = tr(
                            "${takers.size} منفذ",
                            "${takers.size} ${if (takers.size == 1) "taker" else "takers"}"
                        ),
                        color = accentColor,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        if (takers.isEmpty()) {
            Text(
                text = tr("لا يوجد منفذون مسجلون حالياً", "No takers listed yet"),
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
                                        text = tr("★ بفريقي", "★ IN SQUAD"),
                                        color = FplGreen,
                                        fontSize = 8.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }
                            }
                            Text(
                                text = tr(
                                    "${player.positionName} • £${player.price}m • ${player.totalPoints} ن",
                                    "${player.positionName} • £${player.price}m • ${player.totalPoints} pts"
                                ),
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
                                text = tr("الأول", "1ST"),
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
