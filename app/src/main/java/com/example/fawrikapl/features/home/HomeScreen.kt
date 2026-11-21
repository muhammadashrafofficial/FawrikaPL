package com.example.fawrikapl.features.home

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import com.example.fawrikapl.core.model.FixtureDto
import com.example.fawrikapl.core.model.FixtureStatEntryDto
import com.example.fawrikapl.core.model.GameweekDto
import com.example.fawrikapl.core.model.ManagerDto
import com.example.fawrikapl.core.model.MatchStatus
import com.example.fawrikapl.core.model.PickDto
import com.example.fawrikapl.core.model.PlayerDto
import com.example.fawrikapl.core.model.SquadDisplayMode
import com.example.fawrikapl.core.model.TeamDto
import com.example.fawrikapl.core.network.fetchAllSeasonFixtures
import com.example.fawrikapl.core.network.fetchEventLivePoints
import com.example.fawrikapl.core.notification.MatchAlertManager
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
) {

    val baseGwId = currentGw?.id ?: 1
    val strings = LocalAppStrings.current
    var fixturesByGw by remember {
        mutableStateOf(emptyMap<Int, Map<Int, String>>())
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
            onDeadlineReached = { reachedGwId ->
                if (reachedGwId == activeMatchCenterGw + 1) {
                    activeMatchCenterGw = reachedGwId
                }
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
                    val freshPoints =fetchEventLivePoints(activeMatchCenterGw)
                    if (freshPoints.isNotEmpty()) {
                        livePointsByPlayerId = freshPoints
                    }
                    if (!hasAnyLiveMatch) break
                    delay(45_000L)
                }
            }
        }

        val liveCalculatedGwPoints: Int? = remember(managerPicks, livePointsByPlayerId, managerInfo) {
            if (managerInfo == null || managerPicks.isEmpty() || livePointsByPlayerId.isEmpty()) {
                null
            } else {
                managerPicks.sumOf { pick ->
                    val pts = livePointsByPlayerId[pick.playerId] ?: 0
                    pts * pick.multiplier
                }.coerceAtLeast(0)
            }
        }

        // الضغط على Your points يفتح صفحة التشكيلات الكاملة
        GameweekBanner(
            gw = currentGw,
            manager = managerInfo,
            liveEventPoints = liveCalculatedGwPoints,
            onYourPointsClick = { onShowSquadsPageChange(true) }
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
    onSelectMode: (SquadDisplayMode) -> Unit,
    onPlayerClick: (PlayerDto) -> Unit,
    onBack: () -> Unit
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
    onDeadlineReached: (Int) -> Unit = {}
) {

    val strings = LocalAppStrings.current

    var resolvedGwId by remember(gwId) { mutableIntStateOf(gwId) }
    var resolvedIso by remember(deadlineIso) { mutableStateOf(deadlineIso) }

    LaunchedEffect(deadlineIso) {
        val initialMillis = parseIsoDeadlineMillis(deadlineIso)
        if (initialMillis in 1..System.currentTimeMillis()) {
            // إذا كان الديدلاين قد مر مسبقاً، نحدث العداد للجولة القادمة فقط دون القفز بـ Match Center
            fetchNextUpcomingDeadline()?.let { (nextId, nextIso) ->
                resolvedGwId = nextId
                resolvedIso = nextIso
            }
        }
    }

    val targetMillis = remember(resolvedIso) {
        parseIsoDeadlineMillis(resolvedIso)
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

private fun parseIsoDeadlineMillis(iso: String): Long {
    if (iso.isBlank()) return 0L
    val cleanIso = iso.trim()
    val formats = listOf(
        "yyyy-MM-dd'T'HH:mm:ss'Z'",
        "yyyy-MM-dd'T'HH:mm:ss.SSS'Z'",
        "yyyy-MM-dd'T'HH:mm:ssX"
    )
    for (pattern in formats) {
        try {
            val sdf = SimpleDateFormat(pattern, Locale.US).apply {
                timeZone = TimeZone.getTimeZone("UTC")
            }
            val parsed = sdf.parse(cleanIso)?.time
            if (parsed != null && parsed > 0L) return parsed
        } catch (_: Exception) {
        }
    }
    return 0L
}

private suspend fun fetchNextUpcomingDeadline(): Pair<Int, String>? =
    kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
        try {
            val url = java.net.URL("https://fantasy.premierleague.com/api/bootstrap-static/")
            val conn = (url.openConnection() as java.net.HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 10_000
                readTimeout = 10_000
                setRequestProperty("User-Agent", "Mozilla/5.0")
            }
            val jsonText = conn.inputStream.bufferedReader().use { it.readText() }
            val events = org.json.JSONObject(jsonText).getJSONArray("events")
            val now = System.currentTimeMillis()

            for (i in 0 until events.length()) {
                val ev = events.getJSONObject(i)
                val deadlineStr = ev.optString("deadline_time", "")
                val deadlineMillis = parseIsoDeadlineMillis(deadlineStr)
                if (deadlineMillis > now) {
                    return@withContext Pair(ev.getInt("id"), deadlineStr)
                }
            }
            null
        } catch (_: Exception) {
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
                            val deltaText = if (isAboveAvg) "+$diffFromAvg vs Avg" else "$diffFromAvg vs Avg"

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

            val subscribedIds = MatchAlertManager.getSubscribedFixtureIds(context)
            val espnStatuses = if (subscribedIds.isNotEmpty()) {
                com.example.fawrikapl.core.data.OfficialLineupRepository.fetchEspnMatchStatuses(
                    fixtures = fixtures.filter { it.id in subscribedIds },
                    teamsMap = teamsMap
                )
            } else emptyMap()

            MatchAlertManager.evaluateAndNotify(
                context = context,
                fixtures = fixtures,
                teamsMap = teamsMap,
                playersById = playersById,
                espnStatuses = espnStatuses
            )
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
    LaunchedEffect(hasLiveMatch, selectedGwId) {
        if (hasLiveMatch) {
            while (true) {
                delay(60_000L)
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
                        onClick = { scope.launch { loadFixtures(selectedGwId, showSpinner = true, force = true) } },                        modifier = Modifier.size(28.dp)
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
                                text = if (showAllMatches) strings.showLess else strings.showAllMatches(fixtures.size),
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
                        text = formatFixtureKickoff(fixture.kickoffTime),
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
            val context = androidx.compose.ui.platform.LocalContext.current
            var isAlertEnabled by remember(fixture.id) {
                mutableStateOf(
                    MatchAlertManager.isSubscribed(context, fixture.id)
                )
            }
            val permissionLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
                contract = androidx.activity.result.contract.ActivityResultContracts.RequestPermission()
            ) { granted ->
                if (granted) {
                    isAlertEnabled = MatchAlertManager.toggleSubscription(
                        context = context,
                        fixture = fixture,
                        homeTeam = homeTeam,
                        awayTeam = awayTeam,
                        playersById = playersById
                    )
                }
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
                            val needsPermission = android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU &&
                                    androidx.core.content.ContextCompat.checkSelfPermission(
                                        context,
                                        android.Manifest.permission.POST_NOTIFICATIONS
                                    ) != android.content.pm.PackageManager.PERMISSION_GRANTED

                            if (needsPermission && !isAlertEnabled) {
                                permissionLauncher.launch(android.Manifest.permission.POST_NOTIFICATIONS)
                            } else {
                                val nextState = MatchAlertManager.toggleSubscription(
                                    context = context,
                                    fixture = fixture,
                                    homeTeam = homeTeam,
                                    awayTeam = awayTeam,
                                    playersById = playersById
                                )
                                isAlertEnabled = nextState
                                val msg = if (nextState) {
                                    "🔔 Match alerts ON (${homeTeam?.shortName} vs ${awayTeam?.shortName})"
                                } else {
                                    "🔕 Match alerts OFF"
                                }
                                android.widget.Toast.makeText(context, msg, android.widget.Toast.LENGTH_SHORT).show()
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
                                    else -> formatFixtureKickoff(fixture.kickoffTime)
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
                                FdrDifficultyPill(
                                    teamShort = homeTeam?.shortName ?: "HOME",
                                    difficulty = fixture.teamHDifficulty
                                )
                                FdrDifficultyPill(
                                    teamShort = awayTeam?.shortName ?: "AWAY",
                                    difficulty = fixture.teamADifficulty
                                )
                            }
                            Text(
                                text = "Live Goals, Assists & BPS leaderboard will unlock automatically at kickoff.",
                                color = FplText.copy(alpha = 0.6f),
                                fontSize = 11.sp,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                } else {
                    val statsList = fixture.stats.orEmpty()
                    val eventSections = listOf(
                        "⚽ Goals" to statsList.find { it.identifier == "goals_scored" },
                        "👟 Assists" to statsList.find { it.identifier == "assists" },
                        "🧤 Penalties Saved" to statsList.find { it.identifier == "penalties_saved" },
                        "❌ Penalties Missed" to statsList.find { it.identifier == "penalties_missed" },
                        "🥅 Own Goals" to statsList.find { it.identifier == "own_goals" },
                        "🟥 Red Cards" to statsList.find { it.identifier == "red_cards" },
                        "🟨 Yellow Cards" to statsList.find { it.identifier == "yellow_cards" }
                    ).filter { (_, group) ->
                        group != null && (!group.home.isNullOrEmpty() || !group.away.isNullOrEmpty())
                    }

                    if (eventSections.isNotEmpty()) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = "Match Events",
                                color = FplText,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.ExtraBold
                            )

                            eventSections.forEach { (title, group) ->
                                FixtureStatSectionRow(
                                    label = title,
                                    homeEntries = group?.home.orEmpty(),
                                    awayEntries = group?.away.orEmpty(),
                                    playersById = playersById,
                                    myTeamPlayerIds = myTeamPlayerIds,
                                    onPlayerClick = onPlayerClick
                                )
                            }
                        }
                    }

                    val bpsGroup = statsList.find { it.identifier == "bps" }
                    val homeBpsIds = remember(bpsGroup) {
                        bpsGroup?.home.orEmpty().map { it.element }.toSet()
                    }
                    val allBpsEntries = remember(bpsGroup) {
                        val combined = (bpsGroup?.home.orEmpty() + bpsGroup?.away.orEmpty())
                            .sortedByDescending { it.value }
                        computeProjectedBonusList(combined).take(8)
                    }

                    if (allBpsEntries.isNotEmpty()) {
                        val maxBps = (allBpsEntries.firstOrNull()?.second ?: 1).coerceAtLeast(1)

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(20.dp))
                                .background(FplSurface)
                                .border(
                                    1.dp,
                                    FplText.copy(alpha = 0.08f),
                                    RoundedCornerShape(20.dp)
                                )
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "⭐ Live BPS & Bonus",
                                    color = FplCyan,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                                Text(
                                    text = "Tap player for stats",
                                    color = FplText.copy(alpha = 0.45f),
                                    fontSize = 10.sp
                                )
                            }

                            allBpsEntries.forEachIndexed { index, (playerId, bpsValue, projectedBonus) ->
                                val player = playersById[playerId]
                                val isMyPlayer = playerId in myTeamPlayerIds
                                val clubShort = if (playerId in homeBpsIds) {
                                    homeTeam?.shortName ?: "H"
                                } else {
                                    awayTeam?.shortName ?: "A"
                                }

                                val bonusColor = when (projectedBonus) {
                                    3 -> FplGreen
                                    2 -> FplCyan
                                    1 -> FplOrange
                                    else -> FplText.copy(alpha = 0.4f)
                                }

                                val progressFraction =
                                    (bpsValue.toFloat() / maxBps.toFloat()).coerceIn(0.08f, 1f)

                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(
                                            if (isMyPlayer) FplGreen.copy(alpha = 0.14f)
                                            else FplDarkBg.copy(alpha = 0.85f)
                                        )
                                        .border(
                                            width = if (isMyPlayer) 1.dp else 0.dp,
                                            color = if (isMyPlayer) FplGreen.copy(alpha = 0.45f) else Color.Transparent,
                                            shape = RoundedCornerShape(12.dp)
                                        )
                                        .clickable(enabled = player != null) {
                                            player?.let { onPlayerClick(it) }
                                        }
                                        .padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Text(
                                                text = "#${index + 1}",
                                                color = if (projectedBonus > 0) bonusColor else FplText.copy(
                                                    alpha = 0.45f
                                                ),
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                                modifier = Modifier.width(24.dp)
                                            )
                                            Text(
                                                text = player?.name ?: "Player #$playerId",
                                                color = if (isMyPlayer) FplGreen else FplText,
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Box(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(4.dp))
                                                    .background(FplText.copy(alpha = 0.08f))
                                                    .padding(horizontal = 5.dp, vertical = 1.dp)
                                            ) {
                                                Text(
                                                    text = clubShort,
                                                    color = FplText.copy(alpha = 0.7f),
                                                    fontSize = 9.sp,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }
                                            if (isMyPlayer) {
                                                Spacer(modifier = Modifier.width(5.dp))
                                                Text(
                                                    text = "★ YOURS",
                                                    color = FplGreen,
                                                    fontSize = 8.sp,
                                                    fontWeight = FontWeight.ExtraBold
                                                )
                                            }
                                        }

                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Text(
                                                text = "$bpsValue BPS",
                                                color = FplText.copy(alpha = 0.85f),
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.ExtraBold
                                            )

                                            if (projectedBonus > 0) {
                                                Box(
                                                    modifier = Modifier
                                                        .clip(RoundedCornerShape(6.dp))
                                                        .background(bonusColor.copy(alpha = 0.22f))
                                                        .border(
                                                            0.8.dp,
                                                            bonusColor,
                                                            RoundedCornerShape(6.dp)
                                                        )
                                                        .padding(horizontal = 7.dp, vertical = 2.dp)
                                                ) {
                                                    Text(
                                                        text = "+$projectedBonus",
                                                        color = bonusColor,
                                                        fontSize = 10.sp,
                                                        fontWeight = FontWeight.ExtraBold
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(3.5.dp)
                                            .clip(CircleShape)
                                            .background(FplText.copy(alpha = 0.08f))
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth(progressFraction)
                                                .height(3.5.dp)
                                                .clip(CircleShape)
                                                .background(
                                                    if (projectedBonus > 0) bonusColor else FplCyan.copy(
                                                        alpha = 0.5f
                                                    )
                                                )
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                // ================= TAB 2: LINE-UP (التشكيلة على الملعب) =================
                MatchLineupTabContent(
                    fixture = fixture,
                    homeTeam = homeTeam,
                    awayTeam = awayTeam,
                    playersById = playersById,
                    myTeamPlayerIds = myTeamPlayerIds,
                    showHomeLineup = showHomeLineup,
                    onToggleTeam = { showHomeLineup = it },
                    onPlayerClick = onPlayerClick
                )
            }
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
            .height(40.dp)
            .clip(CircleShape)
            .background(
                if (isSelected) {
                    Brush.horizontalGradient(
                        colors = listOf(FplPurple, FplPurple.copy(alpha = 0.75f))
                    )
                } else {
                    Brush.horizontalGradient(
                        colors = listOf(FplSurface, FplSurface)
                    )
                }
            )
            .border(
                width = 1.dp,
                color = if (isSelected) FplGreen.copy(alpha = 0.75f) else FplText.copy(alpha = 0.08f),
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

private data class TeamMatchLineup(
    val formation: String,
    val isProbable: Boolean,
    val gk: List<PlayerDto>,
    val def: List<PlayerDto>,
    val mid: List<PlayerDto>,
    val fwd: List<PlayerDto>,
    val subs: List<PlayerDto>
)

@Composable
private fun MatchLineupTabContent(
    fixture: FixtureDto,
    homeTeam: TeamDto?,
    awayTeam: TeamDto?,
    playersById: Map<Int, PlayerDto>,
    myTeamPlayerIds: Set<Int>,
    showHomeLineup: Boolean,
    onToggleTeam: (Boolean) -> Unit,
    onPlayerClick: (PlayerDto) -> Unit
) {
    val activeTeam = if (showHomeLineup) homeTeam else awayTeam
    val isMatchStarted = fixture.started == true || fixture.finished || fixture.finishedProvisional

    // استخراج أحداث المباراة لعرض أيقونة هدف أو أسيست فوق اللاعب في الملعب
    val goalScorerIds = remember(fixture) {
        val g = fixture.stats.orEmpty().find { it.identifier == "goals_scored" }
        (g?.home.orEmpty() + g?.away.orEmpty()).map { it.element }.toSet()
    }
    val assisterIds = remember(fixture) {
        val a = fixture.stats.orEmpty().find { it.identifier == "assists" }
        (a?.home.orEmpty() + a?.away.orEmpty()).map { it.element }.toSet()
    }

    var eventMinutesMap: Map<Int, Int> by remember(fixture.event) { mutableStateOf(emptyMap()) }
    LaunchedEffect(fixture.event, isMatchStarted) {
        val gw = fixture.event
        if (isMatchStarted && gw != null) {
            eventMinutesMap = com.example.fawrikapl.core.network.FplNativeNetwork.fetchEventPlayerMinutes(gw)
        }
    }

    val allPlayersList = remember(playersById) { playersById.values.toList() }
    var officialResult by remember(fixture.id) {
        mutableStateOf<com.example.fawrikapl.core.data.OfficialMatchLineupResult?>(null)
    }

    LaunchedEffect(fixture.id) {
        officialResult = com.example.fawrikapl.core.data.OfficialLineupRepository.getOfficialLineup(
            fixture = fixture,
            homeTeam = homeTeam,
            awayTeam = awayTeam,
            allPlayers = allPlayersList
        )
    }

    val lineup = remember(fixture, activeTeam, playersById, showHomeLineup, eventMinutesMap, officialResult) {
        val official = officialResult
        if (official != null && official.isOfficial) {
            val starters = if (showHomeLineup) official.homeStarters else official.awayStarters
            val subs = if (showHomeLineup) official.homeSubs else official.awaySubs
            val apiFormation = if (showHomeLineup) official.homeFormation else official.awayFormation

            val gk = starters.filter { it.position == 1 }.take(1)
            val outfield = starters.filter { it.position in 2..4 }
            val defs = outfield.filter { it.position == 2 }
            val mids = outfield.filter { it.position == 3 }
            val fwds = outfield.filter { it.position == 4 }

            val formationText = apiFormation ?: "${defs.size}-${mids.size}-${fwds.size}"
            TeamMatchLineup(
                formation = formationText,
                isProbable = false,
                gk = gk,
                def = defs,
                mid = mids,
                fwd = fwds,
                subs = subs
            )
        } else {
            val bpsGroup = fixture.stats.orEmpty().find { it.identifier == "bps" }
            val activeBpsEntries = if (showHomeLineup) bpsGroup?.home.orEmpty() else bpsGroup?.away.orEmpty()

            val activePlayers: List<PlayerDto> = if (isMatchStarted && activeBpsEntries.isNotEmpty()) {
                activeBpsEntries.mapNotNull { playersById[it.element] }
            } else {
                val code = activeTeam?.code
                if (code != null) {
                    playersById.values.filter { it.teamCode == code }
                } else {
                    emptyList()
                }
            }

            buildTeamMatchLineup(
                teamPlayers = activePlayers,
                isProbable = !isMatchStarted || activeBpsEntries.isEmpty(),
                matchMinutesByPlayerId = eventMinutesMap
            )
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // مبدّل الفريقين (Home vs Away)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(FplSurface)
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            listOf(true to homeTeam, false to awayTeam).forEach { (isHome, team) ->
                val active = showHomeLineup == isHome
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (active) FplDarkBg else Color.Transparent)
                        .border(
                            width = if (active) 1.dp else 0.dp,
                            color = if (active) FplCyan.copy(alpha = 0.5f) else Color.Transparent,
                            shape = RoundedCornerShape(10.dp)
                        )
                        .clickable { onToggleTeam(isHome) }
                        .padding(vertical = 7.dp, horizontal = 8.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TeamBadgeIcon(
                        teamCode = team?.code,
                        teamShort = team?.shortName ?: if (isHome) "H" else "A",
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = team?.shortName ?: if (isHome) "Home" else "Away",
                        color = if (active) FplCyan else FplText.copy(alpha = 0.65f),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }
        }

        // بطاقة الملعب التكتيكية (مطابقة لتصميم الملعب في الصورة)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            FplSurface,
                            FplPurple.copy(alpha = 0.45f),
                            FplSurface
                        )
                    )
                )
                .border(1.dp, FplText.copy(alpha = 0.1f), RoundedCornerShape(24.dp))
        ) {
            // خطوط الملعب المرسومة بالخلفية
            Canvas(modifier = Modifier.matchParentSize()) {
                val w = size.width
                val h = size.height
                val lineColor = FplText.copy(alpha = 0.11f)
                val stroke = Stroke(width = 1.3.dp.toPx())

                // خط المنتصف ودائرة المنتصف
                drawLine(
                    color = lineColor,
                    start = Offset(0f, h * 0.5f),
                    end = Offset(w, h * 0.5f),
                    strokeWidth = 1.3.dp.toPx()
                )
                drawCircle(
                    color = lineColor,
                    radius = w * 0.16f,
                    center = Offset(w * 0.5f, h * 0.5f),
                    style = stroke
                )

                // منطقة الجزاء العلوية (عند حارس المرمى)
                val boxW = w * 0.46f
                val boxH = h * 0.13f
                drawRect(
                    color = lineColor,
                    topLeft = Offset((w - boxW) / 2f, 0f),
                    size = Size(boxW, boxH),
                    style = stroke
                )

                // منطقة الجزاء السفلية (عند المهاجمين)
                drawRect(
                    color = lineColor,
                    topLeft = Offset((w - boxW) / 2f, h - boxH),
                    size = Size(boxW, boxH),
                    style = stroke
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // سطر الخطة واسم الفريق في أعلى الملعب (مثل 4-2-2 و Chelsea في الصورة)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = lineup.formation,
                            color = FplText,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (lineup.isProbable) "PROBABLE" else "OFFICIAL",
                            color = if (lineup.isProbable) FplCyan else FplGreen,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }

                    Text(
                        text = activeTeam?.name ?: activeTeam?.shortName ?: "",
                        color = FplText.copy(alpha = 0.9f),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                // صفوف التشكيلة الـ 4 على الملعب (حارس -> دفاع -> وسط -> هجوم)
                val rows = listOf(lineup.gk, lineup.def, lineup.mid, lineup.fwd)
                rows.forEach { rowPlayers ->
                    if (rowPlayers.isNotEmpty()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            rowPlayers.forEach { player ->
                                PitchLineupPlayerNode(
                                    player = player,
                                    teamShort = activeTeam?.shortName ?: "PL",
                                    isMyPlayer = player.id in myTeamPlayerIds,
                                    hasGoal = player.id in goalScorerIds,
                                    hasAssist = player.id in assisterIds,
                                    onClick = { onPlayerClick(player) }
                                )
                            }
                        }
                    }
                }
            }
        }

        // دكة البدلاء (اللاعبون المشاركون كبدلاء أو الاحتياط المتوقع)
        if (lineup.subs.isNotEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(FplSurface)
                    .border(1.dp, FplText.copy(alpha = 0.08f), RoundedCornerShape(18.dp))
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = if (lineup.isProbable) "Bench Candidates" else "Substitutes Used",
                    color = FplCyan,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.ExtraBold
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    lineup.subs.forEach { sub ->
                        PitchLineupPlayerNode(
                            player = sub,
                            teamShort = activeTeam?.shortName ?: "PL",
                            isMyPlayer = sub.id in myTeamPlayerIds,
                            hasGoal = sub.id in goalScorerIds,
                            hasAssist = sub.id in assisterIds,
                            onClick = { onPlayerClick(sub) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PitchLineupPlayerNode(
    player: PlayerDto,
    teamShort: String,
    isMyPlayer: Boolean,
    hasGoal: Boolean,
    hasAssist: Boolean,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .width(66.dp)
            .clickable { onClick() }
    ) {
        Box(contentAlignment = Alignment.Center) {
            // الدائرة الخارجية للاعب (مطابقة للأفاتار الدائري في الصورة)
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(FplDarkBg)
                    .border(
                        width = if (isMyPlayer) 2.dp else 1.2.dp,
                        color = if (isMyPlayer) FplGreen else FplText.copy(alpha = 0.25f),
                        shape = CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                TeamKitIcon(
                    teamCode = player.teamCode.takeIf { it > 0 },
                    teamShort = teamShort,
                    isGoalkeeper = player.position == 1,
                    modifier = Modifier.size(32.dp)
                )
            }

            // شارة صغيرة عند تسجيل هدف أو صناعة أسيست
            if (hasGoal || hasAssist) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .clip(CircleShape)
                        .background(FplDarkBg)
                        .padding(horizontal = 3.dp, vertical = 1.dp)
                ) {
                    Text(
                        text = if (hasGoal) "⚽" else "👟",
                        fontSize = 9.sp
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(4.dp))

        // كبسولة اسم اللاعب أسفل الدائرة (مطابقة لكبسولة الاسم الداكنة في الصورة)
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(8.dp))
                .background(
                    if (isMyPlayer) FplGreen.copy(alpha = 0.22f)
                    else FplDarkBg.copy(alpha = 0.9f)
                )
                .border(
                    width = if (isMyPlayer) 0.8.dp else 0.dp,
                    color = if (isMyPlayer) FplGreen else Color.Transparent,
                    shape = RoundedCornerShape(8.dp)
                )
                .padding(horizontal = 6.dp, vertical = 2.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = player.name,
                color = if (isMyPlayer) FplGreen else FplText,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

private fun buildTeamMatchLineup(
    teamPlayers: List<PlayerDto>,
    isProbable: Boolean,
    matchMinutesByPlayerId: Map<Int, Int> = emptyMap()
): TeamMatchLineup {
    if (teamPlayers.isEmpty()) {
        return TeamMatchLineup("4-3-3", isProbable, emptyList(), emptyList(), emptyList(), emptyList(), emptyList())
    }

    // أثناء/بعد المباراة: نرتب بالدقائق الفعلية في الماتش أولاً ثم النقاط
    // قبل المباراة (Probable): نرتب بالدقائق الإجمالية في الموسم ثم الفورم
    val rankedPlayers = if (!isProbable && matchMinutesByPlayerId.isNotEmpty()) {
        teamPlayers.sortedWith(
            compareByDescending<PlayerDto> { matchMinutesByPlayerId[it.id] ?: 0 }
                .thenByDescending { it.totalPoints }
        )
    } else {
        teamPlayers.sortedWith(
            compareByDescending<PlayerDto> { it.minutes }
                .thenByDescending { it.totalPoints }
        )
    }

    // 1. اختيار الحارس الأساسي (الأكثر دقائق)
    val startingGk = rankedPlayers.filter { it.position == 1 }.take(1)

    // 2. اختيار أعلى 10 لاعبي ميدان مشاركة في الدقائق الفعلية (يكشف الخطة الحقيقية تلقائياً: 3-4-3, 4-5-1, 4-4-2, إلخ)
    val outfieldRanked = rankedPlayers.filter { it.position in 2..4 }
    val startingOutfield = outfieldRanked.take(10)

    val selectedDefs = startingOutfield.filter { it.position == 2 }
    val selectedMids = startingOutfield.filter { it.position == 3 }
    val selectedFwds = startingOutfield.filter { it.position == 4 }

    val pickedIds = (startingGk + startingOutfield).map { it.id }.toSet()
    val subs = rankedPlayers.filter { it.id !in pickedIds }.take(5)

    val formation = if (startingOutfield.size == 10) {
        "${selectedDefs.size}-${selectedMids.size}-${selectedFwds.size}"
    } else {
        "4-3-3"
    }

    return TeamMatchLineup(
        formation = formation,
        isProbable = isProbable,
        gk = startingGk,
        def = selectedDefs,
        mid = selectedMids,
        fwd = selectedFwds,
        subs = subs
    )
}

@Composable
private fun ScoreDigitBox(score: Int, isLive: Boolean) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .background(if (isLive) FplGreen.copy(alpha = 0.2f) else FplSurface)
            .border(
                width = 1.dp,
                color = if (isLive) FplGreen.copy(alpha = 0.5f) else FplText.copy(alpha = 0.1f),
                shape = RoundedCornerShape(12.dp)
            )
            .padding(horizontal = 14.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = "$score",
            color = if (isLive) FplGreen else FplText,
            fontSize = 24.sp,
            fontWeight = FontWeight.Black
        )
    }
}

@Composable
private fun FdrDifficultyPill(teamShort: String, difficulty: Int) {

    val bgColor = FdrPalette.bg(difficulty)
    val textColor = FdrPalette.text(difficulty)
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(bgColor)
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            text = teamShort,
            color = textColor,
            fontSize = 12.sp,
            fontWeight = FontWeight.ExtraBold
        )
        Text(
            text = "FDR $difficulty",
            color = textColor.copy(alpha = 0.85f),
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold
        )
    }
}


@Composable
private fun FixtureMatchItem(
    fixture: FixtureDto,
    homeTeam: TeamDto?,
    awayTeam: TeamDto?,
    playersById: Map<Int, PlayerDto>,
    myTeamPlayerIds: Set<Int>,
    isExpanded: Boolean,
    onToggleExpand: () -> Unit,
    onPlayerClick: (PlayerDto) -> Unit
) {
    val isFinished = fixture.finished || fixture.finishedProvisional
    val isLive = fixture.started == true && !isFinished

    val borderColor = when {
        isLive -> FplGreen.copy(alpha = 0.7f)
        isExpanded -> FplCyan.copy(alpha = 0.5f)
        else -> FplText.copy(alpha = 0.07f)
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(FplDarkBg.copy(alpha = 0.75f))
            .border(1.dp, borderColor, RoundedCornerShape(14.dp))
            .clickable { onToggleExpand() }
            .padding(horizontal = 10.dp, vertical = 9.dp)
    ) {
        // سطر النتيجة والفريقين
        Row(
            modifier = Modifier.fillMaxWidth(),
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
                    text = homeTeam?.shortName ?: "HOME",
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
                            isLive -> "${fixture.minutes}' LIVE"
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
                            text = formatFixtureKickoff(fixture.kickoffTime),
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
                    text = awayTeam?.shortName ?: "AWAY",
                    color = FplText,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }
        }

        // التفاصيل المنسدلة (الأهداف + الأسيست + جدول الـ BPS والبونص)
        if (isExpanded) {
            Spacer(modifier = Modifier.height(8.dp))
            HorizontalDivider(color = FplText.copy(alpha = 0.08f))
            Spacer(modifier = Modifier.height(8.dp))

            if (fixture.started != true && !isFinished) {
                Text(
                    text = "Match has not started yet • Live BPS & Bonus will appear at kickoff",
                    color = FplText.copy(alpha = 0.6f),
                    fontSize = 11.sp,
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                )
            } else {
                val statsList = fixture.stats.orEmpty()
                val goalsGroup = statsList.find { it.identifier == "goals_scored" }
                val assistsGroup = statsList.find { it.identifier == "assists" }
                val ownGoalsGroup = statsList.find { it.identifier == "own_goals" }
                val redCardsGroup = statsList.find { it.identifier == "red_cards" }
                val bpsGroup = statsList.find { it.identifier == "bps" }

                // 1. الأهداف
                if (goalsGroup != null && (!goalsGroup.home.isNullOrEmpty() || !goalsGroup.away.isNullOrEmpty())) {
                    FixtureStatSectionRow(
                        label = "⚽ Goals",
                        homeEntries = goalsGroup.home.orEmpty(),
                        awayEntries = goalsGroup.away.orEmpty(),
                        playersById = playersById,
                        myTeamPlayerIds = myTeamPlayerIds,
                        onPlayerClick = onPlayerClick
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                }

                // 2. الأسيست
                if (assistsGroup != null && (!assistsGroup.home.isNullOrEmpty() || !assistsGroup.away.isNullOrEmpty())) {
                    FixtureStatSectionRow(
                        label = "👟 Assists",
                        homeEntries = assistsGroup.home.orEmpty(),
                        awayEntries = assistsGroup.away.orEmpty(),
                        playersById = playersById,
                        myTeamPlayerIds = myTeamPlayerIds,
                        onPlayerClick = onPlayerClick
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                }

                // 3. الأهداف العكسية أو البطاقات الحمراء (إن وجدت)
                if (ownGoalsGroup != null && (!ownGoalsGroup.home.isNullOrEmpty() || !ownGoalsGroup.away.isNullOrEmpty())) {
                    FixtureStatSectionRow(
                        label = "🥅 Own Goals",
                        homeEntries = ownGoalsGroup.home.orEmpty(),
                        awayEntries = ownGoalsGroup.away.orEmpty(),
                        playersById = playersById,
                        myTeamPlayerIds = myTeamPlayerIds,
                        onPlayerClick = onPlayerClick
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                }

                if (redCardsGroup != null && (!redCardsGroup.home.isNullOrEmpty() || !redCardsGroup.away.isNullOrEmpty())) {
                    FixtureStatSectionRow(
                        label = "🟥 Red Cards",
                        homeEntries = redCardsGroup.home.orEmpty(),
                        awayEntries = redCardsGroup.away.orEmpty(),
                        playersById = playersById,
                        myTeamPlayerIds = myTeamPlayerIds,
                        onPlayerClick = onPlayerClick
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                }

                // 4. جدول الـ BPS المباشر وتوقعات البونص (+3 / +2 / +1)
                val allBpsEntries = remember(bpsGroup) {
                    val combined = (bpsGroup?.home.orEmpty() + bpsGroup?.away.orEmpty())
                        .sortedByDescending { it.value }
                    computeProjectedBonusList(combined).take(6)
                }

                if (allBpsEntries.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "⭐ Live BPS & Projected Bonus",
                        color = FplCyan,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Spacer(modifier = Modifier.height(6.dp))

                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        allBpsEntries.forEach { (playerId, bpsValue, projectedBonus) ->
                            val player = playersById[playerId]
                            val isMyPlayer = playerId in myTeamPlayerIds
                            val bonusColor = when (projectedBonus) {
                                3 -> FplGreen
                                2 -> FplCyan
                                1 -> FplOrange
                                else -> FplText.copy(alpha = 0.4f)
                            }

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(
                                        if (isMyPlayer) FplGreen.copy(alpha = 0.12f)
                                        else FplSurface.copy(alpha = 0.7f)
                                    )
                                    .clickable(enabled = player != null) {
                                        player?.let { onPlayerClick(it) }
                                    }
                                    .padding(horizontal = 8.dp, vertical = 5.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = player?.name ?: "Player #$playerId",
                                        color = if (isMyPlayer) FplGreen else FplText,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    if (isMyPlayer) {
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = "• IN SQUAD",
                                            color = FplGreen,
                                            fontSize = 8.sp,
                                            fontWeight = FontWeight.ExtraBold
                                        )
                                    }
                                }

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = "$bpsValue BPS",
                                        color = FplText.copy(alpha = 0.75f),
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )

                                    if (projectedBonus > 0) {
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(6.dp))
                                                .background(bonusColor.copy(alpha = 0.2f))
                                                .border(
                                                    0.8.dp,
                                                    bonusColor,
                                                    RoundedCornerShape(6.dp)
                                                )
                                                .padding(horizontal = 6.dp, vertical = 2.dp)
                                        ) {
                                            Text(
                                                text = "+$projectedBonus Bonus",
                                                color = bonusColor,
                                                fontSize = 9.sp,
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
}

@Composable
private fun FixtureStatSectionRow(
    label: String,
    homeEntries: List<FixtureStatEntryDto>,
    awayEntries: List<FixtureStatEntryDto>,
    playersById: Map<Int, PlayerDto>,
    myTeamPlayerIds: Set<Int>,
    onPlayerClick: (PlayerDto) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(FplSurface.copy(alpha = 0.55f))
            .padding(horizontal = 8.dp, vertical = 6.dp)
    ) {
        Text(
            text = label,
            color = FplGreen,
            fontSize = 10.sp,
            fontWeight = FontWeight.ExtraBold,
            modifier = Modifier.align(Alignment.CenterHorizontally)
        )
        Spacer(modifier = Modifier.height(4.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            // لاعبو المضيف (Home)
            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = Alignment.Start,
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                homeEntries.forEach { entry ->
                    val p = playersById[entry.element]
                    val isMine = entry.element in myTeamPlayerIds
                    val countSuffix = if (entry.value > 1) " (×${entry.value})" else ""
                    Text(
                        text = "${p?.name ?: "#${entry.element}"}$countSuffix",
                        color = if (isMine) FplGreen else FplText,
                        fontSize = 10.sp,
                        fontWeight = if (isMine) FontWeight.ExtraBold else FontWeight.Medium,
                        modifier = Modifier.clickable(enabled = p != null) {
                            p?.let { onPlayerClick(it) }
                        }
                    )
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            // لاعبو الضيف (Away)
            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                awayEntries.forEach { entry ->
                    val p = playersById[entry.element]
                    val isMine = entry.element in myTeamPlayerIds
                    val countSuffix = if (entry.value > 1) " (×${entry.value})" else ""
                    Text(
                        text = "${p?.name ?: "#${entry.element}"}$countSuffix",
                        color = if (isMine) FplGreen else FplText,
                        fontSize = 10.sp,
                        fontWeight = if (isMine) FontWeight.ExtraBold else FontWeight.Medium,
                        modifier = Modifier.clickable(enabled = p != null) {
                            p?.let { onPlayerClick(it) }
                        }
                    )
                }
            }
        }
    }
}

private fun computeProjectedBonusList(
    sortedBps: List<FixtureStatEntryDto>
): List<Triple<Int, Int, Int>> {
    if (sortedBps.isEmpty()) return emptyList()
    val result = mutableListOf<Triple<Int, Int, Int>>()

    for (i in sortedBps.indices) {
        val current = sortedBps[i]
        // ترتيب اللاعب الفعلي مع مراعاة التعادل في نفس عدد نقاط الـ BPS
        val rank = sortedBps.indexOfFirst { it.value == current.value } + 1
        val bonus = when (rank) {
            1 -> 3
            2 -> 2
            3 -> 1
            else -> 0
        }
        result.add(Triple(current.element, current.value, bonus))
    }
    return result
}

fun formatFixtureKickoff(iso: String?): String {
    if (iso.isNullOrBlank()) return "TBD"
    val millis = parseIsoDeadlineMillis(iso)
    if (millis <= 0L) return "TBD"
    val sdf = SimpleDateFormat("EEE HH:mm", Locale.ENGLISH)
    return sdf.format( java.util.Date(millis))
}