package com.example.fawrikapl.features.home

import com.example.fawrikapl.core.model.PickDto
import com.example.fawrikapl.core.model.PlayerDto
import com.example.fawrikapl.core.model.SquadDisplayMode

data class SquadFormationData(
    val gkp: List<PlayerDto>,
    val def: List<PlayerDto>,
    val mid: List<PlayerDto>,
    val fwd: List<PlayerDto>,
    val bench: List<PlayerDto> = emptyList(),
    val captainId: Int? = null,
    val viceCaptainId: Int? = null,
    val showGwPoints: Boolean = false
)

private fun buildOptimalLineup(
    players: List<PlayerDto>,
    selector: (PlayerDto) -> Int,
    showGwPoints: Boolean
): SquadFormationData {
    val byPosition = players
        .sortedByDescending(selector)
        .groupBy { it.position }

    val gkp = byPosition[1]?.take(1).orEmpty()
    val def = byPosition[2]?.take(4).orEmpty()
    val mid = byPosition[3]?.take(4).orEmpty()
    val fwd = byPosition[4]?.take(2).orEmpty()

    val starters = gkp + def + mid + fwd
    val captainId = starters.maxByOrNull(selector)?.id
    val viceCaptainId = starters.filter { it.id != captainId }.maxByOrNull(selector)?.id

    return SquadFormationData(
        gkp = gkp,
        def = def,
        mid = mid,
        fwd = fwd,
        captainId = captainId,
        viceCaptainId = viceCaptainId,
        showGwPoints = showGwPoints
    )
}

fun buildSquadForMode(
    players: List<PlayerDto>,
    managerPicks: List<PickDto>,
    mode: SquadDisplayMode
): SquadFormationData {
    if (players.isEmpty()) {
        return SquadFormationData(emptyList(), emptyList(), emptyList(), emptyList())
    }
    val playersById = players.associateBy { it.id }

    return when (mode) {
        SquadDisplayMode.MY_TEAM -> {
            if (managerPicks.isNotEmpty()) {
                val starters = managerPicks.filter { it.pitchPosition <= 11 }
                val benchPicks = managerPicks.filter { it.pitchPosition > 11 }.sortedBy { it.pitchPosition }
                val starterPlayers = starters.mapNotNull { playersById[it.playerId] }
                val benchPlayers = benchPicks.mapNotNull { playersById[it.playerId] }
                val captainId = managerPicks.find { it.isCaptain }?.playerId
                val viceCaptainId = managerPicks.find { it.isViceCaptain }?.playerId

                SquadFormationData(
                    gkp = starterPlayers.filter { it.position == 1 },
                    def = starterPlayers.filter { it.position == 2 },
                    mid = starterPlayers.filter { it.position == 3 },
                    fwd = starterPlayers.filter { it.position == 4 },
                    bench = benchPlayers,
                    captainId = captainId,
                    viceCaptainId = viceCaptainId,
                    showGwPoints = true
                )
            } else {
                buildOptimalLineup(players, { it.totalPoints }, false)
            }
        }
        SquadDisplayMode.TEAM_OF_THE_WEEK -> {
            buildOptimalLineup(players, { it.gwPoints }, true)
        }
        SquadDisplayMode.DREAM_TEAM -> {
            buildOptimalLineup(players, { it.totalPoints }, false)
        }
    }
}