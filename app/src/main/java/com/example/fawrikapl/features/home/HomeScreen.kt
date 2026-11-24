
package com.example.fawrikapl.features.home

import androidx.activity.compose.BackHandler
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SportsSoccer
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.fawrikapl.core.data.FixturesRepository
import com.example.fawrikapl.core.designsystem.FdrPalette
import com.example.fawrikapl.core.designsystem.TeamBadgeIcon
import com.example.fawrikapl.core.designsystem.TeamKitIcon
import com.example.fawrikapl.core.designsystem.bottomBarContentPadding
import com.example.fawrikapl.core.localization.LocalAppStrings
import com.example.fawrikapl.core.localization.LocalAppLanguage
import com.example.fawrikapl.core.localization.AppLanguage
import com.example.fawrikapl.features.home.analysis.TeamAnalysisDialog
import com.example.fawrikapl.core.model.FixtureDto
import com.example.fawrikapl.core.model.FixtureStatEntryDto
import com.example.fawrikapl.core.model.GameweekDto
import com.example.fawrikapl.core.model.ManagerDto
import com.example.fawrikapl.core.model.MatchStatus
import com.example.fawrikapl.core.model.PickDto
import com.example.fawrikapl.core.model.PlayerDto
import com.example.fawrikapl.core.model.SquadDisplayMode
import com.example.fawrikapl.core.model.TeamDto
import com.example.fawrikapl.core.network.RetrofitClient
import com.example.fawrikapl.core.network.fetchAllSeasonFixtures
import com.example.fawrikapl.core.network.fetchEventLivePoints
import com.example.fawrikapl.core.notification.FplAlertManager
import com.example.fawrikapl.core.notification.FplNotificationHelper
import com.example.fawrikapl.ui.theme.FplCyan
import com.example.fawrikapl.ui.theme.FplDarkBg
import com.example.fawrikapl.ui.theme.FplGradientTop
import com.example.fawrikapl.ui.theme.FplGreen
import com.example.fawrikapl.ui.theme.FplOrange
import com.example.fawrikapl.ui.theme.FplPink
import com.example.fawrikapl.ui.theme.FplPurple
import com.example.fawrikapl.ui.theme.FplSilver
import com.example.fawrikapl.ui.theme.FplSurface
import com.example.fawrikapl.ui.theme.FplText
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone
import kotlin.coroutines.cancellation.CancellationException

@Composable
fun HomeScreen(
    players: List<PlayerDto>,
    teamsMap: Map<Int, TeamDto>,
    teamStatuses: Map<Int, MatchStatus>,
    currentGw: GameweekDto?,
    nextGw: GameweekDto? = null,
    managerInfo: ManagerDto?,
    managerPicks: List<PickDto>,
    activeMode: SquadDisplayMode,
    onSelectMode: (SquadDisplayMode) -> Unit,
    onGoToAccount: () -> Unit,
    onSearchClick: () -> Unit = {},
    showSquadsPage: Boolean,
    onShowSquadsPageChange: (Boolean) -> Unit,
    onPlayerClick: (PlayerDto) -> Unit,
    onHighestManagerClick: (Int) -> Unit = {},
    onUpcomingDeadlineResolved: (Int, String) -> Unit = { _, _ -> },
) {

    val context = LocalContext.current
    val baseGwId = currentGw?.id ?: 1
    var showTeamAnalysis by remember { mutableStateOf(false) }
    if (showTeamAnalysis && managerInfo != null) {
        TeamAnalysisDialog(
            teamName = managerInfo.teamName,
            squadGameweek = managerInfo.currentEvent,
            picks = managerPicks,
            onDismiss = { showTeamAnalysis = false },
            profilePlayerIds = players.map { it.id }.toSet(),
            onPlayerClick = { id -> players.firstOrNull { it.id == id }?.let(onPlayerClick) }
        )
    }

    val strings = LocalAppStrings.current
    var fixturesByGw by remember {
        mutableStateOf(emptyMap<Int, Map<Int, String>>())
    }

    // مزامنة اشتراكات لاعبي فريقي (15 لاعب) تلقائياً عند تحميل أو تغيير التشكيلة
    val currentSquadIds = remember(managerPicks) {
        managerPicks.map { it.playerId }.toSet()
    }
    LaunchedEffect(currentSquadIds) {
        if (currentSquadIds.isNotEmpty()) {
            context.getSharedPreferences(
                "fawrika_match_alerts",
                android.content.Context.MODE_PRIVATE
            )
                .edit()
                .putStringSet("latest_squad_cache", currentSquadIds.map { it.toString() }.toSet())
                .apply()
        }
    }

    // جلب مباريات الجولات عند فتح صفحة التشكيلات فقط لتسريع الصفحة الرئيسية
    LaunchedEffect(showSquadsPage, teamsMap) {
        if (showSquadsPage && teamsMap.isNotEmpty() && fixturesByGw.isEmpty()) {
            fixturesByGw = fetchAllSeasonFixtures(teamsMap)
        }
    }

    // دعم زر الرجوع في نظام أندرويد للعودة من صفحة التشكيلات إلى الرئيسية
    BackHandler(enabled = showSquadsPage) {
        onShowSquadsPageChange(false)
    }

    if (showSquadsPage) {
        SquadsScreen(
            players = players,
            teamsMap = teamsMap,
            teamStatuses = teamStatuses,
            baseGwId = baseGwId,
            managerInfo = managerInfo,
            managerPicks = managerPicks,
            activeMode = activeMode,
            fixturesByGw = fixturesByGw,
            onSelectMode = onSelectMode,
            onPlayerClick = onPlayerClick,
            onAnalyze = { showTeamAnalysis = true },
            onBack = { onShowSquadsPageChange(false) }
        )
        return
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .padding(bottom = bottomBarContentPadding())
    ) {
        if (managerInfo != null) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = managerInfo.teamName,
                        color = FplText,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "${strings.overallRank}: ${
                                String.format(
                                    Locale.US,
                                    "%,d",
                                    managerInfo.overallRank
                                )
                            }",
                            color = FplGreen,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                IconButton(
                    onClick = onSearchClick,
                    modifier = Modifier
                        .size(42.dp)
                        .clip(CircleShape)
                        .background(FplSurface)
                        .border(1.dp, FplText.copy(alpha = 0.15f), CircleShape)
                ) {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = "Search Players",
                        tint = FplGreen
                    )
                }
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(16.dp))
                        .background(FplSurface)
                        .padding(14.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = strings.idBadge,
                            color = FplText,
                            fontSize = 13.sp
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Button(
                            onClick = onGoToAccount,
                            colors = ButtonDefaults.buttonColors(containerColor = FplGreen)
                        ) {
                            Text("Add Team ID", color = FplPurple, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                Spacer(modifier = Modifier.width(12.dp))

                IconButton(
                    onClick = onSearchClick,
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(FplSurface)
                        .border(1.dp, FplText.copy(alpha = 0.15f), CircleShape)
                ) {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = "Search Players",
                        tint = FplGreen
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        val upcomingGw = nextGw ?: currentGw
        val upcomingGwId = upcomingGw?.id ?: baseGwId
        val upcomingDeadlineIso = upcomingGw?.deadlineTime.orEmpty()

        // يبدأ دائماً بالجولة الحالية (baseGwId) ولا يتغير إلا لحظة انتهاء العداد المباشر
        var activeMatchCenterGw by remember(baseGwId) {
            mutableIntStateOf(baseGwId)
        }

        DeadlineCountdownBanner(
            gwId = upcomingGwId,
            deadlineIso = upcomingDeadlineIso,
            onDeadlineResolved = onUpcomingDeadlineResolved,
            onDeadlineReached = { reachedGwId ->
                // The parent must refresh bootstrap and picks together before advancing the round.
                // Countdown completion alone does not make the next round's picks available.
                if (reachedGwId == baseGwId) activeMatchCenterGw = baseGwId
            }
        )

        Spacer(modifier = Modifier.height(12.dp))

        var livePointsByPlayerId: Map<Int, Int> by remember(activeMatchCenterGw) {
            mutableStateOf(emptyMap())
        }
        val hasAnyLiveMatch = remember(teamStatuses) {
            teamStatuses.values.any { it == MatchStatus.LIVE }
        }

        LaunchedEffect(activeMatchCenterGw, managerInfo?.id, hasAnyLiveMatch) {
            if (managerInfo != null) {
                while (true) {
                    val freshPoints = fetchEventLivePoints(activeMatchCenterGw)
                    if (freshPoints.isNotEmpty()) {
                        livePointsByPlayerId = freshPoints
                    }
                    if (!hasAnyLiveMatch) break
                    delay(45_000L)
                }
            }
        }

        val liveCalculatedGwPoints: Int? =
            remember(managerPicks, livePointsByPlayerId, managerInfo) {
                if (managerInfo == null || managerPicks.isEmpty() || livePointsByPlayerId.isEmpty()) {
                    null
                } else {
                    com.example.fawrikapl.core.model.calculateSquadPoints(managerPicks, livePointsByPlayerId)
                }
            }

        // الضغط على Your points يفتح صفحة التشكيلات الكاملة
        GameweekBanner(
            gw = currentGw,
            manager = managerInfo,
            liveEventPoints = liveCalculatedGwPoints,
            onYourPointsClick = { onShowSquadsPageChange(true) },
            onHighestClick = onHighestManagerClick
        )

        Spacer(modifier = Modifier.height(14.dp))

        if (teamsMap.isNotEmpty()) {
            LiveMatchCenterCard(
                currentGwId = activeMatchCenterGw,
                players = players,
                teamsMap = teamsMap,
                myTeamPlayerIds = remember(managerPicks) {
                    managerPicks.map { it.playerId }.toSet()
                },
                onPlayerClick = onPlayerClick
            )
            Spacer(modifier = Modifier.height(14.dp))
        }

        Spacer(modifier = Modifier.height(14.dp))

        if (players.isNotEmpty()) {
            CaptainRadarCard(
                players = players,
                teamsMap = teamsMap,
                currentGwId = baseGwId,
                myTeamPlayerIds = remember(managerPicks) {
                    managerPicks.map { it.playerId }.toSet()
                },
                onPlayerClick = onPlayerClick
            )
            Spacer(modifier = Modifier.height(14.dp))
        }
    }
}

@Composable
fun SquadsScreen(
    players: List<PlayerDto>,
    teamsMap: Map<Int, TeamDto>,
    teamStatuses: Map<Int, MatchStatus>,
    baseGwId: Int,
    managerInfo: ManagerDto?,
    managerPicks: List<PickDto>,
    activeMode: SquadDisplayMode,
    fixturesByGw: Map<Int, Map<Int, String>>,
    isLoadingFixtures: Boolean = false,
    fixturesError: String? = null,
    onRetryFixtures: () -> Unit = {},
    onSelectMode: (SquadDisplayMode) -> Unit,
    onPlayerClick: (PlayerDto) -> Unit,
    onBack: () -> Unit,
    onAnalyze: () -> Unit = {}
) {
    val modes = remember {
        listOf(
            SquadDisplayMode.MY_TEAM,
            SquadDisplayMode.TEAM_OF_THE_WEEK,
            SquadDisplayMode.DREAM_TEAM
        )
    }

    val pagerState = rememberPagerState(
        initialPage = modes.indexOf(activeMode).coerceAtLeast(0),
        pageCount = { modes.size }
    )
    val coroutineScope = rememberCoroutineScope()
    var futureGwOffset by remember { mutableIntStateOf(0) }

    LaunchedEffect(pagerState.currentPage) {
        val swipedMode = modes[pagerState.currentPage]
        if (swipedMode != activeMode) {
            onSelectMode(swipedMode)
        }
    }

    LaunchedEffect(activeMode) {
        val targetPage = modes.indexOf(activeMode).coerceAtLeast(0)
        if (pagerState.currentPage != targetPage) {
            pagerState.animateScrollToPage(targetPage)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .padding(bottom = bottomBarContentPadding())
    ) {
        // شريط عنوان الصفحة مع زر الرجوع
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(FplSurface)
                    .border(1.dp, FplText.copy(alpha = 0.15f), CircleShape)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back to Home",
                    tint = FplGreen,
                    modifier = Modifier.size(20.dp)
                )
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = managerInfo?.teamName ?: "Squads Overview",
                    color = FplText,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = if (managerInfo != null) {
                        "GW$baseGwId Points: ${managerInfo.eventPoints} pts"
                    } else {
                        "Gameweek $baseGwId Lineups"
                    },
                    color = FplGreen,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            if (pagerState.currentPage == 0 && managerInfo != null) {
                TextButton(onClick = onAnalyze, enabled = managerPicks.isNotEmpty()) {
                    Text(
                        text = if (LocalAppLanguage.current == AppLanguage.ARABIC) "تحليل" else "Analyze",
                        color = FplGreen,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // التبويبات الثلاثة بنفس الترتيب والنصوص
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(FplSurface)
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            SquadModeTab(
                title = "My Team",
                isSelected = pagerState.currentPage == 0,
                onClick = { coroutineScope.launch { pagerState.animateScrollToPage(0) } },
                modifier = Modifier.weight(1f)
            )
            SquadModeTab(
                title = "GW Team",
                isSelected = pagerState.currentPage == 1,
                onClick = { coroutineScope.launch { pagerState.animateScrollToPage(1) } },
                modifier = Modifier.weight(1f)
            )
            SquadModeTab(
                title = "Dream Team",
                isSelected = pagerState.currentPage == 2,
                onClick = { coroutineScope.launch { pagerState.animateScrollToPage(2) } },
                modifier = Modifier.weight(1f)
            )
        }

        // شريط الأسهم تحت التبويبات الثلاثة لاستعراض الجولات الـ 3 القادمة (H/A)
        if (pagerState.currentPage == 0) {
            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(FplSurface)
                    .border(
                        width = 1.dp,
                        color = if (futureGwOffset > 0) FplCyan.copy(alpha = 0.6f) else FplText.copy(
                            alpha = 0.1f
                        ),
                        shape = RoundedCornerShape(14.dp)
                    )
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = { if (futureGwOffset > 0) futureGwOffset-- },
                    enabled = futureGwOffset > 0,
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                        contentDescription = "Previous GW",
                        tint = if (futureGwOffset > 0) FplGreen else FplText.copy(alpha = 0.25f)
                    )
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = if (futureGwOffset == 0) {
                            "Gameweek $baseGwId (Current Points)"
                        } else {
                            "Gameweek ${baseGwId + futureGwOffset} (Upcoming +$futureGwOffset)"
                        },
                        color = if (futureGwOffset == 0) FplText else FplSilver,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }

                IconButton(
                    onClick = { if (futureGwOffset < 3) futureGwOffset++ },
                    enabled = futureGwOffset < 3,
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = "Next GW",
                        tint = if (futureGwOffset < 3) FplGreen else FplText.copy(alpha = 0.25f)
                    )
                }
            }
        }

        // شريط تنبيه الخطأ وزر إعادة المحاولة أعلى الملعب
        if (fixturesError != null) {
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(FplPink.copy(alpha = 0.15f))
                    .border(1.dp, FplPink.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = fixturesError,
                    color = FplText,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (isLoadingFixtures) "جاري التحميل..." else "إعادة المحاولة",
                    color = FplGreen,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.ExtraBold,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(enabled = !isLoadingFixtures) { onRetryFixtures() }
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        HorizontalPager(
            state = pagerState,
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top
        ) { page ->
            val pageMode = modes[page]
            val squad = remember(pageMode, players, managerPicks, teamStatuses) {
                buildSquadForMode(
                    players = players,
                    managerPicks = managerPicks,
                    mode = pageMode,
                    teamStatuses = teamStatuses
                )
            }
            val effectiveOffset = if (pageMode == SquadDisplayMode.MY_TEAM) futureGwOffset else 0

            Column(modifier = Modifier.fillMaxWidth()) {
                FootballPitchView(
                    squad = squad,
                    teamsMap = teamsMap,
                    teamStatuses = teamStatuses,
                    viceCaptainId = squad.viceCaptainId,
                    currentGwId = baseGwId,
                    futureGwOffset = effectiveOffset,
                    activeChip = if (pageMode == SquadDisplayMode.MY_TEAM) managerInfo?.activeChip else null,
                    fixturesByGw = fixturesByGw,
                    onPlayerClick = onPlayerClick
                )

                Spacer(modifier = Modifier.height(16.dp))

                // عرض دكة البدلاء كاملة أسفل الملعب
                if (pageMode == SquadDisplayMode.MY_TEAM && squad.bench.isNotEmpty()) {
                    BenchRowView(
                        benchPlayers = squad.bench,
                        teamsMap = teamsMap,
                        teamStatuses = teamStatuses,
                        showGwPoints = squad.showGwPoints,
                        viceCaptainId = squad.viceCaptainId,
                        currentGwId = baseGwId,
                        futureGwOffset = effectiveOffset,
                        fixturesByGw = fixturesByGw,
                        onPlayerClick = onPlayerClick
                    )
                }
            }
        }
    }
}

@Composable
fun DeadlineCountdownBanner(
    gwId: Int,
    deadlineIso: String,
    onDeadlineReached: (Int) -> Unit = {},
    onDeadlineResolved: (Int, String) -> Unit = { _, _ -> }
) {

    val strings = LocalAppStrings.current

    var resolvedGwId by remember(gwId) { mutableIntStateOf(gwId) }
    var resolvedIso by remember(deadlineIso) { mutableStateOf(deadlineIso) }

    LaunchedEffect(deadlineIso) {
        val initialMillis = FplNotificationHelper.parseIsoDeadlineMillis(deadlineIso)
        if (initialMillis in 1..System.currentTimeMillis()) {
            // إذا كان الديدلاين قد مر مسبقاً، نحدث العداد للجولة القادمة فقط دون القفز بـ Match Center
            fetchNextUpcomingDeadline()?.let { (nextId, nextIso) ->
                resolvedGwId = nextId
                resolvedIso = nextIso
                onDeadlineResolved(nextId, nextIso)
            }
        }
    }

    val targetMillis = remember(resolvedIso) {
        FplNotificationHelper.parseIsoDeadlineMillis(resolvedIso)
    }

    var remainingMillis by remember(targetMillis) {
        mutableLongStateOf((targetMillis - System.currentTimeMillis()).coerceAtLeast(0L))
    }

    LaunchedEffect(targetMillis, resolvedGwId) {
        if (targetMillis > 0L) {
            var notified = false
            while (true) {
                val diff = (targetMillis - System.currentTimeMillis()).coerceAtLeast(0L)
                remainingMillis = diff
                if (diff == 0L && !notified) {
                    notified = true
                    onDeadlineReached(resolvedGwId)
                }
                delay(1_000L)
            }
        }
    }

    val totalSeconds = remainingMillis / 1000
    val days = totalSeconds / (24 * 3600)
    val hours = (totalSeconds % (24 * 3600)) / 3600
    val minutes = (totalSeconds % 3600) / 60

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(FplSurface)
            .border(1.dp, FplCyan.copy(alpha = 0.35f), RoundedCornerShape(18.dp))
            .padding(horizontal = 14.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(FplCyan.copy(alpha = 0.15f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Timer,
                    contentDescription = "Deadline",
                    tint = FplCyan,
                    modifier = Modifier.size(18.dp)
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            Column {
                Text(
                    text = "GW$resolvedGwId Deadline",
                    color = FplText,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    text = if (remainingMillis > 0L) "Transfers lock soon" else "Gameweek Locked / Live",
                    color = FplText.copy(alpha = 0.6f),
                    fontSize = 10.sp
                )
            }
        }

        if (remainingMillis > 0L) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                TimeUnitPill(value = String.format(Locale.US, "%02d", days), unit = "Day")
                TimeUnitPill(value = String.format(Locale.US, "%02d", hours), unit = "Hour")
                TimeUnitPill(value = String.format(Locale.US, "%02d", minutes), unit = "Min")
            }
        } else {
            Surface(
                color = FplGreen.copy(alpha = 0.2f),
                shape = RoundedCornerShape(8.dp)
            ) {
                Text(
                    text = strings.liveNowBadge,
                    color = FplGreen,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.ExtraBold,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
        }
    }
}

@Composable
private fun TimeUnitPill(
    value: String,
    unit: String,
    highlight: Boolean = false
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(if (highlight) FplGreen.copy(alpha = 0.2f) else FplDarkBg)
            .padding(horizontal = 7.dp, vertical = 4.dp)
    ) {
        Text(
            text = value,
            color = if (highlight) FplGreen else FplText,
            fontSize = 12.sp,
            fontWeight = FontWeight.ExtraBold
        )
        Text(
            text = unit,
            color = FplText.copy(alpha = 0.5f),
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

private suspend fun fetchNextUpcomingDeadline(): Pair<Int, String>? {
    return try {
        val bootstrap = RetrofitClient.api.getBootstrap()
        val now = System.currentTimeMillis()
        val nextEvent = bootstrap.events.firstOrNull { ev ->
            val deadlineMillis = FplNotificationHelper.parseIsoDeadlineMillis(ev.deadlineTime.orEmpty())
            deadlineMillis > now
        }

        nextEvent?.let { Pair(it.id, it.deadlineTime.orEmpty()) }
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        android.util.Log.e("FplDeadline", "Failed to fetch upcoming deadline", e)
        null
    }
}

private data class CaptainCandidateUi(
    val player: PlayerDto,
    val score: Int,
    val opponentLabel: String,
    val difficulty: Int,
    val tag: String,
    val isInMyTeam: Boolean
)

@Composable
fun CaptainRadarCard(
    players: List<PlayerDto>,
    teamsMap: Map<Int, TeamDto>,
    currentGwId: Int = 1,
    myTeamPlayerIds: Set<Int> = emptySet(),
    onPlayerClick: (PlayerDto) -> Unit
) {
    val strings = LocalAppStrings.current
    var onlyMySquad by remember { mutableStateOf(false) }
    var upcomingFixtures by remember { mutableStateOf<List<FixtureDto>>(emptyList()) }

    LaunchedEffect(currentGwId) {
        try {
            val targetGw = (currentGwId + 1).coerceAtMost(38)
            val nextFixtures = FixturesRepository.getGameweek(targetGw, force = false)
            upcomingFixtures = nextFixtures.ifEmpty {
                FixturesRepository.getGameweek(currentGwId, force = false)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
        }
    }

    val nextMatchByTeam = remember(upcomingFixtures, teamsMap) {
        val map = mutableMapOf<Int, Triple<String, Boolean, Int>>()
        for (f in upcomingFixtures) {
            if (!map.containsKey(f.teamH)) {
                val opp = teamsMap[f.teamA]?.shortName ?: "OPP"
                map[f.teamH] = Triple(opp, true, f.teamHDifficulty)
            }
            if (!map.containsKey(f.teamA)) {
                val opp = teamsMap[f.teamH]?.shortName ?: "OPP"
                map[f.teamA] = Triple(opp, false, f.teamADifficulty)
            }
        }
        map
    }

    val topCaptains = remember(players, nextMatchByTeam, myTeamPlayerIds, onlyMySquad) {
        val pool = players
            .asSequence()
            .filter { it.status == "a" && it.minutes >= 180 }
            .filter { !onlyMySquad || myTeamPlayerIds.isEmpty() || it.id in myTeamPlayerIds }
            .map { player ->
                val formVal = player.form.toDoubleOrNull() ?: 0.0
                val ppgVal = player.pointsPerGame.toDoubleOrNull() ?: 0.0
                val xgiVal = player.expectedGoalInvolvements.toDoubleOrNull() ?: 0.0
                val ictVal = player.ictIndex.toDoubleOrNull() ?: 0.0
                val matchInfo = nextMatchByTeam[player.teamId]

                val fdrMultiplier = when (matchInfo?.third ?: 3) {
                    1 -> 1.25
                    2 -> 1.15
                    3 -> 1.00
                    4 -> 0.85
                    else -> 0.72
                }
                val homeBonus = if (matchInfo?.second == true) 1.10 else 0.96

                val rawScore = (
                        (formVal * 9.5) +
                                (ppgVal * 6.0) +
                                (xgiVal * 3.2) +
                                (ictVal * 0.08) +
                                ((player.goalsScored + player.assists) * 1.4)
                        ) * fdrMultiplier * homeBonus

                val normalizedScore = rawScore.toInt().coerceIn(50, 99)
                val oppLabel = if (matchInfo != null) {
                    "${matchInfo.first} (${if (matchInfo.second) "H" else "A"})"
                } else {
                    "Form ${player.form}"
                }

                Triple(player, normalizedScore, oppLabel) to (matchInfo?.third ?: 3)
            }
            .sortedByDescending { it.first.second }
            .take(3)
            .toList()

        pool.mapIndexed { idx, (triple, diff) ->
            val (player, score, oppLabel) = triple
            val ownershipVal = player.ownership.toDoubleOrNull() ?: 0.0
            val tag = when {
                idx == 0 -> "TOP PICK"
                ownershipVal < 15.0 -> "DIFF ${ownershipVal.toInt()}%"
                else -> "SAFE ${ownershipVal.toInt()}%"
            }
            CaptainCandidateUi(
                player = player,
                score = score,
                opponentLabel = oppLabel,
                difficulty = diff,
                tag = tag,
                isInMyTeam = player.id in myTeamPlayerIds
            )
        }
    }

    if (topCaptains.isEmpty()) return

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = FplSurface)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Star,
                        contentDescription = null,
                        tint = FplGreen,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Column {
                        Text(
                            text = strings.captainRadarTitle,
                            color = FplText,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            text = strings.captainRadarSubtitle,
                            color = FplCyan,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                // زر التبديل بين كل اللاعبين ولاعبي تشكيلتي فقط
                if (myTeamPlayerIds.isNotEmpty()) {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(FplDarkBg)
                            .padding(2.dp),
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        listOf(false to "All", true to "My Team").forEach { (isMine, label) ->
                            val active = onlyMySquad == isMine
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (active) FplGreen else Color.Transparent)
                                    .clickable { onlyMySquad = isMine }
                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = label,
                                    color = if (active) FplPurple else FplText.copy(alpha = 0.7f),
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                topCaptains.forEachIndexed { index, candidate ->
                    val player = candidate.player
                    val team = teamsMap[player.teamId]
                    val rankBadgeColor = when (index) {
                        0 -> FplGreen
                        1 -> FplCyan
                        else -> FplOrange
                    }
                    val fdrBg = FdrPalette.bg(candidate.difficulty)
                    val fdrFg = FdrPalette.text(candidate.difficulty)

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(14.dp))
                            .background(FplDarkBg.copy(alpha = 0.75f))
                            .border(
                                width = if (index == 0) 1.5.dp else 1.dp,
                                color = rankBadgeColor.copy(alpha = if (index == 0) 0.85f else 0.35f),
                                shape = RoundedCornerShape(14.dp)
                            )
                            .clickable { onPlayerClick(player) }
                            .padding(vertical = 10.dp, horizontal = 6.dp)
                    ) {
                        // شارة التصنيف العلوية (TOP PICK / DIFF / SAFE)
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(rankBadgeColor.copy(alpha = 0.18f))
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = candidate.tag,
                                color = rankBadgeColor,
                                fontSize = 8.sp,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1
                            )
                        }

                        Spacer(modifier = Modifier.height(6.dp))

                        Box(contentAlignment = Alignment.TopEnd) {
                            TeamKitIcon(
                                teamCode = team?.code,
                                teamShort = team?.shortName ?: "PL",
                                isGoalkeeper = player.position == 1,
                                modifier = Modifier.size(40.dp)
                            )
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .size(18.dp)
                                    .clip(CircleShape)
                                    .background(rankBadgeColor),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "#${index + 1}",
                                    color = FplPurple,
                                    lineHeight = 9.sp,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    style = TextStyle(
                                        platformStyle = PlatformTextStyle(
                                            includeFontPadding = false
                                        )
                                    )
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(6.dp))

                        Text(
                            text = player.name,
                            color = if (candidate.isInMyTeam) FplGreen else FplText,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )

                        Spacer(modifier = Modifier.height(4.dp))

                        // كبسولة الخصم القادم بلون الصعوبة (FDR)
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(fdrBg)
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = candidate.opponentLabel,
                                color = fdrFg,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1
                            )
                        }

                        Spacer(modifier = Modifier.height(4.dp))

                        Text(
                            text = "Form ${player.form} • ${candidate.score}%",
                            color = FplText.copy(alpha = 0.7f),
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun GameweekBanner(
    gw: GameweekDto?,
    manager: ManagerDto?,
    liveEventPoints: Int? = null,
    onYourPointsClick: () -> Unit = {},
    onHighestClick: (Int) -> Unit = {}
) {
    val gwNumber = gw?.id
    val averageScore = gw?.averageScore ?: 0
    val highestScore = gw?.highestScore ?: 0
    val highestManagerId = gw?.highestScoringEntry
    val baseSavedPoints = manager?.eventPoints ?: 0
    val myPoints = liveEventPoints ?: baseSavedPoints
    val pointsDelta = myPoints - baseSavedPoints
    val diffFromAvg = myPoints - averageScore

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        FplGradientTop,
                        FplSurface,
                        FplSurface
                    )
                )
            )
            .border(
                width = 1.dp,
                color = FplGreen.copy(alpha = 0.35f),
                shape = RoundedCornerShape(24.dp)
            )
            .padding(16.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // 1. الجزء العلوي: نقاط الجولة (قابلة للضغط) + زر فتح الملعب
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .clickable {
                            if (manager != null) {
                                onYourPointsClick()
                            } else if (highestManagerId != null && highestManagerId > 0) {
                                onHighestClick(highestManagerId)
                            } else {
                                onYourPointsClick()
                            }
                        },
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = if (manager != null) {
                                if (gwNumber != null) "GW$gwNumber Points" else "Your Points"
                            } else {
                                "Highest Score"
                            },
                            color = FplText.copy(alpha = 0.78f),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )

                        // شارة الفرق مقارنة بمتوسط الجولة
                        if (manager != null && averageScore > 0) {
                            val isAboveAvg = diffFromAvg >= 0
                            val deltaColor = if (isAboveAvg) FplGreen else FplPink
                            val deltaText =
                                if (isAboveAvg) "+$diffFromAvg vs Avg" else "$diffFromAvg vs Avg"

                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(deltaColor.copy(alpha = 0.16f))
                                    .border(0.7.dp, deltaColor.copy(alpha = 0.6f), CircleShape)
                                    .padding(horizontal = 7.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = deltaText,
                                    color = deltaColor,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.Bottom,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = if (manager != null) "$myPoints" else "$highestScore",
                            color = FplGreen,
                            fontSize = 36.sp,
                            fontWeight = FontWeight.ExtraBold,
                            lineHeight = 42.sp
                        )
                        Text(
                            text = "PTS",
                            color = FplGreen.copy(alpha = 0.75f),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier.padding(bottom = 6.dp)
                        )
                    }
                }

                // زر فتح التشكيلة (View Pitch)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .background(FplGreen)
                        .clickable { onYourPointsClick() }
                        .padding(horizontal = 12.dp, vertical = 9.dp)
                ) {
                    Text(
                        text = "View Pitch",
                        color = FplDarkBg,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Spacer(modifier = Modifier.width(2.dp))
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = null,
                        tint = FplDarkBg,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            // 2. الشريط السفلي للإحصائيات (المتوسط | الأعلى | الإجمالي)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(FplDarkBg.copy(alpha = 0.6f))
                    .border(1.dp, FplText.copy(alpha = 0.08f), RoundedCornerShape(16.dp))
                    .padding(vertical = 10.dp, horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                BannerMiniStat(
                    label = "Average",
                    value = "$averageScore",
                    valueColor = FplText,
                    modifier = Modifier.weight(1f)
                )

                BannerVerticalDivider()

                BannerMiniStat(
                    label = "Highest",
                    value = "$highestScore",
                    valueColor = FplCyan,
                    modifier = Modifier.weight(1f),
                    onClick = if (highestManagerId != null && highestManagerId > 0) {
                        { onHighestClick(highestManagerId) }
                    } else null
                )

                BannerVerticalDivider()

                BannerMiniStat(
                    label = if (manager != null) "Total Pts" else "Status",
                    value = if (manager != null) {
                        String.format(Locale.US, "%,d", manager.overallPoints + pointsDelta)
                    } else {
                        "Live"
                    },
                    valueColor = if (manager != null) FplText else FplGreen,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun BannerMiniStat(
    label: String,
    value: String,
    valueColor: Color,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .then(
                if (onClick != null) Modifier.clickable { onClick() } else Modifier
            )
            .padding(vertical = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            text = label,
            color = FplText.copy(alpha = 0.6f),
            fontSize = 10.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1
        )
        Text(
            text = value,
            color = valueColor,
            fontSize = 16.sp,
            fontWeight = FontWeight.ExtraBold,
            maxLines = 1
        )
    }
}

@Composable
private fun BannerVerticalDivider() {
    Box(
        modifier = Modifier
            .width(1.dp)
            .height(26.dp)
            .background(FplText.copy(alpha = 0.12f))
    )
}

@Composable
private fun StatColumn(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    highlight: Boolean = false
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = label,
            color = FplText.copy(alpha = 0.7f),
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = value,
            color = if (highlight) FplGreen else FplText,
            fontSize = 18.sp,
            fontWeight = FontWeight.ExtraBold
        )
    }
}

@Composable
fun SquadModeTab(
    title: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(if (isSelected) FplGreen else Color.Transparent)
            .clickable { onClick() }
            .padding(vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = title,
            color = if (isSelected) FplPurple else FplText,
            fontWeight = FontWeight.Bold,
            fontSize = 12.sp,
            maxLines = 1
        )
    }
}

private object MatchCenterUiCache {
    val fixturesByGw = mutableMapOf<Int, List<FixtureDto>>()
    val lastUpdatedByGw = mutableMapOf<Int, Long>()
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LiveMatchCenterCard(
    currentGwId: Int,
    players: List<PlayerDto>,
    teamsMap: Map<Int, TeamDto>,
    myTeamPlayerIds: Set<Int> = emptySet(),
    onPlayerClick: (PlayerDto) -> Unit
) {
    val context = LocalContext.current
    val strings = LocalAppStrings.current
    val scope = rememberCoroutineScope()
    val playersById = remember(players) { players.associateBy { it.id } }


    var selectedGwId by remember(currentGwId) { mutableIntStateOf(currentGwId.coerceIn(1, 38)) }
    var fixtures by remember(selectedGwId) {
        mutableStateOf(MatchCenterUiCache.fixturesByGw[selectedGwId].orEmpty())
    }
    var isLoading by remember(selectedGwId) {
        mutableStateOf(MatchCenterUiCache.fixturesByGw[selectedGwId].isNullOrEmpty())
    }

    var selectedFixtureId by remember { mutableStateOf<Int?>(null) }
    var profileTeamStack by remember { mutableStateOf<List<TeamDto>>(emptyList()) }
    var showAllMatches by remember { mutableStateOf(false) }

    suspend fun loadFixtures(gw: Int, showSpinner: Boolean = true, force: Boolean = false) {
        val hasCached = !MatchCenterUiCache.fixturesByGw[gw].isNullOrEmpty()
        if (showSpinner && !hasCached) isLoading = true
        try {
            val list = FixturesRepository.getGameweek(gw, force)
            val sorted = list.sortedWith(
                compareByDescending<FixtureDto> {
                    it.started == true && !it.finished && !it.finishedProvisional
                }.thenBy { it.kickoffTime ?: "9999" }
            )
            fixtures = sorted
            MatchCenterUiCache.fixturesByGw[gw] = sorted
            MatchCenterUiCache.lastUpdatedByGw[gw] = System.currentTimeMillis()
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (_: Exception) {
        } finally {
            isLoading = false
        }
    }

    LaunchedEffect(selectedGwId) {
        selectedFixtureId = null
        val lastSync = MatchCenterUiCache.lastUpdatedByGw[selectedGwId] ?: 0L
        val isStale = System.currentTimeMillis() - lastSync > 45_000L
        if (fixtures.isEmpty() || isStale) {
            loadFixtures(selectedGwId, showSpinner = fixtures.isEmpty(), force = false)
        }
    }


    val hasLiveMatch = remember(fixtures) {
        fixtures.any { it.started == true && !it.finished && !it.finishedProvisional }
    }
    LaunchedEffect(selectedGwId) {
        while (true) {
            delay(if (fixtures.any { it.started == true && !it.finished && !it.finishedProvisional }) 60_000L else 120_000L)
            if (fixtures.isEmpty() || fixtures.any { !it.finished }) {
                loadFixtures(selectedGwId, showSpinner = false, force = true)
            }
        }
    }

    val displayedFixtures = remember(fixtures, showAllMatches) {
        if (showAllMatches || fixtures.size <= 4) fixtures else fixtures.take(4)
    }

    val selectedFixture = remember(fixtures, selectedFixtureId) {
        fixtures.find { it.id == selectedFixtureId }
    }

    // عرض الـ Bottom Sheet الحديث عند الضغط على أي مباراة
    if (selectedFixture != null) {
        MatchDetailBottomSheet(
            fixture = selectedFixture,
            homeTeam = teamsMap[selectedFixture.teamH],
            awayTeam = teamsMap[selectedFixture.teamA],
            playersById = playersById,
            myTeamPlayerIds = myTeamPlayerIds,
            onPlayerClick = onPlayerClick,
            onDismiss = { selectedFixtureId = null },
            onTeamClick = { profileTeamStack = listOf(it) }
        )
    }

    // عرض بروفايل النادي عند الضغط على أي فريق داخل المباراة
    val currentProfileTeam = profileTeamStack.lastOrNull()
    if (currentProfileTeam != null) {
        TeamProfileBottomSheet(
            team = currentProfileTeam,
            teamsMap = teamsMap,
            players = players,
            myTeamPlayerIds = myTeamPlayerIds,
            canGoBack = profileTeamStack.size > 1,
            onBack = { profileTeamStack = profileTeamStack.dropLast(1) },
            onPlayerClick = onPlayerClick,
            onTeamClick = { clickedTeam ->
                if (profileTeamStack.lastOrNull()?.id != clickedTeam.id) {
                    profileTeamStack = profileTeamStack + clickedTeam
                }
            },
            onDismiss = { profileTeamStack = emptyList() }
        )
    }
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = FplSurface)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            // 1. الهيدر العلوي + أزرار تغيير الجولة والتحديث
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.SportsSoccer,
                        contentDescription = null,
                        tint = if (hasLiveMatch) FplGreen else FplCyan,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = strings.matchCenterTitle,
                                color = FplText,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                            if (hasLiveMatch) {
                                Spacer(modifier = Modifier.width(6.dp))
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(FplGreen.copy(alpha = 0.2f))
                                        .padding(horizontal = 5.dp, vertical = 1.dp)
                                ) {
                                    Text(
                                        text = strings.liveBadge,
                                        color = FplGreen,
                                        fontSize = 8.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }
                            }
                        }
                        Text(
                            text = strings.matchCenterSubtitle,
                            color = FplText.copy(alpha = 0.6f),
                            fontSize = 10.sp
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = { if (selectedGwId > 1) selectedGwId-- },
                        enabled = selectedGwId > 1,
                        modifier = Modifier.size(28.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                            contentDescription = "Prev GW",
                            tint = if (selectedGwId > 1) FplGreen else FplText.copy(alpha = 0.25f),
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    Text(
                        text = "GW$selectedGwId",
                        color = FplCyan,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier.padding(horizontal = 4.dp)
                    )

                    IconButton(
                        onClick = { if (selectedGwId < 38) selectedGwId++ },
                        enabled = selectedGwId < 38,
                        modifier = Modifier.size(28.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = "Next GW",
                            tint = if (selectedGwId < 38) FplGreen else FplText.copy(alpha = 0.25f),
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    IconButton(
                        onClick = {
                            scope.launch {
                                loadFixtures(
                                    selectedGwId,
                                    showSpinner = true,
                                    force = true
                                )
                            }
                        }, modifier = Modifier.size(28.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = "Refresh Matches",
                            tint = FplText.copy(alpha = 0.75f),
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            if (isLoading) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(90.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(
                        color = FplGreen,
                        modifier = Modifier.size(24.dp),
                        strokeWidth = 2.5.dp
                    )
                }
            } else if (fixtures.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = strings.noFixturesAvailable(selectedGwId),
                        color = FplText.copy(alpha = 0.6f),
                        fontSize = 12.sp
                    )
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    displayedFixtures.forEach { fix ->
                        FixtureMatchItem(
                            fixture = fix,
                            homeTeam = teamsMap[fix.teamH],
                            awayTeam = teamsMap[fix.teamA],
                            isSelected = selectedFixtureId == fix.id,
                            onClick = { selectedFixtureId = fix.id }
                        )
                    }

                    if (fixtures.size > 4) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(FplDarkBg.copy(alpha = 0.6f))
                                .clickable { showAllMatches = !showAllMatches }
                                .padding(vertical = 8.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (showAllMatches) strings.showLess else strings.showAllMatches(
                                    fixtures.size
                                ),
                                color = FplCyan,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Icon(
                                imageVector = if (showAllMatches) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                                contentDescription = null,
                                tint = FplCyan,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FixtureMatchItem(
    fixture: FixtureDto,
    homeTeam: TeamDto?,
    awayTeam: TeamDto?,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    val strings = LocalAppStrings.current
    val isFinished = fixture.finished || fixture.finishedProvisional
    val isLive = fixture.started == true && !isFinished

    val borderColor = when {
        isLive -> FplGreen.copy(alpha = 0.7f)
        isSelected -> FplCyan.copy(alpha = 0.7f)
        else -> FplText.copy(alpha = 0.07f)
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(FplDarkBg.copy(alpha = 0.75f))
            .border(1.dp, borderColor, RoundedCornerShape(14.dp))
            .clickable { onClick() }
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        // الفريق المضيف (Home)
        Row(
            modifier = Modifier.weight(1f),
            horizontalArrangement = Arrangement.End,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = homeTeam?.shortName ?: strings.homeTitle,
                color = FplText,
                fontSize = 13.sp,
                fontWeight = FontWeight.ExtraBold
            )
            Spacer(modifier = Modifier.width(8.dp))
            TeamBadgeIcon(
                teamCode = homeTeam?.code,
                teamShort = homeTeam?.shortName ?: "PL",
                modifier = Modifier.size(28.dp)
            )
        }

        // النتيجة أو موعد المباراة في المنتصف
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(horizontal = 12.dp)
        ) {
            if (fixture.started == true || isFinished) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(
                            if (isLive) FplGreen.copy(alpha = 0.2f) else FplSurface
                        )
                        .padding(horizontal = 10.dp, vertical = 3.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "${fixture.teamHScore ?: 0} - ${fixture.teamAScore ?: 0}",
                        color = if (isLive) FplGreen else FplText,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
                Text(
                    text = when {
                        isLive -> "${fixture.minutes}' ${strings.liveBadge}"
                        fixture.finishedProvisional && !fixture.finished -> "FT (Prov.)"
                        else -> "FT"
                    },
                    color = if (isLive) FplGreen else FplText.copy(alpha = 0.5f),
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold
                )
            } else {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(FplSurface)
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = formatFixtureTime12h(fixture.kickoffTime),
                        color = FplCyan,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        // الفريق الضيف (Away)
        Row(
            modifier = Modifier.weight(1f),
            horizontalArrangement = Arrangement.Start,
            verticalAlignment = Alignment.CenterVertically
        ) {
            TeamBadgeIcon(
                teamCode = awayTeam?.code,
                teamShort = awayTeam?.shortName ?: "PL",
                modifier = Modifier.size(28.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = awayTeam?.shortName ?: strings.awayTitle,
                color = FplText,
                fontSize = 13.sp,
                fontWeight = FontWeight.ExtraBold
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MatchDetailBottomSheet(
    fixture: FixtureDto,
    homeTeam: TeamDto?,
    awayTeam: TeamDto?,
    playersById: Map<Int, PlayerDto>,
    myTeamPlayerIds: Set<Int>,
    onPlayerClick: (PlayerDto) -> Unit,
    onDismiss: () -> Unit,
    onTeamClick: (TeamDto) -> Unit
) {
    val strings = LocalAppStrings.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val isFinished = fixture.finished || fixture.finishedProvisional
    val isLive = fixture.started == true && !isFinished

    // 0 = Game (تفاصيل المباراة), 1 = Line-up (التشكيلة على الملعب)
    var selectedTab by remember(fixture.id) { mutableIntStateOf(0) }
    // true = عرض تشكيلة الفريق المضيف، false = عرض تشكيلة الفريق الضيف
    var showHomeLineup by remember(fixture.id) { mutableStateOf(true) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = FplDarkBg,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(top = 10.dp, bottom = 4.dp)
                    .width(40.dp)
                    .height(4.dp)
                    .clip(CircleShape)
                    .background(FplText.copy(alpha = 0.25f))
            )
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            val context = LocalContext.current
            val lifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current
            var isAlertEnabled by remember(fixture.id) {
                mutableStateOf(FplAlertManager.isSubscribed(context, fixture.id))
            }
            var pendingMatchAlertEnable by remember(fixture.id) { mutableStateOf(false) }
            var showNotificationSettingsDialog by remember(fixture.id) { mutableStateOf(false) }

            fun enableMatchAlertNow() {
                if (!FplAlertManager.isSubscribed(context, fixture.id)) {
                    isAlertEnabled = FplAlertManager.toggleSubscription(
                        context = context,
                        fixtureId = fixture.id
                    )
                } else {
                    isAlertEnabled = true
                }
                if (isAlertEnabled) {
                    android.widget.Toast.makeText(
                        context,
                        "🔔 Match alerts ON (${homeTeam?.shortName} vs ${awayTeam?.shortName})",
                        android.widget.Toast.LENGTH_SHORT
                    ).show()
                }
            }

            fun hasPostNotificationsPermission(): Boolean {
                return android.os.Build.VERSION.SDK_INT < android.os.Build.VERSION_CODES.TIRAMISU ||
                        androidx.core.content.ContextCompat.checkSelfPermission(
                            context,
                            android.Manifest.permission.POST_NOTIFICATIONS
                        ) == android.content.pm.PackageManager.PERMISSION_GRANTED
            }

            // استكمال تفعيل الجرس تلقائياً إذا عاد المستخدم من إعدادات النظام بعد منح الإذن
            androidx.compose.runtime.DisposableEffect(lifecycleOwner, fixture.id) {
                val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
                    if (event == androidx.lifecycle.Lifecycle.Event.ON_RESUME &&
                        pendingMatchAlertEnable &&
                        hasPostNotificationsPermission()
                    ) {
                        pendingMatchAlertEnable = false
                        enableMatchAlertNow()
                    }
                }
                lifecycleOwner.lifecycle.addObserver(observer)
                onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
            }

            val permissionLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
                contract = ActivityResultContracts.RequestPermission()
            ) { granted ->
                if (granted) {
                    pendingMatchAlertEnable = false
                    enableMatchAlertNow()
                } else {
                    val activity = context as? android.app.Activity
                    val permanentlyDenied =
                        android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU &&
                                activity != null &&
                                !androidx.core.app.ActivityCompat.shouldShowRequestPermissionRationale(
                                    activity,
                                    android.Manifest.permission.POST_NOTIFICATIONS
                                )

                    if (permanentlyDenied) {
                        showNotificationSettingsDialog = true
                    } else {
                        pendingMatchAlertEnable = false
                        android.widget.Toast.makeText(
                            context,
                            "⚠️ Notification permission denied",
                            android.widget.Toast.LENGTH_SHORT
                        ).show()
                    }
                }
            }

            if (showNotificationSettingsDialog) {
                androidx.compose.material3.AlertDialog(
                    onDismissRequest = {
                        showNotificationSettingsDialog = false
                        pendingMatchAlertEnable = false
                    },
                    containerColor = FplSurface,
                    title = {
                        Text(
                            text = "تفعيل الإشعارات",
                            color = FplText,
                            fontWeight = FontWeight.ExtraBold
                        )
                    },
                    text = {
                        Text(
                            text = "تم رفض إذن الإشعارات نهائياً. افتح إعدادات التطبيق لتفعيل الإشعارات واستلام تنبيهات المباراة.",
                            color = FplText.copy(alpha = 0.85f),
                            fontSize = 13.sp
                        )
                    },
                    confirmButton = {
                        androidx.compose.material3.TextButton(
                            onClick = {
                                showNotificationSettingsDialog = false
                                val settingsIntent = android.content.Intent(
                                    android.provider.Settings.ACTION_APP_NOTIFICATION_SETTINGS
                                ).apply {
                                    putExtra(android.provider.Settings.EXTRA_APP_PACKAGE, context.packageName)
                                }
                                context.startActivity(settingsIntent)
                            }
                        ) {
                            Text("الإعدادات", color = FplGreen, fontWeight = FontWeight.Bold)
                        }
                    },
                    dismissButton = {
                        androidx.compose.material3.TextButton(
                            onClick = {
                                showNotificationSettingsDialog = false
                                pendingMatchAlertEnable = false
                            }
                        ) {
                            Text("إلغاء", color = FplText.copy(alpha = 0.7f))
                        }
                    }
                )
            }


            // 1. الهيدر العلوي (زر إغلاق دائري + العنوان + زر الجرس لتفعيل إشعارات الماتش)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(FplSurface)
                        .border(1.dp, FplText.copy(alpha = 0.12f), CircleShape)
                        .clickable { onDismiss() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Close",
                        tint = FplText,
                        modifier = Modifier.size(18.dp)
                    )
                }

                Text(
                    text = if (isLive) strings.oneMatchCenterTitle else strings.oneElseMatchCenterTitle,
                    color = FplText,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.ExtraBold
                )

                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(if (isAlertEnabled) FplGreen.copy(alpha = 0.2f) else FplSurface)
                        .border(
                            width = 1.dp,
                            color = if (isAlertEnabled) FplGreen else FplText.copy(alpha = 0.12f),
                            shape = CircleShape
                        )
                        .clickable {
                            if (!isAlertEnabled && !hasPostNotificationsPermission()) {
                                pendingMatchAlertEnable = true
                                permissionLauncher.launch(android.Manifest.permission.POST_NOTIFICATIONS)
                            } else {
                                val nextState = FplAlertManager.toggleSubscription(
                                    context = context,
                                    fixtureId = fixture.id
                                )
                                isAlertEnabled = nextState
                                val msg = if (nextState) {
                                    "🔔 Match alerts ON (${homeTeam?.shortName} vs ${awayTeam?.shortName})"
                                } else {
                                    "🔕 Match alerts OFF"
                                }
                                android.widget.Toast.makeText(
                                    context,
                                    msg,
                                    android.widget.Toast.LENGTH_SHORT
                                ).show()
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isAlertEnabled) {
                            Icons.Filled.NotificationsActive
                        } else {
                            Icons.Outlined.Notifications
                        },
                        contentDescription = "Match Alerts",
                        tint = if (isAlertEnabled) FplGreen else FplText.copy(alpha = 0.75f),
                        modifier = Modifier.size(19.dp)
                    )
                }
            }

            // 2. كارت لوحة النتيجة الرئيسية (مطابق لتصميم الصورة بألوان التطبيق)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(
                        Brush.linearGradient(
                            colors = listOf(
                                FplPurple.copy(alpha = 0.9f),
                                FplSurface,
                                FplDarkBg
                            )
                        )
                    )
                    .border(
                        width = 1.dp,
                        color = if (isLive) FplGreen.copy(alpha = 0.55f) else FplText.copy(alpha = 0.12f),
                        shape = RoundedCornerShape(24.dp)
                    )
                    .padding(horizontal = 16.dp, vertical = 18.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    // الفريق المضيف (يسار) - قابل للضغط لفتح بروفايل النادي
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable(enabled = homeTeam != null) {
                                homeTeam?.let { onTeamClick(it) }
                            }
                            .padding(vertical = 4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        TeamBadgeIcon(
                            teamCode = homeTeam?.code,
                            teamShort = homeTeam?.shortName ?: "HOME",
                            modifier = Modifier.size(56.dp)
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = homeTeam?.shortName ?: homeTeam?.name ?: "Home",
                            color = Color.White,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = strings.viewTeamDetails,
                            color = FplCyan.copy(alpha = 0.8f),
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    // المنتصف: شارة LIVE + الشوط + الدقيقة + النتيجة الكبيرة (2:0)
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(horizontal = 8.dp)
                    ) {
                        // شارة الحالة
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            if (isLive) {
                                Box(
                                    modifier = Modifier
                                        .size(7.dp)
                                        .clip(CircleShape)
                                        .background(FplPink)
                                )
                            }
                            Text(
                                text = when {
                                    isLive -> strings.liveBadge
                                    isFinished -> strings.finalBadge
                                    else -> strings.upcomingBadge
                                },
                                color = when {
                                    isLive -> FplGreen
                                    isFinished -> FplText.copy(alpha = 0.7f)
                                    else -> FplCyan
                                },
                                fontSize = 11.sp,
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = 0.8.sp
                            )
                        }

                        Spacer(modifier = Modifier.height(4.dp))

                        // الشوط أو حالة المباراة
                        Text(
                            text = when {
                                isLive && fixture.minutes <= 45 -> "1ST"
                                isLive -> "2ND"
                                fixture.finishedProvisional && !fixture.finished -> "FT (PROV)"
                                isFinished -> "FT"
                                else -> "GW${fixture.event ?: ""}"
                            },
                            color = FplText.copy(alpha = 0.75f),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )

                        Spacer(modifier = Modifier.height(4.dp))

                        // كبسولة الوقت / الدقيقة
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(FplDarkBg.copy(alpha = 0.65f))
                                .padding(horizontal = 10.dp, vertical = 3.dp)
                        ) {
                            Text(
                                text = when {
                                    isLive -> "${fixture.minutes}'"
                                    isFinished -> "90'"
                                    else -> formatFixtureTime12h(fixture.kickoffTime)
                                },
                                color = if (isLive) FplGreen else FplCyan,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        // النتيجة الكبيرة في المنتصف
                        if (fixture.started == true || isFinished) {
                            Text(
                                text = "${fixture.teamHScore ?: 0}:${fixture.teamAScore ?: 0}",
                                color = FplText,
                                fontSize = 28.sp,
                                fontWeight = FontWeight.Black,
                                letterSpacing = 1.5.sp
                            )
                        } else {
                            Text(
                                text = "VS",
                                color = FplCyan,
                                fontSize = 22.sp,
                                fontWeight = FontWeight.Black
                            )
                        }
                    }

                    // الفريق الضيف (يمين) - قابل للضغط لفتح بروفايل النادي
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable(enabled = awayTeam != null) {
                                awayTeam?.let { onTeamClick(it) }
                            }
                            .padding(vertical = 4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        TeamBadgeIcon(
                            teamCode = awayTeam?.code,
                            teamShort = awayTeam?.shortName ?: "AWAY",
                            modifier = Modifier.size(56.dp)
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = awayTeam?.shortName ?: awayTeam?.name ?: "Away",
                            color = Color.White,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = strings.viewTeamDetails,
                            color = FplCyan.copy(alpha = 0.8f),
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            // 3. شريط التابات الدائرية (Game | Line-up)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                MatchSheetPillTab(
                    title = "Game",
                    isSelected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    modifier = Modifier.weight(1f)
                )
                MatchSheetPillTab(
                    title = "Line-up",
                    isSelected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    modifier = Modifier.weight(1f)
                )
            }

            // 4. محتوى التاب المختار
            if (selectedTab == 0) {
                // ================= TAB 1: GAME (تفاصيل الماتش والـ BPS) =================
                if (fixture.started != true && !isFinished) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(20.dp))
                            .background(FplSurface)
                            .border(1.dp, FplText.copy(alpha = 0.08f), RoundedCornerShape(20.dp))
                            .padding(16.dp)
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "Fixture Difficulty Rating (FDR)",
                                color = FplCyan,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceEvenly,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                FdrBadgePill(
                                    label = "${homeTeam?.shortName ?: "Home"} FDR",
                                    difficulty = fixture.teamHDifficulty
                                )
                                Text("VS", color = FplText.copy(alpha = 0.5f), fontSize = 11.sp, fontWeight = FontWeight.ExtraBold)
                                FdrBadgePill(
                                    label = "${awayTeam?.shortName ?: "Away"} FDR",
                                    difficulty = fixture.teamADifficulty
                                )
                            }
                        }
                    }
                } else {
                    // أحداث المباراة (الأهداف، الأسيست، الكروت، البونص)
                    MatchStatsAndEventsSection(
                        fixture = fixture,
                        homeTeam = homeTeam,
                        awayTeam = awayTeam,
                        playersById = playersById,
                        myTeamPlayerIds = myTeamPlayerIds,
                        onPlayerClick = onPlayerClick
                    )
                }
            } else {
                // ================= TAB 2: LINE-UP (التشكيلات الرسمية) =================
                MatchOfficialLineupsSection(
                    fixture = fixture,
                    homeTeam = homeTeam,
                    awayTeam = awayTeam,
                    playersById = playersById,
                    myTeamPlayerIds = myTeamPlayerIds,
                    showHomeLineup = showHomeLineup,
                    onToggleTeamLineup = { showHome -> showHomeLineup = showHome },
                    onPlayerClick = onPlayerClick
                )
            }
        }
    }
}

@Composable
private fun FdrBadgePill(label: String, difficulty: Int) {
    val bg = FdrPalette.bg(difficulty)
    val txt = FdrPalette.text(difficulty)
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(text = label, color = FplText.copy(alpha = 0.7f), fontSize = 10.sp, fontWeight = FontWeight.Bold)
        Spacer(modifier = Modifier.height(3.dp))
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(8.dp))
                .background(bg)
                .padding(horizontal = 10.dp, vertical = 4.dp)
        ) {
            Text(text = "FDR $difficulty", color = txt, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold)
        }
    }
}

@Composable
private fun MatchSheetPillTab(
    title: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .height(42.dp)
            .clip(CircleShape)
            .background(
                if (isSelected) {
                    Brush.horizontalGradient(listOf(FplPurple, FplPurple.copy(alpha = 0.8f)))
                } else {
                    Brush.horizontalGradient(listOf(FplSurface, FplSurface))
                }
            )
            .border(
                width = 1.dp,
                color = if (isSelected) FplGreen.copy(alpha = 0.8f) else FplText.copy(alpha = 0.1f),
                shape = CircleShape
            )
            .clickable { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = title,
            color = if (isSelected) FplText else FplText.copy(alpha = 0.65f),
            fontSize = 13.sp,
            fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.SemiBold
        )
    }
}

@Composable
private fun MatchStatsAndEventsSection(
    fixture: FixtureDto,
    homeTeam: TeamDto?,
    awayTeam: TeamDto?,
    playersById: Map<Int, PlayerDto>,
    myTeamPlayerIds: Set<Int>,
    onPlayerClick: (PlayerDto) -> Unit
) {
    val isFinished = fixture.finished &&
            fixture.stats?.any { it.identifier == "bonus" &&
                    (!it.home.isNullOrEmpty() || !it.away.isNullOrEmpty()) } == true

    val bpsGroup = fixture.stats?.find { it.identifier == "bps" }
    val bonusGroup = fixture.stats?.find { it.identifier == "bonus" }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        val statsList = fixture.stats.orEmpty()
        val eventSections = remember(statsList) {
            listOf(
                MatchEventCategory(
                    identifier = "goals_scored",
                    badge = "⚽",
                    title = "Goals",
                    accentColor = FplGreen
                ),
                MatchEventCategory(
                    identifier = "assists",
                    badge = "👟",
                    title = "Assists",
                    accentColor = FplCyan
                ),
                MatchEventCategory(
                    identifier = "penalties_saved",
                    badge = "🧤",
                    title = "Penalties Saved",
                    accentColor = FplGreen
                ),
                MatchEventCategory(
                    identifier = "penalties_missed",
                    badge = "❌",
                    title = "Penalties Missed",
                    accentColor = FplPink
                ),
                MatchEventCategory(
                    identifier = "own_goals",
                    badge = "🥅",
                    title = "Own Goals",
                    accentColor = FplPink
                ),
                MatchEventCategory(
                    identifier = "red_cards",
                    badge = "🟥",
                    title = "Red Cards",
                    accentColor = FplPink
                ),
                MatchEventCategory(
                    identifier = "yellow_cards",
                    badge = "🟨",
                    title = "Yellow Cards",
                    accentColor = Color(0xFFFFD600)
                )
            ).mapNotNull { category ->
                val group = statsList.find { it.identifier == category.identifier }
                if (group != null && (!group.home.isNullOrEmpty() || !group.away.isNullOrEmpty())) {
                    category to group
                } else null
            }
        }

        if (eventSections.isNotEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(FplSurface)
                    .border(1.dp, FplText.copy(alpha = 0.08f), RoundedCornerShape(22.dp))
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = homeTeam?.shortName ?: "HOME",
                        color = FplCyan,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.ExtraBold
                    )

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(FplGreen)
                        )
                        Text(
                            text = "MATCH EVENTS",
                            color = FplText,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 0.8.sp
                        )
                    }

                    Text(
                        text = awayTeam?.shortName ?: "AWAY",
                        color = FplPink,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }

                HorizontalDivider(color = FplText.copy(alpha = 0.07f))

                eventSections.forEachIndexed { index, (category, group) ->
                    RedesignedFixtureEventRow(
                        category = category,
                        homeEntries = group.home.orEmpty(),
                        awayEntries = group.away.orEmpty(),
                        playersById = playersById,
                        myTeamPlayerIds = myTeamPlayerIds,
                        onPlayerClick = onPlayerClick
                    )

                    if (index < eventSections.lastIndex) {
                        HorizontalDivider(color = FplText.copy(alpha = 0.05f))
                    }
                }
            }
        }



        // 2. قسم الـ BPS والبونص المباشر / النهائي
        val bpsHome = bpsGroup?.home.orEmpty().sortedByDescending { it.value }.take(5)
        val bpsAway = bpsGroup?.away.orEmpty().sortedByDescending { it.value }.take(5)

        val combinedBps = (bpsHome + bpsAway)
            .sortedByDescending { it.value }
            .take(6)

        if (combinedBps.isNotEmpty()) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = FplSurface)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (isFinished) "⭐ Final Bonus Points (BPS)" else "⭐ Live BPS & Projected Bonus",
                            color = FplGreen,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(FplDarkBg)
                                .padding(horizontal = 7.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = if (isFinished) "CONFIRMED" else "PROJECTION",
                                color = if (isFinished) FplGreen else Color(0xFFFFB703),
                                fontSize = 9.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }

                    HorizontalDivider(color = FplText.copy(alpha = 0.08f))

                    // حساب البونص المتوقع (3, 2, 1) بناءً على ترتيب الـ BPS
                    val projectedBonusMap = if (isFinished) {
                        (bonusGroup?.home.orEmpty() + bonusGroup?.away.orEmpty())
                            .associate { it.element to it.value }
                    } else computeProjectedBonusMap(bpsHome + bpsAway)

                    combinedBps.forEachIndexed { rankIndex, entry ->
                        val player = playersById[entry.element]
                        val isHomePlayer = bpsHome.any { it.element == entry.element }
                        val team = if (isHomePlayer) homeTeam else awayTeam
                        val bonusPts = projectedBonusMap[entry.element] ?: 0
                        val isMine = entry.element in myTeamPlayerIds

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (isMine) FplGreen.copy(alpha = 0.15f) else FplDarkBg.copy(alpha = 0.6f))
                                .clickable(enabled = player != null) { player?.let { onPlayerClick(it) } }
                                .padding(horizontal = 10.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(22.dp)
                                        .clip(CircleShape)
                                        .background(if (bonusPts > 0) FplGreen else FplSurface),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "${rankIndex + 1}",
                                        color = if (bonusPts > 0) FplPurple else FplText,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }

                                Spacer(modifier = Modifier.width(8.dp))

                                TeamKitIcon(
                                    teamCode = team?.code,
                                    teamShort = team?.shortName ?: "PL",
                                    isGoalkeeper = player?.position == 1,
                                    modifier = Modifier.size(30.dp)
                                )

                                Spacer(modifier = Modifier.width(8.dp))

                                Column {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = player?.name ?: "Player #${entry.element}",
                                            color = if (isMine) FplGreen else FplText,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                        if (isMine) {
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(
                                                text = "★ YOURS",
                                                color = FplGreen,
                                                fontSize = 8.sp,
                                                fontWeight = FontWeight.ExtraBold
                                            )
                                        }
                                    }
                                    Text(
                                        text = "${team?.shortName ?: ""} • ${player?.positionName ?: ""}",
                                        color = FplText.copy(alpha = 0.55f),
                                        fontSize = 10.sp
                                    )
                                }
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "${entry.value} bps",
                                    color = FplText.copy(alpha = 0.7f),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )

                                if (bonusPts > 0) {
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(FplGreen)
                                            .padding(horizontal = 7.dp, vertical = 2.dp)
                                    ) {
                                        Text(
                                            text = "+$bonusPts PTS",
                                            color = FplPurple,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.ExtraBold
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private data class MatchEventCategory(
    val identifier: String,
    val badge: String,
    val title: String,
    val accentColor: Color
)

@Composable
private fun RedesignedFixtureEventRow(
    category: MatchEventCategory,
    homeEntries: List<FixtureStatEntryDto>,
    awayEntries: List<FixtureStatEntryDto>,
    playersById: Map<Int, PlayerDto>,
    myTeamPlayerIds: Set<Int>,
    onPlayerClick: (PlayerDto) -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // شارة الحدث المركزية
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(category.accentColor.copy(alpha = 0.14f))
                    .border(
                        width = 0.8.dp,
                        color = category.accentColor.copy(alpha = 0.35f),
                        shape = CircleShape
                    )
                    .padding(horizontal = 10.dp, vertical = 3.dp)
            ) {
                Text(
                    text = "${category.badge}  ${category.title}",
                    color = category.accentColor,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }
        }

        // عمودا الفريقين (أصحاب الأرض يساراً | خط فاصل | الضيوف يميناً)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min),
            verticalAlignment = Alignment.Top
        ) {
            // لاعبو الفريق المضيف (Home)
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 8.dp),
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                homeEntries.forEach { entry ->
                    val player = playersById[entry.element]
                    EventPlayerChip(
                        playerName = player?.name ?: "Player #${entry.element}",
                        count = entry.value,
                        isMyPlayer = entry.element in myTeamPlayerIds,
                        accentColor = category.accentColor,
                        alignEnd = true,
                        enabled = player != null,
                        onClick = { player?.let(onPlayerClick) }
                    )
                }
            }

            // الخط الفاصل الأوسط
            Box(
                modifier = Modifier
                    .width(1.dp)
                    .fillMaxHeight()
                    .background(FplText.copy(alpha = 0.08f))
            )

            // لاعبو الفريق الضيف (Away)
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(start = 8.dp),
                horizontalAlignment = Alignment.Start,
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                awayEntries.forEach { entry ->
                    val player = playersById[entry.element]
                    EventPlayerChip(
                        playerName = player?.name ?: "Player #${entry.element}",
                        count = entry.value,
                        isMyPlayer = entry.element in myTeamPlayerIds,
                        accentColor = category.accentColor,
                        alignEnd = false,
                        enabled = player != null,
                        onClick = { player?.let(onPlayerClick) }
                    )
                }
            }
        }
    }
}

@Composable
private fun EventPlayerChip(
    playerName: String,
    count: Int,
    isMyPlayer: Boolean,
    accentColor: Color,
    alignEnd: Boolean,
    enabled: Boolean,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(
                if (isMyPlayer) FplGreen.copy(alpha = 0.14f)
                else FplDarkBg.copy(alpha = 0.8f)
            )
            .border(
                width = if (isMyPlayer) 1.dp else 0.6.dp,
                color = if (isMyPlayer) FplGreen.copy(alpha = 0.45f)
                else FplText.copy(alpha = 0.06f),
                shape = RoundedCornerShape(10.dp)
            )
            .clickable(enabled = enabled) { onClick() }
            .padding(horizontal = 8.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        if (!alignEnd && count > 1) {
            EventMultiplierBadge(count = count, accentColor = accentColor)
        }

        if (!alignEnd && isMyPlayer) {
            Text(
                text = "★",
                color = FplGreen,
                fontSize = 10.sp,
                fontWeight = FontWeight.Black
            )
        }

        Text(
            text = playerName,
            color = if (isMyPlayer) FplGreen else FplText,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f, fill = false)
        )

        if (alignEnd && isMyPlayer) {
            Text(
                text = "★",
                color = FplGreen,
                fontSize = 10.sp,
                fontWeight = FontWeight.Black
            )
        }

        if (alignEnd && count > 1) {
            EventMultiplierBadge(count = count, accentColor = accentColor)
        }
    }
}

@Composable
private fun EventMultiplierBadge(
    count: Int,
    accentColor: Color
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(5.dp))
            .background(accentColor.copy(alpha = 0.2f))
            .padding(horizontal = 5.dp, vertical = 1.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = "x$count",
            color = accentColor,
            fontSize = 9.sp,
            fontWeight = FontWeight.ExtraBold
        )
    }
}

@Composable
private fun MatchOfficialLineupsSection(
    fixture: FixtureDto,
    homeTeam: TeamDto?,
    awayTeam: TeamDto?,
    playersById: Map<Int, PlayerDto>,
    myTeamPlayerIds: Set<Int>,
    showHomeLineup: Boolean,
    onToggleTeamLineup: (Boolean) -> Unit,
    onPlayerClick: (PlayerDto) -> Unit
) {
    val allPlayersList = remember(playersById) { playersById.values.toList() }
    var lineupResult by remember(fixture.id) {
        mutableStateOf<com.example.fawrikapl.core.data.OfficialMatchLineupResult?>(null)
    }
    var isLoadingLineup by remember(fixture.id) { mutableStateOf(true) }

    LaunchedEffect(fixture.id, homeTeam, awayTeam, allPlayersList) {
        isLoadingLineup = true
        do {
            lineupResult = com.example.fawrikapl.core.data.OfficialLineupRepository.getOfficialLineup(
                fixture = fixture,
                homeTeam = homeTeam,
                awayTeam = awayTeam,
                allPlayers = allPlayersList
            )
            isLoadingLineup = false
            if (lineupResult?.isOfficial == true || fixture.finished) break
            delay(60_000L)
        } while (true)
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // شريط التبديل بين تشكيلة الفريق المضيف والضيف
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(FplSurface)
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (showHomeLineup) FplGreen else Color.Transparent)
                    .clickable { onToggleTeamLineup(true) }
                    .padding(vertical = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = homeTeam?.name ?: "Home XI",
                    color = if (showHomeLineup) FplPurple else FplText,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (!showHomeLineup) FplCyan else Color.Transparent)
                    .clickable { onToggleTeamLineup(false) }
                    .padding(vertical = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = awayTeam?.name ?: "Away XI",
                    color = if (!showHomeLineup) FplPurple else FplText,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        if (isLoadingLineup) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(280.dp),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = FplGreen)
            }
        } else {
            val result = lineupResult
            val activeTeam = if (showHomeLineup) homeTeam else awayTeam
            val starters = if (showHomeLineup) result?.homeStarters.orEmpty() else result?.awayStarters.orEmpty()
            val subs = if (showHomeLineup) result?.homeSubs.orEmpty() else result?.awaySubs.orEmpty()
            val formation = if (showHomeLineup) result?.homeFormation else result?.awayFormation

            if (result?.isOfficial != true) {
                // التوليد التلقائي للتشكيلة المتوقعة بناءً على أفضل لاعبي الفريق نقاطاً
                val fallbackPool = allPlayersList
                    .filter { it.teamCode == activeTeam?.code }
                    .sortedByDescending { it.totalPoints }

                val probStarters = fallbackPool.take(11)
                val probSubs = fallbackPool.drop(11).take(7)

                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${activeTeam?.shortName ?: "Probable"} Line-up",
                            color = FplCyan,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(FplDarkBg)
                                .border(1.dp, Color(0xFFFFB703), RoundedCornerShape(6.dp))
                                .padding(horizontal = 8.dp, vertical = 3.dp)
                        ) {
                            Text(
                                text = "PROBABLE XI",
                                color = Color(0xFFFFB703),
                                fontSize = 10.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }

                    // التشكيلة المتوقعة على شكل ملعب
                    LineupPitchView(
                        starters = probStarters,
                        team = activeTeam,
                        myTeamPlayerIds = myTeamPlayerIds,
                        onPlayerClick = onPlayerClick
                    )

                    // دكة البدلاء المتوقعة
                    if (probSubs.isNotEmpty()) {
                        LineupBenchCard(
                            benchPlayers = probSubs,
                            team = activeTeam,
                            myTeamPlayerIds = myTeamPlayerIds,
                            onPlayerClick = onPlayerClick
                        )
                    }
                }
            } else {
                // التشكيلة الرسمية المؤكدة من API المباراة
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${activeTeam?.shortName ?: "Official"} Line-up ${formation?.let { "($it)" } ?: ""}",
                            color = FplGreen,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(FplGreen)
                                .padding(horizontal = 8.dp, vertical = 3.dp)
                        ) {
                            Text(
                                text = "OFFICIAL XI ✓",
                                color = FplPurple,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }

                    LineupPitchView(
                        starters = starters,
                        team = activeTeam,
                        myTeamPlayerIds = myTeamPlayerIds,
                        onPlayerClick = onPlayerClick
                    )

                    if (subs.isNotEmpty()) {
                        LineupBenchCard(
                            benchPlayers = subs,
                            team = activeTeam,
                            myTeamPlayerIds = myTeamPlayerIds,
                            onPlayerClick = onPlayerClick
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LineupPitchView(
    starters: List<PlayerDto>,
    team: TeamDto?,
    myTeamPlayerIds: Set<Int>,
    onPlayerClick: (PlayerDto) -> Unit
) {
    val gk = starters.filter { it.position == 1 }
    val def = starters.filter { it.position == 2 }
    val mid = starters.filter { it.position == 3 }
    val fwd = starters.filter { it.position == 4 }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(440.dp)
            .clip(RoundedCornerShape(22.dp))
            .background(
                Brush.verticalGradient(
                    colors = listOf(Color(0xFF0B7B45), Color(0xFF06522E))
                )
            )
            .border(2.dp, FplText.copy(alpha = 0.25f), RoundedCornerShape(22.dp))
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokeColor = FplText.copy(alpha = 0.25f)
            val strokeWidth = 3f

            drawLine(strokeColor, Offset(0f, size.height / 2), Offset(size.width, size.height / 2), strokeWidth)
            drawCircle(strokeColor, 100f, Offset(size.width / 2, size.height / 2), style = Stroke(strokeWidth))

            val rectWidth = size.width * 0.54f
            val rectX = (size.width - rectWidth) / 2f
            drawRect(strokeColor, Offset(rectX, 0f), Size(rectWidth, 120f), style = Stroke(strokeWidth))
            drawRect(strokeColor, Offset(rectX, size.height - 120f), Size(rectWidth, 120f), style = Stroke(strokeWidth))
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(vertical = 12.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            LineupPitchRow(gk, team, myTeamPlayerIds, onPlayerClick)
            LineupPitchRow(def, team, myTeamPlayerIds, onPlayerClick)
            LineupPitchRow(mid, team, myTeamPlayerIds, onPlayerClick)
            LineupPitchRow(fwd, team, myTeamPlayerIds, onPlayerClick)
        }
    }
}

@Composable
private fun LineupPitchRow(
    rowPlayers: List<PlayerDto>,
    team: TeamDto?,
    myTeamPlayerIds: Set<Int>,
    onPlayerClick: (PlayerDto) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically
    ) {
        rowPlayers.forEach { player ->
            val isMine = player.id in myTeamPlayerIds
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .width(66.dp)
                    .clickable { onPlayerClick(player) }
            ) {
                TeamKitIcon(
                    teamCode = player.teamCode.takeIf { it > 0 } ?: team?.code,
                    teamShort = team?.shortName ?: "PL",
                    isGoalkeeper = player.position == 1,
                    modifier = Modifier.size(38.dp)
                )

                Spacer(modifier = Modifier.height(3.dp))

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(6.dp))
                        .background(if (isMine) FplGreen else FplSurface)
                        .padding(horizontal = 2.dp, vertical = 2.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = player.name,
                        color = if (isMine) FplPurple else FplText,
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}

@Composable
private fun LineupBenchCard(
    benchPlayers: List<PlayerDto>,
    team: TeamDto?,
    myTeamPlayerIds: Set<Int>,
    onPlayerClick: (PlayerDto) -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = FplSurface)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(
                text = "Substitutes Bench (${benchPlayers.size})",
                color = FplText.copy(alpha = 0.7f),
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(bottom = 8.dp)
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                benchPlayers.forEach { player ->
                    val isMine = player.id in myTeamPlayerIds
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .width(68.dp)
                            .clickable { onPlayerClick(player) }
                    ) {
                        TeamKitIcon(
                            teamCode = player.teamCode.takeIf { it > 0 } ?: team?.code,
                            teamShort = team?.shortName ?: "PL",
                            isGoalkeeper = player.position == 1,
                            modifier = Modifier.size(36.dp)
                        )
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            text = player.name,
                            color = if (isMine) FplGreen else FplText,
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }
    }
}

internal fun formatFixtureTime12h(iso: String?): String {
    if (iso.isNullOrBlank()) return "TBD"
    return try {
        val parser = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }
        val date = parser.parse(iso) ?: return "TBD"
        SimpleDateFormat("hh:mm a", Locale.ENGLISH).apply {
            timeZone = TimeZone.getDefault()
        }.format(date)
    } catch (_: Exception) {
        "TBD"
    }
}

private fun computeProjectedBonusMap(bpsEntries: List<FixtureStatEntryDto>): Map<Int, Int> {
    if (bpsEntries.isEmpty()) return emptyMap()

    val sorted = bpsEntries.sortedByDescending { it.value }
    val result = mutableMapOf<Int, Int>()

    if (sorted.isEmpty()) return result

    val top1Val = sorted[0].value
    if (top1Val <= 0) return result

    val top1List = sorted.filter { it.value == top1Val }

    if (top1List.size >= 3) {
        top1List.forEach { result[it.element] = 3 }
        return result
    } else if (top1List.size == 2) {
        top1List.forEach { result[it.element] = 3 }
        val remaining = sorted.filter { it.value < top1Val }
        if (remaining.isNotEmpty()) {
            val top2Val = remaining[0].value
            if (top2Val > 0) {
                remaining.filter { it.value == top2Val }.forEach { result[it.element] = 1 }
            }
        }
        return result
    } else {
        result[top1List[0].element] = 3
        val remaining1 = sorted.filter { it.value < top1Val }
        if (remaining1.isNotEmpty()) {
            val top2Val = remaining1[0].value
            if (top2Val > 0) {
                val top2List = remaining1.filter { it.value == top2Val }
                if (top2List.size >= 2) {
                    top2List.forEach { result[it.element] = 2 }
                } else {
                    result[top2List[0].element] = 2
                    val remaining2 = remaining1.filter { it.value < top2Val }
                    if (remaining2.isNotEmpty()) {
                        val top3Val = remaining2[0].value
                        if (top3Val > 0) {
                            remaining2.filter { it.value == top3Val }.forEach { result[it.element] = 1 }
                        }
                    }
                }
            }
        }
    }
    return result
}