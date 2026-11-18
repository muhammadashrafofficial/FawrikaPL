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
        colors = CardDefaults.cardColors(containerColor = FplSurface)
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