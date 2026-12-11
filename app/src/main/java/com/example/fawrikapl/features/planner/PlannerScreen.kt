package com.example.fawrikapl.features.planner

import android.content.Context
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EditCalendar
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.fawrikapl.core.data.FixturesRepository
import com.example.fawrikapl.core.data.UserPrefs
import com.example.fawrikapl.core.designsystem.EmptyState
import com.example.fawrikapl.core.designsystem.FdrPalette
import com.example.fawrikapl.core.designsystem.TeamKitIcon
import com.example.fawrikapl.core.designsystem.bottomBarContentPadding
import com.example.fawrikapl.core.model.FixtureDto
import com.example.fawrikapl.core.model.ManagerDto
import com.example.fawrikapl.core.model.PickDto
import com.example.fawrikapl.core.model.PlayerDto
import com.example.fawrikapl.core.model.TeamDto
import com.example.fawrikapl.ui.theme.FplCyan
import com.example.fawrikapl.ui.theme.FplDarkBg
import com.example.fawrikapl.ui.theme.FplGreen
import com.example.fawrikapl.ui.theme.FplOrange
import com.example.fawrikapl.ui.theme.FplPink
import com.example.fawrikapl.ui.theme.FplPurple
import com.example.fawrikapl.ui.theme.FplSurface
import com.example.fawrikapl.ui.theme.FplText
import java.util.Locale
import kotlin.coroutines.cancellation.CancellationException
import org.json.JSONArray
import org.json.JSONObject

private fun formatMoneyTenths(tenths: Int): String =
    String.format(Locale.US, "£%.1fm", tenths / 10.0)

private fun formatPoints(v: Double): String =
    String.format(Locale.US, "%.1f", v)

private sealed interface PlannerSheetState {
    object None : PlannerSheetState
    data class PlayerActions(val playerId: Int) : PlannerSheetState
    data class TransferPicker(val outPlayerId: Int) : PlannerSheetState
}

// ------------------------------------------------------------------
// حفظ واسترجاع مسودة الخطة محلياً في SharedPreferences
// ------------------------------------------------------------------
class PlannerDraftStore(context: Context) {
    private val prefs = context.getSharedPreferences("fawrika_multi_gw_planner", Context.MODE_PRIVATE)

    data class SavedDraft(
        val initialFreeTransfers: Int,
        val actionsByGw: Map<Int, GwUserActions>
    )

    fun load(managerId: Int, firstGw: Int): SavedDraft? {
        val raw = prefs.getString("draft_$managerId", null) ?: return null
        return try {
            val root = JSONObject(raw)
            if (root.optInt("firstGw", -1) != firstGw) return null
            val ft = root.optInt("initialFt", 1).coerceIn(0, MAX_PLANNER_FREE_TRANSFERS)
            val gwsObj = root.optJSONObject("gws") ?: return SavedDraft(ft, emptyMap())

            val result = mutableMapOf<Int, GwUserActions>()
            val keys = gwsObj.keys()
            while (keys.hasNext()) {
                val gwKey = keys.next()
                val gw = gwKey.toIntOrNull() ?: continue
                val item = gwsObj.optJSONObject(gwKey) ?: continue

                val transfersArr = item.optJSONArray("transfers") ?: JSONArray()
                val transfers = buildList {
                    for (i in 0 until transfersArr.length()) {
                        val tObj = transfersArr.optJSONObject(i) ?: continue
                        val outId = tObj.optInt("out", -1)
                        val inId = tObj.optInt("in", -1)
                        if (outId > 0 && inId > 0) add(PlannedTransfer(outId, inId))
                    }
                }

                val swapsArr = item.optJSONArray("swaps") ?: JSONArray()
                val swaps = buildList {
                    for (i in 0 until swapsArr.length()) {
                        val sObj = swapsArr.optJSONObject(i) ?: continue
                        val a = sObj.optInt("a", -1)
                        val b = sObj.optInt("b", -1)
                        if (a > 0 && b > 0) add(a to b)
                    }
                }

                val capId = item.optInt("cap", -1).takeIf { it > 0 }
                val viceId = item.optInt("vice", -1).takeIf { it > 0 }

                result[gw] = GwUserActions(
                    transfers = transfers,
                    swaps = swaps,
                    captainId = capId,
                    viceCaptainId = viceId
                )
            }
            SavedDraft(ft, result)
        } catch (_: Exception) {
            null
        }
    }

    fun save(
        managerId: Int,
        firstGw: Int,
        initialFreeTransfers: Int,
        actionsByGw: Map<Int, GwUserActions>
    ) {
        if (managerId <= 0 || firstGw <= 0) return
        val gwsObj = JSONObject()
        actionsByGw.forEach { (gw, actions) ->
            if (actions.isEmpty) return@forEach
            val item = JSONObject()

            val transfersArr = JSONArray()
            actions.transfers.forEach { tr ->
                transfersArr.put(JSONObject().put("out", tr.outId).put("in", tr.inId))
            }
            item.put("transfers", transfersArr)

            val swapsArr = JSONArray()
            actions.swaps.forEach { (a, b) ->
                swapsArr.put(JSONObject().put("a", a).put("b", b))
            }
            item.put("swaps", swapsArr)

            actions.captainId?.let { item.put("cap", it) }
            actions.viceCaptainId?.let { item.put("vice", it) }
            gwsObj.put(gw.toString(), item)
        }

        val root = JSONObject()
            .put("firstGw", firstGw)
            .put("initialFt", initialFreeTransfers)
            .put("gws", gwsObj)

        prefs.edit().putString("draft_$managerId", root.toString()).apply()
    }

    fun clear(managerId: Int) {
        if (managerId <= 0) return
        prefs.edit().remove("draft_$managerId").apply()
    }
}

@OptIn(ExperimentalMaterial3Api::class)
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

    var selectedGwIndex by remember { mutableIntStateOf(0) }
    var baseFreeTransfers by remember(initialFreeTransfers) {
        mutableIntStateOf(initialFreeTransfers.coerceIn(0, MAX_PLANNER_FREE_TRANSFERS))
    }
    val actionsByGw = remember { mutableStateMapOf<Int, GwUserActions>() }

    // وضع التبديل التفاعلي على الملعب
    var subSourcePlayerId by remember { mutableStateOf<Int?>(null) }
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
                title = "Link your FPL Team ID in Account to plan upcoming Gameweeks.",
                actionLabel = if (effectiveManagerId <= 0) "Link Team ID" else null,
                onAction = if (effectiveManagerId <= 0) onGoToAccount else null
            )
        }
        return
    }

    val safeIndex = selectedGwIndex.coerceIn(0, timeline.lastIndex)
    val activeState = timeline[safeIndex]
    val activeGw = activeState.gw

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
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .padding(bottom = bottomBarContentPadding()),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // 1. الهيدر العلوي وأزرار إعادة الضبط
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Squad Planner",
                    color = FplText,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    text = "Simulate transfers, subs & captaincy ahead",
                    color = FplText.copy(alpha = 0.6f),
                    fontSize = 11.sp
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                if (activeState.hasExplicitActions) {
                    PlannerPillButton(
                        label = "Reset GW${activeGw}",
                        accent = FplCyan,
                        onClick = {
                            subSourcePlayerId = null
                            actionsByGw.remove(activeGw)
                        }
                    )
                }
                if (hasAnyPlanChanges) {
                    PlannerPillButton(
                        label = "Reset All",
                        accent = FplPink,
                        onClick = {
                            subSourcePlayerId = null
                            actionsByGw.clear()
                            draftStore.clear(effectiveManagerId)
                        }
                    )
                }
            }
        }

        // 2. شريط التنقل بين الجولات القادمة (GW Timeline)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            timeline.forEachIndexed { idx, gwState ->
                val isSelected = idx == safeIndex
                val hasChanges = gwState.hasExplicitActions
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .background(if (isSelected) FplGreen else FplSurface)
                        .border(
                            width = 1.dp,
                            color = when {
                                isSelected -> FplGreen
                                hasChanges -> FplCyan.copy(alpha = 0.7f)
                                else -> FplText.copy(alpha = 0.12f)
                            },
                            shape = RoundedCornerShape(14.dp)
                        )
                        .clickable {
                            subSourcePlayerId = null
                            selectedGwIndex = idx
                        }
                        .padding(horizontal = 14.dp, vertical = 8.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "GW ${gwState.gw}",
                            color = if (isSelected) FplPurple else FplText,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 12.sp
                        )
                        if (hasChanges) {
                            Spacer(modifier = Modifier.width(5.dp))
                            Box(
                                modifier = Modifier
                                    .size(6.dp)
                                    .clip(CircleShape)
                                    .background(if (isSelected) FplPurple else FplCyan)
                            )
                        }
                    }
                    Text(
                        text = "${formatPoints(gwState.totalProjectedXPts)} xPts",
                        color = if (isSelected) FplPurple.copy(alpha = 0.85f) else FplText.copy(alpha = 0.6f),
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp
                    )
                }
            }
        }

        // 3. شريط المؤشرات الحية للجولة المختارة (Bank / FT / Hit / xPts)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(FplSurface)
                .border(1.dp, FplText.copy(alpha = 0.08f), RoundedCornerShape(16.dp))
                .padding(vertical = 10.dp, horizontal = 8.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            PlannerMetricCell(
                label = "Bank",
                value = formatMoneyTenths(activeState.bankAfterTenths),
                valueColor = if (activeState.overBudget) FplPink else FplGreen
            )

            // التحويلات المجانية (قابلة للتعديل في أول جولة أو عرض المتاح في الجولات التالية)
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "Free Transfers",
                    color = FplText.copy(alpha = 0.55f),
                    fontSize = 10.sp
                )
                if (safeIndex == 0) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        MiniStepper("−", enabled = baseFreeTransfers > 0) { baseFreeTransfers-- }
                        Text(
                            text = "${activeState.freeTransfersAvailable}",
                            color = FplCyan,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier.padding(horizontal = 8.dp)
                        )
                        MiniStepper("+", enabled = baseFreeTransfers < MAX_PLANNER_FREE_TRANSFERS) {
                            baseFreeTransfers++
                        }
                    }
                } else {
                    Text(
                        text = "${activeState.freeTransfersAvailable} FT",
                        color = FplCyan,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }

            PlannerMetricCell(
                label = "GW Hit",
                value = if (activeState.hitPoints == 0) "0 pts" else "-${activeState.hitPoints} pts",
                valueColor = if (activeState.hitPoints == 0) FplText else FplOrange
            )

            val deltaVsBaseline = activeState.totalProjectedXPts - activeState.baselineProjectedXPts
            PlannerMetricCell(
                label = "GW xPts",
                value = formatPoints(activeState.totalProjectedXPts),
                valueColor = when {
                    deltaVsBaseline > 0.05 -> FplGreen
                    deltaVsBaseline < -0.05 -> FplPink
                    else -> FplText
                }
            )
        }

        // تنبيه وضع التبديل التفاعلي إذا كان مفعلاً
        if (subSourcePlayerId != null) {
            val sourceName = playersById[subSourcePlayerId]?.name ?: "Player"
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(FplCyan.copy(alpha = 0.16f))
                    .border(1.dp, FplCyan, RoundedCornerShape(12.dp))
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Default.SwapVert,
                        contentDescription = null,
                        tint = FplCyan,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Tap a highlighted player to swap with $sourceName",
                        color = FplText,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                IconButton(
                    onClick = { subSourcePlayerId = null },
                    modifier = Modifier.size(24.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Cancel swap",
                        tint = FplCyan,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }

        // 4. الملعب التفاعلي + الدكة
        InteractivePlannerPitch(
            gwState = activeState,
            playersById = playersById,
            teamsMap = teamsMap,
            fixtures = loadedFixtures,
            subSourcePlayerId = subSourcePlayerId,
            validSwapTargets = validSwapTargets,
            onPlayerTap = { tappedId ->
                val activeSubSource = subSourcePlayerId
                if (activeSubSource != null) {
                    when {
                        tappedId == activeSubSource -> subSourcePlayerId = null
                        tappedId in validSwapTargets -> {
                            updateGwActions(activeGw) { current ->
                                current.copy(swaps = current.swaps + (activeSubSource to tappedId))
                            }
                            subSourcePlayerId = null
                        }
                        else -> subSourcePlayerId = null
                    }
                } else {
                    activeSheet = PlannerSheetState.PlayerActions(tappedId)
                }
            }
        )

        // تحذيرات الميزانية أو حد الأندية (3 لاعبين)
        if (activeState.overBudget) {
            PlannerWarningBanner("Over budget by ${formatMoneyTenths(-activeState.bankAfterTenths)} in GW$activeGw")
        }
        if (activeState.clubLimitBreached) {
            PlannerWarningBanner("More than 3 players from the same club in GW$activeGw")
        }

        // 5. ملخص الصفقات المخططة في الجولة الحالية
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(FplSurface)
                .border(1.dp, FplText.copy(alpha = 0.08f), RoundedCornerShape(16.dp))
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "GW$activeGw Planned Transfers (${activeState.transfers.size})",
                    color = FplText,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 13.sp
                )
                if (totalHitsAcrossPlan > 0) {
                    Text(
                        text = "Total Hits: -$totalHitsAcrossPlan pts",
                        color = FplOrange,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp
                    )
                }
            }

            if (activeState.transfers.isEmpty()) {
                Text(
                    text = "Tap any player on the pitch or bench to transfer out, substitute, or change captain.",
                    color = FplText.copy(alpha = 0.55f),
                    fontSize = 11.5.sp
                )
            } else {
                activeState.transfers.forEach { move ->
                    val outP = playersById[move.outId]
                    val inP = playersById[move.inId]
                    if (outP != null && inP != null) {
                        val deltaTenths = outP.nowCost - inP.nowCost
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(FplDarkBg)
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(
                                    text = outP.name,
                                    color = FplPink,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    textDecoration = TextDecoration.LineThrough,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                    contentDescription = null,
                                    tint = FplCyan,
                                    modifier = Modifier
                                        .padding(horizontal = 6.dp)
                                        .size(14.dp)
                                )
                                Text(
                                    text = inP.name,
                                    color = FplGreen,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            Row(verticalAlignment = Alignment.CenterVertically) {
                                val deltaLabel = when {
                                    deltaTenths > 0 -> "+${formatMoneyTenths(deltaTenths)}"
                                    deltaTenths < 0 -> "-${formatMoneyTenths(-deltaTenths)}"
                                    else -> "£0.0m"
                                }
                                Text(
                                    text = deltaLabel,
                                    color = FplText.copy(alpha = 0.65f),
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Remove transfer",
                                    tint = FplText.copy(alpha = 0.6f),
                                    modifier = Modifier
                                        .size(16.dp)
                                        .clickable {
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
                        }
                    }
                }
            }
        }
    }

    // ------------------------------------------------------------------
    // BottomSheet: خيارات اللاعب أو اختيار بديل
    // ------------------------------------------------------------------
    when (val sheet = activeSheet) {
        PlannerSheetState.None -> Unit

        is PlannerSheetState.PlayerActions -> {
            val player = playersById[sheet.playerId]
            if (player != null) {
                val isStarter = activeState.squadIds.take(11).contains(player.id)
                val isCaptain = activeState.captainId == player.id
                val isVice = activeState.viceCaptainId == player.id
                val team = teamsMap[player.teamId]

                ModalBottomSheet(
                    onDismissRequest = { activeSheet = PlannerSheetState.None },
                    sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
                    containerColor = FplSurface
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 8.dp)
                            .padding(bottom = 24.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            TeamKitIcon(
                                teamCode = player.teamCode.takeIf { it > 0 } ?: team?.code,
                                teamShort = team?.shortName ?: "PL",
                                isGoalkeeper = player.position == 1,
                                modifier = Modifier.size(42.dp)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = player.name,
                                    color = FplText,
                                    fontSize = 17.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                                Text(
                                    text = "${team?.name ?: "PL"} • ${player.positionName} • ${formatMoneyTenths(player.nowCost)} • GW$activeGw xPts: ${formatPoints(activeState.starterXPtsMap[player.id] ?: 0.0)}",
                                    color = FplText.copy(alpha = 0.65f),
                                    fontSize = 11.5.sp
                                )
                            }
                        }

                        // 1. تبديل مع الدكة / الملعب
                        PlannerSheetActionRow(
                            icon = Icons.Default.SwapVert,
                            title = if (isStarter) "Substitute to Bench" else "Sub On to Starting XI",
                            subtitle = "Highlights valid formation swap options",
                            accent = FplCyan,
                            onClick = {
                                subSourcePlayerId = player.id
                                activeSheet = PlannerSheetState.None
                            }
                        )

                        // 2. بيع وشراء بديل في هذه الجولة
                        PlannerSheetActionRow(
                            icon = Icons.Default.SwapHoriz,
                            title = "Transfer Out (GW$activeGw)",
                            subtitle = "Budget available: ${formatMoneyTenths(activeState.bankAfterTenths + player.nowCost)}",
                            accent = FplGreen,
                            onClick = {
                                activeSheet = PlannerSheetState.TransferPicker(player.id)
                            }
                        )

                        // 3. تعيين كابتن / نائب كابتن (للأساسيين فقط)
                        if (isStarter) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Button(
                                    onClick = {
                                        updateGwActions(activeGw) { it.copy(captainId = player.id) }
                                        activeSheet = PlannerSheetState.None
                                    },
                                    enabled = !isCaptain,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = FplGreen,
                                        disabledContainerColor = FplDarkBg
                                    ),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text(
                                        text = if (isCaptain) "Captain (C)" else "Make Captain (C)",
                                        color = if (isCaptain) FplText.copy(alpha = 0.5f) else FplPurple,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 12.sp
                                    )
                                }

                                Button(
                                    onClick = {
                                        updateGwActions(activeGw) { it.copy(viceCaptainId = player.id) }
                                        activeSheet = PlannerSheetState.None
                                    },
                                    enabled = !isVice && !isCaptain,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = FplCyan,
                                        disabledContainerColor = FplDarkBg
                                    ),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text(
                                        text = if (isVice) "Vice (V)" else "Make Vice (V)",
                                        color = if (isVice || isCaptain) FplText.copy(alpha = 0.5f) else FplPurple,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 12.sp
                                    )
                                }
                            }
                        }

                        // 4. عرض إحصائيات اللاعب التفصيلية
                        PlannerSheetActionRow(
                            icon = Icons.Default.Info,
                            title = "View Full Player Profile",
                            subtitle = "Season stats, xG/xA & full fixture run",
                            accent = FplText.copy(alpha = 0.8f),
                            onClick = {
                                activeSheet = PlannerSheetState.None
                                onPlayerClick(player)
                            }
                        )
                    }
                }
            }
        }

        is PlannerSheetState.TransferPicker -> {
            val outPlayer = playersById[sheet.outPlayerId]
            if (outPlayer != null) {
                var searchQuery by remember { mutableStateOf("") }
                var sortMode by remember { mutableStateOf(PlannerCandidateSort.XPTS) }
                val maxBudgetTenths = activeState.bankAfterTenths + outPlayer.nowCost

                val candidates = remember(
                    outPlayer,
                    allPlayers,
                    activeState.squadIds,
                    playersById,
                    maxBudgetTenths,
                    activeGw,
                    loadedFixtures,
                    teamsMap,
                    searchQuery,
                    sortMode
                ) {
                    findReplacementCandidates(
                        outPlayer = outPlayer,
                        allPlayers = allPlayers,
                        currentSquadIds = activeState.squadIds,
                        playersById = playersById,
                        maxBudgetTenths = maxBudgetTenths,
                        targetGw = activeGw,
                        fixtures = loadedFixtures,
                        teamsMap = teamsMap,
                        query = searchQuery,
                        sort = sortMode
                    )
                }

                ModalBottomSheet(
                    onDismissRequest = { activeSheet = PlannerSheetState.None },
                    sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
                    containerColor = FplPurple
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                    ) {
                        Text(
                            text = "Replace ${outPlayer.name} (${formatMoneyTenths(outPlayer.nowCost)})",
                            color = FplText,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            text = "Max Budget: ${formatMoneyTenths(maxBudgetTenths)} • ${outPlayer.positionName}",
                            color = FplGreen,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            placeholder = {
                                Text("Search replacement or club...", color = FplText.copy(alpha = 0.5f), fontSize = 12.sp)
                            },
                            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = FplGreen) },
                            trailingIcon = if (searchQuery.isNotEmpty()) {
                                {
                                    IconButton(onClick = { searchQuery = "" }) {
                                        Icon(Icons.Default.Close, contentDescription = null, tint = FplText.copy(alpha = 0.6f))
                                    }
                                }
                            } else null,
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = FplText,
                                unfocusedTextColor = FplText,
                                focusedBorderColor = FplGreen,
                                unfocusedBorderColor = FplText.copy(alpha = 0.2f),
                                focusedContainerColor = FplSurface,
                                unfocusedContainerColor = FplSurface
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf(
                                PlannerCandidateSort.XPTS to "GW$activeGw xPts",
                                PlannerCandidateSort.FORM to "Form",
                                PlannerCandidateSort.FIXTURES to "Fixtures",
                                PlannerCandidateSort.PRICE to "Price"
                            ).forEach { (mode, label) ->
                                val selected = sortMode == mode
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(50))
                                        .background(if (selected) FplCyan else FplSurface)
                                        .clickable { sortMode = mode }
                                        .padding(vertical = 7.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = label,
                                        color = if (selected) FplPurple else FplText,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        LazyColumn(
                            modifier = Modifier.height(360.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            contentPadding = PaddingValues(bottom = 28.dp)
                        ) {
                            items(candidates, key = { it.id }) { candidate ->
                                val team = teamsMap[candidate.teamId]
                                val gwXPts = remember(candidate, activeGw, loadedFixtures, teamsMap) {
                                    projectPlayerGwPoints(
                                        candidate,
                                        resolvePlayerGwFixtures(candidate.teamId, activeGw, loadedFixtures, teamsMap)
                                    )
                                }
                                val nextFixtures = remember(candidate, activeGw, loadedFixtures, teamsMap) {
                                    (0..2).flatMap { offset ->
                                        resolvePlayerGwFixtures(
                                            teamId = candidate.teamId,
                                            gw = activeGw + offset,
                                            fixtures = loadedFixtures,
                                            teamsMap = teamsMap
                                        )
                                    }.take(3)
                                }

                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(FplSurface)
                                        .clickable {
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
                                        .padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    TeamKitIcon(
                                        teamCode = candidate.teamCode.takeIf { it > 0 } ?: team?.code,
                                        teamShort = team?.shortName ?: "PL",
                                        isGoalkeeper = candidate.position == 1,
                                        modifier = Modifier.size(32.dp)
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = candidate.name,
                                            color = FplText,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "${team?.shortName ?: "PL"} • ${formatMoneyTenths(candidate.nowCost)} • Form ${candidate.form}",
                                            color = FplText.copy(alpha = 0.6f),
                                            fontSize = 10.5.sp
                                        )
                                        if (nextFixtures.isNotEmpty()) {
                                            Spacer(modifier = Modifier.height(4.dp))
                                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                                nextFixtures.forEach { fix ->
                                                    val venue = if (fix.isHome) "H" else "A"
                                                    Box(
                                                        modifier = Modifier
                                                            .height(20.dp)
                                                            .clip(RoundedCornerShape(5.dp))
                                                            .background(FdrPalette.bg(fix.difficulty))
                                                            .padding(horizontal = 5.dp),
                                                        contentAlignment = Alignment.Center
                                                    ) {
                                                        Text(
                                                            text = "${fix.opponentShortName}($venue) ${fix.difficulty}",
                                                            color = FdrPalette.text(fix.difficulty),
                                                            fontSize = 9.sp,
                                                            lineHeight = 10.sp,
                                                            fontWeight = FontWeight.ExtraBold,
                                                            maxLines = 1,
                                                            softWrap = false,
                                                            style = TextStyle(
                                                                platformStyle = PlatformTextStyle(
                                                                    includeFontPadding = false
                                                                )
                                                            )
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                    Column(horizontalAlignment = Alignment.End) {
                                        Text(
                                            text = formatPoints(gwXPts),
                                            color = FplGreen,
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.ExtraBold
                                        )
                                        Text(
                                            text = "GW$activeGw xPts",
                                            color = FplText.copy(alpha = 0.5f),
                                            fontSize = 9.sp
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

@Composable
private fun InteractivePlannerPitch(
    gwState: ResolvedGwState,
    playersById: Map<Int, PlayerDto>,
    teamsMap: Map<Int, TeamDto>,
    fixtures: List<FixtureDto>,
    subSourcePlayerId: Int?,
    validSwapTargets: Set<Int>,
    onPlayerTap: (Int) -> Unit
) {
    val starters = remember(gwState.squadIds, playersById) {
        gwState.squadIds.take(11).mapNotNull { playersById[it] }
    }
    val bench = remember(gwState.squadIds, playersById) {
        gwState.squadIds.drop(11).mapNotNull { playersById[it] }
    }
    val rows = remember(starters) {
        listOf(
            starters.filter { it.position == 1 },
            starters.filter { it.position == 2 },
            starters.filter { it.position == 3 },
            starters.filter { it.position == 4 }
        ).filter { it.isNotEmpty() }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(Color(0xFF0A1712))
            .border(1.dp, FplText.copy(alpha = 0.08f), RoundedCornerShape(18.dp))
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            Canvas(modifier = Modifier.matchParentSize()) {
                val stripes = 8
                val stripeH = size.height / stripes
                for (i in 0 until stripes) {
                    if (i % 2 == 1) {
                        drawRect(
                            color = FplGreen.copy(alpha = 0.05f),
                            topLeft = Offset(0f, i * stripeH),
                            size = Size(size.width, stripeH)
                        )
                    }
                }
                val line = FplText.copy(alpha = 0.07f)
                val stroke = 1.dp.toPx()
                val inset = 6.dp.toPx()
                drawRect(
                    color = line,
                    topLeft = Offset(inset, inset),
                    size = Size(size.width - inset * 2f, size.height - inset * 2f),
                    style = Stroke(stroke)
                )
                drawLine(
                    color = line,
                    start = Offset(inset, size.height / 2f),
                    end = Offset(size.width - inset, size.height / 2f),
                    strokeWidth = stroke
                )
                drawCircle(
                    color = line,
                    radius = 24.dp.toPx(),
                    center = Offset(size.width / 2f, size.height / 2f),
                    style = Stroke(stroke)
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                rows.forEach { rowPlayers ->
                    val slotWidth = when {
                        rowPlayers.size >= 5 -> 60.dp
                        rowPlayers.size == 4 -> 68.dp
                        rowPlayers.size == 3 -> 76.dp
                        else -> 84.dp
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        rowPlayers.forEach { player ->
                            PlannerPitchPlayerNode(
                                player = player,
                                team = teamsMap[player.teamId],
                                gwFixtures = resolvePlayerGwFixtures(player.teamId, gwState.gw, fixtures, teamsMap),
                                rawXPts = gwState.starterXPtsMap[player.id] ?: 0.0,
                                isCaptain = gwState.captainId == player.id,
                                isViceCaptain = gwState.viceCaptainId == player.id,
                                isNewTransfer = player.id in gwState.transferredInIds,
                                isSubSource = subSourcePlayerId == player.id,
                                isValidSwapTarget = player.id in validSwapTargets,
                                isDimmed = subSourcePlayerId != null &&
                                        subSourcePlayerId != player.id &&
                                        player.id !in validSwapTargets,
                                width = slotWidth,
                                onClick = { onPlayerTap(player.id) }
                            )
                        }
                    }
                }
            }
        }

        // شريط البدلاء (Bench) أسفل الملعب
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color.Black.copy(alpha = 0.35f))
                .padding(horizontal = 6.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = "BENCH",
                color = FplText.copy(alpha = 0.55f),
                fontSize = 9.5.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 1.sp,
                modifier = Modifier.padding(start = 6.dp)
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                bench.forEachIndexed { idx, player ->
                    PlannerPitchPlayerNode(
                        player = player,
                        team = teamsMap[player.teamId],
                        gwFixtures = resolvePlayerGwFixtures(player.teamId, gwState.gw, fixtures, teamsMap),
                        rawXPts = gwState.starterXPtsMap[player.id] ?: 0.0,
                        isCaptain = false,
                        isViceCaptain = false,
                        isNewTransfer = player.id in gwState.transferredInIds,
                        isSubSource = subSourcePlayerId == player.id,
                        isValidSwapTarget = player.id in validSwapTargets,
                        isDimmed = subSourcePlayerId != null &&
                                subSourcePlayerId != player.id &&
                                player.id !in validSwapTargets,
                        benchSlotLabel = if (idx == 0) "GKP" else "SUB $idx",
                        width = 74.dp,
                        onClick = { onPlayerTap(player.id) }
                    )
                }
            }
        }
    }
}

@Composable
private fun PlannerPitchPlayerNode(
    player: PlayerDto,
    team: TeamDto?,
    gwFixtures: List<PlayerGwFixture>,
    rawXPts: Double,
    isCaptain: Boolean,
    isViceCaptain: Boolean,
    isNewTransfer: Boolean,
    isSubSource: Boolean,
    isValidSwapTarget: Boolean,
    isDimmed: Boolean,
    width: Dp,
    benchSlotLabel: String? = null,
    onClick: () -> Unit
) {
    val borderColor = when {
        isSubSource -> FplCyan
        isValidSwapTarget -> FplGreen
        isNewTransfer -> FplGreen.copy(alpha = 0.7f)
        else -> Color.Transparent
    }
    val bgColor = when {
        isSubSource -> FplCyan.copy(alpha = 0.22f)
        isValidSwapTarget -> FplGreen.copy(alpha = 0.18f)
        isNewTransfer -> FplGreen.copy(alpha = 0.10f)
        else -> Color.Black.copy(alpha = 0.28f)
    }
    val contentAlpha = if (isDimmed) 0.35f else 1f

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .width(width)
            .clip(RoundedCornerShape(10.dp))
            .background(bgColor)
            .then(
                if (borderColor != Color.Transparent) {
                    Modifier.border(1.5.dp, borderColor, RoundedCornerShape(10.dp))
                } else {
                    Modifier
                }
            )
            .clickable { onClick() }
            .padding(horizontal = 2.dp, vertical = 4.dp)
    ) {
        if (benchSlotLabel != null) {
            Text(
                text = benchSlotLabel,
                color = FplText.copy(alpha = 0.5f * contentAlpha),
                fontSize = 8.sp,
                fontWeight = FontWeight.Bold
            )
        }

        Box(
            modifier = Modifier.size(34.dp),
            contentAlignment = Alignment.Center
        ) {
            TeamKitIcon(
                teamCode = player.teamCode.takeIf { it > 0 } ?: team?.code,
                teamShort = team?.shortName ?: "PL",
                isGoalkeeper = player.position == 1,
                modifier = Modifier.size(30.dp)
            )
            if (isCaptain || isViceCaptain) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .size(16.dp)
                        .clip(CircleShape)
                        .background(if (isCaptain) FplGreen else FplCyan)
                        .border(1.dp, Color(0xFF0A1712), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (isCaptain) "C" else "V",
                        color = FplPurple,
                        fontSize = 9.5.sp,
                        lineHeight = 10.sp,
                        fontWeight = FontWeight.Black,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        softWrap = false,
                        style = TextStyle(
                            platformStyle = PlatformTextStyle(includeFontPadding = false)
                        )
                    )
                }
            } else if (isNewTransfer) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .clip(RoundedCornerShape(4.dp))
                        .background(FplGreen)
                        .border(1.dp, Color(0xFF0A1712), RoundedCornerShape(4.dp))
                        .padding(horizontal = 3.dp, vertical = 1.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "IN",
                        color = FplPurple,
                        fontSize = 7.5.sp,
                        lineHeight = 8.sp,
                        fontWeight = FontWeight.Black,
                        maxLines = 1,
                        softWrap = false,
                        style = TextStyle(
                            platformStyle = PlatformTextStyle(includeFontPadding = false)
                        )
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(2.dp))

        Text(
            text = player.name,
            color = FplText.copy(alpha = contentAlpha),
            fontSize = 9.5.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )

        // شريط الخصم القادم بألوان FDR
        val firstFix = gwFixtures.firstOrNull()
        val fixBg = if (firstFix != null) FdrPalette.bg(firstFix.difficulty) else FplDarkBg
        val fixFg = if (firstFix != null) FdrPalette.text(firstFix.difficulty) else FplText.copy(alpha = 0.5f)
        val fixLabel = when {
            gwFixtures.isEmpty() -> "BLANK"
            gwFixtures.size == 1 -> "${firstFix!!.opponentShortName} (${if (firstFix.isHome) "H" else "A"})"
            else -> gwFixtures.joinToString("+") { it.opponentShortName }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 2.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(fixBg.copy(alpha = contentAlpha))
                .padding(vertical = 1.dp, horizontal = 2.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = fixLabel,
                color = fixFg.copy(alpha = contentAlpha),
                fontSize = 8.sp,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        val displayXPts = if (isCaptain) rawXPts * 2.0 else rawXPts
        Text(
            text = "${formatPoints(displayXPts)} xPts",
            color = (if (isCaptain) FplGreen else FplCyan).copy(alpha = contentAlpha),
            fontSize = 8.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1
        )
    }
}

@Composable
private fun PlannerMetricCell(
    label: String,
    value: String,
    valueColor: Color
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, color = FplText.copy(alpha = 0.55f), fontSize = 10.sp)
        Text(value, color = valueColor, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold)
    }
}

@Composable
private fun MiniStepper(symbol: String, enabled: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(22.dp)
            .clip(CircleShape)
            .background(FplText.copy(alpha = 0.1f))
            .clickable(enabled = enabled) { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = symbol,
            color = FplText.copy(alpha = if (enabled) 1f else 0.3f),
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun PlannerPillButton(
    label: String,
    accent: Color,
    onClick: () -> Unit
) {
    Surface(
        color = FplSurface,
        shape = RoundedCornerShape(50),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.55f)),
        modifier = Modifier.clickable { onClick() }
    ) {
        Text(
            text = label,
            color = accent,
            fontSize = 11.sp,
            fontWeight = FontWeight.ExtraBold,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
        )
    }
}

@Composable
private fun PlannerWarningBanner(message: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(FplPink.copy(alpha = 0.14f))
            .border(1.dp, FplPink.copy(alpha = 0.4f), RoundedCornerShape(12.dp))
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text("!", color = FplPink, fontWeight = FontWeight.ExtraBold, fontSize = 14.sp)
        Spacer(modifier = Modifier.width(8.dp))
        Text(text = message, color = FplText, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun PlannerSheetActionRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    accent: Color,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(FplDarkBg)
            .clickable { onClick() }
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(CircleShape)
                .background(accent.copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(imageVector = icon, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, color = FplText, fontSize = 13.5.sp, fontWeight = FontWeight.Bold)
            Text(text = subtitle, color = FplText.copy(alpha = 0.6f), fontSize = 11.sp)
        }
    }
}