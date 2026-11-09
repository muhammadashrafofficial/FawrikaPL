package com.example.fawrikapl.features.home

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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.fawrikapl.core.model.MatchStatus
import com.example.fawrikapl.core.model.PlayerDto
import com.example.fawrikapl.core.model.TeamDto
import com.example.fawrikapl.ui.theme.FplDarkBg
import com.example.fawrikapl.ui.theme.FplGreen
import com.example.fawrikapl.ui.theme.FplOrange
import com.example.fawrikapl.ui.theme.FplPurple
import com.example.fawrikapl.ui.theme.FplSilver
import com.example.fawrikapl.ui.theme.FplSurface

@Composable
fun FootballPitchView(
    squad: SquadFormationData,
    teamsMap: Map<Int, TeamDto>,
    teamStatuses: Map<Int, MatchStatus>,
    viceCaptainId: Int?,
    onPlayerClick: (PlayerDto) -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(500.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(Brush.verticalGradient(listOf(Color(0xFF0A7E46), Color(0xFF06552F))))
            .border(2.dp, Color.White.copy(alpha = 0.3f), RoundedCornerShape(24.dp))
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokeColor = Color.White.copy(alpha = 0.25f)
            val strokeWidth = 3f

            // خط المنتصف
            drawLine(strokeColor, Offset(0f, size.height / 2), Offset(size.width, size.height / 2), strokeWidth)
            // دائرة المنتصف
            drawCircle(strokeColor, 110f, Offset(size.width / 2, size.height / 2), style = Stroke(strokeWidth))

            // تم إصلاح حسابات منطقة الجزاء
            val rectWidth = size.width * 0.56f
            val rectX = (size.width - rectWidth) / 2f // توسيط المربع

            // منطقة الجزاء العلوية
            drawRect(strokeColor, Offset(rectX, 0f), Size(rectWidth, 140f), style = Stroke(strokeWidth))
            // منطقة الجزاء السفلية
            drawRect(strokeColor, Offset(rectX, size.height - 140f), Size(rectWidth, 140f), style = Stroke(strokeWidth))
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(vertical = 16.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            PitchRow(squad.gkp, teamsMap, teamStatuses, squad.captainId,viceCaptainId, squad.showGwPoints, onPlayerClick)
            PitchRow(squad.def, teamsMap, teamStatuses, squad.captainId, viceCaptainId,squad.showGwPoints, onPlayerClick)
            PitchRow(squad.mid, teamsMap, teamStatuses, squad.captainId,viceCaptainId, squad.showGwPoints, onPlayerClick)
            PitchRow(squad.fwd, teamsMap, teamStatuses, squad.captainId,viceCaptainId, squad.showGwPoints, onPlayerClick)
        }
    }
}

@Composable
fun BenchRowView(
    benchPlayers: List<PlayerDto>,
    teamsMap: Map<Int, TeamDto>,
    teamStatuses: Map<Int, MatchStatus>,
    showGwPoints: Boolean,
    benchTitle: String = "Your Bench",
    viceCaptainId: Int? = null, // <-- أضفنا معرف الكابتن المساعد هنا
    onPlayerClick: (PlayerDto) -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = FplSurface)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(
                text = benchTitle,
                color = Color.White.copy(alpha = 0.7f),
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(bottom = 8.dp, start = 4.dp)
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                benchPlayers.forEach { player ->
                    key(player.id) {
                        PitchPlayerNode(
                            player = player,
                            teamShort = teamsMap[player.teamId]?.shortName ?: "PL",
                            matchStatus = teamStatuses[player.teamId] ?: MatchStatus.FINISHED,
                            isCaptain = false,
                            isViceCaptain = player.id == viceCaptainId, // <-- تمرير حالة الكابتن المساعد
                            showGwPoints = showGwPoints,
                            onClick = { onPlayerClick(player) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun PitchRow(
    players: List<PlayerDto>,
    teamsMap: Map<Int, TeamDto>,
    teamStatuses: Map<Int, MatchStatus>,
    captainId: Int?,
    viceCaptainId: Int?, // <-- أضفنا معرف الكابتن المساعد هنا
    showGwPoints: Boolean,
    onPlayerClick: (PlayerDto) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceEvenly
    ) {
        players.forEach { player ->
            key(player.id) {
                PitchPlayerNode(
                    player = player,
                    teamShort = teamsMap[player.teamId]?.shortName ?: "PL",
                    matchStatus = teamStatuses[player.teamId] ?: MatchStatus.FINISHED,
                    isCaptain = player.id == captainId,
                    isViceCaptain = player.id == viceCaptainId, // <-- تمرير حالة الكابتن المساعد
                    showGwPoints = showGwPoints,
                    onClick = { onPlayerClick(player) }
                )
            }
        }
    }
}

@Composable
fun PitchPlayerNode(
    player: PlayerDto,
    teamShort: String,
    matchStatus: MatchStatus,
    isCaptain: Boolean,
    isViceCaptain: Boolean,
    showGwPoints: Boolean,
    onClick: () -> Unit
) {
    val displayedPoints = if (showGwPoints) player.gwPoints else player.totalPoints

    val statusColor = when (matchStatus) {
        MatchStatus.UPCOMING -> FplSilver
        MatchStatus.LIVE -> FplOrange
        MatchStatus.FINISHED -> FplGreen
    }

    val bottomBadgeText = when {
        showGwPoints && matchStatus == MatchStatus.UPCOMING -> "will play"
        showGwPoints && matchStatus == MatchStatus.LIVE -> "$displayedPoints pts •"
        else -> "$displayedPoints pts"
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .width(64.dp)
            .clickable { onClick() }
    ) {
        Box(contentAlignment = Alignment.TopEnd) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(15.dp))
                    .background(if (player.position == 1) Color(0xFFFFB703) else FplPurple)
                    .border(2.5.dp, statusColor, RoundedCornerShape(15.dp)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = teamShort,
                    color = if (player.position == 1) Color.Black else Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 10.sp
                )
            }

            // شارة الكابتن (C) أو الكابتن المساعد (V) بشكل احترافي وواضح
            val badgeText = when {
                isCaptain -> "C"
                isViceCaptain -> "V"
                else -> null
            }

            badgeText?.let { badge ->
                Box(
                    modifier = Modifier
                        .size(20.dp)
                        .clip(CircleShape)
                        .background(if (badge == "C") Color.Yellow else Color.LightGray)
                        .border(1.5.dp, Color.Black, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = badge,
                        color = Color.Black,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(4.dp))
        Surface(
            color = FplDarkBg.copy(alpha = 0.85f),
            shape = RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp)
        ) {
            Text(
                text = player.name,
                color = Color.White,
                fontSize = 10.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 2.dp, vertical = 2.dp)
            )
        }

        Surface(
            color = statusColor,
            shape = RoundedCornerShape(bottomStart = 6.dp, bottomEnd = 6.dp)
        ) {
            Text(
                text = bottomBadgeText,
                color = FplPurple,
                fontSize = 10.sp,
                fontWeight = FontWeight.ExtraBold,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 1.dp)
            )
        }
    }
}