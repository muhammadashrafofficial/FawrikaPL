// ==========================================
// File: NetworkResponses.kt
// ==========================================

package com.fawrika.app.core.model

import com.google.gson.annotations.SerializedName

data class BootstrapResponse(
    val elements: List<PlayerDto>,
    val teams: List<TeamDto>,
    val events: List<GameweekDto>
)


data class FixtureDto(
    val id: Int,
    val event: Int?,
    val finished: Boolean = false,
    @SerializedName("finished_provisional") val finishedProvisional: Boolean = false,
    val started: Boolean? = false,
    val minutes: Int = 0,
    @SerializedName("kickoff_time") val kickoffTime: String? = null,
    @SerializedName("team_h") val teamH: Int,
    @SerializedName("team_a") val teamA: Int,
    @SerializedName("team_h_score") val teamHScore: Int? = null,
    @SerializedName("team_a_score") val teamAScore: Int? = null,
    @SerializedName("team_h_difficulty") val teamHDifficulty: Int = 3,
    @SerializedName("team_a_difficulty") val teamADifficulty: Int = 3,
    val stats: List<FixtureStatGroupDto>? = emptyList()
)

val FixtureDto.isFinished: Boolean
    get() = finished || finishedProvisional

data class FixtureStatGroupDto(
    @SerializedName("identifier") val identifier: String = "",
    @SerializedName("h") val home: List<FixtureStatEntryDto>? = emptyList(),
    @SerializedName("a") val away: List<FixtureStatEntryDto>? = emptyList()
)

data class FixtureStatEntryDto(
    @SerializedName("value") val value: Int = 0,
    @SerializedName("element") val element: Int = 0
)
data class UpcomingFixtureUi(
    val event: Int,
    val opponentShortName: String,
    val isHome: Boolean,
    val difficulty: Int
)

data class ManagerEntryResponse(
    val id: Int,
    @SerializedName("player_first_name") val firstName: String?,
    @SerializedName("player_last_name") val lastName: String?,
    @SerializedName("name") val teamName: String?,
    @SerializedName("summary_overall_points") val overallPoints: Int = 0,
    @SerializedName("summary_overall_rank") val overallRank: Int = 0,
    @SerializedName("summary_event_points") val eventPoints: Int = 0,
    @SerializedName("current_event") val currentEvent: Int = 1,
    @SerializedName("last_deadline_value") val lastDeadlineValue: Int = 0,
    @SerializedName("last_deadline_bank") val lastDeadlineBank: Int = 0,
    val leagues: ManagerLeaguesWrapper?
)
data class ManagerLeaguesWrapper(
    val classic: List<ClassicLeagueRawDto>?,
    val cup: EntryCupRawDto? = null,
    @SerializedName("cup_matches") val cupMatches: List<CupMatchRawDto>? = null
)

data class ClassicLeagueRawDto(
    val id: Int,
    val name: String?,
    @SerializedName("entry_rank") val entryRank: Int = 0,
    @SerializedName("entry_last_rank") val entryLastRank: Int = 0,
    @SerializedName("league_type") val leagueType: String? = null,
    @SerializedName("short_name") val shortName: String? = null,
    @SerializedName("has_cup") val hasCup: Boolean = false,
    @SerializedName("cup_league") val cupLeague: Int? = null,
    @SerializedName("cup_qualified") val cupQualified: Boolean? = null
)

data class EntryCupRawDto(
    val matches: List<CupMatchRawDto>? = null,
    val status: EntryCupStatusRawDto? = null,
    @SerializedName("cup_league") val cupLeague: Int? = null
)

data class EntryCupStatusRawDto(
    @SerializedName("qualification_event") val qualificationEvent: Int? = null,
    @SerializedName("qualification_numbers") val qualificationNumbers: Int? = null,
    @SerializedName("qualification_rank") val qualificationRank: Int? = null,
    @SerializedName("qualification_state") val qualificationState: String? = null
)

data class CupMatchRawDto(
    val id: Long = 0L,
    @SerializedName("entry_1_entry") val entry1Entry: Int = 0,
    @SerializedName("entry_1_name") val entry1Name: String? = null,
    @SerializedName("entry_1_player_name") val entry1PlayerName: String? = null,
    @SerializedName("entry_1_points") val entry1Points: Int = 0,
    @SerializedName("entry_2_entry") val entry2Entry: Int = 0,
    @SerializedName("entry_2_name") val entry2Name: String? = null,
    @SerializedName("entry_2_player_name") val entry2PlayerName: String? = null,
    @SerializedName("entry_2_points") val entry2Points: Int = 0,
    @SerializedName("is_knockout") val isKnockout: Boolean = true,
    val league: Int = 0,
    val winner: Int? = null,
    val event: Int = 0,
    val tiebreak: String? = null,
    @SerializedName("is_bye") val isBye: Boolean = false,
    @SerializedName("knockout_name") val knockoutName: String? = null
)

data class CupMatchesPageResponse(
    @SerializedName("has_next") val hasNext: Boolean = false,
    val page: Int = 1,
    val results: List<CupMatchRawDto>? = emptyList()
)

data class ManagerPicksResponse(
    @SerializedName("active_chip") val activeChip: String?,
    val picks: List<PickDto>?,
    @SerializedName("entry_history") val entryHistory: EntryHistoryRawDto?
)

data class EntryHistoryRawDto(
    val points: Int = 0,
    @SerializedName("total_points") val totalPoints: Int = 0,
    @SerializedName("overall_rank") val overallRank: Int = 0,
    @SerializedName("event_transfers") val eventTransfers: Int = 0,
    @SerializedName("event_transfers_cost") val transfersCost: Int = 0,
    @SerializedName("points_on_bench") val pointsOnBench: Int = 0,
    val bank: Int = 0,
    val value: Int = 0
)

data class SetPieceNotesResponse(
    @SerializedName("last_updated") val lastUpdated: String? = null,
    val teams: List<TeamSetPieceNotesDto>? = emptyList()
)

data class TeamSetPieceNotesDto(
    val id: Int = 0,
    val notes: List<SetPieceNoteItemDto>? = emptyList()
)

data class SetPieceNoteItemDto(
    @SerializedName("info_message") val infoMessage: String? = null,
    @SerializedName("source_link") val sourceLink: String? = null,
    @SerializedName("external_link") val externalLink: Boolean = false
)

data class LeagueStandingsResponse(
    val standings: StandingsPageWrapper?,
    @SerializedName("new_entries") val newEntries: StandingsPageWrapper?
)

data class StandingsPageWrapper(
    val results: List<StandingResultRawDto>?,
    @SerializedName("has_next") val hasNext: Boolean = false
)

data class EventLiveResponse(
    val elements: List<LiveElementDto>? = emptyList()
)

data class LiveElementDto(
    val id: Int,
    val stats: LiveElementStatsDto?
)

data class LiveElementStatsDto(
    val minutes: Int = 0,
    @SerializedName("total_points") val totalPoints: Int = 0,
    val bonus: Int = 0
)

data class StandingResultRawDto(
    val id: Long = 0,
    val entry: Long = 0,
    @SerializedName("player_name") val playerName: String?,
    @SerializedName("player_first_name") val playerFirstName: String?,
    @SerializedName("player_last_name") val playerLastName: String?,
    @SerializedName("entry_name") val teamName: String?,
    val rank: Int = 0,
    @SerializedName("last_rank") val lastRank: Int = 0,
    @SerializedName("event_total") val eventPoints: Int = 0,
    val total: Int = 0
)

data class ElementSummaryResponse(
    val history: List<PlayerHistoryRawDto>?
)

data class PlayerHistoryRawDto(
    val round: Int = 0,
    @SerializedName("opponent_team") val opponentTeam: Int = 0,
    @SerializedName("total_points") val totalPoints: Int = 0,
    @SerializedName("was_home") val wasHome: Boolean = true,
    @SerializedName("team_h_score") val teamHScore: Int? = null,
    @SerializedName("team_a_score") val teamAScore: Int? = null,
    val minutes: Int = 0,
    @SerializedName("goals_scored") val goalsScored: Int = 0,
    val assists: Int = 0,
    val bonus: Int = 0
)


data class ChipUsageRawDto(
    /** wildcard / freehit / bboost / 3xc */
    val name: String = "",
    @SerializedName("event") val event: Int = 0
)

data class ManagerHistoryResponse(
    val current: List<SeasonHistoryEventRawDto>? = emptyList(),
    val chips: List<ChipUsageRawDto>? = emptyList()
)

data class SeasonHistoryEventRawDto(
    val event: Int = 0,
    val points: Int = 0,
    @SerializedName("total_points") val totalPoints: Int = 0,
    val rank: Int? = null,
    @SerializedName("overall_rank") val overallRank: Int = 0,
    val bank: Int = 0,
    val value: Int = 0,
    @SerializedName("event_transfers") val eventTransfers: Int = 0,
    @SerializedName("event_transfers_cost") val eventTransfersCost: Int = 0,
    @SerializedName("points_on_bench") val pointsOnBench: Int = 0
)

data class ManagerTransferRawDto(
    @SerializedName("element_in") val elementIn: Int = 0,
    @SerializedName("element_in_cost") val elementInCost: Int = 0,
    @SerializedName("element_out") val elementOut: Int = 0,
    @SerializedName("element_out_cost") val elementOutCost: Int = 0,
    val entry: Int = 0,
    val event: Int = 0,
    val time: String? = null
)