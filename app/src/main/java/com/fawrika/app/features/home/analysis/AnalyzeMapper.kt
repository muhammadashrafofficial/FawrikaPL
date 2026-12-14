package com.fawrika.app.features.home.analysis

import kotlin.math.roundToInt

object AnalyzeMapper {

    fun toUiState(managerId: Int, bundle: RawAnalysisBundle): AnalyzeUiState {
        val alertItems = mutableListOf<Pair<Int, SquadAlert>>()

        bundle.squadPlayers.forEach { sp ->
            val player = sp.player
            val isStarting = sp.pick.pitchPosition in 1..11

            if (player.status != "a") {
                val isDanger = player.status in setOf("i", "s", "u")
                val badge = when (player.status) {
                    "s" -> "SUSP"
                    "d" -> "DOUBT"
                    else -> "OUT"
                }
                val defaultNote = when (player.status) {
                    "s" -> "Suspended"
                    "d" -> "Fitness doubt"
                    else -> "Unavailable"
                }
                val weight = when {
                    isDanger && isStarting -> 15
                    isDanger -> 8
                    isStarting -> 8
                    else -> 4
                }
                alertItems += weight to SquadAlert(
                    title = "${player.name} (${sp.teamShortName})",
                    subtitle = player.news.ifBlank { defaultNote },
                    badge = badge,
                    severity = if (isDanger) AlertSeverity.DANGER else AlertSeverity.WARNING,
                    playerId = player.id
                )
            }

            val firstBlank = sp.nextThreeFixtures.firstOrNull { it.opponents.isEmpty() }
            if (firstBlank != null) {
                val weight = if (isStarting) 6 else 3
                alertItems += weight to SquadAlert(
                    title = "${player.name} (${sp.teamShortName})",
                    subtitle = "Blank fixture in GW${firstBlank.gameweek}",
                    badge = "BGW${firstBlank.gameweek}",
                    severity = AlertSeverity.WARNING,
                    playerId = player.id
                )
            }
        }

        val sortedAlerts = alertItems
            .sortedWith(
                compareByDescending<Pair<Int, SquadAlert>> { it.second.severity }
                    .thenByDescending { it.first }
            )
            .map { it.second }

        val healthScore = (100 - alertItems.sumOf { it.first }).coerceIn(0, 100)
        val healthLabel = when {
            healthScore >= 85 -> "Optimal"
            healthScore >= 70 -> "Good"
            healthScore >= 50 -> "Needs Attention"
            else -> "Critical"
        }

        val clubExposure = bundle.squadPlayers
            .groupBy { it.teamShortName }
            .map { (club, list) ->
                ClubExposure(clubShortName = club, count = list.size, maxLimit = 3)
            }
            .sortedWith(compareByDescending<ClubExposure> { it.count }.thenBy { it.clubShortName })
            .take(5)

        var prevRank: Int? = null
        val rankHistory = bundle.rankHistory.map { item ->
            val prev = prevRank
            val delta = if (prev != null && prev > 0 && item.overallRank > 0) {
                prev - item.overallRank
            } else 0
            if (item.overallRank > 0) prevRank = item.overallRank

            val chipBadge = when (bundle.usedChips[item.event]) {
                "wildcard" -> "WC"
                "3xc" -> "TC"
                "bboost" -> "BB"
                "freehit" -> "FH"
                else -> null
            }

            val note = when {
                item.eventTransfersCost > 0 -> "${item.eventTransfers} FT (-${item.eventTransfersCost} pts)"
                item.eventTransfers > 0 -> "${item.eventTransfers} Transfer${if (item.eventTransfers > 1) "s" else ""}"
                else -> "0 FT • Bench ${item.pointsOnBench}"
            }

            GwRankPoint(
                gw = item.event,
                overallRank = item.overallRank,
                gwPoints = item.points,
                rankDelta = delta,
                chipUsed = chipBadge,
                subNote = note
            )
        }

        val peakRank = rankHistory
            .mapNotNull { it.overallRank.takeIf { r -> r > 0 } }
            .minOrNull()
            ?: bundle.overallRank

        // في FPL API حقل value يشمل قيمة التشكيلة + البنك معاً
        val teamValue = ((bundle.squadValueMillion * 10).roundToInt()) / 10.0
        val inBank = ((bundle.bankMillion * 10).roundToInt()) / 10.0
        val sellValue = (((teamValue - inBank).coerceAtLeast(0.0) * 10).roundToInt()) / 10.0

        val mvp = bundle.squadPlayers
            .filter { it.pick.pitchPosition in 1..11 || it.pick.multiplier > 0 }
            .maxByOrNull { it.liveRawPoints }
            ?: bundle.squadPlayers.maxByOrNull { it.liveRawPoints }

        val mvpNote = mvp?.let {
            buildString {
                append("${it.teamShortName} • ${it.player.positionName}")
                if (it.pick.isCaptain) append(" • Captain")
            }
        }.orEmpty()

        val optimalCapPts = maxOf(bundle.captainPoints, bundle.starPlayerPoints * 2)

        return AnalyzeUiState(
            teamName = bundle.teamName,
            managerId = managerId,
            currentGw = bundle.gameweek,
            gwPoints = bundle.gwPoints,
            overallRank = bundle.overallRank,
            rankDelta = bundle.rankDelta,
            peakRank = peakRank,
            healthScore = healthScore,
            healthLabel = healthLabel,
            teamValue = teamValue,
            sellValue = sellValue,
            inBank = inBank,
            alerts = sortedAlerts,
            clubExposure = clubExposure,
            rankHistory = rankHistory,
            captainPointsTotal = bundle.captainPoints,
            optimalCaptainPointsTotal = optimalCapPts,
            mvpName = mvp?.player?.name ?: bundle.starPlayerName,
            mvpPoints = mvp?.liveRawPoints ?: bundle.starPlayerPoints,
            mvpNote = mvpNote,
            captainName = bundle.captainName,
            captainGwPoints = bundle.captainPoints,
            benchPoints = bundle.benchPoints
        )
    }
}