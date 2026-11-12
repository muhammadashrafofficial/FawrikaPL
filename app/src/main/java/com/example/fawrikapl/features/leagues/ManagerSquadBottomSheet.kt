package com.example.fawrikapl.features.leagues


import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.fawrikapl.core.model.*
import com.example.fawrikapl.core.network.FplNativeNetwork
import com.example.fawrikapl.features.home.BenchRowView
import com.example.fawrikapl.features.home.FootballPitchView
import com.example.fawrikapl.features.home.buildSquadForMode
import com.example.fawrikapl.ui.theme.FplCyan
import com.example.fawrikapl.ui.theme.FplGreen
import com.example.fawrikapl.ui.theme.FplSurface
import kotlinx.coroutines.CancellationException

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ManagerSquadBottomSheet(
    managerId: Int,
    currentGw: GameweekDto?,
    players: List<PlayerDto>,
    teamsMap: Map<Int, TeamDto>,
    teamStatuses: Map<Int, MatchStatus>,
    onDismiss: () -> Unit,
    onPlayerClick: (PlayerDto) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var isLoading by remember { mutableStateOf(true) }
    var managerPicks by remember { mutableStateOf<List<PickDto>>(emptyList()) }
    var managerInfo by remember { mutableStateOf<ManagerDto?>(null) }

    val squadData = remember(players, managerPicks, teamStatuses) {
        buildSquadForMode(
            players = players,
            managerPicks = managerPicks,
            mode = SquadDisplayMode.MY_TEAM,
            teamStatuses = teamStatuses
        )
    }

    LaunchedEffect(managerId) {
        isLoading = true
        try {
            val gwId = currentGw?.id ?: 1
            val (info, picks) = FplNativeNetwork.fetchManagerAndPicks(managerId, gwId)
            managerInfo = info
            managerPicks = picks
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            e.printStackTrace()
        } finally {
            isLoading = false
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = FplSurface,
        dragHandle = { BottomSheetDefaults.DragHandle(color = FplGreen) }
    ) {
        if (isLoading) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(400.dp),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = FplGreen)
            }
        } else {
            // إعادة استخدام دالة بناء التشكيلة الخاصة بفريقي لتعمل على تشكيلة هذا المدرب
            val squadData = remember(players, managerPicks) {
                buildSquadForMode(
                    players = players,
                    managerPicks = managerPicks,
                    mode = SquadDisplayMode.MY_TEAM,
                    teamStatuses = teamStatuses
                )
            }

            LazyColumn(
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 32.dp)
            ) {
                item {
                    Text(
                        text = managerInfo?.teamName ?: "Manager Team",
                        color = FplGreen,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 20.sp,
                        modifier = Modifier.padding(bottom = 16.dp)
                    )
                }

                item {
                    FootballPitchView(
                        squad = squadData,
                        teamsMap = teamsMap,
                        teamStatuses = teamStatuses,
                        activeChip = managerInfo?.activeChip,
                        viceCaptainId = managerPicks.find { it.isViceCaptain }?.playerId,
                        onPlayerClick = onPlayerClick
                    )
                }

                if (squadData.bench.isNotEmpty()) {
                    item {
                        Spacer(modifier = Modifier.height(16.dp))
                        BenchRowView(
                            benchPlayers = squadData.bench,
                            teamsMap = teamsMap,
                            teamStatuses = teamStatuses,
                            showGwPoints = true,
                            benchTitle = "Manager Bench",
                            onPlayerClick = onPlayerClick
                        )
                    }
                }
            }
        }
    }

    managerInfo?.activeChip?.let { chip ->
        val chipDisplayName = when (chip.lowercase()) {
            "3xc" -> "Triple Captain 3x"
            "bboost" -> "Bench Boost"
            "freehit" -> "Free Hit"
            "wildcard" -> "Wildcard"
            else -> chip.uppercase()
        }

        // شريط صغير يوضح الخاصية المفعلة للجولة
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp)
                .background(FplCyan.copy(alpha = 0.2f), RoundedCornerShape(8.dp))
                .padding(8.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "Active Chip: $chipDisplayName",
                color = FplCyan,
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp
            )
        }
    }
}