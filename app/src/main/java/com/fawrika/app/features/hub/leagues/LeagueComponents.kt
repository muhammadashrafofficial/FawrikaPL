package com.fawrika.app.features.hub.leagues

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fawrika.app.core.designsystem.AppThemeMode
import com.fawrika.app.core.designsystem.FplCyan
import com.fawrika.app.core.designsystem.FplDarkBg
import com.fawrika.app.core.designsystem.FplGreen
import com.fawrika.app.core.designsystem.FplPink
import com.fawrika.app.core.designsystem.FplSurface
import com.fawrika.app.core.designsystem.FplText
import com.fawrika.app.core.designsystem.ThemeState
import com.fawrika.app.core.localization.tr
import com.fawrika.app.core.model.LeagueCategory
import com.fawrika.app.core.model.LeagueSortMode
import com.fawrika.app.core.model.LeagueStandingEntryDto
import com.fawrika.app.core.model.LeagueSummaryDto
import java.util.Locale
import kotlin.math.abs

private fun formatShortChip(chip: String?): String? = when (chip?.lowercase()) {
    "3xc" -> "TC"
    "bboost" -> "BB"
    "freehit" -> "FH"
    "wildcard" -> "WC"
    else -> null
}

private fun formatLeagueRank(rank: Int): String = if (rank > 0) {
    String.format(Locale.US, "%,d", rank)
} else {
    "-"
}

private fun formatCompactDelta(diff: Int): String {
    val absDiff = abs(diff)
    return when {
        absDiff >= 1_000_000 -> String.format(Locale.US, "%.1fM", absDiff / 1_000_000f)
        absDiff >= 10_000 -> "${absDiff / 1_000}k"
        else -> String.format(Locale.US, "%,d", absDiff)
    }
}

@Composable
fun TopStandingsSpotlightSection(
    topLeagues: List<LeagueSummaryDto>,
    onSelectLeague: (LeagueSummaryDto) -> Unit
) {
    if (topLeagues.isEmpty()) return

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.padding(top = 2.dp)
        ) {
            Icon(
                imageVector = Icons.Default.Star,
                contentDescription = null,
                tint = Color(0xFFF59E0B),
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = tr("أفضل المراكز", "TOP STANDINGS"),
                color = FplText.copy(alpha = 0.65f),
                fontSize = 11.5.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 0.6.sp
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            topLeagues.take(2).forEachIndexed { index, league ->
                TopStandingSpotlightCard(
                    league = league,
                    isFirst = index == 0,
                    onClick = { onSelectLeague(league) },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
fun TopStandingSpotlightCard(
    league: LeagueSummaryDto,
    isFirst: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isDark = ThemeState.currentMode == AppThemeMode.DARK
    val accentColor = if (isFirst) FplGreen else FplCyan
    val badgeIconTint = if (isFirst) Color(0xFFF59E0B) else FplCyan
    val rankDiff = if (league.entryLastRank > 0 && league.entryRank > 0) {
        league.entryLastRank - league.entryRank
    } else 0

    val cardShape = RoundedCornerShape(18.dp)

    Box(
        modifier = modifier
            .clip(cardShape)
            .background(FplSurface)
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        accentColor.copy(alpha = if (isDark) 0.11f else 0.06f),
                        Color.Transparent
                    )
                )
            )
            .border(
                width = 1.2.dp,
                color = accentColor.copy(alpha = if (isDark) 0.55f else 0.70f),
                shape = cardShape
            )
            .clickable(onClick = onClick)
            .padding(13.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .clip(CircleShape)
                        .background(badgeIconTint.copy(alpha = if (isDark) 0.16f else 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.EmojiEvents,
                        contentDescription = null,
                        tint = badgeIconTint,
                        modifier = Modifier.size(17.dp)
                    )
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(
                                if (isFirst) Color(0xFFF59E0B).copy(alpha = if (isDark) 0.22f else 0.20f)
                                else FplText.copy(alpha = if (isDark) 0.12f else 0.08f)
                            )
                            .padding(horizontal = 7.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = "#${formatLeagueRank(league.entryRank)}",
                            color = if (isFirst) {
                                if (isDark) Color(0xFFFBBF24) else Color(0xFFB45309)
                            } else FplText,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1
                        )
                    }

                    if (rankDiff != 0) {
                        val pillColor = if (rankDiff > 0) FplGreen else FplPink
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(pillColor)
                                .padding(horizontal = 6.dp, vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(1.dp)
                        ) {
                            Icon(
                                imageVector = if (rankDiff > 0) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(12.dp)
                            )
                            Text(
                                text = formatCompactDelta(rankDiff),
                                color = Color.White,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = league.name,
                    color = FplText,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 14.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = if (league.entryLastRank > 0) {
                        tr("السابق: #${formatLeagueRank(league.entryLastRank)}", "Last: #${formatLeagueRank(league.entryLastRank)}")
                    } else {
                        tr("دوري خاص", "Private league")
                    },
                    color = FplText.copy(alpha = 0.58f),
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun CompactLeagueSectionHeader(
    title: String,
    count: Int
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 8.dp, bottom = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            color = FplText.copy(alpha = 0.62f),
            fontSize = 11.5.sp,
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = 0.5.sp
        )
        Text(
            text = "$count",
            color = FplCyan,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.ExtraBold
        )
    }
}

@Composable
fun GroupedLeaguesContainer(
    leagues: List<LeagueSummaryDto>,
    category: LeagueCategory,
    onSelectLeague: (LeagueSummaryDto) -> Unit
) {
    val containerShape = RoundedCornerShape(18.dp)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(containerShape)
            .background(FplSurface)
            .border(1.dp, FplText.copy(alpha = 0.08f), containerShape)
    ) {
        leagues.forEachIndexed { index, league ->
            CompactLeagueRow(
                league = league,
                category = category,
                onClick = { onSelectLeague(league) }
            )
            if (index < leagues.lastIndex) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp)
                        .height(1.dp)
                        .background(FplText.copy(alpha = 0.07f))
                )
            }
        }
    }
}

@Composable
private fun CompactLeagueRow(
    league: LeagueSummaryDto,
    category: LeagueCategory,
    onClick: () -> Unit
) {
    val isDark = ThemeState.currentMode == AppThemeMode.DARK
    val rankDiff = if (league.entryLastRank > 0 && league.entryRank > 0) {
        league.entryLastRank - league.entryRank
    } else 0

    val leadingIcon = when (category) {
        LeagueCategory.INVITATIONAL -> Icons.Default.Groups
        LeagueCategory.GENERAL -> Icons.Default.Public
        LeagueCategory.BROADCASTER -> Icons.Default.LiveTv
    }
    val categoryLabel = when (category) {
        LeagueCategory.INVITATIONAL -> tr("دوري خاص", "Private League")
        LeagueCategory.GENERAL -> tr("دوري عام", "Global League")
        LeagueCategory.BROADCASTER -> tr("دوري قناة", "Broadcaster")
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .background(if (isDark) FplText.copy(alpha = 0.07f) else FplDarkBg),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = leadingIcon,
                contentDescription = null,
                tint = FplText.copy(alpha = 0.72f),
                modifier = Modifier.size(18.dp)
            )
        }

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = league.name,
                color = FplText,
                fontWeight = FontWeight.Bold,
                fontSize = 14.5.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = if (league.entryLastRank > 0) {
                    "$categoryLabel • ${tr("السابق #${formatLeagueRank(league.entryLastRank)}", "Last #${formatLeagueRank(league.entryLastRank)}")}"
                } else {
                    categoryLabel
                },
                color = FplText.copy(alpha = 0.56f),
                fontSize = 11.5.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = "#${formatLeagueRank(league.entryRank)}",
                color = FplText,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 14.5.sp,
                maxLines = 1
            )

            if (rankDiff != 0) {
                val pillColor = if (rankDiff > 0) FplGreen else FplPink
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(pillColor)
                        .padding(horizontal = 7.dp, vertical = 3.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(1.dp)
                ) {
                    Icon(
                        imageVector = if (rankDiff > 0) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(12.dp)
                    )
                    Text(
                        text = formatCompactDelta(rankDiff),
                        color = Color.White,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1
                    )
                }
            }

            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = FplText.copy(alpha = 0.34f),
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
fun LeagueSectionHeader(title: String, subtitle: String, count: Int) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 12.dp, bottom = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column {
            Text(text = title, color = FplCyan, fontWeight = FontWeight.ExtraBold, fontSize = 15.sp)
            Text(text = subtitle, color = FplText.copy(alpha = 0.6f), fontSize = 12.sp)
        }
        Surface(
            color = FplSurface,
            shape = RoundedCornerShape(50),
            border = BorderStroke(1.dp, FplCyan.copy(alpha = 0.4f))
        ) {
            Text(
                text = "$count",
                color = FplCyan,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
            )
        }
    }
}

@Composable
fun LeagueCardItem(
    league: LeagueSummaryDto,
    onClick: () -> Unit
) {
    val rankDiff = if (league.entryLastRank > 0 && league.entryRank > 0) {
        league.entryLastRank - league.entryRank
    } else {
        0
    }
    val indicatorColor = when {
        rankDiff > 0 -> FplGreen
        rankDiff < 0 -> FplPink
        else -> FplText.copy(alpha = 0.85f)
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() },
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = FplSurface)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = league.name,
                    color = FplText,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = if (league.entryLastRank > 0) {
                        tr("الترتيب السابق: #${league.entryLastRank}", "Last rank: #${league.entryLastRank}")
                    } else {
                        tr("دوري كلاسيك", "Classic league")
                    },
                    color = FplText.copy(alpha = 0.6f),
                    fontSize = 12.sp
                )
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = if (league.entryRank > 0) "#${league.entryRank}" else "-",
                        color = indicatorColor,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 17.sp
                    )
                    if (rankDiff != 0) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = if (rankDiff > 0) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                                contentDescription = null,
                                tint = indicatorColor,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "${abs(rankDiff)}",
                                color = indicatorColor,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.width(10.dp))
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = null,
                    tint = FplText.copy(alpha = 0.4f),
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
fun StandingRowItem(
    entry: LeagueStandingEntryDto,
    fallbackRank: Int,
    isCurrentUser: Boolean,
    sortMode: LeagueSortMode,
    monthName: String,
    onClick: () -> Unit
) {
    val displayRank = if (entry.rank > 0) entry.rank else fallbackRank
    val isWeeklyLeader = sortMode == LeagueSortMode.WEEKLY && displayRank == 1 && entry.eventPoints > 0
    val rankDiff = if (sortMode != LeagueSortMode.WEEKLY && entry.lastRank > 0 && displayRank > 0) {
        entry.lastRank - displayRank
    } else {
        0
    }
    val rankColor = when {
        rankDiff > 0 -> FplGreen
        rankDiff < 0 -> FplPink
        else -> FplText.copy(alpha = 0.6f)
    }

    val goldAccent = Color(0xFFFFD166)
    val borderModifier = when {
        isWeeklyLeader -> Modifier.border(1.5.dp, goldAccent, RoundedCornerShape(14.dp))
        isCurrentUser -> Modifier.border(1.5.dp, FplGreen, RoundedCornerShape(14.dp))
        else -> Modifier
    }
    val containerColor = when {
        isWeeklyLeader -> goldAccent.copy(alpha = 0.12f)
        isCurrentUser -> FplGreen.copy(alpha = 0.12f)
        else -> FplSurface
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .then(borderModifier),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = containerColor)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.width(48.dp)
                ) {
                    if (isWeeklyLeader) {
                        Icon(
                            imageVector = Icons.Default.EmojiEvents,
                            contentDescription = tr("متصدر الجولة", "GW Leader"),
                            tint = goldAccent,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "#1",
                            color = goldAccent,
                            fontWeight = FontWeight.Black,
                            fontSize = 12.sp
                        )
                    } else {
                        Text(
                            text = "$displayRank",
                            color = if (isCurrentUser) FplGreen else FplText,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 15.sp
                        )
                        if (rankDiff != 0) {
                            Text(
                                text = if (rankDiff > 0) "▲$rankDiff" else "▼${abs(rankDiff)}",
                                color = rankColor,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.width(8.dp))

                Column {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Text(
                            text = entry.teamName.ifEmpty { tr("فريق فانتازي", "FPL Team") },
                            color = when {
                                isWeeklyLeader -> goldAccent
                                isCurrentUser -> FplGreen
                                else -> FplText
                            },
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )

                        if (sortMode == LeagueSortMode.WEEKLY) {
                            val chipShort = formatShortChip(entry.activeChip)
                            if (chipShort != null) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(5.dp))
                                        .background(FplCyan.copy(alpha = 0.18f))
                                        .border(0.6.dp, FplCyan.copy(alpha = 0.6f), RoundedCornerShape(5.dp))
                                        .padding(horizontal = 5.dp, vertical = 1.dp)
                                ) {
                                    Text(
                                        text = chipShort,
                                        color = FplCyan,
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }
                            }
                        }
                    }

                    val defaultManager = tr("مدرب", "Manager")
                    val subtitleText = if (sortMode == LeagueSortMode.WEEKLY && entry.playersLeftCount != null) {
                        val leftLabel = if (entry.playersLeftCount == 0) {
                            tr("الكل لعب", "All played")
                        } else {
                            tr("متبقي ${entry.playersLeftCount}", "${entry.playersLeftCount} left")
                        }
                        "${entry.playerName.ifEmpty { defaultManager }} • $leftLabel"
                    } else {
                        entry.playerName.ifEmpty { defaultManager }
                    }

                    Text(
                        text = subtitleText,
                        color = FplText.copy(alpha = 0.65f),
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            val ptsShort = tr("ن", "P")
            Column(horizontalAlignment = Alignment.End) {
                when (sortMode) {
                    LeagueSortMode.WEEKLY -> {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "${entry.eventPoints} $ptsShort",
                                color = if (isWeeklyLeader) goldAccent else FplCyan,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 15.sp
                            )
                            if (entry.transferHitsCost > 0) {
                                Box(
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(FplPink.copy(alpha = 0.18f))
                                        .border(0.7.dp, FplPink.copy(alpha = 0.65f), CircleShape)
                                        .padding(horizontal = 6.dp, vertical = 1.dp)
                                ) {
                                    Text(
                                        text = "(-${entry.transferHitsCost})",
                                        color = FplPink,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }
                            }
                        }
                        Text(
                            text = tr("الإجمالي: ${entry.totalPoints}", "Total points: ${entry.totalPoints}"),
                            color = FplText.copy(alpha = 0.65f),
                            fontSize = 11.sp
                        )
                    }
                    LeagueSortMode.MONTHLY -> {
                        Text(
                            text = "${entry.totalPoints} $ptsShort",
                            color = FplGreen,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 15.sp
                        )
                        Text(
                            text = tr("شهر $monthName • الجولة: ${entry.eventPoints}", "Month $monthName GW: ${entry.eventPoints}"),
                            color = FplText.copy(alpha = 0.65f),
                            fontSize = 11.sp
                        )
                    }
                    LeagueSortMode.OVERALL -> {
                        Text(
                            text = "${entry.totalPoints} $ptsShort",
                            color = FplGreen,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 15.sp
                        )
                        Text(
                            text = tr("الجولة: ${entry.eventPoints}", "GW: ${entry.eventPoints}"),
                            color = FplText.copy(alpha = 0.75f),
                            fontSize = 12.sp
                        )
                    }
                }
            }
        }
    }
}
