// ==========================================
// File: UserDataViewModel.kt
// ==========================================

package com.example.fawrikapl.main_activity

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.fawrikapl.core.data.UserPrefs
import com.example.fawrikapl.core.data.cacheMyTeamIds
import com.example.fawrikapl.core.model.ManagerDto
import com.example.fawrikapl.core.model.PickDto
import com.example.fawrikapl.core.model.PlayerBoardDto
import com.example.fawrikapl.core.model.PlayerDto
import com.example.fawrikapl.core.notifications.FplAlertManager
import com.example.fawrikapl.core.notifications.FplNotificationHelper
import com.example.fawrikapl.core.notifications.evaluateAndSendNotifications
import com.google.firebase.messaging.FirebaseMessaging
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

sealed interface PendingNotificationAction {
    data object ToggleDeadline : PendingNotificationAction
    data object ToggleAllPrices : PendingNotificationAction
    data class ToggleWatchPlayer(val player: PlayerDto, val allPlayers: List<PlayerDto>) : PendingNotificationAction
    data class ToggleMyTeam(
        val allPlayers: List<PlayerDto>,
        val managerInfo: ManagerDto?,
        val managerPicks: List<PickDto>,
        val currentGwId: Int
    ) : PendingNotificationAction
}

class UserDataViewModel(app: Application) : AndroidViewModel(app) {

    private val userPrefs = UserPrefs(app)

    val state: StateFlow<UserDataState>
        field = MutableStateFlow(
            UserDataState(
                favoriteIds = userPrefs.favoriteIds,
                boards = userPrefs.loadBoards(),
                watchedPlayerIds = userPrefs.watchedPlayerIds,
                myTeamNotifications = userPrefs.myTeamNotificationsEnabled,
                allPricesNotifications = userPrefs.allPricesNotificationsEnabled,
                deadlineNotifications = userPrefs.deadlineNotificationsEnabled
            )
        )

    private val _events = Channel<UiEvent>(Channel.BUFFERED)
    val events: Flow<UiEvent> = _events.receiveAsFlow()

    private val appContext get() = getApplication<Application>()

    private var pendingAction: PendingNotificationAction? = null

    init {
        if (!userPrefs.isLoaded) {
            viewModelScope.launch {
                userPrefs.awaitLoaded()
                state.update {
                    it.copy(
                        favoriteIds = userPrefs.favoriteIds,
                        boards = userPrefs.loadBoards(),
                        watchedPlayerIds = userPrefs.watchedPlayerIds,
                        myTeamNotifications = userPrefs.myTeamNotificationsEnabled,
                        allPricesNotifications = userPrefs.allPricesNotificationsEnabled,
                        deadlineNotifications = userPrefs.deadlineNotificationsEnabled
                    )
                }
            }
        }
    }

    fun setPendingNotificationAction(action: PendingNotificationAction?) {
        pendingAction = action
    }

    fun consumePendingNotificationAction() {
        val action = pendingAction ?: return
        pendingAction = null
        when (action) {
            PendingNotificationAction.ToggleDeadline -> toggleDeadlineNotifications()
            PendingNotificationAction.ToggleAllPrices -> toggleAllPricesNotifications()
            is PendingNotificationAction.ToggleWatchPlayer -> toggleWatchPlayer(action.player, action.allPlayers)
            is PendingNotificationAction.ToggleMyTeam -> toggleMyTeamNotifications(
                action.allPlayers, action.managerInfo, action.managerPicks, action.currentGwId
            )
        }
    }

    fun syncMyTeamAlerts(picks: List<PickDto>) {
        val teamIds = picks.map { it.playerId }.toSet()
        val currentState = state.value
        FplAlertManager.syncMyTeamSubscriptions(
            context = appContext,
            newTeamIds = teamIds,
            isEnabled = currentState.myTeamNotifications,
            watchedPlayerIds = currentState.watchedPlayerIds
        )
    }

    // ------------------------------------------------------------------
    //                            Favorites
    // ------------------------------------------------------------------
    fun toggleFav(id: Int) {
        val current = state.value.favoriteIds
        val updated = if (id in current) current - id else current + id
        userPrefs.favoriteIds = updated
        state.update { it.copy(favoriteIds = updated) }
        if (updated.isNotEmpty()) FplNotificationHelper.schedulePeriodicChecks(appContext)
    }

    // ------------------------------------------------------------------
    //                             Boards
    // ------------------------------------------------------------------
    fun createBoard(name: String) {
        saveBoards(
            state.value.boards + PlayerBoardDto(
                id = UUID.randomUUID().toString(),
                name = name
            )
        )
    }

    fun deleteBoard(boardId: String) {
        saveBoards(state.value.boards.filterNot { it.id == boardId })
    }

    fun togglePlayerInBoard(boardId: String, playerId: Int) {
        saveBoards(
            state.value.boards.map { board ->
                if (board.id != boardId) board
                else board.copy(
                    playerIds = if (playerId in board.playerIds) board.playerIds - playerId
                    else board.playerIds + playerId
                )
            }
        )
    }

    private fun saveBoards(updated: List<PlayerBoardDto>) {
        userPrefs.saveBoards(updated)
        state.update { it.copy(boards = updated) }
    }

    // ------------------------------------------------------------------
    //                           Notifications
    // ------------------------------------------------------------------
    fun toggleDeadlineNotifications() {
        val newState = !state.value.deadlineNotifications
        userPrefs.deadlineNotificationsEnabled = newState
        state.update { it.copy(deadlineNotifications = newState) }
        if (newState) {
            FplNotificationHelper.schedulePeriodicChecks(appContext)
            FplNotificationHelper.scheduleDeadlineReminderCheck(appContext)
            FplNotificationHelper.triggerImmediateCheck(appContext)
            toast("تم تفعيل تنبيه الديدلاين (قبل إغلاق الجولة بساعة) ⏰")
        } else {
            toast("تم إيقاف تنبيه الديدلاين")
        }
    }

    fun toggleAllPricesNotifications() {
        val newState = !state.value.allPricesNotifications
        userPrefs.allPricesNotificationsEnabled = newState
        state.update { it.copy(allPricesNotifications = newState) }
        if (newState) {
            FplNotificationHelper.schedulePeriodicChecks(appContext)
            toast("تم تفعيل ملخص تغيرات الأسعار 💰")
        } else {
            toast("تم إيقاف ملخص تغيرات الأسعار")
        }
    }

    fun toggleWatchPlayer(player: PlayerDto, allPlayers: List<PlayerDto>) {
        val current = state.value.watchedPlayerIds
        val isAdding = player.id !in current
        val updated = if (isAdding) current + player.id else current - player.id
        userPrefs.watchedPlayerIds = updated
        state.update { it.copy(watchedPlayerIds = updated) }

        val topic = "player_${player.id}"

        if (isAdding) {
            FirebaseMessaging.getInstance().subscribeToTopic(topic)

            viewModelScope.launch(Dispatchers.Default) {
                evaluateAndSendNotifications(
                    context = appContext,
                    freshPlayers = allPlayers,
                    myTeamIds = emptySet(),
                    watchedIds = updated,
                    trackAllPlayersPrices = false
                )
            }
            FplNotificationHelper.schedulePeriodicChecks(appContext)
            toast(
                if (player.news.isNotBlank()) {
                    "تم تفعيل الإشعارات لـ ${player.name}! سنخبرك فور تعافيه وعودته للملاعب 🔔"
                } else {
                    "تم تفعيل إشعارات النقاط والحالة لـ ${player.name} 🔔"
                }
            )
        } else {
            val isProtectedByMyTeam = state.value.myTeamNotifications &&
                    player.id in FplAlertManager.getSavedMyTeamIds(appContext)

            if (!isProtectedByMyTeam) {
                FirebaseMessaging.getInstance().unsubscribeFromTopic(topic)
                toast("تم إيقاف إشعارات ${player.name}")
            } else {
                toast("تمت إزالة ${player.name} من المراقبة اليدوية (ستستمر إشعاراته لوجوده في تشكيلتك)")
            }
        }
    }

    fun toggleMyTeamNotifications(
        allPlayers: List<PlayerDto>,
        managerInfo: ManagerDto?,
        managerPicks: List<PickDto>,
        currentGwId: Int
    ) {
        val newState = !state.value.myTeamNotifications
        userPrefs.myTeamNotificationsEnabled = newState
        state.update { it.copy(myTeamNotifications = newState) }

        syncMyTeamAlerts(managerPicks)

        if (newState) {
            val teamIds = managerPicks.map { it.playerId }.toSet()
            val watchedSnapshot = state.value.watchedPlayerIds
            managerInfo?.let { cacheMyTeamIds(appContext, it.id, currentGwId, managerPicks) }

            viewModelScope.launch(Dispatchers.Default) {
                evaluateAndSendNotifications(
                    context = appContext,
                    freshPlayers = allPlayers,
                    myTeamIds = teamIds,
                    watchedIds = watchedSnapshot,
                    trackAllPlayersPrices = false,
                    currentGwId = currentGwId
                )
            }
            FplNotificationHelper.schedulePeriodicChecks(appContext)
            FplNotificationHelper.sendNotification(
                appContext,
                "🔔 تم تفعيل إشعارات فريقك (${managerInfo?.teamName ?: "My Team"})",
                "سيصلك إشعار فوري عند تسجيل أي لاعب في فريقك لهدف أو أسيست أو بونص أو عند تعرضه لإصابة!"
            )
        } else {
            toast("تم إيقاف إشعارات الفريق")
        }
    }

    fun clearAllWatchedPlayers() {
        val current = state.value
        val protectedIds = if (current.myTeamNotifications) {
            FplAlertManager.getSavedMyTeamIds(appContext)
        } else emptySet()
        current.watchedPlayerIds.filterNot { it in protectedIds }.forEach { id ->
            FirebaseMessaging.getInstance().unsubscribeFromTopic("player_$id")
        }
        userPrefs.watchedPlayerIds = emptySet()
        state.update { it.copy(watchedPlayerIds = emptySet()) }
    }

    fun clearManagerAlerts() {
        pendingAction = null
        userPrefs.myTeamNotificationsEnabled = false
        FplAlertManager.syncMyTeamSubscriptions(
            appContext, emptySet(), false, state.value.watchedPlayerIds
        )
        userPrefs.clearManagerCache()
        state.update { it.copy(myTeamNotifications = false) }
    }

    private fun toast(message: String) {
        _events.trySend(UiEvent.Toast(message))
    }
}