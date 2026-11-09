package com.example.fawrikapl.core.model


import com.google.gson.annotations.SerializedName

data class PlayerDto(
     val id: Int,
    @SerializedName("web_name") val name: String,
    @SerializedName("team") val teamId: Int,
    @SerializedName("element_type") val position: Int,
    @SerializedName("now_cost") val rawCost: Int,
    @SerializedName("total_points") val totalPoints: Int,
    @SerializedName("event_points") val gwPoints: Int,
    @SerializedName("selected_by_percent") val ownership: String,
    val form: String, // <-- تم إضافة المتغير هنا لحل المشكلة!

    @SerializedName("cost_change_event") val costChangeEvent: Int = 0,
    @SerializedName("cost_change_start") val costChangeStart: Int = 0,
    @SerializedName("transfers_in_event") val transfersInEvent: Int = 0,
    @SerializedName("transfers_out_event") val transfersOutEvent: Int = 0
) {
    val price: Double get() = rawCost / 10.0
    val gwPriceChange: Double get() = costChangeEvent / 10.0
    val seasonPriceChange: Double get() = costChangeStart / 10.0

    // تم إصلاح علامة الطرح هنا
    val netTransfersGw: Int get() = transfersInEvent - transfersOutEvent

    val positionName: String
        get() = when (position) {
            1 -> "GKP"
            2 -> "DEF"
            3 -> "MID"
            4 -> "FWD"
            else -> "UNK"
        }
}