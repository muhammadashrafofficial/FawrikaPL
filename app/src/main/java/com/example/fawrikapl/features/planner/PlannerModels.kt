package com.example.fawrikapl.features.planner

import com.example.fawrikapl.core.model.FixtureDto
import com.example.fawrikapl.core.model.PickDto
import com.example.fawrikapl.core.model.PlayerDto
import com.example.fawrikapl.core.model.TeamDto
import com.example.fawrikapl.core.model.isFinished
import kotlin.math.roundToInt

internal const val PLANNER_GWS_COUNT = 5
internal const val MAX_PLANNER_FREE_TRANSFERS = 5
internal const val MAX_PLAYERS_PER_CLUB = 3

data class PlannedTransfer(
    val outId: Int,
    val inId: Int
)

data class GwUserActions(
    val transfers: List<PlannedTransfer> = emptyList(),
    val swaps: List<Pair<Int, Int>> = emptyList(),
    val captainId: Int? = null,
    val viceCaptainId: Int? = null
) {
    val isEmpty: Boolean
        get() = transfers.isEmpty() && swaps.isEmpty() && captainId == null && viceCaptainId == null
}

data class PlayerGwFixture(
    val event: Int,
    val opponentShortName: String,
    val isHome: Boolean,
    val difficulty: Int
)

data class ResolvedGwState(
    val gw: Int,
    val squadIds: List<Int>, // 0..10 أساسي، 11..14 دكة
    val bankBeforeTenths: Int,
    val bankAfterTenths: Int,
    val freeTransfersAvailable: Int,
    val hitPoints: Int,
    val transfers: List<PlannedTransfer>,
    val transferredInIds: Set<Int>,
    val captainId: Int,
    val viceCaptainId: Int,
    val starterXPtsMap: Map<Int, Double>,
    val totalProjectedXPts: Double,
    val baselineProjectedXPts: Double,
    val overBudget: Boolean,
    val clubLimitBreached: Boolean,
    val hasExplicitActions: Boolean
)

enum class PlannerCandidateSort {
    XPTS,
    FORM,
    FIXTURES,
    PRICE
}

internal fun resolveUpcomingGameweeks(
    fixtures: List<FixtureDto>,
    currentEventHint: Int,
    count: Int = PLANNER_GWS_COUNT
): List<Int> {
    val fromFixtures = fixtures
        .asSequence()
        .filter { !it.isFinished && (it.event ?: 0) > 0 }
        .mapNotNull { it.event }
        .distinct()
        .sorted()
        .take(count)
        .toList()

    if (fromFixtures.isNotEmpty()) return fromFixtures

    val startGw = (currentEventHint + 1).coerceAtLeast(1)
    return (0 until count).map { startGw + it }
}

internal fun resolvePlayerGwFixtures(
    teamId: Int,
    gw: Int,
    fixtures: List<FixtureDto>,
    teamsMap: Map<Int, TeamDto>
): List<PlayerGwFixture> {
    return fixtures
        .asSequence()
        .filter { it.event == gw && (it.teamH == teamId || it.teamA == teamId) }
        .map { f ->
            val isHome = f.teamH == teamId
            val oppId = if (isHome) f.teamA else f.teamH
            val diff = if (isHome) f.teamHDifficulty else f.teamADifficulty
            PlayerGwFixture(
                event = gw,
                opponentShortName = teamsMap[oppId]?.shortName ?: "TBD",
                isHome = isHome,
                difficulty = diff
            )
        }
        .toList()
}

internal fun resolveNextDifficulties(
    teamId: Int,
    fromGw: Int,
    fixtures: List<FixtureDto>,
    limit: Int = 3
): List<Int> {
    return fixtures
        .asSequence()
        .filter { !it.isFinished && (it.event ?: 0) >= fromGw && (it.teamH == teamId || it.teamA == teamId) }
        .sortedBy { it.event }
        .take(limit)
        .map { f -> if (f.teamH == teamId) f.teamHDifficulty else f.teamADifficulty }
        .toList()
}

internal fun projectPlayerGwPoints(
    player: PlayerDto,
    gwFixtures: List<PlayerGwFixture>
): Double {
    if (gwFixtures.isEmpty()) return 0.0

    val availabilityMultiplier = when (player.status.lowercase()) {
        "a" -> 1.0
        "d" -> 0.65
        else -> 0.0
    }
    if (availabilityMultiplier <= 0.0) return 0.0

    val formVal = player.form.toDoubleOrNull() ?: 0.0
    val ppgVal = player.pointsPerGame.toDoubleOrNull() ?: 0.0
    val basePerMatch = when {
        formVal > 0.0 || ppgVal > 0.0 -> (formVal * 0.58 + ppgVal * 0.42)
        player.totalPoints > 0 -> (player.totalPoints / 15.0).coerceAtLeast(1.5)
        else -> 2.0
    }.coerceAtLeast(1.2)

    val total = gwFixtures.sumOf { fix ->
        val fdrMultiplier = when (fix.difficulty) {
            1 -> 1.24
            2 -> 1.12
            3 -> 1.00
            4 -> 0.88
            else -> 0.76
        }
        val homeMultiplier = if (fix.isHome) 1.06 else 0.95
        basePerMatch * fdrMultiplier * homeMultiplier * availabilityMultiplier
    }

    return (total * 10.0).roundToInt() / 10.0
}

internal fun isValidStartingXi(
    starterIds: List<Int>,
    playersById: Map<Int, PlayerDto>
): Boolean {
    if (starterIds.size != 11) return false
    var gkp = 0
    var def = 0
    var mid = 0
    var fwd = 0
    for (id in starterIds) {
        when (playersById[id]?.position) {
            1 -> gkp++
            2 -> def++
            3 -> mid++
            4 -> fwd++
            else -> return false
        }
    }
    return gkp == 1 && def in 3..5 && mid in 2..5 && fwd in 1..3
}

internal fun validSwapTargetsFor(
    selectedPlayerId: Int,
    squadIds: List<Int>,
    playersById: Map<Int, PlayerDto>
): Set<Int> {
    if (squadIds.size < 15) return emptySet()
    val selectedIdx = squadIds.indexOf(selectedPlayerId)
    if (selectedIdx < 0) return emptySet()

    val validTargets = mutableSetOf<Int>()
    for (targetIdx in squadIds.indices) {
        if (targetIdx == selectedIdx) continue
        val targetId = squadIds[targetIdx]

        // تبديل ترتيب الدكة مع الدكة (بين لاعبي الميدان 12..14)
        if (selectedIdx >= 11 && targetIdx >= 11) {
            if (selectedIdx > 11 && targetIdx > 11) {
                validTargets.add(targetId)
            }
            continue
        }

        // تبديل بين أساسي واحتياطي: نتحقق من صلاحية التشكيلة بعد التبديل
        if ((selectedIdx < 11) != (targetIdx < 11)) {
            val candidateSquad = squadIds.toMutableList().apply {
                this[selectedIdx] = targetId
                this[targetIdx] = selectedPlayerId
            }
            if (isValidStartingXi(candidateSquad.take(11), playersById)) {
                validTargets.add(targetId)
            }
        }
    }
    return validTargets
}

internal fun buildPlannerTimeline(
    upcomingGws: List<Int>,
    initialPicks: List<PickDto>,
    playersById: Map<Int, PlayerDto>,
    fixtures: List<FixtureDto>,
    teamsMap: Map<Int, TeamDto>,
    initialBankTenths: Int,
    initialFreeTransfers: Int,
    actionsByGw: Map<Int, GwUserActions>
): List<ResolvedGwState> {
    if (upcomingGws.isEmpty() || initialPicks.isEmpty()) return emptyList()

    val orderedBaseIds = initialPicks
        .sortedBy { it.pitchPosition }
        .map { it.playerId }
        .filter { playersById.containsKey(it) }

    if (orderedBaseIds.isEmpty()) return emptyList()

    val baseStarters = orderedBaseIds.take(11)
    val starterSetInitial = baseStarters.toSet()

    // قراءة الكابتن ونائب الكابتن الفعليين من تشكيلة المستخدم
    val pickCaptain = initialPicks
        .firstOrNull { it.isCaptain && it.playerId in starterSetInitial }
        ?.playerId
    val pickVice = initialPicks
        .firstOrNull { it.isViceCaptain && it.playerId in starterSetInitial && it.playerId != pickCaptain }
        ?.playerId

    val defaultCaptain = pickCaptain
        ?: baseStarters.maxByOrNull { playersById[it]?.nowCost ?: 0 }
        ?: baseStarters.first()
    val defaultVice = pickVice
        ?: baseStarters.filter { it != defaultCaptain }.maxByOrNull { playersById[it]?.nowCost ?: 0 }
        ?: defaultCaptain

    var currentSquad = orderedBaseIds.toMutableList()
    var currentBank = initialBankTenths
    var currentFt = initialFreeTransfers.coerceIn(0, MAX_PLANNER_FREE_TRANSFERS)
    var currentCaptain = defaultCaptain
    var currentVice = defaultVice

    val timeline = mutableListOf<ResolvedGwState>()

    for (gw in upcomingGws) {
        val actions = actionsByGw[gw] ?: GwUserActions()
        val bankBefore = currentBank
        val ftAvailable = currentFt
        val validTransfers = mutableListOf<PlannedTransfer>()

        // 1. تطبيق صفقات البيع والشراء في هذه الجولة
        for (move in actions.transfers) {
            val outIdx = currentSquad.indexOf(move.outId)
            val outPlayer = playersById[move.outId]
            val inPlayer = playersById[move.inId]
            if (outIdx >= 0 && outPlayer != null && inPlayer != null && move.inId !in currentSquad) {
                currentSquad[outIdx] = move.inId
                currentBank += (outPlayer.nowCost - inPlayer.nowCost)
                validTransfers.add(move)

                if (currentCaptain == move.outId) currentCaptain = move.inId
                if (currentVice == move.outId) currentVice = move.inId
            }
        }

        // 2. تطبيق تبديلات الدكة والملعب
        for ((idA, idB) in actions.swaps) {
            val idxA = currentSquad.indexOf(idA)
            val idxB = currentSquad.indexOf(idB)
            if (idxA >= 0 && idxB >= 0 && idxA != idxB) {
                val candidate = currentSquad.toMutableList().apply {
                    this[idxA] = idB
                    this[idxB] = idA
                }
                if (candidate.size < 11 || isValidStartingXi(candidate.take(11), playersById)) {
                    currentSquad = candidate
                }
            }
        }

        // 3. تحديث الكابتن ونائب الكابتن
        val starterSet = currentSquad.take(11).toSet()
        actions.captainId?.takeIf { it in starterSet }?.let { chosenCap ->
            if (chosenCap == currentVice) currentVice = currentCaptain
            currentCaptain = chosenCap
        }
        actions.viceCaptainId?.takeIf { it in starterSet && it != currentCaptain }?.let { chosenVice ->
            currentVice = chosenVice
        }
        if (currentCaptain !in starterSet && starterSet.isNotEmpty()) {
            currentCaptain = if (currentVice in starterSet) currentVice else starterSet.first()
        }
        if (currentVice !in starterSet || currentVice == currentCaptain) {
            currentVice = starterSet.firstOrNull { it != currentCaptain } ?: currentCaptain
        }

        // 4. حساب النقاط المتوقعة لكل لاعب في الجولة الحالية
        val xPtsMap = mutableMapOf<Int, Double>()
        for (pid in currentSquad) {
            val player = playersById[pid] ?: continue
            val gwFixes = resolvePlayerGwFixtures(player.teamId, gw, fixtures, teamsMap)
            xPtsMap[pid] = projectPlayerGwPoints(player, gwFixes)
        }

        val totalStarterXPts = currentSquad.take(11).sumOf { pid ->
            val base = xPtsMap[pid] ?: 0.0
            if (pid == currentCaptain) base * 2.0 else base
        }

        // مقارنة النقاط بالتشكيلة الأصلية بدون أي تغييرات
        val baselineXPts = orderedBaseIds.take(11).sumOf { pid ->
            val p = playersById[pid] ?: return@sumOf 0.0
            val base = projectPlayerGwPoints(p, resolvePlayerGwFixtures(p.teamId, gw, fixtures, teamsMap))
            if (pid == defaultCaptain) base * 2.0 else base
        }

        // 5. حساب التحويلات المجانية وخصم النقاط (Hits)
        val movesCount = validTransfers.size
        val freeUsed = minOf(movesCount, ftAvailable)
        val extraMoves = (movesCount - ftAvailable).coerceAtLeast(0)
        val hitPoints = extraMoves * 4
        val remainingFt = ftAvailable - freeUsed

        // 6. فحص قيود الميزانية وعدد لاعبي النادي الواحد (حد أقصى 3)
        val clubCounts = currentSquad
            .mapNotNull { playersById[it]?.teamId }
            .groupingBy { it }
            .eachCount()
        val clubLimitBreached = clubCounts.values.any { it > MAX_PLAYERS_PER_CLUB }

        timeline.add(
            ResolvedGwState(
                gw = gw,
                squadIds = currentSquad.toList(),
                bankBeforeTenths = bankBefore,
                bankAfterTenths = currentBank,
                freeTransfersAvailable = ftAvailable,
                hitPoints = hitPoints,
                transfers = validTransfers,
                transferredInIds = validTransfers.map { it.inId }.toSet(),
                captainId = currentCaptain,
                viceCaptainId = currentVice,
                starterXPtsMap = xPtsMap,
                totalProjectedXPts = (totalStarterXPts * 10.0).roundToInt() / 10.0,
                baselineProjectedXPts = (baselineXPts * 10.0).roundToInt() / 10.0,
                overBudget = currentBank < 0,
                clubLimitBreached = clubLimitBreached,
                hasExplicitActions = !actions.isEmpty
            )
        )

        // ترحيل التحويلات المجانية للجولة القادمة (+1 بحد أقصى 5)
        currentFt = (remainingFt + 1).coerceIn(1, MAX_PLANNER_FREE_TRANSFERS)
    }

    return timeline
}

internal fun findReplacementCandidates(
    outPlayer: PlayerDto,
    allPlayers: List<PlayerDto>,
    currentSquadIds: List<Int>,
    playersById: Map<Int, PlayerDto>,
    maxBudgetTenths: Int,
    targetGw: Int,
    fixtures: List<FixtureDto>,
    teamsMap: Map<Int, TeamDto>,
    query: String,
    sort: PlannerCandidateSort
): List<PlayerDto> {
    val squadSet = currentSquadIds.toSet()
    val clubCountsExcludingOut = currentSquadIds
        .filter { it != outPlayer.id }
        .mapNotNull { playersById[it]?.teamId }
        .groupingBy { it }
        .eachCount()

    val trimmedQuery = query.trim()

    val filtered = allPlayers
        .asSequence()
        .filter { it.position == outPlayer.position }
        .filter { it.id !in squadSet }
        .filter { it.nowCost <= maxBudgetTenths }
        .filter { (clubCountsExcludingOut[it.teamId] ?: 0) < MAX_PLAYERS_PER_CLUB }
        .filter { candidate ->
            if (trimmedQuery.isEmpty()) true
            else {
                val team = teamsMap[candidate.teamId]
                candidate.name.contains(trimmedQuery, ignoreCase = true) ||
                        (team?.name?.contains(trimmedQuery, ignoreCase = true) == true) ||
                        (team?.shortName?.contains(trimmedQuery, ignoreCase = true) == true)
            }
        }

    val sorted = when (sort) {
        PlannerCandidateSort.XPTS -> filtered.sortedByDescending { p ->
            projectPlayerGwPoints(p, resolvePlayerGwFixtures(p.teamId, targetGw, fixtures, teamsMap))
        }
        PlannerCandidateSort.FORM -> filtered.sortedByDescending { p ->
            p.form.toDoubleOrNull() ?: 0.0
        }
        PlannerCandidateSort.FIXTURES -> filtered.sortedBy { p ->
            val diffs = resolveNextDifficulties(p.teamId, targetGw, fixtures, limit = 3)
            if (diffs.isEmpty()) 99.0 else diffs.average()
        }
        PlannerCandidateSort.PRICE -> filtered.sortedByDescending { it.nowCost }
    }

    return sorted.take(60).toList()
}