package com.example.fawrikapl.features.home.home_cards

import com.example.fawrikapl.core.model.MatchStatus
import com.example.fawrikapl.core.model.PickDto
import com.example.fawrikapl.core.model.PlayerDto
import com.example.fawrikapl.core.model.SquadDisplayMode

data class BuiltSquad(
    val goalkeepers: List<PlayerDto> = emptyList(),
    val defenders: List<PlayerDto> = emptyList(),
    val midfielders: List<PlayerDto> = emptyList(),
    val forwards: List<PlayerDto> = emptyList(),
    val bench: List<PlayerDto> = emptyList(),
    val captainId: Int? = null,
    val viceCaptainId: Int? = null,
    val captainMultiplier: Int = 2,
    val showGwPoints: Boolean = true,
    val autoSubInIds: Set<Int> = emptySet(),
    val autoSubOutIds: Set<Int> = emptySet()
)

fun buildSquadForMode(
    players: List<PlayerDto>,
    managerPicks: List<PickDto>,
    mode: SquadDisplayMode,
    teamStatuses: Map<Int, MatchStatus> = emptyMap(),
    activeChip: String? = null
): BuiltSquad {
    if (players.isEmpty()) return BuiltSquad()
    val playersById = players.associateBy { it.id }

    return when (mode) {
        SquadDisplayMode.MY_TEAM -> {
            if (managerPicks.isNotEmpty()) {
                val starterPicks = managerPicks.filter { it.position <= 11 }.sortedBy { it.position }
                val benchPicks = managerPicks.filter { it.position > 11 }.sortedBy { it.position }

                val rawStarters = starterPicks.mapNotNull { playersById[it.playerId] }
                val rawBench = benchPicks.mapNotNull { playersById[it.playerId] }

                val isBenchBoost = activeChip.equals("bboost", ignoreCase = true) ||
                        managerPicks.count { it.multiplier > 0 } > 11

                val rawCapPick = managerPicks.find { it.isCaptain }
                val rawCapId = rawCapPick?.playerId
                val rawViceId = managerPicks.find { it.isViceCaptain }?.playerId
                val capMult = if (rawCapPick != null && rawCapPick.multiplier >= 3) 3 else 2

                applyLiveAutoSubs(
                    initialStarters = rawStarters,
                    initialBench = rawBench,
                    captainId = rawCapId,
                    captainMultiplier = capMult,
                    isBenchBoost = isBenchBoost,
                    viceCaptainId = rawViceId,
                    teamStatuses = teamStatuses
                )
            } else {
                buildBestEleven(players, byGwPoints = true)
            }
        }

        SquadDisplayMode.TEAM_OF_THE_WEEK -> {
            buildBestEleven(players, byGwPoints = true)
        }

        SquadDisplayMode.DREAM_TEAM -> {
            buildBestEleven(players, byGwPoints = false)
        }
    }
}

/**
 * تطبيق قواعد الفانتازي الرسمية للتبديل التلقائي (Auto-Sub) وانتقال الكابتنة للنائب:
 * - يعتبر اللاعب غائباً عن الجولة إذا انتهت مباراة فريقه (MatchStatus.FINISHED) وحصل على 0 نقطة ولا توجد له إحصائيات.
 * - الحارس الأساسي الغائب يُستبدل بحارس الدكة فقط.
 * - لاعبو الميدان الغائبون يُستبدلون بترتيب الدكة (1، 2، 3) بشرط ألا يقل الدفاع عن 3، والوسط عن 2، والهجوم عن 1.
 */
fun applyLiveAutoSubs(
    initialStarters: List<PlayerDto>,
    initialBench: List<PlayerDto>,
    captainId: Int?,
    captainMultiplier: Int = 2,
    isBenchBoost: Boolean = false,
    viceCaptainId: Int?,
    teamStatuses: Map<Int, MatchStatus>
): BuiltSquad {


    fun didPlayerMissFinishedMatch(player: PlayerDto): Boolean {
        val status = teamStatuses[player.teamId]
        val isMatchFinished = status == MatchStatus.FINISHED
        // اللاعب يُعتبر غائباً فقط إذا انتهت مباراته ولعب 0 دقيقة
        return isMatchFinished && player.gwMinutes == 0
    }

    fun didBenchPlayerPlayOrStillCanPlay(player: PlayerDto): Boolean {
        val status = teamStatuses[player.teamId]
        // إذا انتهت مباراته ولعب 0 دقيقة، فهو لم يشارك ولا ينزل من الدكة
        if (status == MatchStatus.FINISHED && player.gwMinutes == 0) {
            return false
        }
        // ينزل من الدكة إذا شارك فعلاً (دقائق > 0) أو مباراته لم تنتهِ بعد (LIVE أو UPCOMING)
        return player.gwMinutes > 0 || status == MatchStatus.LIVE || status == MatchStatus.UPCOMING
    }

    // 1. انتقال شارة القيادة للنائب إذا لم يشارك الكابتن الأساسي (يسري حتى مع تفعيل Bench Boost)
    val captainPlayer = initialStarters.find { it.id == captainId }
    val vicePlayer = (initialStarters + initialBench).find { it.id == viceCaptainId }
    val effectiveCaptainId = if (
        captainPlayer != null &&
        didPlayerMissFinishedMatch(captainPlayer) &&
        vicePlayer != null &&
        !didPlayerMissFinishedMatch(vicePlayer)
    ) {
        viceCaptainId
    } else {
        captainId
    }

    // 2. إذا كان Bench Boost مفعّلاً، لا يتم إجراء أي تبديلات تلقائية
    if (isBenchBoost) {
        return BuiltSquad(
            goalkeepers = initialStarters.filter { it.position == 1 },
            defenders = initialStarters.filter { it.position == 2 },
            midfielders = initialStarters.filter { it.position == 3 },
            forwards = initialStarters.filter { it.position == 4 },
            bench = initialBench,
            captainId = effectiveCaptainId,
            viceCaptainId = viceCaptainId,
            captainMultiplier = captainMultiplier,
            showGwPoints = true,
            autoSubInIds = emptySet(),
            autoSubOutIds = emptySet()
        )
    }

    if (teamStatuses.isEmpty() || initialStarters.isEmpty() || initialBench.isEmpty()) {
        return BuiltSquad(
            goalkeepers = initialStarters.filter { it.position == 1 },
            defenders = initialStarters.filter { it.position == 2 },
            midfielders = initialStarters.filter { it.position == 3 },
            forwards = initialStarters.filter { it.position == 4 },
            bench = initialBench,
            captainId = captainId,
            viceCaptainId = viceCaptainId,
            captainMultiplier = captainMultiplier,
            showGwPoints = true
        )
    }

    val activeStarters = initialStarters.toMutableList()
    val activeBench = initialBench.toMutableList()
    val subInSet = mutableSetOf<Int>()
    val subOutSet = mutableSetOf<Int>()

    // 3. فحص الحارس الأساسي (Position == 1)
    val startingGkIndex = activeStarters.indexOfFirst { it.position == 1 }
    val benchGkIndex = activeBench.indexOfFirst { it.position == 1 }

    if (startingGkIndex != -1 && benchGkIndex != -1) {
        val startGk = activeStarters[startingGkIndex]
        val benchGk = activeBench[benchGkIndex]
        if (didPlayerMissFinishedMatch(startGk) && didBenchPlayerPlayOrStillCanPlay(benchGk)) {
            activeStarters[startingGkIndex] = benchGk
            activeBench[benchGkIndex] = startGk
            subInSet.add(benchGk.id)
            subOutSet.add(startGk.id)
        }
    }

    // 4. فحص لاعبي الميدان (Position 2, 3, 4) مع الحفاظ على صحة التشكيل (Formation Rules)
    fun isValidFormation(playersList: List<PlayerDto>): Boolean {
        val gkCount = playersList.count { it.position == 1 }
        val defCount = playersList.count { it.position == 2 }
        val midCount = playersList.count { it.position == 3 }
        val fwdCount = playersList.count { it.position == 4 }
        return gkCount == 1 && defCount in 3..5 && midCount in 2..5 && fwdCount in 1..3
    }

    val missingOutfieldStarters = activeStarters
        .filter { it.position != 1 && didPlayerMissFinishedMatch(it) }

    for (missingStarter in missingOutfieldStarters) {
        val starterIdx = activeStarters.indexOfFirst { it.id == missingStarter.id }
        if (starterIdx == -1) continue

        var replacementBenchIdx = -1
        for (bIdx in activeBench.indices) {
            val candidate = activeBench[bIdx]
            if (candidate.position == 1) continue
            if (candidate.id in subOutSet) continue
            if (!didBenchPlayerPlayOrStillCanPlay(candidate)) continue

            val testLineup = activeStarters.toMutableList().apply {
                this[starterIdx] = candidate
            }
            if (isValidFormation(testLineup)) {
                replacementBenchIdx = bIdx
                break
            }
        }

        if (replacementBenchIdx != -1) {
            val benchReplacement = activeBench[replacementBenchIdx]
            activeStarters[starterIdx] = benchReplacement
            activeBench[replacementBenchIdx] = missingStarter
            subInSet.add(benchReplacement.id)
            subOutSet.add(missingStarter.id)
        }
    }

    return BuiltSquad(
        goalkeepers = activeStarters.filter { it.position == 1 },
        defenders = activeStarters.filter { it.position == 2 },
        midfielders = activeStarters.filter { it.position == 3 },
        forwards = activeStarters.filter { it.position == 4 },
        bench = activeBench,
        captainId = effectiveCaptainId,
        viceCaptainId = viceCaptainId,
        captainMultiplier = captainMultiplier,
        showGwPoints = true,
        autoSubInIds = subInSet,
        autoSubOutIds = subOutSet
    )
}

private fun buildBestEleven(players: List<PlayerDto>, byGwPoints: Boolean): BuiltSquad {
    val sorted = if (byGwPoints) {
        players.sortedByDescending { it.gwPoints }
    } else {
        players.sortedByDescending { it.totalPoints }
    }

    val gk = sorted.filter { it.position == 1 }.take(1)
    val def = sorted.filter { it.position == 2 }.take(4)
    val mid = sorted.filter { it.position == 3 }.take(4)
    val fwd = sorted.filter { it.position == 4 }.take(2)
    val allStarters = gk + def + mid + fwd
    val topCap = allStarters.maxByOrNull { if (byGwPoints) it.gwPoints else it.totalPoints }?.id

    return BuiltSquad(
        goalkeepers = gk,
        defenders = def,
        midfielders = mid,
        forwards = fwd,
        bench = emptyList(),
        captainId = topCap,
        viceCaptainId = null,
        showGwPoints = byGwPoints
    )
}