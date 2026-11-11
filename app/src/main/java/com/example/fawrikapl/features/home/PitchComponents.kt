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
import androidx.compose.foundation.layout.offset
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
import androidx.compose.ui.draw.clipToBounds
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
import com.example.fawrikapl.core.designsystem.TeamKitIcon
import com.example.fawrikapl.core.model.MatchStatus
import com.example.fawrikapl.core.model.PlayerDto
import com.example.fawrikapl.core.model.TeamDto
import com.example.fawrikapl.ui.theme.FplCyan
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

            drawLine(strokeColor, Offset(0f, size.height / 2), Offset(size.width, size.height / 2), strokeWidth)
            drawCircle(strokeColor, 110f, Offset(size.width / 2, size.height / 2), style = Stroke(strokeWidth))

            val rectWidth = size.width * 0.56f
            val rectX = (size.width - rectWidth) / 2f

            drawRect(strokeColor, Offset(rectX, 0f), Size(rectWidth, 140f), style = Stroke(strokeWidth))
            drawRect(strokeColor, Offset(rectX, size.height - 140f), Size(rectWidth, 140f), style = Stroke(strokeWidth))
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(vertical = 16.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            PitchRow(squad.gkp, teamsMap, teamStatuses, squad.captainId, viceCaptainId, squad.showGwPoints, onPlayerClick)
            PitchRow(squad.def, teamsMap, teamStatuses, squad.captainId, viceCaptainId, squad.showGwPoints, onPlayerClick)
            PitchRow(squad.mid, teamsMap, teamStatuses, squad.captainId, viceCaptainId, squad.showGwPoints, onPlayerClick)
            PitchRow(squad.fwd, teamsMap, teamStatuses, squad.captainId, viceCaptainId, squad.showGwPoints, onPlayerClick)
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
    viceCaptainId: Int? = null,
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
                        val team = teamsMap[player.teamId]
                        PitchPlayerNode(
                            player = player,
                            teamShort = team?.shortName ?: "PL",
                            teamCode = team?.code,
                            matchStatus = teamStatuses[player.teamId] ?: MatchStatus.FINISHED,
                            isCaptain = false,
                            isViceCaptain = player.id == viceCaptainId,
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
    viceCaptainId: Int?,
    showGwPoints: Boolean,
    onPlayerClick: (PlayerDto) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceEvenly
    ) {
        players.forEach { player ->
            key(player.id) {
                val team = teamsMap[player.teamId]
                PitchPlayerNode(
                    player = player,
                    teamShort = team?.shortName ?: "PL",
                    teamCode = team?.code,
                    matchStatus = teamStatuses[player.teamId] ?: MatchStatus.FINISHED,
                    isCaptain = player.id == captainId,
                    isViceCaptain = player.id == viceCaptainId,
                    showGwPoints = showGwPoints,
                    onClick = { onPlayerClick(player) }
                )
            }
        }
    }
}

// تأكد من وجود هذين الـ Imports في أعلى الملف:
// import androidx.compose.foundation.layout.offset
// import androidx.compose.ui.draw.clipToBounds

@Composable
fun PitchPlayerNode(
    player: PlayerDto,
    teamShort: String,
    teamCode: Int? = null,
    matchStatus: MatchStatus,
    isCaptain: Boolean,
    isViceCaptain: Boolean,
    showGwPoints: Boolean,
    onClick: () -> Unit
) {
    val displayedPoints = if (showGwPoints) player.gwPoints else player.totalPoints

    val bottomBadgeText = when {
        showGwPoints && matchStatus == MatchStatus.UPCOMING -> "will play"
        showGwPoints && matchStatus == MatchStatus.LIVE -> "$displayedPoints pts •"
        else -> "$displayedPoints pts"
    }

    val bottomBgColor = when {
        showGwPoints && matchStatus == MatchStatus.LIVE -> Color(0xFFFFF3CD)
        else -> Color(0xFFF5F1F8)
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .width(70.dp)
            .clickable { onClick() }
    ) {
        // 1. المربع العلوي المقصوص خلف التيشيرت
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp)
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
                    .size(56.dp)
                    .align(Alignment.BottomCenter)
                    .offset(y = 11.dp)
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
                        .background(if (badge == "C") FplGreen else FplCyan)
                        .border(1.dp, FplPurple, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = badge,
                        color = FplPurple,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }
        }

        // 2. الكارت الأبيض المزدوج يركب فوق قصّة التيشيرت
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
                    .background(Color.White)
                    .padding(horizontal = 3.dp, vertical = 2.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = player.name,
                    color = Color(0xFF25082B),
                    fontSize = 10.sp,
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
                    .background(Color(0xFFE2DCE7))
            )

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(bottomBgColor)
                    .padding(vertical = 2.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = bottomBadgeText,
                    color = Color(0xFF25082B),
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}