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
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import com.example.fawrikapl.core.data.FixturesRepository
import com.example.fawrikapl.core.designsystem.FdrPalette
import com.example.fawrikapl.core.designsystem.PlayerListItem
import com.example.fawrikapl.core.designsystem.TeamBadgeIcon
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
import java.util.Locale
import kotlin.coroutines.cancellation.CancellationException
import kotlin.math.abs

private data class PositionFilterOption(
    val id: Int,
    val menuLabel: String,
    val chipLabel: String
)

private data class ComparisonMetric(
    val label: String,
    val valA: Double,
    val valB: Double,
    val displayA: String,
    val displayB: String,
    val lowerIsBetter: Boolean = false
)

private val PositionOptions = listOf(
    PositionFilterOption(0, "All Positions", "Position: All"),
    PositionFilterOption(1, "Goalkeepers", "Pos: GKP"),
    PositionFilterOption(2, "Defenders", "Pos: DEF"),
    PositionFilterOption(3, "Midfielders", "Pos: MID"),
    PositionFilterOption(4, "Forwards", "Pos: FWD")
)

private fun formatPlayerPrice(price: Double): String =
    String.format(Locale.US, "£%.1fm", price)

private fun matchesPlayerQuery(
    player: PlayerDto,
    query: String,
    teamsMap: Map<Int, TeamDto>
): Boolean {
    if (query.isBlank()) return true
    if (player.name.contains(query, ignoreCase = true)) return true
    val team = teamsMap[player.teamId] ?: return false
    return team.name.contains(query, ignoreCase = true) ||
            team.shortName.contains(query, ignoreCase = true)
}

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

    val sortedTeams = remember(teamsMap) {
        teamsMap.values.sortedBy { it.name }
    }

    val filteredPlayers = remember(players, searchQuery, selectedPositionFilter, selectedTeamFilter, teamsMap) {
        val trimmedQuery = searchQuery.trim()
        val baseSequence = players
            .asSequence()
            .filter { selectedPositionFilter == 0 || it.position == selectedPositionFilter }
            .filter { selectedTeamFilter <= 0 || it.teamId == selectedTeamFilter }
            .filter { matchesPlayerQuery(it, trimmedQuery, teamsMap) }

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
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Players Market",
                    color = FplText,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    text = "Search stats or compare 2 players head-to-head",
                    color = FplText.copy(alpha = 0.6f),
                    fontSize = 12.sp
                )
            }

            Spacer(modifier = Modifier.width(8.dp))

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
            trailingIcon = if (searchQuery.isNotEmpty()) {
                {
                    IconButton(onClick = { searchQuery = "" }) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Clear search",
                            tint = FplText.copy(alpha = 0.6f),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            } else null,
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

        // صف الفلترة: المراكز (Position) + الأندية (Team / Sort by Team)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            PositionFilterDropdown(
                selectedPosition = selectedPositionFilter,
                onSelectPosition = { selectedPositionFilter = it },
                modifier = Modifier.weight(1f)
            )

            TeamFilterDropdown(
                selectedTeamFilter = selectedTeamFilter,
                teamsMap = teamsMap,
                sortedTeams = sortedTeams,
                onSelectTeamFilter = { selectedTeamFilter = it },
                modifier = Modifier.weight(1f)
            )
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
private fun PositionFilterDropdown(
    selectedPosition: Int,
    onSelectPosition: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(false) }
    val activeOption = remember(selectedPosition) {
        PositionOptions.find { it.id == selectedPosition } ?: PositionOptions.first()
    }
    val isFiltered = selectedPosition != 0

    Box(modifier = modifier) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(if (isFiltered) FplGreen else FplSurface)
                .border(
                    width = 1.dp,
                    color = if (isFiltered) FplGreen else FplText.copy(alpha = 0.15f),
                    shape = RoundedCornerShape(12.dp)
                )
                .clickable { expanded = true }
                .padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = Icons.Default.FilterList,
                    contentDescription = null,
                    tint = if (isFiltered) FplPurple else FplGreen,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = activeOption.chipLabel,
                    color = if (isFiltered) FplPurple else FplText,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Icon(
                imageVector = Icons.Default.ArrowDropDown,
                contentDescription = null,
                tint = if (isFiltered) FplPurple else FplText.copy(alpha = 0.7f),
                modifier = Modifier.size(18.dp)
            )
        }

        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            modifier = Modifier.background(FplSurface)
        ) {
            PositionOptions.forEach { option ->
                val isSelected = selectedPosition == option.id
                DropdownMenuItem(
                    text = {
                        Text(
                            text = option.menuLabel,
                            color = if (isSelected) FplGreen else FplText,
                            fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.Medium,
                            fontSize = 13.sp
                        )
                    },
                    onClick = {
                        onSelectPosition(option.id)
                        expanded = false
                    }
                )
            }
        }
    }
}

@Composable
private fun TeamFilterDropdown(
    selectedTeamFilter: Int,
    teamsMap: Map<Int, TeamDto>,
    sortedTeams: List<TeamDto>,
    onSelectTeamFilter: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(false) }
    val selectedTeamObj = teamsMap[selectedTeamFilter]
    val activeTeamLabel = when {
        selectedTeamFilter == 0 -> "Team: All"
        selectedTeamFilter == -1 -> "Sorted by Team"
        else -> "Club: ${selectedTeamObj?.shortName ?: "Team"}"
    }
    val isTeamActive = selectedTeamFilter != 0

    Box(modifier = modifier) {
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
                .clickable { expanded = true }
                .padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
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
            expanded = expanded,
            onDismissRequest = { expanded = false },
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
                    onSelectTeamFilter(0)
                    expanded = false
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
                    onSelectTeamFilter(-1)
                    expanded = false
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
                        onSelectTeamFilter(team.id)
                        expanded = false
                    }
                )
            }
        }
    }
}

@Composable
fun PlayerVsPlayerDialog(
    allPlayers: List<PlayerDto>,
    teamsMap: Map<Int, TeamDto>,
    fixtures: List<FixtureDto> = emptyList(),
    onDismiss: () -> Unit
) {
    val playersById = remember(allPlayers) { allPlayers.associateBy { it.id } }
    val sortedTop = remember(allPlayers) { allPlayers.sortedByDescending { it.totalPoints } }

    var selectedPlayerAId by remember { mutableStateOf<Int?>(null) }
    var selectedPlayerBId by remember { mutableStateOf<Int?>(null) }

    val playerA = remember(playersById, sortedTop, selectedPlayerAId) {
        selectedPlayerAId?.let { playersById[it] } ?: sortedTop.getOrNull(0)
    }
    val playerB = remember(playersById, sortedTop, selectedPlayerBId) {
        selectedPlayerBId?.let { playersById[it] } ?: sortedTop.getOrNull(1)
    }

    var pickingSlot by remember { mutableIntStateOf(0) }
    var pickerQuery by remember { mutableStateOf("") }

    var loadedFixtures by remember(fixtures) { mutableStateOf(fixtures) }

    LaunchedEffect(fixtures.isEmpty()) {
        if (loadedFixtures.isEmpty()) {
            try {
                loadedFixtures = FixturesRepository.getSeason()
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
            }
        }
    }

    if (pickingSlot != 0) {
        PlayerComparePickerDialog(
            slotNumber = pickingSlot,
            sortedPlayers = sortedTop,
            teamsMap = teamsMap,
            query = pickerQuery,
            onQueryChange = { pickerQuery = it },
            onSelectPlayer = { chosenPlayer ->
                if (pickingSlot == 1) {
                    selectedPlayerAId = chosenPlayer.id
                } else {
                    selectedPlayerBId = chosenPlayer.id
                }
                pickingSlot = 0
                pickerQuery = ""
            },
            onBack = {
                pickingSlot = 0
                pickerQuery = ""
            }
        )
        return
    }

    val comparisonMetrics = remember(playerA, playerB) {
        val pA = playerA ?: return@remember emptyList()
        val pB = playerB ?: return@remember emptyList()
        buildComparisonMetrics(pA, pB)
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

                    comparisonMetrics.forEach { metric ->
                        ComparisonStatBar(metric = metric)
                    }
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
private fun PlayerComparePickerDialog(
    slotNumber: Int,
    sortedPlayers: List<PlayerDto>,
    teamsMap: Map<Int, TeamDto>,
    query: String,
    onQueryChange: (String) -> Unit,
    onSelectPlayer: (PlayerDto) -> Unit,
    onBack: () -> Unit
) {
    val searchResults = remember(sortedPlayers, query, teamsMap) {
        val trimmed = query.trim()
        if (trimmed.isBlank()) {
            sortedPlayers.take(50)
        } else {
            sortedPlayers
                .asSequence()
                .filter { matchesPlayerQuery(it, trimmed, teamsMap) }
                .take(50)
                .toList()
        }
    }

    AlertDialog(
        onDismissRequest = onBack,
        containerColor = FplSurface,
        title = {
            Text(
                text = "Select Player $slotNumber",
                color = FplText,
                fontWeight = FontWeight.ExtraBold
            )
        },
        text = {
            Column(modifier = Modifier.height(360.dp)) {
                OutlinedTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    placeholder = { Text("Search player or club...", color = FplText.copy(alpha = 0.5f)) },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = FplGreen) },
                    trailingIcon = if (query.isNotEmpty()) {
                        {
                            IconButton(onClick = { onQueryChange("") }) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Clear search",
                                    tint = FplText.copy(alpha = 0.6f),
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    } else null,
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
                                .clickable { onSelectPlayer(p) }
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                TeamKitIcon(
                                    teamCode = team?.code,
                                    teamShort = team?.shortName ?: "PL",
                                    isGoalkeeper = p.position == 1,
                                    modifier = Modifier.size(32.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Column {
                                    Text(
                                        text = p.name,
                                        color = FplText,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${team?.shortName ?: "PL"} • ${p.positionName} • ${formatPlayerPrice(p.price)}",
                                        color = FplText.copy(alpha = 0.6f),
                                        fontSize = 10.sp
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "${p.totalPoints} pts",
                                color = FplGreen,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 12.sp
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onBack) {
                Text("Back", color = FplCyan)
            }
        }
    )
}

private fun buildComparisonMetrics(pA: PlayerDto, pB: PlayerDto): List<ComparisonMetric> = listOf(
    ComparisonMetric("Total Points", pA.totalPoints.toDouble(), pB.totalPoints.toDouble(), "${pA.totalPoints}", "${pB.totalPoints}"),
    ComparisonMetric("GW Points", pA.gwPoints.toDouble(), pB.gwPoints.toDouble(), "${pA.gwPoints}", "${pB.gwPoints}"),
    ComparisonMetric("Points / Game", pA.pointsPerGame.toDoubleOrNull() ?: 0.0, pB.pointsPerGame.toDoubleOrNull() ?: 0.0, pA.pointsPerGame, pB.pointsPerGame),
    ComparisonMetric("Form", pA.form.toDoubleOrNull() ?: 0.0, pB.form.toDoubleOrNull() ?: 0.0, pA.form, pB.form),
    ComparisonMetric("Goals Scored", pA.goalsScored.toDouble(), pB.goalsScored.toDouble(), "${pA.goalsScored}", "${pB.goalsScored}"),
    ComparisonMetric("xG (Expected Goals)", pA.expectedGoals.toDoubleOrNull() ?: 0.0, pB.expectedGoals.toDoubleOrNull() ?: 0.0, pA.expectedGoals, pB.expectedGoals),
    ComparisonMetric("Assists", pA.assists.toDouble(), pB.assists.toDouble(), "${pA.assists}", "${pB.assists}"),
    ComparisonMetric("xA (Expected Assists)", pA.expectedAssists.toDoubleOrNull() ?: 0.0, pB.expectedAssists.toDoubleOrNull() ?: 0.0, pA.expectedAssists, pB.expectedAssists),
    ComparisonMetric("ICT Index", pA.ictIndex.toDoubleOrNull() ?: 0.0, pB.ictIndex.toDoubleOrNull() ?: 0.0, pA.ictIndex, pB.ictIndex),
    ComparisonMetric("Bonus Points", pA.bonus.toDouble(), pB.bonus.toDouble(), "${pA.bonus}", "${pB.bonus}"),
    ComparisonMetric("Price (£m)", pA.price, pB.price, formatPlayerPrice(pA.price), formatPlayerPrice(pB.price), lowerIsBetter = true),
    ComparisonMetric("Starts", pA.starts.toDouble(), pB.starts.toDouble(), "${pA.starts}", "${pB.starts}"),
    ComparisonMetric("Minutes Played", pA.minutes.toDouble(), pB.minutes.toDouble(), "${pA.minutes}", "${pB.minutes}"),
    ComparisonMetric("Clean Sheets", pA.cleanSheets.toDouble(), pB.cleanSheets.toDouble(), "${pA.cleanSheets}", "${pB.cleanSheets}"),
    ComparisonMetric("Own Goals", pA.ownGoals.toDouble(), pB.ownGoals.toDouble(), "${pA.ownGoals}", "${pB.ownGoals}", lowerIsBetter = true)
)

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
    val bg = FdrPalette.bg(fixture.difficulty)
    val fg = FdrPalette.text(fixture.difficulty)
    val oppLabel = buildString {
        append("${fixture.opponentShortName} (${if (fixture.isHome) "H" else "A"})")
        if (FdrPalette.showNumbers) {
            append(" ${fixture.difficulty}")
        }
    }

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
            text = oppLabel,
            color = fg,
            fontSize = 10.sp,
            fontWeight = FontWeight.ExtraBold,
            maxLines = 1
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
private fun ComparisonStatBar(metric: ComparisonMetric) {
    val isTie = abs(metric.valA - metric.valB) < 0.001
    val aWins = !isTie && (if (metric.lowerIsBetter) metric.valA < metric.valB else metric.valA > metric.valB)
    val bWins = !isTie && (if (metric.lowerIsBetter) metric.valB < metric.valA else metric.valB > metric.valA)

    val safeA = metric.valA.coerceAtLeast(0.0)
    val safeB = metric.valB.coerceAtLeast(0.0)
    val total = safeA + safeB

    val ratioA = when {
        isTie || total <= 0.0 -> 0.5f
        metric.lowerIsBetter -> (safeB / total).toFloat().coerceIn(0.12f, 0.88f)
        else -> (safeA / total).toFloat().coerceIn(0.12f, 0.88f)
    }

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = metric.displayA,
                color = when {
                    aWins -> FplGreen
                    isTie -> FplText
                    else -> FplText.copy(alpha = 0.6f)
                },
                fontWeight = if (aWins || isTie) FontWeight.ExtraBold else FontWeight.Medium,
                fontSize = 12.sp
            )
            Text(
                text = metric.label,
                color = FplText.copy(alpha = 0.7f),
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )
            Text(
                text = metric.displayB,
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