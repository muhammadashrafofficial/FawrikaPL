package com.example.fawrikapl.features.home.live

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.TrendingDown
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.fawrikapl.core.model.FixtureDto
import com.example.fawrikapl.core.model.PlayerDto
import com.example.fawrikapl.ui.theme.FplCyan
import com.example.fawrikapl.ui.theme.FplDarkBg
import com.example.fawrikapl.ui.theme.FplGreen
import com.example.fawrikapl.ui.theme.FplPink
import com.example.fawrikapl.ui.theme.FplPurple
import com.example.fawrikapl.ui.theme.FplSurface
import com.example.fawrikapl.ui.theme.FplText
import java.util.Locale
import kotlin.math.abs

@Composable
fun LiveRankHeaderCard(
    insights: LiveTeamInsights,
    gwId: Int,
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(false) }

    val isRankUp = insights.rankDelta >= 0
    val deltaColor = if (isRankUp) FplGreen else FplPink
    val arrowSymbol = if (isRankUp) "▲" else "▼"
    val formattedRank = String.format(Locale.US, "%,d", insights.liveOverallRank)
    val formattedBaselineRank = String.format(Locale.US, "%,d", insights.baselineOverallRank)
    val formattedDelta = String.format(Locale.US, "%,d", abs(insights.rankDelta))
    val formattedPct = String.format(Locale.US, "%.1f%%", abs(insights.rankDeltaPercent))

    val safety = insights.safetyScore.coerceAtLeast(0)
    val userPts = insights.liveGwPoints.coerceAtLeast(0)
    val margin = insights.liveGwPoints - insights.safetyScore
    val isAboveSafety = margin >= 0
    val safetyStatusColor = if (isAboveSafety) FplGreen else FplPink

    val pointsSubtitle = buildString {
        if (insights.projectedBonusTotal > 0) {
            append("+${insights.projectedBonusTotal} bonus")
        } else {
            append("Net")
        }
        if (insights.transferHitsCost > 0) {
            append(" (-${insights.transferHitsCost} hit)")
        }
    }
    val pointsSubColor = if (insights.transferHitsCost > 0) FplPink else FplCyan

    val infiniteTransition = rememberInfiniteTransition(label = "live_pulse")
    val pulseAlpha by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = 0.25f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 850),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_alpha"
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        FplPurple.copy(alpha = 0.88f),
                        FplSurface,
                        FplDarkBg
                    )
                )
            )
            .border(
                width = 1.dp,
                color = if (insights.hasAnyLiveMatch) FplGreen.copy(alpha = 0.55f) else FplCyan.copy(alpha = 0.32f),
                shape = RoundedCornerShape(18.dp)
            )
            .clickable { expanded = !expanded }
            .padding(horizontal = 12.dp, vertical = 10.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            // 1. الصف العلوي المدمج: الترتيب العام (يسار) مقابل نقاط الجولة (يمين)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1.35f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (insights.hasAnyLiveMatch) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .alpha(pulseAlpha)
                                    .clip(CircleShape)
                                    .background(FplGreen)
                            )
                        }
                        Text(
                            text = if (insights.hasAnyLiveMatch) "LIVE RANK" else "OVERALL RANK",
                            color = FplText.copy(alpha = 0.68f),
                            fontSize = 9.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 0.5.sp
                        )
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(deltaColor.copy(alpha = 0.16f))
                                .border(0.7.dp, deltaColor.copy(alpha = 0.5f), RoundedCornerShape(6.dp))
                                .padding(horizontal = 6.dp, vertical = 1.5.dp)
                        ) {
                            val badgeText = if (insights.rankDelta == 0) {
                                "• 0"
                            } else {
                                "$arrowSymbol $formattedDelta ($formattedPct)"
                            }
                            Text(
                                text = badgeText,
                                color = deltaColor,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = formattedRank,
                        color = FplText,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Black,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Column(
                    modifier = Modifier.weight(0.95f),
                    horizontalAlignment = Alignment.End
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Text(
                            text = "GW$gwId PTS",
                            color = FplText.copy(alpha = 0.68f),
                            fontSize = 9.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 0.5.sp
                        )
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(pointsSubColor.copy(alpha = 0.14f))
                                .border(0.7.dp, pointsSubColor.copy(alpha = 0.45f), RoundedCornerShape(6.dp))
                                .padding(horizontal = 6.dp, vertical = 1.5.dp)
                        ) {
                            Text(
                                text = pointsSubtitle,
                                color = pointsSubColor,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text(
                            text = "${insights.liveGwPoints}",
                            color = FplGreen,
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Black
                        )
                        Spacer(modifier = Modifier.width(3.dp))
                        Text(
                            text = if (insights.transferHitsCost > 0) "NET" else "PTS",
                            color = FplGreen.copy(alpha = 0.85f),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier.padding(bottom = 3.dp)
                        )
                    }
                }
            }

            HorizontalDivider(
                thickness = 0.8.dp,
                color = FplText.copy(alpha = 0.1f)
            )

            // 2. شريط قياس الأمان (Safety Score Gauge)
            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (insights.isUsingTierSampleEo) "TIER SAFETY: $safety PTS" else "SAFETY: $safety PTS",
                        color = FplText.copy(alpha = 0.9f),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 0.4.sp
                    )

                    Text(
                        text = if (isAboveSafety) "+$margin ABOVE SAFETY" else "${abs(margin)} BELOW SAFETY",
                        color = safetyStatusColor,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 0.3.sp
                    )
                }

                BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                    val trackWidth = maxWidth
                    val scaleMax = maxOf(
                        (safety * 1.42f).toInt(),
                        (userPts * 1.18f).toInt(),
                        10
                    ).toFloat()
                    val safetyFraction = (safety / scaleMax).coerceIn(0.08f, 0.90f)
                    val userFraction = (userPts / scaleMax).coerceIn(0.03f, 0.96f)

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(14.dp),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(CircleShape)
                                .background(FplText.copy(alpha = 0.12f))
                        )

                        Box(
                            modifier = Modifier
                                .fillMaxWidth(userFraction)
                                .height(6.dp)
                                .clip(CircleShape)
                                .background(
                                    Brush.horizontalGradient(
                                        colors = listOf(
                                            safetyStatusColor.copy(alpha = 0.65f),
                                            safetyStatusColor
                                        )
                                    )
                                )
                        )

                        val safetyOffsetX = (trackWidth * safetyFraction - 1.25.dp)
                            .coerceIn(0.dp, trackWidth - 2.5.dp)
                        Box(
                            modifier = Modifier
                                .offset(x = safetyOffsetX)
                                .width(2.5.dp)
                                .height(13.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(FplCyan)
                        )

                        val dotOffsetX = (trackWidth * userFraction - 5.dp)
                            .coerceIn(0.dp, trackWidth - 10.dp)
                        Box(
                            modifier = Modifier
                                .offset(x = dotOffsetX)
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(safetyStatusColor)
                                .border(1.5.dp, FplDarkBg, CircleShape)
                        )
                    }
                }
            }

            // 3. شريط الحالة السفلي الموحد (الخاصية | التبديلات | المتبقي + زر التوسيع)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(FplDarkBg.copy(alpha = 0.72f))
                    .border(0.8.dp, FplText.copy(alpha = 0.1f), RoundedCornerShape(10.dp))
                    .padding(vertical = 5.dp, horizontal = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Bolt,
                        contentDescription = null,
                        tint = FplGreen,
                        modifier = Modifier.size(11.dp)
                    )
                    Spacer(modifier = Modifier.width(3.dp))
                    Text(
                        text = "CHIP: ${insights.activeChipLabel ?: "NONE"}",
                        color = if (insights.activeChipLabel != null) FplGreen else FplText.copy(alpha = 0.78f),
                        fontSize = 9.sp,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Box(
                    modifier = Modifier
                        .width(1.dp)
                        .height(12.dp)
                        .background(FplText.copy(alpha = 0.14f))
                )

                Row(
                    modifier = Modifier.weight(0.9f),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Sync,
                        contentDescription = null,
                        tint = if (insights.pendingAutoSubsCount > 0) Color(0xFFFFB703) else FplCyan,
                        modifier = Modifier.size(11.dp)
                    )
                    Spacer(modifier = Modifier.width(3.dp))
                    Text(
                        text = "SUBS: ${insights.pendingAutoSubsCount}",
                        color = if (insights.pendingAutoSubsCount > 0) Color(0xFFFFB703) else FplText.copy(alpha = 0.78f),
                        fontSize = 9.sp,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1
                    )
                }

                Box(
                    modifier = Modifier
                        .width(1.dp)
                        .height(12.dp)
                        .background(FplText.copy(alpha = 0.14f))
                )

                val leftText = when {
                    insights.playersLeftCount == 0 -> "ALL PLAYED"
                    insights.isCaptainLeft -> "${insights.playersLeftCount} LEFT + (C)"
                    else -> "${insights.playersLeftCount} LEFT"
                }
                Row(
                    modifier = Modifier.weight(1.1f),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Schedule,
                        contentDescription = null,
                        tint = if (insights.playersLeftCount > 0) FplCyan else FplText.copy(alpha = 0.6f),
                        modifier = Modifier.size(11.dp)
                    )
                    Spacer(modifier = Modifier.width(3.dp))
                    Text(
                        text = leftText,
                        color = if (insights.playersLeftCount > 0) FplCyan else FplText.copy(alpha = 0.68f),
                        fontSize = 9.sp,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.width(2.dp))
                    Icon(
                        imageVector = if (expanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                        contentDescription = if (expanded) "Collapse" else "Expand",
                        tint = FplText.copy(alpha = 0.6f),
                        modifier = Modifier.size(14.dp)
                    )
                }
            }

            // 4. القسم التوسعي (Rank Movers & Tier Pacing) عند الضغط على الكارت
            AnimatedVisibility(
                visible = expanded,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 2.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(FplDarkBg.copy(alpha = 0.55f))
                            .padding(horizontal = 10.dp, vertical = 7.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = if (insights.isAnchoredToPreGwRank) "PRE-GW RANK" else "BASELINE RANK",
                                color = FplText.copy(alpha = 0.55f),
                                fontSize = 8.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = formattedBaselineRank,
                                color = FplText,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }

                        if (insights.tierAvgPlayersLeft != null) {
                            val tierAvgStr = String.format(Locale.US, "%.1f", insights.tierAvgPlayersLeft)
                            val hasAdvantage = insights.playersLeftCount > insights.tierAvgPlayersLeft
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = "REMAINING VS TIER AVG",
                                    color = FplText.copy(alpha = 0.55f),
                                    fontSize = 8.5.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "You: ${insights.playersLeftCount}  •  Tier: $tierAvgStr",
                                    color = if (hasAdvantage) FplGreen else FplCyan,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                        }
                    }

                    if (insights.topRankHero != null || insights.topRankThreat != null) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            RankMoverMiniCard(
                                title = "RANK HERO",
                                mover = insights.topRankHero,
                                isPositive = true,
                                modifier = Modifier.weight(1f)
                            )
                            RankMoverMiniCard(
                                title = "RANK THREAT",
                                mover = insights.topRankThreat,
                                isPositive = false,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RankMoverMiniCard(
    title: String,
    mover: RankMoverInfo?,
    isPositive: Boolean,
    modifier: Modifier = Modifier
) {
    val accent = if (isPositive) FplGreen else FplPink
    val icon = if (isPositive) {
        Icons.AutoMirrored.Filled.TrendingUp
    } else {
        Icons.AutoMirrored.Filled.TrendingDown
    }

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(accent.copy(alpha = 0.10f))
            .border(0.8.dp, accent.copy(alpha = 0.38f), RoundedCornerShape(12.dp))
            .padding(horizontal = 9.dp, vertical = 7.dp),
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(12.dp)
            )
            Text(
                text = title,
                color = accent,
                fontSize = 8.5.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = 0.4.sp
            )
        }

        if (mover == null) {
            Text(
                text = "Neutral so far",
                color = FplText.copy(alpha = 0.55f),
                fontSize = 10.5.sp,
                fontWeight = FontWeight.SemiBold
            )
        } else {
            val capSuffix = when (mover.userMultiplier) {
                3 -> " (TC)"
                2 -> " (C)"
                else -> ""
            }
            Text(
                text = "${mover.playerName}$capSuffix",
                color = FplText,
                fontSize = 12.sp,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            val netPtsFormatted = String.format(Locale.US, "%.1f", abs(mover.netPointsGainVsTier))
            val eoFormatted = String.format(Locale.US, "%.0f%%", mover.effectiveOwnershipPercent)
            val sign = if (isPositive) "+" else "-"
            Text(
                text = "${mover.totalPoints} pts • EO $eoFormatted ($sign$netPtsFormatted)",
                color = accent.copy(alpha = 0.92f),
                fontSize = 9.5.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlayerLiveBreakdownSheet(
    player: PlayerDto,
    playerTitle: String,
    badgeInfo: LivePlayerBadgeInfo?,
    breakdown: PlayerLiveBreakdown?,
    fixtures: List<FixtureDto>,
    onDismiss: () -> Unit
) {
    val bpsRankInfo = remember(player.id, player.teamId, fixtures) {
        val match = fixtures.find { it.teamH == player.teamId || it.teamA == player.teamId }
        val bpsGroup = match?.stats?.find { it.identifier == "bps" }
        val allBps = (bpsGroup?.home.orEmpty() + bpsGroup?.away.orEmpty()).sortedByDescending { it.value }
        val idx = allBps.indexOfFirst { it.element == player.id }
        if (idx != -1) Pair(idx + 1, allBps[idx].value) else null
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = FplSurface,
        contentColor = FplText,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = playerTitle,
                        color = FplText,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Black
                    )
                    if (bpsRankInfo != null) {
                        Text(
                            text = "Match BPS Rank: #${bpsRankInfo.first} (${bpsRankInfo.second} BPS)",
                            color = FplCyan,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .background(FplGreen.copy(alpha = 0.18f))
                        .border(1.dp, FplGreen.copy(alpha = 0.6f), RoundedCornerShape(14.dp))
                        .padding(horizontal = 14.dp, vertical = 8.dp)
                ) {
                    val total = badgeInfo?.totalLivePoints ?: breakdown?.totalPoints ?: player.gwPoints
                    Text(
                        text = "$total PTS",
                        color = FplGreen,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Black
                    )
                }
            }

            if (badgeInfo != null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(FplDarkBg.copy(alpha = 0.75f))
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(
                            text = "TIER EFFECTIVE OWNERSHIP",
                            color = FplText.copy(alpha = 0.6f),
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = String.format(Locale.US, "%.1f%%", badgeInfo.effectiveOwnershipPercent),
                            color = FplText,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = "RANK IMPACT",
                            color = FplText.copy(alpha = 0.6f),
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                        val impact = badgeInfo.estimatedRankImpact
                        val impactColor = if (impact >= 0) FplGreen else FplPink
                        val formatted = String.format(Locale.US, "%,d", abs(impact))
                        Text(
                            text = if (impact == 0) "Neutral" else "${if (impact > 0) "▲ +" else "▼ -"}$formatted",
                            color = impactColor,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            }

            Text(
                text = "POINTS BREAKDOWN",
                color = FplText.copy(alpha = 0.65f),
                fontSize = 11.sp,
                fontWeight = FontWeight.ExtraBold
            )

            val statRows = breakdown?.stats.orEmpty()
            if (statRows.isEmpty()) {
                Text(
                    text = "No live match events recorded yet.",
                    color = FplText.copy(alpha = 0.6f),
                    fontSize = 13.sp
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    statRows.forEach { item ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(FplDarkBg.copy(alpha = 0.55f))
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = item.label,
                                color = FplText,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            val ptsColor = if (item.points >= 0) FplGreen else FplPink
                            Text(
                                text = "${if (item.points > 0) "+" else ""}${item.points} pts",
                                color = ptsColor,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }
                }
            }

            if (badgeInfo != null && badgeInfo.pendingBonus > 0) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(FplCyan.copy(alpha = 0.14f))
                        .border(0.8.dp, FplCyan.copy(alpha = 0.5f), RoundedCornerShape(10.dp))
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Projected Live Bonus (BPS)",
                        color = FplCyan,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "+${badgeInfo.pendingBonus} pts",
                        color = FplCyan,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }
        }
    }
}