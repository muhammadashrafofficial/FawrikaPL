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
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.fawrikapl.core.model.PlayerDto
import com.example.fawrikapl.core.model.TeamDto
import com.example.fawrikapl.ui.theme.FplCyan
import com.example.fawrikapl.ui.theme.FplGreen
import com.example.fawrikapl.ui.theme.FplOrange
import com.example.fawrikapl.ui.theme.FplPink
import com.example.fawrikapl.ui.theme.FplPurple
import com.example.fawrikapl.ui.theme.FplSurface
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.abs

enum class PriceFilterTab(val label: String) {
    HOT_TRANSFERS("Hot Transfers"),
    RISERS("Price Risers"),
    FALLERS("Price Fallers")
}

@Composable
fun PriceTrackerScreen(
    players: List<PlayerDto>,
    teamsMap: Map<Int, TeamDto>,
    onPlayerClick: (PlayerDto) -> Unit
) {
    val tabs = remember { PriceFilterTab.entries }
    val pagerState = rememberPagerState(pageCount = { tabs.size })
    val coroutineScope = rememberCoroutineScope()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(FplSurface)
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            tabs.forEachIndexed { index, tab ->
                val isSelected = pagerState.currentPage == index
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (isSelected) FplGreen else Color.Transparent)
                        .clickable {
                            coroutineScope.launch { pagerState.animateScrollToPage(index) }
                        }
                        .padding(vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = tab.label,
                        color = if (isSelected) FplPurple else Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        maxLines = 1
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        HorizontalPager(
            state = pagerState,
            modifier = Modifier.fillMaxSize(),
            verticalAlignment = Alignment.Top
        ) { page ->
            val currentTab = tabs[page]
            val filteredPlayers = remember(players, currentTab) {
                when (currentTab) {
                    PriceFilterTab.HOT_TRANSFERS -> players
                        .sortedByDescending { abs(it.transfersInEvent - it.transfersOutEvent) }
                        .take(60)

                    PriceFilterTab.RISERS -> players
                        .filter { it.priceChangeEvent > 0 || (it.transfersInEvent - it.transfersOutEvent) > 15000 }
                        .sortedWith(
                            compareByDescending<PlayerDto> { it.priceChangeEvent }
                                .thenByDescending { it.transfersInEvent - it.transfersOutEvent }
                        )
                        .take(60)

                    PriceFilterTab.FALLERS -> players
                        .filter { it.priceChangeEvent < 0 || (it.transfersInEvent - it.transfersOutEvent) < -15000 }
                        .sortedWith(
                            compareBy<PlayerDto> { it.priceChangeEvent }
                                .thenBy { it.transfersInEvent - it.transfersOutEvent }
                        )
                        .take(60)
                }
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(top = 4.dp, bottom = 100.dp)
            ) {
                items(filteredPlayers, key = { it.id }) { player ->
                    val teamShort = teamsMap[player.teamId]?.shortName ?: "PL"
                    PriceTrackerItemCard(
                        player = player,
                        teamShort = teamShort,
                        onClick = { onPlayerClick(player) }
                    )
                }
            }
        }
    }
}

@Composable
private fun PriceTrackerItemCard(
    player: PlayerDto,
    teamShort: String,
    onClick: () -> Unit
) {
    val netTransfers = player.transfersInEvent - player.transfersOutEvent
    val isPositiveTrend = netTransfers >= 0
    val trendColor = if (isPositiveTrend) FplGreen else FplPink
    val changeInMillions = player.priceChangeEvent / 10.0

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
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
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
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = player.name,
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (player.status != "a" && player.news.isNotBlank()) {
                            Spacer(modifier = Modifier.width(6.dp))
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(if (player.status == "d") FplOrange else FplPink)
                            )
                        }
                    }

                    Text(
                        text = "$teamShort • Selected: ${player.ownership}%",
                        color = Color.White.copy(alpha = 0.6f),
                        fontSize = 11.sp
                    )

                    Spacer(modifier = Modifier.height(2.dp))

                    Text(
                        text = "In: ${formatCompactNumber(player.transfersInEvent)}  |  Out: ${formatCompactNumber(player.transfersOutEvent)}",
                        color = Color.White.copy(alpha = 0.5f),
                        fontSize = 10.sp
                    )
                }
            }

            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = "£${String.format(Locale.US, "%.1f", player.price)}m",
                    color = Color.White,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 15.sp
                )

                val netPrefix = if (netTransfers > 0) "+" else ""
                Text(
                    text = "Net: $netPrefix${formatCompactNumber(netTransfers)}",
                    color = trendColor,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp
                )

                if (player.priceChangeEvent != 0) {
                    val pricePrefix = if (changeInMillions > 0) "▲ +£" else "▼ -£"
                    Box(
                        modifier = Modifier
                            .padding(top = 4.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(trendColor.copy(alpha = 0.15f))
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = "$pricePrefix${String.format(Locale.US, "%.1f", abs(changeInMillions))}m",
                            color = trendColor,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            }
        }
    }
}

private fun formatCompactNumber(number: Int): String {
    val absNum = abs(number)
    val sign = if (number < 0) "-" else ""
    return when {
        absNum >= 1_000_000 -> String.format(Locale.US, "%s%.1fM", sign, absNum / 1_000_000.0)
        absNum >= 1_000 -> String.format(Locale.US, "%s%.1fK", sign, absNum / 1_000.0)
        else -> number.toString()
    }
}