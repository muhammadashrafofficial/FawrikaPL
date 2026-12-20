package com.fawrika.app.features.planner

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EditCalendar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import com.fawrika.app.core.data.FixturesRepository
import com.fawrika.app.core.data.UserPrefs
import com.fawrika.app.core.designsystem.EmptyState
import com.fawrika.app.core.designsystem.bottomBarContentPadding
import com.fawrika.app.core.localization.tr
import com.fawrika.app.core.model.FixtureDto
import com.fawrika.app.core.model.ManagerDto
import com.fawrika.app.core.model.PickDto
import com.fawrika.app.core.model.PlayerDto
import com.fawrika.app.core.model.TeamDto
import kotlinx.coroutines.launch
import kotlin.coroutines.cancellation.CancellationException

@Composable
fun PlannerScreen(
    allPlayers: List<PlayerDto>,
    teamsMap: Map<Int, TeamDto>,
    fixtures: List<FixtureDto> = emptyList(),
    managerPicks: List<PickDto>,
    managerInfo: ManagerDto?,
    bankTenths: Int = 0,
    initialFreeTransfers: Int = 1,
    onPlayerClick: (PlayerDto) -> Unit = {},
    onGoToAccount: () -> Unit = {}
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val draftStore = remember(context) { PlannerDraftStore(context) }

    val effectiveManagerId = remember(managerInfo) {
        managerInfo?.id?.takeIf { it > 0 } ?: UserPrefs(context).savedManagerId ?: 0
    }

    var loadedFixtures by remember(fixtures) { mutableStateOf(fixtures) }
    LaunchedEffect(fixtures.isEmpty()) {
        if (loadedFixtures.isEmpty()) {
            try {
                loadedFixtures = FixturesRepository.getSeason()
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
            }
        }
    }

    val playersById = remember(allPlayers) { allPlayers.associateBy { it.id } }

    val upcomingGws = remember(loadedFixtures, managerInfo?.currentEvent) {
        resolveUpcomingGameweeks(
            fixtures = loadedFixtures,
            currentEventHint = managerInfo?.currentEvent ?: 1,
            count = PLANNER_GWS_COUNT
        )
    }

    var baseFreeTransfers by remember(initialFreeTransfers) {
        mutableIntStateOf(initialFreeTransfers.coerceIn(0, MAX_PLANNER_FREE_TRANSFERS))
    }
    val actionsByGw = remember { mutableStateMapOf<Int, GwUserActions>() }

    // اللاعب المحدد لشريط الإجراءات العائم فوق الملعب
    var selectedPlayerId by remember { mutableStateOf<Int?>(null) }
    // وضع التبديل التفاعلي على الملعب
    var subSourcePlayerId by remember { mutableStateOf<Int?>(null) }
    // التاب النشط في الدرج السفلي (0 = الدكة، 1 = الانتقالات)
    var bottomDockTab by remember { mutableIntStateOf(0) }
    var activeSheet by remember { mutableStateOf<PlannerSheetState>(PlannerSheetState.None) }

    // استرجاع المسودة المحفوظة عند الفتح
    var restoredSessionKey by remember { mutableStateOf<Pair<Int, Int>?>(null) }
    val firstGw = upcomingGws.firstOrNull() ?: 1
    LaunchedEffect(effectiveManagerId, firstGw, managerPicks.isNotEmpty()) {
        if (effectiveManagerId <= 0 || managerPicks.isEmpty()) return@LaunchedEffect
        val key = effectiveManagerId to firstGw
        if (restoredSessionKey == key) return@LaunchedEffect
        restoredSessionKey = key
        actionsByGw.clear()

        val saved = draftStore.load(effectiveManagerId, firstGw)
        if (saved != null) {
            baseFreeTransfers = saved.initialFreeTransfers
            actionsByGw.putAll(saved.actionsByGw)
        }
    }

    // حفظ تلقائي لأي تعديل يجريه المستخدم
    val actionsSnapshot = actionsByGw.toMap()
    LaunchedEffect(actionsSnapshot, baseFreeTransfers, restoredSessionKey) {
        if (restoredSessionKey != (effectiveManagerId to firstGw)) return@LaunchedEffect
        draftStore.save(
            managerId = effectiveManagerId,
            firstGw = firstGw,
            initialFreeTransfers = baseFreeTransfers,
            actionsByGw = actionsSnapshot
        )
    }

    val timeline = remember(
        upcomingGws,
        managerPicks,
        playersById,
        loadedFixtures,
        teamsMap,
        bankTenths,
        baseFreeTransfers,
        actionsSnapshot
    ) {
        buildPlannerTimeline(
            upcomingGws = upcomingGws,
            initialPicks = managerPicks,
            playersById = playersById,
            fixtures = loadedFixtures,
            teamsMap = teamsMap,
            initialBankTenths = bankTenths,
            initialFreeTransfers = baseFreeTransfers,
            actionsByGw = actionsSnapshot
        )
    }

    if (managerPicks.isEmpty() || timeline.isEmpty()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            EmptyState(
                icon = Icons.Default.EditCalendar,
                title = tr("اربط كود فريقك في صفحة الحساب لتخطيط الجولات القادمة.", "Link your FPL Team ID in Account to plan upcoming Gameweeks."),
                actionLabel = if (effectiveManagerId <= 0) tr("ربط كود الفريق", "Link Team ID") else null,
                onAction = if (effectiveManagerId <= 0) onGoToAccount else null
            )
        }
        return
    }

    val gwPagerState = rememberPagerState(initialPage = 0, pageCount = { timeline.size })
    val safeIndex = gwPagerState.currentPage.coerceIn(0, timeline.lastIndex)
    val activeState = timeline[safeIndex]
    val activeGw = activeState.gw

    // تصفير التحديد عند الانتقال بين الجولات
    LaunchedEffect(safeIndex) {
        selectedPlayerId = null
        subSourcePlayerId = null
    }

    val validSwapTargets = remember(subSourcePlayerId, activeState.squadIds, playersById) {
        val sourceId = subSourcePlayerId ?: return@remember emptySet()
        validSwapTargetsFor(sourceId, activeState.squadIds, playersById)
    }

    val totalHitsAcrossPlan = remember(timeline) { timeline.sumOf { it.hitPoints } }
    val hasAnyPlanChanges = remember(actionsSnapshot) { actionsSnapshot.values.any { !it.isEmpty } }

    fun updateGwActions(gw: Int, transform: (GwUserActions) -> GwUserActions) {
        val current = actionsByGw[gw] ?: GwUserActions()
        val updated = transform(current)
        if (updated.isEmpty) {
            actionsByGw.remove(gw)
        } else {
            actionsByGw[gw] = updated
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 14.dp, vertical = 8.dp)
            .padding(bottom = bottomBarContentPadding()),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // 1. الهيدر العلوي المختصر
        PlannerHeader(
            hasAnyPlanChanges = hasAnyPlanChanges,
            onResetAll = {
                selectedPlayerId = null
                subSourcePlayerId = null
                actionsByGw.clear()
                draftStore.clear(effectiveManagerId)
            }
        )

        // 2. كاروسيل الجولات القادمة القابل للسحب
        PlannerGwCarousel(
            timeline = timeline,
            pagerState = gwPagerState,
            onSelectPage = { targetPage ->
                scope.launch { gwPagerState.animateScrollToPage(targetPage) }
            }
        )

        // 3. شريط المؤشرات المدمج (Bank / FT +/- / Hits / Reset GW)
        PlannerMetricsBar(
            activeState = activeState,
            isFirstGw = safeIndex == 0,
            baseFreeTransfers = baseFreeTransfers,
            onDecrementFreeTransfers = { baseFreeTransfers-- },
            onIncrementFreeTransfers = { baseFreeTransfers++ },
            onResetGw = {
                selectedPlayerId = null
                subSourcePlayerId = null
                actionsByGw.remove(activeGw)
            }
        )

        // تحذيرات الميزانية أو حد الأندية (3 لاعبين)
        if (activeState.overBudget) {
            PlannerWarningBanner(
                tr(
                    "تجاوزت الميزانية بمقدار ${formatMoneyTenths(-activeState.bankAfterTenths)} في الجولة $activeGw",
                    "Over budget by ${formatMoneyTenths(-activeState.bankAfterTenths)} in GW$activeGw"
                )
            )
        }
        if (activeState.clubLimitBreached) {
            PlannerWarningBanner(
                tr(
                    "أكثر من 3 لاعبين من نفس النادي في الجولة $activeGw",
                    "More than 3 players from the same club in GW$activeGw"
                )
            )
        }

        // تنبيه وضع التبديل التفاعلي إذا كان مفعلاً
        if (subSourcePlayerId != null) {
            PlannerSwapBanner(
                sourceName = playersById[subSourcePlayerId]?.name ?: tr("اللاعب", "Player"),
                onCancel = { subSourcePlayerId = null }
            )
        }

        // 4. الملعب المسطح العصري + شريط الإجراءات العائم + الدرج السفلي الموحد (الدكة / الانتقالات)
        InteractivePlannerPitch(
            gwState = activeState,
            playersById = playersById,
            teamsMap = teamsMap,
            fixtures = loadedFixtures,
            selectedPlayerId = selectedPlayerId,
            subSourcePlayerId = subSourcePlayerId,
            validSwapTargets = validSwapTargets,
            bottomDockTab = bottomDockTab,
            totalHitsAcrossPlan = totalHitsAcrossPlan,
            onSelectBottomDockTab = { bottomDockTab = it },
            onPlayerTap = { tappedId ->
                val activeSubSource = subSourcePlayerId
                if (activeSubSource != null) {
                    when {
                        tappedId == activeSubSource -> subSourcePlayerId = null
                        tappedId in validSwapTargets -> {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            updateGwActions(activeGw) { current ->
                                current.copy(swaps = current.swaps + (activeSubSource to tappedId))
                            }
                            subSourcePlayerId = null
                        }
                        else -> subSourcePlayerId = null
                    }
                } else {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    selectedPlayerId = if (selectedPlayerId == tappedId) null else tappedId
                }
            },
            onStartSubstitute = { playerId ->
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                subSourcePlayerId = playerId
                selectedPlayerId = null
                bottomDockTab = 0 // فتح تبويب الدكة تلقائياً لسهولة التبديل
            },
            onOpenTransferPicker = { playerId ->
                selectedPlayerId = null
                activeSheet = PlannerSheetState.TransferPicker(playerId)
            },
            onMakeCaptain = { playerId ->
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                updateGwActions(activeGw) { it.copy(captainId = playerId) }
                selectedPlayerId = null
            },
            onMakeViceCaptain = { playerId ->
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                updateGwActions(activeGw) { it.copy(viceCaptainId = playerId) }
                selectedPlayerId = null
            },
            onViewProfile = { player ->
                selectedPlayerId = null
                onPlayerClick(player)
            },
            onDismissSelection = { selectedPlayerId = null },
            onRemoveTransfer = { move ->
                updateGwActions(activeGw) { cur ->
                    cur.copy(
                        transfers = cur.transfers.filterNot {
                            it.outId == move.outId && it.inId == move.inId
                        }
                    )
                }
            }
        )
    }

    // BottomSheet: اختيار البديل عند تنفيذ صفقة انتقال
    when (val sheet = activeSheet) {
        is PlannerSheetState.TransferPicker -> {
            val outPlayer = playersById[sheet.outPlayerId]
            if (outPlayer != null) {
                PlannerTransferPickerSheet(
                    outPlayer = outPlayer,
                    allPlayers = allPlayers,
                    activeState = activeState,
                    playersById = playersById,
                    activeGw = activeGw,
                    fixtures = loadedFixtures,
                    teamsMap = teamsMap,
                    onDismiss = { activeSheet = PlannerSheetState.None },
                    onSelectCandidate = { candidate ->
                        updateGwActions(activeGw) { cur ->
                            val chainedMove = cur.transfers.firstOrNull { it.inId == outPlayer.id }
                            val updatedTransfers = if (chainedMove != null) {
                                cur.transfers.map {
                                    if (it.inId == outPlayer.id) PlannedTransfer(chainedMove.outId, candidate.id)
                                    else it
                                }
                            } else {
                                cur.transfers + PlannedTransfer(outPlayer.id, candidate.id)
                            }
                            cur.copy(transfers = updatedTransfers)
                        }
                        activeSheet = PlannerSheetState.None
                    }
                )
            }
        }
        else -> Unit
    }
}
