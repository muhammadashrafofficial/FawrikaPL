package com.example.fawrikapl.features.alanejila

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Refresh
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
import com.example.fawrikapl.ui.theme.*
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
                text = "ع النجيله",
                color = FplText,
                fontSize = 18.sp,
                fontWeight = FontWeight.ExtraBold
            )
            Text(
                text = when {
                    isViewingCurrentRound -> "Current Round (GW$currentGwId)🔒"
                    swapSourceIndex != null -> "Select other player..."
                    hasErrors -> "Complete squad (15 players + C & V)"
                    hasUnsavedChanges -> "Squad complete! Press Save Team"
                    else -> "GW$nextGwId squad is saved ✅"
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
                        Text("Save Team", color = FplPurple, fontWeight = FontWeight.ExtraBold, fontSize = 14.sp)
                    }
                }

                IconButton(
                    onClick = onResetClick,
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(FplSurface)
                ) {
                    Icon(Icons.Default.Refresh, contentDescription = "Reset Squad", tint = FplPink)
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
                    "لم تقم ببناء تشكيلة للجولة الحالية (GW$currentGwId). انتقل إلى Next round لبناء تشكيلتك القادمة."
                } else {
                    "الجولة الحالية مقفلة للتعديل • اضغط على أي لاعب لعرض إحصائياته وتفاصيله"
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
        val statusSummary = buildString {
            val parts = mutableListOf<String>()
            if (missingPitchCount > 0) parts.add("The field is missing $missingPitchCount")
            if (missingBenchCount > 0) parts.add("The bench is missing $missingBenchCount")
            if (!hasValidCaptain) parts.add("Select captain (C)")
            if (!hasValidViceCaptain) parts.add("Select Vice (V)")
            if (parts.isEmpty() && hasUnsavedChanges) parts.add("Press Save Team above to save")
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
                    text = "GW$activeGwId POINTS",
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
                        text = if (isViewingCurrentRound) "Live Round Score" else "Draft Squad",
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
                        text = "pts",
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
                    DraftInlineStat("Bench Pts", "$displayedBenchPoints", FplText, Modifier.weight(1f))
                    Box(modifier = Modifier.width(1.dp).height(30.dp).background(FplText.copy(alpha = 0.10f)))
                    DraftInlineStat(
                        label = "Squad Cost",
                        value = "£${String.format(Locale.US, "%.1f", totalSquadCost)}m",
                        valueColor = if (totalSquadCost > MAX_BUDGET) FplPink else FplText,
                        modifier = Modifier.weight(1f)
                    )
                    Box(modifier = Modifier.width(1.dp).height(30.dp).background(FplText.copy(alpha = 0.10f)))
                    DraftInlineStat(
                        label = "In Bank",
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
                text = "Next round (GW$nextGwId)",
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
                text = "Current round (GW$currentGwId)",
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
            text = "اضغط على أي لاعب في الملعب أو الدكة لإتمام التبديل",
            color = FplOrange,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = "Cancel",
            color = FplText,
            fontSize = 12.sp,
            fontWeight = FontWeight.ExtraBold,
            modifier = Modifier.clickable { onCancel() }
        )
    }
}