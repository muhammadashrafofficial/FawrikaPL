// ==========================================
// File: TeamDto.kt
// ==========================================

package com.example.fawrikapl.core.model

import com.google.gson.annotations.SerializedName


data class TeamDto(
    val id: Int,
    val code: Int = 0,
    val name: String,
    @SerializedName("short_name") val shortName: String
)
