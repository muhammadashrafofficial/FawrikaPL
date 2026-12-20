package com.fawrika.app.features.planner

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Canvas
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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fawrika.app.core.designsystem.FdrPalette
import com.fawrika.app.core.designsystem.FplCyan
import com.fawrika.app.core.designsystem.FplDarkBg
import com.fawrika.app.core.designsystem.FplGreen
import com.fawrika.app.core.designsystem.FplPurple
import com.fawrika.app.core.designsystem.FplSurface
import com.fawrika.app.core.designsystem.FplText
import com.fawrika.app.core.designsystem.TeamKitIcon
import com.fawrika.app.core.localization.tr
import com.fawrika.app.core.model.FixtureDto
import com.fawrika.app.core.model.PlayerDto
import com.fawrika.app.core.model.TeamDto

private val PitchBaseDark = Color(0xFF143827)
private val PitchStripeLight = Color(0xFF1A4631)
private val PitchLineColor = Color(0x3DFFFFFF)
private val PitchCardBg = Color(0xDC121B1D)
private val DockCardBg = Color(0xFF171326)

@Composable
internal fun InteractivePlannerPitch(
    gwState: ResolvedGwState,
    playersById: Map<Int, PlayerDto>,
    teamsMap: Map<Int, TeamDto>,
    fixtures: List<FixtureDto>,
    selectedPlayerId: Int?,
    subSourcePlayerId: Int?,
    validSwapTargets: Set<Int>,
    bottomDockTab: Int,
    totalHitsAcrossPlan: Int,
    onSelectBottomDockTab: (Int) -> Unit,
    onPlayerTap: (Int) -> Unit,
    onStartSubstitute: (Int) -> Unit,
    onOpenTransferPicker: (Int) -> Unit,
    onMakeCaptain: (Int) -> Unit,
    onMakeViceCaptain: (Int) -> Unit,
    onViewProfile: (PlayerDto) -> Unit,
    onDismissSelection: () -> Unit,
    onRemoveTransfer: (PlannedTransfer) -> Unit
) {
    val starters = remember(gwState.squadIds, playersById) {
        gwState.squadIds.take(11).mapNotNull { playersById[it] }
    }
    val bench = remember(gwState.squadIds, playersById) {
        gwState.squadIds.drop(11).mapNotNull { playersById[it] }
    }
    val rows = remember(starters) {
        listOf(
            starters.filter { it.position == 1 },
            starters.filter { it.position == 2 },
            starters.filter { it.position == 3 },
            starters.filter { it.position == 4 }
        ).filter { it.isNotEmpty() }
    }

    val selectedPlayer = selectedPlayerId?.let { playersById[it] }
    val isSelectedOnBench = selectedPlayerId != null && bench.any { it.id == selectedPlayerId }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(DockCardBg)
            .border(1.dp, FplText.copy(alpha = 0.10f), RoundedCornerShape(20.dp))
    ) {
        // 1. الملعب المسطح العصري بطبقات العشب والخطوط الحادة
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        listOf(Color(0xFF173F2C), PitchBaseDark, Color(0xFF102E20))
                    )
                )
        ) {
            Canvas(modifier = Modifier.matchParentSize()) {
                val stripes = 10
                val stripeH = size.height / stripes
                for (i in 0 until stripes) {
                    if (i % 2 == 1) {
                        drawRect(
                            color = PitchStripeLight.copy(alpha = 0.45f),
                            topLeft = Offset(0f, i * stripeH),
                            size = Size(size.width, stripeH)
                        )
                    }
                }

                val stroke = 1.2.dp.toPx()
                val inset = 8.dp.toPx()
                val innerW = size.width - inset * 2f
                val innerH = size.height - inset * 2f

                // الإطار الخارجي للملعب
                drawRect(
                    color = PitchLineColor,
                    topLeft = Offset(inset, inset),
                    size = Size(innerW, innerH),
                    style = Stroke(stroke)
                )

                // خط المنتصف ودائرة المنتصف
                val midY = size.height / 2f
                drawLine(
                    color = PitchLineColor,
                    start = Offset(inset, midY),
                    end = Offset(size.width - inset, midY),
                    strokeWidth = stroke
                )
                drawCircle(
                    color = PitchLineColor,
                    radius = 34.dp.toPx(),
                    center = Offset(size.width / 2f, midY),
                    style = Stroke(stroke)
                )
                drawCircle(
                    color = PitchLineColor,
                    radius = 2.5.dp.toPx(),
                    center = Offset(size.width / 2f, midY)
                )

                // منطقة الجزاء العلوية + منطقة الـ 6 ياردة
                val penW = innerW * 0.56f
                val penH = innerH * 0.15f
                val penX = (size.width - penW) / 2f
                drawRect(
                    color = PitchLineColor,
                    topLeft = Offset(penX, inset),
                    size = Size(penW, penH),
                    style = Stroke(stroke)
                )
                val sixW = innerW * 0.28f
                val sixH = innerH * 0.06f
                val sixX = (size.width - sixW) / 2f
                drawRect(
                    color = PitchLineColor,
                    topLeft = Offset(sixX, inset),
                    size = Size(sixW, sixH),
                    style = Stroke(stroke)
                )

                // منطقة الجزاء السفلية + منطقة الـ 6 ياردة
                drawRect(
                    color = PitchLineColor,
                    topLeft = Offset(penX, size.height - inset - penH),
                    size = Size(penW, penH),
                    style = Stroke(stroke)
                )
                drawRect(
                    color = PitchLineColor,
                    topLeft = Offset(sixX, size.height - inset - sixH),
                    size = Size(sixW, sixH),
                    style = Stroke(stroke)
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                rows.forEach { rowPlayers ->
                    val isRowSelected = selectedPlayer != null &&
                        subSourcePlayerId == null &&
                        rowPlayers.any { it.id == selectedPlayer.id }

                    // شريط الإجراءات العائم يظهر مباشرة فوق الصف اللي فيه اللاعب المختار
                    AnimatedVisibility(
                        visible = isRowSelected,
                        enter = fadeIn(tween(150)) + expandVertically(tween(180)),
                        exit = fadeOut(tween(120)) + shrinkVertically(tween(150))
                    ) {
                        selectedPlayer?.let { sel ->
                            PlannerInlineActionBar(
                                playerName = sel.name,
                                isStarter = true,
                                isCaptain = gwState.captainId == sel.id,
                                isViceCaptain = gwState.viceCaptainId == sel.id,
                                onSubClick = { onStartSubstitute(sel.id) },
                                onTransferClick = { onOpenTransferPicker(sel.id) },
                                onCaptainClick = { onMakeCaptain(sel.id) },
                                onViceCaptainClick = { onMakeViceCaptain(sel.id) },
                                onStatsClick = { onViewProfile(sel) },
                                onDismiss = onDismissSelection
                            )
                        }
                    }

                    val slotWidth = when {
                        rowPlayers.size >= 5 -> 60.dp
                        rowPlayers.size == 4 -> 72.dp
                        rowPlayers.size == 3 -> 80.dp
                        else -> 86.dp
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        rowPlayers.forEach { player ->
                            PlannerPitchPlayerNode(
                                player = player,
                                team = teamsMap[player.teamId],
                                gwFixtures = resolvePlayerGwFixtures(player.teamId, gwState.gw, fixtures, teamsMap),
                                rawXPts = gwState.starterXPtsMap[player.id] ?: 0.0,
                                isCaptain = gwState.captainId == player.id,
                                isViceCaptain = gwState.viceCaptainId == player.id,
                                isNewTransfer = player.id in gwState.transferredInIds,
                                isSelected = (selectedPlayerId == player.id && subSourcePlayerId == null) ||
                                    subSourcePlayerId == player.id,
                                isValidSwapTarget = player.id in validSwapTargets,
                                isDimmed = subSourcePlayerId != null &&
                                    subSourcePlayerId != player.id &&
                                    player.id !in validSwapTargets,
                                width = slotWidth,
                                onClick = { onPlayerTap(player.id) }
                            )
                        }
                    }
                }
            }
        }

        // 2. الدرج السفلي الموحد بتابين: الدكة (4) | الانتقالات (N)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(FplSurface)
                .padding(top = 6.dp, bottom = 12.dp, start = 10.dp, end = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // مقبض علوي جمالي
            Box(
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .width(34.dp)
                    .height(4.dp)
                    .clip(CircleShape)
                    .background(FplText.copy(alpha = 0.22f))
            )

            // شريط التابين: الدكة / الانتقالات
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                DockTabItem(
                    label = tr("الدكة (${bench.size})", "Bench (${bench.size})"),
                    isSelected = bottomDockTab == 0,
                    modifier = Modifier.weight(1f),
                    onClick = { onSelectBottomDockTab(0) }
                )
                DockTabItem(
                    label = tr("الانتقالات (${gwState.transfers.size})", "Transfers (${gwState.transfers.size})"),
                    isSelected = bottomDockTab == 1,
                    modifier = Modifier.weight(1f),
                    onClick = { onSelectBottomDockTab(1) }
                )
            }

            if (bottomDockTab == 0) {
                // شريط الإجراءات العائم يظهر فوق الدكة إذا كان اللاعب المختار من الدكة
                AnimatedVisibility(
                    visible = isSelectedOnBench && subSourcePlayerId == null,
                    enter = fadeIn(tween(150)) + expandVertically(tween(180)),
                    exit = fadeOut(tween(120)) + shrinkVertically(tween(150))
                ) {
                    selectedPlayer?.let { sel ->
                        PlannerInlineActionBar(
                            playerName = sel.name,
                            isStarter = false,
                            isCaptain = false,
                            isViceCaptain = false,
                            onSubClick = { onStartSubstitute(sel.id) },
                            onTransferClick = { onOpenTransferPicker(sel.id) },
                            onCaptainClick = {},
                            onViceCaptainClick = {},
                            onStatsClick = { onViewProfile(sel) },
                            onDismiss = onDismissSelection
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    bench.forEachIndexed { idx, player ->
                        PlannerPitchPlayerNode(
                            player = player,
                            team = teamsMap[player.teamId],
                            gwFixtures = resolvePlayerGwFixtures(player.teamId, gwState.gw, fixtures, teamsMap),
                            rawXPts = gwState.starterXPtsMap[player.id] ?: 0.0,
                            isCaptain = false,
                            isViceCaptain = false,
                            isNewTransfer = player.id in gwState.transferredInIds,
                            isSelected = (selectedPlayerId == player.id && subSourcePlayerId == null) ||
                                subSourcePlayerId == player.id,
                            isValidSwapTarget = player.id in validSwapTargets,
                            isDimmed = subSourcePlayerId != null &&
                                subSourcePlayerId != player.id &&
                                player.id !in validSwapTargets,
                            benchSlotLabel = if (idx == 0) "GKP" else "SUB $idx",
                            width = 76.dp,
                            onClick = { onPlayerTap(player.id) }
                        )
                    }
                }
            } else {
                PlannerTransfersListContent(
                    activeGw = gwState.gw,
                    transfers = gwState.transfers,
                    playersById = playersById,
                    totalHitsAcrossPlan = totalHitsAcrossPlan,
                    onRemoveTransfer = onRemoveTransfer
                )
            }
        }
    }
}

@Composable
private fun DockTabItem(
    label: String,
    isSelected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val textColor by animateColorAsState(
        targetValue = if (isSelected) FplGreen else FplText.copy(alpha = 0.55f),
        animationSpec = tween(180),
        label = "dockTabText"
    )
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .clickable { onClick() }
            .padding(top = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = label,
            color = textColor,
            fontSize = 12.5.sp,
            fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.SemiBold,
            maxLines = 1
        )
        Spacer(modifier = Modifier.height(6.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(2.5.dp)
                .clip(CircleShape)
                .background(if (isSelected) FplGreen else FplText.copy(alpha = 0.08f))
        )
    }
}

@Composable
private fun PlannerPitchPlayerNode(
    player: PlayerDto,
    team: TeamDto?,
    gwFixtures: List<PlayerGwFixture>,
    rawXPts: Double,
    isCaptain: Boolean,
    isViceCaptain: Boolean,
    isNewTransfer: Boolean,
    isSelected: Boolean,
    isValidSwapTarget: Boolean,
    isDimmed: Boolean,
    width: Dp,
    benchSlotLabel: String? = null,
    onClick: () -> Unit
) {
    val scale by animateFloatAsState(
        targetValue = if (isSelected) 1.05f else 1f,
        animationSpec = tween(150),
        label = "pitchCardScale"
    )

    val borderColor = when {
        isSelected -> FplCyan
        isValidSwapTarget -> FplGreen
        isNewTransfer -> FplGreen.copy(alpha = 0.72f)
        else -> Color.White.copy(alpha = 0.14f)
    }
    val borderWidth = when {
        isSelected -> 2.dp
        isValidSwapTarget -> 1.6.dp
        else -> 0.8.dp
    }
    val bgColor = when {
        isSelected -> Color(0xFF122C34)
        isValidSwapTarget -> Color(0xFF123026)
        else -> PitchCardBg
    }
    val contentAlpha = if (isDimmed) 0.34f else 1f

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .width(width)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(RoundedCornerShape(10.dp))
            .background(bgColor)
            .border(borderWidth, borderColor, RoundedCornerShape(10.dp))
            .clickable { onClick() }
            .padding(horizontal = 3.dp, vertical = 5.dp)
    ) {
        if (benchSlotLabel != null) {
            Text(
                text = benchSlotLabel,
                color = Color.White.copy(alpha = 0.72f * contentAlpha),
                fontSize = 8.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 0.4.sp
            )
            Spacer(modifier = Modifier.height(1.dp))
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(32.dp),
            contentAlignment = Alignment.Center
        ) {
            TeamKitIcon(
                teamCode = player.teamCode.takeIf { it > 0 } ?: team?.code,
                teamShort = team?.shortName ?: "PL",
                isGoalkeeper = player.position == 1,
                modifier = Modifier.size(29.dp)
            )
            if (isCaptain || isViceCaptain) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .size(16.dp)
                        .clip(CircleShape)
                        .background(if (isCaptain) FplGreen else FplCyan)
                        .border(1.dp, PitchCardBg, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (isCaptain) "C" else "V",
                        color = Color.White,
                        fontSize = 9.sp,
                        lineHeight = 9.5.sp,
                        fontWeight = FontWeight.Black,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        softWrap = false,
                        style = TextStyle(
                            platformStyle = PlatformTextStyle(includeFontPadding = false)
                        )
                    )
                }
            } else if (isNewTransfer) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .clip(RoundedCornerShape(4.dp))
                        .background(FplGreen)
                        .padding(horizontal = 3.dp, vertical = 1.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "IN",
                        color = Color.White,
                        fontSize = 7.sp,
                        lineHeight = 7.5.sp,
                        fontWeight = FontWeight.Black,
                        maxLines = 1,
                        softWrap = false,
                        style = TextStyle(
                            platformStyle = PlatformTextStyle(includeFontPadding = false)
                        )
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(2.dp))

        Text(
            text = player.name,
            color = Color.White.copy(alpha = contentAlpha),
            fontSize = 9.5.sp,
            fontWeight = FontWeight.ExtraBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )

        val displayXPts = if (isCaptain) rawXPts * 2.0 else rawXPts
        val teamCodeText = team?.shortName ?: ""
        Text(
            text = if (teamCodeText.isNotEmpty()) "$teamCodeText • ${formatPoints(displayXPts)}" else formatPoints(displayXPts),
            color = (if (isCaptain) FplGreen else Color.White.copy(alpha = 0.78f)).copy(alpha = contentAlpha),
            fontSize = 7.8.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )

        // شريط الخصم القادم بلون FDR ورقم الصعوبة
        val firstFix = gwFixtures.firstOrNull()
        val fixBg = if (firstFix != null) FdrPalette.bg(firstFix.difficulty) else FplDarkBg
        val fixFg = if (firstFix != null) FdrPalette.text(firstFix.difficulty) else FplText.copy(alpha = 0.5f)
        val fixLabel = when {
            gwFixtures.isEmpty() -> "BLANK"
            gwFixtures.size == 1 -> "${firstFix!!.opponentShortName} (${if (firstFix.isHome) "H" else "A"}) ${firstFix.difficulty}"
            else -> gwFixtures.joinToString("+") { it.opponentShortName }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 3.dp)
                .clip(RoundedCornerShape(5.dp))
                .background(fixBg.copy(alpha = contentAlpha))
                .padding(vertical = 2.dp, horizontal = 2.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = fixLabel,
                color = fixFg.copy(alpha = contentAlpha),
                fontSize = 7.8.sp,
                fontWeight = FontWeight.Black,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
