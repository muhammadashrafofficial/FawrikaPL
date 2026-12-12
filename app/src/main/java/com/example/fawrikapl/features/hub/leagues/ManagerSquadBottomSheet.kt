package com.example.fawrikapl.features.hub.leagues

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.fawrikapl.core.data.UserPrefs
import com.example.fawrikapl.core.designsystem.TeamKitIcon
import com.example.fawrikapl.core.model.GameweekDto
import com.example.fawrikapl.core.model.MatchStatus
import com.example.fawrikapl.core.model.PickDto
import com.example.fawrikapl.core.model.PlayerDto
import com.example.fawrikapl.core.model.SquadDisplayMode
import com.example.fawrikapl.core.model.TeamDto
import com.example.fawrikapl.core.model.calculateSquadPoints
import com.example.fawrikapl.core.model.toPickDto
import com.example.fawrikapl.core.network.RetrofitClient
import com.example.fawrikapl.core.network.safeApiCall
import com.example.fawrikapl.features.home.home_cards.FootballPitchView
import com.example.fawrikapl.features.home.home_cards.buildSquadForMode
import com.example.fawrikapl.ui.theme.FplCyan
import com.example.fawrikapl.ui.theme.FplDarkBg
import com.example.fawrikapl.ui.theme.FplGreen
import com.example.fawrikapl.ui.theme.FplPink
import com.example.fawrikapl.ui.theme.FplPurple
import com.example.fawrikapl.ui.theme.FplSurface
import com.example.fawrikapl.ui.theme.FplText
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope

fun getSafeSavedManagerId(context: Context): Int? =
    UserPrefs(context).savedManagerId?.takeIf { it > 0 }

private fun formatChipLabel(chip: String?): String? = when (chip?.lowercase()) {
    "3xc" -> "TC 3x"
    "bboost" -> "BB"
    "freehit" -> "FH"
    "wildcard" -> "WC"
    else -> chip?.uppercase()?.takeIf { it.isNotBlank() }
}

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
            e.printStackTrace()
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
                        ?.picks?.map { it.toPickDto() }.orEmpty()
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
            managerPicks = picksResponse?.picks?.map { it.toPickDto() }.orEmpty()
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

@Composable
private fun ManagerSheetHeader(
    entryName: String,
    playerName: String,
    currentGwId: Int,
    totalGwPts: Int,
    transferHitsCost: Int = 0,
    activeChip: String?,
    onDismiss: () -> Unit
) {
    val chipLabel = remember(activeChip) { formatChipLabel(activeChip) }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = entryName,
                    color = FplText,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                if (chipLabel != null) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(FplCyan.copy(alpha = 0.18f))
                            .border(1.dp, FplCyan.copy(alpha = 0.6f), RoundedCornerShape(6.dp))
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = chipLabel,
                            color = FplCyan,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            }
            Text(
                text = "$playerName • GW $currentGwId",
                color = FplCyan,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium
            )
        }

        Spacer(modifier = Modifier.width(8.dp))

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(FplDarkBg)
                    .border(1.dp, FplGreen.copy(alpha = 0.4f), RoundedCornerShape(10.dp))
                    .padding(horizontal = 12.dp, vertical = 6.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "$totalGwPts",
                        color = FplGreen,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                    if (transferHitsCost > 0) {
                        Text(
                            text = "(-$transferHitsCost)",
                            color = FplPink,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
                Text(
                    text = "GW PTS",
                    color = FplText.copy(alpha = 0.6f),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            IconButton(
                onClick = onDismiss,
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(FplDarkBg)
            ) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = "Close",
                    tint = FplText,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
private fun SquadViewModeToggle(
    showRivalComparison: Boolean,
    onModeChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(FplDarkBg)
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        val pitchSelected = !showRivalComparison
        Box(
            modifier = Modifier
                .weight(1f)
                .clip(RoundedCornerShape(10.dp))
                .background(if (pitchSelected) FplGreen else Color.Transparent)
                .clickable { onModeChange(false) }
                .padding(vertical = 8.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "Squad Pitch",
                color = if (pitchSelected) FplPurple else FplText,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 12.sp
            )
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .clip(RoundedCornerShape(10.dp))
                .background(if (showRivalComparison) FplCyan else Color.Transparent)
                .clickable { onModeChange(true) }
                .padding(vertical = 8.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "VS My Team",
                color = if (showRivalComparison) FplPurple else FplText,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 12.sp
            )
        }
    }
}

@Composable
private fun RivalBenchSection(
    benchPlayers: List<PlayerDto>,
    teamsMap: Map<Int, TeamDto>,
    teamStatuses: Map<Int, MatchStatus>,
    activeChip: String?,
    onPlayerClick: (PlayerDto) -> Unit
) {
    if (benchPlayers.isEmpty()) return

    val totalBenchPoints = remember(benchPlayers) {
        benchPlayers.sumOf { it.gwPoints }
    }
    val isBenchBoost = activeChip == "bboost"

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(FplDarkBg)
            .border(
                width = 1.dp,
                color = if (isBenchBoost) FplCyan.copy(alpha = 0.6f) else FplText.copy(alpha = 0.08f),
                shape = RoundedCornerShape(14.dp)
            )
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = if (isBenchBoost) "Substitutes Bench (Bench Boost ⚡)" else "Substitutes Bench",
                color = if (isBenchBoost) FplCyan else FplText.copy(alpha = 0.8f),
                fontSize = 12.sp,
                fontWeight = FontWeight.ExtraBold
            )
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(FplSurface)
                    .border(
                        1.dp,
                        if (totalBenchPoints >= 10) FplPink.copy(alpha = 0.5f) else FplGreen.copy(alpha = 0.4f),
                        RoundedCornerShape(8.dp)
                    )
                    .padding(horizontal = 8.dp, vertical = 3.dp)
            ) {
                Text(
                    text = "Bench Pts: $totalBenchPoints",
                    color = if (totalBenchPoints >= 10) FplPink else FplGreen,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }
        }

        HorizontalDivider(color = FplText.copy(alpha = 0.08f))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            benchPlayers.forEachIndexed { index, player ->
                val team = teamsMap[player.teamId]
                val status = teamStatuses[player.teamId] ?: MatchStatus.UPCOMING
                val subLabel = when {
                    index == 0 || player.position == 1 -> "GKP"
                    index == 1 -> "1st Sub"
                    index == 2 -> "2nd Sub"
                    else -> "3rd Sub"
                }

                val ptsBg = when {
                    player.gwPoints >= 10 -> FplCyan
                    player.gwPoints >= 6 -> FplGreen
                    status == MatchStatus.LIVE -> Color(0xFFFFB703)
                    else -> FplPurple
                }
                val ptsTextColor = when {
                    player.gwPoints >= 6 || status == MatchStatus.LIVE -> FplPurple
                    else -> FplText
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .background(FplSurface.copy(alpha = 0.6f))
                        .clickable { onPlayerClick(player) }
                        .padding(vertical = 6.dp, horizontal = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = subLabel,
                        color = FplText.copy(alpha = 0.55f),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                    TeamKitIcon(
                        teamCode = player.teamCode.takeIf { it > 0 } ?: team?.code,
                        teamShort = team?.shortName ?: "FPL",
                        isGoalkeeper = player.position == 1,
                        modifier = Modifier.size(38.dp)
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = player.name,
                        color = FplText,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(5.dp))
                            .background(ptsBg)
                            .padding(vertical = 2.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "${player.gwPoints} pts",
                            color = ptsTextColor,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RivalComparisonContent(
    myPicks: List<PickDto>,
    rivalPicks: List<PickDto>,
    allPlayers: List<PlayerDto>,
    teamsMap: Map<Int, TeamDto>,
    onPlayerClick: (PlayerDto) -> Unit,
    playersById: Map<Int, PlayerDto> = emptyMap()
) {
    val resolvedPlayersById = remember(playersById, allPlayers) {
        playersById.ifEmpty { allPlayers.associateBy { it.id } }
    }
    val myPicksById = remember(myPicks) { myPicks.associateBy { it.element } }
    val rivalPicksById = remember(rivalPicks) { rivalPicks.associateBy { it.element } }

    val myIds = remember(myPicks) { myPicks.map { it.element }.toSet() }
    val rivalIds = remember(rivalPicks) { rivalPicks.map { it.element }.toSet() }

    val sharedIds = remember(myIds, rivalIds) { myIds.intersect(rivalIds) }
    val rivalDiffIds = remember(myIds, rivalIds) { rivalIds.subtract(myIds) }
    val myDiffIds = remember(myIds, rivalIds) { myIds.subtract(rivalIds) }

    val myCapPick = remember(myPicks) {
        myPicks.find { it.isCaptain && it.multiplier > 0 }
            ?: myPicks.find { it.isViceCaptain && it.multiplier >= 2 }
            ?: myPicks.find { it.isCaptain }
    }
    val myCaptain = remember(myCapPick, resolvedPlayersById) {
        myCapPick?.let { resolvedPlayersById[it.element] }
    }
    val myCapMultiplier = myCapPick?.multiplier ?: 0

    val rivalCapPick = remember(rivalPicks) {
        rivalPicks.find { it.isCaptain && it.multiplier > 0 }
            ?: rivalPicks.find { it.isViceCaptain && it.multiplier >= 2 }
            ?: rivalPicks.find { it.isCaptain }
    }
    val rivalCaptain = remember(rivalCapPick, resolvedPlayersById) {
        rivalCapPick?.let { resolvedPlayersById[it.element] }
    }
    val rivalCapMultiplier = rivalCapPick?.multiplier ?: 0

    val similarityPercent = remember(sharedIds) { ((sharedIds.size / 15.0) * 100).toInt() }

    val myDiffPoints = remember(myDiffIds, myPicksById, resolvedPlayersById) {
        myDiffIds.sumOf { id ->
            val pick = myPicksById[id]
            val p = resolvedPlayersById[id]
            if (pick != null && p != null && pick.multiplier > 0) {
                p.gwPoints * pick.multiplier
            } else 0
        }
    }

    val rivalDiffPoints = remember(rivalDiffIds, rivalPicksById, resolvedPlayersById) {
        rivalDiffIds.sumOf { id ->
            val pick = rivalPicksById[id]
            val p = resolvedPlayersById[id]
            if (pick != null && p != null && pick.multiplier > 0) {
                p.gwPoints * pick.multiplier
            } else 0
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 1. بطاقة نسبة التشابه ومواجهة الكابتن
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(FplDarkBg)
                .border(1.dp, FplText.copy(alpha = 0.08f), RoundedCornerShape(14.dp))
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Squad Similarity",
                    color = FplText.copy(alpha = 0.7f),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "$similarityPercent% (${sharedIds.size}/15 Shared)",
                    color = FplGreen,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }

            LinearProgressIndicator(
                progress = { (similarityPercent / 100f).coerceIn(0f, 1f) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(CircleShape),
                color = FplGreen,
                trackColor = FplSurface
            )

            HorizontalDivider(color = FplText.copy(alpha = 0.08f))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = when {
                            myCapMultiplier >= 3 -> "My Captain (3xC)"
                            myCapPick?.isViceCaptain == true && myCapMultiplier >= 2 -> "My Captain (VC)"
                            else -> "My Captain"
                        },
                        color = FplGreen,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${myCaptain?.name ?: "-"} (${(myCaptain?.gwPoints ?: 0) * myCapMultiplier} pts)",
                        color = FplText,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Text(
                    text = if (myCaptain?.id == rivalCaptain?.id) "SAME (C)" else "VS (C)",
                    color = if (myCaptain?.id == rivalCaptain?.id) FplText.copy(alpha = 0.5f) else FplPink,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.ExtraBold,
                    modifier = Modifier.padding(horizontal = 6.dp)
                )
                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.End
                ) {
                    Text(
                        text = when {
                            rivalCapMultiplier >= 3 -> "Rival Captain (3xC)"
                            rivalCapPick?.isViceCaptain == true && rivalCapMultiplier >= 2 -> "Rival Captain (VC)"
                            else -> "Rival Captain"
                        },
                        color = FplCyan,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${rivalCaptain?.name ?: "-"} (${(rivalCaptain?.gwPoints ?: 0) * rivalCapMultiplier} pts)",
                        color = FplText,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        // 2. جدول الفروقات جنباً إلى جنب (فروقاتي vs مخاطر المنافس)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            DifferentialColumn(
                title = "My Differentials (${myDiffIds.size})",
                subTitle = "XI Pts: $myDiffPoints",
                accentColor = FplGreen,
                playerIds = myDiffIds.toList(),
                picksById = myPicksById,
                playersById = resolvedPlayersById,
                teamsMap = teamsMap,
                onPlayerClick = onPlayerClick,
                modifier = Modifier.weight(1f)
            )

            DifferentialColumn(
                title = "Rival Threats (${rivalDiffIds.size})",
                subTitle = "XI Pts: $rivalDiffPoints",
                accentColor = FplPink,
                playerIds = rivalDiffIds.toList(),
                picksById = rivalPicksById,
                playersById = resolvedPlayersById,
                teamsMap = teamsMap,
                onPlayerClick = onPlayerClick,
                modifier = Modifier.weight(1f)
            )
        }

        // 3. قائمة اللاعبين المشتركين بين الفريقين
        if (sharedIds.isNotEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(FplDarkBg)
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Shared Players (${sharedIds.size})",
                    color = FplCyan,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.ExtraBold
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    sharedIds.mapNotNull { resolvedPlayersById[it] }
                        .sortedByDescending { it.gwPoints }
                        .forEach { p ->
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(FplSurface)
                                    .clickable { onPlayerClick(p) }
                                    .padding(horizontal = 8.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = p.name,
                                    color = FplText,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "${p.gwPoints}pts",
                                    color = FplGreen,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                        }
                }
            }
        }
    }
}

@Composable
private fun DifferentialColumn(
    title: String,
    subTitle: String,
    accentColor: Color,
    playerIds: List<Int>,
    picksById: Map<Int, PickDto>,
    playersById: Map<Int, PlayerDto>,
    teamsMap: Map<Int, TeamDto>,
    onPlayerClick: (PlayerDto) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(FplDarkBg)
            .border(1.dp, accentColor.copy(alpha = 0.3f), RoundedCornerShape(14.dp))
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = title,
                color = accentColor,
                fontSize = 10.sp,
                fontWeight = FontWeight.ExtraBold,
                modifier = Modifier.weight(1f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subTitle,
                color = FplText.copy(alpha = 0.7f),
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold
            )
        }
        HorizontalDivider(color = FplText.copy(alpha = 0.08f))

        playerIds.mapNotNull { playersById[it] }
            .sortedWith(
                compareBy<PlayerDto> { (picksById[it.id]?.multiplier ?: 0) == 0 }
                    .thenBy { (picksById[it.id]?.position ?: 15) > 11 }
                    .thenByDescending { it.gwPoints * (picksById[it.id]?.multiplier ?: 1).coerceAtLeast(1) }
            )
            .forEach { p ->
                val team = teamsMap[p.teamId]
                val pick = picksById[p.id]
                val multiplier = pick?.multiplier ?: 1
                val isBench = multiplier == 0 || (pick?.position ?: 12) > 11 && multiplier <= 1
                val isTripleCap = pick?.isCaptain == true && multiplier >= 3
                val isCap = pick?.isCaptain == true && multiplier == 2
                val isActiveViceCap = pick?.isViceCaptain == true && multiplier >= 2
                val effectivePts = if (multiplier > 0) p.gwPoints * multiplier else p.gwPoints

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (isBench) FplSurface.copy(alpha = 0.35f) else FplSurface.copy(alpha = 0.75f))
                        .clickable { onPlayerClick(p) }
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = p.name,
                                color = if (isBench) FplText.copy(alpha = 0.6f) else FplText,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            when {
                                isTripleCap -> {
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = "(3xC)",
                                        color = FplCyan,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }
                                isCap -> {
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = "(C)",
                                        color = FplGreen,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }
                                isActiveViceCap -> {
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = "(VC)",
                                        color = FplGreen,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }
                                isBench -> {
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = "BENCH",
                                        color = FplText.copy(alpha = 0.45f),
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                        Text(
                            text = "${team?.shortName ?: ""} • ${p.positionName}",
                            color = FplText.copy(alpha = 0.55f),
                            fontSize = 10.sp
                        )
                    }
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "$effectivePts pts",
                        color = if (isBench) FplText.copy(alpha = 0.5f) else accentColor,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }
    }
}