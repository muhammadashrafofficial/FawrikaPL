package com.fawrika.app.features.planner

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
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
import com.fawrika.app.core.designsystem.rememberSmoothPagerFlingBehavior
import com.fawrika.app.core.localization.tr
import com.fawrika.app.core.model.PlayerDto
import java.util.Locale
import kotlin.math.absoluteValue

internal fun formatMoneyTenths(tenths: Int): String =
    String.format(Locale.US, "£%.1fm", tenths / 10.0)

internal fun formatPoints(v: Double): String =
    String.format(Locale.US, "%.1f", v)

@Composable
internal fun PlannerHeader(
    hasAnyPlanChanges: Boolean,
    onResetAll: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = tr("مخطط التشكيلة", "FPL PLANNER"),
            color = FplText,
            fontSize = 19.sp,
            fontWeight = FontWeight.Black,
            letterSpacing = 0.6.sp
        )

        if (hasAnyPlanChanges) {
            PlannerPillButton(
                label = tr("إعادة الكل", "Reset All"),
                accent = FplPink,
                onClick = onResetAll
            )
        }
    }
}

@Composable
internal fun PlannerGwCarousel(
    timeline: List<ResolvedGwState>,
    pagerState: PagerState,
    onSelectPage: (Int) -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        HorizontalPager(
            state = pagerState,
            contentPadding = PaddingValues(horizontal = 42.dp),
            pageSpacing = 10.dp,
            beyondViewportPageCount = 1,
            flingBehavior = rememberSmoothPagerFlingBehavior(pagerState),
            modifier = Modifier.fillMaxWidth()
        ) { page ->
            val gwState = timeline[page]
            val pageOffset = ((pagerState.currentPage - page) + pagerState.currentPageOffsetFraction).absoluteValue
            val isCentered = pageOffset < 0.35f
            val scale = 1f - (pageOffset.coerceIn(0f, 1f) * 0.06f)
            val alpha = 1f - (pageOffset.coerceIn(0f, 1f) * 0.42f)

            val deltaVsBaseline = gwState.totalProjectedXPts - gwState.baselineProjectedXPts
            val transferCount = gwState.transfers.size

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .graphicsLayer {
                        scaleX = scale
                        scaleY = scale
                        this.alpha = alpha
                    }
                    .clip(RoundedCornerShape(16.dp))
                    .background(if (isCentered) FplSurface else FplSurface.copy(alpha = 0.72f))
                    .border(
                        width = if (isCentered) 1.2.dp else 1.dp,
                        color = when {
                            isCentered && gwState.hasExplicitActions -> FplCyan.copy(alpha = 0.65f)
                            isCentered -> FplText.copy(alpha = 0.16f)
                            else -> FplText.copy(alpha = 0.07f)
                        },
                        shape = RoundedCornerShape(16.dp)
                    )
                    .clickable { if (page != pagerState.currentPage) onSelectPage(page) }
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = tr("الجولة ${gwState.gw}", "GW ${gwState.gw}"),
                        color = FplText.copy(alpha = 0.75f),
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 0.5.sp
                    )

                    if (transferCount > 0) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(FplGreen)
                                .padding(horizontal = 8.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = tr(
                                    if (transferCount == 1) "صفقة 1" else "$transferCount صفقات",
                                    if (transferCount == 1) "1 TRANSFER" else "$transferCount TRANSFERS"
                                ),
                                color = Color.White,
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.Black
                            )
                        }
                    } else if (gwState.hasExplicitActions) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(FplCyan.copy(alpha = 0.18f))
                                .border(0.8.dp, FplCyan.copy(alpha = 0.5f), RoundedCornerShape(50))
                                .padding(horizontal = 8.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = tr("معدّلة", "EDITED"),
                                color = FplCyan,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    } else {
                        Text(
                            text = "${gwState.freeTransfersAvailable} FT",
                            color = FplCyan.copy(alpha = 0.85f),
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom
                ) {
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text(
                            text = formatPoints(gwState.totalProjectedXPts),
                            color = FplText,
                            fontSize = 23.sp,
                            fontWeight = FontWeight.Black,
                            lineHeight = 24.sp
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "xPts",
                            color = FplText.copy(alpha = 0.58f),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(bottom = 2.dp)
                        )
                    }

                    if (deltaVsBaseline.absoluteValue > 0.05) {
                        val isPositive = deltaVsBaseline > 0
                        val sign = if (isPositive) "+" else ""
                        Text(
                            text = "$sign${formatPoints(deltaVsBaseline)}",
                            color = if (isPositive) FplGreen else FplPink,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    } else if (gwState.hitPoints > 0) {
                        Text(
                            text = "-${gwState.hitPoints} pts",
                            color = FplOrange,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            }
        }

        // نقاط مؤشر الجولات
        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            timeline.forEachIndexed { idx, gwState ->
                val isSelected = idx == pagerState.currentPage
                val dotColor by animateColorAsState(
                    targetValue = when {
                        isSelected -> FplCyan
                        gwState.hasExplicitActions -> FplGreen.copy(alpha = 0.7f)
                        else -> FplText.copy(alpha = 0.22f)
                    },
                    animationSpec = tween(180),
                    label = "gwDotColor"
                )
                Box(
                    modifier = Modifier
                        .size(width = if (isSelected) 16.dp else 6.dp, height = 6.dp)
                        .clip(CircleShape)
                        .background(dotColor)
                        .clickable { onSelectPage(idx) }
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
    onIncrementFreeTransfers: () -> Unit,
    onResetGw: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // البنك
        MetricChipContainer(modifier = Modifier.weight(1.1f)) {
            Text(
                text = tr("البنك", "Bank"),
                color = FplText.copy(alpha = 0.58f),
                fontSize = 10.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = formatMoneyTenths(activeState.bankAfterTenths),
                color = if (activeState.overBudget) FplPink else FplGreen,
                fontSize = 12.sp,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 1
            )
        }

        // التحويلات المجانية
        MetricChipContainer(modifier = Modifier.weight(1.35f)) {
            Text(
                text = "FT",
                color = FplText.copy(alpha = 0.58f),
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.width(4.dp))
            if (isFirstGw) {
                MiniStepper("−", enabled = baseFreeTransfers > 0, onClick = onDecrementFreeTransfers)
                Text(
                    text = "${activeState.freeTransfersAvailable}",
                    color = FplCyan,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Black,
                    modifier = Modifier.padding(horizontal = 6.dp)
                )
                MiniStepper(
                    "+",
                    enabled = baseFreeTransfers < MAX_PLANNER_FREE_TRANSFERS,
                    onClick = onIncrementFreeTransfers
                )
            } else {
                Text(
                    text = "${activeState.freeTransfersAvailable}",
                    color = FplCyan,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Black
                )
            }
        }

        // الخصم (Hits)
        MetricChipContainer(modifier = Modifier.weight(0.95f)) {
            Text(
                text = tr("خصم", "Hits"),
                color = FplText.copy(alpha = 0.58f),
                fontSize = 10.sp,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = if (activeState.hitPoints == 0) "0" else "-${activeState.hitPoints}",
                color = if (activeState.hitPoints == 0) FplText else FplOrange,
                fontSize = 12.sp,
                fontWeight = FontWeight.ExtraBold
            )
        }

        // زر إعادة ضبط الجولة الحالية
        if (activeState.hasExplicitActions) {
            Box(
                modifier = Modifier
                    .height(34.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(FplSurface)
                    .border(1.dp, FplCyan.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
                    .clickable { onResetGw() }
                    .padding(horizontal = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Refresh,
                    contentDescription = tr("إعادة الجولة", "Reset GW"),
                    tint = FplCyan,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

@Composable
private fun MetricChipContainer(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Row(
        modifier = modifier
            .height(34.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(FplSurface)
            .border(1.dp, FplText.copy(alpha = 0.10f), RoundedCornerShape(10.dp))
            .padding(horizontal = 8.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        content()
    }
}

/**
 * شريط الإجراءات العائم المباشر فوق اللاعب المختار (بدون BottomSheet يغطي الملعب).
 */
@Composable
internal fun PlannerInlineActionBar(
    playerName: String,
    isStarter: Boolean,
    isCaptain: Boolean,
    isViceCaptain: Boolean,
    onSubClick: () -> Unit,
    onTransferClick: () -> Unit,
    onCaptainClick: () -> Unit,
    onViceCaptainClick: () -> Unit,
    onStatsClick: () -> Unit,
    onDismiss: () -> Unit
) {
    Surface(
        color = FplSurface.copy(alpha = 0.96f),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.2.dp, FplCyan.copy(alpha = 0.85f)),
        shadowElevation = 10.dp,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 6.dp, vertical = 2.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = playerName,
                    color = FplCyan,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = tr("إغلاق", "Close"),
                    tint = FplText.copy(alpha = 0.65f),
                    modifier = Modifier
                        .size(16.dp)
                        .clickable { onDismiss() }
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                InlineActionChip(
                    label = tr("تبديل", "Sub"),
                    icon = Icons.Default.SwapVert,
                    accent = FplCyan,
                    modifier = Modifier.weight(1f),
                    onClick = onSubClick
                )
                InlineActionChip(
                    label = tr("انتقال", "Transfer"),
                    icon = Icons.Default.SwapHoriz,
                    accent = FplGreen,
                    modifier = Modifier.weight(1.1f),
                    onClick = onTransferClick
                )
                if (isStarter) {
                    InlineTextBadgeActionChip(
                        badge = "C",
                        label = tr("كابتن", "Cap"),
                        isActive = isCaptain,
                        accent = FplGreen,
                        modifier = Modifier.weight(0.85f),
                        onClick = onCaptainClick
                    )
                    InlineTextBadgeActionChip(
                        badge = "V",
                        label = tr("نائب", "Vice"),
                        isActive = isViceCaptain,
                        accent = FplCyan,
                        modifier = Modifier.weight(0.85f),
                        onClick = onViceCaptainClick
                    )
                }
                InlineActionChip(
                    label = tr("بيانات", "Stats"),
                    icon = Icons.Default.BarChart,
                    accent = FplText.copy(alpha = 0.85f),
                    modifier = Modifier.weight(0.95f),
                    onClick = onStatsClick
                )
            }
        }
    }
}

@Composable
private fun InlineActionChip(
    label: String,
    icon: ImageVector,
    accent: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Row(
        modifier = modifier
            .height(30.dp)
            .clip(RoundedCornerShape(9.dp))
            .background(accent.copy(alpha = 0.13f))
            .border(0.8.dp, accent.copy(alpha = 0.42f), RoundedCornerShape(9.dp))
            .clickable { onClick() }
            .padding(horizontal = 4.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = accent,
            modifier = Modifier.size(13.dp)
        )
        Spacer(modifier = Modifier.width(3.dp))
        Text(
            text = label,
            color = FplText,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun InlineTextBadgeActionChip(
    badge: String,
    label: String,
    isActive: Boolean,
    accent: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Row(
        modifier = modifier
            .height(30.dp)
            .clip(RoundedCornerShape(9.dp))
            .background(if (isActive) accent else accent.copy(alpha = 0.13f))
            .border(0.8.dp, accent.copy(alpha = if (isActive) 1f else 0.45f), RoundedCornerShape(9.dp))
            .clickable { onClick() }
            .padding(horizontal = 4.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = badge,
            color = if (isActive) Color.White else accent,
            fontSize = 10.5.sp,
            fontWeight = FontWeight.Black
        )
        Spacer(modifier = Modifier.width(2.dp))
        Text(
            text = label,
            color = if (isActive) Color.White else FplText,
            fontSize = 9.5.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis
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
                text = tr("اضغط على لاعب مميّز بالأخضر لتبديله مع $sourceName", "Tap a green-highlighted player to swap with $sourceName"),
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
internal fun PlannerTransfersListContent(
    activeGw: Int,
    transfers: List<PlannedTransfer>,
    playersById: Map<Int, PlayerDto>,
    totalHitsAcrossPlan: Int,
    onRemoveTransfer: (PlannedTransfer) -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (totalHitsAcrossPlan > 0) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                Text(
                    text = tr("إجمالي الخصم عبر الخطة: -$totalHitsAcrossPlan نقطة", "Total Plan Hits: -$totalHitsAcrossPlan pts"),
                    color = FplOrange,
                    fontWeight = FontWeight.Bold,
                    fontSize = 10.5.sp
                )
            }
        }

        if (transfers.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(FplDarkBg.copy(alpha = 0.7f))
                    .padding(horizontal = 12.dp, vertical = 14.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = tr(
                        "لا توجد صفقات مخططة للجولة $activeGw بعد — اضغط على أي لاعب في الملعب ثم اختر (انتقال).",
                        "No planned transfers for GW$activeGw yet — tap any player on the pitch and choose Transfer."
                    ),
                    color = FplText.copy(alpha = 0.58f),
                    fontSize = 11.sp
                )
            }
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
                            .border(0.8.dp, FplText.copy(alpha = 0.08f), RoundedCornerShape(12.dp))
                            .padding(horizontal = 10.dp, vertical = 9.dp),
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
                                color = FplText.copy(alpha = 0.68f),
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = tr("إزالة الانتقال", "Remove transfer"),
                                tint = FplText.copy(alpha = 0.65f),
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
private fun MiniStepper(symbol: String, enabled: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(20.dp)
            .clip(CircleShape)
            .background(FplText.copy(alpha = 0.12f))
            .clickable(enabled = enabled) { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = symbol,
            color = FplText.copy(alpha = if (enabled) 1f else 0.3f),
            fontSize = 12.sp,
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
