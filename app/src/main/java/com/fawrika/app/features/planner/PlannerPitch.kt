package com.fawrika.app.features.planner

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
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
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
import com.fawrika.app.core.designsystem.FplText
import com.fawrika.app.core.designsystem.TeamKitIcon
import com.fawrika.app.core.model.FixtureDto
import com.fawrika.app.core.model.PlayerDto
import com.fawrika.app.core.model.TeamDto

@Composable
internal fun InteractivePlannerPitch(
    gwState: ResolvedGwState,
    playersById: Map<Int, PlayerDto>,
    teamsMap: Map<Int, TeamDto>,
    fixtures: List<FixtureDto>,
    subSourcePlayerId: Int?,
    validSwapTargets: Set<Int>,
    onPlayerTap: (Int) -> Unit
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

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(Color(0xFF0A1712))
            .border(1.dp, FplText.copy(alpha = 0.08f), RoundedCornerShape(18.dp))
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            Canvas(modifier = Modifier.matchParentSize()) {
                val stripes = 8
                val stripeH = size.height / stripes
                for (i in 0 until stripes) {
                    if (i % 2 == 1) {
                        drawRect(
                            color = FplGreen.copy(alpha = 0.05f),
                            topLeft = Offset(0f, i * stripeH),
                            size = Size(size.width, stripeH)
                        )
                    }
                }
                val line = FplText.copy(alpha = 0.07f)
                val stroke = 1.dp.toPx()
                val inset = 6.dp.toPx()
                drawRect(
                    color = line,
                    topLeft = Offset(inset, inset),
                    size = Size(size.width - inset * 2f, size.height - inset * 2f),
                    style = Stroke(stroke)
                )
                drawLine(
                    color = line,
                    start = Offset(inset, size.height / 2f),
                    end = Offset(size.width - inset, size.height / 2f),
                    strokeWidth = stroke
                )
                drawCircle(
                    color = line,
                    radius = 24.dp.toPx(),
                    center = Offset(size.width / 2f, size.height / 2f),
                    style = Stroke(stroke)
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                rows.forEach { rowPlayers ->
                    val slotWidth = when {
                        rowPlayers.size >= 5 -> 60.dp
                        rowPlayers.size == 4 -> 68.dp
                        rowPlayers.size == 3 -> 76.dp
                        else -> 84.dp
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
                                isSubSource = subSourcePlayerId == player.id,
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

        // شريط البدلاء (Bench) أسفل الملعب
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color.Black.copy(alpha = 0.35f))
                .padding(horizontal = 6.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = "BENCH",
                color = FplText.copy(alpha = 0.55f),
                fontSize = 9.5.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 1.sp,
                modifier = Modifier.padding(start = 6.dp)
            )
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
                        isSubSource = subSourcePlayerId == player.id,
                        isValidSwapTarget = player.id in validSwapTargets,
                        isDimmed = subSourcePlayerId != null &&
                                subSourcePlayerId != player.id &&
                                player.id !in validSwapTargets,
                        benchSlotLabel = if (idx == 0) "GKP" else "SUB $idx",
                        width = 74.dp,
                        onClick = { onPlayerTap(player.id) }
                    )
                }
            }
        }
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
    isSubSource: Boolean,
    isValidSwapTarget: Boolean,
    isDimmed: Boolean,
    width: Dp,
    benchSlotLabel: String? = null,
    onClick: () -> Unit
) {
    val borderColor = when {
        isSubSource -> FplCyan
        isValidSwapTarget -> FplGreen
        isNewTransfer -> FplGreen.copy(alpha = 0.7f)
        else -> Color.Transparent
    }
    val bgColor = when {
        isSubSource -> FplCyan.copy(alpha = 0.22f)
        isValidSwapTarget -> FplGreen.copy(alpha = 0.18f)
        isNewTransfer -> FplGreen.copy(alpha = 0.10f)
        else -> Color.Black.copy(alpha = 0.28f)
    }
    val contentAlpha = if (isDimmed) 0.35f else 1f

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .width(width)
            .clip(RoundedCornerShape(10.dp))
            .background(bgColor)
            .then(
                if (borderColor != Color.Transparent) {
                    Modifier.border(1.5.dp, borderColor, RoundedCornerShape(10.dp))
                } else {
                    Modifier
                }
            )
            .clickable { onClick() }
            .padding(horizontal = 2.dp, vertical = 4.dp)
    ) {
        if (benchSlotLabel != null) {
            Text(
                text = benchSlotLabel,
                color = FplText.copy(alpha = 0.5f * contentAlpha),
                fontSize = 8.sp,
                fontWeight = FontWeight.Bold
            )
        }

        Box(
            modifier = Modifier.size(34.dp),
            contentAlignment = Alignment.Center
        ) {
            TeamKitIcon(
                teamCode = player.teamCode.takeIf { it > 0 } ?: team?.code,
                teamShort = team?.shortName ?: "PL",
                isGoalkeeper = player.position == 1,
                modifier = Modifier.size(30.dp)
            )
            if (isCaptain || isViceCaptain) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .size(16.dp)
                        .clip(CircleShape)
                        .background(if (isCaptain) FplGreen else FplCyan)
                        .border(1.dp, Color(0xFF0A1712), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (isCaptain) "C" else "V",
                        color = FplPurple,
                        fontSize = 9.5.sp,
                        lineHeight = 10.sp,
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
                        .border(1.dp, Color(0xFF0A1712), RoundedCornerShape(4.dp))
                        .padding(horizontal = 3.dp, vertical = 1.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "IN",
                        color = FplPurple,
                        fontSize = 7.5.sp,
                        lineHeight = 8.sp,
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
            color = FplText.copy(alpha = contentAlpha),
            fontSize = 9.5.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )

        // شريط الخصم القادم بألوان FDR
        val firstFix = gwFixtures.firstOrNull()
        val fixBg = if (firstFix != null) FdrPalette.bg(firstFix.difficulty) else FplDarkBg
        val fixFg = if (firstFix != null) FdrPalette.text(firstFix.difficulty) else FplText.copy(alpha = 0.5f)
        val fixLabel = when {
            gwFixtures.isEmpty() -> "BLANK"
            gwFixtures.size == 1 -> "${firstFix!!.opponentShortName} (${if (firstFix.isHome) "H" else "A"})"
            else -> gwFixtures.joinToString("+") { it.opponentShortName }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 2.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(fixBg.copy(alpha = contentAlpha))
                .padding(vertical = 1.dp, horizontal = 2.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = fixLabel,
                color = fixFg.copy(alpha = contentAlpha),
                fontSize = 8.sp,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        val displayXPts = if (isCaptain) rawXPts * 2.0 else rawXPts
        Text(
            text = "${formatPoints(displayXPts)} xPts",
            color = (if (isCaptain) FplGreen else FplCyan).copy(alpha = contentAlpha),
            fontSize = 8.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1
        )
    }
}
