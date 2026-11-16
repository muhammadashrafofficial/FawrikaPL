package com.example.fawrikapl.features.hub.fdr

import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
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
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.fawrikapl.core.model.TeamDto
import com.example.fawrikapl.ui.theme.FplCyan
import com.example.fawrikapl.ui.theme.FplDarkBg
import com.example.fawrikapl.ui.theme.FplGreen
import com.example.fawrikapl.ui.theme.FplSurface
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import java.net.HttpURLConnection
import java.net.URL

data class FdrCellItem(
    val event: Int,
    val opponentShort: String,
    val opponentId: Int,
    val isHome: Boolean,
    val difficulty: Int
)

data class TeamFdrSchedule(
    val team: TeamDto,
    val cellsByGw: Map<Int, List<FdrCellItem>>,
    val averageDifficulty: Double
)

@Composable
fun FdrMatrixTab(
    currentGwId: Int,
    teamsMap: Map<Int, TeamDto>
) {
    val startGw = (currentGwId + 1).coerceAtMost(38)
    val gwRange = remember(startGw) {
        (startGw..(startGw + 4).coerceAtMost(38)).toList()
    }

    var isLoading by remember { mutableStateOf(true) }
    var sortByEasiest by remember { mutableStateOf(true) }
    var rawSchedules by remember { mutableStateOf<List<TeamFdrSchedule>>(emptyList()) }

    LaunchedEffect(startGw, teamsMap) {
        if (teamsMap.isEmpty()) return@LaunchedEffect
        isLoading = true
        rawSchedules = fetchFdrSchedules(teamsMap, gwRange)
        isLoading = false
    }

    val displayedSchedules = remember(rawSchedules, sortByEasiest) {
        if (sortByEasiest) {
            rawSchedules.sortedBy { it.averageDifficulty }
        } else {
            rawSchedules.sortedBy { it.team.name }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 12.dp, vertical = 6.dp)
    ) {
        // شريط التحكم العلوي + دليل الألوان (Legend)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(FplSurface)
                .padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            // دليل ألوان الصعوبة (1 إلى 5)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = "FDR:",
                    color = Color.White.copy(alpha = 0.7f),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )
                (1..5).forEach { diff ->
                    Box(
                        modifier = Modifier
                            .size(20.dp)
                            .clip(RoundedCornerShape(5.dp))
                            .background(getFdrBgColor(diff)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "$diff",
                            color = getFdrTextColor(diff),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            }

            // زر الترتيب (الأسهل أولاً أو أبجدياً)
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(FplDarkBg)
                    .border(1.dp, FplGreen.copy(alpha = 0.4f), RoundedCornerShape(8.dp))
                    .clickable { sortByEasiest = !sortByEasiest }
                    .padding(horizontal = 10.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically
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

        // هيدر أعمدة الجولات الـ 5 القادمة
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
            gwRange.forEach { gw ->
                Text(
                    text = "GW$gw",
                    color = Color.White.copy(alpha = 0.8f),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.ExtraBold,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        if (isLoading) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = FplGreen)
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(bottom = 110.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                items(displayedSchedules, key = { it.team.id }) { rowData ->
                    FdrTeamRow(rowData = rowData, gwRange = gwRange)
                }
            }
        }
    }
}

@Composable
private fun FdrTeamRow(
    rowData: TeamFdrSchedule,
    gwRange: List<Int>
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(FplSurface)
            .border(1.dp, Color.White.copy(alpha = 0.05f), RoundedCornerShape(12.dp))
            .padding(horizontal = 8.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // لوجو النادي + الاختصار + متوسط الصعوبة
        Row(
            modifier = Modifier.width(105.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ClubCrestBadge(
                teamShortName = rowData.team.shortName,
                modifier = Modifier.size(28.dp)
            )
            Spacer(modifier = Modifier.width(7.dp))
            Column {
                Text(
                    text = rowData.team.shortName,
                    color = Color.White,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1
                )
                Text(
                    text = "Avg: ${String.format("%.1f", rowData.averageDifficulty)}",
                    color = Color.White.copy(alpha = 0.55f),
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        // خلايا الجولات الـ 5 القادمة
        gwRange.forEach { gw ->
            val fixturesInGw = rowData.cellsByGw[gw].orEmpty()
            Box(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 2.dp),
                contentAlignment = Alignment.Center
            ) {
                if (fixturesInGw.isEmpty()) {
                    // Blank Gameweek
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(38.dp)
                            .clip(RoundedCornerShape(7.dp))
                            .background(FplDarkBg.copy(alpha = 0.6f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "-",
                            color = Color.White.copy(alpha = 0.3f),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                } else {
                    val primaryFix = fixturesInGw.first()
                    val bgColor = getFdrBgColor(primaryFix.difficulty)
                    val txtColor = getFdrTextColor(primaryFix.difficulty)

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(38.dp)
                            .clip(RoundedCornerShape(7.dp))
                            .background(bgColor)
                            .padding(vertical = 2.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = primaryFix.opponentShort,
                            color = txtColor,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1,
                            overflow = TextOverflow.Clip
                        )
                        Text(
                            text = if (fixturesInGw.size > 1) "DGW (${fixturesInGw.size})"
                            else if (primaryFix.isHome) "(H)" else "(A)",
                            color = txtColor.copy(alpha = 0.85f),
                            fontSize = 8.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

// رسم درع/لوجو النادي بألوانه المميزة بشكل عصري وآمن لمتجر Google Play
@Composable
fun ClubCrestBadge(
    teamShortName: String,
    modifier: Modifier = Modifier
) {
    val (primary, secondary) = remember(teamShortName) { getClubColors(teamShortName) }

    Box(
        modifier = modifier,
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val shieldPath = Path().apply {
                moveTo(w * 0.5f, 0f)
                lineTo(w, h * 0.2f)
                lineTo(w * 0.88f, h * 0.72f)
                lineTo(w * 0.5f, h)
                lineTo(w * 0.12f, h * 0.72f)
                lineTo(0f, h * 0.2f)
                close()
            }
            drawPath(path = shieldPath, color = primary)
            drawPath(
                path = shieldPath,
                color = secondary,
                style = Stroke(width = 3f)
            )
        }
        Text(
            text = teamShortName.take(3),
            color = Color.White,
            fontSize = 7.sp,
            fontWeight = FontWeight.ExtraBold
        )
    }
}

private fun getFdrBgColor(difficulty: Int): Color = when (difficulty) {
    1 -> Color(0xFF00FF87) // أخضر فاتح جداً
    2 -> Color(0xFF01FC7A) // أخضر سهل
    3 -> Color(0xFFE7E7E7) // رمادي متوسط
    4 -> Color(0xFFFF1751) // أحمر صعب
    5 -> Color(0xFF80072D) // عنابي شديد الصعوبة
    else -> Color(0xFFE7E7E7)
}

private fun getFdrTextColor(difficulty: Int): Color = when (difficulty) {
    1, 2, 3 -> Color(0xFF1A0028)
    else -> Color.White
}

private fun getClubColors(shortName: String): Pair<Color, Color> = when (shortName.uppercase()) {
    "ARS" -> Color(0xFFEF0107) to Color(0xFFFFFFFF)
    "AVL" -> Color(0xFF670E36) to Color(0xFF95BFE5)
    "BOU" -> Color(0xFFB50E12) to Color(0xFF000000)
    "BRE" -> Color(0xFFE30613) to Color(0xFFFFFFFF)
    "BHA" -> Color(0xFF0057B8) to Color(0xFFFFCD00)
    "CHE" -> Color(0xFF034694) to Color(0xFFD1D3D4)
    "CRY" -> Color(0xFF1B458F) to Color(0xFFC4122E)
    "EVE" -> Color(0xFF003399) to Color(0xFFFFFFFF)
    "FUL" -> Color(0xFF222222) to Color(0xFFFFFFFF)
    "IPS", "LEI" -> Color(0xFF003090) to Color(0xFFFDBE11)
    "LIV" -> Color(0xFFC8102E) to Color(0xFFF6EB61)
    "MCI" -> Color(0xFF6CABDD) to Color(0xFFFFFFFF)
    "MUN" -> Color(0xFFDA291C) to Color(0xFFFBE122)
    "NEW" -> Color(0xFF241F20) to Color(0xFFFFFFFF)
    "NFO" -> Color(0xFFDD0000) to Color(0xFFFFFFFF)
    "SOU", "SUN" -> Color(0xFFD71920) to Color(0xFFFFFFFF)
    "TOT" -> Color(0xFF132257) to Color(0xFFFFFFFF)
    "WHU" -> Color(0xFF7A263A) to Color(0xFF1BB1E7)
    "WOL" -> Color(0xFFFDB913) to Color(0xFF231F20)
    else -> Color(0xFF37003C) to Color(0xFF00FF87)
}

private suspend fun fetchFdrSchedules(
    teamsMap: Map<Int, TeamDto>,
    gwRange: List<Int>
): List<TeamFdrSchedule> = withContext(Dispatchers.IO) {
    try {
        val url = URL("https://fantasy.premierleague.com/api/fixtures/")
        val conn = (url.openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 8_000
            readTimeout = 8_000
            setRequestProperty("User-Agent", "Mozilla/5.0")
        }
        val jsonText = conn.inputStream.bufferedReader().use { it.readText() }
        val arr = JSONArray(jsonText)

        val gwSet = gwRange.toSet()
        val mapByTeam = mutableMapOf<Int, MutableMap<Int, MutableList<FdrCellItem>>>()

        teamsMap.keys.forEach { teamId ->
            mapByTeam[teamId] = mutableMapOf()
        }

        for (i in 0 until arr.length()) {
            val obj = arr.getJSONObject(i)
            val event = obj.optInt("event", 0)
            if (event !in gwSet) continue

            val teamH = obj.optInt("team_h", 0)
            val teamA = obj.optInt("team_a", 0)
            val diffH = obj.optInt("team_h_difficulty", 3)
            val diffA = obj.optInt("team_a_difficulty", 3)

            val homeTeamDto = teamsMap[teamH]
            val awayTeamDto = teamsMap[teamA]

            if (homeTeamDto != null && awayTeamDto != null) {
                mapByTeam.getOrPut(teamH) { mutableMapOf() }
                    .getOrPut(event) { mutableListOf() }
                    .add(
                        FdrCellItem(
                            event = event,
                            opponentShort = awayTeamDto.shortName,
                            opponentId = teamA,
                            isHome = true,
                            difficulty = diffH
                        )
                    )

                mapByTeam.getOrPut(teamA) { mutableMapOf() }
                    .getOrPut(event) { mutableListOf() }
                    .add(
                        FdrCellItem(
                            event = event,
                            opponentShort = homeTeamDto.shortName,
                            opponentId = teamH,
                            isHome = false,
                            difficulty = diffA
                        )
                    )
            }
        }

        teamsMap.values.map { team ->
            val teamGwMap = mapByTeam[team.id].orEmpty()
            val allDiffs = teamGwMap.values.flatten().map { it.difficulty }
            val avg = if (allDiffs.isNotEmpty()) allDiffs.average() else 3.0
            TeamFdrSchedule(
                team = team,
                cellsByGw = teamGwMap,
                averageDifficulty = avg
            )
        }
    } catch (e: Exception) {
        e.printStackTrace()
        emptyList()
    }
}