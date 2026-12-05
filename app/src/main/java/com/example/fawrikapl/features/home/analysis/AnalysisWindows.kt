package com.example.fawrikapl.features.home.analysis

/** Match-level input. Missing numeric data stays null, never silently becomes zero. */
data class AnalysisMatch(
    val fixtureId: Int,
    val gameweek: Int,
    val kickoffIso: String?,
    val minutes: Int?,
    val points: Int?,
    val goals: Int?,
    val assists: Int?,
    val expectedGoals: Double?,
    val expectedAssists: Double?,
    val expectedGoalsConceded: Double?
)

data class AnalysisFixture(
    val id: Int,
    val gameweek: Int?,
    val kickoffIso: String?,
    val homeTeam: Int,
    val awayTeam: Int,
    val homeDifficulty: Int?,
    val awayDifficulty: Int?,
    val finished: Boolean
)

data class AnalysisGameweek(val id: Int, val finished: Boolean, val deadlineMillis: Long?)

data class FixtureWindow(
    val gameweek: Int,
    val fixtures: List<AnalysisFixture>
)

data class HistoricalWindow(
    val gameweeks: List<Int>,
    val points: Int?,
    val minutes: Int?,
    val complete: Boolean
)

/** Small pure calculations, independent of Android, HTTP, saved team state and UI. */
object AnalysisWindows {
    fun completedGameweeks(events: List<AnalysisGameweek>, count: Int = 3): List<Int> =
        events.filter { it.finished }.map { it.id }.distinct().sortedDescending().take(count)

    fun upcomingGameweeks(
        events: List<AnalysisGameweek>,
        nowMillis: Long,
        count: Int = 3
    ): List<Int> =
        events.filter { !it.finished && (it.deadlineMillis ?: Long.MIN_VALUE) > nowMillis }
            .map { it.id }.distinct().sorted().take(count)

    /** Includes an empty row for a blank GW, and all fixtures for a double GW. */
    fun fixtureWindows(
        teamId: Int,
        gameweeks: List<Int>,
        fixtures: List<AnalysisFixture>
    ): List<FixtureWindow> = gameweeks.map { gw ->
        FixtureWindow(gw, fixtures.filter {
            it.gameweek == gw && (it.homeTeam == teamId || it.awayTeam == teamId)
        }.distinctBy { it.id }.sortedWith(compareBy<AnalysisFixture> { it.kickoffIso == null }
            .thenBy { it.kickoffIso }.thenBy { it.id }))
    }

    /** Call only with a successful history fetch. A failed history is unknown, not a blank GW. */
    fun summarize(
        gameweeks: List<Int>,
        history: List<AnalysisMatch>?,
        historyComplete: Boolean
    ): HistoricalWindow {
        if (history == null || !historyComplete || gameweeks.isEmpty()) {
            return HistoricalWindow(gameweeks, null, null, false)
        }
        val matches = history.filter { it.gameweek in gameweeks }.distinctBy { it.fixtureId }
        if (matches.isEmpty()) {
            return HistoricalWindow(gameweeks, null, null, false)
        }
        val hasPoints = matches.all { it.points != null }
        val hasMinutes = matches.all { it.minutes != null }
        return HistoricalWindow(
            gameweeks,
            if (hasPoints) matches.sumOf { it.points!! } else null,
            if (hasMinutes) matches.sumOf { it.minutes!! } else null,
            hasPoints && hasMinutes
        )
    }

    fun <T> tiedExtremes(
        items: List<T>,
        score: (T) -> Int?
    ): Pair<List<T>, List<T>> {
        val known = items.mapNotNull { item -> score(item)?.let { item to it } }
        if (known.isEmpty()) return emptyList<T>() to emptyList()
        val highest = known.maxOf { it.second }
        val lowest = known.minOf { it.second }
        return known.filter { it.second == highest }.map { it.first } to
                known.filter { it.second == lowest }.map { it.first }
    }
}
