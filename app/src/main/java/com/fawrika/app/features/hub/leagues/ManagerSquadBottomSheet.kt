package com.fawrika.app.features.hub.leagues

import android.content.Context
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fawrika.app.core.data.UserPrefs
import com.fawrika.app.core.designsystem.FplGreen
import com.fawrika.app.core.designsystem.FplSurface
import com.fawrika.app.core.designsystem.FplText
import com.fawrika.app.core.model.GameweekDto
import com.fawrika.app.core.model.MatchStatus
import com.fawrika.app.core.model.PickDto
import com.fawrika.app.core.model.PlayerDto
import com.fawrika.app.core.model.SquadDisplayMode
import com.fawrika.app.core.model.TeamDto
import com.fawrika.app.core.model.calculateSquadPoints
import com.fawrika.app.core.network.RetrofitClient
import com.fawrika.app.core.network.safeApiCall
import com.fawrika.app.features.home.cards.FootballPitchView
import com.fawrika.app.features.home.cards.buildSquadForMode
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope

fun getSafeSavedManagerId(context: Context): Int? =
    UserPrefs(context).savedManagerId?.takeIf { it > 0 }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ManagerSquadBottomSheet(
    managerId: Int,
    currentGw: GameweekDto?,
    players: List<PlayerDto>,
    teamsMap: Map<Int, TeamDto>,
    playersById: Map<Int, PlayerDto>,
    teamStatuses: Map<Int, MatchStatus> = emptyMap(),
    livePointsByPlayerId: Map<Int, Int> = emptyMap(),
    onDismiss: () -> Unit,
    onPlayerClick: (PlayerDto) -> Unit
) {
    val context = LocalContext.current
    val currentGwId = (currentGw?.id ?: 1).coerceAtLeast(1)
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var isLoading by remember { mutableStateOf(true) }
    var managerPicks by remember { mutableStateOf<List<PickDto>>(emptyList()) }
    var myPicks by remember { mutableStateOf<List<PickDto>>(emptyList()) }
    var entryName by remember { mutableStateOf("Team #$managerId") }
    var playerName by remember { mutableStateOf("Manager") }
    var activeChip by remember { mutableStateOf<String?>(null) }
    var showRivalComparison by remember { mutableStateOf(false) }
    var liveGwResult by remember { mutableStateOf<ManagerLiveGwResult?>(null) }

    // توحيد قائمة وخريطة اللاعبين مع دمج النقاط المباشرة إن وجدت
    val resolvedPlayers = remember(players, livePointsByPlayerId) {
        if (livePointsByPlayerId.isEmpty()) {
            players
        } else {
            players.map { player ->
                val livePts = livePointsByPlayerId[player.id]
                if (livePts != null && livePts != player.gwPoints) {
                    player.copy(gwPoints = livePts)
                } else {
                    player
                }
            }
        }
    }

    val resolvedPlayersById = remember(resolvedPlayers, playersById, livePointsByPlayerId) {
        when {
            livePointsByPlayerId.isNotEmpty() -> resolvedPlayers.associateBy { it.id }
            playersById.isNotEmpty() -> playersById
            else -> resolvedPlayers.associateBy { it.id }
        }
    }

    val pointsLookup = remember(resolvedPlayersById) {
        resolvedPlayersById.mapValues { (_, player) -> player.gwPoints }
    }

    val squadData = remember(resolvedPlayers, managerPicks, teamStatuses) {
        try {
            buildSquadForMode(
                players = resolvedPlayers,
                managerPicks = managerPicks,
                mode = SquadDisplayMode.MY_TEAM,
                teamStatuses = teamStatuses
            )
        } catch (e: Exception) {
            android.util.Log.w("ManagerSquadSheet", "Failed to build squad", e)
            null
        }
    }

    val viceCaptainId = remember(squadData, managerPicks) {
        squadData?.viceCaptainId ?: managerPicks.find { it.isViceCaptain }?.element
    }

    LaunchedEffect(managerId, currentGwId) {
        isLoading = true
        managerPicks = emptyList()
        myPicks = emptyList()
        activeChip = null
        liveGwResult = null

        val mySavedId = runCatching { getSafeSavedManagerId(context) }.getOrNull()

        coroutineScope {
            val infoDeferred = async {
                safeApiCall("entry $managerId") { RetrofitClient.api.getManagerEntry(managerId) }
            }
            val picksDeferred = async {
                safeApiCall("picks $managerId") { RetrofitClient.api.getManagerPicks(managerId, currentGwId) }
            }
            val myPicksDeferred = async {
                if (mySavedId != null && mySavedId != managerId) {
                    safeApiCall("my picks") { RetrofitClient.api.getManagerPicks(mySavedId, currentGwId) }
                        ?.picks.orEmpty()
                } else {
                    emptyList()
                }
            }

            infoDeferred.await()?.let { entry ->
                entryName = entry.teamName ?: "Team #$managerId"
                playerName = "${entry.firstName.orEmpty()} ${entry.lastName.orEmpty()}"
                    .trim()
                    .ifEmpty { "Manager" }
            }

            val picksResponse = picksDeferred.await()
            managerPicks = picksResponse?.picks.orEmpty()
            activeChip = picksResponse?.activeChip
            myPicks = myPicksDeferred.await()
        }
        isLoading = false
    }

    LaunchedEffect(managerId, currentGwId, managerPicks, activeChip) {
        if (managerId > 0 && currentGwId > 0) {
            liveGwResult = LeagueLiveGwEngine.calculateSingleManagerLiveScore(
                context = context,
                managerId = managerId,
                gwId = currentGwId,
                players = resolvedPlayers,
                teamStatuses = teamStatuses,
                preloadedPicks = managerPicks,
                preloadedActiveChip = activeChip
            )
        }
    }

    val totalGwPts = remember(liveGwResult, managerPicks, pointsLookup) {
        liveGwResult?.netGwPoints ?: calculateSquadPoints(managerPicks, pointsLookup)
    }
    val transferHitsCost = liveGwResult?.transferHitsCost ?: 0

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = FplSurface,
        dragHandle = { BottomSheetDefaults.DragHandle(color = FplText.copy(alpha = 0.3f)) }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.92f)
                .verticalScroll(rememberScrollState())
                .padding(bottom = 24.dp)
        ) {
            ManagerSheetHeader(
                entryName = entryName,
                playerName = playerName,
                currentGwId = currentGwId,
                totalGwPts = totalGwPts,
                transferHitsCost = transferHitsCost,
                activeChip = activeChip,
                onDismiss = onDismiss
            )

            Spacer(modifier = Modifier.height(6.dp))

            when {
                isLoading -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(380.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = FplGreen)
                    }
                }

                managerPicks.isEmpty() || squadData == null -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(260.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Unable to load manager picks for GW $currentGwId",
                            color = FplText.copy(alpha = 0.6f),
                            fontSize = 13.sp
                        )
                    }
                }

                else -> {
                    if (myPicks.isNotEmpty()) {
                        SquadViewModeToggle(
                            showRivalComparison = showRivalComparison,
                            onModeChange = { showRivalComparison = it }
                        )
                    }

                    if (showRivalComparison && myPicks.isNotEmpty()) {
                        RivalComparisonContent(
                            myPicks = myPicks,
                            rivalPicks = managerPicks,
                            allPlayers = resolvedPlayers,
                            playersById = resolvedPlayersById,
                            teamsMap = teamsMap,
                            onPlayerClick = onPlayerClick
                        )
                    } else {
                        FootballPitchView(
                            squad = squadData,
                            teamsMap = teamsMap,
                            teamStatuses = teamStatuses,
                            viceCaptainId = viceCaptainId,
                            currentGwId = currentGwId,
                            activeChip = activeChip,
                            onPlayerClick = onPlayerClick
                        )

                        RivalBenchSection(
                            benchPlayers = squadData.bench,
                            teamsMap = teamsMap,
                            teamStatuses = teamStatuses,
                            activeChip = activeChip,
                            onPlayerClick = onPlayerClick
                        )
                    }
                }
            }
        }
    }
}
