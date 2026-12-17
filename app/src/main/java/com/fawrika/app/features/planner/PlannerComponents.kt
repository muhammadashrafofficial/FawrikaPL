package com.fawrika.app.features.planner

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fawrika.app.core.designsystem.FplCyan
import com.fawrika.app.core.designsystem.FplDarkBg
import com.fawrika.app.core.designsystem.FplGreen
import com.fawrika.app.core.designsystem.FplOrange
import com.fawrika.app.core.designsystem.FplPink
import com.fawrika.app.core.designsystem.FplPurple
import com.fawrika.app.core.designsystem.FplSurface
import com.fawrika.app.core.designsystem.FplText
import com.fawrika.app.core.localization.tr
import com.fawrika.app.core.model.PlayerDto
import java.util.Locale

internal fun formatMoneyTenths(tenths: Int): String =
    String.format(Locale.US, "£%.1fm", tenths / 10.0)

internal fun formatPoints(v: Double): String =
    String.format(Locale.US, "%.1f", v)

@Composable
internal fun PlannerHeader(
    activeGw: Int,
    hasActiveGwActions: Boolean,
    hasAnyPlanChanges: Boolean,
    onResetGw: () -> Unit,
    onResetAll: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = tr("مخطط التشكيلة", "Squad Planner"),
                color = FplText,
                fontSize = 20.sp,
                fontWeight = FontWeight.ExtraBold
            )
            Text(
                text = tr("جرّب الانتقالات والتبديلات والكابتن للجولات القادمة", "Simulate transfers, subs & captaincy ahead"),
                color = FplText.copy(alpha = 0.6f),
                fontSize = 11.sp
            )
        }

        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            if (hasActiveGwActions) {
                PlannerPillButton(
                    label = tr("إعادة جولة $activeGw", "Reset GW$activeGw"),
                    accent = FplCyan,
                    onClick = onResetGw
                )
            }
            if (hasAnyPlanChanges) {
                PlannerPillButton(
                    label = tr("إعادة الكل", "Reset All"),
                    accent = FplPink,
                    onClick = onResetAll
                )
            }
        }
    }
}

@Composable
internal fun PlannerGwTimelineBar(
    timeline: List<ResolvedGwState>,
    selectedIndex: Int,
    onSelectIndex: (Int) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        timeline.forEachIndexed { idx, gwState ->
            val isSelected = idx == selectedIndex
            val hasChanges = gwState.hasExplicitActions
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .clip(RoundedCornerShape(14.dp))
                    .background(if (isSelected) FplGreen else FplSurface)
                    .border(
                        width = 1.dp,
                        color = when {
                            isSelected -> FplGreen
                            hasChanges -> FplCyan.copy(alpha = 0.7f)
                            else -> FplText.copy(alpha = 0.12f)
                        },
                        shape = RoundedCornerShape(14.dp)
                    )
                    .clickable { onSelectIndex(idx) }
                    .padding(horizontal = 14.dp, vertical = 8.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "GW ${gwState.gw}",
                        color = if (isSelected) FplPurple else FplText,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 12.sp
                    )
                    if (hasChanges) {
                        Spacer(modifier = Modifier.width(5.dp))
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(if (isSelected) FplPurple else FplCyan)
                        )
                    }
                }
                Text(
                    text = "${formatPoints(gwState.totalProjectedXPts)} xPts",
                    color = if (isSelected) FplPurple.copy(alpha = 0.85f) else FplText.copy(alpha = 0.6f),
                    fontWeight = FontWeight.Bold,
                    fontSize = 10.sp
                )
            }
        }
    }
}

@Composable
internal fun PlannerMetricsBar(
    activeState: ResolvedGwState,
    isFirstGw: Boolean,
    baseFreeTransfers: Int,
    onDecrementFreeTransfers: () -> Unit,
    onIncrementFreeTransfers: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(FplSurface)
            .border(1.dp, FplText.copy(alpha = 0.08f), RoundedCornerShape(16.dp))
            .padding(vertical = 10.dp, horizontal = 8.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically
    ) {
        PlannerMetricCell(
            label = tr("البنك", "Bank"),
            value = formatMoneyTenths(activeState.bankAfterTenths),
            valueColor = if (activeState.overBudget) FplPink else FplGreen
        )

        // التحويلات المجانية (قابلة للتعديل في أول جولة أو عرض المتاح في الجولات التالية)
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = tr("تحويلات مجانية", "Free Transfers"),
                color = FplText.copy(alpha = 0.55f),
                fontSize = 10.sp
            )
            if (isFirstGw) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    MiniStepper("−", enabled = baseFreeTransfers > 0, onClick = onDecrementFreeTransfers)
                    Text(
                        text = "${activeState.freeTransfersAvailable}",
                        color = FplCyan,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier.padding(horizontal = 8.dp)
                    )
                    MiniStepper(
                        "+",
                        enabled = baseFreeTransfers < MAX_PLANNER_FREE_TRANSFERS,
                        onClick = onIncrementFreeTransfers
                    )
                }
            } else {
                Text(
                    text = "${activeState.freeTransfersAvailable} FT",
                    color = FplCyan,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }
        }

        PlannerMetricCell(
            label = tr("خصم الجولة", "GW Hit"),
            value = if (activeState.hitPoints == 0) tr("0 نقطة", "0 pts") else tr("-${activeState.hitPoints} نقطة", "-${activeState.hitPoints} pts"),
            valueColor = if (activeState.hitPoints == 0) FplText else FplOrange
        )

        val deltaVsBaseline = activeState.totalProjectedXPts - activeState.baselineProjectedXPts
        PlannerMetricCell(
            label = tr("توقع الجولة", "GW xPts"),
            value = formatPoints(activeState.totalProjectedXPts),
            valueColor = when {
                deltaVsBaseline > 0.05 -> FplGreen
                deltaVsBaseline < -0.05 -> FplPink
                else -> FplText
            }
        )
    }
}

@Composable
internal fun PlannerSwapBanner(
    sourceName: String,
    onCancel: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(FplCyan.copy(alpha = 0.16f))
            .border(1.dp, FplCyan, RoundedCornerShape(12.dp))
            .padding(horizontal = 12.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f)
        ) {
            Icon(
                imageVector = Icons.Default.SwapVert,
                contentDescription = null,
                tint = FplCyan,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = tr("اضغط على لاعب مميّز لتبديله مع $sourceName", "Tap a highlighted player to swap with $sourceName"),
                color = FplText,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Bold
            )
        }
        IconButton(
            onClick = onCancel,
            modifier = Modifier.size(24.dp)
        ) {
            Icon(
                imageVector = Icons.Default.Close,
                contentDescription = tr("إلغاء التبديل", "Cancel swap"),
                tint = FplCyan,
                modifier = Modifier.size(16.dp)
            )
        }
    }
}

@Composable
internal fun PlannerTransfersSummaryCard(
    activeGw: Int,
    transfers: List<PlannedTransfer>,
    playersById: Map<Int, PlayerDto>,
    totalHitsAcrossPlan: Int,
    onRemoveTransfer: (PlannedTransfer) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(FplSurface)
            .border(1.dp, FplText.copy(alpha = 0.08f), RoundedCornerShape(16.dp))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = tr("انتقالات الجولة $activeGw المخططة (${transfers.size})", "GW$activeGw Planned Transfers (${transfers.size})"),
                color = FplText,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 13.sp
            )
            if (totalHitsAcrossPlan > 0) {
                Text(
                    text = tr("إجمالي الخصم: -$totalHitsAcrossPlan نقطة", "Total Hits: -$totalHitsAcrossPlan pts"),
                    color = FplOrange,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp
                )
            }
        }

        if (transfers.isEmpty()) {
            Text(
                text = tr(
                    "اضغط على أي لاعب في الملعب أو الدكة لبيعه أو تبديله أو تعيينه كابتن.",
                    "Tap any player on the pitch or bench to transfer out, substitute, or change captain."
                ),
                color = FplText.copy(alpha = 0.55f),
                fontSize = 11.5.sp
            )
        } else {
            transfers.forEach { move ->
                val outP = playersById[move.outId]
                val inP = playersById[move.inId]
                if (outP != null && inP != null) {
                    val deltaTenths = outP.nowCost - inP.nowCost
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(FplDarkBg)
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                text = outP.name,
                                color = FplPink,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                textDecoration = TextDecoration.LineThrough,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                contentDescription = null,
                                tint = FplCyan,
                                modifier = Modifier
                                    .padding(horizontal = 6.dp)
                                    .size(14.dp)
                            )
                            Text(
                                text = inP.name,
                                color = FplGreen,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            val deltaLabel = when {
                                deltaTenths > 0 -> "+${formatMoneyTenths(deltaTenths)}"
                                deltaTenths < 0 -> "-${formatMoneyTenths(-deltaTenths)}"
                                else -> "£0.0m"
                            }
                            Text(
                                text = deltaLabel,
                                color = FplText.copy(alpha = 0.65f),
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = tr("إزالة الانتقال", "Remove transfer"),
                                tint = FplText.copy(alpha = 0.6f),
                                modifier = Modifier
                                    .size(16.dp)
                                    .clickable { onRemoveTransfer(move) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun PlannerWarningBanner(message: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(FplPink.copy(alpha = 0.14f))
            .border(1.dp, FplPink.copy(alpha = 0.4f), RoundedCornerShape(12.dp))
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text("!", color = FplPink, fontWeight = FontWeight.ExtraBold, fontSize = 14.sp)
        Spacer(modifier = Modifier.width(8.dp))
        Text(text = message, color = FplText, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun PlannerMetricCell(
    label: String,
    value: String,
    valueColor: Color
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, color = FplText.copy(alpha = 0.55f), fontSize = 10.sp)
        Text(value, color = valueColor, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold)
    }
}

@Composable
private fun MiniStepper(symbol: String, enabled: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(22.dp)
            .clip(CircleShape)
            .background(FplText.copy(alpha = 0.1f))
            .clickable(enabled = enabled) { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = symbol,
            color = FplText.copy(alpha = if (enabled) 1f else 0.3f),
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun PlannerPillButton(
    label: String,
    accent: Color,
    onClick: () -> Unit
) {
    Surface(
        color = FplSurface,
        shape = RoundedCornerShape(50),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.55f)),
        modifier = Modifier.clickable { onClick() }
    ) {
        Text(
            text = label,
            color = accent,
            fontSize = 11.sp,
            fontWeight = FontWeight.ExtraBold,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
        )
    }
}
