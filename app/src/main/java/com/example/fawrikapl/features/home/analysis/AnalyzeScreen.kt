package com.example.fawrikapl.features.home.analysis

import android.graphics.Bitmap
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import java.text.NumberFormat
import java.util.Locale

private val BgDark = Color(0xFF0A1417)
private val CardBg = Color(0xFF111F24)
private val CardInnerBg = Color(0xFF16282E)
private val BorderSubtle = Color(0xFF213840)
private val NeonGreen = Color(0xFF00F07A)
private val NeonCyan = Color(0xFF00D2FF)
private val WarningAmber = Color(0xFFFFB020)
private val DangerMagenta = Color(0xFFFF3B8D)
private val TextMuted = Color(0xFF8BA3AB)

@Composable
fun AnalyzeScreen(
    state: AnalyzeUiState,
    onBack: () -> Unit,
    onPlayerClick: (Int) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val tabs = remember { AnalyzeTab.entries }
    val pagerState = rememberPagerState(
        initialPage = 0,
        pageCount = { tabs.size }
    )
    val posterGraphicsLayer = rememberGraphicsLayer()
    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    fun exportPoster(action: (Bitmap) -> Unit) {
        scope.launch {
            try {
                val shareTabIndex = AnalyzeTab.SHARE_CARD.ordinal
                if (pagerState.currentPage != shareTabIndex) {
                    pagerState.animateScrollToPage(shareTabIndex)
                }
                // انتظار إطارين لضمان اكتمال قياس ورسم البوستر داخل GraphicsLayer
                withFrameNanos { }
                withFrameNanos { }

                if (posterGraphicsLayer.size.width <= 0 || posterGraphicsLayer.size.height <= 0) {
                    Toast.makeText(context, "جاري تجهيز البوستر، اضغط مرة أخرى", Toast.LENGTH_SHORT).show()
                    return@launch
                }

                val bitmap = posterGraphicsLayer.toImageBitmap().asAndroidBitmap()
                action(bitmap)
            } catch (e: Exception) {
                android.util.Log.e("AnalyzeScreen", "Failed to export poster", e)
                Toast.makeText(
                    context,
                    "تعذرت المشاركة: ${e.localizedMessage ?: "خطأ غير معروف"}",
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(BgDark)
            .statusBarsPadding()
    ) {
        // Top Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(CardBg)
                    .border(1.dp, BorderSubtle, RoundedCornerShape(12.dp))
            ) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color.White)
            }

            Spacer(Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text("Analyze", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                Text("GW${state.currentGw} • ${state.teamName}", color = TextMuted, fontSize = 12.sp)
            }

            Button(
                onClick = {
                    exportPoster { bmp ->
                        SharePosterHelper.shareBitmap(context, bmp, targetPackage = null)
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = NeonGreen, contentColor = Color(0xFF052113)),
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
            ) {
                Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Share GW${state.currentGw}", fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
        }

        // Filter Tabs
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(CardBg)
                .border(1.dp, BorderSubtle, RoundedCornerShape(14.dp))
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            tabs.forEachIndexed { index, tab ->
                val isSelected = pagerState.currentPage == index
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (isSelected) NeonGreen else Color.Transparent)
                        .clickable {
                            scope.launch { pagerState.animateScrollToPage(index) }
                        }
                        .padding(vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = tab.title,
                        color = if (isSelected) Color(0xFF052113) else TextMuted,
                        fontSize = 11.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        // Swipeable Tab Content
        HorizontalPager(
            state = pagerState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) { page ->
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                when (tabs[page]) {
                    AnalyzeTab.OVERVIEW -> {
                        item { SquadHealthCard(state = state, compact = true, onPlayerClick = onPlayerClick) }
                        item { SeasonRankCard(state = state, compact = true) }
                        item {
                            ShareSummaryBanner(
                                state = state,
                                onOpenShareCard = {
                                    scope.launch {
                                        pagerState.animateScrollToPage(AnalyzeTab.SHARE_CARD.ordinal)
                                    }
                                }
                            )
                        }
                    }

                    AnalyzeTab.HEALTH -> {
                        item { SquadHealthCard(state = state, compact = false, onPlayerClick = onPlayerClick) }
                    }

                    AnalyzeTab.RANK_HISTORY -> {
                        item { SeasonRankCard(state = state, compact = false) }
                        item {
                            Text(
                                "RECENT GAMEWEEKS",
                                color = TextMuted,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(top = 4.dp)
                            )
                        }
                        items(state.rankHistory.reversed()) { gw ->
                            RecentGwRow(gw)
                        }
                    }

                    AnalyzeTab.SHARE_CARD -> {
                        item {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .drawWithContent {
                                        posterGraphicsLayer.record {
                                            this@drawWithContent.drawContent()
                                        }
                                        drawLayer(posterGraphicsLayer)
                                    }
                            ) {
                                ShareableGwPoster(state = state)
                            }
                        }
                        item {
                            Button(
                                onClick = {
                                    exportPoster { bmp ->
                                        SharePosterHelper.saveBitmapToGallery(
                                            context = context,
                                            bitmap = bmp,
                                            fileName = "FPL_GW${state.currentGw}"
                                        )
                                    }
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = CardBg,
                                    contentColor = NeonGreen
                                ),
                                border = BorderStroke(1.dp, NeonGreen.copy(alpha = 0.45f)),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Download,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = "Save to Gallery",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold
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
private fun SquadHealthCard(
    state: AnalyzeUiState,
    compact: Boolean,
    onPlayerClick: (Int) -> Unit = {}
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = CardBg,
        border = BorderStroke(1.dp, BorderSubtle)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("SQUAD HEALTH & FINANCIALS", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)

            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                HealthGaugeRing(score = state.healthScore, label = state.healthLabel, size = 104.dp)

                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    MetricPill("TEAM VALUE", "£${"%.1f".format(state.teamValue)}m", Color.White)
                    MetricPill("SELL VALUE", "£${"%.1f".format(state.sellValue)}m", Color.White)
                    MetricPill("IN BANK", "£${"%.1f".format(state.inBank)}m", NeonGreen)
                }
            }

            if (state.alerts.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    val displayedAlerts = if (compact) state.alerts.take(2) else state.alerts
                    displayedAlerts.forEach { alert ->
                        val accent = if (alert.severity == AlertSeverity.DANGER) DangerMagenta else WarningAmber
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(accent.copy(alpha = 0.12f))
                                .border(1.dp, accent.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
                                .clickable(enabled = alert.playerId > 0) {
                                    onPlayerClick(alert.playerId)
                                }
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.Warning, contentDescription = null, tint = accent, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(8.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(alert.title, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                if (!compact && alert.subtitle.isNotBlank()) {
                                    Text(alert.subtitle, color = TextMuted, fontSize = 11.sp)
                                }
                            }
                            Text(alert.badge, color = accent, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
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
                        Text("CLUB EXPOSURE (MAX 3)", color = TextMuted, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        clubs.forEach { club ->
                            ClubExposureTile(club, modifier = Modifier.fillMaxWidth())
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HealthGaugeRing(score: Int, label: String, size: androidx.compose.ui.unit.Dp) {
    val ringColor = when {
        score >= 80 -> NeonGreen
        score >= 60 -> WarningAmber
        else -> DangerMagenta
    }
    Box(modifier = Modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokeWidth = 10.dp.toPx()
            val inset = strokeWidth / 2
            val arcSize = Size(this.size.width - strokeWidth, this.size.height - strokeWidth)
            drawArc(
                color = Color(0xFF1D333B),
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
            Text("HEALTH", color = ringColor, fontSize = 10.sp, fontWeight = FontWeight.Bold)
            Text(label, color = TextMuted, fontSize = 10.sp)
        }
    }
}

@Composable
private fun MetricPill(label: String, value: String, valueColor: Color) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(CardInnerBg)
            .border(1.dp, BorderSubtle, RoundedCornerShape(10.dp))
            .padding(horizontal = 12.dp, vertical = 7.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, color = TextMuted, fontSize = 11.sp, fontWeight = FontWeight.Medium)
        Text(value, color = valueColor, fontSize = 13.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun ClubExposureTile(club: ClubExposure, modifier: Modifier = Modifier) {
    val fill = (club.count.toFloat() / club.maxLimit.coerceAtLeast(1)).coerceIn(0f, 1f)
    val barColor = if (club.count >= club.maxLimit) NeonGreen else NeonCyan
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(CardInnerBg)
            .border(1.dp, BorderSubtle, RoundedCornerShape(10.dp))
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(club.clubShortName, color = TextMuted, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            Text("${club.count}/${club.maxLimit}", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(5.dp)
                .clip(CircleShape)
                .background(Color(0xFF1F363E))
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

@Composable
private fun SeasonRankCard(state: AnalyzeUiState, compact: Boolean) {
    val numFormat = remember { NumberFormat.getNumberInstance(Locale.US) }
    val isGreenArrow = state.rankDelta >= 0
    val deltaColor = if (isGreenArrow) NeonGreen else DangerMagenta

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = CardBg,
        border = BorderStroke(1.dp, BorderSubtle)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("SEASON RANK", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)

            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    numFormat.format(state.overallRank),
                    color = Color.White,
                    fontSize = 28.sp,
                    fontWeight = FontWeight.ExtraBold
                )
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(deltaColor.copy(alpha = 0.16f))
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    val arrow = if (isGreenArrow) "▲ +" else "▼ "
                    Text(
                        "$arrow${numFormat.format(kotlin.math.abs(state.rankDelta))}",
                        color = deltaColor,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            if (state.rankHistory.size >= 2) {
                RankLineChart(
                    points = state.rankHistory,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(if (compact) 150.dp else 190.dp)
                )
            }

            // Captain Efficiency Bar
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(
                        "Captain Efficiency: ${"%.1f".format(state.captainEfficiency * 100)}%",
                        color = Color.White,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        "${state.captainPointsTotal} / ${state.optimalCaptainPointsTotal} PTS",
                        color = TextMuted,
                        fontSize = 11.sp
                    )
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF1F363E))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(state.captainEfficiency)
                            .fillMaxHeight()
                            .clip(CircleShape)
                            .background(Brush.horizontalGradient(listOf(NeonGreen, NeonCyan)))
                    )
                }
            }
        }
    }
}

@Composable
private fun RankLineChart(points: List<GwRankPoint>, modifier: Modifier = Modifier) {
    val minRank = points.minOf { it.overallRank }
    val maxRank = points.maxOf { it.overallRank }
    val rankSpan = (maxRank - minRank).coerceAtLeast(1)

    Column(modifier = modifier) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) {
            val padTop = 18.dp.toPx()
            val padBottom = 14.dp.toPx()
            val padHoriz = 12.dp.toPx()
            val chartW = size.width - padHoriz * 2
            val chartH = size.height - padTop - padBottom

            // Grid lines
            for (i in 0..3) {
                val y = padTop + (chartH * i / 3f)
                drawLine(
                    color = Color(0xFF1E343C),
                    start = Offset(padHoriz, y),
                    end = Offset(size.width - padHoriz, y),
                    strokeWidth = 1.dp.toPx()
                )
            }

            // Lower overallRank = higher on Y-axis (better rank)
            val coords = points.mapIndexed { idx, pt ->
                val x = padHoriz + (chartW * idx / (points.size - 1).coerceAtLeast(1))
                val normalized = (pt.overallRank - minRank).toFloat() / rankSpan.toFloat()
                val y = padTop + normalized * chartH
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
                lineTo(coords.last().x, padTop + chartH)
                lineTo(coords.first().x, padTop + chartH)
                close()
            }

            drawPath(
                path = fillPath,
                brush = Brush.verticalGradient(
                    colors = listOf(NeonGreen.copy(alpha = 0.28f), Color.Transparent),
                    startY = padTop,
                    endY = padTop + chartH
                )
            )

            drawPath(
                path = linePath,
                color = NeonGreen,
                style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
            )

            // Chip markers + final glowing dot
            points.forEachIndexed { idx, pt ->
                val c = coords[idx]
                if (pt.chipUsed != null) {
                    val chipColor = when (pt.chipUsed) {
                        "WC" -> NeonCyan
                        "TC" -> WarningAmber
                        "BB" -> NeonGreen
                        else -> DangerMagenta
                    }
                    drawCircle(color = chipColor.copy(alpha = 0.25f), radius = 10.dp.toPx(), center = c)
                    drawCircle(color = chipColor, radius = 5.dp.toPx(), center = c)
                }
            }

            val last = coords.last()
            drawCircle(color = NeonGreen.copy(alpha = 0.35f), radius = 10.dp.toPx(), center = last)
            drawCircle(color = NeonGreen, radius = 5.dp.toPx(), center = last)
        }

        // X-axis labels
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("GW${points.first().gw}", color = TextMuted, fontSize = 10.sp)
            if (points.size > 2) {
                Text("GW${points[points.size / 2].gw}", color = TextMuted, fontSize = 10.sp)
            }
            Text("GW${points.last().gw}", color = NeonGreen, fontSize = 10.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun RecentGwRow(gw: GwRankPoint) {
    val numFormat = remember { NumberFormat.getNumberInstance(Locale.US) }
    val deltaColor = if (gw.rankDelta >= 0) NeonGreen else DangerMagenta
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(CardBg)
            .border(1.dp, BorderSubtle, RoundedCornerShape(14.dp))
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text("GW${gw.gw}", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
        Spacer(Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("${gw.gwPoints} PTS", color = NeonGreen, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                if (gw.chipUsed != null) {
                    Text(
                        gw.chipUsed,
                        color = NeonCyan,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(NeonCyan.copy(alpha = 0.15f))
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }
            if (gw.subNote.isNotBlank()) {
                Text(gw.subNote, color = TextMuted, fontSize = 11.sp)
            }
        }
        Column(horizontalAlignment = Alignment.End) {
            Text(numFormat.format(gw.overallRank), color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
            val prefix = if (gw.rankDelta >= 0) "▲ +" else "▼ "
            Text("$prefix${numFormat.format(kotlin.math.abs(gw.rankDelta))}", color = deltaColor, fontSize = 11.sp)
        }
    }
}

@Composable
private fun ShareSummaryBanner(state: AnalyzeUiState, onOpenShareCard: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = CardBg,
        border = BorderStroke(1.5.dp, NeonGreen.copy(alpha = 0.7f)),
        modifier = Modifier.clickable { onOpenShareCard() }
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("GW${state.currentGw} SUMMARY • ${state.gwPoints} PTS", color = NeonGreen, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                Text("Open Card →", color = TextMuted, fontSize = 11.sp)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                MiniStatChip("MVP: ${state.mvpName} (${state.mvpPoints})", Modifier.weight(1f))
                MiniStatChip("Capt: ${state.captainName} (${state.captainGwPoints})", Modifier.weight(1f))
                MiniStatChip("Bench: ${state.benchPoints}", Modifier.weight(0.8f))
            }
        }
    }
}

@Composable
private fun MiniStatChip(text: String, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(CardInnerBg)
            .border(1.dp, BorderSubtle, RoundedCornerShape(10.dp))
            .padding(horizontal = 8.dp, vertical = 7.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(text, color = Color.White, fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun ShareableGwPoster(state: AnalyzeUiState) {
    val numFormat = remember { NumberFormat.getNumberInstance(Locale.US) }
    val deltaColor = if (state.rankDelta >= 0) NeonGreen else DangerMagenta

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = Color(0xFF0D1B1F),
        border = BorderStroke(2.dp, NeonGreen)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(22.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(NeonGreen)
                    .padding(horizontal = 16.dp, vertical = 5.dp)
            ) {
                Text("GW${state.currentGw} SUMMARY", color = Color(0xFF042012), fontSize = 12.sp, fontWeight = FontWeight.ExtraBold)
            }

            Text(state.teamName, color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)

            Row(verticalAlignment = Alignment.Bottom) {
                Text("${state.gwPoints}", color = NeonGreen, fontSize = 60.sp, fontWeight = FontWeight.Black)
                Spacer(Modifier.width(6.dp))
                Text("PTS", color = NeonGreen, fontSize = 22.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(bottom = 10.dp))
            }

            Text("OVERALL RANK", color = TextMuted, fontSize = 11.sp, letterSpacing = 1.sp)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(numFormat.format(state.overallRank), color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold)
                val arrow = if (state.rankDelta >= 0) "▲ +" else "▼ "
                Text(
                    "$arrow${numFormat.format(kotlin.math.abs(state.rankDelta))}",
                    color = deltaColor,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(deltaColor.copy(alpha = 0.16f))
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                PosterStatBox("MVP", "${state.mvpName} (${state.mvpPoints} pts)", state.mvpNote, NeonCyan, Modifier.weight(1f))
                PosterStatBox("CAPTAIN", "${state.captainName} (${state.captainGwPoints} pts)", "x2 Captaincy", WarningAmber, Modifier.weight(1f))
            }

            PosterStatBox("ON BENCH", "${state.benchPoints} pts", "Unused bench points", DangerMagenta, Modifier.fillMaxWidth())
        }
    }
}

@Composable
private fun PosterStatBox(title: String, main: String, sub: String, accent: Color, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(CardInnerBg)
            .border(1.dp, BorderSubtle, RoundedCornerShape(14.dp))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            Icon(Icons.Default.Star, contentDescription = null, tint = accent, modifier = Modifier.size(13.dp))
            Text(title, color = accent, fontSize = 11.sp, fontWeight = FontWeight.Bold)
        }
        Text(main, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold)
        Text(sub, color = TextMuted, fontSize = 11.sp)
    }
}