// ==========================================
// File: Models.kt
// ==========================================

package com.example.fawrikapl.core.model

enum class MatchStatus {
    UPCOMING,
    LIVE,
    FINISHED
}

enum class LeagueSortMode(val title: String) {
    OVERALL("Overall Rank"),
    WEEKLY("GW Rank"),
    MONTHLY("Month Rank")
}


/** Pure scoring rule. API multipliers already encode captaincy and active bench players. */
fun calculateSquadPoints(picks: List<PickDto>, pointsByPlayerId: Map<Int, Int>): Int =
    picks.sumOf { pick -> (pointsByPlayerId[pick.playerId] ?: 0) * pick.multiplier }

/** Return only real, positive manager IDs; useful for persistence adapters and tests. */
fun validManagerId(value: Int): Int? = value.takeIf { it > 0 }

enum class SquadDisplayMode(val title: String) {
    MY_TEAM("My team"),
    TEAM_OF_THE_WEEK("GW team"),
    DREAM_TEAM("Dream team")
}