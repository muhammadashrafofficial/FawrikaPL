package com.example.fawrikapl.features.market

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.fawrikapl.core.designsystem.PlayerListItem
import com.example.fawrikapl.core.model.PlayerDto
import com.example.fawrikapl.core.model.TeamDto
import com.example.fawrikapl.ui.theme.FplGreen
import com.example.fawrikapl.ui.theme.FplPurple

@Composable
fun MarketScreen(
    players: List<PlayerDto>,
    teamsMap: Map<Int, TeamDto>,
    favoriteIds: Set<Int>,
    onToggleFav: (Int) -> Unit,
    onPlayerClick: (PlayerDto) -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedPos by remember { mutableStateOf(0) }

    val filteredPlayers = remember(players, searchQuery, selectedPos) {
        players.filter { player ->
            val matchesSearch = player.name.contains(searchQuery, ignoreCase = true)
            val matchesPos = selectedPos == 0 || player.position == selectedPos
            matchesSearch && matchesPos
        }
    }

    Column(modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = { Text("Search for players", color = Color.White.copy(0.5f)) },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = FplGreen) },
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = FplGreen,
                unfocusedBorderColor = Color.White.copy(alpha = 0.2f),
                focusedTextColor = Color.White,
                unfocusedTextColor = Color.White
            ),
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(12.dp))

        val positions = listOf(0 to "All", 1 to "GK", 2 to "DEF", 3 to "MID", 4 to "FWD")
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(items = positions, key = { it.first }) { (posId, posTitle) ->
                FilterChip(
                    selected = selectedPos == posId,
                    onClick = { selectedPos = posId },
                    label = { Text(posTitle, fontWeight = FontWeight.Bold) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = FplGreen,
                        selectedLabelColor = FplPurple,
                        labelColor = Color.White
                    )
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        LazyColumn(
            contentPadding = PaddingValues(bottom = 110.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Best Practice: إضافة الـ key لتحسين أداء البحث بشكل جذري
            items(items = filteredPlayers, key = { it.id }) { player ->
                PlayerListItem(
                    player = player,
                    teamName = teamsMap[player.teamId]?.shortName ?: "",
                    isFavorite = favoriteIds.contains(player.id),
                    onToggleFav = { onToggleFav(player.id) },
                    onClick = { onPlayerClick(player) }
                )
            }
        }
    }
}