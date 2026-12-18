package com.fawrika.app.features.alanejila

import android.content.ClipData
import android.content.Intent
import android.graphics.Bitmap
import android.widget.Toast
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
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
import com.fawrika.app.core.localization.tr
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
                context.startActivity(Intent.createChooser(intent, tr(context, "مشاركة التشكيلة", "Share team")))
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                Toast.makeText(context, tr(context, "تعذر مشاركة صورة التشكيلة", "Could not share squad image"), Toast.LENGTH_SHORT).show()
            }
        }
    }

    val playersById = remember(players) { players.associateBy { it.id } }
    val nextGwId = currentGwId + 1

    val roundPagerState = rememberPagerState(initialPage = 0, pageCount = { 2 })
    val isViewingCurrentRound = roundPagerState.currentPage == 1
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

    val teamFdrMap = remember(upcomingFixtures, teamsMap) {
        teamsMap.keys.associateWith { teamId ->
            val nextThree = FplNativeNetwork.getNextFixturesForTeam(
                teamId = teamId,
                allFixtures = upcomingFixtures,
                teamsMap = teamsMap,
                limit = 3
            )
            if (nextThree.isEmpty()) 3.0 else nextThree.map { it.difficulty.toDouble() }.average()
        }
    }

    var statsDialogPlayer by remember { mutableStateOf<PlayerDto?>(null) }
    var swapSourceIndex by remember { mutableStateOf<Int?>(null) }
    var activeSlotIndex by remember { mutableStateOf<Int?>(null) }
    var showPickerDialog by remember { mutableStateOf(false) }
    var showAutoPickDialog by remember { mutableStateOf(false) }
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

    fun clearDraftForNextRound() {
        for (i in 0 until 15) {
            slotPlayerIds[i] = null
            slotPositions[i] = DEFAULT_SLOT_POSITIONS[i]
        }
        captainId = null
        viceCaptainId = null
        swapSourceIndex = null
        hasUnsavedChanges = false
        scope.launch { DraftRepository.clear(context, nextGwId) }
        Toast.makeText(context, tr(context, "تم تفريغ تشكيلة الجولة $nextGwId بالكامل", "Cleared GW$nextGwId squad"), Toast.LENGTH_SHORT).show()
    }

    fun applyAutoPick(strategy: AutoPickStrategy, fillOnlyEmpty: Boolean) {
        if (isViewingCurrentRound || players.isEmpty()) return
        if (!fillOnlyEmpty) {
            for (i in 0 until 15) {
                slotPositions[i] = DEFAULT_SLOT_POSITIONS[i]
            }
        }
        val result = autoPickDraftSquad(
            allPlayers = players,
            slotPositions = slotPositions.toList(),
            currentSlotPlayerIds = slotPlayerIds.toList(),
            fillOnlyEmpty = fillOnlyEmpty,
            strategy = strategy,
            teamFdrMap = teamFdrMap,
            maxBudget = MAX_BUDGET
        )
        for (i in 0 until 15) {
            slotPlayerIds[i] = result.slotPlayerIds.getOrNull(i)
        }
        val newStarterIds = (0..10).mapNotNull { slotPlayerIds[it] }.toSet()
        if (!fillOnlyEmpty || captainId == null || captainId !in newStarterIds) {
            captainId = result.captainId
        }
        if (!fillOnlyEmpty || viceCaptainId == null || viceCaptainId !in newStarterIds || viceCaptainId == captainId) {
            viceCaptainId = result.viceCaptainId?.takeIf { it != captainId }
                ?: newStarterIds.firstOrNull { it != captainId }
        }
        swapSourceIndex = null
        hasUnsavedChanges = true
        Toast.makeText(
            context,
            tr(context, "تم بناء التشكيلة التلقائية! راجعها ثم اضغط حفظ", "Smart Auto-Pick applied! Review & press Save"),
            Toast.LENGTH_SHORT
        ).show()
    }

    fun copyPreviousRoundDraft() {
        if (isViewingCurrentRound || players.isEmpty()) return
        scope.launch {
            val prevDraft = DraftRepository.load(context, currentGwId)
            val savedSlots = prevDraft.slots
            if (savedSlots.isNullOrBlank()) {
                Toast.makeText(
                    context,
                    tr(context, "لا توجد تشكيلة محفوظة في الجولة السابقة (GW$currentGwId)", "No saved squad found for GW$currentGwId"),
                    Toast.LENGTH_SHORT
                ).show()
                return@launch
            }
            val posParts = prevDraft.positions?.split(",")
            val slotParts = savedSlots.split(",")
            val nameParts = prevDraft.names?.split("|")
            val seen = mutableSetOf<Int>()
            for (i in 0 until 15) {
                val pos = posParts?.getOrNull(i)?.toIntOrNull()?.takeIf { it in 1..4 } ?: DEFAULT_SLOT_POSITIONS[i]
                slotPositions[i] = pos
                val id = slotParts.getOrNull(i)?.toIntOrNull()
                val p = id?.let { playersById[it] }
                val nameOk = nameParts == null || nameParts.getOrNull(i).isNullOrBlank() || nameParts[i] == p?.name
                slotPlayerIds[i] = if (p != null && p.position == pos && nameOk && seen.add(p.id)) p.id else null
            }
            val starterSet = (0..10).mapNotNull { slotPlayerIds[it] }.toSet()
            captainId = prevDraft.captainId?.takeIf { it in starterSet }
            viceCaptainId = prevDraft.viceId?.takeIf { it in starterSet && it != captainId }
            swapSourceIndex = null
            hasUnsavedChanges = true
            Toast.makeText(
                context,
                tr(context, "تم نسخ تشكيلة الجولة $currentGwId إلى الجولة $nextGwId", "Copied GW$currentGwId squad to GW$nextGwId"),
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    fun importRealFplTeam() {
        if (isViewingCurrentRound) return
        val official = realTeam
        if (official == null) {
            Toast.makeText(
                context,
                tr(context, "فريقك الرسمي غير متاح حالياً", "Your official FPL squad is not available"),
                Toast.LENGTH_SHORT
            ).show()
            return
        }
        for (i in 0 until 15) {
            slotPositions[i] = official.slotPositions.getOrElse(i) { DEFAULT_SLOT_POSITIONS[i] }
            slotPlayerIds[i] = official.slotPlayerIds.getOrNull(i)
        }
        captainId = official.captainId
        viceCaptainId = official.viceCaptainId
        swapSourceIndex = null
        hasUnsavedChanges = true
        Toast.makeText(
            context,
            tr(context, "تم استيراد فريقك الرسمي في FPL", "Imported your official FPL squad"),
            Toast.LENGTH_SHORT
        ).show()
    }

    fun reorderBenchSlots(fromIdx: Int, toIdx: Int) {
        if (isViewingCurrentRound) return
        if (fromIdx !in 12..14 || toIdx !in 12..14 || fromIdx == toIdx) return
        val tmpId = slotPlayerIds[fromIdx]
        slotPlayerIds[fromIdx] = slotPlayerIds[toIdx]
        slotPlayerIds[toIdx] = tmpId
        val tmpPos = slotPositions[fromIdx]
        slotPositions[fromIdx] = slotPositions[toIdx]
        slotPositions[toIdx] = tmpPos
        swapSourceIndex = null
        hasUnsavedChanges = true
    }

    LaunchedEffect(activeGwId) {
        swapSourceIndex = null
        activeSlotIndex = null
        showPickerDialog = false
        showAutoPickDialog = false
        hasUnsavedChanges = false
    }

    val starterPlayers = (0..10).mapNotNull { idx -> slotPlayerIds[idx]?.let { playersById[it] } }
    val benchPlayers = (11..14).mapNotNull { idx -> slotPlayerIds[idx]?.let { playersById[it] } }
    val allSelectedPlayers = starterPlayers + benchPlayers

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
                viceId = viceCaptainId ?: -1
            )
        }
    }

    LaunchedEffect(
        isViewingCurrentRound,
        nextGwId,
        slotPlayerIds.toList(),
        slotPositions.toList(),
        captainId,
        viceCaptainId
    ) {
        if (!isViewingCurrentRound && players.isNotEmpty()) {
            persistDraftForNextRound()
        }
    }

    fun getValidationErrors(): List<String> {
        val errors = mutableListOf<String>()
        if (missingPitchCount > 0) {
            errors.add(tr(context, "• ينقصك $missingPitchCount لاعب في التشكيلة الأساسية (الملعب).", "• Missing $missingPitchCount starter(s) on the pitch."))
        }
        if (missingBenchCount > 0) {
            errors.add(tr(context, "• ينقصك $missingBenchCount لاعب في دكة البدلاء.", "• Missing $missingBenchCount player(s) on the bench."))
        }
        if (!hasValidCaptain) errors.add(tr(context, "• اختر الكابتن (C)", "• Select Captain (C)"))
        if (!hasValidViceCaptain) errors.add(tr(context, "• اختر نائب الكابتن (V)", "• Select Vice-Captain (V)"))
        if (totalSquadCost > MAX_BUDGET + 0.001) {
            errors.add(tr(context, "• تجاوزت ميزانية 100.0m.", "• Exceeded 100.0m budget."))
        }
        val exceededTeam = allSelectedPlayers.groupingBy { it.teamId }.eachCount().entries.find { it.value > 3 }
        if (exceededTeam != null) {
            val teamName = teamsMap[exceededTeam.key]?.shortName ?: tr(context, "النادي", "Club")
            errors.add(tr(context, "• الحد الأقصى 3 لاعبين من $teamName.", "• Max 3 players allowed from $teamName."))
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
        Toast.makeText(context, tr(context, "تم حفظ تشكيلة الجولة $nextGwId!", "Saved Squad GW$nextGwId!"), Toast.LENGTH_SHORT).show()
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
                tr(
                    context,
                    "لا يمكن إجراء هذا التبديل! يجب وجود حارس، وعلى الأقل 3 مدافعين ومهاجم واحد في الملعب.",
                    "Invalid swap! You must have 1 GKP, at least 3 DEF, and at least 1 FWD on the pitch."
                ),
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

    fun didNotPlayAndFinished(player: PlayerDto): Boolean =
        teamStatuses[player.teamId] == MatchStatus.FINISHED &&
            if (player.gwMinutesKnown) player.gwMinutes == 0 else player.gwPoints == 0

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

    val squadCheckReport = remember(starterPlayers, benchPlayers, teamFdrMap) {
        if (starterPlayers.isEmpty()) null
        else evaluateDraftSquad(starterPlayers, benchPlayers, teamFdrMap)
    }

    val draftVsRealComparison = remember(isViewingCurrentRound, slotPlayerIds.toList(), captainId, draft, realTeam, playersById, teamFdrMap) {
        val official = realTeam ?: return@remember null
        if (isViewingCurrentRound) {
            val savedIds = draft?.slots
                ?.split(",")
                ?.map { it.toIntOrNull() }
                ?.takeIf { list -> list.any { it != null } }
                ?: return@remember null
            compareDraftWithRealTeam(
                draftSlotIds = savedIds,
                draftCaptainId = draft?.captainId,
                realTeam = official,
                playersById = playersById,
                teamFdrMap = teamFdrMap,
                isLivePointsMode = true
            )
        } else {
            compareDraftWithRealTeam(
                draftSlotIds = slotPlayerIds.toList(),
                draftCaptainId = captainId,
                realTeam = official,
                playersById = playersById,
                teamFdrMap = teamFdrMap,
                isLivePointsMode = false
            )
        }
    }

    fun onPitchOrBenchSlotClick(idx: Int) {
        if (isViewingCurrentRound) {
            val existingPlayer = slotPlayerIds.getOrNull(idx)?.let { playersById[it] }
            if (existingPlayer != null) {
                statsDialogPlayer = existingPlayer
            } else {
                Toast.makeText(context, tr(context, "لا يوجد لاعب مسجل في هذه الخانة للجولة الحالية", "No player in this slot for the current GW"), Toast.LENGTH_SHORT).show()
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

        RoundSwitcherBar(
            currentGwId = currentGwId,
            nextGwId = nextGwId,
            isViewingCurrentRound = isViewingCurrentRound,
            onSelectRound = { viewCurrent ->
                scope.launch { roundPagerState.animateScrollToPage(if (viewCurrent) 1 else 0) }
            }
        )

        if (!isViewingCurrentRound) {
            Spacer(modifier = Modifier.height(8.dp))
            DraftQuickToolsRow(
                hasRealTeam = realTeam != null,
                onAutoPickClick = { showAutoPickDialog = true },
                onCopyPrevRoundClick = { copyPreviousRoundDraft() },
                onImportRealTeamClick = { importRealFplTeam() }
            )
        }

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

        HorizontalPager(
            state = roundPagerState,
            modifier = Modifier.fillMaxWidth()
        ) { page ->
            val isCurrentPage = page == roundPagerState.currentPage
            Column(modifier = Modifier.fillMaxWidth()) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(510.dp)
                            .then(
                                if (isCurrentPage) {
                                    Modifier.drawWithContent {
                                        pitchLayer.record { this@drawWithContent.drawContent() }
                                        drawLayer(pitchLayer)
                                    }
                                } else {
                                    Modifier
                                }
                            )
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
                        Icon(Icons.Default.Share, contentDescription = tr("مشاركة التشكيلة", "Share Squad"), tint = Color.White, modifier = Modifier.size(20.dp))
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
                                text = tr("دكة البدلاء (${4 - missingBenchCount}/4)", "Your Bench (${4 - missingBenchCount}/4)"),
                                color = if (missingBenchCount == 0 || isViewingCurrentRound) FplGreen else FplPink,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = tr("الأولوية: GK • 1 • 2 • 3", "Priority: GK • 1 • 2 • 3"),
                                color = FplText.copy(alpha = 0.6f),
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold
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
                            onBenchReorder = ::reorderBenchSlots
                        )
                    }
                }

                squadCheckReport?.let { report ->
                    Spacer(modifier = Modifier.height(14.dp))
                    SquadCheckCard(
                        report = report,
                        captainId = scoringCaptainId,
                        nextOpponentByTeam = nextOpponentByTeam,
                        isReadOnly = isViewingCurrentRound,
                        onAssignCaptain = { newCapId ->
                            if (!isViewingCurrentRound) {
                                captainId = newCapId
                                if (viceCaptainId == newCapId) viceCaptainId = null
                                hasUnsavedChanges = true
                                Toast.makeText(
                                    context,
                                    tr(context, "تم تعيين ${playersById[newCapId]?.name ?: "اللاعب"} كابتن (C)", "Set ${playersById[newCapId]?.name ?: "Player"} as Captain (C)"),
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                        }
                    )
                }

                draftVsRealComparison?.let { comp ->
                    Spacer(modifier = Modifier.height(12.dp))
                    DraftVsRealComparisonCard(
                        comparison = comp,
                        activeGwId = activeGwId
                    )
                }
            }
        }
    }

    if (showAutoPickDialog && !isViewingCurrentRound) {
        AutoPickStrategyDialog(
            hasExistingPlayers = allSelectedPlayers.isNotEmpty(),
            hasEmptySlots = (missingPitchCount + missingBenchCount) > 0,
            onConfirm = { strategy, fillOnlyEmpty ->
                showAutoPickDialog = false
                applyAutoPick(strategy, fillOnlyEmpty)
            },
            onDismiss = { showAutoPickDialog = false }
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