package com.fawrika.app.features.home

import androidx.compose.foundation.Canvas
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fawrika.app.core.designsystem.AppThemeMode
import com.fawrika.app.core.designsystem.FplCyan
import com.fawrika.app.core.designsystem.FplDarkBg
import com.fawrika.app.core.designsystem.FplGradientTop
import com.fawrika.app.core.designsystem.FplGreen
import com.fawrika.app.core.designsystem.FplPink
import com.fawrika.app.core.designsystem.FplPurple
import com.fawrika.app.core.designsystem.FplSurface
import com.fawrika.app.core.designsystem.FplText
import com.fawrika.app.core.designsystem.ThemeState
import com.fawrika.app.core.localization.LocalAppStrings
import com.fawrika.app.core.localization.tr
import com.fawrika.app.core.model.GameweekDto
import com.fawrika.app.core.model.ManagerDto
import com.fawrika.app.core.notifications.FplNotificationHelper
import kotlinx.coroutines.delay
import java.util.Locale
import kotlin.time.Duration.Companion.milliseconds

@Composable
fun DeadlineCountdownBanner(
    gwId: Int,
    deadlineIso: String,
    onCheckNextDeadline: (Int, String, (Int, String) -> Unit) -> Unit = { _, _, _ -> },
    onDeadlineReached: (Int) -> Unit = {},
    onDeadlineResolved: (Int, String) -> Unit = { _, _ -> }
) {
    val strings = LocalAppStrings.current

    var resolvedGwId by remember(gwId) { mutableIntStateOf(gwId) }
    var resolvedIso by remember(deadlineIso) { mutableStateOf(deadlineIso) }

    LaunchedEffect(gwId, deadlineIso) {
        onCheckNextDeadline(gwId, deadlineIso) { nextId, nextIso ->
            resolvedGwId = nextId
            resolvedIso = nextIso
            onDeadlineResolved(nextId, nextIso)
        }
    }

    val targetMillis = remember(resolvedIso) {
        FplNotificationHelper.parseIsoDeadlineMillis(resolvedIso)
    }

    var remainingMillis by remember(targetMillis) {
        mutableLongStateOf((targetMillis - System.currentTimeMillis()).coerceAtLeast(0L))
    }

    LaunchedEffect(targetMillis, resolvedGwId) {
        if (targetMillis > 0L) {
            var notified = false
            while (true) {
                val diff = (targetMillis - System.currentTimeMillis()).coerceAtLeast(0L)
                remainingMillis = diff
                if (diff == 0L) {
                    if (!notified) {
                        notified = true
                        onDeadlineReached(resolvedGwId)
                    }
                    break
                }
                val msToNextMinute = 60_000L - (System.currentTimeMillis() % 60_000L)
                delay(minOf(msToNextMinute, diff).coerceAtLeast(1L).milliseconds)
            }
        }
    }

    val totalSeconds = remainingMillis / 1000
    val days = totalSeconds / (24 * 3600)
    val hours = (totalSeconds % (24 * 3600)) / 3600
    val minutes = (totalSeconds % 3600) / 60

    val isDark = ThemeState.currentMode == AppThemeMode.DARK
    val cardGradient = if (isDark) {
        listOf(FplPurple, FplSurface)
    } else {
        listOf(FplSurface, FplDarkBg.copy(alpha = 0.65f))
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(Brush.verticalGradient(colors = cardGradient))
            .border(1.dp, FplText.copy(alpha = 0.10f), RoundedCornerShape(20.dp))
            .padding(horizontal = 14.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Timer,
                    contentDescription = tr("ديدلاين الجولة", "Deadline"),
                    tint = FplCyan,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = tr("ديدلاين الجولة $resolvedGwId", "GW$resolvedGwId DEADLINE"),
                    color = FplText,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Lock,
                    contentDescription = null,
                    tint = FplText.copy(alpha = 0.5f),
                    modifier = Modifier.size(11.dp)
                )
                Text(
                    text = if (remainingMillis > 0L) {
                        tr("قفل الانتقالات قريباً", "Transfers lock soon")
                    } else {
                        tr("الجولة مقفولة / مباشرة", "Gameweek Locked / Live")
                    },
                    color = FplText.copy(alpha = 0.58f),
                    fontSize = 10.5.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Spacer(modifier = Modifier.width(8.dp))

        if (remainingMillis > 0L) {
            val dayProgress = (days.coerceIn(0, 7) / 7f).coerceAtLeast(if (days > 0) 0.14f else 0.05f)
            val hourProgress = (hours / 24f).coerceAtLeast(if (hours > 0) 0.08f else 0.05f)
            val minProgress = (minutes / 60f).coerceAtLeast(if (minutes > 0) 0.08f else 0.05f)

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                CountdownRing(
                    value = String.format(Locale.US, "%02d", days),
                    unit = tr("ي", "D"),
                    progress = dayProgress,
                    ringColor = FplCyan
                )
                CountdownRing(
                    value = String.format(Locale.US, "%02d", hours),
                    unit = tr("س", "H"),
                    progress = hourProgress,
                    ringColor = Color(0xFF14B8A6)
                )
                CountdownRing(
                    value = String.format(Locale.US, "%02d", minutes),
                    unit = tr("د", "M"),
                    progress = minProgress,
                    ringColor = FplGreen
                )
            }
        } else {
            Surface(
                color = FplGreen.copy(alpha = 0.16f),
                shape = CircleShape,
                border = androidx.compose.foundation.BorderStroke(0.8.dp, FplGreen.copy(alpha = 0.55f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(FplGreen)
                    )
                    Text(
                        text = strings.liveNowBadge,
                        color = FplGreen,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }
        }
    }
}

@Composable
private fun CountdownRing(
    value: String,
    unit: String,
    progress: Float,
    ringColor: Color
) {
    val clamped = progress.coerceIn(0.04f, 1f)
    Box(
        modifier = Modifier.size(46.dp),
        contentAlignment = Alignment.Center
    ) {
        val trackColor = FplText.copy(alpha = 0.10f)
        Canvas(modifier = Modifier.matchParentSize()) {
            val strokePx = 3.2.dp.toPx()
            val glowStrokePx = 5.8.dp.toPx()
            drawArc(
                color = trackColor,
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )
            drawArc(
                color = ringColor.copy(alpha = 0.22f),
                startAngle = -90f,
                sweepAngle = 360f * clamped,
                useCenter = false,
                style = Stroke(width = glowStrokePx, cap = StrokeCap.Round)
            )
            drawArc(
                color = ringColor,
                startAngle = -90f,
                sweepAngle = 360f * clamped,
                useCenter = false,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = value,
                color = FplText,
                fontSize = 13.sp,
                lineHeight = 13.sp,
                fontWeight = FontWeight.Black,
                style = TextStyle(
                    platformStyle = PlatformTextStyle(
                        includeFontPadding = false
                    )
                )
            )
            Text(
                text = unit,
                color = ringColor.copy(alpha = 0.9f),
                fontSize = 8.sp,
                lineHeight = 9.sp,
                fontWeight = FontWeight.ExtraBold,
                style = TextStyle(
                    platformStyle = PlatformTextStyle(
                        includeFontPadding = false
                    )
                )
            )
        }
    }
}

@Composable
fun GameweekBanner(
    gw: GameweekDto?,
    manager: ManagerDto?,
    liveEventPoints: Int? = null,
    transferHitsCost: Int = 0,
    onYourPointsClick: () -> Unit = {},
    onHighestClick: (Int) -> Unit = {}
) {
    val gwNumber = gw?.id
    val averageScore = gw?.averageScore ?: 0
    val highestScore = gw?.highestScore ?: 0
    val highestManagerId = gw?.highestScoringEntry
    val baseSavedPoints = (manager?.eventPoints ?: 0) - transferHitsCost
    val myPoints = liveEventPoints ?: baseSavedPoints
    val pointsDelta = myPoints - baseSavedPoints
    val diffFromAvg = myPoints - averageScore

    val isDark = ThemeState.currentMode == AppThemeMode.DARK
    val cardGradient = if (isDark) {
        listOf(FplPurple, FplSurface)
    } else {
        listOf(FplSurface, FplDarkBg.copy(alpha = 0.65f))
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
            .clip(RoundedCornerShape(22.dp))
            .background(Brush.verticalGradient(colors = cardGradient))
            .border(
                width = 1.dp,
                color = FplText.copy(alpha = 0.10f),
                shape = RoundedCornerShape(22.dp)
            )
    ) {
        // شريط الإضاءة الأخضر الجانبي بأسلوب البث الرياضي
        Box(
            modifier = Modifier
                .width(4.dp)
                .fillMaxHeight()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            FplGreen,
                            FplGreen.copy(alpha = 0.65f)
                        )
                    )
                )
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 15.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // 1. الصف العلوي: عنوان الجولة + شارة الفرق عن المتوسط + زر عرض الملعب
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    Text(
                        text = if (manager != null) {
                            if (gwNumber != null) {
                                tr("نقاط الجولة $gwNumber", "GW$gwNumber POINTS")
                            } else {
                                tr("نقاطك", "YOUR POINTS")
                            }
                        } else {
                            tr("أعلى نقاط", "HIGHEST SCORE")
                        },
                        color = FplText.copy(alpha = 0.72f),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 0.4.sp
                    ) 

                    if (manager != null && averageScore > 0) {
                        val isAboveAvg = diffFromAvg >= 0
                        val deltaColor = if (isAboveAvg) FplGreen else FplPink
                        val deltaText = if (isAboveAvg) {
                            tr("+$diffFromAvg عن المتوسط", "+$diffFromAvg vs Avg")
                        } else {
                            tr("$diffFromAvg عن المتوسط", "$diffFromAvg vs Avg")
                        }

                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(deltaColor.copy(alpha = 0.16f))
                                .border(0.7.dp, deltaColor.copy(alpha = 0.5f), CircleShape)
                                .padding(horizontal = 7.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = deltaText,
                                color = deltaColor,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.width(6.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(FplGreen)
                        .clickable { onYourPointsClick() }
                        .padding(horizontal = 11.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = tr("عرض الملعب", "View Pitch"),
                        color = Color.White,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Spacer(modifier = Modifier.width(2.dp))
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(15.dp)
                    )
                }
            }

            // 2. رقم النقاط الرئيسي + خصم الانتقالات (قابل للضغط)
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .clickable {
                        if (manager != null) {
                            onYourPointsClick()
                        } else if (highestManagerId != null && highestManagerId > 0) {
                            onHighestClick(highestManagerId)
                        } else {
                            onYourPointsClick()
                        }
                    }
                    .padding(vertical = 2.dp),
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                if (manager != null && transferHitsCost > 0) {
                    Box(
                        modifier = Modifier
                            .padding(bottom = 8.dp)
                            .clip(CircleShape)
                            .background(FplPink)
                            .padding(horizontal = 8.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = "(-$transferHitsCost)",
                            color = Color.White,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }

                Text(
                    text = if (manager != null) "$myPoints" else "$highestScore",
                    color = FplText,
                    fontSize = 40.sp,
                    fontWeight = FontWeight.Black,
                    lineHeight = 40.sp,
                    style = TextStyle(
                        platformStyle = PlatformTextStyle(
                            includeFontPadding = false
                        )
                    )
                )

                Text(
                    text = tr("نقطة", "PTS"),
                    color = FplGreen,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.ExtraBold,
                    modifier = Modifier.padding(bottom = 5.dp)
                )
            }

            // خط فاصل أفقي رفيع
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(FplText.copy(alpha = 0.08f))
            )

            // 3. شريط الإحصائيات المفتوح (المتوسط | الأعلى | الإجمالي)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                BannerMiniStat(
                    label = tr("المتوسط", "AVERAGE"),
                    value = "$averageScore",
                    valueColor = FplText,
                    modifier = Modifier.weight(1f)
                )

                BannerVerticalDivider()

                BannerMiniStat(
                    label = tr("الأعلى", "HIGHEST"),
                    value = "$highestScore",
                    valueColor = FplCyan,
                    modifier = Modifier.weight(1f),
                    onClick = if (highestManagerId != null && highestManagerId > 0) {
                        { onHighestClick(highestManagerId) }
                    } else null
                )

                BannerVerticalDivider()

                BannerMiniStat(
                    label = if (manager != null) tr("الإجمالي", "TOTAL PTS") else tr("الحالة", "STATUS"),
                    value = if (manager != null) {
                        String.format(Locale.US, "%,d", manager.overallPoints + pointsDelta)
                    } else {
                        tr("مباشر", "Live")
                    },
                    valueColor = if (manager != null) FplText else FplGreen,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun BannerMiniStat(
    label: String,
    value: String,
    valueColor: Color,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .then(
                if (onClick != null) Modifier.clickable { onClick() } else Modifier
            )
            .padding(vertical = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Text(
            text = label,
            color = FplText.copy(alpha = 0.52f),
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.4.sp,
            maxLines = 1
        )
        Text(
            text = value,
            color = valueColor,
            fontSize = 17.sp,
            fontWeight = FontWeight.Black,
            maxLines = 1
        )
    }
}

@Composable
private fun BannerVerticalDivider() {
    Box(
        modifier = Modifier
            .width(1.dp)
            .height(28.dp)
            .background(FplText.copy(alpha = 0.10f))
    )
}
