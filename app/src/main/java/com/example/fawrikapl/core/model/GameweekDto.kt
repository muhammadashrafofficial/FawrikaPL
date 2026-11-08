package com.example.fawrikapl.core.model

data class GameweekDto(
    val id: Int,
    val name: String,
    val isCurrent: Boolean,
    val isPrevious: Boolean,
    val averageScore: Int,
    val highestScore: Int
)
