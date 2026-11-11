package com.example.fawrikapl.features.home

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
    val showGwPoints: Boolean = true
)

fun buildSquadForMode(
    players: List<PlayerDto>,
    managerPicks: List<PickDto>,
    mode: SquadDisplayMode
): BuiltSquad {
    if (players.isEmpty()) return BuiltSquad()
    val playersById = players.associateBy { it.id }

    return when (mode) {
        SquadDisplayMode.MY_TEAM -> {
            if (managerPicks.isNotEmpty()) {
                val starterPicks = managerPicks.filter { it.position <= 11 }.sortedBy { it.position }
                val benchPicks = managerPicks.filter { it.position > 11 }.sortedBy { it.position }

                val starters = starterPicks.mapNotNull { playersById[it.playerId] }
                val bench = benchPicks.mapNotNull { playersById[it.playerId] }

                val capId = managerPicks.find { it.isCaptain }?.playerId
                val viceId = managerPicks.find { it.isViceCaptain }?.playerId

                BuiltSquad(
                    goalkeepers = starters.filter { it.position == 1 },
                    defenders = starters.filter { it.position == 2 },
                    midfielders = starters.filter { it.position == 3 },
                    forwards = starters.filter { it.position == 4 },
                    bench = bench,
                    captainId = capId,
                    viceCaptainId = viceId,
                    showGwPoints = true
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