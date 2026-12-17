package com.fawrika.app.core.model

enum class LeagueCategory { INVITATIONAL, GENERAL, BROADCASTER }

data class LeagueSummaryDto(
    val id: Int,
    val name: String,
    val entryRank: Int,
    val entryLastRank: Int,
    val leagueType: String? = null,   // "x" = invitational (private), "s" = system/general
    val shortName: String? = null,
    val hasCup: Boolean = false,
    val cupLeagueId: Int? = null,
    val cupQualified: Boolean? = null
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

data class CupMatchDto(
    val id: Long,
    val event: Int,
    val cupLeagueId: Int,
    val entry1Id: Int,
    val entry1Name: String,
    val entry1PlayerName: String,
    val entry1Points: Int,
    val entry2Id: Int,
    val entry2Name: String,
    val entry2PlayerName: String,
    val entry2Points: Int,
    val winnerId: Int?,
    val tiebreak: String?,
    val isBye: Boolean,
    val knockoutName: String
)

enum class CupStatus {
    ACTIVE,
    UPCOMING,
    ELIMINATED,
    NOT_QUALIFIED
}

data class CupSummaryDto(
    val cupLeagueId: Int,
    val parentLeagueId: Int,
    val name: String,
    val category: LeagueCategory,
    val qualified: Boolean?,
    val qualificationEvent: Int? = null,
    val matches: List<CupMatchDto> = emptyList()
) {
    val latestMatch: CupMatchDto?
        get() = matches.maxByOrNull { it.event }

    fun statusFor(managerId: Int): CupStatus {
        val lost = matches.any { it.winnerId != null && it.winnerId != managerId }
        return when {
            lost -> CupStatus.ELIMINATED
            qualified == false -> CupStatus.NOT_QUALIFIED
            matches.isNotEmpty() || qualified == true -> CupStatus.ACTIVE
            else -> CupStatus.UPCOMING
        }
    }

    fun winsCount(managerId: Int): Int =
        matches.count { it.winnerId == managerId || (it.isBye && (it.entry1Id == managerId || it.entry2Id == managerId)) }
}