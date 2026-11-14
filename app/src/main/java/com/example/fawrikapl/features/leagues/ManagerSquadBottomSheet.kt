package com.example.fawrikapl.features.leagues

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.fawrikapl.core.designsystem.TeamKitIcon
import com.example.fawrikapl.core.model.GameweekDto
import com.example.fawrikapl.core.model.MatchStatus
import com.example.fawrikapl.core.model.PickDto
import com.example.fawrikapl.core.model.PlayerDto
import com.example.fawrikapl.core.model.SquadDisplayMode
import com.example.fawrikapl.core.model.TeamDto
import com.example.fawrikapl.core.network.RetrofitClient
import com.example.fawrikapl.features.home.FootballPitchView
import com.example.fawrikapl.features.home.buildSquadForMode
import com.example.fawrikapl.ui.theme.FplCyan
import com.example.fawrikapl.ui.theme.FplDarkBg
import com.example.fawrikapl.ui.theme.FplGreen
import com.example.fawrikapl.ui.theme.FplPink
import com.example.fawrikapl.ui.theme.FplPurple
import com.example.fawrikapl.ui.theme.FplSurface
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

// دالة آمنة لقراءة كود المدرب سواء كان محفوظاً كـ String أو Int أو Long بدون أي Crash
private fun getSafeSavedManagerId(context: Context): Int? {
    val prefNames = listOf("fpl_prefs", "fawrika_prefs", "${context.packageName}_preferences")
    val keys = listOf("saved_manager_id", "manager_id", "account_code", "entry_id", "last_manager_id")

    for (prefName in prefNames) {
        val prefs = context.getSharedPreferences(prefName, Context.MODE_PRIVATE)
        val allEntries = prefs.all
        for (key in keys) {
            val value = allEntries[key] ?: continue
            when (value) {
                is Int -> if (value > 0) return value
                is Long -> if (value > 0L) return value.toInt()
                is String -> value.trim().toIntOrNull()?.let { if (it > 0) return it }
            }
        }
    }
    return null
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ManagerSquadBottomSheet(
    managerId: Int,
    currentGw: GameweekDto?,
    players: List<PlayerDto>,
    teamsMap: Map<Int, TeamDto>,
    teamStatuses: Map<Int, MatchStatus> = emptyMap(),
    onDismiss: () -> Unit,
    onPlayerClick: (PlayerDto) -> Unit
) {
    val context = LocalContext.current
    val currentGwId = (currentGw?.id ?: 1).coerceAtLeast(1)
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var isLoading by remember { mutableStateOf(true) }
    var managerPicks by remember { mutableStateOf<List<PickDto>>(emptyList()) }
    var myPicks by remember { mutableStateOf<List<PickDto>>(emptyList()) }
    var entryName by remember { mutableStateOf("Team #$managerId") }
    var playerName by remember { mutableStateOf("Manager") }
    var activeChip by remember { mutableStateOf<String?>(null) }
    var showRivalComparison by remember { mutableStateOf(false) }

    val squadData = remember(players, managerPicks, teamStatuses) {
        try {
            buildSquadForMode(
                players = players,
                managerPicks = managerPicks,
                mode = SquadDisplayMode.MY_TEAM,
                teamStatuses = teamStatuses
            )
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    val viceCaptainId = remember(managerPicks) {
        managerPicks.find { it.isViceCaptain }?.element
    }

    LaunchedEffect(managerId, currentGwId) {
        isLoading = true
        val mySavedId = try {
            getSafeSavedManagerId(context)
        } catch (e: Exception) {
            null
        }

        coroutineScope {
            val infoDeferred = async(Dispatchers.IO) {
                try {
                    val url = URL("https://fantasy.premierleague.com/api/entry/$managerId/")
                    val conn = (url.openConnection() as HttpURLConnection).apply {
                        requestMethod = "GET"
                        connectTimeout = 6_000
                        readTimeout = 6_000
                        setRequestProperty("User-Agent", "Mozilla/5.0")
                    }
                    val json = JSONObject(conn.inputStream.bufferedReader().use { it.readText() })
                    val tName = json.optString("name", "Team #$managerId")
                    val fName = json.optString("player_first_name", "")
                    val lName = json.optString("player_last_name", "")
                    val pName = "$fName $lName".trim().ifEmpty { "Manager" }
                    Pair(tName, pName)
                } catch (e: Exception) {
                    null
                }
            }

            val picksDeferred = async(Dispatchers.IO) {
                try {
                    RetrofitClient.api.getManagerPicks(managerId, currentGwId)
                } catch (e: Exception) {
                    null
                }
            }

            val myPicksDeferred = async(Dispatchers.IO) {
                if (mySavedId != null && mySavedId != managerId) {
                    try {
                        RetrofitClient.api.getManagerPicks(mySavedId, currentGwId).picks?.map { raw ->
                            PickDto(
                                playerId = raw.element,
                                pitchPosition = raw.position,
                                multiplier = raw.multiplier,
                                isCaptain = raw.isCaptain,
                                isViceCaptain = raw.isViceCaptain
                            )
                        } ?: emptyList()
                    } catch (e: Exception) {
                        emptyList()
                    }
                } else {
                    emptyList()
                }
            }

            infoDeferred.await()?.let { (tName, pName) ->
                entryName = tName
                playerName = pName
            }

            val picksResponse = picksDeferred.await()
            managerPicks = picksResponse?.picks?.map { raw ->
                PickDto(
                    playerId = raw.element,
                    pitchPosition = raw.position,
                    multiplier = raw.multiplier,
                    isCaptain = raw.isCaptain,
                    isViceCaptain = raw.isViceCaptain
                )
            } ?: emptyList()
            activeChip = picksResponse?.activeChip
            myPicks = myPicksDeferred.await()
        }
        isLoading = false
    }

    val totalGwPts = remember(managerPicks, players, activeChip) {
        val playersById = players.associateBy { it.id }
        val isBenchBoost = activeChip == "bboost"
        managerPicks
            .filter { isBenchBoost || it.position <= 11 }
            .sumOf { pick ->
                (playersById[pick.playerId]?.gwPoints ?: 0) * pick.multiplier.coerceAtLeast(1)
            }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = FplSurface,
        dragHandle = { BottomSheetDefaults.DragHandle(color = Color.White.copy(alpha = 0.3f)) }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.92f)
                .verticalScroll(rememberScrollState())
                .padding(bottom = 24.dp)
        ) {
            // هيدر معلومات المدرب
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = entryName,
                        color = Color.White,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "$playerName • GW $currentGwId",
                        color = FplCyan,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(FplDarkBg)
                            .border(1.dp, FplGreen.copy(alpha = 0.4f), RoundedCornerShape(10.dp))
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = "$totalGwPts",
                            color = FplGreen,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            text = "GW PTS",
                            color = Color.White.copy(alpha = 0.6f),
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(FplDarkBg)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close",
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            if (isLoading) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(380.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = FplGreen)
                }
            } else if (managerPicks.isEmpty() || squadData == null) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(260.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Unable to load manager picks for GW $currentGwId",
                        color = Color.White.copy(alpha = 0.6f),
                        fontSize = 13.sp
                    )
                }
            } else {
                // أزرار التبديل بين (ملعب المنافس) و (كاشف الفروقات VS My Team)
                if (myPicks.isNotEmpty()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 8.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(FplDarkBg)
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        val pitchSelected = !showRivalComparison
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (pitchSelected) FplGreen else Color.Transparent)
                                .clickable { showRivalComparison = false }
                                .padding(vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Squad Pitch",
                                color = if (pitchSelected) FplPurple else Color.White,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 12.sp
                            )
                        }

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (showRivalComparison) FplCyan else Color.Transparent)
                                .clickable { showRivalComparison = true }
                                .padding(vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "VS My Team ",
                                color = if (showRivalComparison) FplPurple else Color.White,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 12.sp
                            )
                        }
                    }
                }

                if (showRivalComparison && myPicks.isNotEmpty()) {
                    RivalComparisonContent(
                        myPicks = myPicks,
                        rivalPicks = managerPicks,
                        allPlayers = players,
                        teamsMap = teamsMap,
                        onPlayerClick = onPlayerClick
                    )
                } else {
                    FootballPitchView(
                        squad = squadData,
                        teamsMap = teamsMap,
                        teamStatuses = teamStatuses,
                        viceCaptainId = viceCaptainId,
                        currentGwId = currentGwId,
                        activeChip = activeChip,
                        onPlayerClick = onPlayerClick
                    )

                    // قسم دكة البدلاء (Bench) أسفل الملعب مباشرة بنفس تصميم وألوان النافذة
                    RivalBenchSection(
                        managerPicks = managerPicks,
                        allPlayers = players,
                        teamsMap = teamsMap,
                        teamStatuses = teamStatuses,
                        activeChip = activeChip,
                        onPlayerClick = onPlayerClick
                    )
                }
            }
        }
    }
}

@Composable
private fun RivalBenchSection(
    managerPicks: List<PickDto>,
    allPlayers: List<PlayerDto>,
    teamsMap: Map<Int, TeamDto>,
    teamStatuses: Map<Int, MatchStatus>,
    activeChip: String?,
    onPlayerClick: (PlayerDto) -> Unit
) {
    val playersById = remember(allPlayers) { allPlayers.associateBy { it.id } }
    val benchList = remember(managerPicks, playersById) {
        managerPicks
            .filter { it.position > 11 }
            .sortedBy { it.position }
            .mapNotNull { pick ->
                val player = playersById[pick.element] ?: return@mapNotNull null
                Pair(pick, player)
            }
    }

    if (benchList.isEmpty()) return

    val totalBenchPoints = remember(benchList) {
        benchList.sumOf { (_, player) -> player.gwPoints }
    }
    val isBenchBoost = activeChip == "bboost"

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(FplDarkBg)
            .border(
                width = 1.dp,
                color = if (isBenchBoost) FplCyan.copy(alpha = 0.6f) else Color.White.copy(alpha = 0.08f),
                shape = RoundedCornerShape(14.dp)
            )
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = if (isBenchBoost) "Substitutes Bench (Bench Boost ⚡)" else "Substitutes Bench",
                color = if (isBenchBoost) FplCyan else Color.White.copy(alpha = 0.8f),
                fontSize = 12.sp,
                fontWeight = FontWeight.ExtraBold
            )
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(FplSurface)
                    .border(
                        1.dp,
                        if (totalBenchPoints >= 10) FplPink.copy(alpha = 0.5f) else FplGreen.copy(alpha = 0.4f),
                        RoundedCornerShape(8.dp)
                    )
                    .padding(horizontal = 8.dp, vertical = 3.dp)
            ) {
                Text(
                    text = "Bench Pts: $totalBenchPoints",
                    color = if (totalBenchPoints >= 10) FplPink else FplGreen,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }
        }

        HorizontalDivider(color = Color.White.copy(alpha = 0.08f))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            benchList.forEachIndexed { index, (_, player) ->
                val team = teamsMap[player.teamId]
                val status = teamStatuses[player.teamId] ?: MatchStatus.UPCOMING
                val subLabel = when (index) {
                    0 -> "GKP"
                    1 -> "1st Sub"
                    2 -> "2nd Sub"
                    else -> "3rd Sub"
                }

                val ptsBg = when {
                    player.gwPoints >= 10 -> FplCyan
                    player.gwPoints >= 6 -> FplGreen
                    status == MatchStatus.LIVE -> Color(0xFFFFB703)
                    else -> FplPurple
                }
                val ptsTextColor = when {
                    player.gwPoints >= 6 || status == MatchStatus.LIVE -> FplPurple
                    else -> Color.White
                }

                Column(
                    modifier = Modifier
                        .width(72.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(FplSurface.copy(alpha = 0.6f))
                        .clickable { onPlayerClick(player) }
                        .padding(vertical = 6.dp, horizontal = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = subLabel,
                        color = Color.White.copy(alpha = 0.55f),
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                    TeamKitIcon(
                        teamCode = player.teamCode.takeIf { it > 0 } ?: team?.code,
                        teamShort = team?.shortName ?: "FPL",
                        isGoalkeeper = player.position == 1,
                        modifier = Modifier.size(38.dp)
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = player.name,
                        color = Color.White,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(5.dp))
                            .background(ptsBg)
                            .padding(vertical = 2.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "${player.gwPoints} pts",
                            color = ptsTextColor,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RivalComparisonContent(
    myPicks: List<PickDto>,
    rivalPicks: List<PickDto>,
    allPlayers: List<PlayerDto>,
    teamsMap: Map<Int, TeamDto>,
    onPlayerClick: (PlayerDto) -> Unit
) {
    val playersById = remember(allPlayers) { allPlayers.associateBy { it.id } }
    val myPicksById = remember(myPicks) { myPicks.associateBy { it.element } }
    val rivalPicksById = remember(rivalPicks) { rivalPicks.associateBy { it.element } }

    val myIds = remember(myPicks) { myPicks.map { it.element }.toSet() }
    val rivalIds = remember(rivalPicks) { rivalPicks.map { it.element }.toSet() }

    val sharedIds = remember(myIds, rivalIds) { myIds.intersect(rivalIds) }
    val rivalDiffIds = remember(myIds, rivalIds) { rivalIds.subtract(myIds) }
    val myDiffIds = remember(myIds, rivalIds) { myIds.subtract(rivalIds) }

    val myCaptain = remember(myPicks, playersById) {
        myPicks.find { it.isCaptain }?.let { playersById[it.element] }
    }
    val rivalCaptain = remember(rivalPicks, playersById) {
        rivalPicks.find { it.isCaptain }?.let { playersById[it.element] }
    }

    val similarityPercent = remember(sharedIds) { ((sharedIds.size / 15.0) * 100).toInt() }

    val myDiffPoints = remember(myDiffIds, myPicksById, playersById) {
        myDiffIds.sumOf { id ->
            val pick = myPicksById[id]
            val p = playersById[id]
            if (pick != null && p != null && pick.position <= 11) {
                p.gwPoints * pick.multiplier.coerceAtLeast(1)
            } else 0
        }
    }

    val rivalDiffPoints = remember(rivalDiffIds, rivalPicksById, playersById) {
        rivalDiffIds.sumOf { id ->
            val pick = rivalPicksById[id]
            val p = playersById[id]
            if (pick != null && p != null && pick.position <= 11) {
                p.gwPoints * pick.multiplier.coerceAtLeast(1)
            } else 0
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 1. بطاقة نسبة التشابه ومواجهة الكابتن
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(FplDarkBg)
                .border(1.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(14.dp))
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Squad Similarity",
                    color = Color.White.copy(alpha = 0.7f),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "$similarityPercent% (${sharedIds.size}/15 Shared)",
                    color = FplGreen,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }

            LinearProgressIndicator(
                progress = { (similarityPercent / 100f).coerceIn(0f, 1f) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(CircleShape),
                color = FplGreen,
                trackColor = FplSurface
            )

            HorizontalDivider(color = Color.White.copy(alpha = 0.08f))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("My Captain", color = FplGreen, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    Text(
                        text = "${myCaptain?.name ?: "-"} (${(myCaptain?.gwPoints ?: 0) * 2} pts)",
                        color = Color.White,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Text(
                    text = if (myCaptain?.id == rivalCaptain?.id) "SAME (C)" else "VS (C)",
                    color = if (myCaptain?.id == rivalCaptain?.id) Color.White.copy(alpha = 0.5f) else FplPink,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.ExtraBold,
                    modifier = Modifier.padding(horizontal = 6.dp)
                )
                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.End
                ) {
                    Text("Rival Captain", color = FplCyan, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    Text(
                        text = "${rivalCaptain?.name ?: "-"} (${(rivalCaptain?.gwPoints ?: 0) * 2} pts)",
                        color = Color.White,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        // 2. جدول الفروقات جنباً إلى جنب (فروقاتي vs مخاطر المنافس)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            DifferentialColumn(
                title = "My Differentials (${myDiffIds.size})",
                subTitle = "XI Pts: $myDiffPoints",
                accentColor = FplGreen,
                playerIds = myDiffIds.toList(),
                picksById = myPicksById,
                playersById = playersById,
                teamsMap = teamsMap,
                onPlayerClick = onPlayerClick,
                modifier = Modifier.weight(1f)
            )

            DifferentialColumn(
                title = "Rival Threats (${rivalDiffIds.size})",
                subTitle = "XI Pts: $rivalDiffPoints",
                accentColor = FplPink,
                playerIds = rivalDiffIds.toList(),
                picksById = rivalPicksById,
                playersById = playersById,
                teamsMap = teamsMap,
                onPlayerClick = onPlayerClick,
                modifier = Modifier.weight(1f)
            )
        }

        // 3. قائمة اللاعبين المشتركين بين الفريقين
        if (sharedIds.isNotEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(FplDarkBg)
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Shared Players (${sharedIds.size})",
                    color = FplCyan,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.ExtraBold
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    sharedIds.mapNotNull { playersById[it] }
                        .sortedByDescending { it.gwPoints }
                        .forEach { p ->
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(FplSurface)
                                    .clickable { onPlayerClick(p) }
                                    .padding(horizontal = 8.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = p.name,
                                    color = Color.White,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "${p.gwPoints}pts",
                                    color = FplGreen,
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

@Composable
private fun DifferentialColumn(
    title: String,
    subTitle: String,
    accentColor: Color,
    playerIds: List<Int>,
    picksById: Map<Int, PickDto>,
    playersById: Map<Int, PlayerDto>,
    teamsMap: Map<Int, TeamDto>,
    onPlayerClick: (PlayerDto) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(FplDarkBg)
            .border(1.dp, accentColor.copy(alpha = 0.3f), RoundedCornerShape(14.dp))
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = title,
                color = accentColor,
                fontSize = 10.sp,
                fontWeight = FontWeight.ExtraBold
            )
            Text(
                text = subTitle,
                color = Color.White.copy(alpha = 0.7f),
                fontSize = 9.sp,
                fontWeight = FontWeight.Bold
            )
        }
        HorizontalDivider(color = Color.White.copy(alpha = 0.08f))

        playerIds.mapNotNull { playersById[it] }
            .sortedWith(
                compareBy<PlayerDto> { (picksById[it.id]?.position ?: 15) > 11 }
                    .thenByDescending { it.gwPoints }
            )
            .forEach { p ->
                val team = teamsMap[p.teamId]
                val pick = picksById[p.id]
                val isBench = (pick?.position ?: 12) > 11
                val isCap = pick?.isCaptain == true
                val effectivePts = if (isCap) p.gwPoints * 2 else p.gwPoints

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (isBench) FplSurface.copy(alpha = 0.35f) else FplSurface.copy(alpha = 0.75f))
                        .clickable { onPlayerClick(p) }
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = p.name,
                                color = if (isBench) Color.White.copy(alpha = 0.6f) else Color.White,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (isCap) {
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "(C)",
                                    color = FplGreen,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            } else if (isBench) {
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "BENCH",
                                    color = Color.White.copy(alpha = 0.45f),
                                    fontSize = 8.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                        Text(
                            text = "${team?.shortName ?: ""} • ${p.positionName}",
                            color = Color.White.copy(alpha = 0.55f),
                            fontSize = 9.sp
                        )
                    }
                    Text(
                        text = "$effectivePts pts",
                        color = if (isBench) Color.White.copy(alpha = 0.5f) else accentColor,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }
    }
}