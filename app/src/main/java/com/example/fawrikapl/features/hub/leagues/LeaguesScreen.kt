package com.example.fawrikapl.features.hub.leagues

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.fawrikapl.core.designsystem.EmptyState
import com.example.fawrikapl.core.designsystem.ErrorView
import com.example.fawrikapl.core.designsystem.FplHomeSkeleton
import com.example.fawrikapl.core.designsystem.bottomBarContentPadding
import com.example.fawrikapl.core.data.fetchLeagueStandingsByPhase
import com.example.fawrikapl.core.model.LeagueCategory
import com.example.fawrikapl.core.model.LeagueSortMode
import com.example.fawrikapl.core.model.LeagueStandingEntryDto
import com.example.fawrikapl.core.model.LeagueStandingsResponse
import com.example.fawrikapl.core.model.LeagueSummaryDto
import com.example.fawrikapl.core.model.ManagerDto
import com.example.fawrikapl.core.model.StandingResultRawDto
import com.example.fawrikapl.core.network.RetrofitClient
import com.example.fawrikapl.ui.theme.FplCyan
import com.example.fawrikapl.ui.theme.FplGreen
import com.example.fawrikapl.ui.theme.FplPink
import com.example.fawrikapl.ui.theme.FplPurple
import com.example.fawrikapl.ui.theme.FplSurface
import com.example.fawrikapl.ui.theme.FplText
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import retrofit2.HttpException
import java.net.HttpURLConnection
import java.net.URL
import java.util.Calendar
import kotlin.math.abs
import kotlin.time.Duration.Companion.milliseconds

data class FplMonthPhase(val phaseId: Int, val nameAr: String)

val fplMonthsList = listOf(
    FplMonthPhase(2, "Aug"),
    FplMonthPhase(3, "Sep "),
    FplMonthPhase(4, "Oct"),
    FplMonthPhase(5, "Nov"),
    FplMonthPhase(6, "Dec"),
    FplMonthPhase(7, "Jan"),
    FplMonthPhase(8, "Feb"),
    FplMonthPhase(9, "Mar"),
    FplMonthPhase(10, "Apr"),
    FplMonthPhase(11, "May ")
)

fun getCurrentDefaultMonthPhase(): FplMonthPhase {
    val currentMonth = Calendar.getInstance().get(Calendar.MONTH)
    val phaseId = when (currentMonth) {
        Calendar.AUGUST -> 2
        Calendar.SEPTEMBER -> 3
        Calendar.OCTOBER -> 4
        Calendar.NOVEMBER -> 5
        Calendar.DECEMBER -> 6
        Calendar.JANUARY -> 7
        Calendar.FEBRUARY -> 8
        Calendar.MARCH -> 9
        Calendar.APRIL -> 10
        Calendar.MAY -> 11
        else -> 2
    }
    return fplMonthsList.find { it.phaseId == phaseId } ?: fplMonthsList.first()
}

@Composable
fun LeaguesScreen(
    managerInfo: ManagerDto?,
    onGoToAccount: () -> Unit,
    onManagerClick: (Int) -> Unit
) {
    val scope = rememberCoroutineScope()
    var selectedLeague by remember { mutableStateOf<LeagueSummaryDto?>(null) }
    var rawStandings by remember { mutableStateOf<List<LeagueStandingEntryDto>>(emptyList()) }
    var searchQuery by remember { mutableStateOf("") }

    BackHandler(enabled = selectedLeague != null) {
        selectedLeague = null
        searchQuery = ""
    }

    var isLoadingStandings by remember { mutableStateOf(false) }
    var standingsError by remember { mutableStateOf<String?>(null) }

    var standingsComplete by remember { mutableStateOf(true) }
    var loadJob by remember { mutableStateOf<Job?>(null) }

    var sortMode by remember { mutableStateOf(LeagueSortMode.OVERALL) }
    var selectedMonth by remember { mutableStateOf(getCurrentDefaultMonthPhase()) }

    fun loadLeagueData(leagueId: Int, mode: LeagueSortMode, monthPhase: FplMonthPhase) {
        loadJob?.cancel() // نلغي أي تحميل قديم عشان ما يكتبش فوق الجديد
        loadJob = scope.launch {
            isLoadingStandings = true
            standingsError = null
            try {
                val phaseToFetch = if (mode == LeagueSortMode.MONTHLY) monthPhase.phaseId else 1
                val result = fetchLeagueStandingsByPhase(leagueId, phaseToFetch)
                if (result.entries.isEmpty() && !result.isComplete) {
                    standingsError = "تعذر تحميل ترتيب الدوري."
                } else {
                    rawStandings = result.entries
                    standingsComplete = result.isComplete
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                android.util.Log.e("Leagues", "standings failed", e)
                standingsError = "تعذر تحميل ترتيب الدوري (${e.javaClass.simpleName})."
            } finally {
                // لو اتلغينا بطلب أحدث، هو اللي بيتحكم في الـ loading
                if (isActive) isLoadingStandings = false
            }
        }
    }

    LaunchedEffect(managerInfo?.id) {
        loadJob?.cancel()
        selectedLeague = null
        rawStandings = emptyList()
        searchQuery = ""
        standingsError = null
        standingsComplete = true
        isLoadingStandings = false
    }

    val displayedStandings = remember(rawStandings, sortMode) {
        if (sortMode == LeagueSortMode.WEEKLY) {
            rawStandings
                .sortedWith(
                    compareByDescending<LeagueStandingEntryDto> { it.eventPoints }
                        .thenByDescending { it.totalPoints }
                )
                .let { sorted ->
                    var previousPoints: Int? = null
                    var rank = 0
                    sorted.mapIndexed { idx, item ->
                        if (previousPoints != item.eventPoints) rank = idx + 1
                        previousPoints = item.eventPoints
                        item.copy(rank = rank)
                    }
                }
        } else {
            rawStandings
        }
    }

    val filteredStandings = remember(displayedStandings, searchQuery) {
        val query = searchQuery.trim()
        if (query.isEmpty()) {
            displayedStandings
        } else {
            displayedStandings.filter { entry ->
                entry.teamName.contains(query, ignoreCase = true) ||
                        entry.playerName.contains(query, ignoreCase = true)
            }
        }
    }

    if (managerInfo == null) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = FplSurface),
                border = BorderStroke(1.dp, FplGreen.copy(alpha = 0.4f))
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "لم يتم ربط كود الفريق",
                        color = FplText,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 18.sp
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "يرجى إدخال كود فريقك (Manager ID) في قسم (حسابي) أولاً لعرض الدوريات المشترك بها وترتيبك فيها.",
                        color = FplText.copy(alpha = 0.7f),
                        fontSize = 13.sp,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Button(
                        onClick = onGoToAccount,
                        colors = ButtonDefaults.buttonColors(containerColor = FplGreen),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("Go to my account", color = FplPurple, fontWeight = FontWeight.ExtraBold)
                    }
                }
            }
        }
        return
    }

    val currentLeague = selectedLeague
    if (currentLeague != null) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    IconButton(
                        onClick = {
                            selectedLeague = null
                            searchQuery = ""
                        },
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(FplSurface)
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = FplGreen)
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = currentLeague.name,
                            color = FplText,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 17.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        val subTitle = if (!standingsComplete) {
                            "⚠ Partial list: some pages failed to load"
                        } else when (sortMode) {
                            LeagueSortMode.OVERALL -> if (currentLeague.entryRank > 0) "Overall rank: #${currentLeague.entryRank}" else "الترتيب العام للموسم"
                            LeagueSortMode.WEEKLY -> "Sort by points for the current rank"
                            LeagueSortMode.MONTHLY -> "Rank for ${selectedMonth.nameAr}"
                        }
                        Text(
                            text = subTitle,
                            color = if (standingsComplete) FplGreen else FplPink,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                IconButton(
                    onClick = { loadLeagueData(currentLeague.id, sortMode, selectedMonth) },
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(FplSurface)
                ) {
                    Icon(Icons.Default.Refresh, contentDescription = "Refresh", tint = FplCyan)
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(FplSurface)
                    .padding(4.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                LeagueSortMode.entries.forEach { mode ->
                    val isSelected = sortMode == mode
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (isSelected) FplGreen else Color.Transparent)
                            .clickable {
                                if (sortMode != mode) {
                                    val prevMode = sortMode
                                    sortMode = mode
                                    if (mode == LeagueSortMode.MONTHLY || prevMode == LeagueSortMode.MONTHLY) {
                                        loadLeagueData(currentLeague.id, mode, selectedMonth)
                                    }
                                }
                            }
                            .padding(vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = mode.title,
                            color = if (isSelected) FplPurple else FplText.copy(alpha = 0.7f),
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 12.sp
                        )
                    }
                }
            }

            if (sortMode == LeagueSortMode.MONTHLY) {
                Spacer(modifier = Modifier.height(8.dp))
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(fplMonthsList, key = { it.phaseId }) { monthItem ->
                        val isMonthSelected = selectedMonth.phaseId == monthItem.phaseId
                        FilterChip(
                            selected = isMonthSelected,
                            onClick = {
                                if (!isMonthSelected) {
                                    selectedMonth = monthItem
                                    loadLeagueData(currentLeague.id, LeagueSortMode.MONTHLY, monthItem)
                                }
                            },
                            label = {
                                Text(
                                    text = monthItem.nameAr,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = FplCyan,
                                selectedLabelColor = FplPurple,
                                containerColor = FplSurface,
                                labelColor = FplText
                            )
                        )
                    }
                }
            }

            // --- شريط البحث السريع داخل الدوري ---
            if (!isLoadingStandings && standingsError == null && displayedStandings.isNotEmpty()) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp),
                    placeholder = {
                        Text(
                            text = "Search manager or team...",
                            color = FplText.copy(alpha = 0.5f),
                            fontSize = 13.sp
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = "Search",
                            tint = FplGreen,
                            modifier = Modifier.size(20.dp)
                        )
                    },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Clear",
                                    tint = FplText.copy(alpha = 0.7f),
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = FplSurface,
                        unfocusedContainerColor = FplSurface,
                        focusedBorderColor = FplGreen,
                        unfocusedBorderColor = FplText.copy(alpha = 0.12f),
                        focusedTextColor = FplText,
                        unfocusedTextColor = FplText,
                        cursorColor = FplGreen
                    )
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            if (isLoadingStandings) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    FplHomeSkeleton()
                }
            } else if (standingsError != null) {
                ErrorView(
                    message = standingsError!!,
                    onRetry = { loadLeagueData(currentLeague.id, sortMode, selectedMonth) }
                )
            } else if (displayedStandings.isEmpty()) {
                EmptyState(
                    icon = Icons.Default.EmojiEvents,
                    title = "لا توجد نقاط مسجلة في هذه الفترة حتى الآن."
                )
            } else if (filteredStandings.isEmpty()) {
                EmptyState(
                    icon = Icons.Default.Search,
                    title = "No matching manager or team found."
                )
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(bottom = bottomBarContentPadding()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    itemsIndexed(items = filteredStandings, key = { _, entry -> entry.entryId }) { index, entry ->
                        val isCurrentUser = entry.entryId == managerInfo.id && entry.entryId > 0
                        StandingRowItem(
                            entry = entry,
                            fallbackRank = index + 1,
                            isCurrentUser = isCurrentUser,
                            sortMode = sortMode,
                            monthName = selectedMonth.nameAr,
                            onClick = { onManagerClick(entry.entryId) }
                        )
                    }
                }
            }
        }
    } else {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp),
            contentPadding = PaddingValues(bottom = bottomBarContentPadding(), top = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Leagues ${managerInfo.teamName}",
                            color = FplGreen,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 18.sp
                        )
                        Text(
                            text = "Click on league to more",
                            color = FplText.copy(alpha = 0.6f),
                            fontSize = 12.sp
                        )
                    }
                    Surface(
                        color = FplSurface,
                        shape = RoundedCornerShape(50),
                        border = BorderStroke(1.dp, FplGreen.copy(alpha = 0.4f))
                    ) {
                        Text(
                            text = "${managerInfo.classicLeagues.size} league",
                            color = FplGreen,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            if (managerInfo.classicLeagues.isEmpty()) {
                item {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 16.dp),
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = FplSurface)
                    ) {
                        Column(
                            modifier = Modifier.padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = "لم يتم العثور على دوريات محملة",
                                color = FplText,
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "اذهب إلى تبويب (حسابي) واضغط على حفظ الكود مرة أخرى لتحديث قائمة الدوريات الخاصة بك.",
                                color = FplText.copy(alpha = 0.7f),
                                fontSize = 13.sp,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(14.dp))
                            Button(
                                onClick = onGoToAccount,
                                colors = ButtonDefaults.buttonColors(containerColor = FplGreen),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text("تحديث من حسابي", color = FplPurple, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            } else {
                val grouped = managerInfo.classicLeagues.groupBy { it.category }
                val sections = listOf(
                    Triple(LeagueCategory.INVITATIONAL, "Invitational Classic Leagues", "دوريات الدعوة الخاصة"),
                    Triple(LeagueCategory.GENERAL, "General Leagues", "الدوريات العامة"),
                    Triple(LeagueCategory.BROADCASTER, "Broadcaster Leagues", "دوريات القنوات")
                )
                sections.forEach { (cat, title, subtitle) ->
                    val list = grouped[cat].orEmpty()
                    if (list.isNotEmpty()) {
                        item(key = "header_${cat.name}") {
                            LeagueSectionHeader(title = title, subtitle = subtitle, count = list.size)
                        }
                        items(items = list, key = { league -> "${cat.name}_${league.id}" }) { league ->
                            LeagueCardItem(
                                league = league,
                                onClick = {
                                    selectedLeague = league
                                    searchQuery = ""
                                    sortMode = LeagueSortMode.OVERALL
                                    loadLeagueData(league.id, LeagueSortMode.OVERALL, selectedMonth)
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun LeagueSectionHeader(title: String, subtitle: String, count: Int) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 12.dp, bottom = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column {
            Text(text = title, color = FplCyan, fontWeight = FontWeight.ExtraBold, fontSize = 15.sp)
            Text(text = subtitle, color = FplText.copy(alpha = 0.6f), fontSize = 12.sp)
        }
        Surface(
            color = FplSurface,
            shape = RoundedCornerShape(50),
            border = BorderStroke(1.dp, FplCyan.copy(alpha = 0.4f))
        ) {
            Text(
                text = "$count",
                color = FplCyan,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
            )
        }
    }
}

@Composable
fun LeagueCardItem(
    league: LeagueSummaryDto,
    onClick: () -> Unit
) {
    val rankDiff = if (league.entryLastRank > 0 && league.entryRank > 0) {
        league.entryLastRank - league.entryRank
    } else {
        0
    }
    val indicatorColor = when {
        rankDiff > 0 -> FplGreen
        rankDiff < 0 -> FplPink
        else -> FplText.copy(alpha = 0.85f)
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() },
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = FplSurface)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = league.name,
                    color = FplText,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = if (league.entryLastRank > 0) "Last rank: #${league.entryLastRank}" else "Classic league",
                    color = FplText.copy(alpha = 0.6f),
                    fontSize = 12.sp
                )
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = if (league.entryRank > 0) "#${league.entryRank}" else "-",
                        color = indicatorColor,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 17.sp
                    )
                    if (rankDiff != 0) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = if (rankDiff > 0) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                                contentDescription = null,
                                tint = indicatorColor,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "${abs(rankDiff)}",
                                color = indicatorColor,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.width(10.dp))
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = null,
                    tint = FplText.copy(alpha = 0.4f),
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
fun StandingRowItem(
    entry: LeagueStandingEntryDto,
    fallbackRank: Int,
    isCurrentUser: Boolean,
    sortMode: LeagueSortMode,
    monthName: String,
    onClick: () -> Unit
) {
    val displayRank = if (entry.rank > 0) entry.rank else fallbackRank
    val rankDiff = if (sortMode != LeagueSortMode.WEEKLY && entry.lastRank > 0 && displayRank > 0) {
        entry.lastRank - displayRank
    } else {
        0
    }
    val rankColor = when {
        rankDiff > 0 -> FplGreen
        rankDiff < 0 -> FplPink
        else -> FplText.copy(alpha = 0.6f)
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .then(
                if (isCurrentUser) Modifier.border(1.5.dp, FplGreen, RoundedCornerShape(14.dp))
                else Modifier
            ),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isCurrentUser) FplGreen.copy(alpha = 0.12f) else FplSurface
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.width(48.dp)
                ) {
                    Text(
                        text = "$displayRank",
                        color = if (isCurrentUser) FplGreen else FplText,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 15.sp
                    )
                    if (rankDiff != 0) {
                        Text(
                            text = if (rankDiff > 0) "▲$rankDiff" else "▼${abs(rankDiff)}",
                            color = rankColor,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Spacer(modifier = Modifier.width(8.dp))

                Column {
                    Text(
                        text = entry.teamName.ifEmpty { "FPL Team" },
                        color = if (isCurrentUser) FplGreen else FplText,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = entry.playerName.ifEmpty { "Manager" },
                        color = FplText.copy(alpha = 0.65f),
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Column(horizontalAlignment = Alignment.End) {
                when (sortMode) {
                    LeagueSortMode.WEEKLY -> {
                        Text(
                            text = "${entry.eventPoints} P",
                            color = FplCyan,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 15.sp
                        )
                        Text(
                            text = "Total points: ${entry.totalPoints}",
                            color = FplText.copy(alpha = 0.65f),
                            fontSize = 11.sp
                        )
                    }
                    LeagueSortMode.MONTHLY -> {
                        Text(
                            text = "${entry.totalPoints} P",
                            color = FplGreen,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 15.sp
                        )
                        Text(
                            text = "Month $monthName GW: ${entry.eventPoints}",
                            color = FplText.copy(alpha = 0.65f),
                            fontSize = 11.sp
                        )
                    }
                    LeagueSortMode.OVERALL -> {
                        Text(
                            text = "${entry.totalPoints} P",
                            color = FplGreen,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 15.sp
                        )
                        Text(
                            text = "GW: ${entry.eventPoints}",
                            color = FplText.copy(alpha = 0.75f),
                            fontSize = 12.sp
                        )
                    }
                }
            }
        }
    }
}
