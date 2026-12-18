// ==========================================
// features/alanejila/AlaNejilaLogic.kt
// ==========================================
// دوال نقية لشاشة "على نجيلة" (بدون Android). الشاشة بتستخدمها، والاختبارات في tests/LogicTests.kt.

package com.fawrika.app.features.alanejila

import com.fawrika.app.core.model.PickDto
import com.fawrika.app.core.model.PlayerDto

// تشكيلة اللاعب الحقيقية في 15 خانة بنفس ترتيب شاشة الملعب
data class RealTeamSlots(
    val slotPositions: List<Int>,
    val slotPlayerIds: List<Int?>,
    val captainId: Int?,
    val viceCaptainId: Int?
)

// يبني التشكيلة الحقيقية من picks (الأساسيين 1..11 والدكة 12..15)
// الترتيب داخل الملعب: حارس، ثم الدفاع، ثم الوسط، ثم الهجوم (عدد كل خط حسب التشكيلة الحقيقية)
// بيرجع null لو البيانات ناقصة أو التشكيلة مش صحيحة
fun buildRealTeamSlots(picks: List<PickDto>, playersById: Map<Int, PlayerDto>): RealTeamSlots? {
    val starters = picks.filter { it.pitchPosition in 1..11 }.sortedBy { it.pitchPosition }
    val bench = picks.filter { it.pitchPosition in 12..15 }.sortedBy { it.pitchPosition }
    if (starters.size != 11 || bench.size != 4) return null

    val starterPlayers = mutableListOf<PlayerDto>()
    for (pick in starters) {
        starterPlayers.add(playersById[pick.playerId] ?: return null)
    }
    val benchPlayers = mutableListOf<PlayerDto>()
    for (pick in bench) {
        benchPlayers.add(playersById[pick.playerId] ?: return null)
    }

    val gk = starterPlayers.filter { it.position == 1 }
    val def = starterPlayers.filter { it.position == 2 }
    val mid = starterPlayers.filter { it.position == 3 }
    val fwd = starterPlayers.filter { it.position == 4 }
    if (gk.size != 1 || def.size !in 3..5 || mid.size !in 2..5 || fwd.size !in 1..3) return null

    val ordered = gk + def + mid + fwd + benchPlayers
    return RealTeamSlots(
        slotPositions = ordered.map { it.position },
        slotPlayerIds = ordered.map { it.id },
        captainId = picks.firstOrNull { it.isCaptain }?.playerId,
        viceCaptainId = picks.firstOrNull { it.isViceCaptain }?.playerId
    )
}

// نفس منطق التبديل التلقائي في LivePointsEngine:
// الأساسي اللي ماعبش ومباراته خلصت بيتبدل ببديل من الدكة بنفس النوع،
// ولو مفيش بديل يكمل الخط (3 دفاع، 2 وسط، مهاجم) ما بيتبدلش.
// بيرجع خريطة: id الأساسي اللي خرج -> البديل اللي دخل
fun autoSubPlan(
    starters: List<PlayerDto>,
    bench: List<PlayerDto>,
    didNotPlayAndFinished: (PlayerDto) -> Boolean
): Map<Int, PlayerDto> {
    val result = LinkedHashMap<Int, PlayerDto>()
    val activeStarters = starters.toMutableList()
    val availableBench = bench.filter { !didNotPlayAndFinished(it) }.toMutableList()

    for (starter in starters) {
        if (!didNotPlayAndFinished(starter)) continue

        val candidateIndex = availableBench.indexOfFirst { candidate ->
            if (starter.position == 1) {
                candidate.position == 1
            } else if (candidate.position == 1) {
                false
            } else {
                val simulated = activeStarters.filter { it.id != starter.id } + candidate
                simulated.count { it.position == 2 } >= 3 &&
                        simulated.count { it.position == 3 } >= 2 &&
                        simulated.count { it.position == 4 } >= 1
            }
        }

        if (candidateIndex != -1) {
            val subIn = availableBench.removeAt(candidateIndex)
            activeStarters.removeAll { it.id == starter.id }
            activeStarters.add(subIn)
            result[starter.id] = subIn
        }
    }
    return result
}

// الكابتن ينتقل للنائب لو الكابتن ماعبش والنائب في الأساسيين ولعب
fun effectiveCaptainId(
    captainId: Int?,
    viceId: Int?,
    captainDnp: Boolean,
    viceInXi: Boolean,
    viceDnp: Boolean
): Int? = if (captainId != null && captainDnp && viceId != null && viceInXi && !viceDnp) viceId else captainId

enum class AutoPickStrategy {
    EASIEST_FDR,
    BEST_FORM,
    HIGHEST_POINTS
}

data class AutoPickResult(
    val slotPlayerIds: List<Int?>,
    val captainId: Int?,
    val viceCaptainId: Int?
)

/**
 * يبني تشكيلة تلقائية ذكية (أو يملأ الخانات الفارغة فقط) ضمن الميزانية وحد 3 لاعبين من نفس النادي.
 */
fun autoPickDraftSquad(
    allPlayers: List<PlayerDto>,
    slotPositions: List<Int>,
    currentSlotPlayerIds: List<Int?>,
    fillOnlyEmpty: Boolean,
    strategy: AutoPickStrategy,
    teamFdrMap: Map<Int, Double> = emptyMap(),
    maxBudget: Double = 100.0
): AutoPickResult {
    if (allPlayers.isEmpty() || slotPositions.size < 15) {
        return AutoPickResult(currentSlotPlayerIds, null, null)
    }

    val resultIds = MutableList<Int?>(15) { idx ->
        if (fillOnlyEmpty) currentSlotPlayerIds.getOrNull(idx) else null
    }

    val playersById = allPlayers.associateBy { it.id }
    val selectedIds = resultIds.filterNotNull().toMutableSet()
    val teamCounts = mutableMapOf<Int, Int>()
    var currentCost = 0.0

    for (id in selectedIds) {
        val p = playersById[id] ?: continue
        teamCounts[p.teamId] = (teamCounts[p.teamId] ?: 0) + 1
        currentCost += p.price
    }

    // أرخص سعر متاح في كل مركز لحجز الحد الأدنى من الميزانية للخانات المتبقية
    val minPriceByPos = (1..4).associateWith { pos ->
        allPlayers
            .filter { it.position == pos && it.price > 0.0 }
            .minOfOrNull { it.price } ?: 4.0
    }

    fun playerScore(p: PlayerDto, isBench: Boolean): Double {
        val form = p.form.toDoubleOrNull() ?: 0.0
        val ppg = p.pointsPerGame.toDoubleOrNull() ?: 0.0
        val fdr = teamFdrMap[p.teamId] ?: 3.0
        val availabilityBonus = when (p.status) {
            "a" -> 1.0
            "d" -> 0.55
            else -> 0.1
        }
        val base = when (strategy) {
            AutoPickStrategy.EASIEST_FDR -> (6.0 - fdr) * 3.0 + form * 0.9 + ppg * 0.8 + p.totalPoints * 0.02
            AutoPickStrategy.BEST_FORM -> form * 2.5 + ppg * 1.2 + (6.0 - fdr) * 0.5 + p.totalPoints * 0.02
            AutoPickStrategy.HIGHEST_POINTS -> p.totalPoints * 0.18 + ppg * 2.2 + form * 1.1
        } * availabilityBonus

        // في الدكة نفضّل القيمة العالية مقابل السعر لتوفير الميزانية للأساسيين
        return if (isBench) base / (p.price.coerceAtLeast(4.0) * 0.65) else base
    }

    // نملأ الأساسيين أولاً (0..10) ثم الدكة (11..14)
    val emptyIndices = (0 until 15).filter { resultIds[it] == null }

    for ((step, slotIdx) in emptyIndices.withIndex()) {
        val requiredPos = slotPositions[slotIdx]
        val isBench = slotIdx >= 11

        // الميزانية المحجوزة كحد أدنى لبقية الخانات الفارغة بعد هذه الخانة
        val remainingEmpty = emptyIndices.drop(step + 1)
        val reservedForRest = remainingEmpty.sumOf { idx -> minPriceByPos[slotPositions[idx]] ?: 4.0 }
        // عند ملء الأساسيين، نترك هامشاً مريحاً قليلاً للدكة حتى لا تُستنفد الميزانية بالكامل
        val maxAllowedForThisSlot = (maxBudget - currentCost - reservedForRest).coerceAtLeast(0.0)

        val candidates = allPlayers
            .filter { p ->
                p.position == requiredPos &&
                    p.id !in selectedIds &&
                    (teamCounts[p.teamId] ?: 0) < 3 &&
                    p.price <= maxAllowedForThisSlot + 0.001
            }
            .sortedByDescending { p -> playerScore(p, isBench) }

        val chosen = candidates.firstOrNull { it.status == "a" }
            ?: candidates.firstOrNull()
            ?: allPlayers
                .filter { p ->
                    p.position == requiredPos &&
                        p.id !in selectedIds &&
                        (teamCounts[p.teamId] ?: 0) < 3
                }
                .minByOrNull { it.price }

        if (chosen != null) {
            resultIds[slotIdx] = chosen.id
            selectedIds.add(chosen.id)
            teamCounts[chosen.teamId] = (teamCounts[chosen.teamId] ?: 0) + 1
            currentCost += chosen.price
        }
    }

    // اختيار الكابتن ونائب الكابتن من أعلى لاعبين ميدانيين في الأساسيين
    val allStarters = resultIds
        .take(11)
        .mapNotNull { id -> id?.let { playersById[it] } }
    val outfieldStarters = allStarters.filter { it.position != 1 }.ifEmpty { allStarters }
    val startersRanked = outfieldStarters.sortedByDescending { playerScore(it, isBench = false) }

    val capId = startersRanked.getOrNull(0)?.id
    val viceId = startersRanked.getOrNull(1)?.id

    return AutoPickResult(
        slotPlayerIds = resultIds,
        captainId = capId,
        viceCaptainId = viceId
    )
}

data class SquadHealthAlert(
    val player: PlayerDto,
    val badge: String,
    val detail: String,
    val isSevere: Boolean
)

data class CaptainSuggestion(
    val player: PlayerDto,
    val score: Double,
    val fdr: Double
)

data class SquadCheckReport(
    val scoreOutOf10: Double,
    val avgStarterFdr: Double,
    val avgOwnership: Double,
    val differentialCount: Int,
    val alerts: List<SquadHealthAlert>,
    val topCaptains: List<CaptainSuggestion>
)

/**
 * يقيّم التشكيلة الحالية (متوسط FDR، تنبيهات الإصابات/الغيابات، الديفرنشال، وأفضل 3 خيارات للكابتن).
 */
fun evaluateDraftSquad(
    starterPlayers: List<PlayerDto>,
    benchPlayers: List<PlayerDto>,
    teamFdrMap: Map<Int, Double>
): SquadCheckReport {
    val allSquad = starterPlayers + benchPlayers
    val avgFdr = if (starterPlayers.isEmpty()) 3.0
    else starterPlayers.map { teamFdrMap[it.teamId] ?: 3.0 }.average()

    val starterOwnerships = starterPlayers.map { it.ownership.toDoubleOrNull() ?: 0.0 }
    val avgOwnership = if (starterOwnerships.isEmpty()) 0.0 else starterOwnerships.average()
    val differentialCount = starterOwnerships.count { it < 10.0 }

    val alerts = allSquad.mapNotNull { p ->
        when (p.status) {
            "a" -> null
            "d" -> SquadHealthAlert(
                player = p,
                badge = "50–75%",
                detail = p.news.ifBlank { "Doubtful" },
                isSevere = false
            )
            "i" -> SquadHealthAlert(
                player = p,
                badge = "INJ",
                detail = p.news.ifBlank { "Injured" },
                isSevere = true
            )
            "s" -> SquadHealthAlert(
                player = p,
                badge = "SUS",
                detail = p.news.ifBlank { "Suspended" },
                isSevere = true
            )
            else -> SquadHealthAlert(
                player = p,
                badge = "OUT",
                detail = p.news.ifBlank { "Unavailable" },
                isSevere = true
            )
        }
    }.sortedByDescending { it.isSevere }

    val topCaptains = starterPlayers
        .filter { it.position != 1 }
        .map { p ->
            val fdr = teamFdrMap[p.teamId] ?: 3.0
            val form = p.form.toDoubleOrNull() ?: 0.0
            val ppg = p.pointsPerGame.toDoubleOrNull() ?: 0.0
            val avail = when (p.status) {
                "a" -> 1.0
                "d" -> 0.55
                else -> 0.1
            }
            val score = ((6.0 - fdr) * 2.2 + form * 1.9 + ppg * 1.5 + p.totalPoints * 0.03) * avail
            CaptainSuggestion(player = p, score = score, fdr = fdr)
        }
        .sortedByDescending { it.score }
        .take(3)

    val avgForm = if (starterPlayers.isEmpty()) 0.0
    else starterPlayers.map { it.form.toDoubleOrNull() ?: 0.0 }.average()
    val starterAlertPenalty = starterPlayers.sumOf { p ->
        when (p.status) {
            "a" -> 0.0
            "d" -> 0.45
            else -> 1.15
        }
    }
    val fdrComponent = ((4.5 - avgFdr) * 1.8).coerceIn(0.0, 3.5)
    val formComponent = (avgForm * 0.7).coerceIn(0.0, 3.5)
    val baseScore = 3.6 + fdrComponent + formComponent - starterAlertPenalty
    val finalScore = baseScore.coerceIn(1.0, 10.0)

    return SquadCheckReport(
        scoreOutOf10 = finalScore,
        avgStarterFdr = avgFdr,
        avgOwnership = avgOwnership,
        differentialCount = differentialCount,
        alerts = alerts,
        topCaptains = topCaptains
    )
}

data class DraftVsRealComparison(
    val sharedCount: Int,
    val uniqueToDraftNames: List<String>,
    val draftPoints: Int?,
    val realPoints: Int?,
    val draftAvgFdr: Double,
    val realAvgFdr: Double,
    val isLivePointsMode: Boolean
)

/**
 * يقارن تشكيلة "ع النجيلة" بتشكيلة المستخدم الرسمية في FPL (فارق النقاط في الجولة الحالية أو الديفرنشال و FDR في القادمة).
 */
fun compareDraftWithRealTeam(
    draftSlotIds: List<Int?>,
    draftCaptainId: Int?,
    realTeam: RealTeamSlots,
    playersById: Map<Int, PlayerDto>,
    teamFdrMap: Map<Int, Double>,
    isLivePointsMode: Boolean
): DraftVsRealComparison? {
    val draftAllIds = draftSlotIds.filterNotNull()
    val realAllIds = realTeam.slotPlayerIds.filterNotNull()
    if (draftAllIds.isEmpty() || realAllIds.isEmpty()) return null

    val realSet = realAllIds.toSet()
    val sharedCount = draftAllIds.count { it in realSet }
    val uniqueToDraftNames = draftAllIds
        .filter { it !in realSet }
        .mapNotNull { playersById[it]?.name }
        .distinct()
        .take(4)

    val draftStarters = draftSlotIds.take(11).mapNotNull { it?.let { id -> playersById[id] } }
    val realStarters = realTeam.slotPlayerIds.take(11).mapNotNull { it?.let { id -> playersById[id] } }

    val draftAvgFdr = if (draftStarters.isEmpty()) 3.0
    else draftStarters.map { teamFdrMap[it.teamId] ?: 3.0 }.average()
    val realAvgFdr = if (realStarters.isEmpty()) 3.0
    else realStarters.map { teamFdrMap[it.teamId] ?: 3.0 }.average()

    val draftPts = if (isLivePointsMode) {
        draftStarters.sumOf { p -> if (p.id == draftCaptainId) p.gwPoints * 2 else p.gwPoints }
    } else null

    val realPts = if (isLivePointsMode) {
        realStarters.sumOf { p -> if (p.id == realTeam.captainId) p.gwPoints * 2 else p.gwPoints }
    } else null

    return DraftVsRealComparison(
        sharedCount = sharedCount,
        uniqueToDraftNames = uniqueToDraftNames,
        draftPoints = draftPts,
        realPoints = realPts,
        draftAvgFdr = draftAvgFdr,
        realAvgFdr = realAvgFdr,
        isLivePointsMode = isLivePointsMode
    )
}
