package com.fawrika.app.features.alanejila

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fawrika.app.core.designsystem.FdrPalette
import com.fawrika.app.core.designsystem.TeamKitIcon
import com.fawrika.app.core.model.FixtureDto
import com.fawrika.app.core.model.PlayerDto
import com.fawrika.app.core.model.TeamDto
import com.fawrika.app.core.network.FplNativeNetwork
import com.fawrika.app.core.designsystem.*
import com.fawrika.app.core.localization.tr
import java.util.Locale

@Composable
internal fun ResetDraftConfirmDialog(
    nextGwId: Int,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = FplSurface,
        title = {
            Text(text = tr("تفريغ التشكيلة؟", "Clear Squad?"), color = FplText, fontWeight = FontWeight.ExtraBold, fontSize = 18.sp)
        },
        text = {
            Text(
                text = tr(
                    "سيتم حذف كل اللاعبين والكابتن والنائب من تشكيلة الجولة $nextGwId. لا يمكن التراجع عن هذا الإجراء.",
                    "All players, captain, and vice-captain will be cleared from GW$nextGwId squad. This cannot be undone."
                ),
                color = FplText.copy(alpha = 0.85f),
                fontSize = 14.sp
            )
        },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(text = tr("تفريغ", "Clear"), color = FplPink, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(text = tr("إلغاء", "Cancel"), color = FplText, fontWeight = FontWeight.Bold)
            }
        }
    )
}

@Composable
internal fun SquadValidationDialog(
    errorsList: List<String>,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = FplSurface,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Warning, contentDescription = null, tint = FplPink)
                Spacer(modifier = Modifier.width(8.dp))
                Text(text = tr("أكمل تشكيلتك أولاً", "Complete Your Squad First"), color = FplText, fontWeight = FontWeight.ExtraBold, fontSize = 18.sp)
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = tr("لا يمكن حفظ التشكيلة قبل استيفاء الشروط التالية:", "Please fix the following before saving your squad:"),
                    color = FplText.copy(alpha = 0.8f),
                    fontSize = 13.sp
                )
                errorsList.forEach { err ->
                    Text(text = err, color = FplGreen, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                colors = ButtonDefaults.buttonColors(containerColor = FplGreen)
            ) {
                Text(tr("حسناً، سأكملها الآن", "Got it"), color = FplPurple, fontWeight = FontWeight.ExtraBold)
            }
        }
    )
}

@Composable
internal fun SlotActionDialog(
    player: PlayerDto,
    team: TeamDto?,
    isBenchSlot: Boolean,
    onSwapClick: () -> Unit,
    onSetCaptain: () -> Unit,
    onSetViceCaptain: () -> Unit,
    onReplaceClick: () -> Unit,
    onStatsClick: () -> Unit,
    onRemoveClick: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = FplSurface,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                TeamKitIcon(
                    teamCode = team?.code,
                    teamShort = team?.shortName ?: "PL",
                    isGoalkeeper = player.position == 1,
                    modifier = Modifier.size(38.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(
                        text = player.name,
                        color = FplText,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 15.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(text = "£${player.price}m • ${player.positionName}", color = FplText, fontSize = 12.sp)
                }
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = onSwapClick,
                    colors = ButtonDefaults.buttonColors(containerColor = FplOrange),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.SwapVert, contentDescription = null, tint = Color.Black)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (isBenchSlot) tr("إشراك كبديل", "Substitute In") else tr("تبديل اللاعب", "Substitute / Swap"),
                        color = FplPurple,
                        fontWeight = FontWeight.Bold
                    )
                }

                if (!isBenchSlot) {
                    Button(
                        onClick = onSetCaptain,
                        colors = ButtonDefaults.buttonColors(containerColor = FplGreen),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.Star, contentDescription = null, tint = Color.Black)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(tr("تعيين كابتن (C) ×2", "Captain (C) ×2"), color = FplPurple, fontWeight = FontWeight.Bold)
                    }

                    Button(
                        onClick = onSetViceCaptain,
                        colors = ButtonDefaults.buttonColors(containerColor = FplGreen),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.SportsSoccer, contentDescription = null, tint = Color.Black)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(tr("نائب الكابتن (V)", "Vice-Captain (V)"), color = FplPurple, fontWeight = FontWeight.Bold)
                    }
                }

                Button(
                    onClick = onReplaceClick,
                    colors = ButtonDefaults.buttonColors(containerColor = FplGreen),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.SwapCalls, contentDescription = null, tint = Color.Black)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(tr("استبدال / انتقال", "Transfer / Replace"), color = FplPurple, fontWeight = FontWeight.Bold)
                }

                Button(
                    onClick = onStatsClick,
                    colors = ButtonDefaults.buttonColors(containerColor = FplGreen),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.BarChart, contentDescription = null, tint = Color.Black)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(tr("إحصائيات اللاعب", "Player Stats"), color = FplPurple, fontWeight = FontWeight.Bold)
                }

                Button(
                    onClick = onRemoveClick,
                    colors = ButtonDefaults.buttonColors(containerColor = FplPink.copy(alpha = 0.2f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.Delete, contentDescription = null, tint = FplPink)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(tr("إزالة من التشكيلة", "Remove from Squad"), color = FplPink, fontWeight = FontWeight.Bold)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(tr("إغلاق", "Close"), color = FplText.copy(alpha = 0.7f))
            }
        }
    )
}

@Composable
internal fun DraftPlayerStatsWithFdrDialog(
    player: PlayerDto,
    team: TeamDto?,
    teamsMap: Map<Int, TeamDto>,
    upcomingFixtures: List<FixtureDto>,
    onDismiss: () -> Unit
) {
    val upcomingFdrList = remember(player.teamId, upcomingFixtures, teamsMap) {
        FplNativeNetwork.getNextFixturesForTeam(
            teamId = player.teamId,
            allFixtures = upcomingFixtures,
            teamsMap = teamsMap,
            limit = 5
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = FplSurface,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                TeamKitIcon(
                    teamCode = team?.code,
                    teamShort = team?.shortName ?: "PL",
                    isGoalkeeper = player.position == 1,
                    modifier = Modifier.size(46.dp)
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text = player.name,
                        color = FplText,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${team?.name ?: "Premier League"} • ${player.positionName} • £${player.price}m",
                        color = FplCyan,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (player.news.isNotBlank()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(FplPink.copy(alpha = 0.15f))
                            .border(1.dp, FplPink.copy(alpha = 0.5f), RoundedCornerShape(10.dp))
                            .padding(8.dp)
                    ) {
                        Text(text = player.news, color = FplPink, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(FplDarkBg.copy(alpha = 0.7f))
                        .padding(vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    StatMiniBox(label = tr("الإجمالي", "Total Pts"), value = "${player.totalPoints}", highlight = true)
                    StatMiniBox(label = tr("الجولة", "GW Pts"), value = "${player.gwPoints}")
                    StatMiniBox(label = tr("الفورمة", "Form"), value = player.form)
                    StatMiniBox(label = tr("الملكية", "Selected"), value = "${player.ownership}%")
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(FplPurple.copy(alpha = 0.45f))
                        .padding(vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    StatMiniBox(label = tr("أهداف", "Goals"), value = "${player.goalsScored}")
                    StatMiniBox(label = tr("صناعة", "Assists"), value = "${player.assists}")
                    StatMiniBox(label = tr("بونص", "Bonus"), value = "${player.bonus}")
                    StatMiniBox(label = tr("كلين شيت", "CS"), value = "${player.cleanSheets}")
                    StatMiniBox(label = tr("دقائق", "Mins"), value = "${player.minutes}")
                }

                if (upcomingFdrList.isNotEmpty()) {
                    HorizontalDivider(color = FplText.copy(alpha = 0.1f))
                    Text(text = tr("المباريات القادمة (FDR)", "Upcoming Fixtures (FDR)"), color = FplText, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        upcomingFdrList.forEach { fix ->
                            val fdrBg = FdrPalette.bg(fix.difficulty)
                            val fdrTextCol = FdrPalette.text(fix.difficulty)

                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(fdrBg)
                                    .padding(vertical = 6.dp, horizontal = 2.dp)
                            ) {
                                Text(text = "GW${fix.event}", color = fdrTextCol.copy(alpha = 0.75f), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                Text(
                                    text = "${fix.opponentShortName} (${if (fix.isHome) "H" else "A"})",
                                    color = fdrTextCol,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                colors = ButtonDefaults.buttonColors(containerColor = FplGreen)
            ) {
                Text(tr("إغلاق", "Close"), color = FplPurple, fontWeight = FontWeight.ExtraBold)
            }
        }
    )
}

@Composable
private fun StatMiniBox(
    label: String,
    value: String,
    highlight: Boolean = false
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(text = label, color = FplText.copy(alpha = 0.65f), fontSize = 10.sp)
        Spacer(modifier = Modifier.height(2.dp))
        Text(text = value, color = if (highlight) FplGreen else FplText, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold)
    }
}

@Composable
internal fun DraftPlayerPickerDialog(
    requiredPosition: Int,
    maxAffordablePrice: Double,
    teamCounts: Map<Int, Int>,
    allPlayers: List<PlayerDto>,
    teamsMap: Map<Int, TeamDto>,
    alreadySelectedIds: Set<Int>,
    onSelectPlayer: (PlayerDto) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var query by remember { mutableStateOf("") }

    val filteredPlayers = remember(allPlayers, requiredPosition, query, alreadySelectedIds) {
        allPlayers
            .asSequence()
            .filter { it.position == requiredPosition }
            .filter { !alreadySelectedIds.contains(it.id) }
            .filter {
                query.isBlank() || it.name.contains(query, ignoreCase = true) ||
                        (teamsMap[it.teamId]?.shortName?.contains(query, ignoreCase = true) == true)
            }
            .sortedByDescending { it.totalPoints }
            .take(80)
            .toList()
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = FplSurface,
        title = {
            Column {
                Text(
                    text = tr("اختر لاعب (${positionLabelOf(requiredPosition)})", "Select ${positionLabelOf(requiredPosition)} Player"),
                    color = FplText,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 17.sp
                )
                Text(
                    text = tr(
                        "الميزانية: £${String.format(Locale.US, "%.1f", maxAffordablePrice)}m • حد أقصى 3 لكل نادٍ",
                        "Budget: £${String.format(Locale.US, "%.1f", maxAffordablePrice)}m • Max 3 per club"
                    ),
                    color = FplGreen,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        },
        text = {
            Column(modifier = Modifier.height(400.dp)) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text(tr("ابحث عن لاعب أو نادٍ...", "Search player or club..."), color = FplText.copy(alpha = 0.5f)) },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = FplGreen) },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = FplText,
                        unfocusedTextColor = FplText,
                        focusedBorderColor = FplGreen,
                        unfocusedBorderColor = FplText.copy(alpha = 0.2f)
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(10.dp))

                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(bottom = 8.dp)
                ) {
                    items(filteredPlayers, key = { it.id }) { player ->
                        val team = teamsMap[player.teamId]
                        val canAfford = player.price <= (maxAffordablePrice + 0.001)
                        val currentTeamCount = teamCounts[player.teamId] ?: 0
                        val underClubLimit = currentTeamCount < 3
                        val isSelectable = canAfford && underClubLimit

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (isSelectable) FplDarkBg.copy(alpha = 0.65f) else FplDarkBg.copy(alpha = 0.25f))
                                .clickable {
                                    when {
                                        !underClubLimit -> Toast.makeText(
                                            context,
                                            tr(
                                                context,
                                                "لا يمكن اختيار أكثر من 3 لاعبين من فريق ${team?.name ?: "واحد"}!",
                                                "Max 3 players allowed from ${team?.name ?: "one club"}!"
                                            ),
                                            Toast.LENGTH_SHORT
                                        ).show()

                                        !canAfford -> Toast.makeText(
                                            context,
                                            tr(
                                                context,
                                                "الميزانية غير كافية! (سعر اللاعب: £${player.price}m - المتاح: £${String.format(Locale.US, "%.1f", maxAffordablePrice)}m)",
                                                "Insufficient budget! (Price: £${player.price}m - Available: £${String.format(Locale.US, "%.1f", maxAffordablePrice)}m)"
                                            ),
                                            Toast.LENGTH_SHORT
                                        ).show()

                                        else -> onSelectPlayer(player)
                                    }
                                }
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                TeamKitIcon(
                                    teamCode = team?.code,
                                    teamShort = team?.shortName ?: "PL",
                                    isGoalkeeper = player.position == 1,
                                    modifier = Modifier.size(36.dp)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = player.name,
                                        color = if (isSelectable) FplText else FplText.copy(alpha = 0.4f),
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp
                                    )
                                    Text(
                                        text = tr(
                                            "${team?.shortName ?: "PL"} • £${player.price}m • ${player.totalPoints} ن",
                                            "${team?.shortName ?: "PL"} • £${player.price}m • ${player.totalPoints} pts"
                                        ),
                                        color = if (isSelectable) FplText.copy(alpha = 0.65f) else FplText.copy(alpha = 0.3f),
                                        fontSize = 11.sp
                                    )
                                }
                            }

                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = tr("فورمة: ${player.form}", "Form: ${player.form}"),
                                    color = if (isSelectable) FplGreen else FplText.copy(alpha = 0.3f),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                if (!underClubLimit) {
                                    Text(text = tr("الحد الأقصى 3", "Max 3 from club"), color = FplPink, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                                } else if (!canAfford) {
                                    Text(text = tr("أغلى من الميزانية", "Too expensive"), color = FplPink, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(tr("إلغاء", "Cancel"), color = FplCyan, fontWeight = FontWeight.Bold)
            }
        }
    )
}

@Composable
internal fun AutoPickStrategyDialog(
    hasExistingPlayers: Boolean,
    hasEmptySlots: Boolean,
    onConfirm: (AutoPickStrategy, Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    var selectedStrategy by remember { mutableStateOf(AutoPickStrategy.EASIEST_FDR) }
    var fillOnlyEmpty by remember(hasExistingPlayers, hasEmptySlots) {
        mutableStateOf(hasExistingPlayers && hasEmptySlots)
    }

    val options = listOf(
        Triple(
            AutoPickStrategy.EASIEST_FDR,
            tr("أسهل مباريات قادمة (FDR)", "Easiest Upcoming Fixtures (FDR)"),
            tr("يختار لاعبين بأسهل جدول خلال الـ 3 جولات القادمة", "Prioritizes clubs with lowest FDR over next 3 GWs")
        ),
        Triple(
            AutoPickStrategy.BEST_FORM,
            tr("أعلى فورمة حالية", "Best Current Form"),
            tr("يعتمد على أعلى اللاعبين تألقاً في الجولات الأخيرة", "Focuses on the hottest in-form players right now")
        ),
        Triple(
            AutoPickStrategy.HIGHEST_POINTS,
            tr("أعلى نقاط إجمالية", "Highest Total Points"),
            tr("يختار أكثر اللاعبين حصداً للنقاط ضمن الميزانية", "Picks top season point scorers within budget")
        )
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = FplSurface,
        title = {
            Column {
                Text(
                    text = tr("تشكيلة تلقائية ذكية", "Smart Auto-Pick"),
                    color = FplText,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 18.sp
                )
                Text(
                    text = tr(
                        "تلتزم بميزانية £100.0m وحد 3 لاعبين من نفس النادي",
                        "Respects £100.0m budget & max 3 players per club"
                    ),
                    color = FplGreen,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                options.forEach { (strategy, title, subtitle) ->
                    val isSelected = selectedStrategy == strategy
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (isSelected) FplGreen.copy(alpha = 0.16f) else FplDarkBg.copy(alpha = 0.55f))
                            .border(
                                width = if (isSelected) 1.5.dp else 1.dp,
                                color = if (isSelected) FplGreen else FplText.copy(alpha = 0.14f),
                                shape = RoundedCornerShape(12.dp)
                            )
                            .clickable { selectedStrategy = strategy }
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = isSelected,
                            onClick = { selectedStrategy = strategy },
                            colors = RadioButtonDefaults.colors(
                                selectedColor = FplGreen,
                                unselectedColor = FplText.copy(alpha = 0.5f)
                            )
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = title,
                                color = FplText,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = subtitle,
                                color = FplText.copy(alpha = 0.65f),
                                fontSize = 11.sp
                            )
                        }
                    }
                }

                if (hasExistingPlayers) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(FplDarkBg.copy(alpha = 0.45f))
                            .clickable(enabled = hasEmptySlots) { fillOnlyEmpty = !fillOnlyEmpty }
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = tr("ملء الخانات الفارغة فقط", "Fill empty slots only"),
                                color = if (hasEmptySlots) FplText else FplText.copy(alpha = 0.45f),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = if (hasEmptySlots) {
                                    tr("الإبقاء على لاعبيك الحاليين وإكمال الباقي", "Keep your current players and fill remaining slots")
                                } else {
                                    tr("التشكيلة مكتملة؛ سيتم بناء تشكيلة جديدة بالكامل", "Squad is full; will rebuild all 15 slots")
                                },
                                color = FplText.copy(alpha = 0.6f),
                                fontSize = 10.sp
                            )
                        }
                        Switch(
                            checked = fillOnlyEmpty && hasEmptySlots,
                            onCheckedChange = { if (hasEmptySlots) fillOnlyEmpty = it },
                            enabled = hasEmptySlots,
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = FplPurple,
                                checkedTrackColor = FplGreen
                            )
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(selectedStrategy, fillOnlyEmpty && hasEmptySlots) },
                colors = ButtonDefaults.buttonColors(containerColor = FplGreen)
            ) {
                Text(
                    text = tr("تطبيق التشكيلة", "Apply Auto-Pick"),
                    color = FplPurple,
                    fontWeight = FontWeight.ExtraBold
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(tr("إلغاء", "Cancel"), color = FplCyan, fontWeight = FontWeight.Bold)
            }
        }
    )
}