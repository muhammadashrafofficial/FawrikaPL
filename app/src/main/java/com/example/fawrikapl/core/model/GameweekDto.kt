package com.example.fawrikapl.core.model

import com.google.gson.annotations.SerializedName

data class GameweekDto(
    val id: Int,
    val name: String = "",
    @SerializedName("deadline_time") val deadlineTime: String = "",
    @SerializedName("average_entry_score") val averageScore: Int = 0,
    @SerializedName("highest_score") val highestScore: Int = 0,
    @SerializedName("is_current") val isCurrent: Boolean = false,
    @SerializedName("is_previous") val isPrevious: Boolean = false, // <-- هذا السطر يحل الـ 3 أخطاء فوراً
    @SerializedName("is_next") val isNext: Boolean = false,
    val finished: Boolean = false
)