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
    val showGwPoints: Boolean = false
)


private fun buildDreamTeam(players: List<PlayerDto>): SquadFormationData {
    val byTotal = players.sortedByDescending { it.totalPoints }
    return SquadFormationData(
        gkp = byTotal.filter { it.position == 1 }.take(1),
        def = byTotal.filter { it.position == 2 }.take(4),
        mid = byTotal.filter { it.position == 3 }.take(4),
        fwd = byTotal.filter { it.position == 4 }.take(2),
        showGwPoints = false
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

                SquadFormationData(
                    gkp = starterPlayers.filter { it.position == 1 },
                    def = starterPlayers.filter { it.position == 2 },
                    mid = starterPlayers.filter { it.position == 3 },
                    fwd = starterPlayers.filter { it.position == 4 },
                    bench = benchPlayers,
                    captainId = captainId,
                    showGwPoints = true
                )
            } else {
                buildDreamTeam(players)
            }
        }
        SquadDisplayMode.TEAM_OF_THE_WEEK -> {
            val byGw = players.sortedByDescending { it.gwPoints }
            SquadFormationData(
                gkp = byGw.filter { it.position == 1 }.take(1),
                def = byGw.filter { it.position == 2 }.take(4),
                mid = byGw.filter { it.position == 3 }.take(4),
                fwd = byGw.filter { it.position == 4 }.take(2),
                showGwPoints = true
            )
        }
        SquadDisplayMode.DREAM_TEAM -> buildDreamTeam(players)
    }
}
