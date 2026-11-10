package com.example.fawrikapl.core.model

data class PlayerBoardDto(
    val id: String,
    val name: String,
    val playerIds: List<Int> = emptyList()
)