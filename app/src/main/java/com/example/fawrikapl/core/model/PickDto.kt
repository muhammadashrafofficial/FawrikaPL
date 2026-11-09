package com.example.fawrikapl.core.model

data class PickDto(
    val playerId: Int,
    val pitchPosition: Int,
    val multiplier: Int,
    val isCaptain: Boolean,
    val isViceCaptain: Boolean = false
)