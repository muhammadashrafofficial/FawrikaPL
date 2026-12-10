// ==========================================
// File: FplMainScreen.kt
// ==========================================

package com.example.fawrikapl.main_activity

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.fawrikapl.core.designsystem.ErrorView
import com.example.fawrikapl.core.designsystem.StandardBottomNavigationBar
import com.example.fawrikapl.core.designsystem.FplCompactTopAppBar
import com.example.fawrikapl.core.designsystem.FplDimens
import com.example.fawrikapl.core.designsystem.FplHomeSkeleton
import com.example.fawrikapl.core.designsystem.FplTopAppBar
import com.example.fawrikapl.core.designsystem.NavTab
import com.example.fawrikapl.core.designsystem.PlayerDetailDialog
import com.example.fawrikapl.core.localization.AppLanguage
import com.example.fawrikapl.core.model.GameweekDto
import com.example.fawrikapl.core.notification.FplNotificationHelper
import com.example.fawrikapl.core.model.FAVORITES_BOARD_ID
import com.example.fawrikapl.core.model.PlayerBoardDto
import com.example.fawrikapl.core.model.PlayerDto
import com.example.fawrikapl.core.model.SquadDisplayMode
import com.example.fawrikapl.core.network.FplNativeNetwork
import com.example.fawrikapl.features.account.ManagerAccountScreen
import com.example.fawrikapl.features.alanejila.AlaNejilaScreen
import com.example.fawrikapl.features.boards.BoardsScreen
import com.example.fawrikapl.features.home.HomeScreen
import com.example.fawrikapl.features.hub.HubScreen
import com.example.fawrikapl.features.hub.leagues.ManagerSquadBottomSheet
import com.example.fawrikapl.features.market.MarketScreen
import com.example.fawrikapl.ui.theme.FplDarkBg
import com.example.fawrikapl.ui.theme.FplGradientTop
import kotlinx.coroutines.flow.merge
import android.app.AlarmManager
import android.net.Uri

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FplMainScreen(
    currentLanguage: AppLanguage,
    onLanguageSelected: (AppLanguage) -> Unit,
    mainVm: MainViewModel = viewModel(),
    userVm: UserDataViewModel = viewModel()
) {
    val context = LocalContext.current
    val activity = context as? Activity
    val main by mainVm.state.collectAsStateWithLifecycle()
    val user by userVm.state.collectAsStateWithLifecycle()
    val playersById = remember(main.players) { main.players.associateBy { it.id } }

    // --- UI-only state (بيتحفظ مع الـ Rotation وقتل العملية) ---
    var currentTab by rememberSaveable { mutableStateOf(NavTab.HOME) }
    var showHomeSquadsPage by rememberSaveable { mutableStateOf(false) }
    var activeMode by rememberSaveable { mutableStateOf(SquadDisplayMode.MY_TEAM) }
    var selectedPlayerId by rememberSaveable { mutableStateOf<Int?>(null) }
    var selectedPlayerBoardId by rememberSaveable { mutableStateOf<String?>(null) }
    var selectedExternalManagerId by rememberSaveable { mutableStateOf<Int?>(null) }

    // Keep the resolved next deadline above the tab switch. Home is disposed off-tab.
    var upcomingDeadlineGwId by rememberSaveable { mutableStateOf<Int?>(null) }
    var upcomingDeadlineIso by rememberSaveable { mutableStateOf<String?>(null) }
    val savedDeadlineGwId = upcomingDeadlineGwId
    val savedDeadlineIso = upcomingDeadlineIso
    val nextCountdownGw = if (
        savedDeadlineGwId != null && savedDeadlineIso != null &&
        savedDeadlineGwId >= (main.currentGw?.id ?: 1) &&
        FplNotificationHelper.parseIsoDeadlineMillis(savedDeadlineIso) > System.currentTimeMillis()
    ) {
        GameweekDto(id = savedDeadlineGwId, deadlineTime = savedDeadlineIso)
    } else null

    val selectedPlayer = selectedPlayerId?.let { playersById[it] }

    fun openPlayer(player: PlayerDto, boardId: String? = null) {
        selectedPlayerId = player.id
        selectedPlayerBoardId = boardId
    }

    fun closePlayer() {
        selectedPlayerId = null
        selectedPlayerBoardId = null
    }

    // --- تحديث اللايف تلقائياً طول ما التطبيق ظاهر (بيوقف في الخلفية) ---
    val lifecycleOwner = LocalLifecycleOwner.current
    LaunchedEffect(lifecycleOwner, mainVm) {
        lifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
            mainVm.runLivePolling()
        }
    }

    // --- أحداث الـ ViewModels (Toast / تنقل) ---
    LaunchedEffect(Unit) {
        merge(mainVm.events, userVm.events).collect { event ->
            when (event) {
                is UiEvent.Toast ->
                    Toast.makeText(context, event.message, Toast.LENGTH_SHORT).show()

                UiEvent.NavigateHome -> currentTab = NavTab.HOME
            }
        }
    }

    // --- مزامنة إشعارات لاعبي فريقك تلقائياً مع FCM ---
    LaunchedEffect(main.managerPicks, main.savedManagerId) {
        if (main.savedManagerId == null) {
            userVm.clearManagerAlerts()
        } else if (main.managerPicks.isNotEmpty()) {
            userVm.syncMyTeamAlerts(main.managerPicks)
        }
    }

    // --- صلاحية الإشعارات محفوظة في الـ ViewModel + فتح الإعدادات عند الرفض النهائي ---
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            userVm.consumePendingNotificationAction()
        } else {
            userVm.setPendingNotificationAction(null)
            val permanentlyDenied = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                    activity != null &&
                    !ActivityCompat.shouldShowRequestPermissionRationale(
                        activity,
                        Manifest.permission.POST_NOTIFICATIONS
                    )

            if (permanentlyDenied) {
                Toast.makeText(
                    context,
                    "تم رفض إذن الإشعارات نهائياً. يرجى تفعيله من إعدادات التطبيق",
                    Toast.LENGTH_LONG
                ).show()
                openAppNotificationSettings(context)
            } else {
                Toast.makeText(
                    context,
                    "⚠️ يجب السماح بإذن الإشعارات لتفعيل التنبيهات",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    fun runWithNotificationPermission(
        isCurrentlyEnabled: Boolean = false,
        pendingAction: PendingNotificationAction,
        executeImmediately: () -> Unit
    ) {
        val hasPermission = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
                PackageManager.PERMISSION_GRANTED

        if (isCurrentlyEnabled || hasPermission) {
            executeImmediately()
        } else {
            userVm.setPendingNotificationAction(pendingAction)
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    // القائمة المدمجة (المفضلة + قوائم المستخدم)
    val combinedBoards = remember(user.favoriteIds, user.boards) {
        listOf(
            PlayerBoardDto(
                id = FAVORITES_BOARD_ID,
                name = "Favorite Players \u2764\uFE0F",
                playerIds = user.favoriteIds.toList()
            )
        ) + user.boards
    }

    val error = main.errorMessage

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(colors = listOf(FplGradientTop, FplDarkBg)))
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
        ) {

val gwName = main.currentGw?.name ?: "FPL Hub"
            if (currentTab == NavTab.HOME) {
                if (!showHomeSquadsPage) {
                    FplTopAppBar(currentGwName = gwName)
                }
            } else {
                FplCompactTopAppBar(title = currentTab.title, currentGwName = gwName)
            }
            if (main.isLoading) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    FplHomeSkeleton()
                }
            } else if (error != null) {
                ErrorView(message = error, onRetry = mainVm::loadInitialData)
            } else {
                Box(modifier = Modifier.weight(1f)) {

                    BackHandler(enabled = currentTab == NavTab.MARKET) {
                        currentTab = NavTab.HOME
                    }

                    PullToRefreshBox(
                        isRefreshing = main.isRefreshing,
                        onRefresh = mainVm::refreshData,
                        modifier = Modifier.fillMaxSize()
                    ) {
                        when (currentTab) {
                            NavTab.HOME -> HomeScreen(
                                players = main.players,
                                teamsMap = main.teamsMap,
                                teamStatuses = main.teamStatuses,
                                currentGw = main.currentGw,
                                nextGw = nextCountdownGw,
                                onUpcomingDeadlineResolved = { id, iso ->
                                    upcomingDeadlineGwId = id
                                    upcomingDeadlineIso = iso
                                },
                                managerInfo = main.managerInfo,
                                managerPicks = main.managerPicks,
                                activeMode = activeMode,
                                showSquadsPage = showHomeSquadsPage,
                                onShowSquadsPageChange = { showHomeSquadsPage = it },
                                onSelectMode = { activeMode = it },
                                onGoToAccount = { currentTab = NavTab.LOGIN },
                                onSearchClick = { currentTab = NavTab.MARKET },
                                onPlayerClick = { openPlayer(it) },
                                onHighestManagerClick = { highestId ->
                                    if (highestId > 0) selectedExternalManagerId = highestId
                                }
                            )

                            NavTab.HUB -> HubScreen(
                                players = main.players,
                                teamsMap = main.teamsMap,
                                upcomingFixtures = main.upcomingFixtures,
                                managerInfo = main.managerInfo,
                                onGoToAccount = { currentTab = NavTab.LOGIN },
                                onLeagueClick = { clickedManagerId ->
                                    if (clickedManagerId > 0) {
                                        selectedExternalManagerId = clickedManagerId
                                    }
                                },
                                onPlayerClick = { openPlayer(it) }
                            )

                            NavTab.BOARDS -> BoardsScreen(
                                boards = combinedBoards,
                                players = main.players,
                                teamsMap = main.teamsMap,
                                favoriteIds = user.favoriteIds,
                                onToggleFav = userVm::toggleFav,
                                onCreateBoard = userVm::createBoard,
                                onDeleteBoard = { boardId ->
                                    if (boardId != FAVORITES_BOARD_ID) userVm.deleteBoard(boardId)
                                },
                                onTogglePlayerInBoard = { boardId, playerId ->
                                    if (boardId == FAVORITES_BOARD_ID) {
                                        userVm.toggleFav(playerId)
                                    } else {
                                        userVm.togglePlayerInBoard(boardId, playerId)
                                    }
                                },
                                onPlayerClick = { clickedPlayer, boardId ->
                                    openPlayer(clickedPlayer, boardId)
                                }
                            )

                            NavTab.PITCH -> AlaNejilaScreen(
                                players = main.players,
                                teamsMap = main.teamsMap,
                                currentGwId = main.currentGw?.id ?: 1,
                                teamStatuses = main.teamStatuses,
                                upcomingFixtures = main.upcomingFixtures,
                                managerPicks = main.managerPicks
                            )

                            NavTab.LOGIN -> ManagerAccountScreen(
                                players = main.players,
                                teamsMap = main.teamsMap,
                                watchedPlayerIds = user.watchedPlayerIds,
                                onToggleWatchPlayer = { player ->
                                    runWithNotificationPermission(
                                        isCurrentlyEnabled = player.id in user.watchedPlayerIds,
                                        pendingAction = PendingNotificationAction.ToggleWatchPlayer(
                                            player = player,
                                            allPlayers = main.players
                                        )
                                    ) {
                                        userVm.toggleWatchPlayer(player, main.players)
                                    }
                                },
                                savedManagerId = main.savedManagerId,
                                managerInfo = main.managerInfo,
                                isManagerLoading = main.isManagerLoading,
                                managerError = main.managerError,
                                onLoadManager = { code ->
                                    mainVm.loadManager(code, navigateHomeOnSuccess = true)
                                },
                                onClearManager = {
                                    userVm.clearManagerAlerts()
                                    mainVm.clearSavedManager()
                                },
                                onClearAllWatchedPlayers = userVm::clearAllWatchedPlayers,
                                myTeamNotificationsEnabled = user.myTeamNotifications,
                                onToggleMyTeamNotifications = {
                                    val gwId = main.currentGw?.id ?: 1
                                    runWithNotificationPermission(
                                        isCurrentlyEnabled = user.myTeamNotifications,
                                        pendingAction = PendingNotificationAction.ToggleMyTeam(
                                            allPlayers = main.players,
                                            managerInfo = main.managerInfo,
                                            managerPicks = main.managerPicks,
                                            currentGwId = gwId
                                        )
                                    ) {
                                        userVm.toggleMyTeamNotifications(
                                            allPlayers = main.players,
                                            managerInfo = main.managerInfo,
                                            managerPicks = main.managerPicks,
                                            currentGwId = gwId
                                        )
                                    }
                                },
                                priceAlertsEnabled = user.allPricesNotifications,
                                onTogglePriceAlerts = {
                                    runWithNotificationPermission(
                                        isCurrentlyEnabled = user.allPricesNotifications,
                                        pendingAction = PendingNotificationAction.ToggleAllPrices
                                    ) {
                                        userVm.toggleAllPricesNotifications()
                                    }
                                },
                                deadlineAlertsEnabled = user.deadlineNotifications,
                                onToggleDeadlineAlerts = {
                                    runWithNotificationPermission(
                                        isCurrentlyEnabled = user.deadlineNotifications,
                                        pendingAction = PendingNotificationAction.ToggleDeadline
                                    ) {
                                        userVm.toggleDeadlineNotifications()
                                        ensureExactAlarmPermission(context)
                                    }
                                },
                                currentLanguage = currentLanguage,
                                onLanguageSelected = onLanguageSelected,
                                onGoToMyTeamPitch = {
                                    activeMode = SquadDisplayMode.MY_TEAM
                                    showHomeSquadsPage = true
                                    currentTab = NavTab.HOME
                                }
                            )

                            NavTab.MARKET -> MarketScreen(
                                players = main.players,
                                teamsMap = main.teamsMap,
                                fixtures = main.upcomingFixtures,
                                onPlayerClick = { openPlayer(it) }
                            )
                        }
                    }
                }
            }
        }

        StandardBottomNavigationBar(
            currentTab = currentTab,
            onTabSelected = { tab ->
                if (tab == NavTab.HOME && currentTab == NavTab.HOME && showHomeSquadsPage) {
                    showHomeSquadsPage = false
                }
                currentTab = tab
            },
            modifier = Modifier.align(Alignment.BottomCenter)
        )
    }

    // --- Sheets and Dialogs ---
    selectedPlayer?.let { p ->
        val upcoming = remember(p.teamId, main.upcomingFixtures, main.teamsMap) {
            FplNativeNetwork.getNextFixturesForTeam(p.teamId, main.upcomingFixtures, main.teamsMap)
        }
        PlayerDetailDialog(
            player = p,
            teamName = main.teamsMap[p.teamId]?.name ?: "Premier League",
            teamsMap = main.teamsMap,
            isFavorite = p.id in user.favoriteIds,
            isNotificationEnabled = p.id in user.watchedPlayerIds,
            upcomingFixtures = upcoming,
            boards = user.boards,
            onTogglePlayerInBoard = userVm::togglePlayerInBoard,
            onToggleFavorite = { userVm.toggleFav(p.id) },
            onToggleNotification = {
                runWithNotificationPermission(
                    isCurrentlyEnabled = p.id in user.watchedPlayerIds,
                    pendingAction = PendingNotificationAction.ToggleWatchPlayer(
                        player = p,
                        allPlayers = main.players
                    )
                ) {
                    userVm.toggleWatchPlayer(p, main.players)
                }
            },
            onRemoveFromBoard = selectedPlayerBoardId?.let { boardId ->
                {
                    if (boardId == FAVORITES_BOARD_ID) {
                        userVm.toggleFav(p.id)
                    } else {
                        userVm.togglePlayerInBoard(boardId, p.id)
                    }
                }
            },
            onDismiss = ::closePlayer
        )
    }

    selectedExternalManagerId?.let { extId ->
        ManagerSquadBottomSheet(
            managerId = extId,
            currentGw = main.currentGw,
            players = main.players,
            teamsMap = main.teamsMap,
            playersById = playersById,
            teamStatuses = main.teamStatuses,
            onDismiss = { selectedExternalManagerId = null },
            onPlayerClick = { openPlayer(it) }
        )
    }
}

private fun openAppNotificationSettings(context: Context) {
    val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
        putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
        flags = Intent.FLAG_ACTIVITY_NEW_TASK
    }
    context.startActivity(intent)
}


private fun ensureExactAlarmPermission(context: Context) {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return
    val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
    if (am.canScheduleExactAlarms()) return
    Toast.makeText(
        context,
        "فعّل المنبهات والتذكيرات عشان تنبيه الديدلاين ييجي في وقته",
        Toast.LENGTH_LONG
    ).show()
    runCatching {
        context.startActivity(
            Intent(
                Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,
                Uri.parse("package:${context.packageName}")
            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
    }
}
