package com.fawrika.app.features.home.analysis

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.EventSeat
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fawrika.app.core.designsystem.FplCyan
import com.fawrika.app.core.designsystem.FplDarkBg
import com.fawrika.app.core.designsystem.FplGreen
import com.fawrika.app.core.designsystem.FplPink
import com.fawrika.app.core.designsystem.FplSurface
import com.fawrika.app.core.designsystem.FplText
import java.util.Locale

private val AuditAmber = Color(0xFFFFB020)

@Composable
internal fun DecisionGradeHeroCard(
    audit: DecisionAuditUi,
    isArabic: Boolean
) {
    val gradeAccent = when {
        audit.overallScore >= 80 -> FplGreen
        audit.overallScore >= 65 -> FplCyan
        audit.overallScore >= 50 -> AuditAmber
        else -> FplPink
    }
    val borderSubtle = FplText.copy(alpha = 0.14f)
    val textMuted = FplText.copy(alpha = 0.65f)
    val capPct = "%.0f%%".format(Locale.US, audit.captainEfficiency * 100f)
    val roiPrefix = if (audit.netTransferRoi > 0) "+" else ""
    val roiColor = when {
        audit.netTransferRoi > 0 -> FplGreen
        audit.netTransferRoi < 0 -> FplPink
        else -> FplCyan
    }

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = FplSurface,
        border = BorderStroke(1.dp, gradeAccent.copy(alpha = 0.35f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        listOf(gradeAccent.copy(alpha = 0.12f), Color.Transparent)
                    )
                )
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(CircleShape)
                        .background(gradeAccent.copy(alpha = 0.16f))
                        .border(2.dp, gradeAccent, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = audit.overallGrade,
                            color = gradeAccent,
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Black,
                            lineHeight = 22.sp
                        )
                        Text(
                            text = "${audit.overallScore}/100",
                            color = Color.White.copy(alpha = 0.8f),
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = if (isArabic) "تقرير كشف القرارات" else "DECISION AUDIT",
                        color = Color.White,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = if (isArabic) {
                            "تقييم ذكي لاختيارات الكابتن، نقاط الدكة، وعائد التبديلات"
                        } else {
                            "Audit of captaincy accuracy, bench regret & transfer ROI"
                        },
                        color = textMuted,
                        fontSize = 11.5.sp,
                        lineHeight = 16.sp
                    )
                    if (audit.analyzedGwsCount > 0) {
                        Box(
                            modifier = Modifier
                                .padding(top = 2.dp)
                                .clip(CircleShape)
                                .background(FplDarkBg.copy(alpha = 0.7f))
                                .border(1.dp, borderSubtle, CircleShape)
                                .padding(horizontal = 8.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = if (isArabic) {
                                    "آخر ${audit.analyzedGwsCount} جولات + سجل الموسم للدكة"
                                } else {
                                    "Last ${audit.analyzedGwsCount} GWs + Full-Season Bench"
                                },
                                color = FplCyan,
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AuditSummaryTile(
                    label = if (isArabic) "كفاءة الكابتن" else "CAPTAINCY",
                    value = capPct,
                    accent = FplGreen,
                    modifier = Modifier.weight(1f)
                )
                AuditSummaryTile(
                    label = if (isArabic) "ضائع بالدكة" else "BENCH LOST",
                    value = "${audit.totalBenchPoints}",
                    accent = if (audit.avgBenchPoints >= 7.0) FplPink else AuditAmber,
                    modifier = Modifier.weight(1f)
                )
                AuditSummaryTile(
                    label = if (isArabic) "صافي التبديل" else "NET ROI",
                    value = "$roiPrefix${audit.netTransferRoi}",
                    accent = roiColor,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
internal fun CaptaincyAuditCard(
    audit: DecisionAuditUi,
    isArabic: Boolean,
    onPlayerClick: (Int) -> Unit
) {
    val borderSubtle = FplText.copy(alpha = 0.14f)
    val textMuted = FplText.copy(alpha = 0.65f)
    val effPct = "%.1f%%".format(Locale.US, audit.captainEfficiency * 100f)

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = FplSurface,
        border = BorderStroke(1.dp, borderSubtle)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        listOf(FplGreen.copy(alpha = 0.07f), Color.Transparent)
                    )
                )
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.EmojiEvents,
                        contentDescription = null,
                        tint = FplGreen,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = if (isArabic) "كفاءة اختيار الكابتن" else "CAPTAINCY EFFICIENCY",
                        color = Color.White,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(FplGreen.copy(alpha = 0.16f))
                        .border(1.dp, FplGreen.copy(alpha = 0.4f), CircleShape)
                        .padding(horizontal = 10.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = effPct,
                        color = FplGreen,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Black
                    )
                }
            }

            // Progress bar + totals
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(FplDarkBg.copy(alpha = 0.65f))
                    .border(1.dp, FplText.copy(alpha = 0.10f), RoundedCornerShape(14.dp))
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = if (isArabic) {
                            "الفعلي: ${audit.captainPointsTotal} / المثالي: ${audit.optimalCaptainPointsTotal} نقطة"
                        } else {
                            "Actual: ${audit.captainPointsTotal} / Optimal: ${audit.optimalCaptainPointsTotal} PTS"
                        },
                        color = Color.White,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = if (isArabic) "-${audit.missedCaptainPoints} ضائعة" else "-${audit.missedCaptainPoints} missed",
                        color = if (audit.missedCaptainPoints > 0) FplPink else FplGreen,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(CircleShape)
                        .background(FplText.copy(alpha = 0.14f))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(audit.captainEfficiency)
                            .fillMaxHeight()
                            .clip(CircleShape)
                            .background(Brush.horizontalGradient(listOf(FplGreen, FplCyan)))
                    )
                }

                Text(
                    text = if (isArabic) {
                        "نجح الكابتن كأعلى لاعب في ${audit.optimalCaptainHits} من أصل ${audit.captainAudits.size} جولات"
                    } else {
                        "Optimal captain picked in ${audit.optimalCaptainHits} of ${audit.captainAudits.size} GWs"
                    },
                    color = textMuted,
                    fontSize = 10.5.sp
                )
            }

            // Best Hit & Worst Miss highlights
            if (audit.bestCaptainHit != null || audit.worstCaptainMiss != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    audit.bestCaptainHit?.let { best ->
                        HighlightMiniCard(
                            label = if (isArabic) "أفضل كابتنة" else "BEST HIT",
                            title = best.captainName,
                            subtitle = "GW${best.gw} • ${best.captainPoints} PTS",
                            accent = FplGreen,
                            modifier = Modifier
                                .weight(1f)
                                .clickable(enabled = best.captainId > 0) { onPlayerClick(best.captainId) }
                        )
                    }
                    audit.worstCaptainMiss?.let { miss ->
                        HighlightMiniCard(
                            label = if (isArabic) "أكبر فرصة ضائعة" else "BIGGEST MISS",
                            title = miss.optimalPlayerName,
                            subtitle = "GW${miss.gw} • -${miss.missedPoints} PTS",
                            accent = FplPink,
                            modifier = Modifier
                                .weight(1f)
                                .clickable(enabled = miss.optimalPlayerId > 0) { onPlayerClick(miss.optimalPlayerId) }
                        )
                    }
                }
            }

            // GW-by-GW breakdown
            if (audit.captainAudits.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    audit.captainAudits.forEach { row ->
                        val accent = if (row.wasOptimal) FplGreen else if (row.missedPoints <= 6) AuditAmber else FplPink
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(FplDarkBg.copy(alpha = 0.72f))
                                .border(1.dp, accent.copy(alpha = 0.25f), RoundedCornerShape(12.dp))
                                .clickable(enabled = row.captainId > 0) { onPlayerClick(row.captainId) }
                                .padding(horizontal = 10.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(44.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(FplSurface)
                                    .padding(vertical = 4.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "GW${row.gw}",
                                    color = Color.White,
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }

                            Spacer(Modifier.width(10.dp))

                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = row.captainName,
                                        color = Color.White,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (row.wasTripleCaptain) {
                                        Text(
                                            text = "TC",
                                            color = AuditAmber,
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.Black,
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(4.dp))
                                                .background(AuditAmber.copy(alpha = 0.18f))
                                                .padding(horizontal = 4.dp, vertical = 1.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = if (row.wasOptimal) {
                                        if (isArabic) "الاختيار المثالي ✓" else "Optimal pick ✓"
                                    } else {
                                        if (isArabic) {
                                            "الأفضل: ${row.optimalPlayerName} (${row.optimalPoints})"
                                        } else {
                                            "Best: ${row.optimalPlayerName} (${row.optimalPoints})"
                                        }
                                    },
                                    color = if (row.wasOptimal) FplGreen else textMuted,
                                    fontSize = 10.5.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = "${row.captainPoints} PTS",
                                    color = Color.White,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                                if (!row.wasOptimal) {
                                    Text(
                                        text = "-${row.missedPoints}",
                                        color = FplPink,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun BenchRegretCard(
    audit: DecisionAuditUi,
    isArabic: Boolean
) {
    val borderSubtle = FplText.copy(alpha = 0.14f)
    val textMuted = FplText.copy(alpha = 0.65f)
    val accentColor = if (audit.avgBenchPoints >= 7.0) FplPink else AuditAmber

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = FplSurface,
        border = BorderStroke(1.dp, borderSubtle)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        listOf(accentColor.copy(alpha = 0.08f), Color.Transparent)
                    )
                )
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.EventSeat,
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = if (isArabic) "حسرة الدكة (طول الموسم)" else "BENCH REGRET (FULL SEASON)",
                        color = Color.White,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(accentColor.copy(alpha = 0.16f))
                        .border(1.dp, accentColor.copy(alpha = 0.4f), CircleShape)
                        .padding(horizontal = 10.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = if (isArabic) "${audit.totalBenchPoints} نقطة" else "${audit.totalBenchPoints} PTS",
                        color = accentColor,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Black
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AuditSummaryTile(
                    label = if (isArabic) "المتوسط / جولة" else "AVG / GW",
                    value = "%.1f".format(Locale.US, audit.avgBenchPoints),
                    accent = FplCyan,
                    modifier = Modifier.weight(1f)
                )
                AuditSummaryTile(
                    label = if (isArabic) "أسوأ جولة دكة" else "WORST BENCH",
                    value = audit.worstBenchGw?.let { "GW${it.gw} (${it.points})" } ?: "-",
                    accent = FplPink,
                    modifier = Modifier.weight(1.2f)
                )
                AuditSummaryTile(
                    label = if (isArabic) "بنش بوست" else "BENCH BOOST",
                    value = audit.benchBoostGw?.let { "GW$it (+${audit.benchBoostPoints})" }
                        ?: if (isArabic) "متاحة" else "Ready",
                    accent = if (audit.benchBoostGw != null) FplGreen else textMuted,
                    modifier = Modifier.weight(1.1f)
                )
            }

            // Visual mini bar chart of recent bench points
            if (audit.recentBenchGws.isNotEmpty()) {
                val maxBench = audit.recentBenchGws.maxOf { it.points }.coerceAtLeast(1)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(FplDarkBg.copy(alpha = 0.65f))
                        .border(1.dp, FplText.copy(alpha = 0.08f), RoundedCornerShape(14.dp))
                        .padding(horizontal = 10.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = if (isArabic) "نقاط الدكة في آخر ${audit.recentBenchGws.size} جولات" else "Bench points — last ${audit.recentBenchGws.size} GWs",
                        color = textMuted,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(92.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.Bottom
                    ) {
                        audit.recentBenchGws.forEach { item ->
                            val frac = (item.points.toFloat() / maxBench.toFloat()).coerceIn(0.08f, 1f)
                            val barColor = when {
                                item.usedBenchBoost -> FplGreen
                                item.points >= 12 -> FplPink
                                item.points >= 7 -> AuditAmber
                                else -> FplCyan
                            }
                            Column(
                                modifier = Modifier.weight(1f),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Bottom
                            ) {
                                Text(
                                    text = "${item.points}",
                                    color = barColor,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                                Spacer(Modifier.height(3.dp))
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(0.65f)
                                        .height((52 * frac).dp)
                                        .clip(RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp))
                                        .background(barColor.copy(alpha = 0.85f))
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = if (item.usedBenchBoost) "BB" else "G${item.gw}",
                                    color = if (item.usedBenchBoost) FplGreen else textMuted,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun TransferRoiCard(
    audit: DecisionAuditUi,
    isArabic: Boolean,
    onPlayerClick: (Int) -> Unit
) {
    val borderSubtle = FplText.copy(alpha = 0.14f)
    val textMuted = FplText.copy(alpha = 0.65f)
    val netColor = when {
        audit.netTransferRoi > 0 -> FplGreen
        audit.netTransferRoi < 0 -> FplPink
        else -> FplCyan
    }
    val netPrefix = if (audit.netTransferRoi > 0) "+" else ""

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = FplSurface,
        border = BorderStroke(1.dp, borderSubtle)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        listOf(netColor.copy(alpha = 0.08f), Color.Transparent)
                    )
                )
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.SwapHoriz,
                        contentDescription = null,
                        tint = netColor,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = if (isArabic) "عائد التبديلات (Transfer ROI)" else "TRANSFER ROI",
                        color = Color.White,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(netColor.copy(alpha = 0.16f))
                        .border(1.dp, netColor.copy(alpha = 0.4f), CircleShape)
                        .padding(horizontal = 10.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = "$netPrefix${audit.netTransferRoi} PTS",
                        color = netColor,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Black
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AuditSummaryTile(
                    label = if (isArabic) "تبديلات الموسم" else "SEASON FT",
                    value = "${audit.totalSeasonTransfers}",
                    accent = Color.White,
                    modifier = Modifier.weight(1f)
                )
                AuditSummaryTile(
                    label = if (isArabic) "خصم الهيتس" else "TOTAL HITS",
                    value = if (audit.totalSeasonHits > 0) "-${audit.totalSeasonHits}" else "0",
                    accent = if (audit.totalSeasonHits > 0) FplPink else FplGreen,
                    modifier = Modifier.weight(1f)
                )
                AuditSummaryTile(
                    label = if (isArabic) "العائد الخام" else "GROSS ROI",
                    value = "${if (audit.grossTransferRoi > 0) "+" else ""}${audit.grossTransferRoi}",
                    accent = if (audit.grossTransferRoi >= 0) FplCyan else FplPink,
                    modifier = Modifier.weight(1f)
                )
            }

            if (audit.bestTransfer != null || audit.worstTransfer != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    audit.bestTransfer?.let { best ->
                        HighlightMiniCard(
                            label = if (isArabic) "أنجح صفقة" else "BEST MOVE",
                            title = best.playerInName,
                            subtitle = "GW${best.gw} • +${best.netDiff} PTS",
                            accent = FplGreen,
                            modifier = Modifier
                                .weight(1f)
                                .clickable(enabled = best.playerInId > 0) { onPlayerClick(best.playerInId) }
                        )
                    }
                    audit.worstTransfer?.let { worst ->
                        HighlightMiniCard(
                            label = if (isArabic) "أسوأ صفقة" else "WORST MOVE",
                            title = worst.playerInName,
                            subtitle = "GW${worst.gw} • ${worst.netDiff} PTS",
                            accent = FplPink,
                            modifier = Modifier
                                .weight(1f)
                                .clickable(enabled = worst.playerInId > 0) { onPlayerClick(worst.playerInId) }
                        )
                    }
                }
            }

            if (audit.recentTransfers.isEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(FplDarkBg.copy(alpha = 0.65f))
                        .border(1.dp, borderSubtle, RoundedCornerShape(12.dp))
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(Icons.Default.CheckCircle, contentDescription = null, tint = FplCyan, modifier = Modifier.size(18.dp))
                    Text(
                        text = if (isArabic) {
                            "لا توجد تبديلات في نافذة الجولات الأخيرة التي تم تحليلها"
                        } else {
                            "No transfers recorded in the analyzed recent gameweeks"
                        },
                        color = textMuted,
                        fontSize = 11.5.sp
                    )
                }
            } else {
                Text(
                    text = if (isArabic) {
                        "مقارنة النقاط خلال أول 3 جولات بعد كل تبديل (الداخل مقابل الخارج)"
                    } else {
                        "Points comparison over up to 3 GWs after each move (In vs Out)"
                    },
                    color = textMuted,
                    fontSize = 10.5.sp
                )
                Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    audit.recentTransfers.forEach { move ->
                        val moveColor = when {
                            move.netDiff > 0 -> FplGreen
                            move.netDiff < 0 -> FplPink
                            else -> FplCyan
                        }
                        val diffText = "${if (move.netDiff > 0) "+" else ""}${move.netDiff}"

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(FplDarkBg.copy(alpha = 0.72f))
                                .border(1.dp, moveColor.copy(alpha = 0.25f), RoundedCornerShape(12.dp))
                                .clickable(enabled = move.playerInId > 0) { onPlayerClick(move.playerInId) }
                                .padding(horizontal = 10.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(42.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(FplSurface)
                                    .padding(vertical = 4.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "GW${move.gw}",
                                    color = Color.White,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }

                            Spacer(Modifier.width(9.dp))

                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = move.playerOutName,
                                        color = FplPink.copy(alpha = 0.9f),
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                        contentDescription = null,
                                        tint = textMuted,
                                        modifier = Modifier.size(12.dp)
                                    )
                                    Text(
                                        text = move.playerInName,
                                        color = FplGreen,
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                }
                                Text(
                                    text = if (isArabic) {
                                        "الداخل ${move.pointsIn} ن • الخارج ${move.pointsOut} ن (${move.gwsEvaluated} ج)"
                                    } else {
                                        "In ${move.pointsIn} pts • Out ${move.pointsOut} pts (${move.gwsEvaluated} GW)"
                                    },
                                    color = textMuted,
                                    fontSize = 10.sp
                                )
                            }

                            Spacer(Modifier.width(8.dp))

                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(moveColor.copy(alpha = 0.16f))
                                    .border(1.dp, moveColor.copy(alpha = 0.35f), RoundedCornerShape(8.dp))
                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = diffText,
                                    color = moveColor,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Black
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AuditSummaryTile(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(FplDarkBg.copy(alpha = 0.72f))
            .border(1.dp, accent.copy(alpha = 0.25f), RoundedCornerShape(12.dp))
            .padding(horizontal = 8.dp, vertical = 9.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Text(
            text = label,
            color = FplText.copy(alpha = 0.6f),
            fontSize = 9.5.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
        Text(
            text = value,
            color = accent,
            fontSize = 14.sp,
            fontWeight = FontWeight.Black,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun HighlightMiniCard(
    label: String,
    title: String,
    subtitle: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(FplDarkBg.copy(alpha = 0.72f))
            .border(1.dp, accent.copy(alpha = 0.32f), RoundedCornerShape(12.dp))
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            text = label,
            color = accent,
            fontSize = 9.5.sp,
            fontWeight = FontWeight.ExtraBold,
            maxLines = 1
        )
        Text(
            text = title,
            color = Color.White,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = subtitle,
            color = FplText.copy(alpha = 0.65f),
            fontSize = 10.sp,
            maxLines = 1
        )
    }
}
