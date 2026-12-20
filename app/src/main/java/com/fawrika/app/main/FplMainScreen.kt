package com.fawrika.app.main

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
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
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.fawrika.app.core.designsystem.ErrorView
import com.fawrika.app.core.designsystem.FplCompactTopAppBar
import com.fawrika.app.core.designsystem.FplHomeSkeleton
import com.fawrika.app.core.designsystem.FplTopAppBar
import com.fawrika.app.core.designsystem.NavTab
import com.fawrika.app.core.designsystem.PlayerDetailDialog
import com.fawrika.app.core.designsystem.StadiumBouncerRefreshIndicator
import com.fawrika.app.core.designsystem.StandardBottomNavigationBar
import com.fawrika.app.core.localization.AppLanguage
import com.fawrika.app.core.localization.tr
import com.fawrika.app.core.model.FAVORITES_BOARD_ID
import com.fawrika.app.core.model.GameweekDto
import com.fawrika.app.core.model.PlayerBoardDto
import com.fawrika.app.core.model.PlayerDto
import com.fawrika.app.core.model.SquadDisplayMode
import com.fawrika.app.core.network.FplNativeNetwork
import com.fawrika.app.core.notifications.FplAlertManager
import com.fawrika.app.core.notifications.FplNotificationHelper
import com.fawrika.app.features.account.ManagerAccountScreen
import com.fawrika.app.features.alanejila.AlaNejilaScreen
import com.fawrika.app.features.boards.BoardsScreen
import com.fawrika.app.features.home.HomeScreen
import com.fawrika.app.features.hub.HubScreen
import com.fawrika.app.features.hub.leagues.ManagerSquadBottomSheet
import com.fawrika.app.features.market.MarketScreen
import com.fawrika.app.core.designsystem.FplDarkBg
import com.fawrika.app.core.designsystem.FplGradientTop
import kotlinx.coroutines.flow.merge

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FplMainScreen(
    currentLanguage: AppLanguage,
    onLanguageSelected: (AppLanguage) -> Unit,
    mainVm: MainViewModel = viewModel(),
    userVm: UserDataViewModel = viewModel()
) {
    val context = LocalContext.current
    val main by mainVm.state.collectAsStateWithLifecycle()
    val user by userVm.state.collectAsStateWithLifecycle()
    val playersById = remember(main.players) { main.players.associateBy { it.id } }
    val permissionController = rememberNotificationPermissionController(userVm)

    var currentTab by rememberSaveable { mutableStateOf(NavTab.HOME) }
    var showHomeSquadsPage by rememberSaveable { mutableStateOf(false) }
    var activeMode by rememberSaveable { mutableStateOf(SquadDisplayMode.MY_TEAM) }
    var selectedPlayerId by rememberSaveable { mutableStateOf<Int?>(null) }
    var selectedPlayerBoardId by rememberSaveable { mutableStateOf<String?>(null) }
    var selectedExternalManagerId by rememberSaveable { mutableStateOf<Int?>(null) }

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

    val lifecycleOwner = LocalLifecycleOwner.current
    LaunchedEffect(lifecycleOwner, mainVm) {
        lifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
            mainVm.runLivePolling()
        }
    }

    LaunchedEffect(Unit) {
        merge(mainVm.events, userVm.events).collect { event ->
            when (event) {
                is UiEvent.Toast -> Toast.makeText(context, event.message, Toast.LENGTH_SHORT).show()
                UiEvent.NavigateHome -> currentTab = NavTab.HOME
            }
        }
    }

    LaunchedEffect(
        main.isPrefsLoaded,
        user.isPrefsLoaded,
        main.managerPicks,
        main.savedManagerId,
        user.myTeamNotifications,
        user.watchedPlayerIds
    ) {
        if (!main.isPrefsLoaded || !user.isPrefsLoaded) return@LaunchedEffect
        if (main.savedManagerId == null) {
            if (user.myTeamNotifications || FplAlertManager.getSavedMyTeamIds(context).isNotEmpty()) {
                userVm.clearManagerAlerts()
            }
        } else if (main.managerPicks.isNotEmpty()) {
            userVm.syncMyTeamAlerts(main.managerPicks)
        }
    }

    val favoritesBoardName = tr("اللاعبون المفضلون ❤️", "Favorite Players ❤️")
    val combinedBoards = remember(user.favoriteIds, user.boards, favoritesBoardName) {
        listOf(
            PlayerBoardDto(
                id = FAVORITES_BOARD_ID,
                name = favoritesBoardName,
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
                FplCompactTopAppBar(title = currentTab.localizedLabel(), currentGwName = gwName)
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

                    val pullToRefreshState = rememberPullToRefreshState()
                    var wasRefreshingForOffset by remember { mutableStateOf(false) }
                    var keepDoneSpaceOpen by remember { mutableStateOf(false) }
                    LaunchedEffect(main.isRefreshing) {
                        if (wasRefreshingForOffset && !main.isRefreshing) {
                            keepDoneSpaceOpen = true
                            kotlinx.coroutines.delay(750)
                            keepDoneSpaceOpen = false
                        }
                        wasRefreshingForOffset = main.isRefreshing
                    }

                    val targetContentOffset = when {
                        main.isRefreshing || keepDoneSpaceOpen -> 92.dp
                        else -> (pullToRefreshState.distanceFraction.coerceIn(0f, 1.25f) * 86f).dp
                    }
                    val contentPullOffset by animateDpAsState(
                        targetValue = targetContentOffset,
                        animationSpec = spring(dampingRatio = 0.78f, stiffness = 420f),
                        label = "refreshContentOffset"
                    )

                    PullToRefreshBox(
                        isRefreshing = main.isRefreshing,
                        onRefresh = mainVm::refreshData,
                        state = pullToRefreshState,
                        modifier = Modifier.fillMaxSize(),
                        indicator = {
                            StadiumBouncerRefreshIndicator(
                                isRefreshing = main.isRefreshing,
                                state = pullToRefreshState,
                                modifier = Modifier.align(Alignment.TopCenter)
                            )
                        }
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .offset(y = contentPullOffset)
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
                                    if (clickedManagerId > 0) selectedExternalManagerId = clickedManagerId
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
                                    if (boardId == FAVORITES_BOARD_ID) userVm.toggleFav(playerId)
                                    else userVm.togglePlayerInBoard(boardId, playerId)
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
                                managerPicks = main.managerPicks,
                                managerInfo = main.managerInfo
                            )

                            NavTab.LOGIN -> ManagerAccountScreen(
                                players = main.players,
                                teamsMap = main.teamsMap,
                                watchedPlayerIds = user.watchedPlayerIds,
                                onToggleWatchPlayer = { player ->
                                    permissionController.runWithPermission(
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
                                onLoadManager = { code -> mainVm.loadManager(code, navigateHomeOnSuccess = true) },
                                onClearManager = {
                                    userVm.clearManagerAlerts()
                                    mainVm.clearSavedManager()
                                },
                                onClearAllWatchedPlayers = userVm::clearAllWatchedPlayers,
                                myTeamNotificationsEnabled = user.myTeamNotifications,
                                onToggleMyTeamNotifications = {
                                    val gwId = main.currentGw?.id ?: 1
                                    permissionController.runWithPermission(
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
                                    permissionController.runWithPermission(
                                        isCurrentlyEnabled = user.allPricesNotifications,
                                        pendingAction = PendingNotificationAction.ToggleAllPrices
                                    ) {
                                        userVm.toggleAllPricesNotifications()
                                    }
                                },
                                deadlineAlertsEnabled = user.deadlineNotifications,
                                onToggleDeadlineAlerts = {
                                    permissionController.runWithPermission(
                                        isCurrentlyEnabled = user.deadlineNotifications,
                                        pendingAction = PendingNotificationAction.ToggleDeadline
                                    ) {
                                        userVm.toggleDeadlineNotifications()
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
                permissionController.runWithPermission(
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
                    if (boardId == FAVORITES_BOARD_ID) userVm.toggleFav(p.id)
                    else userVm.togglePlayerInBoard(boardId, p.id)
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