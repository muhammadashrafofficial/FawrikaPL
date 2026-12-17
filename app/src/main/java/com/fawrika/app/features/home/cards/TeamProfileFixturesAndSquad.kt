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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fawrika.app.core.designsystem.FdrPalette
import com.fawrika.app.core.designsystem.FplCyan
import com.fawrika.app.core.designsystem.FplDarkBg
import com.fawrika.app.core.designsystem.FplGreen
import com.fawrika.app.core.designsystem.FplSurface
import com.fawrika.app.core.designsystem.FplText
import com.fawrika.app.core.designsystem.TeamBadgeIcon
import com.fawrika.app.core.designsystem.TeamKitIcon
import com.fawrika.app.core.model.FixtureDto
import com.fawrika.app.core.model.PlayerDto
import com.fawrika.app.core.model.TeamDto
import com.fawrika.app.features.home.matchcenter.formatFixtureTime12h

@Composable
internal fun TeamUpcomingFixturesSection(
    teamId: Int,
    upcomingMatches: List<FixtureDto>,
    teamsMap: Map<Int, TeamDto>,
    onTeamClick: (TeamDto) -> Unit
) {
    if (upcomingMatches.isEmpty()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 24.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "No upcoming fixtures remaining this season",
                color = FplText.copy(alpha = 0.6f),
                fontSize = 12.sp
            )
        }
        return
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = "Upcoming Fixtures (${upcomingMatches.size})",
            color = FplCyan,
            fontSize = 13.sp,
            fontWeight = FontWeight.ExtraBold
        )

        upcomingMatches.forEach { fix ->
            val isHome = fix.teamH == teamId
            val opponentId = if (isHome) fix.teamA else fix.teamH
            val opponent = teamsMap[opponentId]
            val difficulty = if (isHome) fix.teamHDifficulty else fix.teamADifficulty

            val fdrBg = FdrPalette.bg(difficulty)
            val fdrText = FdrPalette.text(difficulty)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(FplSurface)
                    .border(1.dp, Color.White.copy(alpha = 0.07f), RoundedCornerShape(14.dp))
                    .clickable(enabled = opponent != null) {
                        opponent?.let { onTeamClick(it) }
                    }
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                // الجولة + المنافس
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(FplDarkBg)
                            .padding(horizontal = 7.dp, vertical = 3.dp)
                    ) {
                        Text(
                            text = if (fix.event != null) "GW${fix.event}" else "TBD",
                            color = FplCyan,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }

                    Spacer(modifier = Modifier.width(10.dp))

                    TeamBadgeIcon(
                        teamCode = opponent?.code,
                        teamShort = opponent?.shortName ?: "OPP",
                        modifier = Modifier.size(28.dp)
                    )

                    Spacer(modifier = Modifier.width(8.dp))

                    Column {
                        Text(
                            text = "${opponent?.name ?: opponent?.shortName ?: "Opponent"} (${if (isHome) "H" else "A"})",
                            color = FplText,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = formatFixtureTime12h(fix.kickoffTime),
                            color = FplText.copy(alpha = 0.55f),
                            fontSize = 10.sp
                        )
                    }
                }

                // شارة الصعوبة FDR
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(fdrBg)
                        .padding(horizontal = 9.dp, vertical = 4.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "FDR $difficulty",
                        color = fdrText,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }
        }
    }
}

@Composable
internal fun TeamSquadSection(
    teamShort: String,
    squad: List<PlayerDto>,
    myTeamPlayerIds: Set<Int>,
    onPlayerClick: (PlayerDto) -> Unit
) {
    val groups = listOf(
        "Goalkeepers" to squad.filter { it.position == 1 },
        "Defenders" to squad.filter { it.position == 2 },
        "Midfielders" to squad.filter { it.position == 3 },
        "Forwards" to squad.filter { it.position == 4 }
    ).filter { it.second.isNotEmpty() }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        groups.forEach { (posTitle, posPlayers) ->
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "$posTitle (${posPlayers.size})",
                    color = FplCyan,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.ExtraBold
                )

                posPlayers.forEach { player ->
                    val isMine = player.id in myTeamPlayerIds
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (isMine) FplGreen.copy(alpha = 0.13f) else FplSurface)
                            .border(
                                width = 1.dp,
                                color = if (isMine) FplGreen.copy(alpha = 0.45f) else FplText.copy(alpha = 0.06f),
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
                            TeamKitIcon(
                                teamCode = player.teamCode.takeIf { it > 0 },
                                teamShort = teamShort,
                                isGoalkeeper = player.position == 1,
                                modifier = Modifier.size(32.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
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
                                            text = "★ IN SQUAD",
                                            color = FplGreen,
                                            fontSize = 8.sp,
                                            fontWeight = FontWeight.ExtraBold
                                        )
                                    }
                                }
                                Text(
                                    text = "Form: ${player.form} • Sel: ${player.ownership}%",
                                    color = FplText.copy(alpha = 0.55f),
                                    fontSize = 10.sp
                                )
                            }
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "£${player.price}m",
                                color = FplCyan,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(FplGreen.copy(alpha = 0.16f))
                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = "${player.totalPoints} pts",
                                    color = FplGreen,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
