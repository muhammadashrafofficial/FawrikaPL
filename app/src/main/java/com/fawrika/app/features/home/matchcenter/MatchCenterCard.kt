package com.fawrika.app.features.home.matchcenter

import android.content.Intent
import android.provider.Settings
import android.widget.Toast
import androidx.core.net.toUri
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SportsSoccer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fawrika.app.core.data.FixturesRepository
import com.fawrika.app.core.designsystem.TeamBadgeIcon
import com.fawrika.app.core.localization.AppLanguage
import com.fawrika.app.core.localization.LocalAppLanguage
import com.fawrika.app.core.localization.LocalAppStrings
import com.fawrika.app.core.localization.tr
import com.fawrika.app.core.model.FixtureDto
import com.fawrika.app.core.model.PlayerDto
import com.fawrika.app.core.model.TeamDto
import com.fawrika.app.core.overlay.LiveMatchOverlayService
import com.fawrika.app.features.home.cards.TeamProfileBottomSheet
import com.fawrika.app.core.designsystem.FplCyan
import com.fawrika.app.core.designsystem.FplDarkBg
import com.fawrika.app.core.designsystem.FplGreen
import com.fawrika.app.core.designsystem.FplSurface
import com.fawrika.app.core.designsystem.FplText
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private object MatchCenterUiCache {
    val fixturesByGw = java.util.concurrent.ConcurrentHashMap<Int, List<FixtureDto>>()
    val lastUpdatedByGw = java.util.concurrent.ConcurrentHashMap<Int, Long>()
}

private suspend fun fetchAndCacheGameweek(gw: Int, force: Boolean = false): List<FixtureDto> {
    val sorted = FixturesRepository.getGameweek(gw, force).sortedLiveFirst()
    if (sorted.isNotEmpty()) {
        MatchCenterUiCache.fixturesByGw[gw] = sorted
        MatchCenterUiCache.lastUpdatedByGw[gw] = System.currentTimeMillis()
    }
    return sorted
}

private suspend fun fetchOrEmpty(gw: Int): List<FixtureDto> =
    try {
        fetchAndCacheGameweek(gw, false)
    } catch (e: CancellationException) {
        throw e
    } catch (_: Exception) {
        emptyList()
    }

private suspend fun resolveActiveGameweek(currentGwId: Int, nextGwId: Int?): Int {
    var resolvedGw = currentGwId

    // 1. لو القيمة القادمة تشير للجولة التالية (is_next) فور بدء الجولة بينما الجولة السابقة ما زالت شغالة
    if (resolvedGw > 1) {
        val currentList = MatchCenterUiCache.fixturesByGw[resolvedGw] ?: fetchOrEmpty(resolvedGw)
        val currentNotStartedYet = currentList.isNotEmpty() &&
            currentList.none { it.started == true || it.isMatchFinished() }

        if (currentNotStartedYet) {
            val prevGw = resolvedGw - 1
            val prevList = MatchCenterUiCache.fixturesByGw[prevGw] ?: fetchOrEmpty(prevGw)
            if (prevList.any { !it.finished }) {
                resolvedGw = prevGw
            }
        }
    }

    // 2. لا تنتقل للجولة التالية إلا إذا كانت الجولة الحالية انتهت بالكامل (100% finished)
    val targetNext = nextGwId?.takeIf { it in 1..38 && it > resolvedGw }
    if (targetNext != null) {
        val resolvedList = MatchCenterUiCache.fixturesByGw[resolvedGw] ?: fetchOrEmpty(resolvedGw)
        if (resolvedList.isNotEmpty() && resolvedList.all { it.finished }) {
            resolvedGw = targetNext
        }
    }

    return resolvedGw
}

@Composable
fun MatchCenterCard(
    currentGwId: Int,
    players: List<PlayerDto>,
    teamsMap: Map<Int, TeamDto>,
    myTeamPlayerIds: Set<Int> = emptySet(),
    nextGwId: Int? = null,
    onPlayerClick: (PlayerDto) -> Unit
) {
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

    suspend fun loadFixtures(gw: Int, showSpinner: Boolean = true, force: Boolean = false) {
        val hasCached = !MatchCenterUiCache.fixturesByGw[gw].isNullOrEmpty()
        if (showSpinner && !hasCached) isLoading = true
        try {
            fixtures = fetchAndCacheGameweek(gw, force)
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
        } finally {
            isLoading = false
        }
    }

    // تثبيت الماتش سنتر على الجولة النشطة فعلياً ومنعه من القفز للجولة التالية طالما الحالية لم تنتهِ
    LaunchedEffect(currentGwId, nextGwId) {
        if (userPickedGw || currentGwId !in 1..38 || lastAutoGw == currentGwId) return@LaunchedEffect
        lastAutoGw = currentGwId

        val resolvedGw = resolveActiveGameweek(currentGwId, nextGwId)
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
        fixtures.any { it.isLiveNow() }
    }
    LaunchedEffect(selectedGwId) {
        while (true) {
            delay(if (fixtures.any { it.isLiveNow() }) 60_000L else 120_000L)
            if (fixtures.isEmpty() || fixtures.any { !it.finished }) {
                loadFixtures(selectedGwId, showSpinner = false, force = true)
            }
        }
    }

    val isArabic = LocalAppLanguage.current == AppLanguage.ARABIC
    val displayedFixtures = remember(fixtures, showAllMatches) {
        if (showAllMatches || fixtures.size <= 4) fixtures else fixtures.take(4)
    }
    val groupedDaySections = remember(displayedFixtures, isArabic) {
        groupFixturesByDay(displayedFixtures, isArabic)
    }
    val selectedFixture = remember(fixtures, selectedFixtureId) {
        fixtures.find { it.id == selectedFixtureId }
    }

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
            MatchCenterHeader(
                selectedGwId = selectedGwId,
                hasLiveMatch = hasLiveMatch,
                onPrevGw = {
                    if (selectedGwId > 1) {
                        userPickedGw = true
                        selectedGwId--
                    }
                },
                onNextGw = {
                    if (selectedGwId < 38) {
                        userPickedGw = true
                        selectedGwId++
                    }
                },
                onRefresh = {
                    scope.launch { loadFixtures(selectedGwId, showSpinner = true, force = true) }
                }
            )

            Spacer(modifier = Modifier.height(10.dp))

            when {
                isLoading -> {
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
                }
                fixtures.isEmpty() -> {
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
                }
                else -> {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        groupedDaySections.forEach { daySection ->
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                MatchDayHeaderRow(
                                    title = daySection.dayTitle,
                                    matchCount = daySection.matches.size,
                                    hasLive = daySection.hasLiveMatch
                                )

                                daySection.matches.forEach { fix ->
                                    FixtureMatchItem(
                                        fixture = fix,
                                        gwId = selectedGwId,
                                        homeTeam = teamsMap[fix.teamH],
                                        awayTeam = teamsMap[fix.teamA],
                                        playersById = playersById,
                                        myTeamPlayerIds = myTeamPlayerIds,
                                        isSelected = selectedFixtureId == fix.id,
                                        onClick = { selectedFixtureId = fix.id }
                                    )
                                }
                            }
                        }

                        if (fixtures.size > 4) {
                            ShowAllMatchesToggle(
                                totalCount = fixtures.size,
                                showAllMatches = showAllMatches,
                                onToggle = { showAllMatches = !showAllMatches }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MatchCenterHeader(
    selectedGwId: Int,
    hasLiveMatch: Boolean,
    onPrevGw: () -> Unit,
    onNextGw: () -> Unit,
    onRefresh: () -> Unit
) {
    val strings = LocalAppStrings.current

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
                onClick = onPrevGw,
                enabled = selectedGwId > 1,
                modifier = Modifier.size(28.dp)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                    contentDescription = tr("الجولة السابقة", "Prev GW"),
                    tint = if (selectedGwId > 1) FplGreen else FplText.copy(alpha = 0.25f),
                    modifier = Modifier.size(18.dp)
                )
            }

            Text(
                text = tr("جولة $selectedGwId", "GW$selectedGwId"),
                color = FplCyan,
                fontSize = 12.sp,
                fontWeight = FontWeight.ExtraBold,
                modifier = Modifier.padding(horizontal = 4.dp)
            )

            IconButton(
                onClick = onNextGw,
                enabled = selectedGwId < 38,
                modifier = Modifier.size(28.dp)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = tr("الجولة التالية", "Next GW"),
                    tint = if (selectedGwId < 38) FplGreen else FplText.copy(alpha = 0.25f),
                    modifier = Modifier.size(18.dp)
                )
            }

            IconButton(
                onClick = onRefresh,
                modifier = Modifier.size(28.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Refresh,
                    contentDescription = tr("تحديث المباريات", "Refresh Matches"),
                    tint = FplText.copy(alpha = 0.75f),
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

@Composable
private fun ShowAllMatchesToggle(
    totalCount: Int,
    showAllMatches: Boolean,
    onToggle: () -> Unit
) {
    val strings = LocalAppStrings.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(FplDarkBg.copy(alpha = 0.6f))
            .clickable(onClick = onToggle)
            .padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = if (showAllMatches) strings.showLess else strings.showAllMatches(totalCount),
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
            .padding(vertical = 2.dp),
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

@Composable
private fun FixtureMatchItem(
    fixture: FixtureDto,
    gwId: Int,
    homeTeam: TeamDto?,
    awayTeam: TeamDto?,
    playersById: Map<Int, PlayerDto>,
    myTeamPlayerIds: Set<Int>,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    val context = LocalContext.current
    val view = LocalView.current
    val haptics = LocalHapticFeedback.current
    val strings = LocalAppStrings.current
    val isFinished = fixture.isMatchFinished()
    val isLive = fixture.isLiveNow()

    var itemCoords by remember { mutableStateOf<LayoutCoordinates?>(null) }
    var isDraggingOverlay by remember { mutableStateOf(false) }
    var showOverlayPermissionDialog by remember { mutableStateOf(false) }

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

    if (showOverlayPermissionDialog) {
        AlertDialog(
            onDismissRequest = { showOverlayPermissionDialog = false },
            containerColor = FplSurface,
            shape = RoundedCornerShape(20.dp),
            title = {
                Text(
                    text = tr("إذن الظهور فوق التطبيقات", "Display Over Other Apps"),
                    color = FplText,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 17.sp
                )
            },
            text = {
                Text(
                    text = tr(
                        "يستخدم التطبيق إذن «الظهور فوق التطبيقات الأخرى» لعرض نتيجة المباراة المباشرة كنافذة عائمة أثناء تصفحك لتطبيقات أخرى. يمكنك إلغاء هذا الإذن في أي وقت من إعدادات النظام.",
                        "The app uses the 'Display over other apps' permission to show a floating live match score while you browse other apps. You can revoke this anytime in system settings."
                    ),
                    color = FplText.copy(alpha = 0.85f),
                    fontSize = 13.sp,
                    lineHeight = 19.sp
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showOverlayPermissionDialog = false
                        runCatching {
                            val permIntent = Intent(
                                Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                                "package:${context.packageName}".toUri()
                            ).apply {
                                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            }
                            context.startActivity(permIntent)
                        }
                    }
                ) {
                    Text(tr("فتح الإعدادات", "Open Settings"), color = FplGreen, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showOverlayPermissionDialog = false }) {
                    Text(tr("إلغاء", "Cancel"), color = FplText.copy(alpha = 0.7f))
                }
            }
        )
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .onGloballyPositioned { itemCoords = it }
            .graphicsLayer { alpha = if (isDraggingOverlay) 0.45f else 1f }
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
                        if (!Settings.canDrawOverlays(context)) {
                            showOverlayPermissionDialog = true
                            return@detectDragGesturesAfterLongPress
                        }
                        val screenPt = toScreenPoint(startOffset) ?: return@detectDragGesturesAfterLongPress
                        val statusLabel = when {
                            isLive -> "${fixture.minutes}' LIVE"
                            isFinished -> "FT"
                            else -> formatFixtureTime12h(fixture.kickoffTime)
                        }
                        val homeCode = homeTeam?.code ?: 0
                        val awayCode = awayTeam?.code ?: 0
                        val myMatchPlayers = myTeamPlayerIds
                            .mapNotNull { playersById[it] }
                            .filter { p ->
                                p.teamId == fixture.teamH || p.teamId == fixture.teamA ||
                                    (homeCode > 0 && p.teamCode == homeCode) ||
                                    (awayCode > 0 && p.teamCode == awayCode)
                            }
                            .sortedByDescending { it.gwPoints }
                            .take(6)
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
                            startScreenY = screenPt.second,
                            myPlayerIds = myMatchPlayers.map { it.id }.toIntArray(),
                            myPlayerNames = myMatchPlayers.map { it.name }.toTypedArray(),
                            myPlayerPoints = myMatchPlayers.map { it.gwPoints }.toIntArray()
                        )
                        if (started) {
                            isDraggingOverlay = true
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
        MatchRowTeamSide(
            team = homeTeam,
            fallbackName = strings.homeTitle,
            isHomeSide = true,
            modifier = Modifier.weight(1f)
        )

        FixtureScoreCenter(
            fixture = fixture,
            isLive = isLive,
            isFinished = isFinished
        )

        MatchRowTeamSide(
            team = awayTeam,
            fallbackName = strings.awayTitle,
            isHomeSide = false,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun MatchRowTeamSide(
    team: TeamDto?,
    fallbackName: String,
    isHomeSide: Boolean,
    modifier: Modifier = Modifier
) {
    val label = team?.shortName ?: fallbackName
    val badge: @Composable () -> Unit = {
        TeamBadgeIcon(
            teamCode = team?.code,
            teamShort = team?.shortName ?: "PL",
            modifier = Modifier.size(28.dp)
        )
    }
    val nameText: @Composable () -> Unit = {
        Text(
            text = label,
            color = FplText,
            fontSize = 13.sp,
            fontWeight = FontWeight.ExtraBold
        )
    }

    Row(
        modifier = modifier,
        horizontalArrangement = if (isHomeSide) Arrangement.End else Arrangement.Start,
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (isHomeSide) {
            nameText()
            Spacer(modifier = Modifier.width(8.dp))
            badge()
        } else {
            badge()
            Spacer(modifier = Modifier.width(8.dp))
            nameText()
        }
    }
}

@Composable
private fun FixtureScoreCenter(
    fixture: FixtureDto,
    isLive: Boolean,
    isFinished: Boolean
) {
    val strings = LocalAppStrings.current

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.padding(horizontal = 12.dp)
    ) {
        if (fixture.started == true || isFinished) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(if (isLive) FplGreen.copy(alpha = 0.2f) else FplSurface)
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
}
