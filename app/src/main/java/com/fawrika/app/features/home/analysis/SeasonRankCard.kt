package com.fawrika.app.features.home.analysis

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fawrika.app.core.designsystem.FplCyan
import com.fawrika.app.core.designsystem.FplDarkBg
import com.fawrika.app.core.designsystem.FplGreen
import com.fawrika.app.core.designsystem.FplPink
import com.fawrika.app.core.designsystem.FplSurface
import com.fawrika.app.core.designsystem.FplText
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.abs

private val WarningAmber = Color(0xFFFFB020)

@Composable
internal fun SeasonRankCard(
    state: AnalyzeUiState,
    compact: Boolean,
    isArabic: Boolean
) {
    val numFormat = remember { NumberFormat.getNumberInstance(Locale.US) }
    val isGreenArrow = state.rankDelta >= 0
    val deltaColor = if (isGreenArrow) FplGreen else FplPink
    val borderSubtle = FplText.copy(alpha = 0.14f)
    val textMuted = FplText.copy(alpha = 0.65f)

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = FplSurface,
        border = BorderStroke(1.dp, borderSubtle)
    ) {
        Column(
            modifier = Modifier
                .background(
                    Brush.verticalGradient(
                        listOf(deltaColor.copy(alpha = 0.07f), Color.Transparent)
                    )
                )
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (isArabic) "الترتيب العام في الموسم" else "SEASON RANK",
                    color = Color.White,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.ExtraBold
                )
                if (state.peakRank > 0) {
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(FplDarkBg.copy(alpha = 0.7f))
                            .border(1.dp, FplCyan.copy(alpha = 0.35f), CircleShape)
                            .padding(horizontal = 10.dp, vertical = 3.dp)
                    ) {
                        Text(
                            text = if (isArabic) "أفضل ترتيب: ${numFormat.format(state.peakRank)}" else "Peak: ${numFormat.format(state.peakRank)}",
                            color = FplCyan,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = numFormat.format(state.overallRank),
                    color = Color.White,
                    fontSize = 30.sp,
                    fontWeight = FontWeight.Black
                )
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(deltaColor.copy(alpha = 0.16f))
                        .border(1.dp, deltaColor.copy(alpha = 0.35f), RoundedCornerShape(8.dp))
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    val arrow = if (isGreenArrow) "▲ +" else "▼ "
                    Text(
                        text = "$arrow${numFormat.format(abs(state.rankDelta))}",
                        color = deltaColor,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }

            if (state.rankHistory.size >= 2) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(FplDarkBg.copy(alpha = 0.55f))
                        .border(1.dp, FplText.copy(alpha = 0.08f), RoundedCornerShape(14.dp))
                        .padding(horizontal = 8.dp, vertical = 10.dp)
                ) {
                    RankLineChart(
                        points = state.rankHistory,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(if (compact) 145.dp else 185.dp)
                    )
                }
            } else {
                Text(
                    text = if (isArabic) "يظهر منحنى تطور الترتيب بعد لعب جولتين على الأقل" else "Rank progression chart appears after 2+ gameweeks",
                    color = textMuted,
                    fontSize = 11.sp
                )
            }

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
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val effPct = "%.1f".format(Locale.US, state.captainEfficiency * 100)
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = if (isArabic) "كفاءة الكابتن" else "Captain Efficiency",
                            color = Color.White,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "$effPct%",
                            color = FplGreen,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Black
                        )
                    }
                    Text(
                        text = "${state.captainPointsTotal} / ${state.optimalCaptainPointsTotal} PTS",
                        color = textMuted,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold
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
                            .fillMaxWidth(state.captainEfficiency)
                            .fillMaxHeight()
                            .clip(CircleShape)
                            .background(Brush.horizontalGradient(listOf(FplGreen, FplCyan)))
                    )
                }
            }
        }
    }
}

@Composable
private fun RankLineChart(points: List<GwRankPoint>, modifier: Modifier = Modifier) {
    val minRank = points.minOf { it.overallRank }
    val maxRank = points.maxOf { it.overallRank }
    val rankSpan = (maxRank - minRank).coerceAtLeast(1)
    val textMuted = FplText.copy(alpha = 0.65f)

    Column(modifier = modifier) {
        Canvas(modifier = Modifier.fillMaxWidth().weight(1f)) {
            val padTop = 18.dp.toPx()
            val padBottom = 14.dp.toPx()
            val padHoriz = 12.dp.toPx()
            val chartW = size.width - padHoriz * 2
            val chartH = size.height - padTop - padBottom

            for (i in 0..3) {
                val y = padTop + (chartH * i / 3f)
                drawLine(
                    color = FplText.copy(alpha = 0.10f),
                    start = Offset(padHoriz, y),
                    end = Offset(size.width - padHoriz, y),
                    strokeWidth = 1.dp.toPx()
                )
            }

            val coords = points.mapIndexed { idx, pt ->
                val x = padHoriz + (chartW * idx / (points.size - 1).coerceAtLeast(1))
                val normalized = (pt.overallRank - minRank).toFloat() / rankSpan.toFloat()
                Offset(x, padTop + normalized * chartH)
            }

            val linePath = Path().apply {
                moveTo(coords.first().x, coords.first().y)
                for (i in 0 until coords.lastIndex) {
                    val p0 = coords[i]
                    val p1 = coords[i + 1]
                    val cx = (p0.x + p1.x) / 2f
                    cubicTo(cx, p0.y, cx, p1.y, p1.x, p1.y)
                }
            }

            val fillPath = Path().apply {
                addPath(linePath)
                lineTo(coords.last().x, padTop + chartH)
                lineTo(coords.first().x, padTop + chartH)
                close()
            }

            drawPath(
                path = fillPath,
                brush = Brush.verticalGradient(
                    colors = listOf(FplGreen.copy(alpha = 0.28f), Color.Transparent),
                    startY = padTop,
                    endY = padTop + chartH
                )
            )

            drawPath(
                path = linePath,
                color = FplGreen,
                style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
            )

            points.forEachIndexed { idx, pt ->
                val c = coords[idx]
                if (pt.chipUsed != null) {
                    val chipColor = when (pt.chipUsed) {
                        "WC" -> FplCyan
                        "TC" -> WarningAmber
                        "BB" -> FplGreen
                        else -> FplPink
                    }
                    drawCircle(color = chipColor.copy(alpha = 0.25f), radius = 10.dp.toPx(), center = c)
                    drawCircle(color = chipColor, radius = 5.dp.toPx(), center = c)
                }
            }

            val last = coords.last()
            drawCircle(color = FplGreen.copy(alpha = 0.35f), radius = 10.dp.toPx(), center = last)
            drawCircle(color = FplGreen, radius = 5.dp.toPx(), center = last)
        }

        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("GW${points.first().gw}", color = textMuted, fontSize = 10.sp)
            if (points.size > 2) {
                Text("GW${points[points.size / 2].gw}", color = textMuted, fontSize = 10.sp)
            }
            Text("GW${points.last().gw}", color = FplGreen, fontSize = 10.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
internal fun RecentGwRow(gw: GwRankPoint, isArabic: Boolean) {
    val numFormat = remember { NumberFormat.getNumberInstance(Locale.US) }
    val isUp = gw.rankDelta >= 0
    val deltaColor = if (isUp) FplGreen else FplPink
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(FplSurface)
            .border(1.dp, FplText.copy(alpha = 0.14f), RoundedCornerShape(16.dp))
            .padding(horizontal = 12.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(width = 48.dp, height = 42.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(FplDarkBg.copy(alpha = 0.8f))
                .border(1.dp, deltaColor.copy(alpha = 0.35f), RoundedCornerShape(12.dp)),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "GW${gw.gw}",
                color = Color.White,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 12.sp
            )
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = if (isArabic) "${gw.gwPoints} نقطة" else "${gw.gwPoints} PTS",
                    color = FplGreen,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 14.sp
                )
                if (gw.chipUsed != null) {
                    Text(
                        text = gw.chipUsed,
                        color = FplCyan,
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Black,
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(FplCyan.copy(alpha = 0.16f))
                            .border(1.dp, FplCyan.copy(alpha = 0.35f), RoundedCornerShape(6.dp))
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }
            if (gw.subNote.isNotBlank()) {
                Text(gw.subNote, color = FplText.copy(alpha = 0.65f), fontSize = 11.sp)
            }
        }
        Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(numFormat.format(gw.overallRank), color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 13.sp)
            val prefix = if (isUp) "▲ +" else "▼ "
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(deltaColor.copy(alpha = 0.15f))
                    .padding(horizontal = 6.dp, vertical = 2.dp)
            ) {
                Text(
                    text = "$prefix${numFormat.format(abs(gw.rankDelta))}",
                    color = deltaColor,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}
