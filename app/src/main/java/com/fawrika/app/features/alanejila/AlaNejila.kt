package com.fawrika.app.features.alanejila

import android.content.ClipData
import android.content.Intent
import android.graphics.Bitmap
import android.widget.Toast
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import com.fawrika.app.core.data.DraftRepository
import com.fawrika.app.core.data.DraftSnapshot
import com.fawrika.app.core.designsystem.bottomBarContentPadding
import com.fawrika.app.core.model.FixtureDto
import com.fawrika.app.core.model.MatchStatus
import com.fawrika.app.core.model.PickDto
import com.fawrika.app.core.model.PlayerDto
import com.fawrika.app.core.model.TeamDto
import com.fawrika.app.core.network.FplNativeNetwork
import com.fawrika.app.core.designsystem.*
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

internal const val MAX_BUDGET = 100.0

private val DEFAULT_SLOT_POSITIONS = listOf(
    1, // 0: GK أساسي
    2, 2, 2, 2, // 1..4: DEF
    3, 3, 3, 3, // 5..8: MID
    4, 4, // 9..10: FWD
    1, // 11: GK دكة
    2, 3, 4 // 12..14: 3 بدلاء
)

@Composable
fun AlaNejilaScreen(
    players: List<PlayerDto>,
    teamsMap: Map<Int, TeamDto>,
    currentGwId: Int = 1,
    managerPicks: List<PickDto> = emptyList(),
    teamStatuses: Map<Int, MatchStatus> = emptyMap(),
    upcomingFixtures: List<FixtureDto> = emptyList()
) {
    val context = LocalContext.current
    val pitchLayer = rememberGraphicsLayer()
    val scope = rememberCoroutineScope()

    fun sharePitch() {
        scope.launch {
            try {
                val bitmap = pitchLayer.toImageBitmap().asAndroidBitmap()
                val uri = withContext(Dispatchers.IO) {
                    try {
                        val dir = File(context.cacheDir, "shared_pitch").apply { mkdirs() }
                        val file = File(dir, "my_team.png")
                        file.outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
                        FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
                    } finally {
                        bitmap.recycle()
                    }
                }
                val intent = Intent(Intent.ACTION_SEND).apply {
                    type = "image/png"
                    putExtra(Intent.EXTRA_STREAM, uri)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    clipData = ClipData.newRawUri("My Squad", uri)
                }
                context.startActivity(Intent.createChooser(intent, "Share team"))
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                Toast.makeText(context, "تعذر مشاركة صورة التشكيلة", Toast.LENGTH_SHORT).show()
            }
        }
    }

    val playersById = remember(players) { players.associateBy { it.id } }
    val nextGwId = currentGwId + 1

    var isViewingCurrentRound by remember { mutableStateOf(false) }
    val activeGwId = if (isViewingCurrentRound) currentGwId else nextGwId

    var draft by remember(activeGwId) { mutableStateOf<DraftSnapshot?>(null) }
    LaunchedEffect(activeGwId) {
        draft = DraftRepository.load(context, activeGwId)
    }

    val realTeam = remember(managerPicks, playersById) { buildRealTeamSlots(managerPicks, playersById) }
    val useRealTeam = remember(activeGwId, realTeam, draft) {
        realTeam != null && (isViewingCurrentRound || draft?.slots.isNullOrBlank())
    }

    val nextOpponentByTeam = remember(upcomingFixtures, teamsMap, activeGwId) {
        teamsMap.keys.mapNotNull { teamId ->
            val teamFixtures = FplNativeNetwork.getNextFixturesForTeam(
                teamId = teamId,
                allFixtures = upcomingFixtures,
                teamsMap = teamsMap,
                limit = 5
            )
            val next = teamFixtures.firstOrNull { it.event.toString() == activeGwId.toString() }
                ?: teamFixtures.firstOrNull()
            next?.let {
                teamId to "${it.opponentShortName}(${if (it.isHome) "H" else "A"})"
            }
        }.toMap()
    }

    var statsDialogPlayer by remember { mutableStateOf<PlayerDto?>(null) }
    var swapSourceIndex by remember { mutableStateOf<Int?>(null) }
    var activeSlotIndex by remember { mutableStateOf<Int?>(null) }
    var showPickerDialog by remember { mutableStateOf(false) }
    var hasUnsavedChanges by remember { mutableStateOf(false) }
    var validationDialogErrors by remember { mutableStateOf<List<String>?>(null) }

    val savedNames = remember(activeGwId, draft) { draft?.names?.split("|") }

    val slotPositions = remember(activeGwId, realTeam, useRealTeam, draft) {
        mutableStateListOf<Int>().apply {
            if (useRealTeam && realTeam != null) {
                addAll(realTeam.slotPositions)
                return@apply
            }
            val savedPos = draft?.positions
            if (!savedPos.isNullOrBlank()) {
                val parts = savedPos.split(",")
                for (i in 0 until 15) {
                    add(parts.getOrNull(i)?.toIntOrNull()?.takeIf { it in 1..4 } ?: DEFAULT_SLOT_POSITIONS[i])
                }
            } else {
                addAll(DEFAULT_SLOT_POSITIONS)
            }
        }
    }

    val slotPlayerIds = remember(activeGwId, realTeam, useRealTeam, draft) {
        mutableStateListOf<Int?>().apply {
            if (useRealTeam && realTeam != null) {
                addAll(realTeam.slotPlayerIds)
                return@apply
            }
            val saved = draft?.slots
            if (!saved.isNullOrBlank()) {
                val parts = saved.split(",")
                for (i in 0 until 15) {
                    val id = parts.getOrNull(i)?.toIntOrNull()
                    val p = id?.let { playersById[it] }
                    val nameOk = savedNames == null ||
                            savedNames.getOrNull(i).isNullOrBlank() ||
                            savedNames[i] == p?.name
                    val valid = players.isEmpty() ||
                            (p != null && p.position == slotPositions[i] && nameOk)
                    add(if (valid) id else null)
                }
            } else {
                repeat(15) { add(null) }
            }
        }
    }

    LaunchedEffect(activeGwId, playersById) {
        if (playersById.isNotEmpty()) {
            val seen = mutableSetOf<Int>()
            slotPlayerIds.indices.forEach { i ->
                val id = slotPlayerIds[i]
                if (id != null) {
                    val player = playersById[id]
                    if (player == null || player.position != slotPositions[i] || !seen.add(id)) {
                        slotPlayerIds[i] = null
                    }
                }
            }
        }
    }

    var captainId by remember(activeGwId, realTeam, useRealTeam, draft) {
        mutableStateOf(if (useRealTeam && realTeam != null) realTeam.captainId else draft?.captainId)
    }
    var viceCaptainId by remember(activeGwId, realTeam, useRealTeam, draft) {
        mutableStateOf(if (useRealTeam && realTeam != null) realTeam.viceCaptainId else draft?.viceId)
    }

    var showResetConfirm by remember { mutableStateOf(false) }
    var managerTeamId by remember(activeGwId, nextGwId, draft) { mutableStateOf(draft?.managerId) }
    var showManagerPicker by remember { mutableStateOf(false) }

    fun clearDraftForNextRound() {
        for (i in 0 until 15) {
            slotPlayerIds[i] = null
            slotPositions[i] = DEFAULT_SLOT_POSITIONS[i]
        }
        captainId = null
        viceCaptainId = null
        managerTeamId = null
        swapSourceIndex = null
        hasUnsavedChanges = false
        scope.launch { DraftRepository.clear(context, nextGwId) }
        Toast.makeText(context, "تم تفريغ تشكيلة GW$nextGwId بالكامل", Toast.LENGTH_SHORT).show()
    }

    LaunchedEffect(activeGwId) {
        swapSourceIndex = null
        activeSlotIndex = null
        showPickerDialog = false
        hasUnsavedChanges = false
    }

    val starterPlayers = (0..10).mapNotNull { idx -> slotPlayerIds[idx]?.let { playersById[it] } }
    val benchPlayers = (11..14).mapNotNull { idx -> slotPlayerIds[idx]?.let { playersById[it] } }
    val allSelectedPlayers = starterPlayers + benchPlayers

    val managerList = remember(teamsMap) { buildManagerList(teamsMap) }
    val selectedManager = remember(teamsMap, managerTeamId) { managerOf(teamsMap, managerTeamId) }
    val selectedManagerTeamCode = remember(teamsMap, managerTeamId) { managerTeamId?.let { teamsMap[it]?.code } }
    val teamRanks = remember(teamsMap) { teamsMap.mapValues { it.value.position } }
    val selectedManagerPoints = remember(upcomingFixtures, activeGwId, managerTeamId, teamRanks) {
        managerTeamId?.let { managerPointsForGw(upcomingFixtures, activeGwId, it, teamRanks) }
    }

    val totalSquadCost = allSelectedPlayers.sumOf { it.price }
    val remainingBank = (MAX_BUDGET - totalSquadCost).coerceAtLeast(-99.0)

    val starterIds = (0..10).mapNotNull { slotPlayerIds[it] }.toSet()
    val hasValidCaptain = captainId != null && starterIds.contains(captainId)
    val hasValidViceCaptain = viceCaptainId != null && starterIds.contains(viceCaptainId) && viceCaptainId != captainId

    val missingPitchCount = (0..10).count { slotPlayerIds[it] == null }
    val missingBenchCount = (11..14).count { slotPlayerIds[it] == null }
    val isTeamCompletelyEmpty = allSelectedPlayers.isEmpty()

    fun persistDraftForNextRound() {
        if (isViewingCurrentRound || draft == null) return
        scope.launch {
            DraftRepository.save(
                context = context,
                gw = nextGwId,
                slots = slotPlayerIds.joinToString(",") { it?.toString() ?: "" },
                positions = slotPositions.joinToString(","),
                names = slotPlayerIds.joinToString("|") { id -> id?.let { playersById[it]?.name } ?: "" },
                captainId = captainId ?: -1,
                viceId = viceCaptainId ?: -1,
                managerId = managerTeamId ?: -1
            )
        }
    }

    LaunchedEffect(
        isViewingCurrentRound,
        nextGwId,
        slotPlayerIds.toList(),
        slotPositions.toList(),
        captainId,
        viceCaptainId,
        managerTeamId
    ) {
        if (!isViewingCurrentRound && players.isNotEmpty()) {
            persistDraftForNextRound()
        }
    }

    fun getValidationErrors(): List<String> {
        val errors = mutableListOf<String>()
        if (missingPitchCount > 0) errors.add("• ينقصك $missingPitchCount لاعب في التشكيلة الأساسية (الملعب).")
        if (missingBenchCount > 0) errors.add("• ينقصك $missingBenchCount لاعب في دكة البدلاء (Bench).")
        if (!hasValidCaptain) errors.add("• Select Captain (C)")
        if (!hasValidViceCaptain) errors.add("• Select Vice (V)")
        if (totalSquadCost > MAX_BUDGET + 0.001) errors.add("• Exceeded 100.0m budget.")
        val exceededTeam = allSelectedPlayers.groupingBy { it.teamId }.eachCount().entries.find { it.value > 3 }
        if (exceededTeam != null) {
            val teamName = teamsMap[exceededTeam.key]?.shortName ?: "Club"
            errors.add("• Max 3 players allowed from $teamName.")
        }
        return errors
    }

    val currentErrors = getValidationErrors()
    val isSquadComplete = !isTeamCompletelyEmpty && currentErrors.isEmpty()

    fun attemptSaveSquad() {
        if (isViewingCurrentRound) return
        val errors = getValidationErrors()
        if (errors.isNotEmpty()) {
            validationDialogErrors = errors
            return
        }
        persistDraftForNextRound()
        hasUnsavedChanges = false
        Toast.makeText(context, "Saved Squad GW$nextGwId!", Toast.LENGTH_SHORT).show()
    }

    fun canSwapSlots(indexA: Int, indexB: Int): Boolean {
        if (indexA == indexB) return false
        val posA = slotPositions[indexA]
        val posB = slotPositions[indexB]
        if (posA == 1 || posB == 1) return posA == 1 && posB == 1

        val aInPitch = indexA in 0..10
        val bInPitch = indexB in 0..10
        if (aInPitch == bInPitch || posA == posB) return true

        val tempPositions = slotPositions.toMutableList().apply {
            this[indexA] = posB
            this[indexB] = posA
        }
        val pitchPositions = tempPositions.subList(0, 11)
        val defCount = pitchPositions.count { it == 2 }
        val midCount = pitchPositions.count { it == 3 }
        val fwdCount = pitchPositions.count { it == 4 }
        return defCount in 3..5 && midCount in 2..5 && fwdCount in 1..3
    }

    fun performSwap(indexA: Int, indexB: Int) {
        if (isViewingCurrentRound) return
        if (!canSwapSlots(indexA, indexB)) {
            Toast.makeText(
                context,
                "لا يمكن إجراء هذا التبديل! يجب وجود حارس، وعلى الأقل 3 مدافعين ومهاجم واحد في الملعب.",
                Toast.LENGTH_SHORT
            ).show()
            swapSourceIndex = null
            return
        }

        val tempPlayer = slotPlayerIds[indexA]
        slotPlayerIds[indexA] = slotPlayerIds[indexB]
        slotPlayerIds[indexB] = tempPlayer

        val tempPos = slotPositions[indexA]
        slotPositions[indexA] = slotPositions[indexB]
        slotPositions[indexB] = tempPos

        val playerMovedToB = slotPlayerIds[indexB]
        val playerMovedToA = slotPlayerIds[indexA]
        if (indexB in 11..14 && playerMovedToB != null) {
            if (playerMovedToB == captainId) captainId = null
            if (playerMovedToB == viceCaptainId) viceCaptainId = null
        }
        if (indexA in 11..14 && playerMovedToA != null) {
            if (playerMovedToA == captainId) captainId = null
            if (playerMovedToA == viceCaptainId) viceCaptainId = null
        }

        hasUnsavedChanges = true
        swapSourceIndex = null
    }

    fun getPlayerPoints(player: PlayerDto): Int = if (isViewingCurrentRound) player.gwPoints else 0

    fun didNotPlayAndFinished(player: PlayerDto): Boolean {
        if (teamStatuses[player.teamId] != MatchStatus.FINISHED) return false
        return if (player.gwMinutesKnown) player.gwMinutes == 0 else player.gwPoints == 0
    }

    val isLiveRealTeam = isViewingCurrentRound && useRealTeam
    val liveSubs: Map<Int, PlayerDto> = if (isLiveRealTeam) {
        autoSubPlan(starterPlayers, benchPlayers) { didNotPlayAndFinished(it) }
    } else emptyMap()

    val subbedInIds = liveSubs.values.map { it.id }.toSet()
    val liveStarters = starterPlayers.filter { !liveSubs.containsKey(it.id) } + liveSubs.values
    val liveCaptainId = effectiveCaptainId(
        captainId = captainId,
        viceId = viceCaptainId,
        captainDnp = starterPlayers.firstOrNull { it.id == captainId }?.let { didNotPlayAndFinished(it) } ?: false,
        viceInXi = viceCaptainId != null && starterIds.contains(viceCaptainId),
        viceDnp = starterPlayers.firstOrNull { it.id == viceCaptainId }?.let { didNotPlayAndFinished(it) } ?: false
    )
    val scoringCaptainId = if (isLiveRealTeam) liveCaptainId else captainId

    val displayedStarterPoints = liveStarters.sumOf { player ->
        val pts = getPlayerPoints(player)
        if (player.id == scoringCaptainId) pts * 2 else pts
    }

    val displayedBenchPoints = benchPlayers.filter { !subbedInIds.contains(it.id) }.sumOf { getPlayerPoints(it) }

    val draftTransfersIn = if (!isViewingCurrentRound && realTeam != null) {
        countTransfersIn(slotPlayerIds.toList(), realTeam.slotPlayerIds)
    } else 0
    val draftHitPoints = transferHitPoints(draftTransfersIn)

    fun onPitchOrBenchSlotClick(idx: Int) {
        if (isViewingCurrentRound) {
            val existingPlayer = slotPlayerIds.getOrNull(idx)?.let { playersById[it] }
            if (existingPlayer != null) {
                statsDialogPlayer = existingPlayer
            } else {
                Toast.makeText(context, "لا يوجد لاعب مسجل في هذه الخانة للجولة الحالية", Toast.LENGTH_SHORT).show()
            }
            return
        }
        swapSourceIndex?.let { performSwap(it, idx) } ?: run { activeSlotIndex = idx }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .padding(bottom = bottomBarContentPadding())
    ) {
        AlaNejilaTopBar(
            currentGwId = currentGwId,
            nextGwId = nextGwId,
            isViewingCurrentRound = isViewingCurrentRound,
            swapSourceIndex = swapSourceIndex,
            hasErrors = currentErrors.isNotEmpty(),
            isSquadComplete = isSquadComplete,
            hasUnsavedChanges = hasUnsavedChanges,
            onSaveClick = ::attemptSaveSquad,
            onResetClick = { showResetConfirm = true }
        )

        Spacer(modifier = Modifier.height(10.dp))

        DraftStatusBanners(
            currentGwId = currentGwId,
            isViewingCurrentRound = isViewingCurrentRound,
            isTeamCompletelyEmpty = isTeamCompletelyEmpty,
            currentErrors = currentErrors,
            hasUnsavedChanges = hasUnsavedChanges,
            missingPitchCount = missingPitchCount,
            missingBenchCount = missingBenchCount,
            hasValidCaptain = hasValidCaptain,
            hasValidViceCaptain = hasValidViceCaptain,
            onShowErrors = { validationDialogErrors = currentErrors },
            onSaveClick = ::attemptSaveSquad
        )

        DraftStatsSummaryCard(
            activeGwId = activeGwId,
            isViewingCurrentRound = isViewingCurrentRound,
            displayedStarterPoints = displayedStarterPoints,
            displayedBenchPoints = displayedBenchPoints,
            totalSquadCost = totalSquadCost,
            remainingBank = remainingBank
        )

        Spacer(modifier = Modifier.height(10.dp))

        if (!isViewingCurrentRound && realTeam != null) {
            Text(
                text = "Transfers in: $draftTransfersIn  •  Hit: -$draftHitPoints pts (1 free assumed)",
                color = if (draftHitPoints > 0) FplPink else FplText.copy(alpha = 0.7f),
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 4.dp)
            )
            Spacer(modifier = Modifier.height(8.dp))
        }

        RoundSwitcherBar(
            currentGwId = currentGwId,
            nextGwId = nextGwId,
            isViewingCurrentRound = isViewingCurrentRound,
            onSelectRound = { isViewingCurrentRound = it }
        )

        if (!isViewingCurrentRound && swapSourceIndex != null) {
            Spacer(modifier = Modifier.height(8.dp))
            SwapActiveBanner(onCancel = { swapSourceIndex = null })
        }

        Spacer(modifier = Modifier.height(12.dp))

        val pitchIndices = (0..10).toList()
        val lineGroups = listOf(
            pitchIndices.filter { slotPositions[it] == 1 },
            pitchIndices.filter { slotPositions[it] == 2 },
            pitchIndices.filter { slotPositions[it] == 3 },
            pitchIndices.filter { slotPositions[it] == 4 }
        )

        Box(modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(510.dp)
                    .drawWithContent {
                        pitchLayer.record { this@drawWithContent.drawContent() }
                        drawLayer(pitchLayer)
                    }
                    .clip(RoundedCornerShape(24.dp))
                    .background(Brush.verticalGradient(listOf(Color(0xFF0A7E46), Color(0xFF06552F))))
                    .border(2.dp, FplText.copy(alpha = 0.3f), RoundedCornerShape(24.dp))
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val strokeColor = FplText.copy(alpha = 0.25f)
                    val strokeWidth = 3f
                    drawLine(strokeColor, Offset(0f, size.height / 2), Offset(size.width, size.height / 2), strokeWidth)
                    drawCircle(strokeColor, 110f, Offset(size.width / 2, size.height / 2), style = Stroke(strokeWidth))
                    val rectWidth = size.width * 0.56f
                    val rectX = (size.width - rectWidth) / 2f
                    drawRect(strokeColor, Offset(rectX, 0f), Size(rectWidth, 140f), style = Stroke(strokeWidth))
                    drawRect(strokeColor, Offset(rectX, size.height - 140f), Size(rectWidth, 140f), style = Stroke(strokeWidth))
                }

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(vertical = 14.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    lineGroups.forEach { groupIndices ->
                        DraftPitchRow(
                            slotIndices = groupIndices,
                            slotPositions = slotPositions,
                            slotPlayerIds = slotPlayerIds,
                            playersById = playersById,
                            teamsMap = teamsMap,
                            nextOpponentByTeam = nextOpponentByTeam,
                            captainId = scoringCaptainId,
                            viceCaptainId = viceCaptainId,
                            swapSourceIndex = if (isViewingCurrentRound) null else swapSourceIndex,
                            isReadOnly = isViewingCurrentRound,
                            getPoints = ::getPlayerPoints,
                            onSlotClick = ::onPitchOrBenchSlotClick
                        )
                    }
                }
            }

            IconButton(
                onClick = { sharePitch() },
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(10.dp)
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.35f))
            ) {
                Icon(Icons.Default.Share, contentDescription = "Share Squad", tint = Color.White, modifier = Modifier.size(20.dp))
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = FplSurface)
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 8.dp, start = 4.dp, end = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Your Bench (${4 - missingBenchCount}/4)",
                        color = if (missingBenchCount == 0 || isViewingCurrentRound) FplGreen else FplPink,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                DraftPitchRow(
                    slotIndices = listOf(11, 12, 13, 14),
                    slotPositions = slotPositions,
                    slotPlayerIds = slotPlayerIds,
                    playersById = playersById,
                    teamsMap = teamsMap,
                    nextOpponentByTeam = nextOpponentByTeam,
                    captainId = scoringCaptainId,
                    viceCaptainId = viceCaptainId,
                    swapSourceIndex = if (isViewingCurrentRound) null else swapSourceIndex,
                    isReadOnly = isViewingCurrentRound,
                    getPoints = ::getPlayerPoints,
                    onSlotClick = ::onPitchOrBenchSlotClick,
                    showManagerSlot = true,
                    manager = selectedManager,
                    managerTeamCode = selectedManagerTeamCode,
                    managerPoints = selectedManagerPoints,
                    onManagerClick = { if (!isViewingCurrentRound) showManagerPicker = true }
                )
            }
        }
    }

    if (showManagerPicker) {
        ManagerPickerDialog(
            managers = managerList,
            teams = teamsMap,
            selectedTeamId = managerTeamId,
            gameweek = activeGwId,
            pointsFor = { id -> managerPointsForGw(upcomingFixtures, activeGwId, id, teamRanks) },
            onPick = { picked ->
                managerTeamId = picked
                showManagerPicker = false
                hasUnsavedChanges = true
            },
            onClear = {
                managerTeamId = null
                showManagerPicker = false
                hasUnsavedChanges = true
            },
            onDismiss = { showManagerPicker = false }
        )
    }

    if (showResetConfirm) {
        ResetDraftConfirmDialog(
            nextGwId = nextGwId,
            onConfirm = {
                showResetConfirm = false
                clearDraftForNextRound()
            },
            onDismiss = { showResetConfirm = false }
        )
    }

    validationDialogErrors?.let { errorsList ->
        SquadValidationDialog(
            errorsList = errorsList,
            onDismiss = { validationDialogErrors = null }
        )
    }

    val currentIdx = activeSlotIndex
    if (!isViewingCurrentRound && currentIdx != null && !showPickerDialog) {
        val existingPlayer = slotPlayerIds[currentIdx]?.let { playersById[it] }
        if (existingPlayer == null) {
            LaunchedEffect(currentIdx) { showPickerDialog = true }
        } else {
            SlotActionDialog(
                player = existingPlayer,
                team = teamsMap[existingPlayer.teamId],
                isBenchSlot = currentIdx >= 11,
                onSwapClick = {
                    swapSourceIndex = currentIdx
                    activeSlotIndex = null
                },
                onSetCaptain = {
                    captainId = existingPlayer.id
                    if (viceCaptainId == existingPlayer.id) viceCaptainId = null
                    hasUnsavedChanges = true
                    activeSlotIndex = null
                },
                onSetViceCaptain = {
                    viceCaptainId = existingPlayer.id
                    if (captainId == existingPlayer.id) captainId = null
                    hasUnsavedChanges = true
                    activeSlotIndex = null
                },
                onReplaceClick = { showPickerDialog = true },
                onStatsClick = {
                    activeSlotIndex = null
                    statsDialogPlayer = existingPlayer
                },
                onRemoveClick = {
                    if (captainId == existingPlayer.id) captainId = null
                    if (viceCaptainId == existingPlayer.id) viceCaptainId = null
                    slotPlayerIds[currentIdx] = null
                    hasUnsavedChanges = true
                    activeSlotIndex = null
                },
                onDismiss = { activeSlotIndex = null }
            )
        }
    }

    statsDialogPlayer?.let { player ->
        DraftPlayerStatsWithFdrDialog(
            player = player,
            team = teamsMap[player.teamId],
            teamsMap = teamsMap,
            upcomingFixtures = upcomingFixtures,
            onDismiss = { statsDialogPlayer = null }
        )
    }

    if (!isViewingCurrentRound && currentIdx != null && showPickerDialog) {
        val requiredPos = slotPositions[currentIdx]
        val currentOccupant = slotPlayerIds[currentIdx]?.let { playersById[it] }
        val maxAffordableForSlot = remainingBank + (currentOccupant?.price ?: 0.0)
        val alreadyChosenIds = slotPlayerIds.filterNotNull().toSet()

        val teamCounts = remember(slotPlayerIds.toList(), currentIdx, playersById) {
            slotPlayerIds
                .mapIndexedNotNull { index, playerId ->
                    if (index == currentIdx || playerId == null) null
                    else playersById[playerId]?.teamId
                }
                .groupingBy { it }
                .eachCount()
        }

        DraftPlayerPickerDialog(
            requiredPosition = requiredPos,
            maxAffordablePrice = maxAffordableForSlot,
            teamCounts = teamCounts,
            allPlayers = players,
            teamsMap = teamsMap,
            alreadySelectedIds = alreadyChosenIds,
            onSelectPlayer = { chosen ->
                slotPlayerIds[currentIdx] = chosen.id
                hasUnsavedChanges = true
                showPickerDialog = false
                activeSlotIndex = null
            },
            onDismiss = {
                showPickerDialog = false
                activeSlotIndex = null
            }
        )
    }
}