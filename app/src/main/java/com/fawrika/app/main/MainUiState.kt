// ==========================================
//              MainUiState.kt
// ==========================================

package com.fawrika.app.main

import com.fawrika.app.core.model.FixtureDto
import com.fawrika.app.core.model.GameweekDto
import com.fawrika.app.core.model.ManagerDto
import com.fawrika.app.core.model.MatchStatus
import com.fawrika.app.core.model.PickDto
import com.fawrika.app.core.model.PlayerBoardDto
import com.fawrika.app.core.model.PlayerDto
import com.fawrika.app.core.model.TeamDto

sealed interface UiEvent {
    data class Toast(val message: String) : UiEvent
    object NavigateHome : UiEvent
}

data class MainUiState(
    val isPrefsLoaded: Boolean = false,
    val isLoading: Boolean = true,
    val isRefreshing: Boolean = false,
    val errorMessage: String? = null,

    val players: List<PlayerDto> = emptyList(),
    val teamsMap: Map<Int, TeamDto> = emptyMap(),
    val currentGw: GameweekDto? = null,
    val teamStatuses: Map<Int, MatchStatus> = emptyMap(),
    val upcomingFixtures: List<FixtureDto> = emptyList(),

    val savedManagerId: Int? = null,
    val managerInfo: ManagerDto? = null,
    val managerPicks: List<PickDto> = emptyList(),
    val isManagerLoading: Boolean = false,
    val managerError: String? = null
)

data class UserDataState(
    val isPrefsLoaded: Boolean = false,
    val favoriteIds: Set<Int> = emptySet(),
    val boards: List<PlayerBoardDto> = emptyList(),
    val watchedPlayerIds: Set<Int> = emptySet(),
    val myTeamNotifications: Boolean = false,
    val allPricesNotifications: Boolean = false,
    val deadlineNotifications: Boolean = false
)
