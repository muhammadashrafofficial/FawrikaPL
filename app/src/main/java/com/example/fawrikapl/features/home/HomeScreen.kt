package com.example.fawrikapl.features.home

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.fawrikapl.core.designsystem.TeamKitIcon
import com.example.fawrikapl.core.designsystem.bottomBarContentPadding
import com.example.fawrikapl.core.model.GameweekDto
import com.example.fawrikapl.core.model.ManagerDto
import com.example.fawrikapl.core.model.MatchStatus
import com.example.fawrikapl.core.model.PickDto
import com.example.fawrikapl.core.model.PlayerDto
import com.example.fawrikapl.core.model.SquadDisplayMode
import com.example.fawrikapl.core.model.TeamDto
import com.example.fawrikapl.core.network.fetchAllSeasonFixtures
import com.example.fawrikapl.ui.theme.FplCyan
import com.example.fawrikapl.ui.theme.FplDarkBg
import com.example.fawrikapl.ui.theme.FplGreen
import com.example.fawrikapl.ui.theme.FplOrange
import com.example.fawrikapl.ui.theme.FplPurple
import com.example.fawrikapl.ui.theme.FplSilver
import com.example.fawrikapl.ui.theme.FplSurface
import com.example.fawrikapl.ui.theme.FplText
import com.example.fawrikapl.ui.theme.Pink40
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SportsSoccer
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import com.example.fawrikapl.core.model.FixtureDto
import com.example.fawrikapl.core.network.RetrofitClient
import com.example.fawrikapl.features.market.TeamBadgeIcon
import com.example.fawrikapl.ui.theme.FplPink
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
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
    onPlayerClick: (PlayerDto) -> Unit
) {
    val baseGwId = currentGw?.id ?: 1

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
                            text = "Overall Rank: ${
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
                            text = "Enter your team ID to view your squad",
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
        DeadlineCountdownBanner(
            gwId = if (nextGw != null) nextGw.id else baseGwId + 1,
            deadlineIso = upcomingGw?.deadlineTime.orEmpty()
        )

        Spacer(modifier = Modifier.height(12.dp))

        // الضغط على Your points يفتح صفحة التشكيلات الكاملة
        GameweekBanner(
            gw = currentGw,
            manager = managerInfo,
            onYourPointsClick = { onShowSquadsPageChange(true) }
        )

        Spacer(modifier = Modifier.height(14.dp))

        if (teamsMap.isNotEmpty()) {
            LiveMatchCenterCard(
                currentGwId = baseGwId,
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
    deadlineIso: String
) {
    var resolvedGwId by remember(gwId) { mutableIntStateOf(gwId) }
    var resolvedIso by remember(deadlineIso) { mutableStateOf(deadlineIso) }

    LaunchedEffect(deadlineIso) {
        val initialMillis = parseIsoDeadlineMillis(deadlineIso)
        if (initialMillis <= System.currentTimeMillis()) {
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

    LaunchedEffect(targetMillis) {
        if (targetMillis > 0L) {
            while (true) {
                remainingMillis = (targetMillis - System.currentTimeMillis()).coerceAtLeast(0L)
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
                    text = "LIVE NOW",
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

@Composable
fun CaptainRadarCard(
    players: List<PlayerDto>,
    teamsMap: Map<Int, TeamDto>,
    onPlayerClick: (PlayerDto) -> Unit
) {
    val topCaptains = remember(players) {
        players
            .asSequence()
            .filter { it.news.isBlank() }
            .sortedByDescending { player ->
                val formVal = player.form.toDoubleOrNull() ?: 0.0
                (formVal * 12.0) + (player.totalPoints * 0.45) + ((player.goalsScored + player.assists) * 3.0)
            }
            .take(3)
            .toList()
    }

    if (topCaptains.isEmpty()) return

    Card(
        modifier = Modifier
            .fillMaxWidth(),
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
                    Text(
                        text = "Captain Radar",
                        color = FplText,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
                Text(
                    text = "Based on Form & Pts",
                    color = FplCyan,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                topCaptains.forEachIndexed { index, player ->
                    val team = teamsMap[player.teamId]
                    val rankBadgeColor = when (index) {
                        0 -> FplGreen
                        1 -> FplCyan
                        else -> FplOrange
                    }

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(14.dp))
                            .background(FplDarkBg.copy(alpha = 0.7f))
                            .border(
                                width = if (index == 0) 1.5.dp else 1.dp,
                                color = rankBadgeColor.copy(alpha = if (index == 0) 0.8f else 0.3f),
                                shape = RoundedCornerShape(14.dp)
                            )
                            .clickable { onPlayerClick(player) }
                            .padding(vertical = 10.dp, horizontal = 6.dp)
                    ) {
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
                                    .padding(3.dp)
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
                                    ),
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(6.dp))

                        Text(
                            text = player.name,
                            color = FplText,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "Form: ${player.form}",
                            color = rankBadgeColor,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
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
    onYourPointsClick: () -> Unit = {}
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = FplText)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.horizontalGradient(
                        listOf(
                            Pink40.copy(alpha = 0.85f),
                            FplPurple
                        )
                    )
                )
                .padding(horizontal = 14.dp, vertical = 16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            StatColumn(
                label = "Round average",
                value = "${gw?.averageScore ?: 0}",
                modifier = Modifier.weight(1f)
            )

            // الكارت التفاعلي في المنتصف (Your points / Highest Score)
            val centerLabel = if (manager != null) "Your points" else "Highest Score"
            val centerValue = if (manager != null) "${manager.eventPoints}" else "${gw?.highestScore ?: 0}"

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
                modifier = Modifier
                    .weight(1.3f)
                    .clip(RoundedCornerShape(18.dp))
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                FplGreen.copy(alpha = 0.24f),
                                FplGreen.copy(alpha = 0.08f)
                            )
                        )
                    )
                    .border(
                        width = 1.2.dp,
                        color = FplGreen.copy(alpha = 0.65f),
                        shape = RoundedCornerShape(18.dp)
                    )
                    .clickable { onYourPointsClick() }
                    .padding(horizontal = 10.dp, vertical = 10.dp)
            ) {
                Text(
                    text = centerLabel,
                    color = FplText.copy(alpha = 0.9f),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1
                )

                Spacer(modifier = Modifier.height(2.dp))

                Text(
                    text = centerValue,
                    color = FplGreen,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.ExtraBold,
                    lineHeight = 26.sp
                )

                Spacer(modifier = Modifier.height(4.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(FplDarkBg.copy(alpha = 0.55f))
                        .padding(horizontal = 8.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = "View Pitch",
                        color = FplGreen,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = null,
                        tint = FplGreen,
                        modifier = Modifier.size(13.dp)
                    )
                }
            }

            val totalLabel = if (manager != null) "Total points" else "Status"
            val totalValue = if (manager != null) "${manager.overallPoints}" else "Live"
            StatColumn(
                label = totalLabel,
                value = totalValue,
                modifier = Modifier.weight(1f)
            )
        }
    }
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



@Composable
fun LiveMatchCenterCard(
    currentGwId: Int,
    players: List<PlayerDto>,
    teamsMap: Map<Int, TeamDto>,
    myTeamPlayerIds: Set<Int> = emptySet(),
    onPlayerClick: (PlayerDto) -> Unit
) {
    val scope = rememberCoroutineScope()
    val playersById = remember(players) { players.associateBy { it.id } }

    var selectedGwId by remember(currentGwId) { mutableIntStateOf(currentGwId.coerceIn(1, 38)) }
    var fixtures by remember { mutableStateOf<List<FixtureDto>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    var expandedFixtureId by remember { mutableStateOf<Int?>(null) }
    var showAllMatches by remember { mutableStateOf(false) }

    suspend fun loadFixtures(gw: Int, showSpinner: Boolean = true) {
        if (showSpinner) isLoading = true
        try {
            val list = withContext(Dispatchers.IO) {
                RetrofitClient.api.getFixtures(gw)
            }
            // ترتيب المباريات: المباشر (LIVE) أولاً ثم حسب وقت البداية
            fixtures = list.sortedWith(
                compareByDescending<FixtureDto> {
                    it.started == true && !it.finished && !it.finishedProvisional
                }.thenBy { it.kickoffTime ?: "9999" }
            )
        } catch (_: Exception) {
        } finally {
            isLoading = false
        }
    }

    LaunchedEffect(selectedGwId) {
        expandedFixtureId = null
        loadFixtures(selectedGwId, showSpinner = true)
    }

    // تحديث تلقائي كل 60 ثانية إذا كانت هناك مباراة جارية حالياً (LIVE)
    val hasLiveMatch = remember(fixtures) {
        fixtures.any { it.started == true && !it.finished && !it.finishedProvisional }
    }
    LaunchedEffect(hasLiveMatch, selectedGwId) {
        if (hasLiveMatch) {
            while (true) {
                delay(60_000L)
                loadFixtures(selectedGwId, showSpinner = false)
            }
        }
    }

    val displayedFixtures = remember(fixtures, showAllMatches) {
        if (showAllMatches || fixtures.size <= 4) fixtures else fixtures.take(4)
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
                                text = "Match Center & BPS",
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
                                        text = "LIVE",
                                        color = FplGreen,
                                        fontSize = 8.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }
                            }
                        }
                        Text(
                            text = "Tap any match for More",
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
                        onClick = { scope.launch { loadFixtures(selectedGwId, showSpinner = true) } },
                        modifier = Modifier.size(28.dp)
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
                        text = "No fixtures available for GW$selectedGwId",
                        color = FplText.copy(alpha = 0.6f),
                        fontSize = 12.sp
                    )
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    displayedFixtures.forEach { fix ->
                        val isExpanded = expandedFixtureId == fix.id
                        FixtureMatchItem(
                            fixture = fix,
                            homeTeam = teamsMap[fix.teamH],
                            awayTeam = teamsMap[fix.teamA],
                            playersById = playersById,
                            myTeamPlayerIds = myTeamPlayerIds,
                            isExpanded = isExpanded,
                            onToggleExpand = {
                                expandedFixtureId = if (isExpanded) null else fix.id
                            },
                            onPlayerClick = onPlayerClick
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
                                text = if (showAllMatches) "Show Less" else "Show All ${fixtures.size} Matches",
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
    homeEntries: List<com.example.fawrikapl.core.model.FixtureStatEntryDto>,
    awayEntries: List<com.example.fawrikapl.core.model.FixtureStatEntryDto>,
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
    sortedBps: List<com.example.fawrikapl.core.model.FixtureStatEntryDto>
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

private fun formatFixtureKickoff(iso: String?): String {
    if (iso.isNullOrBlank()) return "TBD"
    val millis = parseIsoDeadlineMillis(iso)
    if (millis <= 0L) return "TBD"
    val sdf = SimpleDateFormat("EEE HH:mm", Locale.ENGLISH)
    return sdf.format( java.util.Date(millis))
}