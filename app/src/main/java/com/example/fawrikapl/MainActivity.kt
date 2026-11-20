package com.example.fawrikapl

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.fawrikapl.core.data.FplRepository
import com.example.fawrikapl.core.data.cacheMyTeamIds
import com.example.fawrikapl.core.designsystem.ErrorView
import com.example.fawrikapl.core.designsystem.FloatingTranslucentBottomBar
import com.example.fawrikapl.core.designsystem.FplTopAppBar
import com.example.fawrikapl.core.designsystem.NavTab
import com.example.fawrikapl.core.designsystem.PlayerDetailDialog
import com.example.fawrikapl.core.designsystem.ThemeState
import com.example.fawrikapl.core.model.FixtureDto
import com.example.fawrikapl.core.model.GameweekDto
import com.example.fawrikapl.core.model.ManagerDto
import com.example.fawrikapl.core.model.MatchStatus
import com.example.fawrikapl.core.model.PickDto
import com.example.fawrikapl.core.model.PlayerBoardDto
import com.example.fawrikapl.core.model.PlayerDto
import com.example.fawrikapl.core.model.SquadDisplayMode
import com.example.fawrikapl.core.model.TeamDto
import com.example.fawrikapl.core.network.FplNativeNetwork
import com.example.fawrikapl.core.notification.FplNotificationHelper
import com.example.fawrikapl.core.notification.evaluateAndSendNotifications
import com.example.fawrikapl.features.account.ManagerAccountScreen
import com.example.fawrikapl.features.boards.BoardsScreen
import com.example.fawrikapl.features.alanejila.AlaNejilaScreen
import com.example.fawrikapl.features.home.HomeScreen
import com.example.fawrikapl.features.hub.HubScreen
import com.example.fawrikapl.features.hub.leagues.ManagerSquadBottomSheet
import com.example.fawrikapl.features.market.MarketScreen
import com.example.fawrikapl.ui.theme.FplCyan
import com.example.fawrikapl.ui.theme.FplDarkBg
import com.example.fawrikapl.ui.theme.FplGreen
import com.example.fawrikapl.ui.theme.FplPurple
import com.example.fawrikapl.ui.theme.FplSurface
import com.example.fawrikapl.ui.theme.FplText
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import androidx.core.content.edit
import androidx.core.view.WindowCompat
import com.example.fawrikapl.core.data.FixturesRepository
import com.example.fawrikapl.core.designsystem.AppThemeMode
import com.example.fawrikapl.core.designsystem.FdrPalette
import com.example.fawrikapl.core.designsystem.FplDimens
import com.example.fawrikapl.core.designsystem.FplHomeSkeleton
import com.example.fawrikapl.core.localization.AppLanguage
import com.example.fawrikapl.core.localization.AppLanguageManager
import com.example.fawrikapl.core.localization.ProvideAppLocalization
import com.example.fawrikapl.core.notification.NotificationCoordinator
import com.example.fawrikapl.ui.theme.FplGradientTop
import com.example.fawrikapl.ui.theme.FplPink
import com.example.fawrikapl.ui.theme.FplTypography

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {

        super.onCreate(savedInstanceState)

        enableEdgeToEdge()
        // تحميل الثيم قبل أول frame لتفادي الوميض (الجدولة تتم في FawrikaApp.onCreate)
        ThemeState.init(applicationContext)
        FdrPalette.init(applicationContext)
        setContent {
            val isLight = ThemeState.currentMode == AppThemeMode.LIGHT

            val context = LocalContext.current

            var currentLanguage by remember {
                mutableStateOf(AppLanguageManager.getSavedLanguage(context))
            }

            fun updateAppLanguage(newLanguage: AppLanguage) {
                if (currentLanguage == newLanguage) return
                currentLanguage = newLanguage
                AppLanguageManager.saveLanguage(context, newLanguage)
            }

            val colorScheme = if (isLight) {
                lightColorScheme(
                    primary = FplGreen, secondary = FplCyan, tertiary = FplPink,
                    background = FplDarkBg, surface = FplSurface,
                    onPrimary = FplPurple, onBackground = FplText, onSurface = FplText
                )
            } else {
                darkColorScheme(
                    primary = FplGreen, secondary = FplCyan, tertiary = FplPink,
                    background = FplDarkBg, surface = FplSurface,
                    onPrimary = FplPurple, onBackground = FplText, onSurface = FplText
                )
            }

            // أيقونات شريط الحالة تتبع ثيم التطبيق مش ثيم النظام
            val view = LocalView.current
            SideEffect {
                val window = (view.context as Activity).window
                WindowCompat.getInsetsController(window, view).apply {
                    isAppearanceLightStatusBars = isLight
                    isAppearanceLightNavigationBars = isLight
                }
            }
            ProvideAppLocalization(language = currentLanguage) {
                MaterialTheme(
                    colorScheme = colorScheme,
                    typography = FplTypography
                ) {
                    FplMainScreen(
                        currentLanguage = currentLanguage,
                        onLanguageSelected = { newLang -> updateAppLanguage(newLang) }
                    )
                }
            }
        }
    }

    @OptIn(ExperimentalMaterial3Api::class)
    @Composable
    fun FplMainScreen(
        currentLanguage: AppLanguage,
        onLanguageSelected: (AppLanguage) -> Unit
    ) {

        val context = LocalContext.current
        val prefs = remember { context.getSharedPreferences("fpl_prefs", Context.MODE_PRIVATE) }
        val scope = rememberCoroutineScope()

        val repository = remember { FplRepository(context) }

        // --- Application Global State ---
        var isLoading by remember { mutableStateOf(true) }
        var errorMessage by remember { mutableStateOf<String?>(null) }
        var players by remember { mutableStateOf<List<PlayerDto>>(emptyList()) }
        val playersById = remember(players) { players.associateBy { it.id } }
        var teamsMap by remember { mutableStateOf(mapOf<Int, TeamDto>()) }
        var currentGw by remember { mutableStateOf<GameweekDto?>(null) }
        var teamStatuses by remember { mutableStateOf(mapOf<Int, MatchStatus>()) }

        var activeMode by remember { mutableStateOf(SquadDisplayMode.MY_TEAM) }
        var showHomeSquadsPage by rememberSaveable { mutableStateOf(false) }

        var allUpcomingFixtures by remember {
            mutableStateOf<List<FixtureDto>>(emptyList())
        }

        // --- Navigation & UI State ---
        var currentTab by rememberSaveable { mutableStateOf(NavTab.HOME) }
        var selectedPlayerForSheet by remember { mutableStateOf<PlayerDto?>(null) }
        var selectedExternalManagerId by remember { mutableStateOf<Int?>(null) }

        // --- User (Manager) State ---
        var favoriteIds by remember {
            val savedFavStrings =
                prefs.getStringSet("favorite_player_ids", emptySet()) ?: emptySet()
            val initialFavs = savedFavStrings.mapNotNull { it.toIntOrNull() }.toSet()
            mutableStateOf(initialFavs)
        }
        var savedManagerId by remember {
            mutableStateOf(prefs.getInt("saved_manager_id", -1).takeIf { it > 0 })
        }
        var managerInfo by remember { mutableStateOf<ManagerDto?>(null) }
        var managerPicks by remember { mutableStateOf<List<PickDto>>(emptyList()) }
        var selectedSquadMode by remember {
            mutableStateOf(if (savedManagerId != null) SquadDisplayMode.MY_TEAM else SquadDisplayMode.DREAM_TEAM)
        }
        var isManagerLoading by remember { mutableStateOf(false) }
        var managerError by remember { mutableStateOf<String?>(null) }

        val gson = remember { Gson() }

        var playerBoards by remember {
            val json = prefs.getString("saved_player_boards", null)
            val initialBoards: List<PlayerBoardDto> =
                if (json != null) {
                    try {
                        val type = object : TypeToken<List<PlayerBoardDto>>() {}.type
                        gson.fromJson(json, type)
                    } catch (_: Exception) {
                        emptyList()
                    }
                } else {
                    listOf(
                        PlayerBoardDto("captains", "Captain Picks"),
                        PlayerBoardDto("differentials", "Differentials"),
                        PlayerBoardDto("watchlist", "GW Targets")
                    )
                }
            mutableStateOf(initialBoards)
        }

        fun saveBoards(updated: List<PlayerBoardDto>) {
            playerBoards = updated
            prefs.edit { putString("saved_player_boards", gson.toJson(updated)) }
        }

        fun createBoard(name: String) {
            val newBoard = PlayerBoardDto(
                id = System.currentTimeMillis().toString(),
                name = name
            )
            saveBoards(playerBoards + newBoard)
        }

        fun deleteBoard(boardId: String) {
            saveBoards(playerBoards.filterNot { it.id == boardId })
        }

        fun togglePlayerInBoard(boardId: String, playerId: Int) {
            val updated = playerBoards.map { board ->
                if (board.id == boardId) {
                    val newIds = if (board.playerIds.contains(playerId)) {
                        board.playerIds - playerId
                    } else {
                        board.playerIds + playerId
                    }
                    board.copy(playerIds = newIds)
                } else board
            }
            saveBoards(updated)
        }

        fun toggleFav(id: Int) {
            val updatedFavs = if (favoriteIds.contains(id)) favoriteIds - id else favoriteIds + id
            favoriteIds = updatedFavs
            val stringSet = updatedFavs.map { it.toString() }.toSet()
            prefs.edit { putStringSet("favorite_player_ids", stringSet) }
            if (updatedFavs.isNotEmpty()) {
                FplNotificationHelper.schedulePeriodicChecks(context)
            }
        }

        // --- Notifications State & Functions ---
        val notificationPermissionLauncher = rememberLauncherForActivityResult(
            contract = ActivityResultContracts.RequestPermission()
        ) { _ -> }

        fun ensureNotificationPermission() {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                if (ContextCompat.checkSelfPermission(
                        context,
                        Manifest.permission.POST_NOTIFICATIONS
                    ) != PackageManager.PERMISSION_GRANTED
                ) {
                    notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
            }
        }

        var watchedPlayerIds by remember {
            val saved = prefs.getStringSet("watched_player_ids", emptySet()) ?: emptySet()
            mutableStateOf(saved.mapNotNull { it.toIntOrNull() }.toSet())
        }

        var myTeamNotificationsEnabled by remember {
            mutableStateOf(prefs.getBoolean("notify_my_team_enabled", false))
        }

        var allPricesNotificationsEnabled by remember {
            mutableStateOf(prefs.getBoolean("notify_all_prices_enabled", false))
        }

        var deadlineNotificationsEnabled by remember {
            mutableStateOf(prefs.getBoolean("notify_deadline_enabled", false))
        }

        fun toggleDeadlineNotifications() {
            ensureNotificationPermission()
            val newState = !deadlineNotificationsEnabled
            deadlineNotificationsEnabled = newState
            prefs.edit { putBoolean("notify_deadline_enabled", newState) }
            if (newState) {
                FplNotificationHelper.schedulePeriodicChecks(context)
                FplNotificationHelper.scheduleDeadlineReminderCheck(context)
                FplNotificationHelper.triggerImmediateCheck(context)
                Toast.makeText(
                    context,
                    "تم تفعيل تنبيه الديدلاين (قبل إغلاق الجولة بساعة) ⏰",
                    Toast.LENGTH_SHORT
                ).show()
            } else {
                Toast.makeText(context, "تم إيقاف تنبيه الديدلاين", Toast.LENGTH_SHORT).show()
            }
        }

        fun toggleAllPricesNotifications() {
            ensureNotificationPermission()
            val newState = !allPricesNotificationsEnabled
            allPricesNotificationsEnabled = newState
            prefs.edit { putBoolean("notify_all_prices_enabled", newState) }
            if (newState) {
                FplNotificationHelper.schedulePeriodicChecks(context)
                Toast.makeText(context, "تم تفعيل ملخص تغيرات الأسعار 💰", Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(context, "تم إيقاف ملخص تغيرات الأسعار", Toast.LENGTH_SHORT).show()
            }
        }

        fun toggleWatchPlayer(player: PlayerDto) {
            ensureNotificationPermission()
            val isAdding = !watchedPlayerIds.contains(player.id)
            val updated =
                if (isAdding) watchedPlayerIds + player.id else watchedPlayerIds - player.id
            watchedPlayerIds = updated
            prefs.edit { putStringSet("watched_player_ids", updated.map { it.toString() }.toSet()) }

            if (isAdding) {
                val snapshotPlayers = players
                scope.launch(Dispatchers.Default) {
                    evaluateAndSendNotifications(
                        context = context,
                        freshPlayers = snapshotPlayers,
                        myTeamIds = emptySet(),
                        watchedIds = setOf(player.id),
                        trackAllPlayersPrices = false
                    )
                }
                FplNotificationHelper.schedulePeriodicChecks(context)
                val msg = if (player.news.isNotBlank()) {
                    "تم تفعيل الإشعارات لـ ${player.name}! سنخبرك فور تعافيه وعودته للملاعب 🔔"
                } else {
                    "تم تفعيل إشعارات النقاط والحالة لـ ${player.name} 🔔"
                }
                Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(context, "تم إيقاف إشعارات ${player.name}", Toast.LENGTH_SHORT)
                    .show()
            }
        }

        fun toggleMyTeamNotifications() {
            ensureNotificationPermission()
            val newState = !myTeamNotificationsEnabled
            myTeamNotificationsEnabled = newState
            prefs.edit { putBoolean("notify_my_team_enabled", newState) }

            if (newState) {
                val snapshotPlayers = players
                val teamIds = managerPicks.map { it.playerId }.toSet()
                val watchedSnapshot = watchedPlayerIds
                managerInfo?.let { mgr ->
                    cacheMyTeamIds(context, mgr.id, currentGw?.id ?: 1, managerPicks)
                }
                scope.launch(Dispatchers.Default) {
                    evaluateAndSendNotifications(
                        context = context,
                        freshPlayers = snapshotPlayers,
                        myTeamIds = teamIds,
                        watchedIds = watchedSnapshot,
                        trackAllPlayersPrices = false
                    )
                }
                FplNotificationHelper.schedulePeriodicChecks(context)
                FplNotificationHelper.sendNotification(
                    context,
                    "🔔 تم تفعيل إشعارات فريقك (${managerInfo?.teamName ?: "My Team"})",
                    "سيصلك إشعار فوري عند تسجيل أي لاعب في فريقك لهدف أو أسيست أو بونص أو عند تعرضه لإصابة!"
                )
            } else {
                Toast.makeText(context, "تم إيقاف إشعارات الفريق", Toast.LENGTH_SHORT).show()
            }
        }

        // --- Data Loading Functions ---
        fun loadInitialData() {
            scope.launch {
                errorMessage = null


                val cachedData = try {
                    repository.getCachedBootstrap()
                } catch (_: Exception) {
                    null
                }

                if (cachedData != null) {
                    players = cachedData.first
                    teamsMap = cachedData.second
                    currentGw = cachedData.third
                    isLoading = false

                    if (repository.isBootstrapCacheFresh(10)) {
                        val gwId = cachedData.third?.id ?: 1
                        val (statuses, upcoming) = FplNativeNetwork.fetchFixturesBundle(gwId)
                        teamStatuses = statuses
                        allUpcomingFixtures = upcoming

                        val storedId = savedManagerId
                        if (storedId != null && managerInfo == null) {
                            try {
                                val (mgr, picks) = FplNativeNetwork.fetchManagerAndPicks(
                                    storedId,
                                    gwId
                                )
                                managerInfo = mgr
                                managerPicks = picks
                                cacheMyTeamIds(context, storedId, gwId, picks)
                            } catch (e: CancellationException) {
                                throw e
                            } catch (_: Exception) {
                            }
                        }
                        return@launch
                    }
                } else {
                    isLoading = true
                }


                try {
                    val (freshPlayers, freshTeams, freshGw) = repository.refreshBootstrapFromNetwork()
                    players = freshPlayers
                    teamsMap = freshTeams
                    currentGw = freshGw
                    isLoading = false

                    val (statuses, upcoming) = FplNativeNetwork.fetchFixturesBundle(
                        freshGw?.id ?: 1
                    )
                    teamStatuses = statuses
                    allUpcomingFixtures = upcoming

                    val storedId = savedManagerId
                    if (storedId != null) {
                        try {
                            val (mgr, picks) = FplNativeNetwork.fetchManagerAndPicks(
                                storedId,
                                freshGw?.id ?: 1
                            )
                            managerInfo = mgr
                            managerPicks = picks
                            cacheMyTeamIds(context, storedId, freshGw?.id ?: 1, picks)
                            if (picks.isNotEmpty()) {
                                selectedSquadMode = SquadDisplayMode.MY_TEAM
                            }
                        } catch (e: CancellationException) {
                            throw e
                        } catch (_: Exception) {
                        }
                    }

                    NotificationCoordinator.evaluate(
                        context = context,
                        players = freshPlayers,
                        currentGwId = freshGw?.id ?: 1,
                        fetchMissingTeamIds = false
                    )

                    // جدولة فحص الإشعارات إذا كانت مفعلة
                    if (myTeamNotificationsEnabled || watchedPlayerIds.isNotEmpty()) {
                        FplNotificationHelper.schedulePeriodicChecks(context)
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    e.printStackTrace()
                    isLoading = false
                    if (players.isEmpty()) {
                        errorMessage =
                            "Connection failed: ${e.localizedMessage ?: e.javaClass.simpleName}\nCheck that you have an internet connection"
                    }
                }
            }
        }

        var isRefreshing by remember { mutableStateOf(false) }

        fun refreshData() {
            scope.launch {
                isRefreshing = true
                try {
                    FixturesRepository.invalidate()   // ⟵ سطر جديد: الـ pull-to-refresh يجيب بيانات طازجة
                    val (p, t, gw) = repository.refreshBootstrapFromNetwork()
                    players = p
                    teamsMap = t
                    currentGw = gw
                    val gwId = gw?.id ?: 1
                    val (statuses, upcoming) = FplNativeNetwork.fetchFixturesBundle(gwId)
                    teamStatuses = statuses
                    allUpcomingFixtures = upcoming
                    savedManagerId?.let { id ->
                        try {
                            val (mgr, picks) = FplNativeNetwork.fetchManagerAndPicks(id, gwId)
                            managerInfo = mgr
                            managerPicks = picks
                        } catch (e: CancellationException) {
                            throw e
                        } catch (_: Exception) {
                        }
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    Toast.makeText(context, "تعذر التحديث، تحقق من الاتصال", Toast.LENGTH_SHORT)
                        .show()
                } finally {
                    isRefreshing = false
                }
            }
        }

        fun loadManager(codeText: String, navigateHomeOnSuccess: Boolean = true) {
            val id = codeText.trim().toIntOrNull()
            if (id == null || id <= 0) {
                managerError = "Please enter a valid team code using English numerals."
                return
            }
            scope.launch {
                isManagerLoading = true
                managerError = null
                try {
                    val (mgr, picks) = FplNativeNetwork.fetchManagerAndPicks(id, currentGw?.id ?: 1)

                    prefs.edit { putInt("saved_manager_id", id) }
                    savedManagerId = id
                    managerInfo = mgr
                    managerPicks = picks
                    cacheMyTeamIds(context, id, currentGw?.id ?: 1, picks)
                    isManagerLoading = false
                    if (picks.isNotEmpty()) {
                        selectedSquadMode = SquadDisplayMode.MY_TEAM
                    }
                    if (navigateHomeOnSuccess) {
                        currentTab = NavTab.HOME
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    e.printStackTrace()
                    isManagerLoading = false
                    managerError = "No team with this code was found ($id)"
                }
            }
        }

        fun clearSavedManager() {
            prefs.edit { remove("saved_manager_id") }
            savedManagerId = null
            managerInfo = null
            managerPicks = emptyList()
            managerError = null
            selectedSquadMode = SquadDisplayMode.DREAM_TEAM
        }

        LaunchedEffect(Unit) {
            loadInitialData()
            // صلاحية الإشعارات بتتطلب عند تفعيل أي تنبيه (مش عند أول فتح للتطبيق)
        }

        // --- Main UI Content ---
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
                FplTopAppBar(currentGwName = currentGw?.name ?: "FPL Hub")

                if (isLoading) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        FplHomeSkeleton()
                    }
                } else if (errorMessage != null) {
                    ErrorView(message = errorMessage!!, onRetry = { loadInitialData() })
                } else {
                    Box(modifier = Modifier.weight(1f)) {

                        BackHandler(enabled = currentTab == NavTab.MARKET) {
                            currentTab = NavTab.HOME
                        }
                        PullToRefreshBox(
                            isRefreshing = isRefreshing,
                            onRefresh = { refreshData() },
                            modifier = Modifier.fillMaxSize()
                        ) {
                            when (currentTab) {
                                NavTab.HOME -> HomeScreen(
                                    players = players,
                                    teamsMap = teamsMap,
                                    teamStatuses = teamStatuses,
                                    currentGw = currentGw,
                                    managerInfo = managerInfo,
                                    managerPicks = managerPicks,
                                    activeMode = activeMode,
                                    showSquadsPage = showHomeSquadsPage,
                                    onShowSquadsPageChange = { showHomeSquadsPage = it },
                                    onSelectMode = { activeMode = it },
                                    onGoToAccount = { currentTab = NavTab.LOGIN },
                                    onSearchClick = { currentTab = NavTab.MARKET },
                                    onPlayerClick = { selectedPlayerForSheet = it },
                                    onHighestManagerClick = { highestId ->
                                        if (highestId > 0) {
                                            selectedExternalManagerId = highestId
                                        }
                                    }
                                )

                                NavTab.HUB -> HubScreen(
                                    players = players,
                                    teamsMap = teamsMap,
                                    upcomingFixtures = allUpcomingFixtures,
                                    managerInfo = managerInfo,
                                    onGoToAccount = { currentTab = NavTab.LOGIN },
                                    onLeagueClick = { clickedManagerId ->
                                        if (clickedManagerId > 0) {
                                            selectedExternalManagerId = clickedManagerId
                                        }
                                    },
                                    onPlayerClick = { selectedPlayerForSheet = it }
                                )

                                NavTab.BOARDS -> {
                                    val favoritesBoard = PlayerBoardDto(
                                        id = "board_favorites",
                                        name = "Favorite Players \u2764\uFE0F",
                                        playerIds = favoriteIds.toList()
                                    )
                                    val combinedBoards = listOf(favoritesBoard) + playerBoards

                                    BoardsScreen(
                                        boards = combinedBoards,
                                        players = players,
                                        teamsMap = teamsMap,
                                        favoriteIds = favoriteIds,
                                        onToggleFav = { toggleFav(it) },
                                        onCreateBoard = { createBoard(it) },
                                        onDeleteBoard = { boardId ->
                                            if (boardId != "board_favorites") {
                                                deleteBoard(boardId)
                                            }
                                        },
                                        onTogglePlayerInBoard = { boardId, playerId ->
                                            if (boardId == "board_favorites") {
                                                toggleFav(playerId)
                                            } else {
                                                togglePlayerInBoard(boardId, playerId)
                                            }
                                        },
                                        onPlayerClick = { selectedPlayerForSheet = it }
                                    )
                                }

                                NavTab.PITCH -> AlaNejilaScreen(
                                    players = players,
                                    teamsMap = teamsMap,
                                    currentGwId = currentGw?.id ?: 1,
                                    teamStatuses = teamStatuses,
                                    upcomingFixtures = allUpcomingFixtures,
                                    onPlayerDetailsClick = { clickedPlayer ->
                                        selectedPlayerForSheet = clickedPlayer
                                    }
                                )

                                NavTab.MARKET -> {
                                    MarketScreen(
                                        players = players,
                                        teamsMap = teamsMap,
                                        onPlayerClick = { selectedPlayerForSheet = it }
                                    )
                                }

                                NavTab.LOGIN -> {
                                    ManagerAccountScreen(
                                        savedManagerId = savedManagerId,
                                        managerInfo = managerInfo,
                                        isManagerLoading = isManagerLoading,
                                        managerError = managerError,
                                        myTeamNotificationsEnabled = myTeamNotificationsEnabled,
                                        onToggleMyTeamNotifications = { toggleMyTeamNotifications() },
                                        priceAlertsEnabled = allPricesNotificationsEnabled,
                                        onTogglePriceAlerts = { toggleAllPricesNotifications() },
                                        deadlineAlertsEnabled = deadlineNotificationsEnabled,
                                        onToggleDeadlineAlerts = { toggleDeadlineNotifications() },
                                        currentLanguage = currentLanguage,
                                        onLanguageSelected = onLanguageSelected,
                                        onLoadManager = { code ->
                                            loadManager(
                                                code,
                                                navigateHomeOnSuccess = true
                                            )
                                        },
                                        onClearManager = { clearSavedManager() },
                                        onGoToMyTeamPitch = {
                                            activeMode = SquadDisplayMode.MY_TEAM
                                            showHomeSquadsPage = true
                                            currentTab = NavTab.HOME
                                        }
                                    )
                                }

                                else -> HomeScreen(
                                    players = players,
                                    teamsMap = teamsMap,
                                    teamStatuses = teamStatuses,
                                    currentGw = currentGw,
                                    managerInfo = managerInfo,
                                    showSquadsPage = showHomeSquadsPage,
                                    onShowSquadsPageChange = { showHomeSquadsPage = it },
                                    managerPicks = managerPicks,
                                    activeMode = activeMode,
                                    onSelectMode = { activeMode = it },
                                    onGoToAccount = { currentTab = NavTab.LOGIN },
                                    onSearchClick = { currentTab = NavTab.MARKET },
                                    onPlayerClick = { selectedPlayerForSheet = it }
                                )
                            }
                        }
                    }
                }
            }

            FloatingTranslucentBottomBar(
                currentTab = currentTab,
                onTabSelected = { targetTab ->
                    if (targetTab == NavTab.HOME) {
                        showHomeSquadsPage = false
                    }
                    currentTab = targetTab
                },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(horizontal = 24.dp, vertical = FplDimens.BottomBarMargin)
            )

            selectedPlayerForSheet?.let { player ->
                val teamUpcoming = remember(player.teamId, allUpcomingFixtures, teamsMap) {
                    FplNativeNetwork.getNextFixturesForTeam(
                        player.teamId,
                        allUpcomingFixtures,
                        teamsMap
                    )
                }

                PlayerDetailDialog(
                    player = player,
                    teamName = teamsMap[player.teamId]?.name ?: "",
                    teamsMap = teamsMap,
                    isFavorite = favoriteIds.contains(player.id),
                    isNotificationEnabled = watchedPlayerIds.contains(player.id),
                    upcomingFixtures = teamUpcoming,
                    boards = playerBoards,
                    onTogglePlayerInBoard = { boardId, playerId ->
                        togglePlayerInBoard(boardId, playerId)
                    },
                    onToggleFavorite = { toggleFav(player.id) },
                    onToggleNotification = { toggleWatchPlayer(player) },
                    onDismiss = { selectedPlayerForSheet = null }
                )
            }

            selectedExternalManagerId?.let { targetManagerId ->
                ManagerSquadBottomSheet(
                    managerId = targetManagerId,
                    currentGw = currentGw,
                    players = players,
                    teamsMap = teamsMap,
                    playersById = playersById,
                    teamStatuses = teamStatuses,
                    onDismiss = { selectedExternalManagerId = null },
                    onPlayerClick = { player ->
                        selectedPlayerForSheet = player
                    }
                )
            }
        }
    }
}
