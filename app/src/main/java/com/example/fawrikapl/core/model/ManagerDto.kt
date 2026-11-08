package com.example.fawrikapl.core.model

data class ManagerDto(
    val id: Int,
    val firstName: String,
    val lastName: String,
    val teamName: String,
    val overallPoints: Int,
    val overallRank: Int,
    val eventPoints: Int,
    val currentEvent: Int,
    val classicLeagues: List<LeagueSummaryDto> = emptyList()
)