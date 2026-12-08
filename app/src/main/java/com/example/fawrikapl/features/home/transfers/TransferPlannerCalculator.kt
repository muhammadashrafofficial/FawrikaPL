// ==========================================
// File: TransferPlannerCalculator.kt
// منطق مخطط التحويلات (دوال نقية من غير UI أو شبكة)
// ==========================================

package com.example.fawrikapl.features.home.transfers

import com.example.fawrikapl.core.model.FixtureDto
import com.example.fawrikapl.core.model.PlayerDto

/** قواعد FPL (موثقة في صفحة القواعد الرسمية): كل تحويل زيادة عن المجاني بيخصم 4 نقاط، وأقصى مخزون تحويلات مجانية 5. */
const val TRANSFER_HIT_COST = 4
const val MAX_FREE_TRANSFERS = 5
const val MAX_PLAYERS_PER_CLUB = 3
const val TRANSFER_LOOKAHEAD_GWS = 4
const val TRANSFER_UPCOMING_FIXTURES_SHOWN = 4

/** لاعب بسعر بالـ0.1 مليون (زي now_cost). */
data class PlannedMove(val outId: Int, val inId: Int?)

/** تحليل اللاعب على الجولات الجاية: xPts متوسط لكل جولة + صعوبة أقرب المباريات. */
data class PlayerOutlook(
    val playerId: Int,
    val xPtsPerGw: Double,
    val upcomingDifficulties: List<Int>
)

data class TransferSummary(
    val completedMoves: Int,
    val bankBeforeTenths: Int,
    val bankAfterTenths: Int,
    val hitPoints: Int,
    val gainPerGw: Double,
    /** صافي النقاط المتوقعة على الجولات الجاية بعد خصم الـhit. */
    val netOverLookahead: Double,
    val overBudget: Boolean,
    val clubLimitBreached: Boolean
)

enum class CandidateSort { BEST_VALUE, FORM, FIXTURES, PRICE }

private fun PlayerDto.perFixture(): Double {
    val ppg = pointsPerGame.toDoubleOrNull() ?: 0.0
    val f = form.toDoubleOrNull() ?: 0.0
    return (ppg + f) / 2.0
}

/** اللاعب المصاب/الموقوف مش مرشح. d = مشكوك فيه (25%) بنسيبه. */
fun PlayerDto.isAvailableForPlanning(): Boolean = status !in setOf("i", "s", "u", "n")

fun buildOutlooks(
    players: List<PlayerDto>,
    fixtures: List<FixtureDto>,
    startGw: Int
): Map<Int, PlayerOutlook> {
    val endGw = startGw + TRANSFER_LOOKAHEAD_GWS - 1
    // team -> قائمة (gw, difficulty) مرتبة
    val byTeam = HashMap<Int, MutableList<Pair<Int, Int>>>()
    fixtures.forEach { fx ->
        val ev = fx.event ?: return@forEach
        if (ev < startGw || ev > endGw) return@forEach
        byTeam.getOrPut(fx.teamH) { mutableListOf() }.add(ev to fx.teamHDifficulty)
        byTeam.getOrPut(fx.teamA) { mutableListOf() }.add(ev to fx.teamADifficulty)
    }
    return players.associate { p ->
        val list = byTeam[p.teamId].orEmpty().sortedBy { it.first }
        val xPts = p.perFixture() * list.size / TRANSFER_LOOKAHEAD_GWS.toDouble()
        p.id to PlayerOutlook(
            playerId = p.id,
            xPtsPerGw = xPts,
            upcomingDifficulties = list.map { it.second }.take(TRANSFER_UPCOMING_FIXTURES_SHOWN)
        )
    }
}

/** اللاعيبة اللي ينفع تبدّل بيهم لاعب الخروج، حسب الميزانية والمركز وحد 3 من النادي. */
fun replacementCandidates(
    out: PlayerDto,
    allPlayers: List<PlayerDto>,
    squadIdsAfterOtherMoves: Set<Int>,
    bankTenths: Int,
    outlooks: Map<Int, PlayerOutlook>,
    sort: CandidateSort
): List<PlayerDto> {
    val budget = bankTenths + out.nowCost
    val squadPlayers = allPlayers.filter { it.id in squadIdsAfterOtherMoves && it.id != out.id }
    val teamCounts = squadPlayers.groupingBy { it.teamId }.eachCount()
    val filtered = allPlayers.filter { c ->
        c.position == out.position &&
                c.id !in squadIdsAfterOtherMoves &&
                c.id != out.id &&
                c.nowCost <= budget &&
                c.isAvailableForPlanning() &&
                (teamCounts[c.teamId] ?: 0) < MAX_PLAYERS_PER_CLUB
    }
    fun x(p: PlayerDto) = outlooks[p.id]?.xPtsPerGw ?: 0.0
    fun avgDiff(p: PlayerDto): Double {
        val d = outlooks[p.id]?.upcomingDifficulties.orEmpty()
        return if (d.isEmpty()) 6.0 else d.average() // مفيش ماتشات = أسوأ ترتيب
    }
    return when (sort) {
        CandidateSort.BEST_VALUE -> filtered.sortedByDescending { x(it) / (it.nowCost.coerceAtLeast(1) / 10.0) }
        CandidateSort.FORM -> filtered.sortedByDescending { it.form.toDoubleOrNull() ?: 0.0 }
        CandidateSort.FIXTURES -> filtered.sortedBy { avgDiff(it) }
        CandidateSort.PRICE -> filtered.sortedByDescending { it.nowCost }
    }.take(30)
}

fun summarize(
    moves: List<PlannedMove>,
    playersById: Map<Int, PlayerDto>,
    squadIds: Set<Int>,
    bankBeforeTenths: Int,
    freeTransfers: Int,
    outlooks: Map<Int, PlayerOutlook>
): TransferSummary {
    val done = moves.filter { m ->
        m.inId != null && playersById[m.outId] != null && playersById[m.inId] != null
    }
    var bank = bankBeforeTenths
    var gain = 0.0
    done.forEach { m ->
        val out = playersById[m.outId]
        val inn = playersById[m.inId]
        if (out != null && inn != null) {
            bank += out.nowCost - inn.nowCost
            gain += (outlooks[inn.id]?.xPtsPerGw ?: 0.0) - (outlooks[out.id]?.xPtsPerGw ?: 0.0)
        }
    }
    val hit = maxOf(0, done.size - freeTransfers) * TRANSFER_HIT_COST
    val newSquad = (squadIds - done.map { it.outId }.toSet()) + done.mapNotNull { it.inId }
    val clubBreach = newSquad
        .mapNotNull { playersById[it]?.teamId }
        .groupingBy { it }.eachCount()
        .any { it.value > MAX_PLAYERS_PER_CLUB }
    return TransferSummary(
        completedMoves = done.size,
        bankBeforeTenths = bankBeforeTenths,
        bankAfterTenths = bank,
        hitPoints = hit,
        gainPerGw = gain,
        netOverLookahead = gain * TRANSFER_LOOKAHEAD_GWS - hit,
        overBudget = bank < 0,
        clubLimitBreached = clubBreach
    )
}
