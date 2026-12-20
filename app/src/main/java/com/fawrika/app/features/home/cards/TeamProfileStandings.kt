package com.fawrika.app.features.home.cards

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fawrika.app.core.designsystem.FplCyan
import com.fawrika.app.core.designsystem.FplGreen
import com.fawrika.app.core.designsystem.FplSurface
import com.fawrika.app.core.designsystem.FplText
import com.fawrika.app.core.designsystem.TeamBadgeIcon
import com.fawrika.app.core.localization.tr
import com.fawrika.app.core.model.FixtureDto
import com.fawrika.app.core.model.TeamDto

internal data class TeamStandingRow(
    val rank: Int,
    val team: TeamDto,
    val played: Int,
    val won: Int,
    val drawn: Int,
    val lost: Int,
    val gf: Int,
    val ga: Int,
    val points: Int,
    val recentForm: List<String>
) {
    val gd: Int get() = gf - ga
}

private const val CL_SPOTS = 4
private const val EL_SPOTS = 1
private const val CONF_SPOTS = 1
private const val RELEGATION_SPOTS = 3

private enum class TableZone(val color: Color, val labelEn: String, val labelAr: String) {
    CHAMPIONS_LEAGUE(Color(0xFF3B82F6), "Champions League", "دوري الأبطال"),
    EUROPA(Color(0xFFF59E0B), "Europa League", "الدوري الأوروبي"),
    CONFERENCE(Color(0xFF14B8A6), "Conference League", "دوري المؤتمر"),
    RELEGATION(Color(0xFFEF4444), "Relegation", "الهبوط")
}

private fun zoneFor(rank: Int, totalTeams: Int): TableZone? = when {
    rank < 1 || rank > totalTeams -> null
    rank <= CL_SPOTS -> TableZone.CHAMPIONS_LEAGUE
    rank <= CL_SPOTS + EL_SPOTS -> TableZone.EUROPA
    rank <= CL_SPOTS + EL_SPOTS + CONF_SPOTS -> TableZone.CONFERENCE
    rank > totalTeams - RELEGATION_SPOTS -> TableZone.RELEGATION
    else -> null
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun TeamStandingsTableSection(
    highlightedTeamId: Int,
    standings: List<TeamStandingRow>
) {
    val totalTeams = standings.size

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(FplSurface)
            .border(1.dp, FplText.copy(alpha = 0.08f), RoundedCornerShape(18.dp))
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        // رأس الجدول
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val head = FplText.copy(alpha = 0.5f)
            Text("#", color = head, fontSize = 11.sp, fontWeight = FontWeight.Bold, modifier = Modifier.width(22.dp))
            Text(tr("النادي", "Club"), color = head, fontSize = 11.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
            Text(tr("لعب", "PL"), color = head, fontSize = 11.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, modifier = Modifier.width(26.dp))
            Text(tr("ف", "W"), color = head, fontSize = 11.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, modifier = Modifier.width(24.dp))
            Text(tr("ت", "D"), color = head, fontSize = 11.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, modifier = Modifier.width(24.dp))
            Text(tr("خ", "L"), color = head, fontSize = 11.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, modifier = Modifier.width(24.dp))
            Text(tr("فارق", "GD"), color = head, fontSize = 11.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, modifier = Modifier.width(30.dp))
            Text(tr("نقاط", "PTS"), color = FplCyan, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, textAlign = TextAlign.End, modifier = Modifier.width(30.dp))
            Spacer(modifier = Modifier.width(10.dp)) // مكان شريط المنطقة
        }

        HorizontalDivider(color = FplText.copy(alpha = 0.08f))

        standings.forEach { row ->
            val isTarget = row.team.id == highlightedTeamId
            val zone = zoneFor(row.rank, totalTeams)
            val nextZone = zoneFor(row.rank + 1, totalTeams)
            val rankColor = zone?.color ?: FplText.copy(alpha = 0.65f)

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (isTarget) FplGreen.copy(alpha = 0.16f) else Color.Transparent)
                    .border(
                        width = if (isTarget) 1.dp else 0.dp,
                        color = if (isTarget) FplGreen.copy(alpha = 0.55f) else Color.Transparent,
                        shape = RoundedCornerShape(10.dp)
                    )
                    .padding(horizontal = 8.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${row.rank}",
                    color = rankColor,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.ExtraBold,
                    modifier = Modifier.width(22.dp)
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    TeamBadgeIcon(
                        teamCode = row.team.code,
                        teamShort = row.team.shortName,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = row.team.shortName,
                        color = if (isTarget) FplGreen else FplText,
                        fontSize = 12.sp,
                        fontWeight = if (isTarget) FontWeight.ExtraBold else FontWeight.SemiBold
                    )
                }

                Text("${row.played}", color = FplText.copy(alpha = 0.8f), fontSize = 11.sp, textAlign = TextAlign.Center, modifier = Modifier.width(26.dp))
                Text("${row.won}", color = FplText.copy(alpha = 0.7f), fontSize = 11.sp, textAlign = TextAlign.Center, modifier = Modifier.width(24.dp))
                Text("${row.drawn}", color = FplText.copy(alpha = 0.7f), fontSize = 11.sp, textAlign = TextAlign.Center, modifier = Modifier.width(24.dp))
                Text("${row.lost}", color = FplText.copy(alpha = 0.7f), fontSize = 11.sp, textAlign = TextAlign.Center, modifier = Modifier.width(24.dp))

                val gdText = if (row.gd > 0) "+${row.gd}" else "${row.gd}"
                Text(gdText, color = FplText.copy(alpha = 0.8f), fontSize = 11.sp, textAlign = TextAlign.Center, modifier = Modifier.width(30.dp))

                Text(
                    text = "${row.points}",
                    color = if (isTarget) FplGreen else FplText,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.ExtraBold,
                    textAlign = TextAlign.End,
                    modifier = Modifier.width(30.dp)
                )

                // شريط المنطقة على يمين الصف
                Spacer(modifier = Modifier.width(6.dp))
                Box(
                    modifier = Modifier
                        .width(4.dp)
                        .height(20.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(zone?.color ?: Color.Transparent)
                )
            }

            // خط فاصل ملون عند حدود المناطق
            if (zone != nextZone && row.rank < totalTeams) {
                val lineColor = (zone ?: nextZone)?.color
                if (lineColor != null) {
                    HorizontalDivider(color = lineColor.copy(alpha = 0.6f), thickness = 1.dp)
                }
            }
        }

        // مفتاح الألوان
        FlowRow(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 8.dp, top = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            TableZone.entries.forEach { z ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(z.color)
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(tr(z.labelAr, z.labelEn), color = FplText.copy(alpha = 0.7f), fontSize = 11.sp)
                }
            }
        }
    }
}

internal fun computePremierLeagueStandings(
    fixtures: List<FixtureDto>,
    teamsMap: Map<Int, TeamDto>
): List<TeamStandingRow> {
    if (teamsMap.isEmpty()) return emptyList()

    data class MutableStats(
        var played: Int = 0,
        var won: Int = 0,
        var drawn: Int = 0,
        var lost: Int = 0,
        var gf: Int = 0,
        var ga: Int = 0,
        var points: Int = 0,
        val form: MutableList<String> = mutableListOf()
    )

    val statsMap = teamsMap.keys.associateWith { MutableStats() }

    val completedFixtures = fixtures
        .filter { (it.finished || it.finishedProvisional) && it.teamHScore != null && it.teamAScore != null }
        .sortedWith(compareBy({ it.event ?: 0 }, { it.kickoffTime ?: "" }))

    for (fix in completedFixtures) {
        val hGoals = fix.teamHScore ?: continue
        val aGoals = fix.teamAScore ?: continue
        val hStats = statsMap[fix.teamH]
        val aStats = statsMap[fix.teamA]

        if (hStats != null) {
            hStats.played++
            hStats.gf += hGoals
            hStats.ga += aGoals
            when {
                hGoals > aGoals -> {
                    hStats.won++
                    hStats.points += 3
                    hStats.form.add("W")
                }
                hGoals == aGoals -> {
                    hStats.drawn++
                    hStats.points += 1
                    hStats.form.add("D")
                }
                else -> {
                    hStats.lost++
                    hStats.form.add("L")
                }
            }
        }

        if (aStats != null) {
            aStats.played++
            aStats.gf += aGoals
            aStats.ga += hGoals
            when {
                aGoals > hGoals -> {
                    aStats.won++
                    aStats.points += 3
                    aStats.form.add("W")
                }
                aGoals == hGoals -> {
                    aStats.drawn++
                    aStats.points += 1
                    aStats.form.add("D")
                }
                else -> {
                    aStats.lost++
                    aStats.form.add("L")
                }
            }
        }
    }

    val sorted = teamsMap.values.sortedWith(
        compareByDescending<TeamDto> { statsMap[it.id]?.points ?: 0 }
            .thenByDescending { (statsMap[it.id]?.gf ?: 0) - (statsMap[it.id]?.ga ?: 0) }
            .thenByDescending { statsMap[it.id]?.gf ?: 0 }
            .thenBy { it.name }
    )

    return sorted.mapIndexed { index, teamDto ->
        val s = statsMap[teamDto.id] ?: MutableStats()
        TeamStandingRow(
            rank = index + 1,
            team = teamDto,
            played = s.played,
            won = s.won,
            drawn = s.drawn,
            lost = s.lost,
            gf = s.gf,
            ga = s.ga,
            points = s.points,
            recentForm = s.form.takeLast(5)
        )
    }
}
