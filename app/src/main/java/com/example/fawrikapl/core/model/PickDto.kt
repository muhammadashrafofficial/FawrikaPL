package com.example.fawrikapl.core.model

import com.google.gson.annotations.SerializedName

data class PickDto(
    @SerializedName("element") val playerId: Int = 0,
    @SerializedName("position") val pitchPosition: Int = 1,
    val multiplier: Int = 1,
    @SerializedName("is_captain") val isCaptain: Boolean = false,
    @SerializedName("is_vice_captain") val isViceCaptain: Boolean = false
) {
    // خصائص مساعدة لضمان التوافق التام مع SquadBuilder وأي ملف آخر
    val element: Int get() = playerId
    val position: Int get() = pitchPosition
}