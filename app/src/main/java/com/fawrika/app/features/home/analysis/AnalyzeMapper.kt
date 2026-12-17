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
        var greenArrows = 0
        var redArrows = 0
        val rankHistory = bundle.rankHistory.map { item ->
            val prev = prevRank
            val delta = if (prev != null && prev > 0 && item.overallRank > 0) {
                prev - item.overallRank
            } else 0
            if (prev != null && prev > 0 && item.overallRank > 0) {
                if (delta >= 0) greenArrows++ else redArrows++
            }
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

        val decisionAudit = buildDecisionAudit(bundle)

        val optimalCapPts = decisionAudit.optimalCaptainPointsTotal.takeIf { it > 0 }
            ?: maxOf(bundle.captainPoints, bundle.starPlayerPoints * 2)
        val capPtsTotal = decisionAudit.captainPointsTotal.takeIf { decisionAudit.captainAudits.isNotEmpty() }
            ?: bundle.captainPoints

        return AnalyzeUiState(
            teamName = bundle.teamName,
            managerId = managerId,
            currentGw = bundle.gameweek,
            gwPoints = bundle.gwPoints,
            totalPoints = bundle.totalPoints,
            overallRank = bundle.overallRank,
            rankDelta = bundle.rankDelta,
            peakRank = peakRank,
            greenArrowsCount = greenArrows,
            redArrowsCount = redArrows,
            healthScore = healthScore,
            healthLabel = healthLabel,
            teamValue = teamValue,
            sellValue = sellValue,
            inBank = inBank,
            alerts = sortedAlerts,
            clubExposure = clubExposure,
            rankHistory = rankHistory,
            captainPointsTotal = capPtsTotal,
            optimalCaptainPointsTotal = optimalCapPts,
            mvpName = mvp?.player?.name ?: bundle.starPlayerName,
            mvpPoints = mvp?.liveRawPoints ?: bundle.starPlayerPoints,
            mvpNote = mvpNote,
            captainName = bundle.captainName,
            captainGwPoints = bundle.captainPoints,
            benchPoints = bundle.benchPoints,
            decisionAudit = decisionAudit
        )
    }

    private fun buildDecisionAudit(bundle: RawAnalysisBundle): DecisionAuditUi {
        // 1. Captaincy Efficiency across analyzed recent GWs
        val captainAudits = bundle.historicalPicksByGw.entries
            .sortedBy { it.key }
            .mapNotNull { (gw, picksResp) ->
                val picks = picksResp.picks.orEmpty()
                if (picks.isEmpty()) return@mapNotNull null
                val livePts = bundle.historicalLiveByGw[gw].orEmpty()

                val capPick = picks.firstOrNull { it.multiplier >= 2 }
                    ?: picks.firstOrNull { it.isCaptain }
                    ?: return@mapNotNull null

                val isTc = picksResp.activeChip == "3xc" || capPick.multiplier == 3
                val capMult = if (isTc) 3 else 2

                val capRaw = livePts[capPick.playerId]
                    ?: if (gw == bundle.gameweek) bundle.playersById[capPick.playerId]?.gwPoints ?: 0 else 0
                val actualCapPts = capRaw * capPick.multiplier.coerceAtLeast(1)

                val starters = picks.filter { it.pitchPosition in 1..11 || it.multiplier > 0 }
                    .ifEmpty { picks }
                val bestPick = starters.maxByOrNull { p ->
                    livePts[p.playerId]
                        ?: if (gw == bundle.gameweek) bundle.playersById[p.playerId]?.gwPoints ?: 0 else 0
                } ?: capPick

                val bestRaw = livePts[bestPick.playerId]
                    ?: if (gw == bundle.gameweek) bundle.playersById[bestPick.playerId]?.gwPoints ?: 0 else 0
                val optimalPts = maxOf(actualCapPts, bestRaw * capMult)
                val missed = (optimalPts - actualCapPts).coerceAtLeast(0)

                val capName = bundle.playersById[capPick.playerId]?.name ?: "#${capPick.playerId}"
                val optName = bundle.playersById[bestPick.playerId]?.name ?: "#${bestPick.playerId}"

                CaptainGwAudit(
                    gw = gw,
                    captainId = capPick.playerId,
                    captainName = capName,
                    captainPoints = actualCapPts,
                    optimalPlayerId = bestPick.playerId,
                    optimalPlayerName = optName,
                    optimalPoints = optimalPts,
                    missedPoints = missed,
                    wasOptimal = missed == 0 && optimalPts > 0,
                    wasTripleCaptain = isTc
                )
            }

        val capPtsTotal = captainAudits.sumOf { it.captainPoints }
        val optCapPtsTotal = captainAudits.sumOf { it.optimalPoints }
        val missedCapPts = captainAudits.sumOf { it.missedPoints }
        val optimalCapHits = captainAudits.count { it.wasOptimal }
        val bestCaptainHit = captainAudits.maxByOrNull { it.captainPoints }
        val worstCaptainMiss = captainAudits.filter { it.missedPoints > 0 }.maxByOrNull { it.missedPoints }

        // 2. Full-Season Bench Regret
        val benchPointsAll = bundle.rankHistory.map { ev ->
            BenchGwPoint(
                gw = ev.event,
                points = ev.pointsOnBench,
                usedBenchBoost = bundle.usedChips[ev.event] == "bboost"
            )
        }
        val nonBbBench = benchPointsAll.filterNot { it.usedBenchBoost }
        val totalBenchLost = nonBbBench.sumOf { it.points }
        val avgBenchLost = if (nonBbBench.isNotEmpty()) {
            ((totalBenchLost.toDouble() / nonBbBench.size) * 10.0).roundToInt() / 10.0
        } else 0.0
        val worstBenchGw = nonBbBench.maxByOrNull { it.points }?.takeIf { it.points > 0 }
        val bbItem = benchPointsAll.firstOrNull { it.usedBenchBoost }
        val recentBenchGws = benchPointsAll.takeLast(8)

        // 3. Transfer ROI (3-GW horizon inside fetched live window)
        val totalSeasonTransfers = bundle.rankHistory.sumOf { it.eventTransfers }
        val totalSeasonHits = bundle.rankHistory.sumOf { it.eventTransfersCost }

        val evaluatedGwsSet = bundle.historicalLiveByGw.keys
        val auditedTransfers = bundle.transfers
            .filter { it.event in evaluatedGwsSet }
            .sortedByDescending { it.event }
            .map { tr ->
                val evalGws = (tr.event..(tr.event + 2)).filter { it in evaluatedGwsSet }
                val ptsIn = evalGws.sumOf { gw -> bundle.historicalLiveByGw[gw]?.get(tr.elementIn) ?: 0 }
                val ptsOut = evalGws.sumOf { gw -> bundle.historicalLiveByGw[gw]?.get(tr.elementOut) ?: 0 }
                val pIn = bundle.playersById[tr.elementIn]
                val pOut = bundle.playersById[tr.elementOut]

                TransferAuditItem(
                    gw = tr.event,
                    playerInId = tr.elementIn,
                    playerInName = pIn?.name ?: "#${tr.elementIn}",
                    playerInTeam = pIn?.let { bundle.teamsById[it.teamId]?.shortName } ?: "",
                    playerOutId = tr.elementOut,
                    playerOutName = pOut?.name ?: "#${tr.elementOut}",
                    playerOutTeam = pOut?.let { bundle.teamsById[it.teamId]?.shortName } ?: "",
                    pointsIn = ptsIn,
                    pointsOut = ptsOut,
                    netDiff = ptsIn - ptsOut,
                    gwsEvaluated = evalGws.size.coerceAtLeast(1)
                )
            }

        val grossTransferRoi = auditedTransfers.sumOf { it.netDiff }
        val evaluatedTransferGws = auditedTransfers.map { it.gw }.toSet()
        val hitsInEvaluatedWindow = bundle.rankHistory
            .filter { it.event in evaluatedTransferGws }
            .sumOf { it.eventTransfersCost }
        val netTransferRoi = grossTransferRoi - hitsInEvaluatedWindow
        val bestTransfer = auditedTransfers.filter { it.netDiff > 0 }.maxByOrNull { it.netDiff }
        val worstTransfer = auditedTransfers.filter { it.netDiff < 0 }.minByOrNull { it.netDiff }

        // 4. Overall Decision Grade & Score
        val capEffScore = if (optCapPtsTotal > 0) {
            (capPtsTotal.toDouble() / optCapPtsTotal.toDouble()).coerceIn(0.0, 1.0) * 100.0
        } else 70.0
        val benchDisciplineScore = if (nonBbBench.isNotEmpty()) {
            ((14.0 - avgBenchLost).coerceIn(0.0, 14.0) / 14.0) * 100.0
        } else 75.0
        val transferScore = if (auditedTransfers.isNotEmpty()) {
            (55.0 + netTransferRoi * 2.5).coerceIn(0.0, 100.0)
        } else 70.0

        val overallScore = (capEffScore * 0.45 + benchDisciplineScore * 0.30 + transferScore * 0.25)
            .roundToInt()
            .coerceIn(0, 100)

        val overallGrade = when {
            overallScore >= 88 -> "A+"
            overallScore >= 80 -> "A"
            overallScore >= 72 -> "B+"
            overallScore >= 62 -> "B"
            overallScore >= 50 -> "C"
            else -> "D"
        }

        return DecisionAuditUi(
            overallScore = overallScore,
            overallGrade = overallGrade,
            analyzedGwsCount = captainAudits.size,
            captainPointsTotal = capPtsTotal,
            optimalCaptainPointsTotal = optCapPtsTotal,
            missedCaptainPoints = missedCapPts,
            optimalCaptainHits = optimalCapHits,
            captainAudits = captainAudits.reversed(),
            bestCaptainHit = bestCaptainHit,
            worstCaptainMiss = worstCaptainMiss,
            totalBenchPoints = totalBenchLost,
            avgBenchPoints = avgBenchLost,
            worstBenchGw = worstBenchGw,
            recentBenchGws = recentBenchGws,
            benchBoostGw = bbItem?.gw,
            benchBoostPoints = bbItem?.points ?: 0,
            totalSeasonTransfers = totalSeasonTransfers,
            totalSeasonHits = totalSeasonHits,
            evaluatedTransfersCount = auditedTransfers.size,
            grossTransferRoi = grossTransferRoi,
            hitsInEvaluatedWindow = hitsInEvaluatedWindow,
            netTransferRoi = netTransferRoi,
            bestTransfer = bestTransfer,
            worstTransfer = worstTransfer,
            recentTransfers = auditedTransfers.take(8)
        )
    }
}
