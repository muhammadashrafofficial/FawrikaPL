// ==========================================
// File: ChipsPlannerCalculator.kt
// منطق مخطط الـchips (دوال نقية من غير UI أو شبكة)
// ==========================================

package com.example.fawrikapl.features.home.chips

import com.example.fawrikapl.core.model.ChipUsageRawDto
import com.example.fawrikapl.core.model.FixtureDto
import com.example.fawrikapl.core.model.PickDto
import com.example.fawrikapl.core.model.PlayerDto
import kotlin.math.roundToInt

/** قواعد FPL 2026/27: كل chip مرتين، مرة في كل نص من الموسم. النص الأول لحد الجولة 19 (شاملة). */
const val CHIPS_FIRST_HALF_LAST_GW = 19
const val CHIPS_LAST_GW = 38
const val CHIPS_HORIZON = 8

enum class ChipType(val apiName: String) {
    WILDCARD("wildcard"),
    FREE_HIT("freehit"),
    BENCH_BOOST("bboost"),
    TRIPLE_CAPTAIN("3xc")
}

fun chipHalf(gw: Int): Int = if (gw <= CHIPS_FIRST_HALF_LAST_GW) 1 else 2

enum class ReasonKind {
    DOUBLE_PLAYERS,
    BENCH_ALL_PLAY,
    BENCH_SOME_BLANK,
    BLANK_PLAYERS,
    CAPTAIN_PICK,
    HARD_RUN,
    USE_BEFORE_DEADLINE
}

data class ChipReason(
    val kind: ReasonKind,
    val a: Int = 0,
    val b: Int = 0,
    val text: String = ""
)

/** صورة جولة واحدة لفريقك (كل الأرقام للـ15 لاعب). */
data class GwSquadInfo(
    val gw: Int,
    val squadFixtures: Int,
    val playersBlank: Int,
    val playersDouble: Int,
    val benchPlaying: Int,
    val hardFixtures: Int,
    val benchEstPoints: Double,
    val captainEstExtra: Double,
    val captainName: String
) {
    val isBlankGw: Boolean get() = playersBlank >= BLANK_GW_THRESHOLD
    val isDoubleGw: Boolean get() = playersDouble >= DOUBLE_GW_THRESHOLD

    private companion object {
        const val BLANK_GW_THRESHOLD = 4
        const val DOUBLE_GW_THRESHOLD = 3
    }
}

data class GwChipScore(
    val gw: Int,
    val score: Int,
    val estPoints: Int,
    val reasons: List<ChipReason>
)

data class ChipsPlan(
    val startGw: Int,
    val horizon: List<GwSquadInfo>,
    val availableNow: Set<ChipType>,
    /** لكل chip: أحسن جولة في الأفق، أو null لو مفيش جولة مناسبة/متاحة. */
    val best: Map<ChipType, GwChipScore?>
) {
    val chipsLeftNow: Int get() = availableNow.size

    /** أحسن ترشيح بين كل الـchips المتاحة (للكارت في Home). */
    val bestOverall: Pair<ChipType, GwChipScore>?
        get() = best.entries
            .filter { it.key in availableNow && it.value != null }
            .map { it.key to it.value!! }
            .maxByOrNull { it.second.score }
            ?.takeIf { it.second.score >= MIN_SCORE_TO_RECOMMEND }
}

/** أقل درجة نعتبرها ترشيح مفيد. تحتها بنقول مفيش جولة مميزة. */
const val MIN_SCORE_TO_RECOMMEND = 25

/** الـchip متاح في النص ده لو مستخدمتوش في نفس النص. */
fun isChipAvailableInHalf(chip: ChipType, half: Int, history: List<ChipUsageRawDto>): Boolean =
    history.none { it.name == chip.apiName && chipHalf(it.event) == half }

fun buildChipsPlan(
    fixtures: List<FixtureDto>,
    picks: List<PickDto>,
    players: List<PlayerDto>,
    startGw: Int,
    history: List<ChipUsageRawDto>
): ChipsPlan {
    val playersById = players.associateBy { it.id }
    val squad = picks.mapNotNull { pick -> playersById[pick.playerId]?.let { pick to it } }
    val captainPickId = picks.firstOrNull { it.isCaptain }?.playerId?.takeIf { it in playersById }
    val lastGw = minOf(startGw + CHIPS_HORIZON - 1, CHIPS_LAST_GW)
    val gws = (startGw..lastGw).toList()

    // gw -> team -> (عدد المباريات, الصعوبات)
    val countByGwTeam = HashMap<Int, HashMap<Int, Int>>()
    val hardByGwTeam = HashMap<Int, HashMap<Int, Int>>()
    fixtures.forEach { fx ->
        val ev = fx.event ?: return@forEach
        if (ev !in gws) return@forEach
        val counts = countByGwTeam.getOrPut(ev) { HashMap() }
        val hards = hardByGwTeam.getOrPut(ev) { HashMap() }
        counts[fx.teamH] = (counts[fx.teamH] ?: 0) + 1
        counts[fx.teamA] = (counts[fx.teamA] ?: 0) + 1
        if (fx.teamHDifficulty >= 4) hards[fx.teamH] = (hards[fx.teamH] ?: 0) + 1
        if (fx.teamADifficulty >= 4) hards[fx.teamA] = (hards[fx.teamA] ?: 0) + 1
    }

    fun expectedPerFixture(p: PlayerDto): Double {
        val ppg = p.pointsPerGame.toDoubleOrNull() ?: 0.0
        val form = p.form.toDoubleOrNull() ?: 0.0
        return (ppg + form) / 2.0
    }

    // اللاعب المصاب/الموقوف بنعتبره غايب في أول جولة بس (مفيش بيانات أبعد من كده).
    fun isOut(p: PlayerDto, gw: Int): Boolean =
        gw == startGw && p.status in setOf("i", "s", "u", "n")

    val horizon = gws.map { gw ->
        val counts = countByGwTeam[gw].orEmpty()
        val hards = hardByGwTeam[gw].orEmpty()
        var squadFixtures = 0
        var blank = 0
        var double = 0
        var hard = 0
        val hardCountedTeams = mutableSetOf<Int>()
        var benchPlaying = 0
        var benchEst = 0.0
        var bestCaptainExtra = 0.0
        var bestCaptainName = ""
        squad.forEach { (pick, p) ->
            val n = if (isOut(p, gw)) 0 else (counts[p.teamId] ?: 0)
            squadFixtures += n
            if (n == 0) blank++
            if (n >= 2) double++
            if (n > 0 && hardCountedTeams.add(p.teamId)) hard += hards[p.teamId] ?: 0
            val perFixture = expectedPerFixture(p)
            val isBench = pick.pitchPosition >= 12
            if (isBench) {
                if (n > 0) benchPlaying++
                benchEst += n * perFixture
            } else {
                val extra = n * perFixture
                val isCandidate = captainPickId == null || p.id == captainPickId
                if (isCandidate && extra > bestCaptainExtra) {
                    bestCaptainExtra = extra
                    bestCaptainName = p.name
                }
            }
        }
        GwSquadInfo(
            gw = gw,
            squadFixtures = squadFixtures,
            playersBlank = blank,
            playersDouble = double,
            benchPlaying = benchPlaying,
            hardFixtures = hard,
            benchEstPoints = benchEst,
            captainEstExtra = bestCaptainExtra,
            captainName = bestCaptainName
        )
    }

    val currentHalf = chipHalf(startGw)
    val availableNow = ChipType.entries
        .filter { isChipAvailableInHalf(it, currentHalf, history) }
        .toSet()

    val gwsWithChipAlready = history.map { it.event }.toSet()

    val best = ChipType.entries.associateWith { chip ->
        horizon
            .filter { info ->
                info.gw !in gwsWithChipAlready &&
                        isChipAvailableInHalf(chip, chipHalf(info.gw), history)
            }
            .map { info -> scoreChip(chip, info) }
            .maxByOrNull { it.score }
            ?.takeIf { it.score >= MIN_SCORE_TO_RECOMMEND }
    }

    return ChipsPlan(startGw = startGw, horizon = horizon, availableNow = availableNow, best = best)
}

private fun cap100(value: Double): Int = value.coerceIn(0.0, 100.0).roundToInt()

fun scoreChip(chip: ChipType, info: GwSquadInfo): GwChipScore {
    val reasons = mutableListOf<ChipReason>()
    val score: Int
    val est: Int
    when (chip) {
        ChipType.BENCH_BOOST -> {
            est = info.benchEstPoints.roundToInt()
            // 16 نقطة متوقعة من الدكة = أعلى درجة تقريبية (دكة كاملة بدبل جيمويك)
            score = cap100(info.benchEstPoints / 16.0 * 100)
            if (info.playersDouble > 0) reasons += ChipReason(ReasonKind.DOUBLE_PLAYERS, info.playersDouble)
            if (info.benchPlaying == 4) reasons += ChipReason(ReasonKind.BENCH_ALL_PLAY)
            else reasons += ChipReason(ReasonKind.BENCH_SOME_BLANK, 4 - info.benchPlaying)
        }
        ChipType.TRIPLE_CAPTAIN -> {
            est = info.captainEstExtra.roundToInt()
            // 16 = كابتن بمتوسط 8 نقاط × مباراتين
            score = cap100(info.captainEstExtra / 16.0 * 100)
            if (info.captainName.isNotEmpty()) {
                reasons += ChipReason(ReasonKind.CAPTAIN_PICK, text = info.captainName, a = info.captainEstExtra.roundToInt())
            }
            if (info.playersDouble > 0) reasons += ChipReason(ReasonKind.DOUBLE_PLAYERS, info.playersDouble)
        }
        ChipType.FREE_HIT -> {
            est = 0
            // 7 لاعيبة من غير ماتش = أعلى درجة
            score = cap100(info.playersBlank / 7.0 * 100)
            if (info.playersBlank > 0) reasons += ChipReason(ReasonKind.BLANK_PLAYERS, info.playersBlank)
        }
        ChipType.WILDCARD -> {
            est = 0
            val stress = info.playersBlank * 1.5 + info.hardFixtures * 0.5
            score = cap100(stress / 10.0 * 100)
            if (info.playersBlank > 0) reasons += ChipReason(ReasonKind.BLANK_PLAYERS, info.playersBlank)
            if (info.hardFixtures > 0) reasons += ChipReason(ReasonKind.HARD_RUN, info.hardFixtures)
        }
    }
    if (chipHalf(info.gw) == 1) {
        val gwsLeft = CHIPS_FIRST_HALF_LAST_GW - info.gw + 1
        if (gwsLeft in 1..4) reasons += ChipReason(ReasonKind.USE_BEFORE_DEADLINE, gwsLeft)
    }
    return GwChipScore(gw = info.gw, score = score, estPoints = est, reasons = reasons)
}
