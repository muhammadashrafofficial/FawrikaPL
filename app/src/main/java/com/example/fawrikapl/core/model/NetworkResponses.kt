package com.example.fawrikapl.core.model

import com.google.gson.annotations.SerializedName

data class BootstrapResponse(
    val elements: List<PlayerDto>,
    val teams: List<TeamDto>,
    val events: List<GameweekDto>
)


data class FixtureDto(
    @SerializedName("team_h") val teamH: Int,
    @SerializedName("team_a") val teamA: Int,
    val started: Boolean,
    val finished: Boolean,
    @SerializedName("finished_provisional") val finishedProvisional: Boolean
)