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

import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.text.style.TextAlign
import com.fawrika.app.core.localization.tr
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone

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
                text = tr("لا توجد مباريات قادمة متبقية هذا الموسم", "No upcoming fixtures remaining this season"),
                color = FplText.copy(alpha = 0.6f),
                fontSize = 12.sp
            )
        }
        return
    }

    val firstGw = upcomingMatches.firstOrNull()?.event
    val lastGw = upcomingMatches.lastOrNull()?.event
    val gwRangeLabel = if (firstGw != null && lastGw != null && firstGw != lastGw) {
        "GW $firstGw – GW $lastGw"
    } else {
        "(${upcomingMatches.size})"
    }

    Column(verticalArrangement = Arrangement.spacedBy(0.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = tr("المباريات القادمة", "UPCOMING MATCHES"),
                color = FplText,
                fontSize = 12.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 0.5.sp
            )
            Text(
                text = gwRangeLabel,
                color = FplText.copy(alpha = 0.55f),
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold
            )
        }

        upcomingMatches.forEachIndexed { index, fix ->
            val isHome = fix.teamH == teamId
            val homeTeam = teamsMap[fix.teamH]
            val awayTeam = teamsMap[fix.teamA]
            val opponent = if (isHome) awayTeam else homeTeam
            val difficulty = if (isHome) fix.teamHDifficulty else fix.teamADifficulty
            val fdrBg = FdrPalette.bg(difficulty)
            val fdrText = FdrPalette.text(difficulty)
            val dateParts = parseTimelineDateParts(fix.kickoffTime)
            val isFirst = index == 0
            val isLast = index == upcomingMatches.lastIndex

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Min),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // عمود التاريخ ورقم الجولة على الجانب
                Column(
                    modifier = Modifier
                        .width(46.dp)
                        .padding(vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = dateParts.dayOfWeek,
                        color = FplText.copy(alpha = 0.55f),
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                    Text(
                        text = dateParts.dayNumber,
                        color = FplText,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Black,
                        maxLines = 1
                    )
                    Text(
                        text = if (fix.event != null) "GW ${fix.event}" else "TBD",
                        color = FplText.copy(alpha = 0.5f),
                        fontSize = 9.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1
                    )
                }

                // الخط الزمني العمودي والنقطة
                Box(
                    modifier = Modifier
                        .width(18.dp)
                        .fillMaxHeight(),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        modifier = Modifier.fillMaxHeight(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier
                                .width(1.5.dp)
                                .weight(1f)
                                .background(if (isFirst) Color.Transparent else Color.White.copy(alpha = 0.14f))
                        )
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(if (isFirst) FplGreen else Color.White.copy(alpha = 0.85f))
                        )
                        Box(
                            modifier = Modifier
                                .width(1.5.dp)
                                .weight(1f)
                                .background(if (isLast) Color.Transparent else Color.White.copy(alpha = 0.14f))
                        )
                    }
                }

                Spacer(modifier = Modifier.width(6.dp))

                // بطاقة المباراة
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .padding(vertical = 5.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(FplSurface)
                        .border(1.dp, Color.White.copy(alpha = 0.07f), RoundedCornerShape(16.dp))
                        .clickable(enabled = opponent != null) {
                            opponent?.let { onTeamClick(it) }
                        }
                        .padding(horizontal = 10.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    // الفريق المستضيف
                    Column(
                        modifier = Modifier.weight(1f),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        TeamBadgeIcon(
                            teamCode = homeTeam?.code,
                            teamShort = homeTeam?.shortName ?: "HOM",
                            modifier = Modifier.size(26.dp)
                        )
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            text = homeTeam?.shortName ?: "HOM",
                            color = if (isHome) FplText else FplText.copy(alpha = 0.8f),
                            fontSize = 11.sp,
                            fontWeight = if (isHome) FontWeight.ExtraBold else FontWeight.SemiBold,
                            maxLines = 1,
                            textAlign = TextAlign.Center,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    // وقت المباراة + (H)/(A)
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(horizontal = 4.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(FplDarkBg.copy(alpha = 0.85f))
                                .border(0.8.dp, Color.White.copy(alpha = 0.12f), CircleShape)
                                .padding(horizontal = 8.dp, vertical = 3.dp)
                        ) {
                            Text(
                                text = dateParts.timeLabel,
                                color = FplText,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                        }
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            text = if (isHome) tr("على أرضه (H)", "Home (H)") else tr("خارج أرضه (A)", "Away (A)"),
                            color = FplText.copy(alpha = 0.5f),
                            fontSize = 8.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1
                        )
                    }

                    // الفريق الضيف
                    Column(
                        modifier = Modifier.weight(1f),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        TeamBadgeIcon(
                            teamCode = awayTeam?.code,
                            teamShort = awayTeam?.shortName ?: "AWY",
                            modifier = Modifier.size(26.dp)
                        )
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            text = awayTeam?.shortName ?: "AWY",
                            color = if (!isHome) FplText else FplText.copy(alpha = 0.8f),
                            fontSize = 11.sp,
                            fontWeight = if (!isHome) FontWeight.ExtraBold else FontWeight.SemiBold,
                            maxLines = 1,
                            textAlign = TextAlign.Center,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Spacer(modifier = Modifier.width(6.dp))

                    // شارة الصعوبة FDR
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(fdrBg)
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "FDR $difficulty",
                            color = fdrText,
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

private data class TimelineDateParts(
    val dayOfWeek: String,
    val dayNumber: String,
    val timeLabel: String
)

private fun parseTimelineDateParts(iso: String?): TimelineDateParts {
    if (iso.isNullOrBlank()) {
        return TimelineDateParts(dayOfWeek = "TBD", dayNumber = "--", timeLabel = "TBD")
    }
    return try {
        val utcParser = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }
        val date = utcParser.parse(iso)
        if (date != null) {
            val localTz = TimeZone.getDefault()
            val dow = SimpleDateFormat("EEE", Locale.US).apply { timeZone = localTz }.format(date).uppercase(Locale.US)
            val day = SimpleDateFormat("dd", Locale.US).apply { timeZone = localTz }.format(date)
            val time = SimpleDateFormat("hh:mm a", Locale.US).apply { timeZone = localTz }.format(date)
            TimelineDateParts(dayOfWeek = dow, dayNumber = day, timeLabel = time)
        } else {
            TimelineDateParts("TBD", "--", formatFixtureTime12h(iso))
        }
    } catch (_: Exception) {
        TimelineDateParts("TBD", "--", formatFixtureTime12h(iso))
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
