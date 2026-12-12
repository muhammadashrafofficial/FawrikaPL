package com.example.fawrikapl.core.model

enum class LeagueCategory { INVITATIONAL, GENERAL, BROADCASTER }

data class LeagueSummaryDto(
    val id: Int,
    val name: String,
    val entryRank: Int,
    val entryLastRank: Int,
    val leagueType: String? = null,   // "x" = invitational (private), "s" = system/general
    val shortName: String? = null
) {
    val category: LeagueCategory
        get() {
            val n = name.lowercase()
            val isBroadcaster = BROADCASTER_KEYWORDS.any { n.contains(it) }
            return when {
                isBroadcaster && leagueType != "x" -> LeagueCategory.BROADCASTER
                leagueType == "x" -> LeagueCategory.INVITATIONAL
                leagueType == "s" -> LeagueCategory.GENERAL
                entryRank > 50_000 -> LeagueCategory.GENERAL
                else -> LeagueCategory.INVITATIONAL
            }
        }

    private companion object {
        val BROADCASTER_KEYWORDS = listOf(
            "sky sports", "bein", "tnt", "nbc", "peacock", "canal", "dazn",
            "amazon", "supersport", "espn", "bbc", "talksport", "fpl show"
        )
    }
}

data class LeagueStandingEntryDto(
    val id: Int,
    val entryId: Int,
    val playerName: String,
    val teamName: String,
    val rank: Int,
    val lastRank: Int,
    val eventPoints: Int,
    val totalPoints: Int,
    val transferHitsCost: Int = 0,
    val gwTransfersCount: Int = Int.MAX_VALUE,
    val playersLeftCount: Int? = null,
    val activeChip: String? = null,
    val isLiveCalculated: Boolean = false
)