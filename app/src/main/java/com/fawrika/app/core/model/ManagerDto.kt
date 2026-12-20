// ==========================================
// File: ManagerDto.kt
// ==========================================

package com.fawrika.app.core.model

data class ManagerDto(
    val id: Int,
    val playerName: String,
    val teamName: String,
    val overallPoints: Int,
    val overallRank: Int,
    val eventPoints: Int,
    val currentEvent: Int,
    val classicLeagues: List<LeagueSummaryDto> = emptyList(),
    val cups: List<CupSummaryDto> = emptyList(),
    val activeChip: String? = null,
    val teamValueTenths: Int = 0,
    val bankTenths: Int = 0
)
