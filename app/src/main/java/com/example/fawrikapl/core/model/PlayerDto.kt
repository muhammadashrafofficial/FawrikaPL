package com.example.fawrikapl.core.model

import com.google.gson.annotations.SerializedName


data class PlayerDto(
    val id: Int,
    @SerializedName("web_name") val name: String,
    @SerializedName("team") val teamId: Int,
    @SerializedName("element_type") val position: Int,
    @SerializedName("now_cost") val rawCost: Int = 0,
    val price: Double = rawCost / 10.0,
    @SerializedName("total_points") val totalPoints: Int = 0,
    @SerializedName("event_points") val gwPoints: Int = 0,
    val form: String = "0.0",
    @SerializedName("selected_by_percent") val ownership: String = "0.0",
    @SerializedName("transfers_in_event") val transfersInEvent: Int = 0,
    @SerializedName("transfers_out_event") val transfersOutEvent: Int = 0,
    @SerializedName("cost_change_event") val priceChangeEvent: Int = 0,
    val status: String = "a",
    val news: String = "",
    @SerializedName("chance_of_playing_next_round") val chanceOfPlaying: Int? = 100,
    @SerializedName("goals_scored") val goalsScored: Int = 0,
    val assists: Int = 0,
    @SerializedName("clean_sheets") val cleanSheets: Int = 0,
    val bonus: Int = 0
) {
    val positionName: String
        get() = when (position) {
            1 -> "GKP"
            2 -> "DEF"
            3 -> "MID"
            4 -> "FWD"
            else -> "PLY"
        }

    val netTransfersGw: Int
        get() = transfersInEvent - transfersOutEvent

    // خصائص مساعدة لدعم أي تسمية مستخدمة في PriceTrackerScreen
    val costChangeEvent: Int get() = priceChangeEvent
    val transfersIn: Int get() = transfersInEvent
    val transfersOut: Int get() = transfersOutEvent
    val netTransfers: Int get() = transfersInEvent - transfersOutEvent
}