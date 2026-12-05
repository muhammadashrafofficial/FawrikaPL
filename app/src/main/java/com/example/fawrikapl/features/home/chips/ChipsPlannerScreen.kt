// ==========================================
// File: ChipsPlannerScreen.kt
// كارت Home + شاشة مخطط الـchips
// ==========================================

package com.example.fawrikapl.features.home.chips

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.fawrikapl.core.designsystem.EmptyState
import com.example.fawrikapl.core.designsystem.FplHomeSkeleton
import com.example.fawrikapl.core.designsystem.bottomBarContentPadding
import com.example.fawrikapl.core.localization.AppStrings
import com.example.fawrikapl.core.localization.LocalAppStrings
import com.example.fawrikapl.ui.theme.FplCyan
import com.example.fawrikapl.ui.theme.FplGreen
import com.example.fawrikapl.ui.theme.FplOrange
import com.example.fawrikapl.ui.theme.FplPink
import com.example.fawrikapl.ui.theme.FplPurple
import com.example.fawrikapl.ui.theme.FplSurface
import com.example.fawrikapl.ui.theme.FplText

private fun ChipType.fullName(s: AppStrings) = when (this) {
    ChipType.WILDCARD -> s.chipWildcard
    ChipType.FREE_HIT -> s.chipFreeHit
    ChipType.BENCH_BOOST -> s.chipBenchBoost
    ChipType.TRIPLE_CAPTAIN -> s.chipTripleCaptain
}

private fun ChipType.shortName(s: AppStrings) = when (this) {
    ChipType.WILDCARD -> s.chipShortWildcard
    ChipType.FREE_HIT -> s.chipShortFreeHit
    ChipType.BENCH_BOOST -> s.chipShortBenchBoost
    ChipType.TRIPLE_CAPTAIN -> s.chipShortTripleCaptain
}

private fun ChipReason.localized(s: AppStrings): String = when (kind) {
    ReasonKind.DOUBLE_PLAYERS -> s.chipReasonDoubles(a)
    ReasonKind.BENCH_ALL_PLAY -> s.chipReasonBenchAll
    ReasonKind.BENCH_SOME_BLANK -> s.chipReasonBenchSome(a)
    ReasonKind.BLANK_PLAYERS -> s.chipReasonBlanks(a)
    ReasonKind.CAPTAIN_PICK -> s.chipReasonCaptain(text, a)
    ReasonKind.HARD_RUN -> s.chipReasonHardRun(a)
    ReasonKind.USE_BEFORE_DEADLINE -> s.chipReasonDeadline(a)
}

// ------------------------------------------------------------------
// كارت الـHome
// ------------------------------------------------------------------
@Composable
fun ChipsPlannerHomeCard(
    state: ChipsPlanState,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    val ready = (state as? ChipsPlanState.Ready)?.plan
    val best = ready?.bestOverall
    val subtitle = when {
        best != null -> strings.chipHomeCardSubtitleBest(best.first.fullName(strings), best.second.gw)
        else -> strings.chipHomeCardSubtitleShort
    }
    val footer = ready?.let { strings.chipHomeCardChipsLeft(it.chipsLeftNow) }

    Column(
        modifier = modifier
            .height(132.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(FplSurface)
            .border(BorderStroke(1.5.dp, FplCyan.copy(alpha = 0.6f)), RoundedCornerShape(18.dp))
            .clickable { onClick() }
            .padding(horizontal = 12.dp, vertical = 11.dp),
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(CircleShape)
                    .background(FplCyan.copy(alpha = 0.18f))
                    .border(1.dp, FplCyan, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Default.Star, contentDescription = null, tint = FplCyan, modifier = Modifier.size(16.dp))
            }
            Spacer(modifier = Modifier.weight(1f))
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = FplCyan.copy(alpha = 0.85f),
                modifier = Modifier.size(18.dp)
            )
        }
        Text(
            text = strings.chipHomeCardTitle,
            color = FplCyan,
            fontSize = 9.sp,
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = 0.8.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = subtitle,
            color = FplText,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            lineHeight = 15.sp,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(modifier = Modifier.weight(1f))
        if (footer != null) {
            Text(
                text = footer,
                color = FplText.copy(alpha = 0.65f),
                fontSize = 10.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

// ------------------------------------------------------------------
// الشاشة الكاملة
// ------------------------------------------------------------------
@Composable
fun ChipsPlannerScreen(
    state: ChipsPlanState,
    onRetry: () -> Unit,
    onBack: () -> Unit
) {
    val strings = LocalAppStrings.current

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(FplSurface)
                    .border(1.dp, FplText.copy(alpha = 0.15f), CircleShape)
            ) {
                Icon(
                    Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = strings.chipBack,
                    tint = FplText
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = strings.chipsPlannerTitle,
                    color = FplCyan,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    text = strings.chipsPlannerSubtitle,
                    color = FplText.copy(alpha = 0.6f),
                    fontSize = 12.sp
                )
            }
            if (state is ChipsPlanState.Ready) {
                Surface(
                    color = FplSurface,
                    shape = RoundedCornerShape(50),
                    border = BorderStroke(1.dp, FplGreen.copy(alpha = 0.4f))
                ) {
                    Text(
                        text = strings.chipsLeft(state.plan.chipsLeftNow),
                        color = FplGreen,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                    )
                }
            }
        }

        when (state) {
            ChipsPlanState.Loading -> FplHomeSkeleton()
            ChipsPlanState.NeedTeam -> EmptyState(
                icon = Icons.Default.Star,
                title = strings.chipNeedTeam
            )
            ChipsPlanState.Error -> EmptyState(
                icon = Icons.Default.Refresh,
                title = strings.chipLoadError,
                actionLabel = strings.chipRetry,
                onAction = onRetry
            )
            is ChipsPlanState.Ready -> ChipsPlannerContent(plan = state.plan)
        }
    }
}

@Composable
private fun ChipsPlannerContent(plan: ChipsPlan) {
    val strings = LocalAppStrings.current
    var selected by remember(plan) {
        mutableStateOf(plan.bestOverall?.first ?: plan.availableNow.firstOrNull() ?: ChipType.BENCH_BOOST)
    }
    val rec = plan.best[selected]
    val usedThisHalf = selected !in plan.availableNow

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp)
            .padding(bottom = bottomBarContentPadding()),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // اختيار الـchip
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
            ChipType.entries.forEach { chip ->
                val isSel = chip == selected
                val isUsed = chip !in plan.availableNow
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (isSel) FplCyan else FplSurface)
                        .border(
                            1.dp,
                            if (isSel) Color.Transparent else FplText.copy(alpha = 0.12f),
                            RoundedCornerShape(12.dp)
                        )
                        .clickable { selected = chip }
                        .padding(vertical = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = chip.shortName(strings),
                        color = if (isSel) FplPurple else FplText.copy(alpha = if (isUsed) 0.4f else 0.8f),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        // كارت الترشيح
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(FplSurface)
                .border(BorderStroke(1.5.dp, FplCyan.copy(alpha = 0.5f)), RoundedCornerShape(18.dp))
                .padding(16.dp)
        ) {
            if (rec != null) {
                Row(verticalAlignment = Alignment.Top) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = strings.chipRecommended,
                            color = FplCyan,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            text = strings.chipRecommendedIn(selected.fullName(strings), rec.gw),
                            color = FplText,
                            fontSize = 19.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text(text = strings.chipGwWord, color = FplText.copy(alpha = 0.5f), fontSize = 11.sp)
                        Text(
                            text = "${rec.gw}",
                            color = FplCyan,
                            fontSize = 32.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (rec.estPoints > 0) {
                        Pill(text = strings.chipEstPoints(rec.estPoints), color = FplGreen)
                    }
                    Pill(text = strings.chipScoreLabel(rec.score), color = FplCyan)
                }
            } else {
                Text(
                    text = if (usedThisHalf) strings.chipUsedExplain else strings.chipNoRecommendation,
                    color = FplText.copy(alpha = 0.8f),
                    fontSize = 13.sp,
                    textAlign = TextAlign.Start
                )
            }
        }

        // رسم الجولات
        Text(
            text = strings.chipNextGwsTitle(plan.horizon.size),
            color = FplText,
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold
        )
        GwBarsCard(plan = plan, highlightGw = rec?.gw)

        // الأسباب
        if (rec != null && rec.reasons.isNotEmpty()) {
            Text(
                text = strings.chipWhyTitle(rec.gw),
                color = FplText,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold
            )
            rec.reasons.forEach { reason ->
                val warn = reason.kind == ReasonKind.BENCH_SOME_BLANK ||
                        reason.kind == ReasonKind.USE_BEFORE_DEADLINE ||
                        reason.kind == ReasonKind.HARD_RUN
                val c = if (warn) FplOrange else FplGreen
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(FplSurface)
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(24.dp)
                            .clip(CircleShape)
                            .background(c.copy(alpha = 0.18f))
                            .border(1.dp, c, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(text = if (warn) "!" else "✓", color = c, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold)
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(text = reason.localized(strings), color = FplText, fontSize = 13.sp)
                }
            }
        }

        Text(
            text = strings.chipDisclaimer,
            color = FplText.copy(alpha = 0.45f),
            fontSize = 11.sp
        )
    }
}

@Composable
private fun Pill(text: String, color: Color) {
    Surface(
        color = color.copy(alpha = 0.15f),
        shape = RoundedCornerShape(50),
        border = BorderStroke(1.dp, color.copy(alpha = 0.55f))
    ) {
        Text(
            text = text,
            color = color,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
        )
    }
}

@Composable
private fun GwBarsCard(plan: ChipsPlan, highlightGw: Int?) {
    val strings = LocalAppStrings.current
    val maxFixtures = (plan.horizon.maxOfOrNull { it.squadFixtures } ?: 15).coerceAtLeast(15)
    val chartHeight = 120.dp

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(FplSurface)
            .padding(14.dp)
    ) {
        Text(
            text = strings.chipFixturesForSquad,
            color = FplText.copy(alpha = 0.55f),
            fontSize = 11.sp
        )
        Spacer(modifier = Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            plan.horizon.forEach { info ->
                val isHighlight = info.gw == highlightGw
                val barColor = when {
                    isHighlight -> FplCyan
                    info.isBlankGw -> FplPink
                    else -> FplCyan.copy(alpha = 0.35f)
                }
                val fraction = info.squadFixtures.toFloat() / maxFixtures.toFloat()
                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(modifier = Modifier.height(chartHeight), contentAlignment = Alignment.BottomCenter) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Bottom) {
                            Text(
                                text = "${info.squadFixtures}",
                                color = FplText.copy(alpha = if (isHighlight) 1f else 0.7f),
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(3.dp))
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height((chartHeight - 18.dp) * fraction)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(barColor)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "${info.gw}",
                        color = if (isHighlight) FplCyan else FplText.copy(alpha = 0.6f),
                        fontSize = 11.sp,
                        fontWeight = if (isHighlight) FontWeight.ExtraBold else FontWeight.Normal
                    )
                    val tag = when {
                        info.gw == plan.startGw -> strings.chipTagNow to FplGreen
                        info.isDoubleGw -> strings.chipTagDouble to FplCyan
                        info.isBlankGw -> strings.chipTagBlank to FplPink
                        else -> null
                    }
                    Text(
                        text = tag?.first ?: " ",
                        color = tag?.second ?: Color.Transparent,
                        fontSize = 8.5.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                }
            }
        }
    }
}
