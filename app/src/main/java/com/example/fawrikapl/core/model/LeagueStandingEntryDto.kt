// ==========================================
// File: LeagueStandingEntryDto.kt
// ==========================================

package com.example.fawrikapl.core.model

data class LeagueStandingEntryDto(
    val id: Int,
    val entryId: Int,
    val playerName: String,
    val teamName: String,
    val rank: Int,
    val lastRank: Int,
    val eventPoints: Int,
    val totalPoints: Int
)