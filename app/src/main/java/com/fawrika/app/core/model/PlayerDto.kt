// ==========================================
// File: PlayerDto.kt
// ==========================================

package com.fawrika.app.core.model

import com.google.gson.annotations.SerializedName

const val FAVORITES_BOARD_ID = "board_favorites"

data class PlayerDto(
    val id: Int,
    @SerializedName("web_name") val name: String = "",
    @SerializedName("team") val teamId: Int = 0,
    @SerializedName("element_type") val position: Int = 1,
    @SerializedName("now_cost") val nowCost: Int = 0,
    @SerializedName("total_points") val totalPoints: Int = 0,
    @SerializedName("event_points") val gwPoints: Int = 0,
    @SerializedName("selected_by_percent") val ownership: String = "0.0",
    @SerializedName("form") val form: String = "0.0",
    @SerializedName("points_per_game") val pointsPerGame: String = "0.0",
    @SerializedName("goals_scored") val goalsScored: Int = 0,
    @SerializedName("assists") val assists: Int = 0,
    @SerializedName("bonus") val bonus: Int = 0,
    @SerializedName("clean_sheets") val cleanSheets: Int = 0,
    @SerializedName("minutes") val minutes: Int = 0,
    @SerializedName("starts") val starts: Int = 0,
    @SerializedName("own_goals") val ownGoals: Int = 0,
    @SerializedName("expected_goals") val expectedGoals: String = "0.00",
    @SerializedName("expected_assists") val expectedAssists: String = "0.00",
    @SerializedName("expected_goal_involvements") val expectedGoalInvolvements: String = "0.00",
    @SerializedName("ict_index") val ictIndex: String = "0.0",
    @SerializedName("transfers_in_event") val transfersInEvent: Int = 0,
    @SerializedName("transfers_out_event") val transfersOutEvent: Int = 0,
    @SerializedName("cost_change_event") val priceChangeEvent: Int = 0,
    @SerializedName("team_code") val teamCode: Int = 0,
    @SerializedName("code") val code: Int = 0,
    val gwMinutes: Int = 0,
    val status: String = "a",
    val news: String = "",
    @SerializedName("penalties_order") val penaltiesOrder: Int? = null,
    @SerializedName("corners_and_indirect_freekicks_order") val cornersAndIndirectFreekicksOrder: Int? = null,
    @SerializedName("direct_freekicks_order") val directFreekicksOrder: Int? = null,
    val gwBonus: Int = 0,
    val gwMinutesKnown: Boolean = false,
    ) {
    val price: Double
        get() = nowCost / 10.0

    val positionName: String
        get() = when (position) {
            1 -> "GKP"
            2 -> "DEF"
            3 -> "MID"
            else -> "FWD"
        }
}


data class PlayerBoardDto(
    @SerializedName("id") val id: String,
    @SerializedName("name") val name: String,
    @SerializedName("playerIds") val playerIds: List<Int> = emptyList()
)