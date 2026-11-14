package com.example.fawrikapl.features.hub

import android.content.Context
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ScrollState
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.SubcomposeAsyncImage
import com.example.fawrikapl.core.model.FixtureDto
import com.example.fawrikapl.core.model.ManagerDto
import com.example.fawrikapl.core.model.PlayerDto
import com.example.fawrikapl.core.model.TeamDto
import com.example.fawrikapl.core.network.RetrofitClient
import com.example.fawrikapl.features.leagues.LeaguesScreen
import com.example.fawrikapl.features.pricetracker.PriceTrackerScreen
import com.example.fawrikapl.ui.theme.FplCyan
import com.example.fawrikapl.ui.theme.FplDarkBg
import com.example.fawrikapl.ui.theme.FplGreen
import com.example.fawrikapl.ui.theme.FplPink
import com.example.fawrikapl.ui.theme.FplPurple
import com.example.fawrikapl.ui.theme.FplSurface
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

private data class MyThreatContext(
    val playerIds: Set<Int> = emptySet(),
    val overallRank: Int = 1_500_000
)

private data class FdrCellUi(
    val event: Int,
    val opponentShort: String,
    val isHome: Boolean,
    val difficulty: Int
)

private data class TeamFdrRowUi(
    val team: TeamDto,
    val fixturesByGw: Map<Int, List<FdrCellUi>>,
    val avgDifficulty: Double
)

@Composable
fun HubScreen(
    players: List<PlayerDto>,
    teamsMap: Map<Int, TeamDto>,
    upcomingFixtures: List<FixtureDto> = emptyList(),
    managerInfo: ManagerDto?,
    onGoToAccount: () -> Unit,
    onLeagueClick: (Int) -> Unit,
    onPlayerClick: (PlayerDto) -> Unit
) {
    var selectedSection by remember { mutableIntStateOf(0) }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(FplSurface)
                .border(1.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(16.dp))
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            HubSectionButton(
                title = "Prices",
                isSelected = selectedSection == 0,
                onClick = { selectedSection = 0 },
                modifier = Modifier.weight(1f)
            )
            HubSectionButton(
                title = "Leagues",
                isSelected = selectedSection == 1,
                onClick = { selectedSection = 1 },
                modifier = Modifier.weight(1f)
            )
            HubSectionButton(
                title = "Threats",
                isSelected = selectedSection == 2,
                onClick = { selectedSection = 2 },
                modifier = Modifier.weight(1f)
            )
            HubSectionButton(
                title = "FDR",
                isSelected = selectedSection == 3,
                onClick = { selectedSection = 3 },
                modifier = Modifier.weight(0.85f)
            )
        }

        Spacer(modifier = Modifier.height(4.dp))

        Box(modifier = Modifier.fillMaxSize()) {
            when (selectedSection) {
                0 -> PriceTrackerScreen(
                    players = players,
                    teamsMap = teamsMap,
                    onPlayerClick = onPlayerClick
                )
                1 -> LeaguesScreen(
                    managerInfo = managerInfo,
                    onGoToAccount = onGoToAccount,
                    onManagerClick = onLeagueClick
                )
                2 -> RankThreatsTabScreen(
                    players = players,
                    teamsMap = teamsMap,
                    managerInfo = managerInfo,
                    onGoToAccount = onGoToAccount,
                    onPlayerClick = onPlayerClick
                )
                3 -> FdrMatrixSection(
                    teamsMap = teamsMap,
                    upcomingFixtures = upcomingFixtures
                )
            }
        }
    }
}

@Composable
private fun HubSectionButton(
    title: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(if (isSelected) FplCyan else Color.Transparent)
            .clickable { onClick() }
            .padding(vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = title,
            color = if (isSelected) FplPurple else Color.White.copy(alpha = 0.7f),
            fontWeight = FontWeight.ExtraBold,
            fontSize = 12.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

// =====================================================================
// التبويب الرابع: جدول صعوبة جميع الجولات القادمة بلوجو الأندية
// =====================================================================
@Composable
private fun FdrMatrixSection(
    teamsMap: Map<Int, TeamDto>,
    upcomingFixtures: List<FixtureDto>
) {
    var sortByEasiest by remember { mutableStateOf(true) }
    // حالة تمرير أفقي موحدة للهيدر وكل صفوف الأندية معاً
    val horizontalScrollState = rememberScrollState()

    // جلب كل الجولات القادمة حتى نهاية الموسم (بدون .take(5))
    val allUpcomingGws = remember(upcomingFixtures) {
        upcomingFixtures
            .mapNotNull { it.event }
            .distinct()
            .sorted()
    }

    val teamSchedules = remember(teamsMap, upcomingFixtures, allUpcomingGws, sortByEasiest) {
        if (teamsMap.isEmpty() || allUpcomingGws.isEmpty()) emptyList()
        else {
            val gwSet = allUpcomingGws.toSet()
            val relevantFixtures = upcomingFixtures.filter { it.event in gwSet }
            val next5Set = allUpcomingGws.take(5).toSet()

            val rows = teamsMap.values.map { team ->
                val byGw = mutableMapOf<Int, MutableList<FdrCellUi>>()
                relevantFixtures.forEach { fix ->
                    val gw = fix.event ?: return@forEach
                    if (fix.teamH == team.id) {
                        val oppShort = teamsMap[fix.teamA]?.shortName ?: "OPP"
                        byGw.getOrPut(gw) { mutableListOf() }.add(
                            FdrCellUi(
                                event = gw,
                                opponentShort = oppShort,
                                isHome = true,
                                difficulty = fix.teamHDifficulty
                            )
                        )
                    } else if (fix.teamA == team.id) {
                        val oppShort = teamsMap[fix.teamH]?.shortName ?: "OPP"
                        byGw.getOrPut(gw) { mutableListOf() }.add(
                            FdrCellUi(
                                event = gw,
                                opponentShort = oppShort,
                                isHome = false,
                                difficulty = fix.teamADifficulty
                            )
                        )
                    }
                }

                // حساب المتوسط لأول 5 جولات قادمة ليكون الترتيب عملياً ومفيداً، أو لكل الجولات إن لم توجد
                val next5Diffs = byGw.filterKeys { it in next5Set }.values.flatten().map { it.difficulty }
                val allDiffs = byGw.values.flatten().map { it.difficulty }
                val avg = when {
                    next5Diffs.isNotEmpty() -> next5Diffs.average()
                    allDiffs.isNotEmpty() -> allDiffs.average()
                    else -> 3.5
                }

                TeamFdrRowUi(
                    team = team,
                    fixturesByGw = byGw,
                    avgDifficulty = avg
                )
            }

            if (sortByEasiest) {
                rows.sortedBy { it.avgDifficulty }
            } else {
                rows.sortedBy { it.team.name }
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 12.dp)
    ) {
        // بانر التحكم العلوي ودليل ألوان الصعوبة (1 إلى 5)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(FplSurface)
                .border(1.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(14.dp))
                .padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = "FDR (${allUpcomingGws.size} GWs):",
                    color = Color.White.copy(alpha = 0.7f),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )
                (1..5).forEach { diff ->
                    val bg = getFdrCellBg(diff)
                    val txt = getFdrCellText(diff)
                    Box(
                        modifier = Modifier
                            .size(20.dp)
                            .clip(RoundedCornerShape(5.dp))
                            .background(bg),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "$diff",
                            color = txt,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            }

            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(FplDarkBg)
                    .border(1.dp, FplGreen.copy(alpha = 0.45f), RoundedCornerShape(8.dp))
                    .clickable { sortByEasiest = !sortByEasiest }
                    .padding(horizontal = 10.dp, vertical = 5.dp)
            ) {
                Text(
                    text = if (sortByEasiest) "Sort: Easiest First ⚡" else "Sort: A-Z 🔤",
                    color = FplGreen,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // صف عناوين الأعمدة (CLUB ثابت على اليسار + كل الجولات القادمة قابلة للتمرير أفقياً)
        if (allUpcomingGws.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(FplDarkBg)
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "CLUB",
                    color = FplCyan,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.ExtraBold,
                    modifier = Modifier.width(105.dp)
                )

                Row(
                    modifier = Modifier
                        .weight(1f)
                        .horizontalScroll(horizontalScrollState),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    allUpcomingGws.forEach { gw ->
                        Text(
                            text = "GW$gw",
                            color = Color.White.copy(alpha = 0.85f),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.ExtraBold,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.width(56.dp)
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        if (teamSchedules.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(
                    text = "No upcoming fixtures available.",
                    color = Color.White.copy(alpha = 0.6f),
                    fontSize = 14.sp
                )
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(bottom = 110.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                items(teamSchedules, key = { it.team.id }) { row ->
                    FdrTeamScheduleRow(
                        row = row,
                        allUpcomingGws = allUpcomingGws,
                        scrollState = horizontalScrollState
                    )
                }
            }
        }
    }
}

@Composable
private fun FdrTeamScheduleRow(
    row: TeamFdrRowUi,
    allUpcomingGws: List<Int>,
    scrollState: ScrollState
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(FplSurface)
            .border(1.dp, Color.White.copy(alpha = 0.06f), RoundedCornerShape(12.dp))
            .padding(horizontal = 8.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // عمود النادي الثابت: لوجو النادي الرسمي + الاختصار + متوسط الصعوبة
        Row(
            modifier = Modifier.width(105.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ClubLogoImage(
                teamCode = row.team.code,
                teamShortName = row.team.shortName,
                modifier = Modifier.size(32.dp)
            )
            Spacer(modifier = Modifier.width(7.dp))
            Column {
                Text(
                    text = row.team.shortName,
                    color = Color.White,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1
                )
                Text(
                    text = "Avg ${String.format("%.1f", row.avgDifficulty)}",
                    color = when {
                        row.avgDifficulty <= 2.6 -> FplGreen
                        row.avgDifficulty >= 3.6 -> FplPink
                        else -> Color.White.copy(alpha = 0.55f)
                    },
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        // خلايا كل الجولات القادمة متزامنة في التمرير الأفقي
        Row(
            modifier = Modifier
                .weight(1f)
                .horizontalScroll(scrollState),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            allUpcomingGws.forEach { gw ->
                val cellList = row.fixturesByGw[gw].orEmpty()
                Box(
                    modifier = Modifier.width(56.dp),
                    contentAlignment = Alignment.Center
                ) {
                    if (cellList.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(38.dp)
                                .clip(RoundedCornerShape(7.dp))
                                .background(FplDarkBg.copy(alpha = 0.65f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "BGW",
                                color = Color.White.copy(alpha = 0.35f),
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    } else {
                        val firstFix = cellList.first()
                        val bg = getFdrCellBg(firstFix.difficulty)
                        val txt = getFdrCellText(firstFix.difficulty)

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(38.dp)
                                .clip(RoundedCornerShape(7.dp))
                                .background(bg)
                                .padding(vertical = 2.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Text(
                                text = firstFix.opponentShort,
                                color = txt,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1
                            )
                            Text(
                                text = if (cellList.size > 1) "DGW (${cellList.size})"
                                else if (firstFix.isHome) "(H)" else "(A)",
                                color = txt.copy(alpha = 0.85f),
                                fontSize = 8.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ClubLogoImage(
    teamCode: Int,
    teamShortName: String,
    modifier: Modifier = Modifier
) {
    val badgeUrl = "https://resources.premierleague.com/premierleague/badges/70/t$teamCode.png"

    Box(
        modifier = modifier
            .clip(CircleShape)
            .background(FplDarkBg)
            .border(1.dp, Color.White.copy(alpha = 0.12f), CircleShape)
            .padding(4.dp),
        contentAlignment = Alignment.Center
    ) {
        if (teamCode > 0) {
            SubcomposeAsyncImage(
                model = badgeUrl,
                contentDescription = teamShortName,
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxSize(),
                error = {
                    FallbackClubShield(teamShortName = teamShortName)
                }
            )
        } else {
            FallbackClubShield(teamShortName = teamShortName)
        }
    }
}

@Composable
private fun FallbackClubShield(teamShortName: String) {
    val (primary, secondary) = remember(teamShortName) {
        when (teamShortName.uppercase()) {
            "ARS" -> Color(0xFFEF0107) to Color.White
            "AVL" -> Color(0xFF670E36) to Color(0xFF95BFE5)
            "CHE" -> Color(0xFF034694) to Color.White
            "LIV" -> Color(0xFFC8102E) to Color(0xFFF6EB61)
            "MCI" -> Color(0xFF6CABDD) to Color.White
            "MUN" -> Color(0xFFDA291C) to Color(0xFFFBE122)
            "NEW" -> Color(0xFF241F20) to Color.White
            "TOT" -> Color(0xFF132257) to Color.White
            else -> FplPurple to FplCyan
        }
    }
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val path = Path().apply {
                moveTo(w * 0.5f, 0f)
                lineTo(w, h * 0.22f)
                lineTo(w * 0.85f, h * 0.75f)
                lineTo(w * 0.5f, h)
                lineTo(w * 0.15f, h * 0.75f)
                lineTo(0f, h * 0.22f)
                close()
            }
            drawPath(path, color = primary)
            drawPath(path, color = secondary, style = Stroke(width = 2.5f))
        }
        Text(
            text = teamShortName.take(3),
            color = Color.White,
            fontSize = 7.sp,
            fontWeight = FontWeight.ExtraBold
        )
    }
}

private fun getFdrCellBg(difficulty: Int): Color = when (difficulty) {
    1 -> Color(0xFF375523)
    2 -> Color(0xFF01FC7A)
    3 -> Color(0xFFE7E7E7)
    4 -> Color(0xFFFF1751)
    5 -> Color(0xFF80072D)
    else -> Color.Gray
}

private fun getFdrCellText(difficulty: Int): Color =
    if (difficulty == 2 || difficulty == 3) Color.Black else Color.White

// =====================================================================
// التبويب الثالث: رادار تهديدات الترتيب (Rank Threats)
// =====================================================================
@Composable
private fun RankThreatsTabScreen(
    players: List<PlayerDto>,
    teamsMap: Map<Int, TeamDto>,
    managerInfo: ManagerDto?,
    onGoToAccount: () -> Unit,
    onPlayerClick: (PlayerDto) -> Unit
) {
    val context = LocalContext.current
    var isLoading by remember { mutableStateOf(true) }
    var myPlayerIds by remember { mutableStateOf<Set<Int>>(emptySet()) }
    var myOverallRank by remember { mutableIntStateOf(1_500_000) }
    var filterMode by remember { mutableIntStateOf(0) }

    val effectiveManagerId = remember(managerInfo) {
        managerInfo?.id?.takeIf { it > 0 } ?: getSafeSavedId(context)
    }

    LaunchedEffect(effectiveManagerId) {
        if (effectiveManagerId == null || effectiveManagerId <= 0) {
            isLoading = false
            return@LaunchedEffect
        }
        isLoading = true
        val threatCtx = fetchMyThreatContext(effectiveManagerId)
        myPlayerIds = threatCtx.playerIds
        myOverallRank = threatCtx.overallRank
        isLoading = false
    }

    val threatPlayers = remember(players, myPlayerIds, filterMode) {
        players
            .filter { it.id !in myPlayerIds }
            .filter { player ->
                val own = player.ownership.toDoubleOrNull() ?: 0.0
                if (filterMode == 1) own >= 10.0 && player.gwPoints >= 5
                else own >= 12.0
            }
            .sortedWith(
                if (filterMode == 1) {
                    compareByDescending<PlayerDto> { it.gwPoints }
                        .thenByDescending { it.ownership.toDoubleOrNull() ?: 0.0 }
                } else {
                    compareByDescending<PlayerDto> { it.ownership.toDoubleOrNull() ?: 0.0 }
                        .thenByDescending { it.gwPoints }
                }
            )
            .take(30)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(FplSurface)
                .border(1.dp, FplPink.copy(alpha = 0.35f), RoundedCornerShape(16.dp))
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "⚠️ Rank Threat Radar",
                        color = FplPink,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 16.sp
                    )
                    Text(
                        text = if (myPlayerIds.isNotEmpty())
                            "Players NOT in your squad & how many places they dropped you"
                        else
                            "Most owned FPL players capable of dropping your rank",
                        color = Color.White.copy(alpha = 0.65f),
                        fontSize = 11.sp
                    )
                }

                if (effectiveManagerId == null) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(FplGreen)
                            .clickable { onGoToAccount() }
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = "Link ID",
                            color = FplPurple,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 11.sp
                        )
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(FplDarkBg)
                    .padding(3.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (filterMode == 0) FplPink else Color.Transparent)
                        .clickable { filterMode = 0 }
                        .padding(vertical = 6.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Highest Ownership",
                        color = Color.White,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 11.sp
                    )
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (filterMode == 1) FplGreen else Color.Transparent)
                        .clickable { filterMode = 1 }
                        .padding(vertical = 6.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Scoring Big This GW 🔥",
                        color = if (filterMode == 1) FplPurple else Color.White,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 11.sp
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        if (isLoading) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = FplCyan)
            }
        } else if (threatPlayers.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(
                    text = "No active rank threats found for this filter.",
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
                itemsIndexed(threatPlayers, key = { _, p -> p.id }) { index, player ->
                    RankThreatPlayerCard(
                        rankIndex = index + 1,
                        player = player,
                        team = teamsMap[player.teamId],
                        userOverallRank = myOverallRank,
                        onClick = { onPlayerClick(player) }
                    )
                }
            }
        }
    }
}

@Composable
private fun RankThreatPlayerCard(
    rankIndex: Int,
    player: PlayerDto,
    team: TeamDto?,
    userOverallRank: Int,
    onClick: () -> Unit
) {
    val ownershipVal = player.ownership.toDoubleOrNull() ?: 0.0
    val isSevereThreat = ownershipVal >= 35.0 || (ownershipVal >= 20.0 && player.gwPoints >= 6)
    val accentColor = when {
        ownershipVal >= 40.0 -> FplPink
        ownershipVal >= 25.0 -> Color(0xFFFF9800)
        else -> FplCyan
    }

    val threatLabel = when {
        ownershipVal >= 40.0 -> "EXTREME"
        ownershipVal >= 25.0 -> "HIGH"
        else -> "MEDIUM"
    }

    val rankPainPoints = ((player.gwPoints * ownershipVal) / 100.0)

    val placesPerEffectivePoint = remember(userOverallRank) {
        when {
            userOverallRank <= 50_000 -> 3_800
            userOverallRank <= 250_000 -> 14_500
            userOverallRank <= 1_000_000 -> 42_000
            else -> 75_000
        }
    }
    val estimatedPlacesLost = (rankPainPoints * placesPerEffectivePoint).toInt()

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .border(
                width = 1.dp,
                color = if (isSevereThreat) FplPink.copy(alpha = 0.5f) else Color.White.copy(alpha = 0.07f),
                shape = RoundedCornerShape(16.dp)
            ),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = FplSurface)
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
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .clip(CircleShape)
                        .background(FplDarkBg),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "#$rankIndex",
                        color = accentColor,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }

                Spacer(modifier = Modifier.width(10.dp))

                ClubShirtImage(
                    teamCode = player.teamCode.takeIf { it > 0 } ?: (team?.code ?: 0),
                    isGoalkeeper = player.position == 1,
                    teamShortName = team?.shortName ?: "FPL",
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
                                .background(accentColor.copy(alpha = 0.18f))
                                .padding(horizontal = 5.dp, vertical = 1.dp)
                        ) {
                            Text(
                                text = threatLabel,
                                color = accentColor,
                                fontSize = 8.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(2.dp))

                    Text(
                        text = "${team?.shortName ?: ""} • ${player.positionName} • £${player.price}m • Form ${player.form}",
                        color = Color.White.copy(alpha = 0.65f),
                        fontSize = 11.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        LinearProgressIndicator(
                            progress = { (ownershipVal.toFloat() / 70f).coerceIn(0.05f, 1f) },
                            modifier = Modifier
                                .weight(1f)
                                .height(5.dp)
                                .clip(CircleShape),
                            color = accentColor,
                            trackColor = FplDarkBg
                        )
                        Text(
                            text = "${player.ownership}% Owned",
                            color = accentColor,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.width(10.dp))

            Column(
                horizontalAlignment = Alignment.End,
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .background(FplDarkBg)
                    .border(
                        1.dp,
                        if (player.gwPoints >= 6) FplPink.copy(alpha = 0.5f) else Color.White.copy(alpha = 0.08f),
                        RoundedCornerShape(12.dp)
                    )
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = "${player.gwPoints} PTS",
                    color = if (player.gwPoints >= 6) FplPink else FplGreen,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 14.sp
                )
                Text(
                    text = "Loss: -${String.format("%.1f", rankPainPoints)} pts",
                    color = Color.White.copy(alpha = 0.7f),
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold
                )
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(5.dp))
                        .background(
                            if (estimatedPlacesLost > 0) FplPink.copy(alpha = 0.16f)
                            else Color.White.copy(alpha = 0.06f)
                        )
                        .padding(horizontal = 5.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = if (estimatedPlacesLost > 0)
                            "▼ -${formatRankPlaces(estimatedPlacesLost)} ranks"
                        else
                            "0 ranks",
                        color = if (estimatedPlacesLost > 0) FplPink else Color.White.copy(alpha = 0.5f),
                        fontSize = 9.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }
        }
    }
}

@Composable
private fun ClubShirtImage(
    teamCode: Int,
    isGoalkeeper: Boolean,
    teamShortName: String,
    modifier: Modifier = Modifier
) {
    val shirtSuffix = if (isGoalkeeper) "_1-66" else "-66"
    val shirtUrl = "https://fantasy.premierleague.com/dist/img/shirts/standard/shirt_${teamCode}${shirtSuffix}.png"

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(FplDarkBg)
            .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(12.dp))
            .padding(4.dp),
        contentAlignment = Alignment.Center
    ) {
        if (teamCode > 0) {
            SubcomposeAsyncImage(
                model = shirtUrl,
                contentDescription = "$teamShortName Shirt",
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxSize(),
                error = {
                    FallbackClubShirt(teamShortName = teamShortName)
                }
            )
        } else {
            FallbackClubShirt(teamShortName = teamShortName)
        }
    }
}

@Composable
private fun FallbackClubShirt(teamShortName: String) {
    val (primary, secondary) = remember(teamShortName) {
        when (teamShortName.uppercase()) {
            "ARS" -> Color(0xFFEF0107) to Color.White
            "AVL" -> Color(0xFF670E36) to Color(0xFF95BFE5)
            "CHE" -> Color(0xFF034694) to Color.White
            "LIV" -> Color(0xFFC8102E) to Color(0xFFF6EB61)
            "MCI" -> Color(0xFF6CABDD) to Color.White
            "MUN" -> Color(0xFFDA291C) to Color(0xFFFBE122)
            "NEW" -> Color(0xFF241F20) to Color.White
            "TOT" -> Color(0xFF132257) to Color.White
            else -> FplPurple to FplCyan
        }
    }
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val shirtPath = Path().apply {
                moveTo(w * 0.28f, h * 0.08f)
                lineTo(w * 0.72f, h * 0.08f)
                lineTo(w * 0.96f, h * 0.34f)
                lineTo(w * 0.78f, h * 0.48f)
                lineTo(w * 0.72f, h * 0.36f)
                lineTo(w * 0.72f, h * 0.92f)
                lineTo(w * 0.28f, h * 0.92f)
                lineTo(w * 0.28f, h * 0.36f)
                lineTo(w * 0.22f, h * 0.48f)
                lineTo(w * 0.04f, h * 0.34f)
                close()
            }
            drawPath(shirtPath, color = primary)
            drawPath(shirtPath, color = secondary, style = Stroke(width = 2.5f))
        }
        Text(
            text = teamShortName.take(3),
            color = Color.White,
            fontSize = 7.sp,
            fontWeight = FontWeight.ExtraBold
        )
    }
}

private fun formatRankPlaces(places: Int): String {
    return when {
        places >= 1_000_000 -> String.format("%.2fM", places / 1_000_000.0)
        places >= 1_000 -> String.format("%.1fK", places / 1_000.0)
        else -> places.toString()
    }
}

private fun getSafeSavedId(context: Context): Int? {
    val prefNames = listOf("fpl_prefs", "fawrika_prefs", "${context.packageName}_preferences")
    val keys = listOf("saved_manager_id", "manager_id", "account_code", "entry_id", "last_manager_id")
    for (prefName in prefNames) {
        try {
            val prefs = context.getSharedPreferences(prefName, Context.MODE_PRIVATE)
            val all = prefs.all
            for (k in keys) {
                when (val v = all[k]) {
                    is Int -> if (v > 0) return v
                    is Long -> if (v > 0L) return v.toInt()
                    is String -> v.trim().toIntOrNull()?.let { if (it > 0) return it }
                }
            }
        } catch (_: Exception) {}
    }
    return null
}

private suspend fun fetchMyThreatContext(managerId: Int): MyThreatContext = withContext(Dispatchers.IO) {
    try {
        val entryUrl = URL("https://fantasy.premierleague.com/api/entry/$managerId/")
        val conn = (entryUrl.openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 6_000
            readTimeout = 6_000
            setRequestProperty("User-Agent", "Mozilla/5.0")
        }
        val entryJson = JSONObject(conn.inputStream.bufferedReader().use { it.readText() })
        val currentEvent = entryJson.optInt("current_event", 1).coerceAtLeast(1)
        val overallRank = entryJson.optInt("summary_overall_rank", 1_500_000).takeIf { it > 0 } ?: 1_500_000

        val picksResponse = RetrofitClient.api.getManagerPicks(managerId, currentEvent)
        val ids = picksResponse.picks?.map { it.element }?.toSet() ?: emptySet()
        MyThreatContext(playerIds = ids, overallRank = overallRank)
    } catch (e: Exception) {
        e.printStackTrace()
        MyThreatContext()
    }
}