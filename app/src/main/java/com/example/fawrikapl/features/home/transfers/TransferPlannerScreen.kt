// ==========================================
// File: TransferPlannerScreen.kt
// كارت Home + شاشة مخطط التحويلات (على الورق، مفيش تنفيذ حقيقي)
// ==========================================

package com.example.fawrikapl.features.home.transfers

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.ExperimentalMaterial3Api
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
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.fawrikapl.core.designsystem.EmptyState
import com.example.fawrikapl.core.designsystem.FdrPalette
import com.example.fawrikapl.core.designsystem.FplHomeSkeleton
import com.example.fawrikapl.core.designsystem.TeamKitIcon
import com.example.fawrikapl.core.designsystem.bottomBarContentPadding
import com.example.fawrikapl.core.data.TransferPlanDraft
import com.example.fawrikapl.core.data.TransferPlanDraftMove
import com.example.fawrikapl.core.data.UserPrefs
import com.example.fawrikapl.core.localization.AppStrings
import com.example.fawrikapl.core.localization.LocalAppStrings
import com.example.fawrikapl.core.model.PickDto
import com.example.fawrikapl.core.model.PlayerDto
import com.example.fawrikapl.core.model.TeamDto
import com.example.fawrikapl.ui.theme.FplCyan
import com.example.fawrikapl.ui.theme.FplGreen
import com.example.fawrikapl.ui.theme.FplOrange
import com.example.fawrikapl.ui.theme.FplPink
import com.example.fawrikapl.ui.theme.FplPurple
import com.example.fawrikapl.ui.theme.FplSurface
import com.example.fawrikapl.ui.theme.FplText
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Locale

private fun money(tenths: Int): String = String.format(Locale.US, "£%.1fm", tenths / 10.0)
private fun oneDecimal(v: Double): String = String.format(Locale.US, "%.1f", v)
private fun signed(v: Double): String = (if (v >= 0) "+" else "") + oneDecimal(v)

private sealed interface TransferSheet {
    object None : TransferSheet
    object PickOut : TransferSheet
    data class PickIn(val outId: Int) : TransferSheet
}

// ------------------------------------------------------------------
// كارت الـHome
// ------------------------------------------------------------------
@Composable
fun TransferPlannerHomeCard(
    state: TransferPlanState,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    val footer = (state as? TransferPlanState.Ready)?.let { strings.trBankLabel + " " + money(it.data.bankTenths) }
    Column(
        modifier = modifier
            .height(132.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(FplSurface)
            .border(BorderStroke(1.5.dp, FplGreen.copy(alpha = 0.6f)), RoundedCornerShape(18.dp))
            .clickable { onClick() }
            .padding(horizontal = 12.dp, vertical = 11.dp),
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(CircleShape)
                    .background(FplGreen.copy(alpha = 0.18f))
                    .border(1.dp, FplGreen, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Default.SwapHoriz, contentDescription = null, tint = FplGreen, modifier = Modifier.size(17.dp))
            }
            Spacer(modifier = Modifier.weight(1f))
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = FplGreen.copy(alpha = 0.85f),
                modifier = Modifier.size(18.dp)
            )
        }
        Text(
            text = strings.trHomeCardTitle,
            color = FplGreen,
            fontSize = 9.sp,
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = 0.8.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = strings.trHomeCardSubtitleShort,
            color = FplText,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            lineHeight = 15.sp,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(modifier = Modifier.weight(1f))
        if (footer != null) {
            Text(
                text = footer,
                color = FplText.copy(alpha = 0.65f),
                fontSize = 10.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

// ------------------------------------------------------------------
// الشاشة الكاملة
// ------------------------------------------------------------------
@Composable
fun TransferPlannerScreen(
    state: TransferPlanState,
    allPlayers: List<PlayerDto>,
    teamsMap: Map<Int, TeamDto>,
    managerPicks: List<PickDto>,
    onRetry: () -> Unit,
    onBack: () -> Unit,
    teamName: String = ""
) {
    val strings = LocalAppStrings.current
    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(FplSurface)
                    .border(1.dp, FplText.copy(alpha = 0.15f), CircleShape)
            ) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = strings.chipBack, tint = FplText)
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = strings.trTitle,
                    color = FplCyan,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(text = strings.trSubtitle, color = FplText.copy(alpha = 0.6f), fontSize = 12.sp)
            }
        }
        when (state) {
            TransferPlanState.Loading -> FplHomeSkeleton()
            TransferPlanState.NeedTeam -> EmptyState(
                icon = Icons.Default.SwapHoriz,
                title = strings.trNeedTeam
            )
            TransferPlanState.Error -> EmptyState(
                icon = Icons.Default.Refresh,
                title = strings.trLoadError,
                actionLabel = strings.chipRetry,
                onAction = onRetry
            )
            is TransferPlanState.Ready -> TransferPlannerContent(
                data = state.data,
                allPlayers = allPlayers,
                teamsMap = teamsMap,
                managerPicks = managerPicks,
                teamName = teamName
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TransferPlannerContent(
    data: TransferPlanData,
    allPlayers: List<PlayerDto>,
    teamsMap: Map<Int, TeamDto>,
    managerPicks: List<PickDto>,
    teamName: String
) {
    val strings = LocalAppStrings.current
    val playersById = remember(allPlayers) { allPlayers.associateBy { it.id } }
    val squadIds = remember(managerPicks) { managerPicks.map { it.playerId }.toSet() }
    val moves = remember { mutableStateListOf<PlannedMove>() }
    var freeTransfers by remember { mutableIntStateOf(1) }
    var sheet by remember { mutableStateOf<TransferSheet>(TransferSheet.None) }

    // المشاركة: بنسجل كارت مخفي في graphicsLayer وبعدين نحوّله صورة
    val context = LocalContext.current
    val prefs = remember(context) { UserPrefs(context) }
    val scope = rememberCoroutineScope()
    val shareLayer = rememberGraphicsLayer()
    var isSharing by remember { mutableStateOf(false) }
    var shareMoveId by remember { mutableStateOf<Int?>(null) }

    // استرجاع الخطة المحفوظة (لو نفس المدير ونفس الجولة)
    var didRestore by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        if (didRestore) return@LaunchedEffect
        didRestore = true
        val draft = prefs.transferPlan ?: return@LaunchedEffect
        if (draft.managerId != data.managerId || draft.gw != data.startGw) {
            // مدير مختلف أو جولة جديدة: الفلوس والتحويلات المجانية بتتغير، فالمسودة القديمة مش صالحة
            prefs.transferPlan = null
            return@LaunchedEffect
        }
        val restored = draft.moves
            .distinctBy { it.outId }
            .filter { it.outId in squadIds }
            .mapNotNull { m ->
                val inId = m.inId
                when {
                    inId == null -> PlannedMove(m.outId, null)
                    playersById[inId] == null -> null      // اللاعب مش موجود في الداتا
                    inId in squadIds -> null               // بقى في الفريق خلاص
                    else -> PlannedMove(m.outId, inId)
                }
            }
        moves.addAll(restored)
        freeTransfers = draft.freeTransfers.coerceIn(0, MAX_FREE_TRANSFERS)
    }

    // حفظ تلقائي لأي تغيير في الخطة أو عدد التحويلات المجانية
    LaunchedEffect(moves.toList(), freeTransfers) {
        if (!didRestore) return@LaunchedEffect
        prefs.transferPlan = TransferPlanDraft(
            managerId = data.managerId,
            gw = data.startGw,
            freeTransfers = freeTransfers,
            moves = moves.map { TransferPlanDraftMove(it.outId, it.inId) }
        )
    }

    val summary = summarize(
        moves = moves.toList(),
        playersById = playersById,
        squadIds = squadIds,
        bankBeforeTenths = data.bankTenths,
        freeTransfers = freeTransfers,
        outlooks = data.outlooks
    )

    fun xPts(id: Int) = data.outlooks[id]?.xPtsPerGw ?: 0.0
    fun teamShort(p: PlayerDto) = teamsMap[p.teamId]?.shortName ?: ""

    val shareMoves = moves.mapNotNull { m ->
        val inn = playersById[m.inId ?: return@mapNotNull null] ?: return@mapNotNull null
        val out = playersById[m.outId]
        ShareMove(
            outId = m.outId,
            outName = out?.name ?: "",
            outSub = out?.let { "${it.positionName} · ${teamShort(it)}" } ?: "",
            outPriceTenths = out?.nowCost ?: 0,
            outTeamCode = out?.teamCode,
            outTeamShort = out?.let { teamShort(it) } ?: "",
            outIsGoalkeeper = out?.position == 1,
            inName = inn.name,
            inSub = "${inn.positionName} · ${teamShort(inn)}",
            inPriceTenths = inn.nowCost,
            inTeamCode = inn.teamCode,
            inTeamShort = teamShort(inn),
            inIsGoalkeeper = inn.position == 1,
            outXPts = out?.let { xPts(it.id) } ?: 0.0,
            outDifficulties = out?.let { data.outlooks[it.id]?.upcomingDifficulties.orEmpty() } ?: emptyList(),
            inXPts = xPts(inn.id),
            inDifficulties = data.outlooks[inn.id]?.upcomingDifficulties.orEmpty()
        )
    }
    val shareCostTenths = shareMoves.sumOf { it.outPriceTenths - it.inPriceTenths }

    fun captureAndShare(outId: Int) {
        if (isSharing || shareMoves.none { it.outId == outId }) return
        isSharing = true
        shareMoveId = outId
        scope.launch {
            try {
                // نستنى صورة القميص تتحمل في الكارت المخفي قبل التصوير
                delay(700)
                val bitmap = shareLayer.toImageBitmap().asAndroidBitmap()
                shareTransferPlanImage(context, bitmap, strings.trShareChooser)
            } catch (e: Exception) {
                Toast.makeText(context, strings.trShareFailed, Toast.LENGTH_SHORT).show()
            } finally {
                isSharing = false
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp)
            .padding(bottom = bottomBarContentPadding()),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // شريط الفلوس والتحويلات
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(FplSurface)
                .padding(vertical = 12.dp, horizontal = 8.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            StatCell(strings.trBankLabel, money(data.bankTenths), FplText)
            StatCell(
                strings.trAfterMoves,
                money(summary.bankAfterTenths),
                if (summary.overBudget) FplPink else FplGreen
            )
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(strings.trFreeTransfers, color = FplText.copy(alpha = 0.55f), fontSize = 10.sp)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    StepperButton("−", enabled = freeTransfers > 0) { freeTransfers-- }
                    Text(
                        text = "$freeTransfers",
                        color = FplText,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier.padding(horizontal = 8.dp)
                    )
                    StepperButton("+", enabled = freeTransfers < MAX_FREE_TRANSFERS) { freeTransfers++ }
                }
            }
            StatCell(
                strings.trHit,
                if (summary.hitPoints == 0) "-0" else "-${summary.hitPoints}",
                if (summary.hitPoints == 0) FplGreen else FplOrange
            )
        }

        // العنوان + Reset
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(strings.trPlannedMoves, color = FplText, fontSize = 14.sp, fontWeight = FontWeight.Bold)
            if (moves.isNotEmpty()) {
                Surface(
                    color = FplSurface,
                    shape = RoundedCornerShape(50),
                    border = BorderStroke(1.dp, FplCyan.copy(alpha = 0.4f)),
                    modifier = Modifier.clickable { moves.clear() }
                ) {
                    Text(
                        text = strings.trReset,
                        color = FplCyan,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                    )
                }
            }
        }

        if (moves.isEmpty()) {
            Text(strings.trEmptyHint, color = FplText.copy(alpha = 0.6f), fontSize = 13.sp)
        }

        moves.toList().forEach { move ->
            val out = playersById[move.outId] ?: return@forEach
            val inn = move.inId?.let { playersById[it] }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(FplSurface)
                    .padding(14.dp)
            ) {
                Row(modifier = Modifier.fillMaxWidth()) {
                    PlayerBlock(
                        label = strings.trOut,
                        labelColor = FplPink,
                        player = out,
                        teamShort = teamShort(out),
                        xPts = xPts(out.id),
                        difficulties = emptyList(),
                        modifier = Modifier.weight(1f)
                    )
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = null,
                        tint = FplCyan,
                        modifier = Modifier
                            .size(28.dp)
                            .align(Alignment.CenterVertically)
                    )
                    if (inn != null) {
                        PlayerBlock(
                            label = strings.trIn,
                            labelColor = FplGreen,
                            player = inn,
                            teamShort = teamShort(inn),
                            xPts = xPts(inn.id),
                            difficulties = data.outlooks[inn.id]?.upcomingDifficulties.orEmpty(),
                            modifier = Modifier
                                .weight(1f)
                                .clickable { sheet = TransferSheet.PickIn(out.id) }
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(72.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .border(1.dp, FplCyan.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
                                .clickable { sheet = TransferSheet.PickIn(out.id) },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(strings.trChooseReplacement, color = FplCyan, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                    Column(
                        modifier = Modifier.padding(start = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        if (inn != null) {
                            Icon(
                                imageVector = Icons.Default.Share,
                                contentDescription = strings.trShare,
                                tint = FplCyan,
                                modifier = Modifier
                                    .size(17.dp)
                                    .clickable(enabled = !isSharing) {
                                        captureAndShare(move.outId)
                                    }
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                        }
                        Text(
                            text = "✕",
                            color = FplText.copy(alpha = 0.5f),
                            fontSize = 14.sp,
                            modifier = Modifier.clickable { moves.removeAll { it.outId == move.outId } }
                        )
                    }
                }
            }
        }

        // إضافة تحويل
        val canAdd = moves.size < squadIds.size && moves.none { it.inId == null }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(44.dp)
                .clip(RoundedCornerShape(14.dp))
                .border(1.dp, FplCyan.copy(alpha = if (canAdd) 0.6f else 0.2f), RoundedCornerShape(14.dp))
                .clickable(enabled = canAdd) { sheet = TransferSheet.PickOut },
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "+  " + strings.trAddTransfer,
                color = FplCyan.copy(alpha = if (canAdd) 1f else 0.4f),
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold
            )
        }

        // الملخص
        if (summary.completedMoves > 0) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(FplSurface)
                    .border(BorderStroke(1.5.dp, FplGreen.copy(alpha = 0.5f)), RoundedCornerShape(18.dp))
                    .padding(16.dp)
            ) {
                Text(
                    text = strings.trSummary,
                    color = FplGreen,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    text = strings.trGainPerGw(signed(summary.gainPerGw)),
                    color = FplText,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.ExtraBold
                )
                Spacer(modifier = Modifier.height(6.dp))
                val spent = summary.bankBeforeTenths - summary.bankAfterTenths
                val moneyLine = if (spent > 0) strings.trCosts(money(spent)) else strings.trSaves(money(-spent))
                Text(
                    text = moneyLine + "  ·  " + strings.trHitPts(summary.hitPoints) + "  ·  " + strings.trMovesCount(summary.completedMoves),
                    color = FplText.copy(alpha = 0.7f),
                    fontSize = 12.sp
                )
                Text(
                    text = strings.trNetOver(TRANSFER_LOOKAHEAD_GWS, signed(summary.netOverLookahead)),
                    color = if (summary.netOverLookahead >= 0) FplGreen else FplOrange,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
        if (summary.overBudget) WarningLine(strings.trOverBudget)
        if (summary.clubLimitBreached) WarningLine(strings.trClubLimit)

        Text(text = strings.trDisclaimer, color = FplText.copy(alpha = 0.45f), fontSize = 11.sp)

        // كارت الشير: بيتسجل في الـlayer كل رسمة، ومش بيتعرض على الشاشة
        val shareMove = shareMoves.firstOrNull { it.outId == shareMoveId }
        if (shareMove != null) {
            Box(modifier = Modifier.size(0.dp)) {
                Box(
                    modifier = Modifier
                        .requiredSize(360.dp, moveCardHeightDp().dp)
                        .drawWithContent {
                            shareLayer.record { this@drawWithContent.drawContent() }
                        }
                ) {
                    TransferMoveShareCard(
                        strings = strings,
                        gw = data.startGw,
                        teamName = teamName,
                        move = shareMove,
                        lookaheadGws = TRANSFER_LOOKAHEAD_GWS
                    )
                }
            }
        }
    }

    // ---- Bottom sheets ----
    val current = sheet
    if (current !is TransferSheet.None) {
        ModalBottomSheet(
            onDismissRequest = {
                // لو قفل الشيت وهو مختار OUT من غير IN، نشيل التحويل الناقص
                if (current is TransferSheet.PickIn) {
                    moves.removeAll { it.outId == current.outId && it.inId == null }
                }
                sheet = TransferSheet.None
            },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = FplPurple
        ) {
            when (current) {
                TransferSheet.PickOut -> {
                    val outIds = moves.map { it.outId }.toSet()
                    val squad = squadIds.mapNotNull { playersById[it] }
                        .filter { it.id !in outIds }
                        .sortedWith(compareBy({ it.position }, { -it.nowCost }))
                    SheetTitle(strings.trPickOutTitle, strings.trPickOutSubtitle)
                    LazyColumn(
                        modifier = Modifier.padding(horizontal = 16.dp).weight(1f, fill = false),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        contentPadding = androidx.compose.foundation.layout.PaddingValues(bottom = 32.dp)
                    ) {
                        items(squad, key = { it.id }) { p ->
                            PlayerRow(
                                player = p,
                                teamShort = teamShort(p),
                                trailingTop = money(p.nowCost),
                                trailingBottom = "xPts " + oneDecimal(xPts(p.id)),
                                difficulties = data.outlooks[p.id]?.upcomingDifficulties.orEmpty(),
                                onClick = {
                                    moves.add(PlannedMove(p.id, null))
                                    sheet = TransferSheet.PickIn(p.id)
                                }
                            )
                        }
                    }
                }
                is TransferSheet.PickIn -> {
                    val out = playersById[current.outId]
                    if (out != null) {
                        var sort by remember { mutableStateOf(CandidateSort.BEST_VALUE) }
                        // الفلوس والفريق بعد باقي التحويلات (من غير التحويل ده)
                        val others = moves.filter { it.outId != out.id && it.inId != null }
                        var bank = data.bankTenths
                        others.forEach { m ->
                            val o = playersById[m.outId]
                            val i = playersById[m.inId]
                            if (o != null && i != null) bank += o.nowCost - i.nowCost
                        }
                        val squadAfterOthers = (squadIds - others.map { it.outId }.toSet()) + others.mapNotNull { it.inId }
                        val candidates = replacementCandidates(
                            out = out,
                            allPlayers = allPlayers,
                            squadIdsAfterOtherMoves = squadAfterOthers,
                            bankTenths = bank,
                            outlooks = data.outlooks,
                            sort = sort
                        )
                        SheetTitle(
                            strings.trReplaceTitle(out.name, money(out.nowCost)),
                            strings.trBudgetUpTo(money(bank + out.nowCost), out.positionName)
                        )
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf(
                                CandidateSort.BEST_VALUE to strings.trSortValue,
                                CandidateSort.FORM to strings.trSortForm,
                                CandidateSort.FIXTURES to strings.trSortFixtures,
                                CandidateSort.PRICE to strings.trSortPrice
                            ).forEach { (mode, label) ->
                                val sel = sort == mode
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(50))
                                        .background(if (sel) FplCyan else FplSurface)
                                        .clickable { sort = mode }
                                        .padding(vertical = 8.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = label,
                                        color = if (sel) FplPurple else FplText.copy(alpha = 0.8f),
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                        if (candidates.isEmpty()) {
                            Text(
                                text = strings.trNoCandidates,
                                color = FplText.copy(alpha = 0.7f),
                                fontSize = 13.sp,
                                modifier = Modifier.padding(16.dp)
                            )
                        }
                        LazyColumn(
                            modifier = Modifier.padding(horizontal = 16.dp).weight(1f, fill = false),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            contentPadding = androidx.compose.foundation.layout.PaddingValues(top = 8.dp, bottom = 32.dp)
                        ) {
                            items(candidates, key = { it.id }) { p ->
                                PlayerRow(
                                    player = p,
                                    teamShort = teamShort(p),
                                    trailingTop = oneDecimal(xPts(p.id)),
                                    trailingBottom = "xPts",
                                    subtitleExtra = money(p.nowCost) + "  ·  " + strings.trForm + " " + p.form,
                                    difficulties = data.outlooks[p.id]?.upcomingDifficulties.orEmpty(),
                                    highlight = p.id == candidates.first().id,
                                    onClick = {
                                        val idx = moves.indexOfFirst { it.outId == out.id }
                                        if (idx >= 0) moves[idx] = PlannedMove(out.id, p.id)
                                        sheet = TransferSheet.None
                                    }
                                )
                            }
                        }
                    }
                }
                TransferSheet.None -> Unit
            }
        }
    }
}

@Composable
private fun StatCell(label: String, value: String, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, color = FplText.copy(alpha = 0.55f), fontSize = 10.sp)
        Text(value, color = color, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold)
    }
}

@Composable
private fun StepperButton(symbol: String, enabled: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(24.dp)
            .clip(CircleShape)
            .background(FplText.copy(alpha = 0.1f))
            .clickable(enabled = enabled) { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Text(symbol, color = FplText.copy(alpha = if (enabled) 1f else 0.3f), fontSize = 14.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun WarningLine(text: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(FplPink.copy(alpha = 0.12f))
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text("!", color = FplPink, fontWeight = FontWeight.ExtraBold, fontSize = 14.sp)
        Spacer(modifier = Modifier.width(10.dp))
        Text(text, color = FplText, fontSize = 12.sp)
    }
}

@Composable
private fun SheetTitle(title: String, subtitle: String) {
    Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)) {
        Text(title, color = FplText, fontSize = 17.sp, fontWeight = FontWeight.ExtraBold)
        Text(subtitle, color = FplText.copy(alpha = 0.6f), fontSize = 12.sp)
    }
}

@Composable
internal fun DifficultyPills(difficulties: List<Int>) {
    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        difficulties.forEach { d ->
            Box(
                modifier = Modifier
                    .size(width = 26.dp, height = 17.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(FdrPalette.bg(d)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "$d",
                    color = FdrPalette.text(d),
                    fontSize = 10.5.sp,
                    lineHeight = 12.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun PlayerBlock(
    label: String,
    labelColor: Color,
    player: PlayerDto,
    teamShort: String,
    xPts: Double,
    difficulties: List<Int>,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.padding(horizontal = 4.dp)) {
        Text(label, color = labelColor, fontSize = 9.5.sp, fontWeight = FontWeight.ExtraBold)
        Text(
            text = player.name,
            color = FplText,
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = "${player.positionName} · $teamShort · ${money(player.nowCost)}",
            color = FplText.copy(alpha = 0.6f),
            fontSize = 11.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = "xPts ${oneDecimal(xPts)}",
            color = labelColor.copy(alpha = 0.9f),
            fontSize = 11.sp
        )
        if (difficulties.isNotEmpty()) {
            Spacer(modifier = Modifier.height(2.dp))
            DifficultyPills(difficulties)
        }
    }
}

@Composable
private fun PlayerRow(
    player: PlayerDto,
    teamShort: String,
    trailingTop: String,
    trailingBottom: String,
    difficulties: List<Int>,
    onClick: () -> Unit,
    subtitleExtra: String? = null,
    highlight: Boolean = false
) {
    val borderColor = if (highlight) FplGreen.copy(alpha = 0.7f) else Color.Transparent
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(FplSurface)
            .border(BorderStroke(if (highlight) 1.5.dp else 0.dp, borderColor), RoundedCornerShape(12.dp))
            .clickable { onClick() }
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        TeamKitIcon(
            teamCode = player.teamCode,
            teamShort = teamShort,
            isGoalkeeper = player.position == 1,
            modifier = Modifier.size(30.dp)
        )
        Spacer(modifier = Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(player.name, color = FplText, fontSize = 13.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(
                text = subtitleExtra ?: "${player.positionName} · $teamShort",
                color = FplText.copy(alpha = 0.6f),
                fontSize = 10.5.sp,
                lineHeight = 13.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (difficulties.isNotEmpty()) {
                Spacer(modifier = Modifier.height(3.dp))
                DifficultyPills(difficulties)
            }
        }
        Column(horizontalAlignment = Alignment.End) {
            Text(trailingTop, color = FplGreen, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold)
            Text(trailingBottom, color = FplText.copy(alpha = 0.5f), fontSize = 9.5.sp)
        }
    }
}
