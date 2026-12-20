package com.fawrika.app.features.hub.pricetracker

import android.util.Log
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fawrika.app.core.designsystem.EmptyState
import com.fawrika.app.core.designsystem.TeamKitIcon
import com.fawrika.app.core.designsystem.bottomBarContentPadding
import com.fawrika.app.core.localization.tr
import com.fawrika.app.core.model.PlayerDto
import com.fawrika.app.core.model.TeamDto
import com.fawrika.app.core.network.RetrofitClient
import com.fawrika.app.core.designsystem.FplCyan
import com.fawrika.app.core.designsystem.FplDarkBg
import com.fawrika.app.core.designsystem.FplGreen
import com.fawrika.app.core.designsystem.FplPink
import com.fawrika.app.core.designsystem.FplPurple
import com.fawrika.app.core.designsystem.FplSurface
import com.fawrika.app.core.designsystem.FplText
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.coroutines.cancellation.CancellationException
import kotlin.math.abs
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private data class LivePriceItemUi(
    val player: PlayerDto,
    val netTransfers: Int,
    val targetPercent: Double, // من -125.0 إلى +125.0
    val isRising: Boolean
)

@Composable
fun PriceTrackerScreen(
    players: List<PlayerDto>,
    teamsMap: Map<Int, TeamDto>,
    onPlayerClick: (PlayerDto) -> Unit,
    onPlayersUpdated: ((List<PlayerDto>) -> Unit)? = null
) {
    val scope = rememberCoroutineScope()

    // الاحتفاظ بالتحديث اليدوي وعدم مسحه عند إعادة التركيب إلا إذا وصلت بيانات أحدث من الأب
    var upstreamSnapshot by remember { mutableStateOf(players) }
    var manualPlayers by remember { mutableStateOf<List<PlayerDto>?>(null) }

    LaunchedEffect(players) {
        if (players !== upstreamSnapshot && players != upstreamSnapshot) {
            upstreamSnapshot = players
            manualPlayers = null
        }
    }

    val activePlayers = manualPlayers ?: players

    var isRefreshing by remember { mutableStateOf(false) }
    var lastSyncTime by remember {
        mutableStateOf(SimpleDateFormat("hh:mm:ss a", Locale.US).format(Date()))
    }

    // 0 = Live Target %, 1 = GW Risers, 2 = GW Fallers
    val pagerState = rememberPagerState(pageCount = { 3 })
    val selectedMode = pagerState.targetPage

    // في وضع التوقعات: 0 = الكل، 1 = متوقع ارتفاعهم، 2 = متوقع انخفاضهم
    var predictorSubFilter by remember { mutableIntStateOf(0) }
    var searchQuery by remember { mutableStateOf("") }

    fun refreshLiveTransferData() {
        if (isRefreshing) return
        scope.launch {
            isRefreshing = true
            try {
                val freshList = withContext(Dispatchers.IO) {
                    RetrofitClient.api.getBootstrap().elements
                }
                if (freshList.isNotEmpty()) {
                    manualPlayers = freshList
                    lastSyncTime = SimpleDateFormat("hh:mm:ss a", Locale.US).format(Date())
                    onPlayersUpdated?.invoke(freshList)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e("PriceTracker", "Failed to sync live prices", e)
            } finally {
                isRefreshing = false
            }
        }
    }

    fun matchesQuery(player: PlayerDto, trimmedQuery: String): Boolean {
        if (trimmedQuery.isEmpty()) return true
        if (player.name.contains(trimmedQuery, ignoreCase = true)) return true
        val team = teamsMap[player.teamId] ?: return false
        return team.name.contains(trimmedQuery, ignoreCase = true) ||
                team.shortName.contains(trimmedQuery, ignoreCase = true)
    }

    // حساب خوارزمية التقدم اللحظي نحو تغير السعر (Target %)
    val predictedItems = remember(activePlayers, predictorSubFilter, searchQuery, teamsMap) {
        if (activePlayers.isEmpty()) {
            emptyList()
        } else {
            val trimmed = searchQuery.trim()
            val maxNetRise = activePlayers
                .maxOfOrNull { (it.transfersInEvent - it.transfersOutEvent).coerceAtLeast(1) }
                ?.coerceAtLeast(45_000) ?: 60_000

            val maxNetFall = activePlayers
                .maxOfOrNull { (it.transfersOutEvent - it.transfersInEvent).coerceAtLeast(1) }
                ?.coerceAtLeast(35_000) ?: 50_000

            activePlayers
                .asSequence()
                .filter { matchesQuery(it, trimmed) }
                .map { p ->
                    val net = p.transfersInEvent - p.transfersOutEvent
                    val own = (p.ownership.toDoubleOrNull() ?: 1.0).coerceAtLeast(0.5)

                    val rawTarget = if (net >= 0) {
                        val threshold = (maxNetRise * 0.62) + (own * 900.0)
                        (net / threshold) * 100.0
                    } else {
                        val injuryFactor = if (p.status != "a" && p.news.isNotBlank()) 1.25 else 1.0
                        val threshold = ((maxNetFall * 0.52) + (own * 1_200.0)) * injuryFactor
                        (net / threshold) * 100.0
                    }

                    LivePriceItemUi(
                        player = p,
                        netTransfers = net,
                        targetPercent = rawTarget.coerceIn(-125.0, 125.0),
                        isRising = net >= 0
                    )
                }
                .filter { item ->
                    when (predictorSubFilter) {
                        1 -> item.isRising && item.targetPercent >= 18.0
                        2 -> !item.isRising && item.targetPercent <= -18.0
                        else -> abs(item.targetPercent) >= 22.0 || trimmed.isNotEmpty()
                    }
                }
                .sortedByDescending { abs(it.targetPercent) }
                .take(60)
                .toList()
        }
    }

    // تجهيز قائمة الارتفاعات الرسمية (Page 1)
    val gwRisersList = remember(activePlayers, searchQuery, teamsMap) {
        val trimmed = searchQuery.trim()
        activePlayers
            .filter { p -> matchesQuery(p, trimmed) && p.priceChangeEvent > 0 }
            .sortedWith(
                compareByDescending<PlayerDto> { abs(it.priceChangeEvent) }
                    .thenByDescending { abs(it.transfersInEvent - it.transfersOutEvent) }
            )
    }

    // تجهيز قائمة الانخفاضات الرسمية (Page 2)
    val gwFallersList = remember(activePlayers, searchQuery, teamsMap) {
        val trimmed = searchQuery.trim()
        activePlayers
            .filter { p -> matchesQuery(p, trimmed) && p.priceChangeEvent < 0 }
            .sortedWith(
                compareByDescending<PlayerDto> { abs(it.priceChangeEvent) }
                    .thenByDescending { abs(it.transfersInEvent - it.transfersOutEvent) }
            )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
    ) {
        PricePredictorHeaderCard(
            isRefreshing = isRefreshing,
            lastSyncTime = lastSyncTime,
            onRefresh = { refreshLiveTransferData() }
        )

        Spacer(modifier = Modifier.height(8.dp))

        PriceTrackerModeTabs(
            selectedMode = selectedMode,
            onSelectMode = { idx -> scope.launch { pagerState.animateScrollToPage(idx) } }
        )

        Spacer(modifier = Modifier.height(8.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = {
                    Text(
                        text = tr("ابحث عن لاعب أو نادي...", "Search player or club..."),
                        color = FplText.copy(alpha = 0.45f),
                        fontSize = 12.sp
                    )
                },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = tr("بحث", "Search"),
                        tint = FplCyan,
                        modifier = Modifier.size(18.dp)
                    )
                },
                trailingIcon = if (searchQuery.isNotEmpty()) {
                    {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = tr("مسح البحث", "Clear search"),
                                tint = FplText.copy(alpha = 0.6f),
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                } else null,
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = FplSurface,
                    unfocusedContainerColor = FplSurface,
                    focusedBorderColor = FplCyan,
                    unfocusedBorderColor = FplText.copy(alpha = 0.1f),
                    focusedTextColor = FplText,
                    unfocusedTextColor = FplText
                ),
                modifier = Modifier
                    .weight(1f)
                    .height(54.dp)
            )

            if (selectedMode == 0) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(FplSurface)
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    listOf(tr("الكل", "All") to 0, "▲" to 1, "▼" to 2).forEach { (label, filterVal) ->
                        val active = predictorSubFilter == filterVal
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(
                                    when {
                                        !active -> Color.Transparent
                                        filterVal == 1 -> FplGreen
                                        filterVal == 2 -> FplPink
                                        else -> FplCyan
                                    }
                                )
                                .clickable { predictorSubFilter = filterVal }
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = label,
                                color = when {
                                    !active -> FplText
                                    filterVal == 2 -> Color.White
                                    else -> FplPurple
                                },
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 11.sp
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        HorizontalPager(
            state = pagerState,
            modifier = Modifier.fillMaxSize(),
            pageSpacing = 12.dp,
            beyondViewportPageCount = 0,
            flingBehavior = com.fawrika.app.core.designsystem.rememberSmoothPagerFlingBehavior(pagerState)
        ) { page ->
            when (page) {
                0 -> {
                    if (predictedItems.isEmpty()) {
                        EmptyState(
                            icon = Icons.Default.BarChart,
                            title = tr("لا يوجد لاعبون مطابقون لهذا الفلتر.", "No players matching this live filter.")
                        )
                    } else {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(bottom = bottomBarContentPadding()),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(predictedItems, key = { it.player.id }) { item ->
                                LivePredictorCard(
                                    item = item,
                                    team = teamsMap[item.player.teamId],
                                    onClick = { onPlayerClick(item.player) }
                                )
                            }
                        }
                    }
                }

                1 -> {
                    if (gwRisersList.isEmpty()) {
                        EmptyState(
                            icon = Icons.Default.BarChart,
                            title = tr("لا توجد ارتفاعات رسمية مسجلة في هذه الجولة بعد.", "No official price rises recorded in this GW yet.")
                        )
                    } else {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(bottom = bottomBarContentPadding()),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(gwRisersList, key = { it.id }) { player ->
                                OfficialPriceChangeCard(
                                    player = player,
                                    team = teamsMap[player.teamId],
                                    onClick = { onPlayerClick(player) }
                                )
                            }
                        }
                    }
                }

                else -> {
                    if (gwFallersList.isEmpty()) {
                        EmptyState(
                            icon = Icons.Default.BarChart,
                            title = tr("لا توجد انخفاضات رسمية مسجلة في هذه الجولة بعد.", "No official price falls recorded in this GW yet.")
                        )
                    } else {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(bottom = bottomBarContentPadding()),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(gwFallersList, key = { it.id }) { player ->
                                OfficialPriceChangeCard(
                                    player = player,
                                    team = teamsMap[player.teamId],
                                    onClick = { onPlayerClick(player) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PricePredictorHeaderCard(
    isRefreshing: Boolean,
    lastSyncTime: String,
    onRefresh: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = FplSurface),
        border = BorderStroke(1.dp, FplCyan.copy(alpha = 0.3f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(if (isRefreshing) FplCyan else FplGreen)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = tr("توقعات تغيّر الأسعار المباشرة", "Live Price Predictor"),
                        color = FplText,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 15.sp
                    )
                }
                Text(
                    text = tr("آخر تحديث: $lastSyncTime • الهدف ±100%", "Last live sync: $lastSyncTime • Target ±100%"),
                    color = FplText.copy(alpha = 0.6f),
                    fontSize = 11.sp
                )
            }

            IconButton(
                onClick = onRefresh,
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(FplDarkBg)
                    .border(1.dp, FplCyan.copy(alpha = 0.4f), CircleShape)
            ) {
                if (isRefreshing) {
                    CircularProgressIndicator(
                        color = FplCyan,
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp
                    )
                } else {
                    Icon(
                        imageVector = Icons.Default.Refresh,
                        contentDescription = tr("تحديث الأسعار", "Sync Live Prices"),
                        tint = FplCyan,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun PriceTrackerModeTabs(
    selectedMode: Int,
    onSelectMode: (Int) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(FplSurface)
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        val modes = listOf(tr("🔥 التوقعات %", "🔥 Live Target %"), tr("📈 الارتفاعات", "📈 GW Risers"), tr("📉 الانخفاضات", "📉 GW Fallers"))
        modes.forEachIndexed { idx, title ->
            val isSelected = selectedMode == idx
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(9.dp))
                    .background(
                        when {
                            !isSelected -> Color.Transparent
                            idx == 0 -> FplCyan
                            idx == 1 -> FplGreen
                            else -> FplPink
                        }
                    )
                    .clickable { onSelectMode(idx) }
                    .padding(vertical = 7.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = title,
                    color = when {
                        !isSelected -> FplText
                        idx == 2 -> Color.White
                        else -> FplPurple
                    },
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 11.sp,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun LivePredictorCard(
    item: LivePriceItemUi,
    team: TeamDto?,
    onClick: () -> Unit
) {
    val player = item.player
    val absTarget = abs(item.targetPercent)
    val isImminent = absTarget >= 95.0
    val accentColor = if (item.isRising) FplGreen else FplPink

    val nextExpectedPrice = if (item.isRising) player.price + 0.1 else player.price - 0.1
    val statusBadgeText = when {
        item.targetPercent >= 95.0 -> tr("يرتفع الليلة ⚡", "RISING TONIGHT ⚡")
        item.targetPercent >= 65.0 -> tr("قريب من الارتفاع", "APPROACHING RISE")
        item.targetPercent <= -95.0 -> tr("ينخفض الليلة ⚠️", "FALLING TONIGHT ⚠️")
        item.targetPercent <= -65.0 -> tr("قريب من الانخفاض", "APPROACHING DROP")
        item.isRising -> tr("في صعود", "TRENDING UP")
        else -> tr("في هبوط", "TRENDING DOWN")
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .border(
                width = if (isImminent) 1.5.dp else 1.dp,
                color = if (isImminent) accentColor.copy(alpha = 0.7f) else FplText.copy(alpha = 0.07f),
                shape = RoundedCornerShape(16.dp)
            ),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = FplSurface)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    TeamKitIcon(
                        teamCode = player.teamCode.takeIf { it > 0 } ?: team?.code,
                        teamShort = team?.shortName ?: "FPL",
                        isGoalkeeper = player.position == 1,
                        modifier = Modifier.size(42.dp)
                    )

                    Spacer(modifier = Modifier.width(10.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = player.name,
                                color = FplText,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 15.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(5.dp))
                                    .background(accentColor.copy(alpha = if (isImminent) 0.25f else 0.14f))
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = statusBadgeText,
                                    color = accentColor,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(2.dp))

                        val netSign = if (item.netTransfers >= 0) "+" else ""
                        Text(
                            text = tr(
                                "${team?.shortName ?: ""} • ${player.positionName} • ملكية ${player.ownership}% • صافي: $netSign${formatCompactNumber(item.netTransfers)}",
                                "${team?.shortName ?: ""} • ${player.positionName} • Own ${player.ownership}% • Net: $netSign${formatCompactNumber(item.netTransfers)}"
                            ),
                            color = FplText.copy(alpha = 0.65f),
                            fontSize = 11.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Spacer(modifier = Modifier.width(8.dp))

                Column(
                    horizontalAlignment = Alignment.End,
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(FplDarkBg)
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = "£${String.format(Locale.US, "%.1f", player.price)}m",
                        color = FplText,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 13.sp
                    )
                    Text(
                        text = "→ £${String.format(Locale.US, "%.1f", nextExpectedPrice)}m",
                        color = accentColor,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 10.sp
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                LinearProgressIndicator(
                    progress = { (absTarget.toFloat() / 100f).coerceIn(0.04f, 1f) },
                    modifier = Modifier
                        .weight(1f)
                        .height(6.dp)
                        .clip(CircleShape),
                    color = accentColor,
                    trackColor = FplDarkBg
                )

                val sign = if (item.targetPercent >= 0) "+" else ""
                Text(
                    text = "$sign${String.format(Locale.US, "%.1f", item.targetPercent)}%",
                    color = accentColor,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }
        }
    }
}

@Composable
private fun OfficialPriceChangeCard(
    player: PlayerDto,
    team: TeamDto?,
    onClick: () -> Unit
) {
    val isRiser = player.priceChangeEvent > 0
    val accentColor = if (isRiser) FplGreen else FplPink
    val changeInMillions = player.priceChangeEvent / 10.0
    val sign = if (isRiser) "+" else ""

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() },
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = FplSurface),
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.3f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                TeamKitIcon(
                    teamCode = player.teamCode.takeIf { it > 0 } ?: team?.code,
                    teamShort = team?.shortName ?: "FPL",
                    isGoalkeeper = player.position == 1,
                    modifier = Modifier.size(42.dp)
                )

                Spacer(modifier = Modifier.width(10.dp))

                Column {
                    Text(
                        text = player.name,
                        color = FplText,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 15.sp
                    )
                    Text(
                        text = tr(
                            "${team?.shortName ?: ""} • ${player.positionName} • ملكية ${player.ownership}%",
                            "${team?.shortName ?: ""} • ${player.positionName} • Selected ${player.ownership}%"
                        ),
                        color = FplText.copy(alpha = 0.65f),
                        fontSize = 11.sp
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "£${String.format(Locale.US, "%.1f", player.price)}m",
                        color = FplText,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 14.sp
                    )
                    Text(
                        text = tr("تغيّر الجولة", "GW Change"),
                        color = FplText.copy(alpha = 0.5f),
                        fontSize = 10.sp
                    )
                }

                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(accentColor.copy(alpha = 0.16f))
                        .border(1.dp, accentColor.copy(alpha = 0.5f), RoundedCornerShape(10.dp))
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = if (isRiser) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "$sign${String.format(Locale.US, "%.1f", changeInMillions)}m",
                        color = accentColor,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 12.sp
                    )
                }
            }
        }
    }
}

private fun formatCompactNumber(number: Int): String {
    val absNum = abs(number)
    return when {
        absNum >= 1_000_000 -> String.format(Locale.US, "%.1fM", absNum / 1_000_000.0)
        absNum >= 1_000 -> String.format(Locale.US, "%.1fK", absNum / 1_000.0)
        else -> absNum.toString()
    }
}