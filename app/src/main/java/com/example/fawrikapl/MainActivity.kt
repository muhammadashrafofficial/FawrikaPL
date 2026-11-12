package com.example.fawrikapl

import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.fawrikapl.core.designsystem.ErrorView
import com.example.fawrikapl.core.designsystem.FloatingTranslucentBottomBar
import com.example.fawrikapl.core.designsystem.FplTopAppBar
import com.example.fawrikapl.core.designsystem.NavTab
import com.example.fawrikapl.core.designsystem.PlayerDetailDialog
import com.example.fawrikapl.core.model.GameweekDto
import com.example.fawrikapl.core.model.ManagerDto
import com.example.fawrikapl.core.model.MatchStatus
import com.example.fawrikapl.core.model.PickDto
import com.example.fawrikapl.core.model.PlayerDto
import com.example.fawrikapl.core.model.SquadDisplayMode
import com.example.fawrikapl.core.model.TeamDto
import com.example.fawrikapl.core.network.FplNativeNetwork
import com.example.fawrikapl.core.network.FplNotificationHelper
import com.example.fawrikapl.core.network.evaluateAndSendNotifications
import com.example.fawrikapl.features.account.ManagerAccountScreen
import com.example.fawrikapl.features.boards.BoardsScreen
import com.example.fawrikapl.features.draft.PitchDraftScreen
import com.example.fawrikapl.features.home.HomeScreen
import com.example.fawrikapl.features.hub.HubScreen
import com.example.fawrikapl.features.leagues.ManagerSquadBottomSheet
import com.example.fawrikapl.features.market.MarketScreen
import com.example.fawrikapl.ui.theme.FplCyan
import com.example.fawrikapl.ui.theme.FplDarkBg
import com.example.fawrikapl.ui.theme.FplGreen
import com.example.fawrikapl.ui.theme.FplPurple
import com.example.fawrikapl.ui.theme.FplSurface
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch


class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MaterialTheme(
                colorScheme = darkColorScheme(
                    primary = FplGreen,
                    secondary = FplCyan,
                    background = FplDarkBg,
                    surface = FplSurface
                )
            ) {
                FplMainScreen()
            }
        }
    }
}

@Composable
fun FplMainScreen() {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("fpl_prefs", Context.MODE_PRIVATE) }
    val scope = rememberCoroutineScope()

    val repository = remember { com.example.fawrikapl.core.database.FplRepository(context) }
    // --- Application Global State ---
    var isLoading by remember { mutableStateOf(true) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var players by remember { mutableStateOf<List<PlayerDto>>(emptyList()) }
    var teamsMap by remember { mutableStateOf(mapOf<Int, TeamDto>()) }
    var currentGw by remember { mutableStateOf<GameweekDto?>(null) }
    var teamStatuses by remember { mutableStateOf(mapOf<Int, MatchStatus>()) }

    var isPitchExitLocked by remember { mutableStateOf(false) }
    var pitchLockMessage by remember { mutableStateOf<String?>(null) }

    var activeMode by remember { mutableStateOf(SquadDisplayMode.MY_TEAM) }
    var selectedPlayer by remember { mutableStateOf<PlayerDto?>(null) }

    var allUpcomingFixtures by remember {
        mutableStateOf<List<com.example.fawrikapl.core.model.FixtureDto>>(
            emptyList()
        )
    }

    // --- Navigation & UI State ---
    var currentTab by remember { mutableStateOf(NavTab.HOME) }
    var selectedPlayerForSheet by remember { mutableStateOf<PlayerDto?>(null) }
    var selectedExternalManagerId by remember { mutableStateOf<Int?>(null) }

    // --- User (Manager) State ---
    var favoriteIds by remember {
        val savedFavStrings = prefs.getStringSet("favorite_player_ids", emptySet()) ?: emptySet()
        val initialFavs = savedFavStrings.mapNotNull { it.toIntOrNull() }.toSet()
        mutableStateOf(initialFavs)
    }


    var savedManagerId by remember {
        mutableStateOf(prefs.getInt("saved_manager_id", -1).takeIf { it > 0 })
    }
    var managerInfo by remember { mutableStateOf<ManagerDto?>(null) }
    var managerPicks by remember { mutableStateOf<List<PickDto>>(emptyList()) }

    fun toggleFav(id: Int) {
        val updatedFavs = if (favoriteIds.contains(id)) favoriteIds - id else favoriteIds + id
        favoriteIds = updatedFavs
        val stringSet = updatedFavs.map { it.toString() }.toSet()
        prefs.edit().putStringSet("favorite_player_ids", stringSet).apply()
    }

    // --- ضع كود الإشعارات هنا بعد تعريف managerInfo و managerPicks ---
    val notificationPermissionLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
        contract = androidx.activity.result.contract.ActivityResultContracts.RequestPermission()
    ) { _ -> }

    fun ensureNotificationPermission() {
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
            if (androidx.core.content.ContextCompat.checkSelfPermission(
                    context,
                    android.Manifest.permission.POST_NOTIFICATIONS
                ) != android.content.pm.PackageManager.PERMISSION_GRANTED
            ) {
                notificationPermissionLauncher.launch(android.Manifest.permission.POST_NOTIFICATIONS)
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

    fun toggleWatchPlayer(player: PlayerDto) {
        ensureNotificationPermission()
        val isAdding = !watchedPlayerIds.contains(player.id)
        val updated = if (isAdding) watchedPlayerIds + player.id else watchedPlayerIds - player.id
        watchedPlayerIds = updated
        prefs.edit().putStringSet("watched_player_ids", updated.map { it.toString() }.toSet()).apply()

        if (isAdding) {
            com.example.fawrikapl.core.network.evaluateAndSendNotifications(
                context = context,
                freshPlayers = players,
                myTeamIds = emptySet(),
                watchedIds = setOf(player.id)
            )
            com.example.fawrikapl.core.network.FplNotificationHelper.schedulePeriodicChecks(context)
            val msg = if (player.news.isNotBlank()) {
                "تم تفعيل الإشعارات لـ ${player.name}! سنخبرك فور تعافيه وعودته للملاعب 🔔"
            } else {
                "تم تفعيل إشعارات النقاط والحالة لـ ${player.name} 🔔"
            }
            android.widget.Toast.makeText(context, msg, android.widget.Toast.LENGTH_SHORT).show()
        } else {
            android.widget.Toast.makeText(context, "تم إيقاف إشعارات ${player.name}", android.widget.Toast.LENGTH_SHORT).show()
        }
    }

    fun toggleMyTeamNotifications() {
        ensureNotificationPermission()
        val newState = !myTeamNotificationsEnabled
        myTeamNotificationsEnabled = newState
        prefs.edit().putBoolean("notify_my_team_enabled", newState).apply()

        if (newState) {
            com.example.fawrikapl.core.network.evaluateAndSendNotifications(
                context = context,
                freshPlayers = players,
                myTeamIds = managerPicks.map { it.playerId }.toSet(),
                watchedIds = watchedPlayerIds
            )
            com.example.fawrikapl.core.network.FplNotificationHelper.schedulePeriodicChecks(context)
            com.example.fawrikapl.core.network.FplNotificationHelper.sendNotification(
                context,
                "🔔 تم تفعيل إشعارات فريقك (${managerInfo?.teamName ?: "My Team"})",
                "سيصلك إشعار فوري عند تسجيل أي لاعب في فريقك لهدف أو أسيست أو بونص أو عند تعرضه لإصابة!"
            )
        } else {
            android.widget.Toast.makeText(context, "تم إيقاف إشعارات الفريق", android.widget.Toast.LENGTH_SHORT).show()
        }
    }

    var selectedSquadMode by remember {
        mutableStateOf(if (savedManagerId != null) SquadDisplayMode.MY_TEAM else SquadDisplayMode.DREAM_TEAM)
    }
    var isManagerLoading by remember { mutableStateOf(false) }
    var managerError by remember { mutableStateOf<String?>(null) }

    val gson = remember { com.google.gson.Gson() }

    var playerBoards by remember {
        val json = prefs.getString("saved_player_boards", null)
        val initialBoards: List<com.example.fawrikapl.core.model.PlayerBoardDto> =
            if (json != null) {
                try {
                    val type = object :
                        com.google.gson.reflect.TypeToken<List<com.example.fawrikapl.core.model.PlayerBoardDto>>() {}.type
                    gson.fromJson(json, type)
                } catch (_: Exception) {
                    emptyList()
                }
            } else {
                // مجموعات افتراضية جاهزة عند فتح التطبيق لأول مرة
                listOf(
                    com.example.fawrikapl.core.model.PlayerBoardDto("captains", "Captain Picks"),
                    com.example.fawrikapl.core.model.PlayerBoardDto(
                        "differentials",
                        "Differentials"
                    ),
                    com.example.fawrikapl.core.model.PlayerBoardDto("watchlist", "GW Targets")
                )
            }
        mutableStateOf(initialBoards)
    }

    fun saveBoards(updated: List<com.example.fawrikapl.core.model.PlayerBoardDto>) {
        playerBoards = updated
        prefs.edit().putString("saved_player_boards", gson.toJson(updated)).apply()
    }

    fun createBoard(name: String) {
        val newBoard = com.example.fawrikapl.core.model.PlayerBoardDto(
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

    // --- Functions ---
    fun loadInitialData() {
        scope.launch {
            errorMessage = null

            // خطوة أ: فحص الذاكرة المحلية أولاً لفتح التطبيق فوراً!
            val cachedData = try {
                repository.getCachedBootstrap()
            } catch (_: Exception) {
                null
            }

            if (cachedData != null) {
                players = cachedData.first
                teamsMap = cachedData.second
                currentGw = cachedData.third
                isLoading = false // إخفاء شاشة التحميل فوراً لأن البيانات جاهزة!
            } else {
                isLoading = true // إظهار التحميل فقط لو كانت أول مرة يفتح فيها التطبيق
            }

            // خطوة ب: تحديث البيانات من السيرفر في الخلفية
            try {
                val (freshPlayers, freshTeams, freshGw) = repository.refreshBootstrapFromNetwork()
                players = freshPlayers
                teamsMap = freshTeams
                currentGw = freshGw
                isLoading = false

                teamStatuses = FplNativeNetwork.fetchTeamMatchStatuses(freshGw?.id ?: 1)

                allUpcomingFixtures = FplNativeNetwork.fetchAllUpcomingFixtures()

                val storedId = savedManagerId
                if (storedId != null) {
                    try {
                        val (mgr, picks) = FplNativeNetwork.fetchManagerAndPicks(
                            storedId,
                            freshGw?.id ?: 1
                        )
                        managerInfo = mgr
                        managerPicks = picks
                        if (picks.isNotEmpty()) {
                            selectedSquadMode = SquadDisplayMode.MY_TEAM
                        }
                    } catch (e: kotlinx.coroutines.CancellationException) {
                        throw e
                    } catch (_: Exception) {
                    }
                }
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                e.printStackTrace()
                isLoading = false
                // لا نظهر شاشة الخطأ إلا إذا لم يكن لدينا أي بيانات محفوظة محلياً
                if (players.isEmpty()) {
                    errorMessage =
                        "Connection failed: ${e.localizedMessage ?: e.javaClass.simpleName}\nCheck that you have an internet connection"
                }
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

                prefs.edit().putInt("saved_manager_id", id).apply()
                savedManagerId = id
                managerInfo = mgr
                managerPicks = picks
                isManagerLoading = false
                if (picks.isNotEmpty()) {
                    selectedSquadMode = SquadDisplayMode.MY_TEAM
                }
                if (navigateHomeOnSuccess) {
                    currentTab = NavTab.HOME
                }
            } catch (e: CancellationException) {
                throw e // Best Practice
            } catch (e: Exception) {
                e.printStackTrace()
                isManagerLoading = false
                managerError = "No team with this code was found ($id)"
            }
        }
    }

    fun clearSavedManager() {
        prefs.edit().remove("saved_manager_id").apply()
        savedManagerId = null
        managerInfo = null
        managerPicks = emptyList()
        managerError = null
        selectedSquadMode = SquadDisplayMode.DREAM_TEAM
    }


    LaunchedEffect(Unit) {
        loadInitialData()
    }

    // --- Main UI Content ---
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(colors = listOf(FplPurple, FplDarkBg)))
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            FplTopAppBar(currentGwName = currentGw?.name ?: "FPL Hub")

            if (isLoading) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = FplGreen)
                }
            } else if (errorMessage != null) {
                ErrorView(message = errorMessage!!, onRetry = { loadInitialData() })
            } else {
                Box(modifier = Modifier.weight(1f)) {

                    BackHandler(enabled = currentTab == NavTab.MARKET) {
                        currentTab = NavTab.HOME
                    }

                    when (currentTab) {
                        NavTab.HOME -> HomeScreen(
                            players = players,
                            teamsMap = teamsMap,
                            teamStatuses = teamStatuses,
                            currentGw = currentGw,
                            managerInfo = managerInfo,
                            managerPicks = managerPicks,
                            activeMode = activeMode,
                            myTeamNotificationsEnabled = myTeamNotificationsEnabled,
                            onToggleMyTeamNotifications = { toggleMyTeamNotifications() },
                            onSelectMode = { activeMode = it },
                            onGoToAccount = { currentTab = NavTab.LOGIN },
                            onSearchClick = { currentTab = NavTab.MARKET },
                            onPlayerClick = { selectedPlayerForSheet = it }
                        )

                        NavTab.HUB -> HubScreen(
                            players = players,
                            teamsMap = teamsMap,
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
                            val favoritesBoard = com.example.fawrikapl.core.model.PlayerBoardDto(
                                id = "board_favorites",
                                name = "Favorite Players \u2764\uFE0F", // إضافة قلب بجانب الاسم لتمييزها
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
                                        toggleFav(playerId) // التعديل في هذه المجموعة يعكس فوراً على المفضلة العامة
                                    } else {
                                        togglePlayerInBoard(boardId, playerId)
                                    }
                                },
                                onPlayerClick = { selectedPlayerForSheet = it }
                            )
                        }

                        NavTab.PITCH -> PitchDraftScreen(
                            players = players,
                            teamsMap = teamsMap,
                            currentGwId = currentGw?.id ?: 1,
                            onLockNavigationChange = { locked, message ->
                                isPitchExitLocked = locked
                                pitchLockMessage = message
                            },
                            onPlayerDetailsClick = { clickedPlayer ->
                                selectedPlayer = clickedPlayer // <-- يفتح PlayerDetailDialog مع الـ FDR
                            }
                        )
                        NavTab.MARKET -> {
                            MarketScreen(
                                players = players,
                                teamsMap = teamsMap,
                                onPlayerClick = { selectedPlayerForSheet = it}
                            )
                        }

                        NavTab.LOGIN -> {
                            ManagerAccountScreen(
                                savedManagerId = savedManagerId,
                                managerInfo = managerInfo,
                                isManagerLoading = isManagerLoading,
                                managerError = managerError,
                                onLoadManager = { code ->
                                    loadManager(
                                        code,
                                        navigateHomeOnSuccess = true
                                    )
                                },
                                onClearManager = { clearSavedManager() },
                                onGoToMyTeamPitch = {
                                    selectedSquadMode = SquadDisplayMode.MY_TEAM
                                    currentTab = NavTab.HOME
                                },
                            )
                    }
                    else ->
                    HomeScreen(
                        players = players,
                        teamsMap = teamsMap,
                        teamStatuses = teamStatuses,
                        currentGw = currentGw,
                        managerInfo = managerInfo,
                        managerPicks = managerPicks,
                        activeMode = activeMode,
                        onSelectMode = { activeMode = it },
                        onGoToAccount = { currentTab = NavTab.LOGIN },
                        onSearchClick = { currentTab = NavTab.MARKET },
                        onPlayerClick = { selectedPlayer = it }
                    )

                }
                }
            }
        }

        FloatingTranslucentBottomBar(
            currentTab = currentTab,
            onTabSelected = { targetTab ->
                if (currentTab == NavTab.PITCH && targetTab != NavTab.PITCH && isPitchExitLocked) {
                    android.widget.Toast.makeText(
                        context,
                        pitchLockMessage ?: "يرجى إكمال التشكيلة وتحديد الكابتن والنائب ثم الضغط على Save Team أولاً!",
                        android.widget.Toast.LENGTH_LONG
                    ).show()
                } else {
                    currentTab = targetTab
                }
            },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(horizontal = 24.dp, vertical = 16.dp)
        )

        // --- Dialogs & Bottom Sheets ---

// --- Dialogs & Bottom Sheets ---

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
                onToggleNotification = { toggleWatchPlayer(player) },
                upcomingFixtures = teamUpcoming, // <-- تمرير المباريات الـ 5 القادمة هنا
                onToggleFavorite = { toggleFav(player.id) },
                onDismiss = { selectedPlayerForSheet = null }
            )
        }

        selectedExternalManagerId?.let { targetManagerId ->
            ManagerSquadBottomSheet(
                managerId = targetManagerId,
                currentGw = currentGw,
                players = players,
                teamsMap = teamsMap,
                teamStatuses = teamStatuses,
                onDismiss = { selectedExternalManagerId = null },
                onPlayerClick = { player ->
                    selectedPlayerForSheet = player
                }
            )
        }
    }
}