// ==========================================
// File: ChipModels.kt
// ==========================================

package com.example.fawrikapl.core.model

import com.google.gson.annotations.SerializedName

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
