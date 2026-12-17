package com.fawrika.app.features.home

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fawrika.app.core.designsystem.FplCyan
import com.fawrika.app.core.designsystem.FplDarkBg
import com.fawrika.app.core.designsystem.FplGradientTop
import com.fawrika.app.core.designsystem.FplGreen
import com.fawrika.app.core.designsystem.FplPink
import com.fawrika.app.core.designsystem.FplSurface
import com.fawrika.app.core.designsystem.FplText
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

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(FplSurface)
            .border(1.dp, FplCyan.copy(alpha = 0.35f), RoundedCornerShape(18.dp))
            .padding(horizontal = 14.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(FplCyan.copy(alpha = 0.15f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Timer,
                    contentDescription = tr("ديدلاين الجولة", "Deadline"),
                    tint = FplCyan,
                    modifier = Modifier.size(18.dp)
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            Column {
                Text(
                    text = tr("ديدلاين الجولة $resolvedGwId", "GW$resolvedGwId Deadline"),
                    color = FplText,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    text = if (remainingMillis > 0L) {
                        tr("قفل الانتقالات قريباً", "Transfers lock soon")
                    } else {
                        tr("الجولة مقفولة / مباشرة", "Gameweek Locked / Live")
                    },
                    color = FplText.copy(alpha = 0.6f),
                    fontSize = 10.sp
                )
            }
        }

        if (remainingMillis > 0L) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                TimeUnitPill(value = String.format(Locale.US, "%02d", days), unit = tr("يوم", "Day"))
                TimeUnitPill(value = String.format(Locale.US, "%02d", hours), unit = tr("ساعة", "Hour"))
                TimeUnitPill(value = String.format(Locale.US, "%02d", minutes), unit = tr("دقيقة", "Min"))
            }
        } else {
            Surface(
                color = FplGreen.copy(alpha = 0.2f),
                shape = RoundedCornerShape(8.dp)
            ) {
                Text(
                    text = strings.liveNowBadge,
                    color = FplGreen,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.ExtraBold,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
        }
    }
}

@Composable
private fun TimeUnitPill(
    value: String,
    unit: String,
    highlight: Boolean = false
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(if (highlight) FplGreen.copy(alpha = 0.2f) else FplDarkBg)
            .padding(horizontal = 7.dp, vertical = 4.dp)
    ) {
        Text(
            text = value,
            color = if (highlight) FplGreen else FplText,
            fontSize = 12.sp,
            fontWeight = FontWeight.ExtraBold
        )
        Text(
            text = unit,
            color = FplText.copy(alpha = 0.5f),
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold
        )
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

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        FplGradientTop,
                        FplSurface,
                        FplSurface
                    )
                )
            )
            .border(
                width = 1.dp,
                color = FplGreen.copy(alpha = 0.35f),
                shape = RoundedCornerShape(24.dp)
            )
            .padding(16.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // 1. الجزء العلوي: نقاط الجولة (قابلة للضغط) + زر فتح الملعب
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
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
                        },
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = if (manager != null) {
                                if (gwNumber != null) {
                                    tr("نقاط الجولة $gwNumber", "GW$gwNumber Points")
                                } else {
                                    tr("نقاطك", "Your Points")
                                }
                            } else {
                                tr("أعلى نقاط", "Highest Score")
                            },
                            color = FplText.copy(alpha = 0.78f),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )

                        // شارة الفرق مقارنة بمتوسط الجولة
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
                                    .border(0.7.dp, deltaColor.copy(alpha = 0.6f), CircleShape)
                                    .padding(horizontal = 7.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = deltaText,
                                    color = deltaColor,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.Bottom,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = if (manager != null) "$myPoints" else "$highestScore",
                            color = FplGreen,
                            fontSize = 36.sp,
                            fontWeight = FontWeight.ExtraBold,
                            lineHeight = 42.sp
                        )
                        Text(
                            text = tr("نقطة", "PTS"),
                            color = FplGreen.copy(alpha = 0.75f),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier.padding(bottom = 6.dp)
                        )

                        if (manager != null && transferHitsCost > 0) {
                            Box(
                                modifier = Modifier
                                    .padding(bottom = 5.dp)
                                    .clip(CircleShape)
                                    .background(FplPink.copy(alpha = 0.18f))
                                    .border(0.8.dp, FplPink.copy(alpha = 0.65f), CircleShape)
                                    .padding(horizontal = 8.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = "(-$transferHitsCost)",
                                    color = FplPink,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                        }
                    }
                }

                // زر فتح التشكيلة (View Pitch)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .background(FplGreen)
                        .clickable { onYourPointsClick() }
                        .padding(horizontal = 12.dp, vertical = 9.dp)
                ) {
                    Text(
                        text = tr("عرض الملعب", "View Pitch"),
                        color = FplDarkBg,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Spacer(modifier = Modifier.width(2.dp))
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = null,
                        tint = FplDarkBg,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            // 2. الشريط السفلي للإحصائيات (المتوسط | الأعلى | الإجمالي)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(FplDarkBg.copy(alpha = 0.6f))
                    .border(1.dp, FplText.copy(alpha = 0.08f), RoundedCornerShape(16.dp))
                    .padding(vertical = 10.dp, horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                BannerMiniStat(
                    label = tr("المتوسط", "Average"),
                    value = "$averageScore",
                    valueColor = FplText,
                    modifier = Modifier.weight(1f)
                )

                BannerVerticalDivider()

                BannerMiniStat(
                    label = tr("الأعلى", "Highest"),
                    value = "$highestScore",
                    valueColor = FplCyan,
                    modifier = Modifier.weight(1f),
                    onClick = if (highestManagerId != null && highestManagerId > 0) {
                        { onHighestClick(highestManagerId) }
                    } else null
                )

                BannerVerticalDivider()

                BannerMiniStat(
                    label = if (manager != null) tr("الإجمالي", "Total Pts") else tr("الحالة", "Status"),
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
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            text = label,
            color = FplText.copy(alpha = 0.6f),
            fontSize = 10.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1
        )
        Text(
            text = value,
            color = valueColor,
            fontSize = 16.sp,
            fontWeight = FontWeight.ExtraBold,
            maxLines = 1
        )
    }
}

@Composable
private fun BannerVerticalDivider() {
    Box(
        modifier = Modifier
            .width(1.dp)
            .height(26.dp)
            .background(FplText.copy(alpha = 0.12f))
    )
}
