// ==========================================
// File: PlayerBoardDto.kt
// ==========================================

package com.example.fawrikapl.core.model

import com.google.gson.annotations.SerializedName

data class PlayerBoardDto(
    @SerializedName("id") val id: String,
    @SerializedName("name") val name: String,
    @SerializedName("playerIds") val playerIds: List<Int> = emptyList()
)
