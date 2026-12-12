package com.fawrika.app.features.home.analysis

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fawrika.app.core.designsystem.FplCyan
import com.fawrika.app.core.designsystem.FplDarkBg
import com.fawrika.app.core.designsystem.FplGreen
import com.fawrika.app.core.designsystem.FplPink
import com.fawrika.app.core.designsystem.FplSurface
import com.fawrika.app.core.designsystem.FplText
import java.util.Locale

private val WarningAmber = Color(0xFFFFB020)

@Composable
internal fun SquadHealthCard(
    state: AnalyzeUiState,
    compact: Boolean,
    isArabic: Boolean,
    onPlayerClick: (Int) -> Unit = {}
) {
    val borderSubtle = FplText.copy(alpha = 0.14f)
    val textMuted = FplText.copy(alpha = 0.65f)

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = FplSurface,
        border = BorderStroke(1.dp, borderSubtle)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(
                text = if (isArabic) "جاهزية التشكيلة والميزانية" else "SQUAD HEALTH & FINANCIALS",
                color = Color.White,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold
            )

            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                HealthGaugeRing(
                    score = state.healthScore,
                    label = localizedHealthLabel(state.healthScore, isArabic),
                    isArabic = isArabic,
                    size = 104.dp
                )

                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    MetricPill(
                        label = if (isArabic) "قيمة الفريق" else "TEAM VALUE",
                        value = "£${"%.1f".format(Locale.US, state.teamValue)}m",
                        valueColor = Color.White
                    )
                    MetricPill(
                        label = if (isArabic) "قيمة البيع" else "SELL VALUE",
                        value = "£${"%.1f".format(Locale.US, state.sellValue)}m",
                        valueColor = Color.White
                    )
                    MetricPill(
                        label = if (isArabic) "في البنك" else "IN BANK",
                        value = "£${"%.1f".format(Locale.US, state.inBank)}m",
                        valueColor = FplGreen
                    )
                }
            }

            if (state.alerts.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    val displayedAlerts = if (compact) state.alerts.take(2) else state.alerts
                    displayedAlerts.forEach { alert ->
                        val accent = if (alert.severity == AlertSeverity.DANGER) FplPink else WarningAmber
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(accent.copy(alpha = 0.12f))
                                .border(1.dp, accent.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
                                .clickable(enabled = alert.playerId > 0) { onPlayerClick(alert.playerId) }
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.Warning, contentDescription = null, tint = accent, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(8.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(alert.title, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                if (!compact && alert.subtitle.isNotBlank()) {
                                    Text(alert.subtitle, color = textMuted, fontSize = 11.sp)
                                }
                            }
                            Text(alert.badge, color = accent, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            } else {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(FplGreen.copy(alpha = 0.10f))
                        .border(1.dp, FplGreen.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.CheckCircle, contentDescription = null, tint = FplGreen, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = if (isArabic) "تشكيلتك مكتملة الجاهزية بدون إصابات أو غيابات" else "All players fit — no injuries or blank gameweeks",
                        color = FplGreen,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }

            if (state.clubExposure.isNotEmpty()) {
                val clubs = if (compact) state.clubExposure.take(3) else state.clubExposure
                if (compact) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        clubs.forEach { club ->
                            ClubExposureTile(club, modifier = Modifier.weight(1f))
                        }
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = if (isArabic) "توزيع الأندية (الحد الأقصى 3)" else "CLUB EXPOSURE (MAX 3)",
                            color = textMuted,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                        clubs.forEach { club ->
                            ClubExposureTile(club, modifier = Modifier.fillMaxWidth())
                        }
                    }
                }
            }
        }
    }
}

private fun localizedHealthLabel(score: Int, isArabic: Boolean): String = if (!isArabic) {
    when {
        score >= 85 -> "Optimal"
        score >= 70 -> "Good"
        score >= 50 -> "Attention"
        else -> "Critical"
    }
} else {
    when {
        score >= 85 -> "ممتاز"
        score >= 70 -> "جيد"
        score >= 50 -> "يحتاج انتباه"
        else -> "حرج"
    }
}

@Composable
private fun HealthGaugeRing(score: Int, label: String, isArabic: Boolean, size: Dp) {
    val ringColor = when {
        score >= 80 -> FplGreen
        score >= 60 -> WarningAmber
        else -> FplPink
    }
    Box(modifier = Modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokeWidth = 10.dp.toPx()
            val inset = strokeWidth / 2
            val arcSize = Size(this.size.width - strokeWidth, this.size.height - strokeWidth)
            drawArc(
                color = FplText.copy(alpha = 0.14f),
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
            )
            drawArc(
                color = ringColor,
                startAngle = -90f,
                sweepAngle = 360f * (score.coerceIn(0, 100) / 100f),
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
            )
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text("$score", color = ringColor, fontSize = 26.sp, fontWeight = FontWeight.ExtraBold)
            Text(if (isArabic) "الجاهزية" else "HEALTH", color = ringColor, fontSize = 10.sp, fontWeight = FontWeight.Bold)
            Text(label, color = FplText.copy(alpha = 0.65f), fontSize = 10.sp)
        }
    }
}

@Composable
private fun MetricPill(label: String, value: String, valueColor: Color) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(FplDarkBg.copy(alpha = 0.7f))
            .border(1.dp, FplText.copy(alpha = 0.12f), RoundedCornerShape(10.dp))
            .padding(horizontal = 12.dp, vertical = 7.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, color = FplText.copy(alpha = 0.65f), fontSize = 11.sp, fontWeight = FontWeight.Medium)
        Text(value, color = valueColor, fontSize = 13.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun ClubExposureTile(club: ClubExposure, modifier: Modifier = Modifier) {
    val fill = (club.count.toFloat() / club.maxLimit.coerceAtLeast(1)).coerceIn(0f, 1f)
    val barColor = if (club.count >= club.maxLimit) FplGreen else FplCyan
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(FplDarkBg.copy(alpha = 0.7f))
            .border(1.dp, FplText.copy(alpha = 0.12f), RoundedCornerShape(10.dp))
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(club.clubShortName, color = FplText.copy(alpha = 0.65f), fontSize = 11.sp, fontWeight = FontWeight.Bold)
            Text("${club.count}/${club.maxLimit}", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(5.dp)
                .clip(CircleShape)
                .background(FplText.copy(alpha = 0.14f))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(fill)
                    .fillMaxHeight()
                    .clip(CircleShape)
                    .background(barColor)
            )
        }
    }
}