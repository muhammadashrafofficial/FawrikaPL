package com.example.fawrikapl.core.model
import com.google.gson.annotations.SerializedName


data class GameweekDto(
    val id: Int,
    val name: String,
    @SerializedName("is_current") val isCurrent: Boolean,
    @SerializedName("is_previous") val isPrevious: Boolean,
    @SerializedName("average_entry_score") val averageScore: Int,
    @SerializedName("highest_score") val highestScore: Int
)