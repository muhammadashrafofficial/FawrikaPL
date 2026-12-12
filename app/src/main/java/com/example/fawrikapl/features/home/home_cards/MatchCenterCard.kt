package com.example.fawrikapl.features.home.home_cards

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SportsSoccer
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.fawrikapl.core.data.FixturesRepository
import com.example.fawrikapl.core.data.LineupSlot
import com.example.fawrikapl.core.data.OfficialLineupRepository
import com.example.fawrikapl.core.data.OfficialMatchLineupResult
import com.example.fawrikapl.core.designsystem.FdrPalette
import com.example.fawrikapl.core.designsystem.PlayerKitOrPhoto
import com.example.fawrikapl.core.designsystem.TeamBadgeIcon
import com.example.fawrikapl.core.designsystem.TeamKitIcon
import com.example.fawrikapl.core.localization.LocalAppStrings
import com.example.fawrikapl.core.model.FixtureDto
import com.example.fawrikapl.core.model.FixtureStatEntryDto
import com.example.fawrikapl.core.model.PlayerDto
import com.example.fawrikapl.core.model.TeamDto
import com.example.fawrikapl.core.notifications.FplAlertManager
import com.example.fawrikapl.core.overlay.LiveMatchOverlayService
import com.example.fawrikapl.ui.theme.FplCyan
import com.example.fawrikapl.ui.theme.FplDarkBg
import com.example.fawrikapl.ui.theme.FplGreen
import com.example.fawrikapl.ui.theme.FplPink
import com.example.fawrikapl.ui.theme.FplPurple
import com.example.fawrikapl.ui.theme.FplSurface
import com.example.fawrikapl.ui.theme.FplText
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

private object MatchCenterUiCache {
    val fixturesByGw = mutableMapOf<Int, List<FixtureDto>>()
    val lastUpdatedByGw = mutableMapOf<Int, Long>()
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MatchCenterCard(
    currentGwId: Int,
    players: List<PlayerDto>,
    teamsMap: Map<Int, TeamDto>,
    myTeamPlayerIds: Set<Int> = emptySet(),
    nextGwId: Int? = null,
    onPlayerClick: (PlayerDto) -> Unit
) {
    val context = LocalContext.current
    val strings = LocalAppStrings.current
    val scope = rememberCoroutineScope()
    val playersById = remember(players) { players.associateBy { it.id } }

    var userPickedGw by remember { mutableStateOf(false) }
    var lastAutoGw by remember { mutableIntStateOf(-1) }
    var selectedGwId by remember {
        mutableIntStateOf(if (currentGwId in 1..38) currentGwId else 1)
    }

    var fixtures by remember(selectedGwId) {
        mutableStateOf(MatchCenterUiCache.fixturesByGw[selectedGwId].orEmpty())
    }
    var isLoading by remember(selectedGwId) {
        mutableStateOf(MatchCenterUiCache.fixturesByGw[selectedGwId].isNullOrEmpty())
    }

    var selectedFixtureId by remember { mutableStateOf<Int?>(null) }
    var profileTeamStack by remember { mutableStateOf<List<TeamDto>>(emptyList()) }
    var showAllMatches by remember { mutableStateOf(false) }

    suspend fun fetchAndCacheGameweek(gw: Int, force: Boolean = false): List<FixtureDto> {
        val list = FixturesRepository.getGameweek(gw, force)
        val sorted = list.sortedWith(
            compareByDescending<FixtureDto> {
                it.started == true && !it.finished && !it.finishedProvisional
            }.thenBy { it.kickoffTime ?: "9999" }
        )
        if (sorted.isNotEmpty()) {
            MatchCenterUiCache.fixturesByGw[gw] = sorted
            MatchCenterUiCache.lastUpdatedByGw[gw] = System.currentTimeMillis()
        }
        return sorted
    }

    suspend fun loadFixtures(gw: Int, showSpinner: Boolean = true, force: Boolean = false) {
        val hasCached = !MatchCenterUiCache.fixturesByGw[gw].isNullOrEmpty()
        if (showSpinner && !hasCached) isLoading = true
        try {
            val sorted = fetchAndCacheGameweek(gw, force)
            fixtures = sorted
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
        } finally {
            isLoading = false
        }
    }

    // تثبيت الماتش سنتر على الجولة النشطة فعلياً ومنعه من القفز للجولة التالية طالما الحالية لم تنتهِ
    LaunchedEffect(currentGwId, nextGwId) {
        if (userPickedGw || currentGwId !in 1..38) return@LaunchedEffect
        if (lastAutoGw == currentGwId) return@LaunchedEffect
        lastAutoGw = currentGwId

        var resolvedGw = currentGwId

        // 1. لو القيمة القادمة تشير للجولة التالية (is_next) فور بدء الجولة بينما الجولة السابقة ما زالت شغالة
        if (resolvedGw > 1) {
            val currentList = MatchCenterUiCache.fixturesByGw[resolvedGw]
                ?: runCatching { fetchAndCacheGameweek(resolvedGw, false) }.getOrDefault(emptyList())
            val currentNotStartedYet = currentList.isNotEmpty() &&
                    currentList.none { it.started == true || it.finished || it.finishedProvisional }

            if (currentNotStartedYet) {
                val prevGw = resolvedGw - 1
                val prevList = MatchCenterUiCache.fixturesByGw[prevGw]
                    ?: runCatching { fetchAndCacheGameweek(prevGw, false) }.getOrDefault(emptyList())
                val prevStillActive = prevList.isNotEmpty() && prevList.any { !it.finished }
                if (prevStillActive) {
                    resolvedGw = prevGw
                }
            }
        }

        // 2. لا تنتقل للجولة التالية إلا إذا كانت الجولة الحالية انتهت بالكامل (100% finished)
        val targetNext = nextGwId?.takeIf { it in 1..38 && it > resolvedGw }
        if (targetNext != null) {
            val resolvedList = MatchCenterUiCache.fixturesByGw[resolvedGw]
                ?: runCatching { fetchAndCacheGameweek(resolvedGw, false) }.getOrDefault(emptyList())
            if (resolvedList.isNotEmpty() && resolvedList.all { it.finished }) {
                resolvedGw = targetNext
            }
        }

        if (selectedGwId != resolvedGw) {
            selectedGwId = resolvedGw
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

    // تجميع المباريات المعروضة حسب اليوم مع إعطاء الأولوية للمباريات المباشرة
    val groupedDaySections = remember(displayedFixtures) {
        groupFixturesByDay(displayedFixtures)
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
                        onClick = {
                            if (selectedGwId > 1) {
                                userPickedGw = true
                                selectedGwId--
                            }
                        },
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
                        onClick = {
                            if (selectedGwId < 38) {
                                userPickedGw = true
                                selectedGwId++
                            }
                        },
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
                        },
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
                        text = strings.noFixturesAvailable(selectedGwId),
                        color = FplText.copy(alpha = 0.6f),
                        fontSize = 12.sp
                    )
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    groupedDaySections.forEach { daySection ->
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            // هيدر اليوم
                            MatchDayHeaderRow(
                                title = daySection.dayTitle,
                                matchCount = daySection.matches.size,
                                hasLive = daySection.hasLiveMatch
                            )

                            // مباريات هذا اليوم
                            daySection.matches.forEach { fix ->
                                FixtureMatchItem(
                                    fixture = fix,
                                    gwId = selectedGwId,
                                    homeTeam = teamsMap[fix.teamH],
                                    awayTeam = teamsMap[fix.teamA],
                                    isSelected = selectedFixtureId == fix.id,
                                    onClick = { selectedFixtureId = fix.id }
                                )
                            }
                        }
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
private fun MatchDayHeaderRow(
    title: String,
    matchCount: Int,
    hasLive: Boolean
) {
    val accentColor = if (hasLive) FplGreen else FplCyan

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 2.dp, bottom = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(6.dp)
                .clip(CircleShape)
                .background(accentColor)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = title,
            color = FplText.copy(alpha = 0.85f),
            fontSize = 11.sp,
            fontWeight = FontWeight.ExtraBold
        )
        Spacer(modifier = Modifier.width(8.dp))
        Box(
            modifier = Modifier
                .weight(1f)
                .height(1.dp)
                .background(FplText.copy(alpha = 0.08f))
        )
        Spacer(modifier = Modifier.width(8.dp))
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(6.dp))
                .background(accentColor.copy(alpha = 0.14f))
                .padding(horizontal = 6.dp, vertical = 1.dp)
        ) {
            Text(
                text = "$matchCount",
                color = accentColor,
                fontSize = 10.sp,
                fontWeight = FontWeight.ExtraBold
            )
        }
    }
}

private data class FixtureDaySection(
    val dayKey: String,
    val dayTitle: String,
    val matches: List<FixtureDto>,
    val hasLiveMatch: Boolean
)

private fun groupFixturesByDay(fixtures: List<FixtureDto>): List<FixtureDaySection> {
    val locale = Locale.getDefault()
    val isArabic = locale.language == "ar"
    val utcZone = TimeZone.getTimeZone("UTC")
    val localZone = TimeZone.getDefault()

    val isoParser = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US).apply {
        timeZone = utcZone
    }
    val keyFormatter = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
        timeZone = localZone
    }
    val dayDisplayFormatter = SimpleDateFormat(
        if (isArabic) "EEEE، d MMM" else "EEE, d MMM",
        locale
    ).apply {
        timeZone = localZone
    }

    val now = Calendar.getInstance(localZone)
    val todayKey = keyFormatter.format(now.time)

    val tomorrowCal = (now.clone() as Calendar).apply {
        add(Calendar.DAY_OF_YEAR, 1)
    }
    val tomorrowKey = keyFormatter.format(tomorrowCal.time)

    val yesterdayCal = (now.clone() as Calendar).apply {
        add(Calendar.DAY_OF_YEAR, -1)
    }
    val yesterdayKey = keyFormatter.format(yesterdayCal.time)

    val grouped = linkedMapOf<String, MutableList<FixtureDto>>()
    val titlesByKey = mutableMapOf<String, String>()

    for (fix in fixtures) {
        val rawKickoff = fix.kickoffTime?.take(19)
        val parsedDate = if (!rawKickoff.isNullOrBlank()) {
            try {
                isoParser.parse(rawKickoff)
            } catch (_: Exception) {
                null
            }
        } else null

        val key: String
        val title: String

        if (parsedDate != null) {
            key = keyFormatter.format(parsedDate)
            val formattedDate = dayDisplayFormatter.format(parsedDate)
            title = when (key) {
                todayKey -> if (isArabic) "اليوم • $formattedDate" else "Today • $formattedDate"
                tomorrowKey -> if (isArabic) "غداً • $formattedDate" else "Tomorrow • $formattedDate"
                yesterdayKey -> if (isArabic) "أمس • $formattedDate" else "Yesterday • $formattedDate"
                else -> formattedDate
            }
        } else {
            key = "TBD"
            title = if (isArabic) "لم يحدد الموعد بعد" else "Date TBD"
        }

        titlesByKey[key] = title
        grouped.getOrPut(key) { mutableListOf() }.add(fix)
    }

    return grouped.map { (key, dayMatches) ->
        val sortedDayMatches = dayMatches.sortedWith(
            compareByDescending<FixtureDto> {
                it.started == true && !it.finished && !it.finishedProvisional
            }.thenBy { it.kickoffTime ?: "9999" }
        )
        FixtureDaySection(
            dayKey = key,
            dayTitle = titlesByKey[key] ?: key,
            matches = sortedDayMatches,
            hasLiveMatch = sortedDayMatches.any {
                it.started == true && !it.finished && !it.finishedProvisional
            }
        )
    }.sortedByDescending { it.hasLiveMatch }
}

@Composable
private fun FixtureMatchItem(
    fixture: FixtureDto,
    gwId: Int,
    homeTeam: TeamDto?,
    awayTeam: TeamDto?,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    val context = LocalContext.current
    val view = LocalView.current
    val haptics = LocalHapticFeedback.current
    val strings = LocalAppStrings.current
    val isFinished = fixture.finished || fixture.finishedProvisional
    val isLive = fixture.started == true && !isFinished

    var itemCoords by remember { mutableStateOf<LayoutCoordinates?>(null) }
    var isDraggingOverlay by remember { mutableStateOf(false) }

    fun toScreenPoint(localOffset: Offset): Pair<Float, Float>? {
        val coords = itemCoords ?: return null
        if (!coords.isAttached) return null
        val posInWindow = coords.localToWindow(localOffset)
        val winLoc = IntArray(2)
        view.getLocationOnScreen(winLoc)
        return Pair(winLoc[0] + posInWindow.x, winLoc[1] + posInWindow.y)
    }

    val borderColor = when {
        isDraggingOverlay -> FplGreen
        isLive -> FplGreen.copy(alpha = 0.7f)
        isSelected -> FplCyan.copy(alpha = 0.7f)
        else -> FplText.copy(alpha = 0.07f)
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .onGloballyPositioned { itemCoords = it }
            .graphicsLayer {
                alpha = if (isDraggingOverlay) 0.45f else 1f
            }
            .clip(RoundedCornerShape(14.dp))
            .background(FplDarkBg.copy(alpha = 0.75f))
            .border(1.dp, borderColor, RoundedCornerShape(14.dp))
            .pointerInput(fixture.id) {
                detectTapGestures(onTap = { onClick() })
            }
            .pointerInput(fixture.id, gwId, isLive, isFinished) {
                detectDragGesturesAfterLongPress(
                    onDragStart = { startOffset ->
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        val screenPt = toScreenPoint(startOffset) ?: return@detectDragGesturesAfterLongPress
                        val statusLabel = when {
                            isLive -> "${fixture.minutes}' LIVE"
                            isFinished -> "FT"
                            else -> formatFixtureTime12h(fixture.kickoffTime)
                        }
                        val started = LiveMatchOverlayService.startDraggingMatch(
                            context = context,
                            fixtureId = fixture.id,
                            eventId = fixture.event ?: gwId,
                            homeShort = homeTeam?.shortName ?: strings.homeTitle,
                            awayShort = awayTeam?.shortName ?: strings.awayTitle,
                            homeScore = fixture.teamHScore ?: 0,
                            awayScore = fixture.teamAScore ?: 0,
                            statusText = statusLabel,
                            startScreenX = screenPt.first,
                            startScreenY = screenPt.second
                        )
                        if (started) {
                            isDraggingOverlay = true
                        } else {
                            Toast.makeText(
                                context,
                                "فعّل إذن الظهور فوق التطبيقات لسحب المباراة للشاشة الرئيسية",
                                Toast.LENGTH_LONG
                            ).show()
                        }
                    },
                    onDrag = { change, _ ->
                        if (isDraggingOverlay) {
                            change.consume()
                            toScreenPoint(change.position)?.let { (sx, sy) ->
                                LiveMatchOverlayService.updateDragPosition(sx, sy)
                            }
                        }
                    },
                    onDragEnd = {
                        if (isDraggingOverlay) {
                            isDraggingOverlay = false
                            LiveMatchOverlayService.finishDraggingMatch(
                                context = context,
                                minimizeAppToHome = true
                            )
                        }
                    },
                    onDragCancel = {
                        if (isDraggingOverlay) {
                            isDraggingOverlay = false
                            LiveMatchOverlayService.finishDraggingMatch(
                                context = context,
                                minimizeAppToHome = false
                            )
                        }
                    }
                )
            }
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
            val lifecycleOwner = LocalLifecycleOwner.current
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
                    Toast.makeText(
                        context,
                        "🔔 Match alerts ON (${homeTeam?.shortName} vs ${awayTeam?.shortName})",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }

            fun hasPostNotificationsPermission(): Boolean {
                return Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                        ContextCompat.checkSelfPermission(
                            context,
                            Manifest.permission.POST_NOTIFICATIONS
                        ) == PackageManager.PERMISSION_GRANTED
            }

            // استكمال تفعيل الجرس تلقائياً إذا عاد المستخدم من إعدادات النظام بعد منح الإذن
            DisposableEffect(lifecycleOwner, fixture.id) {
                val observer = LifecycleEventObserver { _, event ->
                    if (event == Lifecycle.Event.ON_RESUME &&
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

            val permissionLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.RequestPermission()
            ) { granted ->
                if (granted) {
                    pendingMatchAlertEnable = false
                    enableMatchAlertNow()
                } else {
                    val activity = context as? Activity
                    val permanentlyDenied =
                        Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                activity != null &&
                                !ActivityCompat.shouldShowRequestPermissionRationale(
                                    activity,
                                    Manifest.permission.POST_NOTIFICATIONS
                                )

                    if (permanentlyDenied) {
                        showNotificationSettingsDialog = true
                    } else {
                        pendingMatchAlertEnable = false
                        Toast.makeText(
                            context,
                            "⚠️ Notification permission denied",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                }
            }

            if (showNotificationSettingsDialog) {
                AlertDialog(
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
                        TextButton(
                            onClick = {
                                showNotificationSettingsDialog = false
                                val settingsIntent = Intent(
                                    Settings.ACTION_APP_NOTIFICATION_SETTINGS
                                ).apply {
                                    putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                                }
                                context.startActivity(settingsIntent)
                            }
                        ) {
                            Text("الإعدادات", color = FplGreen, fontWeight = FontWeight.Bold)
                        }
                    },
                    dismissButton = {
                        TextButton(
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
                                permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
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
                                Toast.makeText(
                                    context,
                                    msg,
                                    Toast.LENGTH_SHORT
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

            // زر مشاركة ملخص المباراة (بعد انتهاء المباراة فقط)
            if (isFinished && fixture.teamHScore != null && fixture.teamAScore != null) {
                val shareScope = rememberCoroutineScope()
                var isPreparingShare by remember(fixture.id) { mutableStateOf(false) }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(FplGreen.copy(alpha = 0.14f))
                        .border(1.dp, FplGreen.copy(alpha = 0.5f), RoundedCornerShape(16.dp))
                        .clickable(enabled = !isPreparingShare) {
                            shareScope.launch {
                                isPreparingShare = true
                                try {
                                    val summary = buildMatchShareSummary(fixture, homeTeam, awayTeam, playersById)
                                    if (summary == null) {
                                        Toast.makeText(context, "Match summary not available", Toast.LENGTH_SHORT).show()
                                    } else {
                                        MatchShareImage.share(context, summary, "Share match summary")
                                    }
                                } catch (e: kotlinx.coroutines.CancellationException) {
                                    throw e
                                } catch (_: Exception) {
                                    Toast.makeText(context, "Could not create the card", Toast.LENGTH_SHORT).show()
                                } finally {
                                    isPreparingShare = false
                                }
                            }
                        }
                        .padding(vertical = 12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (isPreparingShare) "…" else "Share match summary",
                        color = FplGreen,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }

            // 2. كارت لوحة النتيجة الرئيسية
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
                    // الفريق المضيف (يسار)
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

                    // المنتصف: شارة LIVE + الشوط + الدقيقة + النتيجة الكبيرة
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(horizontal = 8.dp)
                    ) {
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

                    // الفريق الضيف (يمين)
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

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min),
            verticalAlignment = Alignment.Top
        ) {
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

            Box(
                modifier = Modifier
                    .width(1.dp)
                    .fillMaxHeight()
                    .background(FplText.copy(alpha = 0.08f))
            )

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
        mutableStateOf<OfficialMatchLineupResult?>(null)
    }
    var isLoadingLineup by remember(fixture.id) { mutableStateOf(true) }

    LaunchedEffect(fixture.id, homeTeam, awayTeam, allPlayersList) {
        isLoadingLineup = true
        do {
            lineupResult = OfficialLineupRepository.getOfficialLineup(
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

                    LineupPitchView(
                        starters = probStarters,
                        team = activeTeam,
                        myTeamPlayerIds = myTeamPlayerIds,
                        onPlayerClick = onPlayerClick,
                        approximateNote = "Approximate positions (probable XI, not an official formation)"
                    )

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
                        onPlayerClick = onPlayerClick,
                        slots = (if (showHomeLineup) result.homeSlots else result.awaySlots).orEmpty(),
                        formation = formation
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

private fun slotDepth(abbr: String): Int? = when (abbr) {
    "CD", "CD-L", "CD-R", "LB", "RB", "LWB", "RWB", "SW" -> 1
    "DM", "DM-L", "DM-R" -> 2
    "CM", "CM-L", "CM-R", "LM", "RM" -> 3
    "AM", "AM-L", "AM-R" -> 4
    "CF", "CF-L", "CF-R", "LF", "RF" -> 5
    "F" -> 6
    else -> null
}

private fun slotLateral(abbr: String): Int = when {
    abbr == "RB" || abbr == "RM" || abbr == "RF" || abbr == "RWB" -> 0
    abbr.endsWith("-R") -> 1
    abbr == "LB" || abbr == "LM" || abbr == "LF" || abbr == "LWB" -> 4
    abbr.endsWith("-L") -> 3
    else -> 2
}

private fun lineupRowsFromSlots(
    starters: List<PlayerDto>,
    slots: Map<Int, LineupSlot>,
    formation: String?
): List<List<PlayerDto>>? {
    if (formation.isNullOrBlank() || starters.size != 11) return null
    val tokens = formation.split("-").map { it.trim() }
    val counts = tokens.mapNotNull { it.toIntOrNull() }
    if (counts.size != tokens.size || counts.size !in 3..6) return null
    if (counts.any { it <= 0 } || counts.sum() != 10) return null
    if (starters.any { slots[it.id] == null }) return null

    val gk = starters.filter { slots[it.id]?.abbreviation == "G" }
    if (gk.size != 1) return null
    val outfield = starters.filter { slots[it.id]?.abbreviation != "G" }
    if (outfield.any { slotDepth(slots[it.id]!!.abbreviation) == null }) return null

    val sorted = outfield.sortedWith(
        compareBy<PlayerDto>(
            { slotDepth(slots[it.id]!!.abbreviation)!! },
            { slots[it.id]!!.place }
        )
    )

    val rows = mutableListOf(gk)
    var start = 0
    for ((lineIndex, n) in counts.withIndex()) {
        if (lineIndex > 0 &&
            slotDepth(slots[sorted[start - 1].id]!!.abbreviation)!! >=
            slotDepth(slots[sorted[start].id]!!.abbreviation)!!
        ) return null
        rows.add(
            sorted.subList(start, start + n).sortedWith(
                compareBy<PlayerDto>(
                    { slotLateral(slots[it.id]!!.abbreviation) },
                    { slots[it.id]!!.place }
                )
            )
        )
        start += n
    }
    return rows
}

@Composable
private fun LineupPitchView(
    starters: List<PlayerDto>,
    team: TeamDto?,
    myTeamPlayerIds: Set<Int>,
    onPlayerClick: (PlayerDto) -> Unit,
    slots: Map<Int, LineupSlot> = emptyMap(),
    formation: String? = null,
    approximateNote: String = "Approximate positions (exact formation slots unavailable)"
) {
    val slotRows = remember(starters, slots, formation) {
        lineupRowsFromSlots(starters, slots, formation)
    }
    val isExactFormation = slotRows != null
    val rows: List<List<PlayerDto>> = slotRows ?: run {
        listOf(
            starters.filter { it.position == 1 },
            starters.filter { it.position == 2 },
            starters.filter { it.position == 3 },
            starters.filter { it.position == 4 }
        )
    }

    val grassDark = Color(0xFF14532D)
    val grassLight = Color(0xFF1B6B38)
    val lineColor = Color.White.copy(alpha = 0.55f)

    Column {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(440.dp)
                .clip(RoundedCornerShape(22.dp))
                .background(grassDark)
                .border(2.dp, Color.White.copy(alpha = 0.35f), RoundedCornerShape(22.dp))
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val stripes = 10
                val stripeH = size.height / stripes
                for (i in 0 until stripes) {
                    if (i % 2 == 1) {
                        drawRect(
                            color = grassLight,
                            topLeft = Offset(0f, i * stripeH),
                            size = Size(size.width, stripeH)
                        )
                    }
                }

                val strokeWidth = 3f
                drawLine(lineColor, Offset(0f, size.height / 2), Offset(size.width, size.height / 2), strokeWidth)
                drawCircle(lineColor, 100f, Offset(size.width / 2, size.height / 2), style = Stroke(strokeWidth))

                val rectWidth = size.width * 0.54f
                val rectX = (size.width - rectWidth) / 2f
                drawRect(lineColor, Offset(rectX, 0f), Size(rectWidth, 120f), style = Stroke(strokeWidth))
                drawRect(lineColor, Offset(rectX, size.height - 120f), Size(rectWidth, 120f), style = Stroke(strokeWidth))
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(vertical = 12.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                rows.forEach { rowPlayers ->
                    LineupPitchRow(rowPlayers, team, myTeamPlayerIds, onPlayerClick)
                }
            }
        }

        if (!isExactFormation) {
            Text(
                text = approximateNote,
                color = FplText.copy(alpha = 0.65f),
                fontSize = 10.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(top = 6.dp, start = 4.dp)
            )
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
                    .width(if (rowPlayers.size >= 5) 58.dp else 66.dp)
                    .clickable { onPlayerClick(player) }
            ) {
                PlayerKitOrPhoto(
                    playerCode = player.code,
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