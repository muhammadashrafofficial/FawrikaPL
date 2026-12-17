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
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fawrika.app.core.designsystem.FplCyan
import com.fawrika.app.core.designsystem.FplGreen
import com.fawrika.app.core.designsystem.FplPink
import com.fawrika.app.core.designsystem.FplSurface
import com.fawrika.app.core.designsystem.FplText
import com.fawrika.app.core.localization.tr
import com.fawrika.app.core.model.LeagueSortMode
import com.fawrika.app.core.model.LeagueStandingEntryDto
import com.fawrika.app.core.model.LeagueSummaryDto
import kotlin.math.abs

private fun formatShortChip(chip: String?): String? = when (chip?.lowercase()) {
    "3xc" -> "TC"
    "bboost" -> "BB"
    "freehit" -> "FH"
    "wildcard" -> "WC"
    else -> null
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
