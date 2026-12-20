package com.fawrika.app.features.home.cards

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Stars
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import com.fawrika.app.core.designsystem.TeamKitIcon
import com.fawrika.app.core.model.MatchStatus
import com.fawrika.app.core.model.PlayerDto
import com.fawrika.app.core.model.TeamDto
import com.fawrika.app.features.home.live.LivePlayerBadgeInfo
import com.fawrika.app.features.home.live.LiveTeamInsights
import com.fawrika.app.core.designsystem.FplCyan
import com.fawrika.app.core.designsystem.FplDarkBg
import com.fawrika.app.core.designsystem.FplGreen
import com.fawrika.app.core.designsystem.FplPink
import com.fawrika.app.core.designsystem.FplSurface
import com.fawrika.app.core.designsystem.FplText
import com.fawrika.app.core.localization.tr
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

fun getUpcomingOpponentText(
    teamId: Int,
    targetGwId: Int,
    fixturesByGw: Map<Int, Map<Int, String>>
): String {
    val gwFixtures = fixturesByGw[targetGwId] ?: return "..."
    return gwFixtures[teamId] ?: "BGW"
}

@Composable
fun FootballPitchView(
    squad: BuiltSquad,
    teamsMap: Map<Int, TeamDto>,
    teamStatuses: Map<Int, MatchStatus>,
    viceCaptainId: Int?,
    currentGwId: Int = 1,
    futureGwOffset: Int = 0,
    activeChip: String? = null,
    fixturesByGw: Map<Int, Map<Int, String>> = emptyMap(),
    liveInsights: LiveTeamInsights? = null,
    modifier: Modifier = Modifier,
    fillAvailableHeight: Boolean = false,
    onPlayerClick: (PlayerDto) -> Unit,
    onPlayerLongClick: ((PlayerDto) -> Unit)? = null
) {

    var isCapturing by remember { mutableStateOf(false) }
    val appContext = LocalContext.current
    val scope = rememberCoroutineScope()

    val pitchGraphicsLayer = rememberGraphicsLayer()

    suspend fun sharePitchBitmap(
        context: Context,
        bitmap: Bitmap,
        gwId: Int
    ) {
        withContext(Dispatchers.IO) {
            try {
                val cacheDir = File(context.cacheDir, "shared_pitch").apply { mkdirs() }
                val imageFile = File(cacheDir, "fawrika_fpl_gw${gwId}_squad.png")

                FileOutputStream(imageFile).use { stream ->
                    bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)
                    stream.flush()
                }

                val contentUri = FileProvider.getUriForFile(
                    context,
                    "${context.packageName}.fileprovider",
                    imageFile
                )

                withContext(Dispatchers.Main) {
                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                        type = "image/png"
                        putExtra(Intent.EXTRA_STREAM, contentUri)
                        putExtra(
                            Intent.EXTRA_TEXT,
                            tr(
                                context,
                                "تشكيلتي للجولة $gwId على تطبيق Fawrika FPL! ⚽🔥",
                                "My GW$gwId squad on Fawrika FPL! ⚽🔥"
                            )
                        )
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    }
                    context.startActivity(
                        Intent.createChooser(
                            shareIntent,
                            tr(context, "مشاركة التشكيلة عبر", "Share Squad via")
                        )
                    )
                }
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                android.util.Log.w("PitchComponents", "Failed to share pitch bitmap", e)
            } finally {
                bitmap.recycle()
            }
        }
    }

    val pitchHeight = if (liveInsights != null && futureGwOffset == 0) 545.dp else 500.dp
    val pitchSizeModifier = if (fillAvailableHeight) {
        modifier.fillMaxWidth()
    } else {
        modifier
            .fillMaxWidth()
            .height(pitchHeight)
    }

    Box(
        modifier = pitchSizeModifier
            .clip(RoundedCornerShape(24.dp))
            .drawWithContent {
                pitchGraphicsLayer.record {
                    this@drawWithContent.drawContent()
                }
                drawLayer(pitchGraphicsLayer)
            }
            .background(Brush.verticalGradient(listOf(Color(0xFF0A7E46), Color(0xFF06552F))))
            .border(2.dp, FplText.copy(alpha = 0.3f), RoundedCornerShape(24.dp))

    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokeColor = FplText.copy(alpha = 0.25f)
            val strokeWidth = 3f

            drawLine(
                strokeColor,
                Offset(0f, size.height / 2),
                Offset(size.width, size.height / 2),
                strokeWidth
            )
            drawCircle(
                strokeColor,
                110f,
                Offset(size.width / 2, size.height / 2),
                style = Stroke(strokeWidth)
            )

            val rectWidth = size.width * 0.56f
            val rectX = (size.width - rectWidth) / 2f

            drawRect(
                strokeColor,
                Offset(rectX, 0f),
                Size(rectWidth, 140f),
                style = Stroke(strokeWidth)
            )
            drawRect(
                strokeColor,
                Offset(rectX, size.height - 140f),
                Size(rectWidth, 140f),
                style = Stroke(strokeWidth)
            )
        }

        if (!activeChip.isNullOrBlank()) {
            ActiveChipPitchBadge(
                chipCode = activeChip,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(start = 10.dp, top = 10.dp)
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(vertical = if (fillAvailableHeight) 10.dp else 14.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            PitchLine(
                players = squad.goalkeepers,
                teamsMap = teamsMap,
                teamStatuses = teamStatuses,
                captainId = squad.captainId,
                viceCaptainId = viceCaptainId,
                captainMultiplier = squad.captainMultiplier,
                showGwPoints = squad.showGwPoints,
                currentGwId = currentGwId,
                futureGwOffset = futureGwOffset,
                fixturesByGw = fixturesByGw,
                liveInsights = liveInsights,
                onPlayerClick = onPlayerClick,
                onPlayerLongClick = onPlayerLongClick
            )
            PitchLine(
                players = squad.defenders,
                teamsMap = teamsMap,
                teamStatuses = teamStatuses,
                captainId = squad.captainId,
                viceCaptainId = viceCaptainId,
                captainMultiplier = squad.captainMultiplier,
                showGwPoints = squad.showGwPoints,
                currentGwId = currentGwId,
                futureGwOffset = futureGwOffset,
                fixturesByGw = fixturesByGw,
                liveInsights = liveInsights,
                onPlayerClick = onPlayerClick,
                onPlayerLongClick = onPlayerLongClick
            )
            PitchLine(
                players = squad.midfielders,
                teamsMap = teamsMap,
                teamStatuses = teamStatuses,
                captainId = squad.captainId,
                viceCaptainId = viceCaptainId,
                captainMultiplier = squad.captainMultiplier,
                showGwPoints = squad.showGwPoints,
                currentGwId = currentGwId,
                futureGwOffset = futureGwOffset,
                fixturesByGw = fixturesByGw,
                liveInsights = liveInsights,
                onPlayerClick = onPlayerClick,
                onPlayerLongClick = onPlayerLongClick
            )
            PitchLine(
                players = squad.forwards,
                teamsMap = teamsMap,
                teamStatuses = teamStatuses,
                captainId = squad.captainId,
                viceCaptainId = viceCaptainId,
                captainMultiplier = squad.captainMultiplier,
                showGwPoints = squad.showGwPoints,
                currentGwId = currentGwId,
                futureGwOffset = futureGwOffset,
                fixturesByGw = fixturesByGw,
                liveInsights = liveInsights,
                onPlayerClick = onPlayerClick,
                onPlayerLongClick = onPlayerLongClick
            )
        }

        if (!isCapturing) {
            IconButton(
                onClick = {
                    scope.launch {
                        isCapturing = true
                        delay(60)
                        val imageBitmap = pitchGraphicsLayer.toImageBitmap()
                        isCapturing = false
                        sharePitchBitmap(
                            context = appContext,
                            bitmap = imageBitmap.asAndroidBitmap(),
                            gwId = currentGwId
                        )
                    }
                },
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 14.dp, end = 14.dp)
                    .size(38.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Share,
                    contentDescription = tr("مشاركة تشكيلتي", "Share My Pitch"),
                    tint = FplText,
                    modifier = Modifier.size(30.dp)
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BenchRowView(
    benchPlayers: List<PlayerDto>,
    teamsMap: Map<Int, TeamDto>,
    teamStatuses: Map<Int, MatchStatus>,
    showGwPoints: Boolean,
    viceCaptainId: Int? = null,
    benchTitle: String = tr("دكة البدلاء", "Bench"),
    currentGwId: Int = 1,
    futureGwOffset: Int = 0,
    fixturesByGw: Map<Int, Map<Int, String>> = emptyMap(),
    liveInsights: LiveTeamInsights? = null,
    onPlayerClick: (PlayerDto) -> Unit,
    onPlayerLongClick: ((PlayerDto) -> Unit)? = null
) {
    val hasIncomingSub = liveInsights != null && futureGwOffset == 0 && liveInsights.pendingAutoSubsCount > 0
    val totalBenchPoints = remember(benchPlayers, liveInsights, showGwPoints, futureGwOffset) {
        if (!showGwPoints || futureGwOffset > 0) 0
        else benchPlayers.sumOf { player ->
            liveInsights?.playerInsights?.get(player.id)?.totalLivePoints ?: player.gwPoints
        }
    }
    var showBenchSheet by remember { mutableStateOf(false) }

    // كبسولة مدمجة للدكة تُفتح كـ BottomSheet للحفاظ على الملعب بشاشة واحدة بدون Scroll
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(FplSurface)
            .border(
                width = 1.dp,
                color = if (hasIncomingSub) Color(0xFFFFB703).copy(alpha = 0.65f) else FplText.copy(alpha = 0.12f),
                shape = RoundedCornerShape(18.dp)
            )
            .clickable { showBenchSheet = true }
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(if (hasIncomingSub) Color(0xFFFFB703) else FplGreen)
            )
            Text(
                text = "$benchTitle (${benchPlayers.size})",
                color = FplText,
                fontSize = 13.sp,
                fontWeight = FontWeight.ExtraBold
            )
            if (hasIncomingSub) {
                Text(
                    text = tr("تبديل تلقائي", "Auto-Sub"),
                    color = Color(0xFF1A1200),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.ExtraBold,
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(Color(0xFFFFB703))
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                )
            }
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (showGwPoints && futureGwOffset == 0) {
                Text(
                    text = tr("$totalBenchPoints ن", "$totalBenchPoints pts"),
                    color = FplGreen,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.ExtraBold,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(FplGreen.copy(alpha = 0.12f))
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                )
            }
            Icon(
                imageVector = Icons.Default.KeyboardArrowUp,
                contentDescription = tr("عرض دكة البدلاء", "Show bench"),
                tint = FplText.copy(alpha = 0.7f),
                modifier = Modifier.size(20.dp)
            )
        }
    }

    if (showBenchSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showBenchSheet = false },
            sheetState = sheetState,
            containerColor = FplSurface,
            contentColor = FplText
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp)
                    .padding(bottom = 24.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "$benchTitle (${benchPlayers.size})",
                            color = FplText,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                        if (hasIncomingSub) {
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = tr("(التبديل التلقائي نشط)", "(Auto-Sub active)"),
                                color = Color(0xFFFFB703),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }
                    if (showGwPoints && futureGwOffset == 0) {
                        Text(
                            text = tr("الإجمالي: $totalBenchPoints ن", "Total: $totalBenchPoints pts"),
                            color = FplGreen,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    benchPlayers.forEach { player ->
                        val team = teamsMap[player.teamId]
                        val fixtureText = if (futureGwOffset > 0) {
                            getUpcomingOpponentText(
                                player.teamId,
                                currentGwId + futureGwOffset,
                                fixturesByGw
                            )
                        } else null

                        PitchPlayerNode(
                            player = player,
                            teamShort = team?.shortName ?: "PL",
                            teamCode = team?.code,
                            matchStatus = teamStatuses[player.teamId] ?: MatchStatus.FINISHED,
                            isCaptain = false,
                            isViceCaptain = player.id == viceCaptainId,
                            showGwPoints = showGwPoints,
                            fixtureLabel = fixtureText,
                            liveBadgeInfo = if (futureGwOffset == 0) liveInsights?.playerInsights?.get(player.id) else null,
                            isBenchSlot = true,
                            onClick = { onPlayerClick(player) },
                            onLongClick = if (onPlayerLongClick != null) {
                                { onPlayerLongClick(player) }
                            } else null
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PitchLine(
    players: List<PlayerDto>,
    teamsMap: Map<Int, TeamDto>,
    teamStatuses: Map<Int, MatchStatus>,
    captainId: Int?,
    viceCaptainId: Int?,
    captainMultiplier: Int = 2,
    showGwPoints: Boolean,
    currentGwId: Int = 1,
    futureGwOffset: Int = 0,
    fixturesByGw: Map<Int, Map<Int, String>> = emptyMap(),
    liveInsights: LiveTeamInsights? = null,
    onPlayerClick: (PlayerDto) -> Unit,
    onPlayerLongClick: ((PlayerDto) -> Unit)? = null
) {
    val isFiveInRow = players.size >= 5

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        players.forEach { player ->
            val team = teamsMap[player.teamId]
            val fixtureText = if (futureGwOffset > 0) {
                getUpcomingOpponentText(player.teamId, currentGwId + futureGwOffset, fixturesByGw)
            } else null

            Box(
                modifier = Modifier.weight(1f),
                contentAlignment = Alignment.Center
            ) {
                PitchPlayerNode(
                    player = player,
                    teamShort = team?.shortName ?: "PL",
                    teamCode = team?.code,
                    matchStatus = teamStatuses[player.teamId] ?: MatchStatus.FINISHED,
                    isCaptain = player.id == captainId,
                    isViceCaptain = player.id == viceCaptainId,
                    showGwPoints = showGwPoints,
                    fixtureLabel = fixtureText,
                    isFiveInRow = isFiveInRow,
                    captainMultiplier = captainMultiplier,
                    liveBadgeInfo = if (futureGwOffset == 0) liveInsights?.playerInsights?.get(player.id) else null,
                    isBenchSlot = false,
                    onClick = { onPlayerClick(player) },
                    onLongClick = if (onPlayerLongClick != null) {
                        { onPlayerLongClick(player) }
                    } else null
                )
            }
        }
    }
}

@Composable
fun ActiveChipPitchBadge(
    chipCode: String,
    modifier: Modifier = Modifier
) {
    val (shortText, labelText, badgeColor, iconVec) = when (chipCode.lowercase()) {
        "3xc" -> Quadruple("3xC", tr("تريبل كابتن", "Triple Cap"), FplPink, Icons.Default.Star)
        "bboost" -> Quadruple("BB", tr("بنش بوست", "Bench Boost"), FplCyan, Icons.Default.Bolt)
        "freehit" -> Quadruple("FH", tr("فري هيت", "Free Hit"), FplGreen, Icons.Default.FlashOn)
        "wildcard" -> Quadruple("WC", tr("وايلد كارد", "Wildcard"), Color(0xFFFFD700), Icons.Default.AutoAwesome)
        else -> Quadruple(chipCode.uppercase(), tr("خاصية نشطة", "Active Chip"), FplGreen, Icons.Default.Stars)
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(FplDarkBg.copy(alpha = 0.88f))
            .border(1.5.dp, badgeColor, RoundedCornerShape(14.dp))
            .padding(horizontal = 8.dp, vertical = 6.dp)
    ) {
        Box(
            modifier = Modifier
                .size(28.dp)
                .clip(CircleShape)
                .background(badgeColor.copy(alpha = 0.2f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = iconVec,
                contentDescription = labelText,
                tint = badgeColor,
                modifier = Modifier.size(16.dp)
            )
        }
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = shortText,
            color = badgeColor,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 11.sp
        )
        Text(
            text = labelText,
            color = FplText.copy(alpha = 0.8f),
            fontWeight = FontWeight.Bold,
            fontSize = 10.sp
        )
    }
}

private data class Quadruple<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun PitchPlayerNode(
    player: PlayerDto,
    teamShort: String,
    teamCode: Int? = null,
    matchStatus: MatchStatus,
    isCaptain: Boolean,
    isViceCaptain: Boolean,
    captainMultiplier: Int = 2,
    showGwPoints: Boolean,
    fixtureLabel: String? = null,
    isFiveInRow: Boolean = false,
    liveBadgeInfo: LivePlayerBadgeInfo? = null,
    isBenchSlot: Boolean = false,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null
) {
    val haptics = LocalHapticFeedback.current
    val rawPoints = if (showGwPoints) {
        liveBadgeInfo?.totalLivePoints ?: player.gwPoints
    } else {
        player.totalPoints
    }
    val displayedPoints = if (showGwPoints && isCaptain) rawPoints * captainMultiplier else rawPoints
    val bottomBadgeText = when {
        fixtureLabel != null -> fixtureLabel
        showGwPoints && matchStatus == MatchStatus.UPCOMING -> tr("لم يلعب", "will play")
        showGwPoints && matchStatus == MatchStatus.LIVE -> tr("$displayedPoints ن •", "$displayedPoints pts •")
        else -> tr("$displayedPoints ن", "$displayedPoints pts")
    }

    val bottomBgColor = when {
        fixtureLabel != null -> Color(0xFFF5F1F8)
        showGwPoints && matchStatus == MatchStatus.LIVE -> Color(0xFFFFF3CD)
        else -> Color(0xFFF5F1F8)
    }

    val cardWidth = if (isFiveInRow) 62.dp else 72.dp

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .width(cardWidth)
            .combinedClickable(
                onClick = onClick,
                onLongClick = if (onLongClick != null) {
                    {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        onLongClick()
                    }
                } else null
            )
            .padding(1.dp)
    ) {
        // 1. المربع العلوي المقصوص خلف التيشيرت
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 3.dp)
                .height(46.dp)
                .clip(RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp))
                .background(Color.Black.copy(alpha = 0.22f))
                .clipToBounds()
        ) {
            TeamKitIcon(
                teamCode = teamCode,
                teamShort = teamShort,
                isGoalkeeper = player.position == 1,
                modifier = Modifier
                    .size(52.dp)
                    .align(Alignment.BottomCenter)
                    .offset(y = 11.dp)
            )

            val badgeText = when {
                isCaptain && captainMultiplier >= 3 -> "3C"
                isCaptain -> "C"
                isViceCaptain -> "V"
                else -> null
            }

            badgeText?.let { badge ->
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(3.dp)
                        .size(14.dp)
                        .clip(CircleShape)
                        .background(FplSurface),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = badge,
                        color = FplText,
                        fontSize = if (badge.length > 1) 8.sp else 10.sp,
                        lineHeight = 9.sp,
                        fontWeight = FontWeight.ExtraBold,
                        textAlign = TextAlign.Center,
                        style = TextStyle(
                            platformStyle = PlatformTextStyle(
                                includeFontPadding = false
                            )
                        ),
                        modifier = Modifier.offset(y = (-0.5).dp)
                    )
                }
            }
        }

        // 2. الكارت السفلي المزدوج (الاسم والنقاط/الخصم)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .offset(y = (-2).dp)
                .clip(RoundedCornerShape(6.dp))
                .border(0.5.dp, Color.Black.copy(alpha = 0.12f), RoundedCornerShape(6.dp))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(FplSurface)
                    .padding(horizontal = 2.dp, vertical = 0.5.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = player.name,
                    color = FplText,
                    fontSize = if (isFiveInRow) 9.sp else 10.sp,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center
                )
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(0.6.dp)
                    .background(Color(0xFFE2DCE7))
            )

            val inlineBonus = if (showGwPoints) (liveBadgeInfo?.pendingBonus ?: 0) else 0
            if (inlineBonus > 0) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .background(bottomBgColor)
                            .padding(horizontal = 1.dp, vertical = 0.5.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = bottomBadgeText,
                            color = Color(0xFF25082B),
                            fontSize = if (isFiveInRow) 8.5.sp else 9.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1,
                            overflow = TextOverflow.Clip,
                            textAlign = TextAlign.Center
                        )
                    }
                    Box(
                        modifier = Modifier
                            .background(com.fawrika.app.core.designsystem.FplGold)
                            .padding(horizontal = if (isFiveInRow) 3.dp else 4.dp, vertical = 0.5.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "+${inlineBonus}B",
                            color = Color(0xFF1A1200),
                            fontSize = if (isFiveInRow) 8.sp else 8.5.sp,
                            fontWeight = FontWeight.Black,
                            maxLines = 1,
                            overflow = TextOverflow.Clip,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(bottomBgColor)
                        .padding(horizontal = 1.dp, vertical = 0.5.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = bottomBadgeText,
                        color = Color(0xFF25082B),
                        fontSize = if (isFiveInRow) 8.5.sp else 9.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        overflow = TextOverflow.Clip,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }

        // 3. شارة Auto-Sub فقط أسفل كارت اللاعب (البونص أصبح مدمجاً داخل شريط النقاط)
        val liveBadgeSpec = if (showGwPoints && liveBadgeInfo != null) {
            when {
                isBenchSlot && liveBadgeInfo.isAutoSubbedIn -> {
                    Triple(tr("→ سيدخل", "→ COMING ON"), Color(0xFFFFB703), Color(0xFF1A1200))
                }
                !isBenchSlot && liveBadgeInfo.isAutoSubbedOut -> {
                    Triple(tr("تبديل تلقائي", "Auto-Sub"), Color(0xFFFFB703), Color(0xFF1A1200))
                }
                else -> null
            }
        } else {
            null
        }

        if (liveBadgeSpec != null) {
            val (pillText, pillBg, pillTextColor) = liveBadgeSpec
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 2.dp)
                    .clip(RoundedCornerShape(5.dp))
                    .background(pillBg)
                    .padding(horizontal = 3.dp, vertical = 1.5.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = pillText,
                    color = pillTextColor,
                    fontSize = if (isFiveInRow) 7.sp else 7.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}