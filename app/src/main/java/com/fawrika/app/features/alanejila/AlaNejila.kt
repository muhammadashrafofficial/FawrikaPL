package com.fawrika.app.features.alanejila

import android.content.ClipData
import android.content.Intent
import android.graphics.Bitmap
import android.widget.Toast
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import com.fawrika.app.core.data.DraftRepository
import com.fawrika.app.core.data.DraftSnapshot
import com.fawrika.app.core.designsystem.bottomBarContentPadding
import com.fawrika.app.core.model.FixtureDto
import com.fawrika.app.core.model.ManagerDto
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
import java.util.Locale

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
    managerInfo: ManagerDto? = null,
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
    val effectiveBudget = remember(managerInfo?.teamValueTenths, managerInfo?.bankTenths, realTeam, playersById) {
        val fromApi = managerInfo?.teamValueTenths?.takeIf { it > 0 }?.div(10.0)
        when {
            fromApi != null -> fromApi
            realTeam != null -> {
                val realSquadCost = realTeam.slotPlayerIds.mapNotNull { id -> id?.let { playersById[it]?.price } }.sum()
                val bank = (managerInfo?.bankTenths ?: 0) / 10.0
                (realSquadCost + bank).takeIf { it > 0.0 } ?: MAX_BUDGET
            }
            else -> MAX_BUDGET
        }
    }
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

    val haptic = LocalHapticFeedback.current
    var statsDialogPlayer by remember { mutableStateOf<PlayerDto?>(null) }
    var swapSourceIndex by remember { mutableStateOf<Int?>(null) }
    var benchSwapSourceIndex by remember { mutableStateOf<Int?>(null) }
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
        benchSwapSourceIndex = null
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
            maxBudget = effectiveBudget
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
        benchSwapSourceIndex = null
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
            benchSwapSourceIndex = null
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
        benchSwapSourceIndex = null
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
        benchSwapSourceIndex = null
        hasUnsavedChanges = true
    }

    fun onBenchBadgeClick(idx: Int) {
        if (isViewingCurrentRound || idx !in 12..14) return
        swapSourceIndex = null
        val currentSource = benchSwapSourceIndex
        when {
            currentSource == null -> benchSwapSourceIndex = idx
            currentSource == idx -> benchSwapSourceIndex = null
            else -> reorderBenchSlots(currentSource, idx)
        }
    }

    LaunchedEffect(activeGwId) {
        swapSourceIndex = null
        benchSwapSourceIndex = null
        activeSlotIndex = null
        showPickerDialog = false
        showAutoPickDialog = false
        hasUnsavedChanges = false
    }

    val starterPlayers = (0..10).mapNotNull { idx -> slotPlayerIds[idx]?.let { playersById[it] } }
    val benchPlayers = (11..14).mapNotNull { idx -> slotPlayerIds[idx]?.let { playersById[it] } }
    val allSelectedPlayers = starterPlayers + benchPlayers

    val totalSquadCost = allSelectedPlayers.sumOf { it.price }
    val remainingBank = (effectiveBudget - totalSquadCost).coerceAtLeast(-99.0)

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
        if (totalSquadCost > effectiveBudget + 0.001) {
            val budgetStr = String.format(Locale.US, "%.1f", effectiveBudget)
            errors.add(tr(context, "• تجاوزت ميزانية ${budgetStr}m.", "• Exceeded ${budgetStr}m budget."))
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
        benchSwapSourceIndex?.let { sourceIdx ->
            when {
                idx == sourceIdx -> benchSwapSourceIndex = null
                idx in 12..14 -> {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    reorderBenchSlots(sourceIdx, idx)
                }
                else -> {
                    benchSwapSourceIndex = null
                    activeSlotIndex = idx
                }
            }
            return
        }
        swapSourceIndex?.let { performSwap(it, idx) } ?: run { activeSlotIndex = idx }
    }

    var bottomDrawerTab by remember { mutableIntStateOf(0) }
    LaunchedEffect(swapSourceIndex, benchSwapSourceIndex) {
        if (swapSourceIndex != null || benchSwapSourceIndex != null) {
            bottomDrawerTab = 0
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 14.dp, vertical = 8.dp)
            .padding(bottom = bottomBarContentPadding()),
        verticalArrangement = Arrangement.spacedBy(10.dp)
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

        AlaNejilaHeroCard(
            currentGwId = currentGwId,
            nextGwId = nextGwId,
            isViewingCurrentRound = isViewingCurrentRound,
            displayedStarterPoints = displayedStarterPoints,
            displayedBenchPoints = displayedBenchPoints,
            totalSquadCost = totalSquadCost,
            remainingBank = remainingBank,
            maxBudget = effectiveBudget,
            hasRealTeam = realTeam != null,
            onSelectRound = { viewCurrent ->
                scope.launch { roundPagerState.animateScrollToPage(if (viewCurrent) 1 else 0) }
            },
            onAutoPickClick = { showAutoPickDialog = true },
            onCopyPrevRoundClick = { copyPreviousRoundDraft() },
            onImportRealTeamClick = { importRealFplTeam() }
        )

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

        if (!isViewingCurrentRound && swapSourceIndex != null) {
            SwapActiveBanner(onCancel = { swapSourceIndex = null })
        }

        val pitchIndices = (0..10).toList()
        val lineGroups = listOf(
            pitchIndices.filter { slotPositions[it] == 1 },
            pitchIndices.filter { slotPositions[it] == 2 },
            pitchIndices.filter { slotPositions[it] == 3 },
            pitchIndices.filter { slotPositions[it] == 4 }
        )

        HorizontalPager(
            state = roundPagerState,
            modifier = Modifier.fillMaxWidth(),
            beyondViewportPageCount = 0,
            flingBehavior = com.fawrika.app.core.designsystem.rememberSmoothPagerFlingBehavior(roundPagerState)
        ) { page ->
            val isCurrentPage = page == roundPagerState.currentPage

            // حاوية موحدة: الملعب الداكن + الدرج السفلي المتصل بتابين (الدكة | ضد الرسمي)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(FplSurface)
                    .border(1.dp, FplText.copy(alpha = 0.10f), RoundedCornerShape(20.dp))
            ) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(486.dp)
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
                            .background(
                                Brush.verticalGradient(
                                    listOf(Color(0xFF0F3D28), Color(0xFF0E3A26), Color(0xFF0B2F1F))
                                )
                            )
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            // Classic Emerald: شرائط عشب أفقية متبادلة
                            val stripes = 10
                            val stripeH = size.height / stripes
                            for (i in 0 until stripes) {
                                if (i % 2 == 1) {
                                    drawRect(
                                        color = Color(0xFF154F35).copy(alpha = 0.55f),
                                        topLeft = Offset(0f, i * stripeH),
                                        size = Size(size.width, stripeH)
                                    )
                                }
                            }

                            val strokeColor = Color.White.copy(alpha = 0.42f)
                            val strokeW = 1.3.dp.toPx()
                            val inset = 9.dp.toPx()
                            val innerW = size.width - inset * 2f
                            val innerH = size.height - inset * 2f
                            val centerX = size.width / 2f
                            val midY = size.height / 2f

                            // الإطار الخارجي للملعب
                            drawRect(
                                color = strokeColor,
                                topLeft = Offset(inset, inset),
                                size = Size(innerW, innerH),
                                style = Stroke(strokeW)
                            )

                            // أقواس الزوايا الأربع
                            val cornerR = 10.dp.toPx()
                            val cornerSize = Size(cornerR * 2f, cornerR * 2f)
                            drawArc(strokeColor, 0f, 90f, false, Offset(inset - cornerR, inset - cornerR), cornerSize, style = Stroke(strokeW))
                            drawArc(strokeColor, 90f, 90f, false, Offset(size.width - inset - cornerR, inset - cornerR), cornerSize, style = Stroke(strokeW))
                            drawArc(strokeColor, 270f, 90f, false, Offset(inset - cornerR, size.height - inset - cornerR), cornerSize, style = Stroke(strokeW))
                            drawArc(strokeColor, 180f, 90f, false, Offset(size.width - inset - cornerR, size.height - inset - cornerR), cornerSize, style = Stroke(strokeW))

                            // خط المنتصف ودائرة ونقطة المنتصف
                            drawLine(strokeColor, Offset(inset, midY), Offset(size.width - inset, midY), strokeW)
                            drawCircle(strokeColor, 36.dp.toPx(), Offset(centerX, midY), style = Stroke(strokeW))
                            drawCircle(strokeColor, 2.5.dp.toPx(), Offset(centerX, midY))

                            // منطقتا الجزاء والـ 6 ياردة + نقطتي وأقواس الجزاء
                            val penW = innerW * 0.56f
                            val penH = innerH * 0.155f
                            val penX = centerX - penW / 2f
                            drawRect(strokeColor, Offset(penX, inset), Size(penW, penH), style = Stroke(strokeW))
                            drawRect(strokeColor, Offset(penX, size.height - inset - penH), Size(penW, penH), style = Stroke(strokeW))

                            val sixW = innerW * 0.28f
                            val sixH = innerH * 0.062f
                            val sixX = centerX - sixW / 2f
                            drawRect(strokeColor, Offset(sixX, inset), Size(sixW, sixH), style = Stroke(strokeW))
                            drawRect(strokeColor, Offset(sixX, size.height - inset - sixH), Size(sixW, sixH), style = Stroke(strokeW))

                            val penSpotOffset = innerH * 0.11f
                            drawCircle(strokeColor, 2.dp.toPx(), Offset(centerX, inset + penSpotOffset))
                            drawCircle(strokeColor, 2.dp.toPx(), Offset(centerX, size.height - inset - penSpotOffset))

                            val arcR = 24.dp.toPx()
                            val arcSize = Size(arcR * 2f, arcR * 2f)
                            drawArc(
                                color = strokeColor,
                                startAngle = 35f,
                                sweepAngle = 110f,
                                useCenter = false,
                                topLeft = Offset(centerX - arcR, inset + penH - arcR * 0.58f),
                                size = arcSize,
                                style = Stroke(strokeW)
                            )
                            drawArc(
                                color = strokeColor,
                                startAngle = 215f,
                                sweepAngle = 110f,
                                useCenter = false,
                                topLeft = Offset(centerX - arcR, size.height - inset - penH - arcR * 1.42f),
                                size = arcSize,
                                style = Stroke(strokeW)
                            )
                        }

                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(vertical = 14.dp, horizontal = 4.dp),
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

                    // زر المشاركة الأنيق في الزاوية
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(10.dp)
                            .size(34.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(FplSurface.copy(alpha = 0.82f))
                            .border(1.dp, FplText.copy(alpha = 0.14f), RoundedCornerShape(10.dp))
                            .clickable { sharePitch() },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Share,
                            contentDescription = tr("مشاركة التشكيلة", "Share Squad"),
                            tint = FplText,
                            modifier = Modifier.size(17.dp)
                        )
                    }
                }

                // الدرج السفلي المتصل بتابين: الدكة (4/4) | ضد الرسمي
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(FplSurface)
                        .padding(top = 8.dp, bottom = 12.dp, start = 10.dp, end = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.CenterHorizontally)
                            .width(34.dp)
                            .height(4.dp)
                            .clip(CircleShape)
                            .background(FplText.copy(alpha = 0.22f))
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        AlaNejilaDrawerTab(
                            label = tr("الدكة (${4 - missingBenchCount}/4)", "Bench (${4 - missingBenchCount}/4)"),
                            isSelected = bottomDrawerTab == 0,
                            modifier = Modifier.weight(1f),
                            onClick = { bottomDrawerTab = 0 }
                        )
                        AlaNejilaDrawerTab(
                            label = tr("ضد الرسمي", "Draft vs Real"),
                            isSelected = bottomDrawerTab == 1,
                            modifier = Modifier.weight(1f),
                            onClick = { bottomDrawerTab = 1 }
                        )
                    }

                    if (bottomDrawerTab == 0) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (!isViewingCurrentRound && benchSwapSourceIndex != null) {
                                Text(
                                    text = tr("اختر بديلاً للتبديل معه", "Tap another sub to swap"),
                                    color = FplOrange,
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(FplOrange.copy(alpha = 0.16f))
                                        .border(0.8.dp, FplOrange.copy(alpha = 0.65f), RoundedCornerShape(8.dp))
                                        .clickable { benchSwapSourceIndex = null }
                                        .padding(horizontal = 8.dp, vertical = 2.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = tr("إلغاء", "Cancel"),
                                        color = FplOrange,
                                        fontSize = 9.5.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            } else {
                                Text(
                                    text = if (isViewingCurrentRound) {
                                        tr("الأولوية: GK • 1 • 2 • 3", "Priority: GK • 1 • 2 • 3")
                                    } else {
                                        tr("اضغط على (1 • 2 • 3) لتبديل الترتيب", "Tap (1 • 2 • 3) to swap bench order")
                                    },
                                    color = FplText.copy(alpha = 0.58f),
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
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
                            benchSwapSourceIndex = if (isViewingCurrentRound) null else benchSwapSourceIndex,
                            isReadOnly = isViewingCurrentRound,
                            getPoints = ::getPlayerPoints,
                            onSlotClick = ::onPitchOrBenchSlotClick,
                            onBenchBadgeClick = ::onBenchBadgeClick
                        )
                    } else {
                        DraftVsRealComparisonContent(
                            comparison = draftVsRealComparison,
                            activeGwId = activeGwId
                        )
                    }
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
                    benchSwapSourceIndex = null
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

@Composable
private fun AlaNejilaDrawerTab(
    label: String,
    isSelected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val textColor by animateColorAsState(
        targetValue = if (isSelected) FplText else FplText.copy(alpha = 0.52f),
        animationSpec = tween(180),
        label = "alaNejilaDrawerTabText"
    )
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .clickable { onClick() }
            .padding(top = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = label,
            color = textColor,
            fontSize = 12.5.sp,
            fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.SemiBold,
            maxLines = 1
        )
        Spacer(modifier = Modifier.height(6.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(2.5.dp)
                .clip(CircleShape)
                .background(if (isSelected) FplGreen else FplText.copy(alpha = 0.08f))
        )
    }
}