// ==========================================
// File: MarketScreen.kt
// ==========================================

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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.CompareArrows
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.fawrikapl.core.designsystem.PlayerListItem
import com.example.fawrikapl.core.designsystem.SafeVectorClubBadge
import com.example.fawrikapl.core.designsystem.TeamKitIcon
import com.example.fawrikapl.core.designsystem.bottomBarContentPadding
import com.example.fawrikapl.core.model.FixtureDto
import com.example.fawrikapl.core.model.PlayerDto
import com.example.fawrikapl.core.model.TeamDto
import com.example.fawrikapl.core.model.UpcomingFixtureUi
import com.example.fawrikapl.core.model.isFinished
import com.example.fawrikapl.ui.theme.FplCyan
import com.example.fawrikapl.ui.theme.FplDarkBg
import com.example.fawrikapl.ui.theme.FplGreen
import com.example.fawrikapl.ui.theme.FplPink
import com.example.fawrikapl.ui.theme.FplPurple
import com.example.fawrikapl.ui.theme.FplSurface
import com.example.fawrikapl.ui.theme.FplText
import androidx.compose.runtime.LaunchedEffect
import com.example.fawrikapl.core.data.FixturesRepository
import com.example.fawrikapl.core.designsystem.TeamBadgeIcon


@Composable
fun MarketScreen(
    players: List<PlayerDto>,
    teamsMap: Map<Int, TeamDto>,
    fixtures: List<FixtureDto> = emptyList(),
    onPlayerClick: (PlayerDto) -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedPositionFilter by remember { mutableIntStateOf(0) } // 0 = All, 1=GKP, 2=DEF, 3=MID, 4=FWD
    var selectedTeamFilter by remember { mutableIntStateOf(0) }     // 0 = All Teams, -1 = Sort A-Z by Team, >0 = Specific Team ID
    var showCompareModal by remember { mutableStateOf(false) }

    var positionMenuExpanded by remember { mutableStateOf(false) }
    var teamMenuExpanded by remember { mutableStateOf(false) }

    val positions = remember {
        listOf(
            0 to "All Positions",
            1 to "Goalkeepers",
            2 to "Defenders",
            3 to "Midfielders",
            4 to "Forwards"
        )
    }

    val sortedTeams = remember(teamsMap) {
        teamsMap.values.sortedBy { it.name }
    }

    val filteredPlayers = remember(players, searchQuery, selectedPositionFilter, selectedTeamFilter, teamsMap) {
        val baseSequence = players
            .asSequence()
            .filter { selectedPositionFilter == 0 || it.position == selectedPositionFilter }
            .filter { selectedTeamFilter <= 0 || it.teamId == selectedTeamFilter }
            .filter {
                searchQuery.isBlank() || it.name.contains(searchQuery, ignoreCase = true) ||
                        (teamsMap[it.teamId]?.name?.contains(searchQuery, ignoreCase = true) == true) ||
                        (teamsMap[it.teamId]?.shortName?.contains(searchQuery, ignoreCase = true) == true)
            }

        val sortedSequence = if (selectedTeamFilter == -1) {
            baseSequence.sortedWith(
                compareBy<PlayerDto> { teamsMap[it.teamId]?.name ?: "ZZZ" }
                    .thenByDescending { it.totalPoints }
            )
        } else {
            baseSequence.sortedByDescending { it.totalPoints }
        }

        sortedSequence.take(150).toList()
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
            Column {
                Text(
                    text = "Players Market",
                    color = FplText,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    text = "Search stats or compare\n2 players head-to-head",
                    color = FplText.copy(alpha = 0.6f),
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
                    imageVector = Icons.AutoMirrored.Filled.CompareArrows,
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
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = { Text("Search player or club...", color = FplText.copy(alpha = 0.5f)) },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = FplGreen) },
            singleLine = true,
            colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = FplText,
                unfocusedTextColor = FplText,
                focusedBorderColor = FplGreen,
                unfocusedBorderColor = FplText.copy(alpha = 0.2f),
                focusedContainerColor = FplSurface,
                unfocusedContainerColor = FplSurface
            ),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(10.dp))

        // صف الزرين: زر واحد للمراكز (Position) + زر واحد للفرق (Team / Sort by Team)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // 1. زر اختيار المركز (Position)
            Box(modifier = Modifier.weight(1f)) {
                val activePosLabel = when (selectedPositionFilter) {
                    1 -> "Pos: GKP"
                    2 -> "Pos: DEF"
                    3 -> "Pos: MID"
                    4 -> "Pos: FWD"
                    else -> "Position: All"
                }
                val isPosFiltered = selectedPositionFilter != 0

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (isPosFiltered) FplGreen else FplSurface)
                        .border(
                            width = 1.dp,
                            color = if (isPosFiltered) FplGreen else FplText.copy(alpha = 0.15f),
                            shape = RoundedCornerShape(12.dp)
                        )
                        .clickable { positionMenuExpanded = true }
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.FilterList,
                            contentDescription = null,
                            tint = if (isPosFiltered) FplPurple else FplGreen,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = activePosLabel,
                            color = if (isPosFiltered) FplPurple else FplText,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 12.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Icon(
                        imageVector = Icons.Default.ArrowDropDown,
                        contentDescription = null,
                        tint = if (isPosFiltered) FplPurple else FplText.copy(alpha = 0.7f),
                        modifier = Modifier.size(18.dp)
                    )
                }

                DropdownMenu(
                    expanded = positionMenuExpanded,
                    onDismissRequest = { positionMenuExpanded = false },
                    modifier = Modifier.background(FplSurface)
                ) {
                    positions.forEach { (posId, label) ->
                        val isSelected = selectedPositionFilter == posId
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = label,
                                    color = if (isSelected) FplGreen else FplText,
                                    fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.Medium,
                                    fontSize = 13.sp
                                )
                            },
                            onClick = {
                                selectedPositionFilter = posId
                                positionMenuExpanded = false
                            }
                        )
                    }
                }
            }

            // 2. زر الفلترة والترتيب حسب الفريق (Sort / Filter by Team) بشعار النادي
            Box(modifier = Modifier.weight(1f)) {
                val selectedTeamObj = teamsMap[selectedTeamFilter]
                val activeTeamLabel = when {
                    selectedTeamFilter == 0 -> "Team: All"
                    selectedTeamFilter == -1 -> "Sorted by Team"
                    else -> "Club: ${selectedTeamObj?.shortName ?: "Team"}"
                }
                val isTeamActive = selectedTeamFilter != 0

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (isTeamActive) FplCyan else FplSurface)
                        .border(
                            width = 1.dp,
                            color = if (isTeamActive) FplCyan else FplText.copy(alpha = 0.15f),
                            shape = RoundedCornerShape(12.dp)
                        )
                        .clickable { teamMenuExpanded = true }
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (selectedTeamObj != null) {
                            TeamBadgeIcon(
                                teamCode = selectedTeamObj.code,
                                teamShort = selectedTeamObj.shortName,
                                modifier = Modifier.size(18.dp)
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Default.Groups,
                                contentDescription = null,
                                tint = if (isTeamActive) FplPurple else FplCyan,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = activeTeamLabel,
                            color = if (isTeamActive) FplPurple else FplText,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 12.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Icon(
                        imageVector = Icons.Default.ArrowDropDown,
                        contentDescription = null,
                        tint = if (isTeamActive) FplPurple else FplText.copy(alpha = 0.7f),
                        modifier = Modifier.size(18.dp)
                    )
                }

                DropdownMenu(
                    expanded = teamMenuExpanded,
                    onDismissRequest = { teamMenuExpanded = false },
                    modifier = Modifier
                        .background(FplSurface)
                        .heightIn(max = 360.dp)
                ) {
                    DropdownMenuItem(
                        text = {
                            Text(
                                text = "All Teams (By Points)",
                                color = if (selectedTeamFilter == 0) FplGreen else FplText,
                                fontWeight = if (selectedTeamFilter == 0) FontWeight.ExtraBold else FontWeight.Medium,
                                fontSize = 13.sp
                            )
                        },
                        onClick = {
                            selectedTeamFilter = 0
                            teamMenuExpanded = false
                        }
                    )

                    DropdownMenuItem(
                        text = {
                            Text(
                                text = "Sort All by Team (A - Z)",
                                color = if (selectedTeamFilter == -1) FplCyan else FplText,
                                fontWeight = if (selectedTeamFilter == -1) FontWeight.ExtraBold else FontWeight.Medium,
                                fontSize = 13.sp
                            )
                        },
                        onClick = {
                            selectedTeamFilter = -1
                            teamMenuExpanded = false
                        }
                    )

                    sortedTeams.forEach { team ->
                        val isSelected = selectedTeamFilter == team.id
                        DropdownMenuItem(
                            leadingIcon = {
                                TeamBadgeIcon(
                                    teamCode = team.code,
                                    teamShort = team.shortName,
                                    modifier = Modifier.size(26.dp)
                                )
                            },
                            text = {
                                Text(
                                    text = team.name,
                                    color = if (isSelected) FplGreen else FplText,
                                    fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.Medium,
                                    fontSize = 13.sp
                                )
                            },
                            onClick = {
                                selectedTeamFilter = team.id
                                teamMenuExpanded = false
                            }
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(bottom = bottomBarContentPadding())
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

    if (showCompareModal) {
        PlayerVsPlayerDialog(
            allPlayers = players,
            teamsMap = teamsMap,
            fixtures = fixtures,
            onDismiss = { showCompareModal = false }
        )
    }
}

@Composable
fun PlayerVsPlayerDialog(
    allPlayers: List<PlayerDto>,
    teamsMap: Map<Int, TeamDto>,
    fixtures: List<FixtureDto> = emptyList(),
    onDismiss: () -> Unit
) {
    val sortedTop = remember(allPlayers) { allPlayers.sortedByDescending { it.totalPoints } }

    var selectedPlayerAId by remember { mutableStateOf<Int?>(null) }
    var selectedPlayerBId by remember { mutableStateOf<Int?>(null) }

    val playerA = remember(allPlayers, selectedPlayerAId) {
        if (selectedPlayerAId != null) allPlayers.find { it.id == selectedPlayerAId }
        else sortedTop.getOrNull(0)
    }
    val playerB = remember(allPlayers, selectedPlayerBId) {
        if (selectedPlayerBId != null) allPlayers.find { it.id == selectedPlayerBId }
        else sortedTop.getOrNull(1)
    }

    var pickingSlot by remember { mutableIntStateOf(0) }
    var pickerQuery by remember { mutableStateOf("") }

    var loadedFixtures by remember(fixtures) { mutableStateOf(fixtures) }

    LaunchedEffect(Unit) {
        if (loadedFixtures.isEmpty()) {
            try {
                loadedFixtures = (1..38).flatMap { gw ->
                    FixturesRepository.getGameweek(gw, force = false)
                }
            } catch (_: Exception) {
            }
        }
    }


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
                    color = FplText,
                    fontWeight = FontWeight.ExtraBold
                )
            },
            text = {
                Column(modifier = Modifier.height(360.dp)) {
                    OutlinedTextField(
                        value = pickerQuery,
                        onValueChange = { pickerQuery = it },
                        placeholder = { Text("Search player...", color = FplText.copy(alpha = 0.5f)) },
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
                                        if (pickingSlot == 1) selectedPlayerAId = p.id else selectedPlayerBId = p.id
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
                                        Text(p.name, color = FplText, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                        Text("${team?.shortName ?: "PL"} • £${p.price}m", color = FplText.copy(alpha = 0.6f), fontSize = 10.sp)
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
                Icon(Icons.AutoMirrored.Filled.CompareArrows, contentDescription = null, tint = FplGreen)
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Head-to-Head Comparison",
                    color = FplText,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .heightIn(max = 460.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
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
                    if (loadedFixtures.isNotEmpty()) {
                        val nextA = remember(pA.teamId, loadedFixtures, teamsMap) {
                            resolveNextFixtures(pA.teamId, loadedFixtures, teamsMap, 5)
                        }
                        val nextB = remember(pB.teamId, loadedFixtures, teamsMap) {
                            resolveNextFixtures(pB.teamId, loadedFixtures, teamsMap, 5)
                        }
                        if (nextA.isNotEmpty() || nextB.isNotEmpty()) {
                            Next5FixturesCompareSection(fixturesA = nextA, fixturesB = nextB)
                        }
                    }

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
                        label = "Points / Game",
                        valA = pA.pointsPerGame.toDoubleOrNull() ?: 0.0,
                        valB = pB.pointsPerGame.toDoubleOrNull() ?: 0.0,
                        displayA = pA.pointsPerGame,
                        displayB = pB.pointsPerGame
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
                        displayB = "${pB.goalsScored}"
                    )
                    ComparisonStatBar(
                        label = "xG (Expected Goals)",
                        valA = pA.expectedGoals.toDoubleOrNull() ?: 0.0,
                        valB = pB.expectedGoals.toDoubleOrNull() ?: 0.0,
                        displayA = pA.expectedGoals,
                        displayB = pB.expectedGoals
                    )
                    ComparisonStatBar(
                        label = "Assists",
                        valA = pA.assists.toDouble(),
                        valB = pB.assists.toDouble(),
                        displayA = "${pA.assists}",
                        displayB = "${pB.assists}"
                    )
                    ComparisonStatBar(
                        label = "xA (Expected Assists)",
                        valA = pA.expectedAssists.toDoubleOrNull() ?: 0.0,
                        valB = pB.expectedAssists.toDoubleOrNull() ?: 0.0,
                        displayA = pA.expectedAssists,
                        displayB = pB.expectedAssists
                    )
                    ComparisonStatBar(
                        label = "ICT Index",
                        valA = pA.ictIndex.toDoubleOrNull() ?: 0.0,
                        valB = pB.ictIndex.toDoubleOrNull() ?: 0.0,
                        displayA = pA.ictIndex,
                        displayB = pB.ictIndex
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
                    ComparisonStatBar(
                        label = "Starts",
                        valA = pA.starts.toDouble(),
                        valB = pB.starts.toDouble(),
                        displayA = "${pA.starts}",
                        displayB = "${pB.starts}"
                    )
                    ComparisonStatBar(
                        label = "Minutes Played",
                        valA = pA.minutes.toDouble(),
                        valB = pB.minutes.toDouble(),
                        displayA = "${pA.minutes}",
                        displayB = "${pB.minutes}"
                    )
                    ComparisonStatBar(
                        label = "Clean Sheets",
                        valA = pA.cleanSheets.toDouble(),
                        valB = pB.cleanSheets.toDouble(),
                        displayA = "${pA.cleanSheets}",
                        displayB = "${pB.cleanSheets}"
                    )
                    ComparisonStatBar(
                        label = "Own Goals",
                        valA = pA.ownGoals.toDouble(),
                        valB = pB.ownGoals.toDouble(),
                        displayA = "${pA.ownGoals}",
                        displayB = "${pB.ownGoals}",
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

private fun resolveNextFixtures(
    teamId: Int,
    fixtures: List<FixtureDto>,
    teamsMap: Map<Int, TeamDto>,
    limit: Int = 5
): List<UpcomingFixtureUi> {
    return fixtures
        .asSequence()
        .filter { !it.isFinished && it.event != null && (it.teamH == teamId || it.teamA == teamId) }
        .sortedBy { it.event }
        .take(limit)
        .map { f ->
            val isHome = f.teamH == teamId
            val oppId = if (isHome) f.teamA else f.teamH
            val diff = if (isHome) f.teamHDifficulty else f.teamADifficulty
            UpcomingFixtureUi(
                event = f.event ?: 0,
                opponentShortName = teamsMap[oppId]?.shortName ?: "TBD",
                isHome = isHome,
                difficulty = diff
            )
        }
        .toList()
}

private fun fdrBgColor(difficulty: Int): Color = when (difficulty) {
    1 -> Color(0xFF01FC7A)
    2 -> Color(0xFF00FF87)
    3 -> Color(0xFFE7E7E7)
    4 -> Color(0xFFFF1751)
    else -> Color(0xFF80072D)
}

private fun fdrTextColor(difficulty: Int): Color = when (difficulty) {
    1, 2, 3 -> Color(0xFF1A0024)
    else -> Color.White
}

@Composable
private fun Next5FixturesCompareSection(
    fixturesA: List<UpcomingFixtureUi>,
    fixturesB: List<UpcomingFixtureUi>
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(FplDarkBg.copy(alpha = 0.7f))
            .padding(8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            text = "NEXT 5 FIXTURES (FDR)",
            color = FplText.copy(alpha = 0.7f),
            fontSize = 10.sp,
            fontWeight = FontWeight.ExtraBold,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                fixturesA.forEach { fix ->
                    FixtureDifficultyChip(fix)
                }
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                fixturesB.forEach { fix ->
                    FixtureDifficultyChip(fix)
                }
            }
        }
    }
}

@Composable
private fun FixtureDifficultyChip(fixture: UpcomingFixtureUi) {
    val bg = fdrBgColor(fixture.difficulty)
    val fg = fdrTextColor(fixture.difficulty)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(6.dp))
            .background(bg)
            .padding(horizontal = 6.dp, vertical = 3.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = "GW${fixture.event}",
            color = fg.copy(alpha = 0.75f),
            fontSize = 9.sp,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = "${fixture.opponentShortName} (${if (fixture.isHome) "H" else "A"})",
            color = fg,
            fontSize = 10.sp,
            fontWeight = FontWeight.ExtraBold
        )
    }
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
                color = FplText,
                fontSize = 13.sp,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "Tap to change",
                color = accentColor,
                fontSize = 10.sp,
                fontWeight = FontWeight.SemiBold
            )
        } else {
            Icon(Icons.Default.Add, contentDescription = null, tint = accentColor)
            Text("Select Player", color = FplText, fontSize = 11.sp)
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
    val isTie = kotlin.math.abs(valA - valB) < 0.001
    val aWins = !isTie && (if (lowerIsBetter) valA < valB else valA > valB)
    val bWins = !isTie && (if (lowerIsBetter) valB < valA else valB > valA)

    val safeA = valA.coerceAtLeast(0.0)
    val safeB = valB.coerceAtLeast(0.0)
    val total = safeA + safeB

    val ratioA = when {
        isTie || total <= 0.0 -> 0.5f
        lowerIsBetter -> (safeB / total).toFloat().coerceIn(0.12f, 0.88f)
        else -> (safeA / total).toFloat().coerceIn(0.12f, 0.88f)
    }

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = displayA,
                color = when {
                    aWins -> FplGreen
                    isTie -> FplText
                    else -> FplText.copy(alpha = 0.6f)
                },
                fontWeight = if (aWins || isTie) FontWeight.ExtraBold else FontWeight.Medium,
                fontSize = 12.sp
            )
            Text(
                text = label,
                color = FplText.copy(alpha = 0.7f),
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )
            Text(
                text = displayB,
                color = when {
                    bWins -> FplCyan
                    isTie -> FplText
                    else -> FplText.copy(alpha = 0.6f)
                },
                fontWeight = if (bWins || isTie) FontWeight.ExtraBold else FontWeight.Medium,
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
                    .background(
                        when {
                            aWins -> FplGreen
                            isTie -> FplGreen.copy(alpha = 0.7f)
                            else -> FplGreen.copy(alpha = 0.25f)
                        }
                    )
            )
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .weight(1f - ratioA)
                    .background(
                        when {
                            bWins -> FplCyan
                            isTie -> FplCyan.copy(alpha = 0.7f)
                            else -> FplCyan.copy(alpha = 0.25f)
                        }
                    )
            )
        }
    }
}
