// ==========================================
// File: GameweekDto.kt
// ==========================================

package com.example.fawrikapl.core.model

import com.google.gson.annotations.SerializedName

data class GameweekDto(
    val id: Int,
    val name: String = "",
    @SerializedName("highest_scoring_entry") val highestScoringEntry: Int? = null,
    @SerializedName("deadline_time") val deadlineTime: String = "",
    @SerializedName("average_entry_score") val averageScore: Int = 0,
    @SerializedName("highest_score") val highestScore: Int = 0,
    @SerializedName("is_current") val isCurrent: Boolean = false,
    @SerializedName("is_previous") val isPrevious: Boolean = false,
    @SerializedName("is_next") val isNext: Boolean = false,
    val finished: Boolean = false
)

fun List<GameweekDto>.resolveCurrent(): GameweekDto? =
    firstOrNull { it.isCurrent }
        ?: firstOrNull { it.isPrevious }
        ?: firstOrNull()

fun resolveGwPoints(liveGwPoints: Int?, settledGwPoints: Int): Int =
    liveGwPoints ?: settledGwPoints