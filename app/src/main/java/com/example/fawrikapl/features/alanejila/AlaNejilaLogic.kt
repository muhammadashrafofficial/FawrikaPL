// ==========================================
// features/alanejila/AlaNejilaLogic.kt
// ==========================================
// دوال نقية لشاشة "على نجيلة" (بدون Android). الشاشة بتستخدمها، والاختبارات في tests/LogicTests.kt.

package com.example.fawrikapl.features.alanejila

import com.example.fawrikapl.core.model.PickDto
import com.example.fawrikapl.core.model.PlayerDto

// خصم الترانسفر الزيادة (نقطة لكل ترانسفر فوق المجاني)
const val DRAFT_HIT_COST = 4

// الشاشة مش عارفة عدد الترانسفرات المجانية المتبقية، فبنفترض ترانسفر مجاني واحد
const val ASSUMED_FREE_TRANSFERS = 1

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
): Int? {
    return if (captainId != null && captainDnp && viceId != null && viceInXi && !viceDnp) viceId else captainId
}

// عدد اللاعبين اللي دخلوا المسودة وماكانوش في التشكيلة الحقيقية
fun countTransfersIn(draftIds: List<Int?>, realIds: List<Int?>): Int {
    val real = realIds.filterNotNull().toSet()
    return draftIds.filterNotNull().count { it !in real }
}

// نقط الخصم المتوقعة للترانسفرات الزيادة
fun transferHitPoints(transfersIn: Int, freeTransfers: Int = ASSUMED_FREE_TRANSFERS): Int {
    return (transfersIn - freeTransfers).coerceAtLeast(0) * DRAFT_HIT_COST
}
