package com.example.fawrikapl.features.home.analysis


import kotlin.math.roundToInt

object AnalyzeMapper {

    fun toUiState(managerId: Int, bundle: RawAnalysisBundle): AnalyzeUiState {
        // 1. بناء التنبيهات (الإصابات، الإيقافات، وجولات البلانك القادمة)
        val alertItems = mutableListOf<Pair<Int, SquadAlert>>() // Pair(penaltyWeight, alert)

        bundle.squadPlayers.forEach { sp ->
            val player = sp.player
            val isStarting = sp.pick.pitchPosition in 1..11

            // تنبيهات الحالة الطبية / الإيقاف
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

            // تنبيهات البلانك في الجولات الـ 3 القادمة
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

        val totalPenalty = alertItems.sumOf { it.first }
        val healthScore = (100 - totalPenalty).coerceIn(0, 100)
        val healthLabel = when {
            healthScore >= 85 -> "Optimal"
            healthScore >= 70 -> "Good"
            healthScore >= 50 -> "Needs Attention"
            else -> "Critical"
        }

        // 2. تكدس الأندية (Club Exposure)
        val clubExposure = bundle.squadPlayers
            .groupBy { it.teamShortName }
            .map { (club, list) ->
                ClubExposure(
                    clubShortName = club,
                    count = list.size,
                    maxLimit = 3
                )
            }
            .sortedWith(compareByDescending<ClubExposure> { it.count }.thenBy { it.clubShortName })
            .take(5)

        // 3. سجل الترتيب العام عبر الجولات (Rank History)
        var prevRank: Int? = null
        val rankHistory = bundle.rankHistory.map { item ->
            val delta = if (prevRank != null && prevRank!! > 0 && item.overallRank > 0) {
                prevRank!! - item.overallRank
            } else {
                0
            }
            if (item.overallRank > 0) {
                prevRank = item.overallRank
            }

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

        // 4. المالية (قيمة الفريق والبيع والبنك)
        val sellValue = ((bundle.squadValueMillion * 10).roundToInt()) / 10.0
        val inBank = ((bundle.bankMillion * 10).roundToInt()) / 10.0
        val teamValue = (((sellValue + inBank) * 10).roundToInt()) / 10.0

        // 5. نجم الجولة والكابتن للبوستر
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