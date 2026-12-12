package com.example.fawrikapl.features.home.analysis

import androidx.compose.foundation.clickable
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.CompareArrows
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.fawrikapl.core.designsystem.TeamKitIcon
import com.example.fawrikapl.core.localization.AppLanguage
import com.example.fawrikapl.core.localization.LocalAppLanguage
import com.example.fawrikapl.core.model.PickDto
import com.example.fawrikapl.core.notifications.FplNotificationHelper
import com.example.fawrikapl.ui.theme.*
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.math.max

@Composable
fun TeamAnalysisDialog(
    teamName: String,
    squadGameweek: Int,
    picks: List<PickDto>,
    onDismiss: () -> Unit,
    onPlayerClick: (Int) -> Unit = {},
    profilePlayerIds: Set<Int> = emptySet()
) {
    val arabic = LocalAppLanguage.current == AppLanguage.ARABIC
    fun tr(ar: String, en: String) = if (arabic) ar else en
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val keyboard = LocalSoftwareKeyboardController.current
    val squadIds = remember(picks) { picks.map { it.playerId }.toSet() }
    var inputs by remember(squadIds, squadGameweek) {
        mutableStateOf(TeamAnalysisSnapshots.peek(squadGameweek, squadIds))
    }
    var loading by remember { mutableStateOf(true) }
    var failed by remember { mutableStateOf(false) }
    var retry by remember { mutableIntStateOf(0) }
    var price by remember { mutableStateOf("") }
    var appliedPrice by remember { mutableStateOf("") }
    var includeName by remember { mutableStateOf(false) }
    var sharing by remember { mutableStateOf(false) }
    var shareFailed by remember { mutableStateOf(false) }
    var shareAction by remember { mutableStateOf<(() -> Unit)?>(null) }
    var shareReady by remember { mutableStateOf(false) }
    var showNotes by remember { mutableStateOf(false) }
    LaunchedEffect(squadIds, squadGameweek, retry) {
        loading = true; failed = false
        try {
            val refreshed = TeamAnalysisRepository.load(squadIds, retry > 0)
            if (refreshed.stale && inputs != null) {
                // Keep the coherent last result instead of replacing it with a failed-refresh fallback.
                failed = true
            } else {
                TeamAnalysisSnapshots.save(squadGameweek, squadIds, refreshed)
                inputs = refreshed
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            android.util.Log.e(
                "TeamAnalysis",
                "Base load failed: ${e.javaClass.simpleName}",
                e
            ); failed = true
        } finally {
            loading = false
        }
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = FplSurface,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.AutoMirrored.Filled.CompareArrows, contentDescription = null, tint = FplGreen)
                Spacer(Modifier.width(8.dp))
                Text(
                    text = tr("تحليل فريقي", "Team analysis"),
                    color = FplText,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }
        },
        text = {
            Column(
                modifier = Modifier.heightIn(max = 460.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(teamName, color = FplText.copy(alpha = .65f), fontSize = 12.sp)
                val validPrice = price.isBlank() || (price.toDoubleOrNull() ?: 0.0) > 0
                fun applyPriceFilter() {
                    if (validPrice) {
                        appliedPrice = price
                        keyboard?.hide()
                    }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = price,
                        onValueChange = { if (it.matches(Regex("[0-9]*([.][0-9]?)?")) && it.length <= 6) price = it },
                        singleLine = true,
                        placeholder = { Text(tr("أقصى سعر بالمليون", "Max price (m)"), fontSize = 12.sp) },
                        textStyle = androidx.compose.ui.text.TextStyle(fontSize = 13.sp, lineHeight = 17.sp),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(onSearch = { applyPriceFilter() }),
                        shape = RoundedCornerShape(12.dp),
                        leadingIcon = { Text("£", color = FplCyan, fontWeight = FontWeight.ExtraBold) },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = FplSurface, unfocusedContainerColor = FplSurface,
                            focusedBorderColor = FplCyan, unfocusedBorderColor = FplText.copy(alpha = .12f),
                            focusedTextColor = FplText, unfocusedTextColor = FplText
                        ),
                        modifier = Modifier.weight(1f).heightIn(min = 52.dp)
                    )
                    TextButton(enabled = validPrice, onClick = { applyPriceFilter() }, modifier = Modifier.heightIn(min = 48.dp)) {
                        Text(tr("تطبيق", "Apply"), color = if (validPrice) FplCyan else FplText.copy(alpha = .4f), fontSize = 12.sp)
                    }
                }
                Text(
                    (if (appliedPrice.isBlank()) tr(
                        "السعر: بدون سقف. ",
                        "Price: no cap. "
                    ) else tr(
                        "السقف المطبق: £$appliedPrice م. ",
                        "Applied cap: £${appliedPrice}m. "
                    )) + tr(
                        "البنك وسعر البيع غير معروفين، السعر لا يؤكد القدرة على الشراء.",
                        "Bank and selling price unknown; the price cap does not confirm affordability."
                    ), color = FplText.copy(alpha = .6f), fontSize = 10.sp
                )
                if (loading && inputs == null) CircularProgressIndicator(color = FplGreen)
                if (inputs != null && loading) Text(
                    tr("نعرض آخر نتيجة، جارٍ التحديث…", "Showing last result, refreshing…"),
                    color = FplCyan, fontSize = 11.sp
                )
                if (failed || squadIds.isEmpty()) {
                    Text(
                        tr(
                            if (inputs != null) "تعذر التحديث؛ آخر نتيجة ما زالت معروضة بوقتها." else "تعذر تحميل التحليل. البيانات الناقصة ليست صفرًا.",
                            if (inputs != null) "Refresh failed; last result remains with its timestamp." else "Analysis unavailable. Missing data is not zero."
                        ), color = FplPink
                    )
                    TextButton(onClick = { retry++ }) { Text(tr("إعادة المحاولة", "Retry")) }
                }
                inputs?.let { data ->
                    val allPlayers = data.bootstrap.elements.orEmpty()
                    val byId = allPlayers.associateBy { it.id }
                    val teams =
                        data.bootstrap.teams.orEmpty().associate { it.id to (it.shortName ?: "?") }
                    val events = data.bootstrap.events.orEmpty()
                    val normalizedEvents = events.map {
                        AnalysisGameweek(
                            it.id,
                            it.finished,
                            it.deadline?.let(FplNotificationHelper::parseIsoDeadlineMillis)
                        )
                    }
                    val completed = AnalysisWindows.completedGameweeks(normalizedEvents)
                    val future = AnalysisWindows.upcomingGameweeks(
                        normalizedEvents,
                        System.currentTimeMillis()
                    )
                    val summaries = remember(
                        data,
                        squadIds,
                        completed,
                        future
                    ) {
                        squadIds.mapNotNull { id ->
                            byId[id]?.let { p ->
                                TeamAnalysisCalculator.summarize(
                                    p,
                                    data.histories[id],
                                    completed,
                                    future,
                                    data.fixtures
                                )
                            }
                        }
                    }
                    val sourceGw = events.firstOrNull { it.current }?.id
                    val gwKnown =
                        !data.stale && sourceGw == squadGameweek && summaries.size == squadIds.size && summaries.all { it.player.currentPoints != null }
                    val recentKnown =
                        completed.size == 3 && summaries.size == squadIds.size
                    val gwExtremes =
                        AnalysisWindows.tiedExtremes(summaries) { if (gwKnown) it.player.currentPoints else null }
                    val recentExtremes =
                        AnalysisWindows.tiedExtremes(summaries) {
                            if (recentKnown && !it.historyStale) it.lastThree.points else null
                        }
                    // All ties remain visible as a count; stable ID selects the displayed representative only.
                    val bestGw = gwExtremes.first.minByOrNull { it.player.id }
                    val lowGw = gwExtremes.second.minByOrNull { it.player.id }
                    val bestRecent = recentExtremes.first.minByOrNull { it.player.id }
                    val lowRecent = recentExtremes.second.minByOrNull { it.player.id }
                    val currentFinished =
                        events.firstOrNull { it.id == squadGameweek }?.finished == true
                    val targets = listOfNotNull(lowGw, lowRecent).distinctBy { it.player.id }
                    var alternatives by remember(
                        data,
                        appliedPrice
                    ) { mutableStateOf(TeamAnalysisSnapshots.peekOptions(squadGameweek, squadIds, appliedPrice, data.fetchedAt, targets.map { it.player.id }) ?: emptyMap()) }
                    var suggesting by remember(data, appliedPrice) { mutableStateOf(false) }
                    var suggestionFailed by remember(data, appliedPrice) { mutableStateOf(false) }
                    LaunchedEffect(
                        data,
                        targets.map { it.player.id },
                        appliedPrice,
                        completed,
                        future
                    ) {
                        suggestionFailed = false
                        // Keep already rendered options while the same comparison refreshes.
                        // New squad/GW/price/source/targets have a different snapshot key.
                        if (data.stale || summaries.size != squadIds.size || future.size < 3) {
                            alternatives = emptyMap()
                            suggesting = false; return@LaunchedEffect
                        }
                        suggesting = true
                        try {
                            val limit = appliedPrice.toDoubleOrNull()?.times(10)?.toInt()
                            val shortlists = targets.associate { outgoing ->
                                outgoing.player.id to TeamAnalysisCalculator.eligibleAlternatives(
                                    outgoing.player,
                                    allPlayers,
                                    squadIds,
                                    summaries.map { it.player.teamId },
                                    limit
                                )
                                    .sortedWith(compareByDescending<AnalysisPlayer> {
                                        it.form?.toDoubleOrNull() ?: 0.0
                                    }.thenByDescending { it.minutes ?: 0 }.thenBy { it.id })
                                    .take(12)
                            }
                            val histories = TeamAnalysisRepository.loadHistories(
                                shortlists.values.flatten().map { it.id }.toSet()
                            )
                            alternatives = shortlists.mapValues { (_, candidates) ->
                                candidates.map { p ->
                                    TeamAnalysisCalculator.summarize(
                                        p,
                                        histories[p.id],
                                        completed,
                                        future,
                                        data.fixtures
                                    )
                                }
                                    .filter { it.rankingIndex != null }
                                    .sortedWith(compareByDescending<PerformanceSummary> { it.rankingIndex }.thenBy { it.player.id })
                                    .firstOrNull()
                            }
                            TeamAnalysisSnapshots.saveOptions(squadGameweek, squadIds, appliedPrice, data.fetchedAt, targets.map { it.player.id }, alternatives)
                        } catch (e: CancellationException) {
                            throw e
                        } catch (_: Exception) {
                            suggestionFailed = true
                        } finally {
                            suggesting = false
                        }
                    }
                    val updated =
                        SimpleDateFormat("dd/MM HH:mm", Locale.getDefault()).format(Date(data.fetchedAt))
                    val rows = listOf(
                        listOf(
                            AnalysisTile(
                                tr("أعلى الجولة", "GW highest"),
                                bestGw,
                                if (gwKnown) bestGw?.player?.currentPoints else null,
                                false,
                                gwExtremes.first.size
                            ),
                            AnalysisTile(
                                tr("أعلى آخر 3", "Last 3 highest"),
                                bestRecent,
                                bestRecent?.lastThree?.points,
                                false,
                                recentExtremes.first.size
                            )
                        ),
                        listOf(
                            AnalysisTile(
                                tr("أقل الجولة", "GW lowest"),
                                lowGw,
                                if (gwKnown) lowGw?.player?.currentPoints else null,
                                false,
                                gwExtremes.second.size,
                                low = true
                            ),
                            AnalysisTile(
                                tr("بديل الجولة", "GW alternative"),
                                lowGw?.let { alternatives[it.player.id] },
                                lowGw?.let { alternatives[it.player.id]?.rankingIndex },
                                true,
                                pending = suggesting
                            )
                        ),
                        listOf(
                            AnalysisTile(
                                tr("أقل آخر 3", "Last 3 lowest"),
                                lowRecent,
                                lowRecent?.lastThree?.points,
                                false,
                                recentExtremes.second.size,
                                low = true
                            ),
                            AnalysisTile(
                                tr("بديل آخر 3", "Last 3 alternative"),
                                lowRecent?.let { alternatives[it.player.id] },
                                lowRecent?.let { alternatives[it.player.id]?.rankingIndex },
                                true,
                                pending = suggesting
                            )
                        )
                    )
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .background(FplSurface)
                            .padding(6.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            "FAWRIKA / ${tr("نظرة على الأداء", "PERFORMANCE")}",
                            color = FplGreen,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 16.sp
                        )
                        Text(
                            "GW$squadGameweek • FPL • $updated",
                            color = FplText.copy(alpha = .65f),
                            fontSize = 11.sp
                        )
                        val chartMax =
                            rows.flatten().mapNotNull { it.summary }.flatMap { it.lastFive }
                                .mapNotNull { it.points }.maxOfOrNull { abs(it) }?.coerceAtLeast(1)
                                ?: 1
                        rows.forEachIndexed { index, row ->
                            Row(
                                Modifier
                                    .fillMaxWidth()
                                    .height(IntrinsicSize.Min),
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                PerformanceTile(
                                    row[0],
                                    teams,
                                    picks,
                                    arabic,
                                    chartMax,
                                    Modifier
                                        .weight(1f)
                                        .fillMaxHeight(),
                                    { onPlayerClick(row[0].summary!!.player.id) },
                                    row[0].summary?.player?.id in profilePlayerIds
                                )
                                if (index > 0) ReplacementArrow(arabic)
                                PerformanceTile(
                                    row[1],
                                    teams,
                                    picks,
                                    arabic,
                                    chartMax,
                                    Modifier
                                        .weight(1f)
                                        .fillMaxHeight(),
                                    { onPlayerClick(row[1].summary!!.player.id) },
                                    row[1].summary?.player?.id in profilePlayerIds
                                )
                            }
                        }
                        Text(
                            buildList {
                                add(
                                    tr(
                                        "${squadIds.size} لاعبًا • نقاط خام • آخر3: ",
                                        "${squadIds.size} players • Raw points • Last3: "
                                    ) + completed.sorted().joinToString(", ")
                                )
                                if (!currentFinished) add(
                                    tr(
                                        "الجولة جارية: الترتيب مؤقت، وقد لا يكون اللاعب لعب بعد.",
                                        "Live GW: provisional ranks; a player may not have played yet."
                                    )
                                )
                                if (!gwKnown || !recentKnown || data.stale) add(
                                    tr(
                                        "بيانات ناقصة/قديمة: المقارنة المتأثرة محجوبة.",
                                        "Missing/stale data: affected comparison withheld."
                                    )
                                )
                                if (suggestionFailed) add(
                                    tr(
                                        "تعذر جلب البدائل. أعد المحاولة.",
                                        "Could not load options. Retry."
                                    )
                                )
                                add(
                                    tr(
                                        "مؤشر تجريبي /100 لعينة حتى12، لا نقاط متوقعة أو ضمان تفوق/ميزانية.",
                                        "Heuristic /100 for up to12 candidates, not predicted points or guaranteed improvement/affordability."
                                    )
                                )
                            }.joinToString("\n"),
                            color = FplText.copy(alpha = .62f),
                            fontSize = 10.sp,
                            lineHeight = 14.sp
                        )
                    }
                    TextButton(onClick = { showNotes = !showNotes }) {
                        Text(
                            tr(
                                "ملاحظات الحساب",
                                "Calculation notes"
                            ), color = FplCyan
                        )
                    }
                    if (showNotes) Text(
                        tr(
                            "قائمة الجولة المسجلة لا تضمن آخر انتقالات قبل الديدلاين. آخر3 تقيس أداء لاعبيك الحاليين لا ملكيتهم وقتها. البديل من نفس المركز، أعلى مؤشر ضمن عينة حتى12 حسبالفورمة والدقائق، ولا يعني بالضرورة تفوقه على لاعبك. الرسم لآخر5 مباريات مكتملة، بنفس المقياس في كل الكروت. التعادل: أقل ID يحدد اللاعب المعروض فقط. الصفر في جولة جارية ليس توصية بيع.",
                            "Recorded GW squad may not include latest pre-deadline transfers. Last3 measures current players, not past ownership. Same-position option is the highest index in a shortlist of up to12 by form/minutes, not necessarily better than your player. Chart: last5 completed matches on one shared scale. Ties use lowest ID for display only. A live-GW zero is not a sell recommendation."
                        ), color = FplText.copy(alpha = .65f), fontSize = 11.sp
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(
                            includeName,
                            { includeName = it }); Text(
                        tr("اسم الفريق في الصورة", "Team name in image"),
                        color = FplText,
                        fontSize = 12.sp
                    )
                    }
                    val doShare: () -> Unit = {
                        sharing = true; shareFailed = false
                        scope.launch {
                            try {
                                val summary = TeamAnalysisImageShare.Summary(
                                    title = tr("ملخص تحليل فريقي", "Team analysis summary"),
                                    teamName = teamName.takeIf { includeName },
                                    meta = "GW$squadGameweek • FPL • $updated",
                                    rows = rows.map { row ->
                                        row.map { tile ->
                                            TeamAnalysisImageShare.Cell(
                                                tile.label,
                                                tile.summary?.player?.name ?: tr(
                                                    "غير متاح",
                                                    "Unavailable"
                                                ),
                                                tile.value?.let {
                                                    "$it " + if (tile.suggestion) tr(
                                                        "مؤشر /100",
                                                        "index /100"
                                                    ) else tr("نقطة", "pts")
                                                } ?: "?",
                                                tile.suggestion,
                                                tile.tied.takeIf { it > 1 }
                                                    ?.let { tr("تعادل: $it", "Tied: $it") },
                                                teamCode = tile.summary?.player?.teamCode,
                                                teamShort = tile.summary?.player?.teamId?.let { teams[it] } ?: "?",
                                                isGoalkeeper = tile.summary?.player?.position == 1
                                            )
                                        }
                                    },
                                    note = buildList {
                                        if (loading || failed) add(tr("آخر نتيجة محفوظة؛ التحديث لم يكتمل. راجع وقت المصدر.", "Saved result; refresh not complete. Check source timestamp."))
                                        add(
                                            tr(
                                                "نقاط خام • آخر3: ",
                                                "Raw points • Last3: "
                                            ) + completed.sorted().joinToString(", ")
                                        )
                                        if (!currentFinished) add(
                                            tr(
                                                "الجولة جارية، الترتيب والبديل مؤقتان.",
                                                "Live GW: provisional ranks/options."
                                            )
                                        )
                                        if (!gwKnown || !recentKnown || data.stale) add(
                                            tr(
                                                "المقارنة المتأثرة ببيانات ناقصة محجوبة.",
                                                "Comparisons affected by missing data withheld."
                                            )
                                        )
                                        add(
                                            tr(
                                                "البديل مؤشر تجريبي لعينة حتى12، لا ضمان تفوق أو ميزانية.",
                                                "Heuristic option from up to12, no improvement/affordability guarantee."
                                            )
                                        )
                                        add(
                                            if (appliedPrice.isBlank()) tr(
                                                "بدون سقف سعر",
                                                "No price cap"
                                            ) else tr(
                                                "سقف السعر £$appliedPrice م",
                                                "Price cap £${appliedPrice}m"
                                            )
                                        )
                                    }.joinToString("\n"),
                                    arabic = arabic
                                )
                                TeamAnalysisImageShare.share(
                                    context,
                                    summary,
                                    tr("مشاركة صورة التحليل", "Share analysis image")
                                )
                            } catch (e: CancellationException) {
                                throw e
                            } catch (_: Exception) {
                                shareFailed = true
                            } finally {
                                sharing = false
                            }
                        }
                    }
                    SideEffect {
                        shareAction = doShare
                        shareReady = !suggesting
                    }
                    Text(
                        tr(
                            "مشاركة محلية فقط. تختار المستلم بنفسك.",
                            "Local sharing only. You choose the recipient."
                        ), color = FplText.copy(alpha = .6f), fontSize = 10.sp
                    )
                    if (shareFailed) Text(
                        tr(
                            "تعذر تجهيز الصورة. حاول مجددًا.",
                            "Could not prepare image. Retry."
                        ), color = FplPink
                    )
                }
            }
        },
        dismissButton = {
            Button(
                enabled = !sharing && shareReady && inputs != null && price == appliedPrice,
                onClick = { shareAction?.invoke() },
                colors = ButtonDefaults.buttonColors(containerColor = FplGreen)
            ) {
                Text(
                    if (sharing) tr("تجهيز الصورة…", "Preparing image…") else tr("مشاركة كصورة", "Share as image"),
                    color = FplPurple,
                    fontWeight = FontWeight.ExtraBold
                )
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                colors = ButtonDefaults.buttonColors(containerColor = FplGreen)
            ) {
                Text(tr("إغلاق", "Close"), color = FplPurple, fontWeight = FontWeight.ExtraBold)
            }
        }
    )
}

internal data class AnalysisTile(
    val label: String,
    val summary: PerformanceSummary?,
    val value: Int?,
    val suggestion: Boolean,
    val tied: Int = 0,
    val low: Boolean = false,
    val pending: Boolean = false
)

@Composable
internal fun PerformanceTile(
    tile: AnalysisTile,
    teams: Map<Int, String>,
    picks: List<PickDto>,
    arabic: Boolean,
    chartMax: Int,
    modifier: Modifier = Modifier,
    onClick: () -> Unit = {},
    clickable: Boolean = false
) {
    fun tr(ar: String, en: String) = if (arabic) ar else en
    val accent = if (tile.suggestion) FplCyan else if (tile.low) FplPink else FplGreen
    val textColor = FplText
    Column(
        modifier
            .clickable(enabled = clickable, onClick = onClick)
            .heightIn(min = 215.dp)
            .background(FplSurface, RoundedCornerShape(14.dp))
            .border(1.dp, accent.copy(alpha = .28f), RoundedCornerShape(14.dp))
            .padding(8.dp),
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Text(
            tile.label,
            color = accent,
            fontWeight = FontWeight.Bold,
            fontSize = 12.sp,
            minLines = 1
        )
        val s = tile.summary
        if (s == null) {
            Spacer(Modifier.height(34.dp))
            Text(
                if (tile.pending) tr("جارٍ البحث", "Finding option") else tr(
                    "غير متاح",
                    "Unavailable"
                ), color = textColor, fontWeight = FontWeight.Bold, fontSize = 14.sp
            )
            Text(
                if (tile.suggestion) tr(
                    "لا توجد بيانات كافية للترشيح",
                    "Insufficient data for an option"
                ) else tr("ننتظر بيانات مكتملة", "Awaiting complete data"),
                color = textColor.copy(alpha = .55f),
                fontSize = 11.sp
            )
        } else {
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                TeamKitIcon(
                    s.player.teamCode,
                    teams[s.player.teamId] ?: "?",
                    s.player.position == 1,
                    Modifier.size(34.dp)
                )
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        "${tile.value ?: "?"}",
                        color = accent,
                        fontSize = 25.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        if (tile.suggestion) tr("مؤشر /100", "Index /100") else tr(
                            "نقطة",
                            "points"
                        ), color = textColor.copy(alpha = .6f), fontSize = 10.sp
                    )
                }
            }
            Text(
                s.player.name ?: "#${s.player.id}",
                color = textColor,
                fontSize = 12.sp,
                fontWeight = FontWeight.ExtraBold,
                minLines = 1
            )
            val pos = listOf("?", "GK", "DEF", "MID", "FWD").getOrElse(s.player.position) { "?" }
            val role = if (tile.suggestion) "£${
                String.format(
                    Locale.US,
                    "%.1f",
                    (s.player.cost ?: 0) / 10.0
                )
            }m" else when (picks.firstOrNull { it.playerId == s.player.id }?.pitchPosition) {
                in 1..11 -> tr("أساسي", "XI"); in 12..15 -> tr("دكة", "Bench"); else -> "?"
            }
            Text(
                "${teams[s.player.teamId] ?: "?"} • $pos • $role",
                color = textColor.copy(alpha = .6f),
                fontSize = 10.sp
            )
            if (tile.tied > 1) Text(
                tr(
                    "تعادل بين ${tile.tied} لاعبين",
                    "${tile.tied} tied players"
                ), color = accent, fontSize = 10.sp
            )
            val values = s.lastFive.asReversed().map { it.points }
            if (tile.suggestion) Text(
                tr(
                    "آخر5: ${s.recentPoints ?: "?"} نقطة • فورمة ${s.player.form ?: "?"}",
                    "Last5: ${s.recentPoints ?: "?"} pts • Form ${s.player.form ?: "?"}"
                ), color = accent, fontSize = 9.sp
            )
            val chartDescription = values.joinToString { it?.toString() ?: "?" }
            Canvas(
                Modifier
                    .fillMaxWidth()
                    .height(23.dp)
                    .semantics { contentDescription = chartDescription }) {
                val zero = size.height * .65f
                drawLine(textColor.copy(alpha = .15f), Offset(0f, zero), Offset(size.width, zero))
                if (values.isNotEmpty()) {
                    val step = size.width / values.size
                    values.forEachIndexed { i, v ->
                        if (v != null) {
                            val h =
                                abs(v).toFloat() / chartMax * size.height * (if (v >= 0) .6f else .3f)
                            drawRect(
                                if (v < 0) Color(0xFFFF406E) else accent,
                                Offset(
                                    i * step + step * .15f,
                                    if (v >= 0) zero - max(h, 1f) else zero
                                ),
                                Size(step * .7f, max(h, 1f))
                            )
                        }
                    }
                }
            }
            Text(
                chartDescription.ifBlank { tr("لا تاريخ متاح", "No history") },
                color = textColor.copy(alpha = .65f),
                fontSize = 9.sp
            )
            if (tile.suggestion) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                    s.nextThree.forEach { w ->
                        val fs = w.fixtures
                        val diff =
                            fs.mapNotNull { if (it.homeTeam == s.player.teamId) it.homeDifficulty else it.awayDifficulty }
                        val d = diff.maxOrNull()
                        val fc = when (d) {
                            1, 2 -> FplGreen; 4, 5 -> FplPink; else -> FplText.copy(alpha = .65f)
                        }
                        Text(
                            "GW${w.gameweek}\n" + (if (fs.isEmpty()) "BLANK" else fs.joinToString("+") { f ->
                                teams[if (f.homeTeam == s.player.teamId) f.awayTeam else f.homeTeam]
                                    ?: "?"
                            }),
                            modifier = Modifier
                                .weight(1f)
                                .background(fc.copy(alpha = .1f), RoundedCornerShape(4.dp))
                                .padding(3.dp),
                            color = fc,
                            fontSize = 8.sp,
                            lineHeight = 11.sp
                        )
                    }
                }
            }
        }
    }
}

/** Arrow follows the actual row direction, not the selected translation language. */
@Composable
private fun ReplacementArrow(arabic: Boolean) {
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    Text(
        if (rtl) "←" else "→", color = FplCyan, fontSize = 19.sp,
        modifier = Modifier
            .width(18.dp)
            .semantics {
                contentDescription =
                    if (arabic) "بديل للاعب الأقل نقاطًا" else "Alternative for the lowest scorer"
            })
}
