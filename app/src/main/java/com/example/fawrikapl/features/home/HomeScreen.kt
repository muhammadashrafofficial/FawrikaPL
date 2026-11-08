package com.example.fawrikapl.features.home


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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowForward
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.fawrikapl.core.designsystem.StatColumn
import com.example.fawrikapl.core.model.GameweekDto
import com.example.fawrikapl.core.model.ManagerDto
import com.example.fawrikapl.core.model.MatchStatus
import com.example.fawrikapl.core.model.PickDto
import com.example.fawrikapl.core.model.PlayerDto
import com.example.fawrikapl.core.model.SquadDisplayMode
import com.example.fawrikapl.core.model.TeamDto
import com.example.fawrikapl.ui.theme.FplGreen
import com.example.fawrikapl.ui.theme.FplPink
import com.example.fawrikapl.ui.theme.FplPurple
import com.example.fawrikapl.ui.theme.FplSurface
import kotlin.collections.isNotEmpty


@Composable
fun HomeScreen(
    players: List<PlayerDto>,
    teamsMap: Map<Int, TeamDto>,
    teamStatuses: Map<Int, MatchStatus>,
    currentGw: GameweekDto?,
    managerInfo: ManagerDto?,
    managerPicks: List<PickDto>,
    activeMode: SquadDisplayMode,
    onSelectMode: (SquadDisplayMode) -> Unit,
    onGoToAccount: () -> Unit,
    onPlayerClick: (PlayerDto) -> Unit
) {
    val squadData = remember(players, managerPicks, activeMode) {
        buildSquadForMode(players, managerPicks, activeMode)
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 110.dp, start = 16.dp, end = 16.dp)
    ) {
        item {
            GameweekBanner(gw = currentGw, manager = managerInfo)
            Spacer(modifier = Modifier.height(16.dp))
        }

        item {
            SquadModeSelector(selectedMode = activeMode, onSelectMode = onSelectMode)
            Spacer(modifier = Modifier.height(12.dp))
        }

        if (activeMode == SquadDisplayMode.MY_TEAM && managerPicks.isEmpty()) {
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 12.dp)
                        .clickable { onGoToAccount() },
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = FplPink.copy(alpha = 0.2f)),
                    border = androidx.compose.foundation.BorderStroke(1.dp, FplPink)
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "لم تقم بربط كود فريقك بعد!",
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp
                            )
                            Text(
                                text = "اضغط هنا لإدخال كود الفريق في قسم (حسابي) لعرض تشكيلتك بدلاً من فريق الأحلام.",
                                color = Color.White.copy(alpha = 0.8f),
                                fontSize = 12.sp
                            )
                        }
                        Icon(Icons.Default.ArrowForward, contentDescription = null, tint = FplGreen)
                    }
                }
            }
        }

        item {
            val headerTitle = when {
                activeMode == SquadDisplayMode.MY_TEAM && managerInfo != null ->
                    "My team: ${managerInfo.teamName}"
                activeMode == SquadDisplayMode.TEAM_OF_THE_WEEK ->
                    "GW team ${currentGw?.name ?: "Current"}"
                else -> "Dream Team"
            }

            Text(
                text = headerTitle,
                color = FplGreen,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 17.sp,
                modifier = Modifier.padding(bottom = 10.dp)
            )

            // <-- 2. تمرير المتغير إلى الملعب هنا
            FootballPitchView(
                squad = squadData,
                teamsMap = teamsMap,
                teamStatuses = teamStatuses,
                onPlayerClick = onPlayerClick
            )
        }

        if (squadData.bench.isNotEmpty()) {
            item {
                Spacer(modifier = Modifier.height(14.dp))
                // <-- 3. تمرير المتغير إلى دكة البدلاء هنا
                BenchRowView(
                    benchPlayers = squadData.bench,
                    teamsMap = teamsMap,
                    teamStatuses = teamStatuses,
                    showGwPoints = squadData.showGwPoints,
                    onPlayerClick = onPlayerClick
                )
            }
        }
    }
}

@Composable
fun GameweekBanner(gw: GameweekDto?, manager: ManagerDto?) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = FplSurface)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Brush.horizontalGradient(listOf(FplPink.copy(alpha = 0.85f), FplPurple)))
                .padding(20.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            StatColumn(label = "Round average", value = "${gw?.averageScore ?: 0}")
            Box(modifier = Modifier.width(1.dp).height(40.dp).background(Color.White.copy(alpha = 0.2f)))
            if (manager != null) {
                StatColumn(label = "Your points", value = "${manager.eventPoints}", highlight = true)
            } else {
                StatColumn(label = "Highest Scores", value = "${gw?.highestScore ?: 0}", highlight = true)
            }
            Box(modifier = Modifier.width(1.dp).height(40.dp).background(Color.White.copy(alpha = 0.2f)))
            StatColumn(
                label = if (manager != null) "Total points" else "Status",
                value = if (manager != null) "${manager.overallPoints}" else "Live"
            )
        }
    }
}


@Composable
fun SquadModeSelector(
    selectedMode: SquadDisplayMode,
    onSelectMode: (SquadDisplayMode) -> Unit
) {
    LazyRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items(SquadDisplayMode.entries.toTypedArray()) { mode ->
            val isSelected = selectedMode == mode
            FilterChip(
                selected = isSelected,
                onClick = { onSelectMode(mode) },
                label = {
                    Text(
                        text = mode.title,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 12.sp
                    )
                },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = FplGreen,
                    selectedLabelColor = FplPurple,
                    containerColor = FplSurface,
                    labelColor = Color.White
                )
            )
        }
    }
}