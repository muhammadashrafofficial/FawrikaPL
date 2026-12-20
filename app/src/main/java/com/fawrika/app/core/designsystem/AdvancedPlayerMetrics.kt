package com.fawrika.app.core.designsystem

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fawrika.app.core.localization.tr
import com.fawrika.app.core.model.PlayerDto
import com.fawrika.app.core.model.PlayerHistoryRawDto
import java.util.Locale
import kotlin.math.roundToInt

private val MetricsAmber = Color(0xFFFFB020)

data class MinutesSecuritySummary(
    val percent: Int,
    val avgMinutes: Int,
    val startsCount: Int,
    val totalGws: Int,
    val statusAr: String,
    val statusEn: String,
    val accentColor: Color
)

/**
 * يحسب نسبة ثبات دقائق اللاعب بناءً على سجل الجولات الأخيرة إن توفر،
 * أو اعتماداً على دقائق ومشاركات الموسم الإجمالية من PlayerDto كبديل فوري.
 */
fun computeMinutesSecurity(
    player: PlayerDto,
    recentHistory: List<PlayerHistoryRawDto> = emptyList()
): MinutesSecuritySummary {
    val window = recentHistory.take(6)
    val pct: Int
    val avgMin: Int
    val starts: Int
    val total: Int

    if (window.isNotEmpty()) {
        total = window.size
        val sumMin = window.sumOf { it.minutes }
        avgMin = (sumMin.toDouble() / total.toDouble()).roundToInt()
        starts = window.count { it.minutes >= 60 }
        pct = ((sumMin.toDouble() / (total * 90.0)) * 100.0).roundToInt().coerceIn(0, 100)
    } else {
        val estimatedGws = if (player.starts > 0) player.starts else (player.minutes / 75).coerceAtLeast(1)
        total = estimatedGws
        starts = player.starts.coerceAtMost(estimatedGws)
        avgMin = if (estimatedGws > 0) (player.minutes / estimatedGws).coerceIn(0, 90) else 0
        pct = if (player.minutes > 0) ((avgMin / 90.0) * 100.0).roundToInt().coerceIn(0, 100) else 0
    }

    val (ar, en, color) = when {
        pct >= 80 -> Triple("أساسي ثابت", "Nailed Starter", FplGreen)
        pct >= 55 -> Triple("معرض للمداورة", "Rotation Risk", MetricsAmber)
        else -> Triple("دقائق محدودة", "Limited Mins", FplPink)
    }

    return MinutesSecuritySummary(
        percent = pct,
        avgMinutes = avgMin,
        startsCount = starts,
        totalGws = total,
        statusAr = ar,
        statusEn = en,
        accentColor = color
    )
}

@Composable
fun AdvancedOverUnderSection(
    player: PlayerDto,
    modifier: Modifier = Modifier
) {
    val xg = player.expectedGoals.toDoubleOrNull() ?: 0.0
    val xa = player.expectedAssists.toDoubleOrNull() ?: 0.0
    val goalsDiff = player.goalsScored - xg
    val assistsDiff = player.assists - xa

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        OverUnderCard(
            title = tr("الأهداف مقابل xG", "GOALS vs xG"),
            actual = player.goalsScored.toDouble(),
            actualText = "${player.goalsScored}",
            expected = xg,
            expectedText = "%.1f".format(Locale.US, xg),
            diff = goalsDiff,
            modifier = Modifier.weight(1f)
        )
        OverUnderCard(
            title = tr("الصناعة مقابل xA", "ASSISTS vs xA"),
            actual = player.assists.toDouble(),
            actualText = "${player.assists}",
            expected = xa,
            expectedText = "%.1f".format(Locale.US, xa),
            diff = assistsDiff,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun OverUnderCard(
    title: String,
    actual: Double,
    actualText: String,
    expected: Double,
    expectedText: String,
    diff: Double,
    modifier: Modifier = Modifier
) {
    val isOver = diff >= -0.05
    val diffAccent = if (isOver) FplGreen else FplPink
    val sign = if (diff >= 0) "+" else ""
    val diffLabel = "$sign${"%.1f".format(Locale.US, diff)}"
    val maxVal = maxOf(actual, expected, 1.0)
    val actualFrac = (actual / maxVal).toFloat().coerceIn(0.05f, 1f)
    val expectedFrac = (expected / maxVal).toFloat().coerceIn(0.05f, 1f)

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(FplDarkBg.copy(alpha = 0.72f))
            .border(1.dp, FplText.copy(alpha = 0.12f), RoundedCornerShape(14.dp))
            .padding(horizontal = 10.dp, vertical = 9.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            text = title,
            color = FplText.copy(alpha = 0.62f),
            fontSize = 9.5.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = actualText,
                    color = FplText,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Black
                )
                Text(
                    text = "/ $expectedText",
                    color = FplText.copy(alpha = 0.55f),
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(bottom = 1.dp)
                )
            }

            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(diffAccent.copy(alpha = 0.18f))
                    .padding(horizontal = 6.dp, vertical = 2.dp)
            ) {
                Text(
                    text = diffLabel,
                    color = diffAccent,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }
        }

        // Dual comparison bar: top = actual, bottom = expected
        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp)
                    .clip(CircleShape)
                    .background(FplText.copy(alpha = 0.10f))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(actualFrac)
                        .height(4.dp)
                        .clip(CircleShape)
                        .background(diffAccent)
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp)
                    .clip(CircleShape)
                    .background(FplText.copy(alpha = 0.10f))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(expectedFrac)
                        .height(4.dp)
                        .clip(CircleShape)
                        .background(FplText.copy(alpha = 0.45f))
                )
            }
        }
    }
}

@Composable
fun MinutesSecurityCard(
    player: PlayerDto,
    recentHistory: List<PlayerHistoryRawDto>,
    modifier: Modifier = Modifier
) {
    val summary = remember(player.id, player.minutes, player.starts, recentHistory) {
        computeMinutesSecurity(player, recentHistory)
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(FplDarkBg.copy(alpha = 0.72f))
            .border(1.dp, FplText.copy(alpha = 0.12f), RoundedCornerShape(14.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier.size(48.dp),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val stroke = 5.dp.toPx()
                val inset = stroke / 2f
                val arcSize = Size(size.width - stroke, size.height - stroke)
                drawArc(
                    color = Color.White.copy(alpha = 0.12f),
                    startAngle = -90f,
                    sweepAngle = 360f,
                    useCenter = false,
                    topLeft = Offset(inset, inset),
                    size = arcSize,
                    style = Stroke(width = stroke, cap = StrokeCap.Round)
                )
                drawArc(
                    color = summary.accentColor,
                    startAngle = -90f,
                    sweepAngle = 360f * (summary.percent / 100f),
                    useCenter = false,
                    topLeft = Offset(inset, inset),
                    size = arcSize,
                    style = Stroke(width = stroke, cap = StrokeCap.Round)
                )
            }
            Text(
                text = "${summary.percent}%",
                color = FplText,
                fontSize = 11.sp,
                fontWeight = FontWeight.Black
            )
        }

        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(
                text = tr("ثبات الدقائق (Minutes Security)", "MINUTES SECURITY"),
                color = FplText.copy(alpha = 0.62f),
                fontSize = 9.5.sp,
                fontWeight = FontWeight.Bold
            )
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(summary.accentColor.copy(alpha = 0.16f))
                    .border(1.dp, summary.accentColor.copy(alpha = 0.35f), RoundedCornerShape(6.dp))
                    .padding(horizontal = 7.dp, vertical = 2.dp)
            ) {
                Text(
                    text = tr(summary.statusAr, summary.statusEn),
                    color = summary.accentColor,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }
            Text(
                text = tr(
                    "متوسط ${summary.avgMinutes} د/جولة • ${summary.startsCount}/${summary.totalGws} أساسي (+60 د)",
                    "Avg ${summary.avgMinutes} min/GW • ${summary.startsCount}/${summary.totalGws} starts (60+')"
                ),
                color = FplText.copy(alpha = 0.65f),
                fontSize = 10.5.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun PointsSparklineChart(
    history: List<PlayerHistoryRawDto>,
    modifier: Modifier = Modifier
) {
    val points = remember(history) { history.take(6).reversed() }
    if (points.size < 2) return

    val maxPts = points.maxOf { it.totalPoints }.coerceAtLeast(1)
    val minPts = points.minOf { it.totalPoints }.coerceAtMost(0)
    val span = (maxPts - minPts).coerceAtLeast(1)

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            points.forEach { pt ->
                val txtColor = when {
                    pt.totalPoints >= 10 -> FplGreen
                    pt.totalPoints >= 5 -> FplCyan
                    else -> FplText.copy(alpha = 0.72f)
                }
                Text(
                    text = "${pt.totalPoints}",
                    color = txtColor,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }
        }

        Spacer(Modifier.height(2.dp))

        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
        ) {
            val padX = 12.dp.toPx()
            val padY = 8.dp.toPx()
            val w = (size.width - padX * 2).coerceAtLeast(1f)
            val h = (size.height - padY * 2).coerceAtLeast(1f)

            val coords = points.mapIndexed { idx, pt ->
                val x = padX + (w * idx / (points.size - 1).coerceAtLeast(1))
                val norm = (pt.totalPoints - minPts).toFloat() / span.toFloat()
                val y = padY + (1f - norm) * h
                Offset(x, y)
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
                lineTo(coords.last().x, size.height)
                lineTo(coords.first().x, size.height)
                close()
            }

            drawPath(
                path = fillPath,
                brush = Brush.verticalGradient(
                    colors = listOf(FplCyan.copy(alpha = 0.24f), Color.Transparent)
                )
            )
            drawPath(
                path = linePath,
                brush = Brush.horizontalGradient(listOf(FplCyan, FplGreen)),
                style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round)
            )

            coords.forEachIndexed { idx, c ->
                val nodeColor = if (idx >= coords.size / 2) FplGreen else FplCyan
                drawCircle(color = nodeColor.copy(alpha = 0.28f), radius = 6.dp.toPx(), center = c)
                drawCircle(color = nodeColor, radius = 3.2.dp.toPx(), center = c)
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            points.forEach { pt ->
                Text(
                    text = "G${pt.round}",
                    color = FplText.copy(alpha = 0.5f),
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.Medium
                )
            }
        }
    }
}
