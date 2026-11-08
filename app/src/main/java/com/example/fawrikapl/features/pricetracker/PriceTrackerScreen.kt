package com.example.fawrikapl.features.pricetracker

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.fawrikapl.core.model.PlayerDto
import com.example.fawrikapl.core.model.TeamDto
import com.example.fawrikapl.ui.theme.FplCyan
import com.example.fawrikapl.ui.theme.FplGreen
import com.example.fawrikapl.ui.theme.FplPink
import com.example.fawrikapl.ui.theme.FplPurple
import com.example.fawrikapl.ui.theme.FplSurface

enum class PriceFilterTab(val title: String) {
    RISERS("Price up"),
    FALLERS("Price down"),
    HOT_TRANSFERS("Tonight change")
}

@Composable
fun PriceTrackerScreen(
    players: List<PlayerDto>,
    teamsMap: Map<Int, TeamDto>,
    onPlayerClick: (PlayerDto) -> Unit
) {
    var selectedTab by remember { mutableStateOf(PriceFilterTab.RISERS) }

    // إحصائيات سريعة للجولة
    val risersCount = remember(players) { players.count { it.costChangeEvent > 0 } }
    val fallersCount = remember(players) { players.count { it.costChangeEvent < 0 } }

    val displayedPlayers = remember(players, selectedTab) {
        when (selectedTab) {
            PriceFilterTab.RISERS -> players
                .filter { it.costChangeEvent > 0 }
                .sortedWith(compareByDescending<PlayerDto> { it.costChangeEvent }.thenByDescending { it.transfersInEvent })

            PriceFilterTab.FALLERS -> players
                .filter { it.costChangeEvent < 0 }
                .sortedWith(compareBy<PlayerDto> { it.costChangeEvent }.thenByDescending { it.transfersOutEvent })

            PriceFilterTab.HOT_TRANSFERS -> players
                .sortedByDescending { kotlin.math.abs(it.netTransfersGw) }
                .take(60)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
    ) {
        // 1. بطاقة ملخص حركة السوق في الجولة
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = FplSurface)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Brush.horizontalGradient(listOf(FplSurface, FplPurple)))
                    .padding(16.dp),
                horizontalArrangement = Arrangement.SpaceAround,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.KeyboardArrowUp, contentDescription = null, tint = FplGreen)
                        Text("$risersCount", color = FplGreen, fontWeight = FontWeight.ExtraBold, fontSize = 20.sp)
                    }
                    Text("Player who price up", color = Color.White.copy(alpha = 0.7f), fontSize = 12.sp)
                }

                Box(modifier = Modifier.width(1.dp).height(36.dp).background(Color.White.copy(alpha = 0.15f)))

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.KeyboardArrowDown, contentDescription = null, tint = FplPink)
                        Text("$fallersCount", color = FplPink, fontWeight = FontWeight.ExtraBold, fontSize = 20.sp)
                    }
                    Text("Player who price down", color = Color.White.copy(alpha = 0.7f), fontSize = 12.sp)
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // 2. أزرار التبديل بين (ارتفع - انخفض - توقعات الليلة)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(FplSurface)
                .padding(4.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            PriceFilterTab.entries.forEach { tab ->
                val isSelected = selectedTab == tab
                val activeColor = when (tab) {
                    PriceFilterTab.RISERS -> FplGreen
                    PriceFilterTab.FALLERS -> FplPink
                    PriceFilterTab.HOT_TRANSFERS -> FplCyan
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (isSelected) activeColor else Color.Transparent)
                        .clickable { selectedTab = tab }
                        .padding(vertical = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = tab.title,
                        color = if (isSelected) FplPurple else Color.White.copy(alpha = 0.7f),
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 12.sp
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // 3. قائمة اللاعبين
        if (displayedPlayers.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(
                    text = "There have been no price changes\nin this section during the current round so far",
                    color = Color.White.copy(alpha = 0.6f),
                    fontSize = 14.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 32.dp)
                )
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(bottom = 110.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(displayedPlayers, key = { it.id }) { player ->
                    PriceTrackerItem(
                        player = player,
                        teamShort = teamsMap[player.teamId]?.shortName ?: "PL",
                        mode = selectedTab,
                        onClick = { onPlayerClick(player) }
                    )
                }
            }
        }
    }
}

@Composable
fun PriceTrackerItem(
    player: PlayerDto,
    teamShort: String,
    mode: PriceFilterTab,
    onClick: () -> Unit
) {
    val isPositive = if (mode == PriceFilterTab.HOT_TRANSFERS) {
        player.netTransfersGw >= 0
    } else {
        player.costChangeEvent >= 0
    }
    val badgeColor = if (isPositive) FplGreen else FplPink

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() },
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = FplSurface)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(FplPurple),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = player.positionName,
                        color = FplCyan,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 12.sp
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text = player.name,
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    )
                    val transferInfo = if (player.netTransfersGw >= 0) {
                        "purchases: +${player.netTransfersGw}"
                    } else {
                        "sales: ${player.netTransfersGw}"
                    }
                    Text(
                        text = "$teamShort • $transferInfo",
                        color = Color.White.copy(alpha = 0.55f),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "£${player.price}m",
                        color = Color.White,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 15.sp
                    )
                    val seasonDiff = player.seasonPriceChange
                    val seasonSign = if (seasonDiff > 0) "+" else ""
                    Text(
                        text = "Season: $seasonSign${String.format(java.util.Locale.US, "%.1f", seasonDiff)}m",
                        color = Color.White.copy(alpha = 0.55f),
                        fontSize = 11.sp
                    )
                }

                Spacer(modifier = Modifier.width(10.dp))

                // شارة مقدار التغير أو مؤشر الاتجاه
                Surface(
                    color = badgeColor.copy(alpha = 0.15f),
                    shape = RoundedCornerShape(10.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, badgeColor.copy(alpha = 0.5f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = if (isPositive) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                            contentDescription = null,
                            tint = badgeColor,
                            modifier = Modifier.size(16.dp)
                        )
                        val changeText = if (mode == PriceFilterTab.HOT_TRANSFERS && player.costChangeEvent == 0) {
                            if (isPositive) "Price up" else "price down"
                        } else {
                            val sign = if (player.gwPriceChange > 0) "+" else ""
                            "$sign${String.format(java.util.Locale.US, "%.1f", player.gwPriceChange)}m"
                        }
                        Text(
                            text = changeText,
                            color = badgeColor,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 11.sp
                        )
                    }
                }
            }
        }
    }
}