// ==========================================
// File: MarketScreen.kt
// ==========================================

package com.fawrika.app.features.market

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.CompareArrows
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fawrika.app.core.designsystem.FplGreen
import com.fawrika.app.core.designsystem.FplPurple
import com.fawrika.app.core.designsystem.FplSurface
import com.fawrika.app.core.designsystem.FplText
import com.fawrika.app.core.designsystem.PlayerListItem
import com.fawrika.app.core.designsystem.bottomBarContentPadding
import com.fawrika.app.core.localization.tr
import com.fawrika.app.core.model.FixtureDto
import com.fawrika.app.core.model.PlayerDto
import com.fawrika.app.core.model.TeamDto
import java.util.Locale

internal fun formatPlayerPrice(price: Double): String =
    String.format(Locale.US, "£%.1fm", price)

internal fun matchesPlayerQuery(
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
                    text = tr("سوق اللاعبين", "Players Market"),
                    color = FplText,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    text = tr("ابحث في الإحصائيات أو قارن بين لاعبين", "Search stats or compare 2 players head-to-head"),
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
                    contentDescription = tr("مقارنة", "Compare"),
                    tint = FplPurple,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = tr("مقارنة VS", "VS Compare"),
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
            placeholder = { Text(tr("ابحث عن لاعب أو نادي...", "Search player or club..."), color = FplText.copy(alpha = 0.5f)) },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = FplGreen) },
            trailingIcon = if (searchQuery.isNotEmpty()) {
                {
                    IconButton(onClick = { searchQuery = "" }) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = tr("مسح البحث", "Clear search"),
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
