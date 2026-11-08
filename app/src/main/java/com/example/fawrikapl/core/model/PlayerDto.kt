package com.example.fawrikapl.core.model

data class PlayerDto(
    val id: Int,
    val name: String,
    val teamId: Int,
    val position: Int,
    val rawCost: Int,
    val totalPoints: Int,
    val gwPoints: Int,
    val ownership: String,
    val form: String,

    val costChangeEvent: Int = 0,
    val costChangeStart: Int = 0,
    val transfersInEvent: Int = 0,
    val transfersOutEvent: Int = 0
) {
    val price: Double get() = rawCost / 10.0

    val gwPriceChange: Double get() = costChangeEvent / 10.0
    val seasonPriceChange: Double get() = costChangeStart / 10.0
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