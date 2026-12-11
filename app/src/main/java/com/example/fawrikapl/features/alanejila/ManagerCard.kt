// ==========================================
//      features/alanejila/ManagerCard.kt
// ==========================================
// كارت مدرب الجولة (Assistant Manager) — الخانة الخامسة في صف الدكة.
// الاسم مربوط بالنادي مش بالـ id، فلو نادي غير مدربه تعدّل سطر واحد في MANAGER_BY_CLUB.

package com.example.fawrikapl.features.alanejila

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.fawrikapl.core.designsystem.TeamKitIcon
import com.example.fawrikapl.core.model.FixtureDto
import com.example.fawrikapl.core.model.TeamDto
import com.example.fawrikapl.core.model.isFinished
import com.example.fawrikapl.ui.theme.FplCyan
import com.example.fawrikapl.ui.theme.FplGradientTop
import com.example.fawrikapl.ui.theme.FplGreen
import com.example.fawrikapl.ui.theme.FplOrange
import com.example.fawrikapl.ui.theme.FplPurple
import com.example.fawrikapl.ui.theme.FplSurface
import com.example.fawrikapl.ui.theme.FplText

// مدرب واحد = نادي + اسم
data class FplManager(
    val teamId: Int,
    val clubShort: String,
    val name: String
)

// أسماء المدربين مربوطة بالـ shortName بتاع النادي.
// عدّل الاسم هنا بس لما نادي يغيّر مدربه، وباقي الكود ما بيتلمسش.
val MANAGER_BY_CLUB: Map<String, String> = mapOf(
    "ARS" to "Arteta",
    "AVL" to "Emery",
    "BOU" to "Rose",
    "BRE" to "Andrews",
    "BHA" to "Hürzeler",
    "CHE" to "Alonso",
    "CRY" to "Frank",
    "EVE" to "Moyes",
    "FUL" to "Arbeloa",
    "LIV" to "Iraola",
    "MCI" to "Maresca",
    "MUN" to "Pochettino",
    "NEW" to "Jaissle",
    "NFO" to "Glasner",
    "SUN" to "Le Bris",
    "TOT" to "De Zerbi",
    "LEE" to "Farke",
    "HUL" to "Jakirović",
    "COV" to "Lampard",
    "IPS" to "O'Neil"


)

// بيبني قايمة الـ 20 مدرب من الفرق اللي في الموسم الحالي (مش من قايمة ثابتة)
fun buildManagerList(teams: Map<Int, TeamDto>): List<FplManager> =
    teams.entries
        .sortedBy { it.value.shortName }
        .map { (id, team) ->
            FplManager(
                teamId = id,
                clubShort = team.shortName,
                name = MANAGER_BY_CLUB[team.shortName.uppercase()] ?: "—"
            )
        }

fun managerOf(teams: Map<Int, TeamDto>, teamId: Int?): FplManager? {
    if (teamId == null) return null
    val team = teams[teamId] ?: return null
    return FplManager(
        teamId = teamId,
        clubShort = team.shortName,
        name = MANAGER_BY_CLUB[team.shortName.uppercase()] ?: "—"
    )
}

// ===== نقاط مدرب الجولة (زي شيب Assistant Manager) =====
const val MGR_WIN = 6
const val MGR_DRAW = 3
const val MGR_GOAL = 1
const val MGR_CLEAN_SHEET = 2
const val MGR_BONUS_WIN = 10
const val MGR_BONUS_DRAW = 5
const val MGR_BONUS_GAP = 5

// نتيجة مباراة واحدة من ناحية مدربك
data class ManagerMatch(
    val goalsFor: Int,
    val goalsAgainst: Int,
    val ownRank: Int,
    val opponentRank: Int
)

fun managerMatchPoints(m: ManagerMatch): Int {
    val won = m.goalsFor > m.goalsAgainst
    val drew = m.goalsFor == m.goalsAgainst

    var pts = m.goalsFor * MGR_GOAL
    if (m.goalsAgainst == 0) pts += MGR_CLEAN_SHEET
    pts += when {
        won -> MGR_WIN
        drew -> MGR_DRAW
        else -> 0
    }

    // بونص الجدول: الخصم أعلى منك بـ 5 مراكز أو أكتر (رقم المركز أقل)
    val gap = m.ownRank - m.opponentRank
    if (gap >= MGR_BONUS_GAP) {
        pts += if (won) MGR_BONUS_WIN else if (drew) MGR_BONUS_DRAW else 0
    }
    return pts
}

fun managerGwPoints(matches: List<ManagerMatch>): Int = matches.sumOf { managerMatchPoints(it) }

// نقاط مدرب نادي معيّن في جولة معيّنة من الفيكستشرز
// بيرجع null لو مفيش ماتش خلصت لسه، أو ترتيب الجدول مش متاح
fun managerPointsForGw(
    fixtures: List<FixtureDto>,
    eventId: Int,
    teamId: Int,
    teamRanks: Map<Int, Int>
): Int? {
    val ownRank = teamRanks[teamId]
    val played = fixtures.filter {
        it.event == eventId &&
                (it.teamH == teamId || it.teamA == teamId) &&
                it.isFinished &&
                it.teamHScore != null &&
                it.teamAScore != null
    }
    if (played.isEmpty() || ownRank == null) return null

    return managerGwPoints(
        played.map { f ->
            val home = f.teamH == teamId
            val gf = (if (home) f.teamHScore else f.teamAScore) ?: 0
            val ga = (if (home) f.teamAScore else f.teamHScore) ?: 0
            ManagerMatch(
                goalsFor = gf,
                goalsAgainst = ga,
                ownRank = ownRank,
                opponentRank = teamRanks[if (home) f.teamA else f.teamH] ?: ownRank
            )
        }
    )
}

// ===== الكارت =====

@Composable
fun ManagerPitchNode(
    manager: FplManager?,
    teamCode: Int?,
    isReadOnly: Boolean = false,
    points: Int? = null,
    isFiveInRow: Boolean = true,
    onClick: () -> Unit
) {
    val cardWidth = if (isFiveInRow) 62.dp else 70.dp

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .width(cardWidth)
            .clickable { onClick() }
            .padding(1.dp)
    ) {
        if (manager == null) {
            // فاضي: نفس شكل خانة اللاعب الفاضية بالظبط
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 3.dp)
                    .height(48.dp)
                    .clip(RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp))
                    .background(Color.Black.copy(alpha = 0.22f)),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color.Black.copy(alpha = 0.25f))
                        .border(
                            1.5.dp,
                            if (isReadOnly) FplText.copy(alpha = 0.3f) else FplOrange.copy(alpha = 0.8f),
                            RoundedCornerShape(10.dp)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isReadOnly) Icons.Default.Lock else Icons.Default.Add,
                        contentDescription = if (isReadOnly) "Locked" else "Add Manager",
                        tint = if (isReadOnly) FplText.copy(alpha = 0.4f) else FplOrange,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .offset(y = (-2).dp)
                    .clip(RoundedCornerShape(6.dp))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(FplOrange)
                        .padding(vertical = 2.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "MGR",
                        color = Color.White,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0xFFFFF3E8))
                        .padding(vertical = 2.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (isReadOnly) "Empty" else "+ Add",
                        color = FplOrange.copy(alpha = 0.85f),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        } else {
            // مليان: كيت النادي + شارة M + اسم المدرب + النقط
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 3.dp)
                    .height(48.dp)
                    .clip(RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp))
                    .background(Color.Black.copy(alpha = 0.22f))
                    .clipToBounds()
            ) {
                TeamKitIcon(
                    teamCode = teamCode,
                    teamShort = manager.clubShort,
                    isGoalkeeper = false,
                    modifier = Modifier
                        .size(54.dp)
                        .align(Alignment.BottomCenter)
                        .offset(y = 13.dp)
                )

                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(3.dp)
                        .size(17.dp)
                        .clip(CircleShape)
                        .background(FplOrange),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "M",
                        color = Color.White,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .offset(y = (-2).dp)
                    .clip(RoundedCornerShape(6.dp))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(FplSurface)
                        .padding(horizontal = 2.dp, vertical = 1.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = manager.name,
                        color = FplText,
                        fontSize = if (isFiveInRow) 9.sp else 10.sp,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(0.6.dp)
                        .background(FplSurface)
                )

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(FplOrange.copy(alpha = 0.95f))
                        .padding(horizontal = 1.dp, vertical = 1.dp),
                    contentAlignment = Alignment.Center
                ) {
                    val bottomText = points?.let { "$it pts" } ?: "— pts"
                    Text(
                        text = bottomText,
                        color = Color.White,
                        fontSize = if (isFiveInRow) 8.sp else 9.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Clip
                    )
                }
            }
        }
    }
}

// ===== اختيار المدرب =====

private fun ordinal(n: Int): String = when {
    n <= 0 -> "—"
    n % 100 in 11..13 -> "${n}th"
    n % 10 == 1 -> "${n}st"
    n % 10 == 2 -> "${n}nd"
    n % 10 == 3 -> "${n}rd"
    else -> "${n}th"
}

@Composable
fun ManagerPickerDialog(
    managers: List<FplManager>,
    teams: Map<Int, TeamDto>,
    selectedTeamId: Int?,
    gameweek: Int,
    pointsFor: (Int) -> Int?,
    onPick: (Int) -> Unit,
    onClear: () -> Unit,
    onDismiss: () -> Unit
) {
    var query by remember { mutableStateOf("") }

    val filtered = remember(managers, query) {
        managers
            .asSequence()
            .filter { mgr ->
                query.isBlank() ||
                        mgr.name.contains(query, ignoreCase = true) ||
                        mgr.clubShort.contains(query, ignoreCase = true) ||
                        (teams[mgr.teamId]?.name?.contains(query, ignoreCase = true) == true)
            }
            .sortedBy { teams[it.teamId]?.position ?: 99 }
            .toList()
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = FplSurface,
        title = {
            Column {
                Text(
                    text = "مدرب الجولة",
                    color = FplText,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 17.sp
                )
                Text(
                    text = "GW$gameweek • اختر نادي المدرب",
                    color = FplGreen,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        },
        text = {
            Column(modifier = Modifier.height(420.dp)) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = {
                        Text(
                            text = "ابحث باسم المدرب أو النادي...",
                            color = FplText.copy(alpha = 0.5f),
                            fontSize = 12.sp
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = null,
                            tint = FplGreen,
                            modifier = Modifier.size(18.dp)
                        )
                    },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = FplText,
                        unfocusedTextColor = FplText,
                        focusedBorderColor = FplGreen,
                        unfocusedBorderColor = FplText.copy(alpha = 0.2f)
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(10.dp))

                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(bottom = 8.dp)
                ) {
                    items(filtered, key = { it.teamId }) { mgr ->
                        val team = teams[mgr.teamId]
                        val isSelected = mgr.teamId == selectedTeamId
                        val pts = pointsFor(mgr.teamId)

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(
                                    if (isSelected) FplOrange.copy(alpha = 0.18f)
                                    else Color.Black.copy(alpha = 0.22f)
                                )
                                .border(
                                    if (isSelected) 2.dp else 1.dp,
                                    if (isSelected) FplOrange else FplText.copy(alpha = 0.10f),
                                    RoundedCornerShape(14.dp)
                                )
                                .clickable { onPick(mgr.teamId) }
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            TeamKitIcon(
                                teamCode = team?.code,
                                teamShort = mgr.clubShort,
                                isGoalkeeper = false,
                                modifier = Modifier.size(36.dp)
                            )
                            Box(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = mgr.name,
                                    color = FplText,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 13.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${mgr.clubShort} · ${ordinal(team?.position ?: 0)}",
                                    color = FplText.copy(alpha = 0.55f),
                                    fontSize = 11.sp
                                )
                            }

                            // النقط أو علامة الاختيار
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .background(FplOrange)
                                    .padding(horizontal = 9.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = pts?.let { "$it pts" } ?: "— pts",
                                    color = Color.White,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }

                            if (isSelected) {
                                Box(modifier = Modifier.width(6.dp))
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = "Selected",
                                    tint = FplGreen,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (selectedTeamId != null) {
                    TextButton(onClick = onClear) {
                        Text("إزالة المدرب", color = FplText.copy(alpha = 0.7f), fontWeight = FontWeight.Bold)
                    }
                }
                TextButton(onClick = onDismiss) {
                    Text("إغلاق", color = FplCyan, fontWeight = FontWeight.Bold)
                }
            }
        }
    )
}
