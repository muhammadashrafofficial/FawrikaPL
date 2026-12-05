package com.example.fawrikapl.features.home.analysis

import kotlin.math.roundToInt

data class PerformanceSummary(
    val player: AnalysisPlayer,
    val lastFive: List<AnalysisMatch>,
    val lastThree: HistoricalWindow,
    val nextThree: List<FixtureWindow>,
    val recentMinutes: Int?,
    val recentPoints: Int?,
    val recentXg: Double?,
    val recentXa: Double?,
    val sampleSize: Int,
    val rankingIndex: Int?,
    val historyStale: Boolean
)

/** Transparent heuristic, not a fitted expected-points model or a transfer execution rule. */
object TeamAnalysisCalculator {
    fun summarize(
        player: AnalysisPlayer,
        history: AnalysisHistory?,
        completedGws: List<Int>,
        upcomingGws: List<Int>,
        fixtures: List<AnalysisFixture>
    ): PerformanceSummary {
        val byId = fixtures.associateBy { it.id }
        val finishedRows = history?.matches?.filter { row ->
            byId[row.fixtureId]?.finished == true || row.gameweek in completedGws
        }.orEmpty().distinctBy { it.fixtureId }
        val recent = finishedRows.sortedWith(compareByDescending<AnalysisMatch> { it.kickoffIso }
            .thenByDescending { it.fixtureId }).take(5)
        val next = AnalysisWindows.fixtureWindows(player.teamId, upcomingGws, fixtures)
        val known = history != null

        val mins =
            if (known && recent.isNotEmpty() && recent.all { it.minutes != null }) recent.sumOf { it.minutes!! } else null
        val pts =
            if (known && recent.isNotEmpty() && recent.all { it.points != null }) recent.sumOf { it.points!! } else null
        val xg =
            if (known && recent.isNotEmpty() && recent.all { it.expectedGoals != null }) recent.sumOf { it.expectedGoals!! } else null
        val xa =
            if (known && recent.isNotEmpty() && recent.all { it.expectedAssists != null }) recent.sumOf { it.expectedAssists!! } else null

        val enough = recent.size >= 3 && mins != null && mins >= 180 && pts != null &&
                player.form?.toDoubleOrNull() != null && history?.stale != true
        val index = if (enough && next.size == 3) {
            // Points compare within a position. Minutes explicitly penalize rotation/absence.
            val pointsComponent = ((pts!!.toDouble() / recent.size) / 8.0).coerceIn(0.0, 1.0)
            val minutesComponent = (mins!!.toDouble() / (90.0 * recent.size)).coerceIn(0.0, 1.0)
            val totalFixtures = next.sumOf { it.fixtures.size }
            val difficulties = next.flatMap { it.fixtures }.mapNotNull { f ->
                (if (f.homeTeam == player.teamId) f.homeDifficulty else f.awayDifficulty)?.takeIf { it in 1..5 }
            }
            if (difficulties.size != totalFixtures) null else {
                val ease = if (difficulties.isEmpty()) 0.0 else (6.0 - difficulties.average()) / 5.0
                val volume = (totalFixtures / 3.0).coerceIn(0.0, 1.5)
                val fixtureComponent = (ease * volume).coerceIn(0.0, 1.0)
                val formComponent =
                    ((player.form?.toDoubleOrNull() ?: 0.0) / 8.0).coerceIn(0.0, 1.0)
                val per90 = if (mins > 0) 90.0 / mins else 0.0
                val performanceComponent = if (player.position <= 2) {
                    val conceded = if (recent.all { it.expectedGoalsConceded != null }) {
                        recent.sumOf { it.expectedGoalsConceded!! } * per90
                    } else null
                    conceded?.let { (1.0 - it / 3.0).coerceIn(0.0, 1.0) }
                } else if (xg != null && xa != null) {
                    (((xg + xa) * per90) / 1.0).coerceIn(0.0, 1.0)
                } else null
                if (performanceComponent == null) null else {
                    (100 * (0.30 * pointsComponent + 0.25 * minutesComponent +
                            0.25 * fixtureComponent + 0.10 * formComponent +
                            0.10 * performanceComponent)).roundToInt()
                }
            }
        } else null
        return PerformanceSummary(
            player, recent,
            AnalysisWindows.summarize(completedGws, history?.matches, history != null),
            next, mins, pts, xg, xa, recent.size, index, history?.stale == true
        )
    }

    fun eligibleAlternatives(
        outgoing: AnalysisPlayer,
        all: List<AnalysisPlayer>,
        squadIds: Set<Int>,
        squadTeamIds: List<Int>,
        maxCost: Int? = null
    ): List<AnalysisPlayer> = all.filter { p ->
        p.id !in squadIds && p.position == outgoing.position && p.status == "a" &&
                (p.nextChance == null || p.nextChance >= 75) && p.cost != null &&
                (maxCost == null || p.cost <= maxCost) &&
                (squadTeamIds.count { it == p.teamId } - if (outgoing.teamId == p.teamId) 1 else 0) < 3
    }
}
