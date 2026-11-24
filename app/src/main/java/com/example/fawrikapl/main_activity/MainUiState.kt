// ==========================================
// File: MainUiState.kt
// ==========================================

package com.example.fawrikapl.main_activity

import com.example.fawrikapl.core.model.FixtureDto
import com.example.fawrikapl.core.model.GameweekDto
import com.example.fawrikapl.core.model.ManagerDto
import com.example.fawrikapl.core.model.MatchStatus
import com.example.fawrikapl.core.model.PickDto
import com.example.fawrikapl.core.model.PlayerBoardDto
import com.example.fawrikapl.core.model.PlayerDto
import com.example.fawrikapl.core.model.TeamDto

/** أحداث لمرة واحدة (Toast / تنقل) بتتبعت من الـ ViewModel للـ UI. */
sealed interface UiEvent {
    data class Toast(val message: String) : UiEvent
    object NavigateHome : UiEvent
}

/** كل بيانات الشاشة الرئيسية (البيانات القادمة من الشبكة + المدير). */
data class MainUiState(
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

/** بيانات المستخدم المحلية: المفضلة، القوائم، المراقبة، وحالة التنبيهات. */
data class UserDataState(
    val favoriteIds: Set<Int> = emptySet(),
    val boards: List<PlayerBoardDto> = emptyList(),
    val watchedPlayerIds: Set<Int> = emptySet(),
    val myTeamNotifications: Boolean = false,
    val allPricesNotifications: Boolean = false,
    val deadlineNotifications: Boolean = false
)
