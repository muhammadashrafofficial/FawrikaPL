package com.fawrika.app.features.alanejila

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
import androidx.compose.material.icons.filled.Warning
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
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
                fontSize = 18.sp,
                fontWeight = FontWeight.ExtraBold
            )
            Text(
                text = when {
                    isViewingCurrentRound -> tr("الجولة الحالية (GW$currentGwId) 🔒", "Current Round (GW$currentGwId)🔒")
                    swapSourceIndex != null -> tr("اختر اللاعب الآخر للتبديل...", "Select other player...")
                    hasErrors -> tr("أكمل التشكيلة (15 لاعباً + كابتن ونائب)", "Complete squad (15 players + C & V)")
                    hasUnsavedChanges -> tr("التشكيلة مكتملة! اضغط حفظ التشكيلة", "Squad complete! Press Save Team")
                    else -> tr("تم حفظ تشكيلة الجولة $nextGwId ✅", "GW$nextGwId squad is saved ✅")
                },
                color = when {
                    isViewingCurrentRound -> FplCyan
                    swapSourceIndex != null -> FplOrange
                    hasErrors -> FplPink
                    hasUnsavedChanges -> FplCyan
                    else -> FplGreen
                },
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold
            )
        }

        if (!isViewingCurrentRound) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (isSquadComplete && hasUnsavedChanges) {
                    Button(
                        onClick = onSaveClick,
                        colors = ButtonDefaults.buttonColors(containerColor = FplGreen),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(Icons.Default.CheckCircle, contentDescription = null, tint = FplPurple, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(tr("حفظ التشكيلة", "Save Team"), color = FplPurple, fontWeight = FontWeight.ExtraBold, fontSize = 14.sp)
                    }
                }

                IconButton(
                    onClick = onResetClick,
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(FplSurface)
                ) {
                    Icon(Icons.Default.Refresh, contentDescription = tr("تفريغ التشكيلة", "Reset Squad"), tint = FplPink)
                }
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
                .background(FplCyan.copy(alpha = 0.14f))
                .border(1.dp, FplCyan.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Default.Lock, contentDescription = null, tint = FplCyan, modifier = Modifier.size(15.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = if (isTeamCompletelyEmpty) {
                    tr(
                        "لم تقم ببناء تشكيلة للجولة الحالية (GW$currentGwId). انتقل إلى الجولة القادمة لبناء تشكيلتك.",
                        "You haven't built a squad for GW$currentGwId. Switch to Next round to build your squad."
                    )
                } else {
                    tr(
                        "الجولة الحالية مقفلة للتعديل • اضغط على أي لاعب لعرض إحصائياته وتفاصيله",
                        "Current round is locked • Tap any player to view stats & details"
                    )
                },
                color = FplCyan,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold
            )
        }
        Spacer(modifier = Modifier.height(10.dp))
    } else if (!isTeamCompletelyEmpty && (currentErrors.isNotEmpty() || hasUnsavedChanges)) {
        val hasErr = currentErrors.isNotEmpty()
        val accent = if (hasErr) FplPink else FplCyan
        val missingPitchText = tr("ينقص الملعب $missingPitchCount", "The field is missing $missingPitchCount")
        val missingBenchText = tr("تنقص الدكة $missingBenchCount", "The bench is missing $missingBenchCount")
        val selectCapText = tr("اختر الكابتن (C)", "Select captain (C)")
        val selectViceText = tr("اختر النائب (V)", "Select Vice (V)")
        val pressSaveText = tr("اضغط حفظ التشكيلة بالأعلى", "Press Save Team above to save")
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
                .background(accent.copy(alpha = 0.15f))
                .border(1.dp, accent.copy(alpha = 0.6f), RoundedCornerShape(12.dp))
                .clickable { if (hasErr) onShowErrors() else onSaveClick() }
                .padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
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
        Spacer(modifier = Modifier.height(10.dp))
    }
}

@Composable
internal fun DraftStatsSummaryCard(
    activeGwId: Int,
    isViewingCurrentRound: Boolean,
    displayedStarterPoints: Int,
    displayedBenchPoints: Int,
    totalSquadCost: Double,
    remainingBank: Double
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .border(
                width = 1.dp,
                brush = Brush.horizontalGradient(listOf(FplCyan.copy(alpha = 0.45f), FplGreen.copy(alpha = 0.35f))),
                shape = RoundedCornerShape(18.dp)
            ),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = FplSurface)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(if (isViewingCurrentRound) FplGreen else FplCyan)
                )
                Spacer(modifier = Modifier.width(7.dp))
                Text(
                    text = tr("نقاط الجولة $activeGwId", "GW$activeGwId POINTS"),
                    color = FplText.copy(alpha = 0.78f),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1
                )
                Spacer(modifier = Modifier.weight(1f))
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .border(1.dp, (if (isViewingCurrentRound) FplGreen else FplCyan).copy(alpha = 0.55f), RoundedCornerShape(50))
                        .padding(horizontal = 9.dp, vertical = 5.dp)
                ) {
                    Text(
                        text = if (isViewingCurrentRound) tr("نقاط الجولة الحية", "Live Round Score") else tr("مسودة التشكيلة", "Draft Squad"),
                        color = if (isViewingCurrentRound) FplGreen else FplCyan,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(46.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row {
                    Text(
                        text = "$displayedStarterPoints",
                        color = FplGreen,
                        fontSize = 30.sp,
                        fontWeight = FontWeight.Black,
                        modifier = Modifier.alignByBaseline()
                    )
                    Text(
                        text = tr("نقطة", "pts"),
                        color = FplText.copy(alpha = 0.5f),
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier
                            .alignByBaseline()
                            .padding(start = 3.dp)
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))
                Box(modifier = Modifier.width(1.dp).height(38.dp).background(FplText.copy(alpha = 0.12f)))
                Spacer(modifier = Modifier.width(10.dp))

                Row(modifier = Modifier.weight(1f)) {
                    DraftInlineStat(tr("الدكة", "Bench Pts"), "$displayedBenchPoints", FplText, Modifier.weight(1f))
                    Box(modifier = Modifier.width(1.dp).height(30.dp).background(FplText.copy(alpha = 0.10f)))
                    DraftInlineStat(
                        label = tr("قيمة الفريق", "Squad Cost"),
                        value = "£${String.format(Locale.US, "%.1f", totalSquadCost)}m",
                        valueColor = if (totalSquadCost > MAX_BUDGET) FplPink else FplText,
                        modifier = Modifier.weight(1f)
                    )
                    Box(modifier = Modifier.width(1.dp).height(30.dp).background(FplText.copy(alpha = 0.10f)))
                    DraftInlineStat(
                        label = tr("البنك", "In Bank"),
                        value = "£${String.format(Locale.US, "%.1f", remainingBank)}m",
                        valueColor = if (remainingBank < 0) FplPink else FplCyan,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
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
        Text(text = label, color = FplText.copy(alpha = 0.55f), fontSize = 9.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
        Spacer(modifier = Modifier.height(3.dp))
        Text(text = value, color = valueColor, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1)
    }
}

@Composable
internal fun RoundSwitcherBar(
    currentGwId: Int,
    nextGwId: Int,
    isViewingCurrentRound: Boolean,
    onSelectRound: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(FplSurface)
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Box(
            modifier = Modifier
                .weight(1f)
                .clip(RoundedCornerShape(8.dp))
                .background(if (!isViewingCurrentRound) FplGreen else Color.Transparent)
                .clickable { onSelectRound(false) }
                .padding(vertical = 8.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = tr("الجولة القادمة (GW$nextGwId)", "Next round (GW$nextGwId)"),
                color = if (!isViewingCurrentRound) FplPurple else FplText,
                fontWeight = FontWeight.Bold,
                fontSize = 11.sp
            )
        }
        Box(
            modifier = Modifier
                .weight(1f)
                .clip(RoundedCornerShape(8.dp))
                .background(if (isViewingCurrentRound) FplCyan else Color.Transparent)
                .clickable { onSelectRound(true) }
                .padding(vertical = 8.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = tr("الجولة الحالية (GW$currentGwId)", "Current round (GW$currentGwId)"),
                color = if (isViewingCurrentRound) FplPurple else FplText,
                fontWeight = FontWeight.Bold,
                fontSize = 11.sp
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
            .background(FplOrange.copy(alpha = 0.2f))
            .border(1.dp, FplOrange, RoundedCornerShape(12.dp))
            .padding(horizontal = 12.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = tr("اضغط على أي لاعب في الملعب أو الدكة لإتمام التبديل", "Tap any player on pitch or bench to complete swap"),
            color = FplOrange,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = tr("إلغاء", "Cancel"),
            color = FplText,
            fontSize = 12.sp,
            fontWeight = FontWeight.ExtraBold,
            modifier = Modifier.clickable { onCancel() }
        )
    }
}

@Composable
internal fun DraftQuickToolsRow(
    hasRealTeam: Boolean,
    onAutoPickClick: () -> Unit,
    onCopyPrevRoundClick: () -> Unit,
    onImportRealTeamClick: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        DraftQuickToolPill(
            label = tr("تشكيلة تلقائية", "Auto-Pick"),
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
            label = tr("فريقك الرسمي", "My FPL"),
            icon = Icons.Default.Person,
            accentColor = FplOrange,
            enabled = hasRealTeam,
            onClick = onImportRealTeamClick,
            modifier = Modifier.weight(1f)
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
    val tint = if (enabled) accentColor else FplText.copy(alpha = 0.35f)
    val bg = if (enabled) accentColor.copy(alpha = 0.14f) else FplSurface.copy(alpha = 0.6f)
    val borderColor = if (enabled) accentColor.copy(alpha = 0.45f) else FplText.copy(alpha = 0.12f)

    Row(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(bg)
            .border(1.dp, borderColor, RoundedCornerShape(10.dp))
            .clickable(enabled = enabled) { onClick() }
            .padding(horizontal = 6.dp, vertical = 7.dp),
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
            color = if (enabled) FplText else FplText.copy(alpha = 0.4f),
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
internal fun SquadCheckCard(
    report: SquadCheckReport,
    captainId: Int?,
    nextOpponentByTeam: Map<Int, String>,
    isReadOnly: Boolean,
    onAssignCaptain: (Int) -> Unit
) {
    val scoreColor = when {
        report.scoreOutOf10 >= 7.8 -> FplGreen
        report.scoreOutOf10 >= 6.0 -> FplCyan
        else -> FplOrange
    }
    val fdrColor = when {
        report.avgStarterFdr <= 2.65 -> FplGreen
        report.avgStarterFdr <= 3.3 -> FplOrange
        else -> FplPink
    }
    val ratingLabel = when {
        report.scoreOutOf10 >= 8.2 -> tr("تشكيلة نارية", "Elite Squad")
        report.scoreOutOf10 >= 7.0 -> tr("قوية وجاهزة", "Strong Squad")
        report.scoreOutOf10 >= 5.5 -> tr("متوازنة", "Balanced")
        else -> tr("تحتاج مراجعة", "Needs Review")
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = FplSurface)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = tr("تقييم التشكيلة (Squad Check)", "Squad Check"),
                        color = FplText,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = ratingLabel,
                        color = scoreColor,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(scoreColor.copy(alpha = 0.16f))
                        .border(1.dp, scoreColor.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
                        .padding(horizontal = 10.dp, vertical = 5.dp)
                ) {
                    Text(
                        text = "${String.format(Locale.US, "%.1f", report.scoreOutOf10)} / 10",
                        color = scoreColor,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Black
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(FplDarkBg.copy(alpha = 0.55f))
                    .padding(vertical = 8.dp, horizontal = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                DraftInlineStat(
                    label = tr("متوسط FDR", "Avg FDR"),
                    value = String.format(Locale.US, "%.2f", report.avgStarterFdr),
                    valueColor = fdrColor,
                    modifier = Modifier.weight(1f)
                )
                Box(modifier = Modifier.width(1.dp).height(26.dp).background(FplText.copy(alpha = 0.12f)))
                DraftInlineStat(
                    label = tr("ديفرنشال (<10%)", "Differentials"),
                    value = "${report.differentialCount}",
                    valueColor = FplCyan,
                    modifier = Modifier.weight(1f)
                )
                Box(modifier = Modifier.width(1.dp).height(26.dp).background(FplText.copy(alpha = 0.12f)))
                DraftInlineStat(
                    label = tr("متوسط الملكية", "Avg Own."),
                    value = "${String.format(Locale.US, "%.0f", report.avgOwnership)}%",
                    valueColor = FplText,
                    modifier = Modifier.weight(1f)
                )
            }

            if (report.alerts.isEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(FplGreen.copy(alpha = 0.12f))
                        .padding(horizontal = 10.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.CheckCircle,
                        contentDescription = null,
                        tint = FplGreen,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = tr("كل لاعبي تشكيلتك جاهزون للعب دون إصابات", "All selected players are fit and available"),
                        color = FplGreen,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    report.alerts.take(4).forEach { alert ->
                        val alertCol = if (alert.isSevere) FplPink else FplOrange
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(alertCol.copy(alpha = 0.12f))
                                .border(1.dp, alertCol.copy(alpha = 0.35f), RoundedCornerShape(10.dp))
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.Warning,
                                contentDescription = null,
                                tint = alertCol,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "${alert.player.name} (${alert.badge})",
                                color = FplText,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = alert.detail,
                                color = FplText.copy(alpha = 0.7f),
                                fontSize = 10.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            if (report.topCaptains.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = tr("أفضل ترشيحات الكابتن (C)", "Smart Captain Picks"),
                        color = FplText.copy(alpha = 0.75f),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        report.topCaptains.forEach { pick ->
                            val isCurrentCap = pick.player.id == captainId
                            val opp = nextOpponentByTeam[pick.player.teamId] ?: "-"
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (isCurrentCap) FplGreen.copy(alpha = 0.18f) else FplDarkBg.copy(alpha = 0.55f))
                                    .border(
                                        width = 1.dp,
                                        color = if (isCurrentCap) FplGreen else FplText.copy(alpha = 0.14f),
                                        shape = RoundedCornerShape(10.dp)
                                    )
                                    .clickable(enabled = !isReadOnly && !isCurrentCap) {
                                        onAssignCaptain(pick.player.id)
                                    }
                                    .padding(horizontal = 8.dp, vertical = 7.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = pick.player.name,
                                    color = FplText,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = opp,
                                    color = FplText.copy(alpha = 0.65f),
                                    fontSize = 9.sp,
                                    maxLines = 1
                                )
                                Spacer(modifier = Modifier.height(3.dp))
                                Text(
                                    text = if (isCurrentCap) tr("كابتنك ✓", "Captain ✓") else if (!isReadOnly) tr("تعيين C", "Set C") else "FDR ${String.format(Locale.US, "%.1f", pick.fdr)}",
                                    color = if (isCurrentCap) FplGreen else FplCyan,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.ExtraBold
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
internal fun DraftVsRealComparisonCard(
    comparison: DraftVsRealComparison,
    activeGwId: Int
) {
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

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = FplSurface)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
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
                    fontSize = 13.sp,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    text = tr("${comparison.sharedCount}/15 مشترك", "${comparison.sharedCount}/15 shared"),
                    color = FplCyan,
                    fontSize = 11.sp,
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
                        .background(FplDarkBg.copy(alpha = 0.55f))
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
                        .background(FplDarkBg.copy(alpha = 0.55f))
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
                        "اختياراتك المميزة في ع النجيلة: ${comparison.uniqueToDraftNames.joinToString(" • ")}",
                        "Your draft differentials: ${comparison.uniqueToDraftNames.joinToString(" • ")}"
                    ),
                    color = FplText.copy(alpha = 0.72f),
                    fontSize = 11.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}