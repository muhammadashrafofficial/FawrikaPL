package com.fawrika.app.features.planner

import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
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

internal sealed interface PlannerSheetState {
    object None : PlannerSheetState
    data class PlayerActions(val playerId: Int) : PlannerSheetState
    data class TransferPicker(val outPlayerId: Int) : PlannerSheetState
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun PlannerPlayerActionsSheet(
    player: PlayerDto,
    activeState: ResolvedGwState,
    activeGw: Int,
    team: TeamDto?,
    onDismiss: () -> Unit,
    onStartSubstitute: () -> Unit,
    onOpenTransferPicker: () -> Unit,
    onMakeCaptain: () -> Unit,
    onMakeViceCaptain: () -> Unit,
    onViewProfile: () -> Unit
) {
    val isStarter = activeState.squadIds.take(11).contains(player.id)
    val isCaptain = activeState.captainId == player.id
    val isVice = activeState.viceCaptainId == player.id

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = FplSurface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 8.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                TeamKitIcon(
                    teamCode = player.teamCode.takeIf { it > 0 } ?: team?.code,
                    teamShort = team?.shortName ?: "PL",
                    isGoalkeeper = player.position == 1,
                    modifier = Modifier.size(42.dp)
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = player.name,
                        color = FplText,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = "${team?.name ?: "PL"} • ${player.positionName} • ${formatMoneyTenths(player.nowCost)} • GW$activeGw xPts: ${formatPoints(activeState.starterXPtsMap[player.id] ?: 0.0)}",
                        color = FplText.copy(alpha = 0.65f),
                        fontSize = 11.5.sp
                    )
                }
            }

            // 1. تبديل مع الدكة / الملعب
            PlannerSheetActionRow(
                icon = Icons.Default.SwapVert,
                title = if (isStarter) tr("إنزال للدكة", "Substitute to Bench") else tr("إشراك في التشكيل الأساسي", "Sub On to Starting XI"),
                subtitle = tr("يُبرز اللاعبين المتاحين للتبديل الصحيح", "Highlights valid formation swap options"),
                accent = FplCyan,
                onClick = onStartSubstitute
            )

            // 2. بيع وشراء بديل في هذه الجولة
            PlannerSheetActionRow(
                icon = Icons.Default.SwapHoriz,
                title = tr("بيع وشراء بديل (جولة $activeGw)", "Transfer Out (GW$activeGw)"),
                subtitle = tr("الميزانية المتاحة: ${formatMoneyTenths(activeState.bankAfterTenths + player.nowCost)}", "Budget available: ${formatMoneyTenths(activeState.bankAfterTenths + player.nowCost)}"),
                accent = FplGreen,
                onClick = onOpenTransferPicker
            )

            // 3. تعيين كابتن / نائب كابتن (للأساسيين فقط)
            if (isStarter) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = onMakeCaptain,
                        enabled = !isCaptain,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = FplGreen,
                            disabledContainerColor = FplDarkBg
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = if (isCaptain) tr("كابتن (C)", "Captain (C)") else tr("تعيين كابتن (C)", "Make Captain (C)"),
                            color = if (isCaptain) FplText.copy(alpha = 0.5f) else Color.White,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 12.sp
                        )
                    }

                    Button(
                        onClick = onMakeViceCaptain,
                        enabled = !isVice && !isCaptain,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = FplCyan,
                            disabledContainerColor = FplDarkBg
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = if (isVice) tr("نائب كابتن (V)", "Vice (V)") else tr("تعيين نائب (V)", "Make Vice (V)"),
                            color = if (isVice || isCaptain) FplText.copy(alpha = 0.5f) else Color.White,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 12.sp
                        )
                    }
                }
            }

            // 4. عرض إحصائيات اللاعب التفصيلية
            PlannerSheetActionRow(
                icon = Icons.Default.Info,
                title = tr("عرض ملف اللاعب الكامل", "View Full Player Profile"),
                subtitle = tr("إحصائيات الموسم و xG/xA والمباريات القادمة", "Season stats, xG/xA & full fixture run"),
                accent = FplText.copy(alpha = 0.8f),
                onClick = onViewProfile
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun PlannerTransferPickerSheet(
    outPlayer: PlayerDto,
    allPlayers: List<PlayerDto>,
    activeState: ResolvedGwState,
    playersById: Map<Int, PlayerDto>,
    activeGw: Int,
    fixtures: List<FixtureDto>,
    teamsMap: Map<Int, TeamDto>,
    onDismiss: () -> Unit,
    onSelectCandidate: (PlayerDto) -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    var sortMode by remember { mutableStateOf(PlannerCandidateSort.XPTS) }
    val maxBudgetTenths = activeState.bankAfterTenths + outPlayer.nowCost

    val candidates = remember(
        outPlayer,
        allPlayers,
        activeState.squadIds,
        playersById,
        maxBudgetTenths,
        activeGw,
        fixtures,
        teamsMap,
        searchQuery,
        sortMode
    ) {
        findReplacementCandidates(
            outPlayer = outPlayer,
            allPlayers = allPlayers,
            currentSquadIds = activeState.squadIds,
            playersById = playersById,
            maxBudgetTenths = maxBudgetTenths,
            targetGw = activeGw,
            fixtures = fixtures,
            teamsMap = teamsMap,
            query = searchQuery,
            sort = sortMode
        )
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = FplSurface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
        ) {
            Text(
                text = tr("استبدال ${outPlayer.name} (${formatMoneyTenths(outPlayer.nowCost)})", "Replace ${outPlayer.name} (${formatMoneyTenths(outPlayer.nowCost)})"),
                color = FplText,
                fontSize = 16.sp,
                fontWeight = FontWeight.ExtraBold
            )
            Text(
                text = tr("أقصى ميزانية: ${formatMoneyTenths(maxBudgetTenths)} • ${outPlayer.positionName}", "Max Budget: ${formatMoneyTenths(maxBudgetTenths)} • ${outPlayer.positionName}"),
                color = FplGreen,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold
            )

            Spacer(modifier = Modifier.height(8.dp))

            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = {
                    Text(tr("ابحث عن بديل أو نادي...", "Search replacement or club..."), color = FplText.copy(alpha = 0.5f), fontSize = 12.sp)
                },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = FplGreen) },
                trailingIcon = if (searchQuery.isNotEmpty()) {
                    {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(Icons.Default.Close, contentDescription = null, tint = FplText.copy(alpha = 0.6f))
                        }
                    }
                } else null,
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = FplText,
                    unfocusedTextColor = FplText,
                    focusedBorderColor = FplGreen,
                    unfocusedBorderColor = FplText.copy(alpha = 0.2f),
                    focusedContainerColor = FplSurface,
                    unfocusedContainerColor = FplSurface
                ),
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf(
                    PlannerCandidateSort.XPTS to tr("توقع ج$activeGw", "GW$activeGw xPts"),
                    PlannerCandidateSort.FORM to tr("الفورمة", "Form"),
                    PlannerCandidateSort.FIXTURES to tr("المباريات", "Fixtures"),
                    PlannerCandidateSort.PRICE to tr("السعر", "Price")
                ).forEach { (mode, label) ->
                    val selected = sortMode == mode
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(50))
                            .background(if (selected) FplCyan else FplSurface)
                            .clickable { sortMode = mode }
                            .padding(vertical = 7.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = label,
                            color = if (selected) Color.White else FplText,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            LazyColumn(
                modifier = Modifier.height(360.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                contentPadding = PaddingValues(bottom = 28.dp)
            ) {
                items(candidates, key = { it.id }) { candidate ->
                    val team = teamsMap[candidate.teamId]
                    val gwXPts = remember(candidate, activeGw, fixtures, teamsMap) {
                        projectPlayerGwPoints(
                            candidate,
                            resolvePlayerGwFixtures(candidate.teamId, activeGw, fixtures, teamsMap)
                        )
                    }
                    val nextFixtures = remember(candidate, activeGw, fixtures, teamsMap) {
                        (0..2).flatMap { offset ->
                            resolvePlayerGwFixtures(
                                teamId = candidate.teamId,
                                gw = activeGw + offset,
                                fixtures = fixtures,
                                teamsMap = teamsMap
                            )
                        }.take(3)
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(FplSurface)
                            .clickable { onSelectCandidate(candidate) }
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TeamKitIcon(
                            teamCode = candidate.teamCode.takeIf { it > 0 } ?: team?.code,
                            teamShort = team?.shortName ?: "PL",
                            isGoalkeeper = candidate.position == 1,
                            modifier = Modifier.size(32.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = candidate.name,
                                color = FplText,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = tr("${team?.shortName ?: "PL"} • ${formatMoneyTenths(candidate.nowCost)} • الفورمة ${candidate.form}", "${team?.shortName ?: "PL"} • ${formatMoneyTenths(candidate.nowCost)} • Form ${candidate.form}"),
                                color = FplText.copy(alpha = 0.6f),
                                fontSize = 10.5.sp
                            )
                            if (nextFixtures.isNotEmpty()) {
                                Spacer(modifier = Modifier.height(4.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    nextFixtures.forEach { fix ->
                                        val venue = if (fix.isHome) "H" else "A"
                                        Box(
                                            modifier = Modifier
                                                .height(20.dp)
                                                .clip(RoundedCornerShape(5.dp))
                                                .background(FdrPalette.bg(fix.difficulty))
                                                .padding(horizontal = 5.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = "${fix.opponentShortName}($venue) ${fix.difficulty}",
                                                color = FdrPalette.text(fix.difficulty),
                                                fontSize = 9.sp,
                                                lineHeight = 10.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                                maxLines = 1,
                                                softWrap = false,
                                                style = TextStyle(
                                                    platformStyle = PlatformTextStyle(
                                                        includeFontPadding = false
                                                    )
                                                )
                                            )
                                        }
                                    }
                                }
                            }
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = formatPoints(gwXPts),
                                color = FplGreen,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Text(
                                text = "GW$activeGw xPts",
                                color = FplText.copy(alpha = 0.5f),
                                fontSize = 9.sp
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PlannerSheetActionRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    accent: Color,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(FplDarkBg)
            .clickable { onClick() }
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(CircleShape)
                .background(accent.copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(imageVector = icon, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, color = FplText, fontSize = 13.5.sp, fontWeight = FontWeight.Bold)
            Text(text = subtitle, color = FplText.copy(alpha = 0.6f), fontSize = 11.sp)
        }
    }
}
