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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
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
import androidx.compose.material.icons.filled.Timer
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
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
import com.fawrika.app.core.designsystem.AppThemeMode
import com.fawrika.app.core.designsystem.FplCyan
import com.fawrika.app.core.designsystem.FplDarkBg
import com.fawrika.app.core.designsystem.FplPurple
import com.fawrika.app.core.designsystem.ThemeState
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

    val liveMatchCount = remember(fixtures) {
        fixtures.count { it.isLiveNow() }
    }
    val hasLiveMatch = liveMatchCount > 0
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
    val remainingFixtures = remember(displayedFixtures) {
        displayedFixtures.drop(1)
    }
    val remainingDaySections = remember(remainingFixtures, isArabic) {
        groupFixturesByDay(remainingFixtures, isArabic)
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

    val isDark = ThemeState.currentMode == AppThemeMode.DARK
    val cardGradient = if (isDark) {
        listOf(FplPurple, FplSurface)
    } else {
        listOf(FplSurface, FplDarkBg.copy(alpha = 0.65f))
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(Brush.verticalGradient(colors = cardGradient))
            .border(1.dp, FplText.copy(alpha = 0.10f), RoundedCornerShape(22.dp))
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            MatchCenterHeader(
                selectedGwId = selectedGwId,
                hasLiveMatch = hasLiveMatch,
                liveMatchCount = liveMatchCount,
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

            Spacer(modifier = Modifier.height(12.dp))

            when {
                isLoading -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(96.dp),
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
                    val featuredFixture = displayedFixtures.firstOrNull()

                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        if (featuredFixture != null) {
                            FeaturedHeroMatchCard(
                                fixture = featuredFixture,
                                gwId = selectedGwId,
                                homeTeam = teamsMap[featuredFixture.teamH],
                                awayTeam = teamsMap[featuredFixture.teamA],
                                playersById = playersById,
                                myTeamPlayerIds = myTeamPlayerIds,
                                isSelected = selectedFixtureId == featuredFixture.id,
                                onClick = { selectedFixtureId = featuredFixture.id }
                            )
                        }

                        if (remainingFixtures.isNotEmpty()) {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                remainingDaySections.forEachIndexed { sectionIndex, daySection ->
                                    if (remainingDaySections.size > 1 || showAllMatches) {
                                        if (sectionIndex > 0) Spacer(modifier = Modifier.height(6.dp))
                                        MatchDayHeaderRow(
                                            title = daySection.dayTitle,
                                            matchCount = daySection.matches.size,
                                            hasLive = daySection.hasLiveMatch
                                        )
                                    }

                                    daySection.matches.forEachIndexed { idx, fix ->
                                        CompactFixtureRow(
                                            fixture = fix,
                                            gwId = selectedGwId,
                                            homeTeam = teamsMap[fix.teamH],
                                            awayTeam = teamsMap[fix.teamA],
                                            playersById = playersById,
                                            myTeamPlayerIds = myTeamPlayerIds,
                                            isSelected = selectedFixtureId == fix.id,
                                            onClick = { selectedFixtureId = fix.id }
                                        )
                                        if (idx < daySection.matches.lastIndex) {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(1.dp)
                                                    .background(FplText.copy(alpha = 0.07f))
                                            )
                                        }
                                    }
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
    liveMatchCount: Int = 0,
    onPrevGw: () -> Unit,
    onNextGw: () -> Unit,
    onRefresh: () -> Unit
) {
    val strings = LocalAppStrings.current
    val isDark = ThemeState.currentMode == AppThemeMode.DARK
    val dotBorderColor = if (isDark) FplPurple else FplSurface
    val liveSubtitle = when {
        liveMatchCount == 1 -> tr("مباشر الآن • مباراة واحدة", "Live now • 1 match")
        liveMatchCount == 2 -> tr("مباشر الآن • مباراتان", "Live now • 2 matches")
        liveMatchCount in 3..10 -> tr("مباشر الآن • $liveMatchCount مباريات", "Live now • $liveMatchCount matches")
        liveMatchCount > 10 -> tr("مباشر الآن • $liveMatchCount مباراة", "Live now • $liveMatchCount matches")
        else -> tr("مباشر الآن", "Live now")
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            modifier = Modifier
                .weight(1f)
                .padding(end = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(modifier = Modifier.size(30.dp)) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .align(Alignment.CenterStart)
                        .clip(CircleShape)
                        .background((if (hasLiveMatch) FplGreen else FplCyan).copy(alpha = 0.16f))
                        .border(0.8.dp, (if (hasLiveMatch) FplGreen else FplCyan).copy(alpha = 0.45f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.SportsSoccer,
                        contentDescription = null,
                        tint = if (hasLiveMatch) FplGreen else FplCyan,
                        modifier = Modifier.size(16.dp)
                    )
                }
                if (hasLiveMatch) {
                    Box(
                        modifier = Modifier
                            .size(9.dp)
                            .align(Alignment.TopEnd)
                            .clip(CircleShape)
                            .background(FplGreen)
                            .border(1.5.dp, dotBorderColor, CircleShape)
                    )
                }
            }
            Spacer(modifier = Modifier.width(8.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = strings.matchCenterTitle,
                    color = FplText,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = if (hasLiveMatch) liveSubtitle else strings.matchCenterSubtitle,
                    color = if (hasLiveMatch) FplGreen.copy(alpha = 0.9f) else FplText.copy(alpha = 0.55f),
                    fontSize = 10.sp,
                    fontWeight = if (hasLiveMatch) FontWeight.SemiBold else FontWeight.Normal,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(FplDarkBg.copy(alpha = 0.72f))
                    .border(0.8.dp, FplText.copy(alpha = 0.12f), CircleShape)
                    .padding(horizontal = 4.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onPrevGw,
                    enabled = selectedGwId > 1,
                    modifier = Modifier.size(24.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                        contentDescription = tr("الجولة السابقة", "Prev GW"),
                        tint = if (selectedGwId > 1) FplText else FplText.copy(alpha = 0.25f),
                        modifier = Modifier.size(16.dp)
                    )
                }

                Text(
                    text = tr("جولة $selectedGwId", "GW$selectedGwId"),
                    color = FplGreen,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.ExtraBold,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )

                IconButton(
                    onClick = onNextGw,
                    enabled = selectedGwId < 38,
                    modifier = Modifier.size(24.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = tr("الجولة التالية", "Next GW"),
                        tint = if (selectedGwId < 38) FplText else FplText.copy(alpha = 0.25f),
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(FplDarkBg.copy(alpha = 0.72f))
                    .border(0.8.dp, FplText.copy(alpha = 0.12f), CircleShape)
                    .clickable(onClick = onRefresh),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Refresh,
                    contentDescription = tr("تحديث المباريات", "Refresh Matches"),
                    tint = FplText.copy(alpha = 0.8f),
                    modifier = Modifier.size(15.dp)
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
    Box(
        modifier = Modifier.fillMaxWidth(),
        contentAlignment = Alignment.Center
    ) {
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(12.dp))
                .background(FplDarkBg.copy(alpha = 0.72f))
                .border(0.8.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(12.dp))
                .clickable(onClick = onToggle)
                .padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = if (showAllMatches) strings.showLess else strings.showAllMatches(totalCount),
                color = Color.White.copy(alpha = 0.9f),
                fontSize = 11.sp,
                fontWeight = FontWeight.ExtraBold
            )
            Spacer(modifier = Modifier.width(4.dp))
            Icon(
                imageVector = if (showAllMatches) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                contentDescription = null,
                tint = FplGreen,
                modifier = Modifier.size(16.dp)
            )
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
private fun MatchOverlayGestureBox(
    fixture: FixtureDto,
    gwId: Int,
    homeTeam: TeamDto?,
    awayTeam: TeamDto?,
    playersById: Map<Int, PlayerDto>,
    myTeamPlayerIds: Set<Int>,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable (isDraggingOverlay: Boolean) -> Unit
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

    Box(
        modifier = modifier
            .onGloballyPositioned { itemCoords = it }
            .graphicsLayer { alpha = if (isDraggingOverlay) 0.45f else 1f }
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
    ) {
        content(isDraggingOverlay)
    }
}

@Composable
private fun FeaturedHeroMatchCard(
    fixture: FixtureDto,
    gwId: Int,
    homeTeam: TeamDto?,
    awayTeam: TeamDto?,
    playersById: Map<Int, PlayerDto>,
    myTeamPlayerIds: Set<Int>,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    val strings = LocalAppStrings.current
    val isFinished = fixture.isMatchFinished()
    val isLive = fixture.isLiveNow()
    val progressFraction = when {
        isFinished -> 1f
        isLive -> (fixture.minutes.coerceIn(0, 90) / 90f)
        else -> 0f
    }

    MatchOverlayGestureBox(
        fixture = fixture,
        gwId = gwId,
        homeTeam = homeTeam,
        awayTeam = awayTeam,
        playersById = playersById,
        myTeamPlayerIds = myTeamPlayerIds,
        onClick = onClick,
        modifier = Modifier.fillMaxWidth()
    ) { isDraggingOverlay ->
        val isDark = ThemeState.currentMode == AppThemeMode.DARK
        val borderColor = when {
            isDraggingOverlay -> FplGreen
            isLive -> FplGreen.copy(alpha = 0.55f)
            isSelected -> FplCyan.copy(alpha = 0.65f)
            else -> FplText.copy(alpha = 0.12f)
        }
        val heroBaseColor = if (isDark) FplDarkBg else FplSurface
        val heroTopTint = when {
            isLive -> FplGreen.copy(alpha = if (isDark) 0.18f else 0.12f)
            isDark -> FplPurple
            else -> FplDarkBg.copy(alpha = 0.75f)
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(heroBaseColor)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            heroTopTint,
                            Color.Transparent
                        )
                    )
                )
                .border(1.dp, borderColor, RoundedCornerShape(18.dp))
        ) {
            TeamBadgeIcon(
                teamCode = homeTeam?.code,
                teamShort = homeTeam?.shortName ?: "HOM",
                modifier = Modifier
                    .size(96.dp)
                    .align(Alignment.CenterStart)
                    .offset(x = (-22).dp)
                    .alpha(0.11f)
            )
            TeamBadgeIcon(
                teamCode = awayTeam?.code,
                teamShort = awayTeam?.shortName ?: "AWY",
                modifier = Modifier
                    .size(96.dp)
                    .align(Alignment.CenterEnd)
                    .offset(x = 22.dp)
                    .alpha(0.11f)
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        TeamBadgeIcon(
                            teamCode = homeTeam?.code,
                            teamShort = homeTeam?.shortName ?: "PL",
                            modifier = Modifier.size(40.dp)
                        )
                        Text(
                            text = homeTeam?.shortName ?: strings.homeTitle,
                            color = FplText,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(
                                    when {
                                        isLive -> FplGreen.copy(alpha = 0.16f)
                                        isFinished -> FplText.copy(alpha = 0.08f)
                                        else -> FplCyan.copy(alpha = 0.14f)
                                    }
                                )
                                .border(
                                    width = 0.8.dp,
                                    color = when {
                                        isLive -> FplGreen.copy(alpha = 0.55f)
                                        isFinished -> FplText.copy(alpha = 0.18f)
                                        else -> FplCyan.copy(alpha = 0.42f)
                                    },
                                    shape = CircleShape
                                )
                                .padding(horizontal = 10.dp, vertical = 3.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                if (isLive) {
                                    Box(
                                        modifier = Modifier
                                            .size(5.dp)
                                            .clip(CircleShape)
                                            .background(FplGreen)
                                    )
                                }
                                Text(
                                    text = when {
                                        isLive -> "${strings.liveBadge} ${fixture.minutes}'"
                                        fixture.finishedProvisional && !fixture.finished -> "FT (PROV)"
                                        isFinished -> "FT"
                                        else -> formatFixtureTime12h(fixture.kickoffTime)
                                    },
                                    color = when {
                                        isLive -> FplGreen
                                        isFinished -> FplText.copy(alpha = 0.85f)
                                        else -> FplCyan
                                    },
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                        }

                        if (fixture.started == true || isFinished) {
                            Text(
                                text = "${fixture.teamHScore ?: 0} - ${fixture.teamAScore ?: 0}",
                                color = FplText,
                                fontSize = 26.sp,
                                fontWeight = FontWeight.Black,
                                letterSpacing = 1.sp
                            )
                        } else {
                            Text(
                                text = "VS",
                                color = FplCyan,
                                fontSize = 22.sp,
                                fontWeight = FontWeight.Black
                            )
                        }

                        Text(
                            text = "GW$gwId • ${tr("مباراة بارزة", "FEATURED MATCH")}",
                            color = FplText.copy(alpha = 0.5f),
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Column(
                        modifier = Modifier.weight(1f),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        TeamBadgeIcon(
                            teamCode = awayTeam?.code,
                            teamShort = awayTeam?.shortName ?: "PL",
                            modifier = Modifier.size(40.dp)
                        )
                        Text(
                            text = awayTeam?.shortName ?: strings.awayTitle,
                            color = FplText,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }

                if (isLive || isFinished) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(4.dp)
                            .clip(CircleShape)
                            .background(FplText.copy(alpha = 0.12f))
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(progressFraction.coerceAtLeast(0.06f))
                                .fillMaxHeight()
                                .clip(CircleShape)
                                .background(if (isLive) FplGreen else FplGreen.copy(alpha = 0.45f))
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CompactFixtureRow(
    fixture: FixtureDto,
    gwId: Int,
    homeTeam: TeamDto?,
    awayTeam: TeamDto?,
    playersById: Map<Int, PlayerDto>,
    myTeamPlayerIds: Set<Int>,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    val strings = LocalAppStrings.current
    val isFinished = fixture.isMatchFinished()
    val isLive = fixture.isLiveNow()

    MatchOverlayGestureBox(
        fixture = fixture,
        gwId = gwId,
        homeTeam = homeTeam,
        awayTeam = awayTeam,
        playersById = playersById,
        myTeamPlayerIds = myTeamPlayerIds,
        onClick = onClick,
        modifier = Modifier.fillMaxWidth()
    ) { isDraggingOverlay ->
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(
                    when {
                        isDraggingOverlay -> FplGreen.copy(alpha = 0.12f)
                        isSelected -> FplCyan.copy(alpha = 0.10f)
                        else -> Color.Transparent
                    }
                )
                .padding(horizontal = 4.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TeamBadgeIcon(
                        teamCode = homeTeam?.code,
                        teamShort = homeTeam?.shortName ?: "PL",
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = homeTeam?.shortName ?: strings.homeTitle,
                        color = FplText,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1
                    )
                }

                Box(
                    modifier = Modifier.width(66.dp),
                    contentAlignment = Alignment.Center
                ) {
                    if (fixture.started == true || isFinished) {
                        Text(
                            text = "${fixture.teamHScore ?: 0} - ${fixture.teamAScore ?: 0}",
                            color = if (isLive) FplGreen else FplText,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Black,
                            maxLines = 1
                        )
                    } else {
                        Text(
                            text = formatFixtureTime12h(fixture.kickoffTime),
                            color = FplCyan,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                    }
                }

                Row(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.Start,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TeamBadgeIcon(
                        teamCode = awayTeam?.code,
                        teamShort = awayTeam?.shortName ?: "PL",
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = awayTeam?.shortName ?: strings.awayTitle,
                        color = FplText,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1
                    )
                }
            }

            Box(
                modifier = Modifier.width(42.dp),
                contentAlignment = Alignment.CenterEnd
            ) {
                when {
                    isLive -> {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(FplGreen.copy(alpha = 0.16f))
                                .border(0.7.dp, FplGreen.copy(alpha = 0.55f), RoundedCornerShape(6.dp))
                                .padding(horizontal = 5.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = "${fixture.minutes}'",
                                color = FplGreen,
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }
                    isFinished -> {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(FplText.copy(alpha = 0.06f))
                                .border(0.7.dp, FplText.copy(alpha = 0.14f), RoundedCornerShape(6.dp))
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = "FT",
                                color = FplText.copy(alpha = 0.7f),
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }
                    else -> {
                        Icon(
                            imageVector = Icons.Default.Timer,
                            contentDescription = null,
                            tint = FplText.copy(alpha = 0.42f),
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }
            }
        }
    }
}
