package com.example.fawrikapl.features.alanejila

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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.fawrikapl.core.designsystem.FdrPalette
import com.example.fawrikapl.core.designsystem.TeamKitIcon
import com.example.fawrikapl.core.model.FixtureDto
import com.example.fawrikapl.core.model.PlayerDto
import com.example.fawrikapl.core.model.TeamDto
import com.example.fawrikapl.core.network.FplNativeNetwork
import com.example.fawrikapl.ui.theme.*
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
            Text(text = "تفريغ التشكيلة؟", color = FplText, fontWeight = FontWeight.ExtraBold, fontSize = 18.sp)
        },
        text = {
            Text(
                text = "هيتمسح كل اللاعبين والكابتن والنائب من تشكيلة GW$nextGwId. مش هينفع ترجع فيها.",
                color = FplText.copy(alpha = 0.85f),
                fontSize = 14.sp
            )
        },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(text = "تفريغ", color = FplPink, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(text = "إلغاء", color = FplText, fontWeight = FontWeight.Bold)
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
                Text(text = "أكمل تشكيلتك أولاً", color = FplText, fontWeight = FontWeight.ExtraBold, fontSize = 18.sp)
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "لا يمكن حفظ التشكيلة قبل استيفاء الشروط التالية:",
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
                Text("حسناً، سأكملها الآن", color = FplPurple, fontWeight = FontWeight.ExtraBold)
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
                    Text(text = player.name, color = FplText, fontWeight = FontWeight.ExtraBold, fontSize = 17.sp)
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
                        text = if (isBenchSlot) "Substitute In" else "Substitute / Swap",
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
                        Text("Captain (C) ×2", color = FplPurple, fontWeight = FontWeight.Bold)
                    }

                    Button(
                        onClick = onSetViceCaptain,
                        colors = ButtonDefaults.buttonColors(containerColor = FplGreen),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.SportsSoccer, contentDescription = null, tint = Color.Black)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Vice-Captain (V)", color = FplPurple, fontWeight = FontWeight.Bold)
                    }
                }

                Button(
                    onClick = onReplaceClick,
                    colors = ButtonDefaults.buttonColors(containerColor = FplGreen),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.SwapCalls, contentDescription = null, tint = Color.Black)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Transfer / Replace", color = FplPurple, fontWeight = FontWeight.Bold)
                }

                Button(
                    onClick = onStatsClick,
                    colors = ButtonDefaults.buttonColors(containerColor = FplGreen),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.BarChart, contentDescription = null, tint = Color.Black)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Player Stats", color = FplPurple, fontWeight = FontWeight.Bold)
                }

                Button(
                    onClick = onRemoveClick,
                    colors = ButtonDefaults.buttonColors(containerColor = FplPink.copy(alpha = 0.2f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.Delete, contentDescription = null, tint = FplPink)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Remove from Squad", color = FplPink, fontWeight = FontWeight.Bold)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Close", color = FplText.copy(alpha = 0.7f))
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
                    Text(text = player.name, color = FplText, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold)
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
                    StatMiniBox(label = "Total Pts", value = "${player.totalPoints}", highlight = true)
                    StatMiniBox(label = "GW Pts", value = "${player.gwPoints}")
                    StatMiniBox(label = "Form", value = player.form)
                    StatMiniBox(label = "Selected", value = "${player.ownership}%")
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(FplPurple.copy(alpha = 0.45f))
                        .padding(vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    StatMiniBox(label = "Goals", value = "${player.goalsScored}")
                    StatMiniBox(label = "Assists", value = "${player.assists}")
                    StatMiniBox(label = "Bonus", value = "${player.bonus}")
                    StatMiniBox(label = "CS", value = "${player.cleanSheets}")
                    StatMiniBox(label = "Mins", value = "${player.minutes}")
                }

                if (upcomingFdrList.isNotEmpty()) {
                    HorizontalDivider(color = FplText.copy(alpha = 0.1f))
                    Text(text = "Upcoming Fixtures (FDR)", color = FplText, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold)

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
                Text("Close", color = FplPurple, fontWeight = FontWeight.ExtraBold)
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
                    text = "Select ${positionLabelOf(requiredPosition)} Player",
                    color = FplText,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 17.sp
                )
                Text(
                    text = "Budget: £${String.format(Locale.US, "%.1f", maxAffordablePrice)}m • Max 3 per club",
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
                    placeholder = { Text("Search player or club...", color = FplText.copy(alpha = 0.5f)) },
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
                                            "لا يمكن اختيار أكثر من 3 لاعبين من فريق ${team?.name ?: "واحد"}!",
                                            Toast.LENGTH_SHORT
                                        ).show()

                                        !canAfford -> Toast.makeText(
                                            context,
                                            "الميزانية غير كافية! (سعر اللاعب: £${player.price}m - المتاح: £${
                                                String.format(Locale.US, "%.1f", maxAffordablePrice)
                                            }m)",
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
                                        text = "${team?.shortName ?: "PL"} • £${player.price}m • ${player.totalPoints} pts",
                                        color = if (isSelectable) FplText.copy(alpha = 0.65f) else FplText.copy(alpha = 0.3f),
                                        fontSize = 11.sp
                                    )
                                }
                            }

                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = "Form: ${player.form}",
                                    color = if (isSelectable) FplGreen else FplText.copy(alpha = 0.3f),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                if (!underClubLimit) {
                                    Text(text = "Max 3 from club", color = FplPink, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                                } else if (!canAfford) {
                                    Text(text = "Too expensive", color = FplPink, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = FplCyan, fontWeight = FontWeight.Bold)
            }
        }
    )
}