package com.example.fawrikapl.features.home.home_cards.match_center

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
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
import com.example.fawrikapl.core.designsystem.TeamKitIcon
import com.example.fawrikapl.core.model.FixtureDto
import com.example.fawrikapl.core.model.FixtureStatEntryDto
import com.example.fawrikapl.core.model.FixtureStatGroupDto
import com.example.fawrikapl.core.model.PlayerDto
import com.example.fawrikapl.core.model.TeamDto
import com.example.fawrikapl.ui.theme.FplCyan
import com.example.fawrikapl.ui.theme.FplDarkBg
import com.example.fawrikapl.ui.theme.FplGreen
import com.example.fawrikapl.ui.theme.FplPink
import com.example.fawrikapl.ui.theme.FplPurple
import com.example.fawrikapl.ui.theme.FplSurface
import com.example.fawrikapl.ui.theme.FplText

private data class MatchEventCategory(
    val identifier: String,
    val badge: String,
    val title: String,
    val accentColor: Color
)

private fun buildEventCategories(): List<MatchEventCategory> = listOf(
    MatchEventCategory("goals_scored", "⚽", "Goals", FplGreen),
    MatchEventCategory("assists", "👟", "Assists", FplCyan),
    MatchEventCategory("penalties_saved", "🧤", "Penalties Saved", FplGreen),
    MatchEventCategory("penalties_missed", "❌", "Penalties Missed", FplPink),
    MatchEventCategory("own_goals", "🥅", "Own Goals", FplPink),
    MatchEventCategory("red_cards", "🟥", "Red Cards", FplPink),
    MatchEventCategory("yellow_cards", "🟨", "Yellow Cards", Color(0xFFFFD600))
)

@Composable
internal fun MatchStatsAndEventsSection(
    fixture: FixtureDto,
    homeTeam: TeamDto?,
    awayTeam: TeamDto?,
    playersById: Map<Int, PlayerDto>,
    myTeamPlayerIds: Set<Int>,
    onPlayerClick: (PlayerDto) -> Unit
) {
    val statsList = fixture.stats.orEmpty()
    val bonusConfirmed = fixture.finished &&
        statsList.any {
            it.identifier == "bonus" && (!it.home.isNullOrEmpty() || !it.away.isNullOrEmpty())
        }

    val bpsGroup = statsList.find { it.identifier == "bps" }
    val bonusGroup = statsList.find { it.identifier == "bonus" }

    val eventSections = remember(statsList) {
        buildEventCategories().mapNotNull { category ->
            val group = statsList.find { it.identifier == category.identifier }
            if (group != null && (!group.home.isNullOrEmpty() || !group.away.isNullOrEmpty())) {
                category to group
            } else null
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (eventSections.isNotEmpty()) {
            MatchEventsCard(
                homeShort = homeTeam?.shortName ?: "HOME",
                awayShort = awayTeam?.shortName ?: "AWAY",
                eventSections = eventSections,
                playersById = playersById,
                myTeamPlayerIds = myTeamPlayerIds,
                onPlayerClick = onPlayerClick
            )
        }

        val bpsHome = bpsGroup?.home.orEmpty().sortedByDescending { it.value }.take(5)
        val bpsAway = bpsGroup?.away.orEmpty().sortedByDescending { it.value }.take(5)
        val combinedBps = (bpsHome + bpsAway).sortedByDescending { it.value }.take(6)

        if (combinedBps.isNotEmpty()) {
            MatchBpsCard(
                isConfirmed = bonusConfirmed,
                bpsHome = bpsHome,
                bpsAway = bpsAway,
                combinedBps = combinedBps,
                bonusGroup = bonusGroup,
                homeTeam = homeTeam,
                awayTeam = awayTeam,
                playersById = playersById,
                myTeamPlayerIds = myTeamPlayerIds,
                onPlayerClick = onPlayerClick
            )
        }
    }
}

@Composable
private fun MatchEventsCard(
    homeShort: String,
    awayShort: String,
    eventSections: List<Pair<MatchEventCategory, FixtureStatGroupDto>>,
    playersById: Map<Int, PlayerDto>,
    myTeamPlayerIds: Set<Int>,
    onPlayerClick: (PlayerDto) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(FplSurface)
            .border(1.dp, FplText.copy(alpha = 0.08f), RoundedCornerShape(22.dp))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = homeShort,
                color = FplCyan,
                fontSize = 11.sp,
                fontWeight = FontWeight.ExtraBold
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(FplGreen)
                )
                Text(
                    text = "MATCH EVENTS",
                    color = FplText,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 0.8.sp
                )
            }

            Text(
                text = awayShort,
                color = FplPink,
                fontSize = 11.sp,
                fontWeight = FontWeight.ExtraBold
            )
        }

        HorizontalDivider(color = FplText.copy(alpha = 0.07f))

        eventSections.forEachIndexed { index, (category, group) ->
            RedesignedFixtureEventRow(
                category = category,
                homeEntries = group.home.orEmpty(),
                awayEntries = group.away.orEmpty(),
                playersById = playersById,
                myTeamPlayerIds = myTeamPlayerIds,
                onPlayerClick = onPlayerClick
            )

            if (index < eventSections.lastIndex) {
                HorizontalDivider(color = FplText.copy(alpha = 0.05f))
            }
        }
    }
}

@Composable
private fun MatchBpsCard(
    isConfirmed: Boolean,
    bpsHome: List<FixtureStatEntryDto>,
    bpsAway: List<FixtureStatEntryDto>,
    combinedBps: List<FixtureStatEntryDto>,
    bonusGroup: FixtureStatGroupDto?,
    homeTeam: TeamDto?,
    awayTeam: TeamDto?,
    playersById: Map<Int, PlayerDto>,
    myTeamPlayerIds: Set<Int>,
    onPlayerClick: (PlayerDto) -> Unit
) {
    val projectedBonusMap = remember(isConfirmed, bpsHome, bpsAway, bonusGroup) {
        if (isConfirmed) {
            (bonusGroup?.home.orEmpty() + bonusGroup?.away.orEmpty())
                .associate { it.element to it.value }
        } else {
            computeProjectedBonusMap(bpsHome + bpsAway)
        }
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = FplSurface)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (isConfirmed) "⭐ Final Bonus Points (BPS)" else "⭐ Live BPS & Projected Bonus",
                    color = FplGreen,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.ExtraBold
                )
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(FplDarkBg)
                        .padding(horizontal = 7.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = if (isConfirmed) "CONFIRMED" else "PROJECTION",
                        color = if (isConfirmed) FplGreen else Color(0xFFFFB703),
                        fontSize = 9.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }

            HorizontalDivider(color = FplText.copy(alpha = 0.08f))

            combinedBps.forEachIndexed { rankIndex, entry ->
                val player = playersById[entry.element]
                val isHomePlayer = bpsHome.any { it.element == entry.element }
                BpsPlayerRow(
                    rank = rankIndex + 1,
                    entry = entry,
                    player = player,
                    team = if (isHomePlayer) homeTeam else awayTeam,
                    bonusPts = projectedBonusMap[entry.element] ?: 0,
                    isMine = entry.element in myTeamPlayerIds,
                    onClick = { player?.let(onPlayerClick) }
                )
            }
        }
    }
}

@Composable
private fun BpsPlayerRow(
    rank: Int,
    entry: FixtureStatEntryDto,
    player: PlayerDto?,
    team: TeamDto?,
    bonusPts: Int,
    isMine: Boolean,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(if (isMine) FplGreen.copy(alpha = 0.15f) else FplDarkBg.copy(alpha = 0.6f))
            .clickable(enabled = player != null, onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f)
        ) {
            Box(
                modifier = Modifier
                    .size(22.dp)
                    .clip(CircleShape)
                    .background(if (bonusPts > 0) FplGreen else FplSurface),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "$rank",
                    color = if (bonusPts > 0) FplPurple else FplText,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }

            Spacer(modifier = Modifier.width(8.dp))

            TeamKitIcon(
                teamCode = team?.code,
                teamShort = team?.shortName ?: "PL",
                isGoalkeeper = player?.position == 1,
                modifier = Modifier.size(30.dp)
            )

            Spacer(modifier = Modifier.width(8.dp))

            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = player?.name ?: "Player #${entry.element}",
                        color = if (isMine) FplGreen else FplText,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                    if (isMine) {
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "★ YOURS",
                            color = FplGreen,
                            fontSize = 8.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
                Text(
                    text = "${team?.shortName ?: ""} • ${player?.positionName ?: ""}",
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
                text = "${entry.value} bps",
                color = FplText.copy(alpha = 0.7f),
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold
            )

            if (bonusPts > 0) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(FplGreen)
                        .padding(horizontal = 7.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = "+$bonusPts PTS",
                        color = FplPurple,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }
        }
    }
}

@Composable
private fun RedesignedFixtureEventRow(
    category: MatchEventCategory,
    homeEntries: List<FixtureStatEntryDto>,
    awayEntries: List<FixtureStatEntryDto>,
    playersById: Map<Int, PlayerDto>,
    myTeamPlayerIds: Set<Int>,
    onPlayerClick: (PlayerDto) -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(category.accentColor.copy(alpha = 0.14f))
                    .border(
                        width = 0.8.dp,
                        color = category.accentColor.copy(alpha = 0.35f),
                        shape = CircleShape
                    )
                    .padding(horizontal = 10.dp, vertical = 3.dp)
            ) {
                Text(
                    text = "${category.badge}  ${category.title}",
                    color = category.accentColor,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min),
            verticalAlignment = Alignment.Top
        ) {
            EventTeamColumn(
                entries = homeEntries,
                playersById = playersById,
                myTeamPlayerIds = myTeamPlayerIds,
                accentColor = category.accentColor,
                alignEnd = true,
                onPlayerClick = onPlayerClick,
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 8.dp)
            )

            Box(
                modifier = Modifier
                    .width(1.dp)
                    .fillMaxHeight()
                    .background(FplText.copy(alpha = 0.08f))
            )

            EventTeamColumn(
                entries = awayEntries,
                playersById = playersById,
                myTeamPlayerIds = myTeamPlayerIds,
                accentColor = category.accentColor,
                alignEnd = false,
                onPlayerClick = onPlayerClick,
                modifier = Modifier
                    .weight(1f)
                    .padding(start = 8.dp)
            )
        }
    }
}

@Composable
private fun EventTeamColumn(
    entries: List<FixtureStatEntryDto>,
    playersById: Map<Int, PlayerDto>,
    myTeamPlayerIds: Set<Int>,
    accentColor: Color,
    alignEnd: Boolean,
    onPlayerClick: (PlayerDto) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        horizontalAlignment = if (alignEnd) Alignment.End else Alignment.Start,
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        entries.forEach { entry ->
            val player = playersById[entry.element]
            EventPlayerChip(
                playerName = player?.name ?: "Player #${entry.element}",
                count = entry.value,
                isMyPlayer = entry.element in myTeamPlayerIds,
                accentColor = accentColor,
                alignEnd = alignEnd,
                enabled = player != null,
                onClick = { player?.let(onPlayerClick) }
            )
        }
    }
}

@Composable
private fun EventPlayerChip(
    playerName: String,
    count: Int,
    isMyPlayer: Boolean,
    accentColor: Color,
    alignEnd: Boolean,
    enabled: Boolean,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(
                if (isMyPlayer) FplGreen.copy(alpha = 0.14f)
                else FplDarkBg.copy(alpha = 0.8f)
            )
            .border(
                width = if (isMyPlayer) 1.dp else 0.6.dp,
                color = if (isMyPlayer) FplGreen.copy(alpha = 0.45f)
                else FplText.copy(alpha = 0.06f),
                shape = RoundedCornerShape(10.dp)
            )
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        if (!alignEnd) {
            EventChipDecorations(count = count, isMyPlayer = isMyPlayer, accentColor = accentColor, badgeFirst = true)
        }

        Text(
            text = playerName,
            color = if (isMyPlayer) FplGreen else FplText,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f, fill = false)
        )

        if (alignEnd) {
            EventChipDecorations(count = count, isMyPlayer = isMyPlayer, accentColor = accentColor, badgeFirst = false)
        }
    }
}

@Composable
private fun EventChipDecorations(
    count: Int,
    isMyPlayer: Boolean,
    accentColor: Color,
    badgeFirst: Boolean
) {
    val badge: @Composable () -> Unit = {
        if (count > 1) EventMultiplierBadge(count = count, accentColor = accentColor)
    }
    val star: @Composable () -> Unit = {
        if (isMyPlayer) {
            Text(
                text = "★",
                color = FplGreen,
                fontSize = 10.sp,
                fontWeight = FontWeight.Black
            )
        }
    }
    if (badgeFirst) {
        badge()
        star()
    } else {
        star()
        badge()
    }
}

@Composable
private fun EventMultiplierBadge(
    count: Int,
    accentColor: Color
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(5.dp))
            .background(accentColor.copy(alpha = 0.2f))
            .padding(horizontal = 5.dp, vertical = 1.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = "x$count",
            color = accentColor,
            fontSize = 9.sp,
            fontWeight = FontWeight.ExtraBold
        )
    }
}
