// ==========================================
// File: ManagerDto.kt
// ==========================================

package com.example.fawrikapl.core.model

data class ManagerDto(
    val id: Int,
    val playerName: String,
    val teamName: String,
    val overallPoints: Int,
    val overallRank: Int,
    val eventPoints: Int,
    val currentEvent: Int,
    val classicLeagues: List<LeagueSummaryDto> = emptyList(),
    val activeChip: String? = null
)
