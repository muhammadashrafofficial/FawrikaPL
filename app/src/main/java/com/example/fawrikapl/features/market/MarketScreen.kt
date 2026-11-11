package com.example.fawrikapl.features.market

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CompareArrows
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.fawrikapl.core.designsystem.PlayerListItem
import com.example.fawrikapl.core.designsystem.TeamKitIcon
import com.example.fawrikapl.core.model.PlayerDto
import com.example.fawrikapl.core.model.TeamDto
import com.example.fawrikapl.ui.theme.FplCyan
import com.example.fawrikapl.ui.theme.FplDarkBg
import com.example.fawrikapl.ui.theme.FplGreen
import com.example.fawrikapl.ui.theme.FplPink
import com.example.fawrikapl.ui.theme.FplPurple
import com.example.fawrikapl.ui.theme.FplSurface

@Composable
fun MarketScreen(
    players: List<PlayerDto>,
    teamsMap: Map<Int, TeamDto>,
    onPlayerClick: (PlayerDto) -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedPositionFilter by remember { mutableIntStateOf(0) } // 0 = All, 1=GKP, 2=DEF, 3=MID, 4=FWD
    var showCompareModal by remember { mutableStateOf(false) }

    val filteredPlayers = remember(players, searchQuery, selectedPositionFilter) {
        players
            .asSequence()
            .filter { if (selectedPositionFilter == 0) true else it.position == selectedPositionFilter }
            .filter {
                if (searchQuery.isBlank()) true
                else it.name.contains(searchQuery, ignoreCase = true) ||
                        (teamsMap[it.teamId]?.name?.contains(searchQuery, ignoreCase = true) == true)
            }
            .sortedByDescending { it.totalPoints }
            .take(100)
            .toList()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 8.dp)
    ) {
        // الهيدر العلوي مع زر المقارنة (VS Compare)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {

                Column {
                Text(
                    text = "Players Market",
                    color = Color.White,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    text = "Search stats or compare\n 2 players head-to-head",
                    color = Color.White.copy(alpha = 0.6f),
                    fontSize = 12.sp
                )
            }

                Button(
                    onClick = { showCompareModal = true },
                    colors = ButtonDefaults.buttonColors(containerColor = FplGreen),
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.CompareArrows,
                        contentDescription = "Compare",
                        tint = FplPurple,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "VS Compare",
                        color = FplPurple,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 12.sp
                    )
                } }

        }

        Spacer(modifier = Modifier.height(12.dp))

        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = { Text("Search player or club...", color = Color.White.copy(alpha = 0.5f)) },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = FplGreen) },
            singleLine = true,
            colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = Color.White,
                unfocusedTextColor = Color.White,
                focusedBorderColor = FplGreen,
                unfocusedBorderColor = Color.White.copy(alpha = 0.2f),
                focusedContainerColor = FplSurface,
                unfocusedContainerColor = FplSurface
            ),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(10.dp))

        // فلتر المراكز
        val positions = listOf(0 to "All", 1 to "GKP", 2 to "DEF", 3 to "MID", 4 to "FWD")
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            positions.forEach { (posId, label) ->
                val isSelected = selectedPositionFilter == posId
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (isSelected) FplGreen else FplSurface)
                        .clickable { selectedPositionFilter = posId }
                        .padding(vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = label,
                        color = if (isSelected) FplPurple else Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(bottom = 110.dp)
        ) {
            items(filteredPlayers, key = { it.id }) { player ->
                val team = teamsMap[player.teamId]
                PlayerListItem(
                    player = player,
                    teamName = team?.name ?: "PL",
                    teamCode = team?.code,
                    onClick = { onPlayerClick(player) }
                )
            }
        }
    }

    // نافذة المقارنة المباشرة (Player vs Player)
    if (showCompareModal) {
        PlayerVsPlayerDialog(
            allPlayers = players,
            teamsMap = teamsMap,
            onDismiss = { showCompareModal = false }
        )
    }
}

@Composable
fun PlayerVsPlayerDialog(
    allPlayers: List<PlayerDto>,
    teamsMap: Map<Int, TeamDto>,
    onDismiss: () -> Unit
) {
    // افتراضياً نختار أعلى لاعبين نقاطاً في اللعبة لتظهر المقارنة جاهزة فوراً
    val sortedTop = remember(allPlayers) { allPlayers.sortedByDescending { it.totalPoints } }
    var playerA by remember { mutableStateOf(sortedTop.getOrNull(0)) }
    var playerB by remember { mutableStateOf(sortedTop.getOrNull(1)) }

    // 0 = لا يوجد اختيار، 1 = نختار اللاعب الأول، 2 = نختار اللاعب الثاني
    var pickingSlot by remember { mutableIntStateOf(0) }
    var pickerQuery by remember { mutableStateOf("") }

    if (pickingSlot != 0) {
        val searchResults = remember(allPlayers, pickerQuery) {
            if (pickerQuery.isBlank()) sortedTop.take(50)
            else allPlayers.filter { it.name.contains(pickerQuery, ignoreCase = true) }.take(50)
        }

        AlertDialog(
            onDismissRequest = { pickingSlot = 0 },
            containerColor = FplSurface,
            title = {
                Text(
                    text = "Select Player $pickingSlot",
                    color = Color.White,
                    fontWeight = FontWeight.ExtraBold
                )
            },
            text = {
                Column(modifier = Modifier.height(360.dp)) {
                    OutlinedTextField(
                        value = pickerQuery,
                        onValueChange = { pickerQuery = it },
                        placeholder = { Text("Search player...", color = Color.White.copy(alpha = 0.5f)) },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = FplGreen) },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White,
                            focusedBorderColor = FplGreen,
                            unfocusedBorderColor = Color.White.copy(alpha = 0.2f)
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(searchResults, key = { it.id }) { p ->
                            val team = teamsMap[p.teamId]
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(FplDarkBg.copy(alpha = 0.65f))
                                    .clickable {
                                        if (pickingSlot == 1) playerA = p else playerB = p
                                        pickingSlot = 0
                                        pickerQuery = ""
                                    }
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    TeamKitIcon(
                                        teamCode = team?.code,
                                        teamShort = team?.shortName ?: "PL",
                                        isGoalkeeper = p.position == 1,
                                        modifier = Modifier.size(32.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Column {
                                        Text(p.name, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                        Text("${team?.shortName ?: "PL"} • £${p.price}m", color = Color.White.copy(alpha = 0.6f), fontSize = 10.sp)
                                    }
                                }
                                Text("${p.totalPoints} pts", color = FplGreen, fontWeight = FontWeight.ExtraBold, fontSize = 12.sp)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { pickingSlot = 0 }) {
                    Text("Back", color = FplCyan)
                }
            }
        )
        return
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = FplSurface,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Default.CompareArrows, contentDescription = null, tint = FplGreen)
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Head-to-Head Comparison",
                    color = Color.White,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                // كروت اللاعبين في الأعلى (اضغط لتغيير أي لاعب)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ComparePlayerHeaderSlot(
                        player = playerA,
                        team = playerA?.let { teamsMap[it.teamId] },
                        accentColor = FplGreen,
                        onClick = { pickingSlot = 1 },
                        modifier = Modifier.weight(1f)
                    )

                    Text(
                        text = "VS",
                        color = FplPink,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 14.sp
                    )

                    ComparePlayerHeaderSlot(
                        player = playerB,
                        team = playerB?.let { teamsMap[it.teamId] },
                        accentColor = FplCyan,
                        onClick = { pickingSlot = 2 },
                        modifier = Modifier.weight(1f)
                    )
                }

                val pA = playerA
                val pB = playerB
                if (pA != null && pB != null) {
                    Spacer(modifier = Modifier.height(4.dp))
                    ComparisonStatBar(
                        label = "Total Points",
                        valA = pA.totalPoints.toDouble(),
                        valB = pB.totalPoints.toDouble(),
                        displayA = "${pA.totalPoints}",
                        displayB = "${pB.totalPoints}"
                    )
                    ComparisonStatBar(
                        label = "GW Points",
                        valA = pA.gwPoints.toDouble(),
                        valB = pB.gwPoints.toDouble(),
                        displayA = "${pA.gwPoints}",
                        displayB = "${pB.gwPoints}"
                    )
                    ComparisonStatBar(
                        label = "Form",
                        valA = pA.form.toDoubleOrNull() ?: 0.0,
                        valB = pB.form.toDoubleOrNull() ?: 0.0,
                        displayA = pA.form,
                        displayB = pB.form
                    )
                    ComparisonStatBar(
                        label = "Goals Scored",
                        valA = pA.goalsScored.toDouble(),
                        valB = pB.goalsScored.toDouble(),
                        displayA = "${pA.goalsScored}",
                        displayB = "${pA.goalsScored}"
                    )
                    ComparisonStatBar(
                        label = "Assists",
                        valA = pA.assists.toDouble(),
                        valB = pB.assists.toDouble(),
                        displayA = "${pA.assists}",
                        displayB = "${pB.assists}"
                    )
                    ComparisonStatBar(
                        label = "Bonus Points",
                        valA = pA.bonus.toDouble(),
                        valB = pB.bonus.toDouble(),
                        displayA = "${pA.bonus}",
                        displayB = "${pB.bonus}"
                    )
                    ComparisonStatBar(
                        label = "Price (£m)",
                        valA = pA.price,
                        valB = pB.price,
                        displayA = "£${pA.price}m",
                        displayB = "£${pB.price}m",
                        lowerIsBetter = true
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                colors = ButtonDefaults.buttonColors(containerColor = FplGreen)
            ) {
                Text("Done", color = FplPurple, fontWeight = FontWeight.ExtraBold)
            }
        }
    )
}

@Composable
private fun ComparePlayerHeaderSlot(
    player: PlayerDto?,
    team: TeamDto?,
    accentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(FplDarkBg.copy(alpha = 0.8f))
            .border(1.dp, accentColor.copy(alpha = 0.5f), RoundedCornerShape(14.dp))
            .clickable { onClick() }
            .padding(vertical = 10.dp, horizontal = 6.dp)
    ) {
        if (player != null) {
            TeamKitIcon(
                teamCode = team?.code,
                teamShort = team?.shortName ?: "PL",
                isGoalkeeper = player.position == 1,
                modifier = Modifier.size(42.dp)
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = player.name,
                color = Color.White,
                fontSize = 13.sp,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "Tap to change",
                color = accentColor,
                fontSize = 9.sp,
                fontWeight = FontWeight.SemiBold
            )
        } else {
            Icon(Icons.Default.Add, contentDescription = null, tint = accentColor)
            Text("Select Player", color = Color.White, fontSize = 11.sp)
        }
    }
}

@Composable
private fun ComparisonStatBar(
    label: String,
    valA: Double,
    valB: Double,
    displayA: String,
    displayB: String,
    lowerIsBetter: Boolean = false
) {
    val aWins = if (lowerIsBetter) valA < valB else valA > valB
    val bWins = if (lowerIsBetter) valB < valA else valB > valA

    val total = (valA + valB).takeIf { it > 0.0 } ?: 1.0
    val ratioA = (valA / total).toFloat().coerceIn(0.08f, 0.92f)

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = displayA,
                color = if (aWins) FplGreen else Color.White.copy(alpha = 0.7f),
                fontWeight = if (aWins) FontWeight.ExtraBold else FontWeight.Medium,
                fontSize = 12.sp
            )
            Text(
                text = label,
                color = Color.White.copy(alpha = 0.65f),
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )
            Text(
                text = displayB,
                color = if (bWins) FplCyan else Color.White.copy(alpha = 0.7f),
                fontWeight = if (bWins) FontWeight.ExtraBold else FontWeight.Medium,
                fontSize = 12.sp
            )
        }

        Spacer(modifier = Modifier.height(4.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(CircleShape)
                .background(FplDarkBg)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .weight(ratioA)
                    .background(if (aWins) FplGreen else FplGreen.copy(alpha = 0.35f))
            )
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .weight(1f - ratioA)
                    .background(if (bWins) FplCyan else FplCyan.copy(alpha = 0.35f))
            )
        }
    }
}