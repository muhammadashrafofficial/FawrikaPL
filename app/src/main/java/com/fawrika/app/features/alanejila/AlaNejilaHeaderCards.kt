package com.fawrika.app.features.alanejila

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fawrika.app.core.designsystem.*
import com.fawrika.app.core.localization.tr
import java.util.Locale

@Composable
internal fun AlaNejilaTopBar(
    currentGwId: Int,
    nextGwId: Int,
    isViewingCurrentRound: Boolean,
    swapSourceIndex: Int?,
    hasErrors: Boolean,
    isSquadComplete: Boolean,
    hasUnsavedChanges: Boolean,
    onSaveClick: () -> Unit,
    onResetClick: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = tr("ع النجيلة", "On The Pitch"),
                color = FplText,
                fontSize = 19.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = 0.3.sp
            )
            Text(
                text = when {
                    isViewingCurrentRound -> tr("الجولة الحالية (GW$currentGwId) • مقفلة", "Current Round (GW$currentGwId) • Locked")
                    swapSourceIndex != null -> tr("اختر اللاعب الآخر للتبديل...", "Select other player to swap...")
                    hasErrors -> tr("أكمل التشكيلة (15 لاعباً + كابتن ونائب)", "Complete squad (15 players + C & V)")
                    hasUnsavedChanges -> tr("التشكيلة مكتملة • اضغط حفظ", "Squad complete • Press Save")
                    else -> tr("تشكيلة الجولة $nextGwId محفوظة", "GW$nextGwId squad saved")
                },
                color = when {
                    isViewingCurrentRound -> FplCyan
                    swapSourceIndex != null -> FplOrange
                    hasErrors -> FplPink
                    hasUnsavedChanges -> FplCyan
                    else -> FplGreen
                },
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        if (!isViewingCurrentRound) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(FplSurface)
                        .border(1.dp, FplText.copy(alpha = 0.10f), CircleShape)
                        .clickable { onResetClick() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Refresh,
                        contentDescription = tr("تفريغ التشكيلة", "Reset Squad"),
                        tint = FplText.copy(alpha = 0.78f),
                        modifier = Modifier.size(18.dp)
                    )
                }

                if (isSquadComplete && hasUnsavedChanges) {
                    Row(
                        modifier = Modifier
                            .height(36.dp)
                            .clip(RoundedCornerShape(50))
                            .background(FplGreen)
                            .clickable { onSaveClick() }
                            .padding(horizontal = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = tr("حفظ", "Save"),
                            color = Color.White,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 12.sp,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

/**
 * كارت الهيرو المدمج: يجمع التبديل بين الجولتين + النقاط والدكة + الميزانية بشريط التقدم + الأدوات السريعة.
 */
@Composable
internal fun AlaNejilaHeroCard(
    currentGwId: Int,
    nextGwId: Int,
    isViewingCurrentRound: Boolean,
    displayedStarterPoints: Int,
    displayedBenchPoints: Int,
    totalSquadCost: Double,
    remainingBank: Double,
    maxBudget: Double = MAX_BUDGET,
    hasRealTeam: Boolean,
    onSelectRound: (Boolean) -> Unit,
    onAutoPickClick: () -> Unit,
    onCopyPrevRoundClick: () -> Unit,
    onImportRealTeamClick: () -> Unit
) {
    val safeMaxBudget = maxBudget.coerceAtLeast(1.0)
    val budgetFraction by animateFloatAsState(
        targetValue = (totalSquadCost / safeMaxBudget).toFloat().coerceIn(0f, 1f),
        animationSpec = tween(250),
        label = "budgetProgress"
    )
    val isOverBudget = totalSquadCost > maxBudget + 0.001

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(FplSurface)
            .border(1.dp, FplText.copy(alpha = 0.10f), RoundedCornerShape(18.dp))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 1. شريط التبديل المدمج بين الجولة القادمة والحالية
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(50))
                .background(FplDarkBg)
                .border(1.dp, FplText.copy(alpha = 0.08f), RoundedCornerShape(50))
                .padding(3.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            val nextBg by animateColorAsState(
                targetValue = if (!isViewingCurrentRound) FplGreen.copy(alpha = 0.24f) else Color.Transparent,
                animationSpec = tween(180),
                label = "nextRoundBg"
            )
            val currentBg by animateColorAsState(
                targetValue = if (isViewingCurrentRound) FplCyan.copy(alpha = 0.22f) else Color.Transparent,
                animationSpec = tween(180),
                label = "currentRoundBg"
            )

            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(50))
                    .background(nextBg)
                    .then(
                        if (!isViewingCurrentRound) Modifier.border(1.dp, FplGreen.copy(alpha = 0.55f), RoundedCornerShape(50))
                        else Modifier
                    )
                    .clickable { onSelectRound(false) }
                    .padding(vertical = 7.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = tr("القادمة (GW$nextGwId)", "Next GW$nextGwId"),
                    color = if (!isViewingCurrentRound) FplText else FplText.copy(alpha = 0.55f),
                    fontWeight = if (!isViewingCurrentRound) FontWeight.ExtraBold else FontWeight.SemiBold,
                    fontSize = 11.5.sp,
                    maxLines = 1
                )
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(50))
                    .background(currentBg)
                    .then(
                        if (isViewingCurrentRound) Modifier.border(1.dp, FplCyan.copy(alpha = 0.55f), RoundedCornerShape(50))
                        else Modifier
                    )
                    .clickable { onSelectRound(true) }
                    .padding(vertical = 7.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = tr("الحالية (GW$currentGwId)", "Current GW$currentGwId"),
                    color = if (isViewingCurrentRound) FplText else FplText.copy(alpha = 0.55f),
                    fontWeight = if (isViewingCurrentRound) FontWeight.ExtraBold else FontWeight.SemiBold,
                    fontSize = 11.5.sp,
                    maxLines = 1
                )
            }
        }

        // 2. صف النقاط + شريط تقدم الميزانية
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // يسار: النقاط + الدكة
            Column(modifier = Modifier.weight(0.95f)) {
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        text = "$displayedStarterPoints",
                        color = FplGreen,
                        fontSize = 30.sp,
                        fontWeight = FontWeight.Black,
                        lineHeight = 30.sp
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = tr("نقطة", "pts"),
                        color = FplGreen.copy(alpha = 0.85f),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(bottom = 3.dp)
                    )
                }
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = tr("نقاط الدكة: $displayedBenchPoints", "Bench: $displayedBenchPoints pts"),
                    color = FplText.copy(alpha = 0.6f),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1
                )
            }

            Box(
                modifier = Modifier
                    .padding(horizontal = 10.dp)
                    .width(1.dp)
                    .height(44.dp)
                    .background(FplText.copy(alpha = 0.10f))
            )

            // يمين: قيمة الفريق + البنك + شريط تقدم الميزانية
            Column(
                modifier = Modifier.weight(1.2f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "£${String.format(Locale.US, "%.1f", totalSquadCost)}m",
                        color = if (isOverBudget) FplPink else FplText,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1
                    )
                    Text(
                        text = "/ £${String.format(Locale.US, "%.1f", maxBudget)}m",
                        color = FplText.copy(alpha = 0.45f),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(bottom = 1.dp)
                    )
                }

                Text(
                    text = tr(
                        "البنك: £${String.format(Locale.US, "%.1f", remainingBank)}m",
                        "Bank £${String.format(Locale.US, "%.1f", remainingBank)}m"
                    ),
                    color = if (remainingBank < 0) FplPink else FplCyan,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                )

                // شريط تقدم الميزانية
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(5.dp)
                        .clip(CircleShape)
                        .background(FplDarkBg)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(budgetFraction)
                            .fillMaxHeight()
                            .clip(CircleShape)
                            .background(if (isOverBudget) FplPink else FplGreen)
                    )
                }
            }
        }

        // 3. أزرار الأدوات السريعة مدمجة أسفل الهيرو في وضع التعديل
        if (!isViewingCurrentRound) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                DraftQuickToolPill(
                    label = tr("تلقائي", "Auto-Pick"),
                    icon = Icons.Default.Star,
                    accentColor = FplGreen,
                    enabled = true,
                    onClick = onAutoPickClick,
                    modifier = Modifier.weight(1f)
                )
                DraftQuickToolPill(
                    label = tr("نسخ السابقة", "Copy Prev"),
                    icon = Icons.Default.Refresh,
                    accentColor = FplCyan,
                    enabled = true,
                    onClick = onCopyPrevRoundClick,
                    modifier = Modifier.weight(1f)
                )
                DraftQuickToolPill(
                    label = tr("فريقي الرسمي", "My FPL"),
                    icon = Icons.Default.Person,
                    accentColor = FplOrange,
                    enabled = hasRealTeam,
                    onClick = onImportRealTeamClick,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
internal fun DraftStatusBanners(
    currentGwId: Int,
    isViewingCurrentRound: Boolean,
    isTeamCompletelyEmpty: Boolean,
    currentErrors: List<String>,
    hasUnsavedChanges: Boolean,
    missingPitchCount: Int,
    missingBenchCount: Int,
    hasValidCaptain: Boolean,
    hasValidViceCaptain: Boolean,
    onShowErrors: () -> Unit,
    onSaveClick: () -> Unit
) {
    if (isViewingCurrentRound) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(FplCyan.copy(alpha = 0.10f))
                .border(1.dp, FplCyan.copy(alpha = 0.32f), RoundedCornerShape(12.dp))
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Default.Lock, contentDescription = null, tint = FplCyan, modifier = Modifier.size(14.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = if (isTeamCompletelyEmpty) {
                    tr(
                        "لم تقم ببناء تشكيلة للجولة الحالية (GW$currentGwId). انتقل إلى القادمة لبناء تشكيلتك.",
                        "No squad built for GW$currentGwId. Switch to Next round to build your squad."
                    )
                } else {
                    tr(
                        "الجولة الحالية مقفلة • اضغط على أي لاعب لعرض تفاصيله",
                        "Current round is locked • Tap any player to view stats"
                    )
                },
                color = FplCyan,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
    } else if (!isTeamCompletelyEmpty && (currentErrors.isNotEmpty() || hasUnsavedChanges)) {
        val hasErr = currentErrors.isNotEmpty()
        val accent = if (hasErr) FplPink else FplCyan
        val missingPitchText = tr("ينقص الملعب $missingPitchCount", "Pitch missing $missingPitchCount")
        val missingBenchText = tr("تنقص الدكة $missingBenchCount", "Bench missing $missingBenchCount")
        val selectCapText = tr("اختر الكابتن (C)", "Select C")
        val selectViceText = tr("اختر النائب (V)", "Select V")
        val pressSaveText = tr("اضغط حفظ بالأعلى لحفظ تعديلاتك", "Press Save above to confirm changes")
        val statusSummary = buildString {
            val parts = mutableListOf<String>()
            if (missingPitchCount > 0) parts.add(missingPitchText)
            if (missingBenchCount > 0) parts.add(missingBenchText)
            if (!hasValidCaptain) parts.add(selectCapText)
            if (!hasValidViceCaptain) parts.add(selectViceText)
            if (parts.isEmpty() && hasUnsavedChanges) parts.add(pressSaveText)
            append(parts.joinToString(" • "))
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(accent.copy(alpha = 0.12f))
                .border(1.dp, accent.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
                .clickable { if (hasErr) onShowErrors() else onSaveClick() }
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = statusSummary,
                color = accent,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
internal fun SwapActiveBanner(onCancel: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(FplOrange.copy(alpha = 0.16f))
            .border(1.dp, FplOrange.copy(alpha = 0.7f), RoundedCornerShape(12.dp))
            .padding(horizontal = 12.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = tr("اضغط على أي لاعب في الملعب أو الدكة لإتمام التبديل", "Tap any player on pitch or bench to complete swap"),
            color = FplOrange,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.weight(1f)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = tr("إلغاء", "Cancel"),
            color = FplText,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.ExtraBold,
            modifier = Modifier.clickable { onCancel() }
        )
    }
}

@Composable
private fun DraftQuickToolPill(
    label: String,
    icon: ImageVector,
    accentColor: Color,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tint = if (enabled) accentColor else FplText.copy(alpha = 0.30f)

    Row(
        modifier = modifier
            .height(32.dp)
            .clip(RoundedCornerShape(50))
            .background(FplDarkBg)
            .border(
                width = 1.dp,
                color = if (enabled) FplText.copy(alpha = 0.12f) else FplText.copy(alpha = 0.05f),
                shape = RoundedCornerShape(50)
            )
            .clickable(enabled = enabled) { onClick() }
            .padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(13.dp)
        )
        Spacer(modifier = Modifier.width(4.dp))
        Text(
            text = label,
            color = if (enabled) FplText else FplText.copy(alpha = 0.35f),
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
internal fun DraftVsRealComparisonContent(
    comparison: DraftVsRealComparison?,
    activeGwId: Int
) {
    if (comparison == null) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(FplDarkBg.copy(alpha = 0.7f))
                .padding(horizontal = 12.dp, vertical = 16.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = tr(
                    "اربط فريقك الرسمي في صفحة الحساب لمقارنة تشكيلتك في ع النجيلة مع فريقك الرسمي.",
                    "Link your official FPL squad in Account to compare On The Pitch vs My FPL."
                ),
                color = FplText.copy(alpha = 0.58f),
                fontSize = 11.sp
            )
        }
        return
    }

    val fdrDiff = comparison.realAvgFdr - comparison.draftAvgFdr
    val fdrText = when {
        fdrDiff > 0.08 -> tr("أسهل بـ ${String.format(Locale.US, "%.2f", fdrDiff)}", "Easier by ${String.format(Locale.US, "%.2f", fdrDiff)}")
        fdrDiff < -0.08 -> tr("أصعب بـ ${String.format(Locale.US, "%.2f", -fdrDiff)}", "Tougher by ${String.format(Locale.US, "%.2f", -fdrDiff)}")
        else -> tr("متقارب", "Similar")
    }
    val fdrCol = when {
        fdrDiff > 0.08 -> FplGreen
        fdrDiff < -0.08 -> FplPink
        else -> FplCyan
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = tr("ع النجيلة ضد فريقك الرسمي (GW$activeGwId)", "On The Pitch vs My FPL (GW$activeGwId)"),
                color = FplText,
                fontSize = 12.sp,
                fontWeight = FontWeight.ExtraBold
            )
            Text(
                text = tr("${comparison.sharedCount}/15 مشترك", "${comparison.sharedCount}/15 shared"),
                color = FplCyan,
                fontSize = 10.5.sp,
                fontWeight = FontWeight.Bold
            )
        }

        if (comparison.isLivePointsMode && comparison.draftPoints != null && comparison.realPoints != null) {
            val delta = comparison.draftPoints - comparison.realPoints
            val deltaColor = when {
                delta > 0 -> FplGreen
                delta < 0 -> FplPink
                else -> FplCyan
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(FplDarkBg)
                    .padding(vertical = 8.dp, horizontal = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                DraftInlineStat(tr("نقاط ع النجيلة", "Draft Pts"), "${comparison.draftPoints}", FplGreen, Modifier.weight(1f))
                Box(modifier = Modifier.width(1.dp).height(26.dp).background(FplText.copy(alpha = 0.12f)))
                DraftInlineStat(tr("فريقك الرسمي", "Official FPL"), "${comparison.realPoints}", FplText, Modifier.weight(1f))
                Box(modifier = Modifier.width(1.dp).height(26.dp).background(FplText.copy(alpha = 0.12f)))
                DraftInlineStat(
                    label = tr("الفارق", "Delta"),
                    value = if (delta > 0) "+$delta" else "$delta",
                    valueColor = deltaColor,
                    modifier = Modifier.weight(1f)
                )
            }
        } else {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(FplDarkBg)
                    .padding(vertical = 8.dp, horizontal = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                DraftInlineStat(tr("FDR ع النجيلة", "Draft FDR"), String.format(Locale.US, "%.2f", comparison.draftAvgFdr), FplText, Modifier.weight(1f))
                Box(modifier = Modifier.width(1.dp).height(26.dp).background(FplText.copy(alpha = 0.12f)))
                DraftInlineStat(tr("FDR الرسمي", "Official FDR"), String.format(Locale.US, "%.2f", comparison.realAvgFdr), FplText, Modifier.weight(1f))
                Box(modifier = Modifier.width(1.dp).height(26.dp).background(FplText.copy(alpha = 0.12f)))
                DraftInlineStat(tr("المقارنة", "Diff"), fdrText, fdrCol, Modifier.weight(1f))
            }
        }

        if (comparison.uniqueToDraftNames.isNotEmpty()) {
            Text(
                text = tr(
                    "اختياراتك المميزة: ${comparison.uniqueToDraftNames.joinToString(" • ")}",
                    "Your differentials: ${comparison.uniqueToDraftNames.joinToString(" • ")}"
                ),
                color = FplText.copy(alpha = 0.72f),
                fontSize = 11.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun DraftInlineStat(
    label: String,
    value: String,
    valueColor: Color = FplText,
    modifier: Modifier = Modifier
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = modifier) {
        Text(
            text = label,
            color = FplText.copy(alpha = 0.55f),
            fontSize = 9.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(modifier = Modifier.height(3.dp))
        Text(
            text = value,
            color = valueColor,
            fontSize = 12.sp,
            fontWeight = FontWeight.ExtraBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
