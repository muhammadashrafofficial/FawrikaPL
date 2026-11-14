package com.example.fawrikapl.features.pricetracker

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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.fawrikapl.core.designsystem.TeamKitIcon
import com.example.fawrikapl.core.model.PlayerDto
import com.example.fawrikapl.core.model.TeamDto
import com.example.fawrikapl.core.network.RetrofitClient
import com.example.fawrikapl.ui.theme.FplCyan
import com.example.fawrikapl.ui.theme.FplDarkBg
import com.example.fawrikapl.ui.theme.FplGreen
import com.example.fawrikapl.ui.theme.FplPink
import com.example.fawrikapl.ui.theme.FplPurple
import com.example.fawrikapl.ui.theme.FplSurface
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs

private data class LivePriceItemUi(
    val player: PlayerDto,
    val netTransfers: Int,
    val targetPercent: Double, // من -130.0 إلى +130.0
    val isRising: Boolean
)

@Composable
fun PriceTrackerScreen(
    players: List<PlayerDto>,
    teamsMap: Map<Int, TeamDto>,
    onPlayerClick: (PlayerDto) -> Unit
) {
    val scope = rememberCoroutineScope()

    // قائمة حية قابلة للتحديث اللحظي من السيرفر مباشرة
    var livePlayers by remember(players) { mutableStateOf(players) }
    var isRefreshing by remember { mutableStateOf(false) }
    var lastSyncTime by remember {
        mutableStateOf(SimpleDateFormat("hh:mm:ss a", Locale.ENGLISH).format(Date()))
    }

    // 0 = Expected Tonight (Live Predictor), 1 = GW Risers, 2 = GW Fallers
    var selectedMode by remember { mutableIntStateOf(0) }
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
                    livePlayers = freshList
                    lastSyncTime = SimpleDateFormat("hh:mm:ss a", Locale.ENGLISH).format(Date())
                }
            } catch (e: Exception) {
                e.printStackTrace()
            } finally {
                isRefreshing = false
            }
        }
    }

    // حساب خوارزمية التقدم اللحظي نحو تغير السعر (Target %)
    val predictedItems = remember(livePlayers, predictorSubFilter, searchQuery) {
        if (livePlayers.isEmpty()) emptyList()
        else {
            // تحديد سقف التحويلات القياسي في الجولة الحالية لمعايرة المؤشر بدقة
            val maxNetRise = livePlayers
                .maxOfOrNull { (it.transfersInEvent - it.transfersOutEvent).coerceAtLeast(1) }
                ?.coerceAtLeast(45_000) ?: 60_000

            val maxNetFall = livePlayers
                .maxOfOrNull { (it.transfersOutEvent - it.transfersInEvent).coerceAtLeast(1) }
                ?.coerceAtLeast(35_000) ?: 50_000

            livePlayers
                .asSequence()
                .filter { p ->
                    searchQuery.isBlank() || p.name.contains(searchQuery.trim(), ignoreCase = true)
                }
                .map { p ->
                    val net = p.transfersInEvent - p.transfersOutEvent
                    val own = (p.ownership.toDoubleOrNull() ?: 1.0).coerceAtLeast(0.5)

                    val rawTarget = if (net >= 0) {
                        // اللاعبون الذين لم يرتفعوا بعد أو عليهم طلب هائل يقتربون من +100%
                        val threshold = (maxNetRise * 0.62) + (own * 900.0)
                        (net / threshold) * 100.0
                    } else {
                        // اللاعبون المصابون أو ذوو الملكية المنخفضة ينخفضون بسرعة أكبر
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
                        else -> abs(item.targetPercent) >= 22.0 || searchQuery.isNotBlank()
                    }
                }
                .sortedByDescending { abs(it.targetPercent) }
                .take(60)
                .toList()
        }
    }

    val officialChangesList = remember(livePlayers, selectedMode, searchQuery) {
        if (selectedMode == 0) emptyList()
        else {
            livePlayers
                .filter { p ->
                    val matchesSearch = searchQuery.isBlank() ||
                            p.name.contains(searchQuery.trim(), ignoreCase = true)
                    val matchesType = if (selectedMode == 1) p.priceChangeEvent > 0 else p.priceChangeEvent < 0
                    matchesSearch && matchesType
                }
                .sortedWith(
                    compareByDescending<PlayerDto> { abs(it.priceChangeEvent) }
                        .thenByDescending { abs(it.transfersInEvent - it.transfersOutEvent) }
                )
        }
    }

    val tonightRisersCount = remember(predictedItems) {
        predictedItems.count { it.targetPercent >= 95.0 }
    }
    val tonightFallersCount = remember(predictedItems) {
        predictedItems.count { it.targetPercent <= -95.0 }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
    ) {
        // 1. بانر الرادار اللحظي العلوي + زر المزامنة الحية
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = FplSurface),
            border = BorderStroke(1.dp, FplCyan.copy(alpha = 0.3f))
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
                                text = "Live Price Predictor",
                                color = Color.White,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 15.sp
                            )
                        }
                        Text(
                            text = "Last live sync: $lastSyncTime • Target ±100% triggers change",
                            color = Color.White.copy(alpha = 0.6f),
                            fontSize = 11.sp
                        )
                    }

                    IconButton(
                        onClick = { refreshLiveTransferData() },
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
                                contentDescription = "Sync Live Prices",
                                tint = FplCyan,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }

                // ملخص المتوقع تغير سعرهم الليلة (فوق 95%)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .background(FplGreen.copy(alpha = 0.12f))
                            .border(1.dp, FplGreen.copy(alpha = 0.35f), RoundedCornerShape(10.dp))
                            .clickable {
                                selectedMode = 0
                                predictorSubFilter = 1
                            }
                            .padding(vertical = 6.dp, horizontal = 10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "▲ Due to Rise",
                                color = FplGreen,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "$tonightRisersCount",
                                color = FplGreen,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .background(FplPink.copy(alpha = 0.12f))
                            .border(1.dp, FplPink.copy(alpha = 0.35f), RoundedCornerShape(10.dp))
                            .clickable {
                                selectedMode = 0
                                predictorSubFilter = 2
                            }
                            .padding(vertical = 6.dp, horizontal = 10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "▼ Due to Fall",
                                color = FplPink,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "$tonightFallersCount",
                                color = FplPink,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // 2. أزرار التبديل بين (التوقعات اللحظية / الارتفاعات الرسمية / الانخفاضات الرسمية)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(FplSurface)
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            val modes = listOf("🔥 Live Target %", "📈 GW Risers", "📉 GW Fallers")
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
                        .clickable { selectedMode = idx }
                        .padding(vertical = 7.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = title,
                        color = if (isSelected && idx != 2) FplPurple else Color.White,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 11.sp,
                        maxLines = 1
                    )
                }
            }
        }

        // فلاتر فرعية لوضع التوقعات اللحظية (All / Rising / Falling) + بحث سريع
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
                        text = "Search player...",
                        color = Color.White.copy(alpha = 0.45f),
                        fontSize = 12.sp
                    )
                },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = null,
                        tint = FplCyan,
                        modifier = Modifier.size(18.dp)
                    )
                },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = FplSurface,
                    unfocusedContainerColor = FplSurface,
                    focusedBorderColor = FplCyan,
                    unfocusedBorderColor = Color.White.copy(alpha = 0.1f),
                    focusedTextColor = Color.White,
                    unfocusedTextColor = Color.White
                ),
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
            )

            if (selectedMode == 0) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(FplSurface)
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    listOf("All" to 0, "▲" to 1, "▼" to 2).forEach { (label, filterVal) ->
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
                                color = if (active && filterVal != 2) FplPurple else Color.White,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 11.sp
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // 3. قائمة اللاعبين
        if (selectedMode == 0) {
            if (predictedItems.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(
                        text = "No players matching this live filter.",
                        color = Color.White.copy(alpha = 0.6f),
                        fontSize = 14.sp
                    )
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(bottom = 110.dp),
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
        } else {
            if (officialChangesList.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(
                        text = if (selectedMode == 1)
                            "No official price rises recorded in this GW yet."
                        else
                            "No official price falls recorded in this GW yet.",
                        color = Color.White.copy(alpha = 0.6f),
                        fontSize = 14.sp,
                        textAlign = TextAlign.Center
                    )
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(bottom = 110.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(officialChangesList, key = { it.id }) { player ->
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
        item.targetPercent >= 95.0 -> "RISING TONIGHT ⚡"
        item.targetPercent >= 65.0 -> "APPROACHING RISE"
        item.targetPercent <= -95.0 -> "FALLING TONIGHT ⚠️"
        item.targetPercent <= -65.0 -> "APPROACHING DROP"
        item.isRising -> "TRENDING UP"
        else -> "TRENDING DOWN"
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .border(
                width = if (isImminent) 1.5.dp else 1.dp,
                color = if (isImminent) accentColor.copy(alpha = 0.7f) else Color.White.copy(alpha = 0.07f),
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
                                color = Color.White,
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
                                    fontSize = 8.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(2.dp))

                        val netSign = if (item.netTransfers >= 0) "+" else ""
                        Text(
                            text = "${team?.shortName ?: ""} • ${player.positionName} • Own ${player.ownership}% • Net: $netSign${formatCompactNumber(item.netTransfers)}",
                            color = Color.White.copy(alpha = 0.65f),
                            fontSize = 11.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Spacer(modifier = Modifier.width(8.dp))

                // السعر الحالي -> السعر المتوقع
                Column(
                    horizontalAlignment = Alignment.End,
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(FplDarkBg)
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = "£${String.format(Locale.ENGLISH, "%.1f", player.price)}m",
                        color = Color.White,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 13.sp
                    )
                    Text(
                        text = "→ £${String.format(Locale.ENGLISH, "%.1f", nextExpectedPrice)}m",
                        color = accentColor,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 10.sp
                    )
                }
            }

            // شريط التقدم المئوي نحو الـ 100%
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
                    text = "$sign${String.format(Locale.ENGLISH, "%.1f", item.targetPercent)}%",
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
                        color = Color.White,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 15.sp
                    )
                    Text(
                        text = "${team?.shortName ?: ""} • ${player.positionName} • Selected ${player.ownership}%",
                        color = Color.White.copy(alpha = 0.65f),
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
                        text = "£${String.format(Locale.ENGLISH, "%.1f", player.price)}m",
                        color = Color.White,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 14.sp
                    )
                    Text(
                        text = "GW Change",
                        color = Color.White.copy(alpha = 0.5f),
                        fontSize = 9.sp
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
                        text = "$sign${String.format(Locale.ENGLISH, "%.1f", changeInMillions)}m",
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
        absNum >= 1_000_000 -> String.format(Locale.ENGLISH, "%.1fM", absNum / 1_000_000.0)
        absNum >= 1_000 -> String.format(Locale.ENGLISH, "%.1fK", absNum / 1_000.0)
        else -> absNum.toString()
    }
}