package com.example.fawrikapl.core.designsystem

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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.NotificationsNone
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.SubcomposeAsyncImage
import com.example.fawrikapl.core.model.PlayerDto
import com.example.fawrikapl.core.model.UpcomingFixtureUi
import com.example.fawrikapl.ui.theme.FplCyan
import com.example.fawrikapl.ui.theme.FplGreen
import com.example.fawrikapl.ui.theme.FplPink
import com.example.fawrikapl.ui.theme.FplPurple
import com.example.fawrikapl.ui.theme.FplSurface

@Composable
fun TeamKitIcon(
    teamCode: Int?,
    teamShort: String,
    isGoalkeeper: Boolean,
    modifier: Modifier = Modifier
) {
    val kitUrl = remember(teamCode, isGoalkeeper) {
        if (teamCode != null && teamCode > 0) {
            val gkSuffix = if (isGoalkeeper) "_1" else ""
            "https://fantasy.premierleague.com/dist/img/shirts/standard/shirt_${teamCode}${gkSuffix}-110.png"
        } else null
    }

    if (kitUrl != null) {
        SubcomposeAsyncImage (
            model = kitUrl,
            contentDescription = "$teamShort Kit",
            contentScale = ContentScale.Fit,
            modifier = modifier,
            loading = {
                FallbackKitBox(teamShort = teamShort, isGoalkeeper = isGoalkeeper)
            },
            error = {
                FallbackKitBox(teamShort = teamShort, isGoalkeeper = isGoalkeeper)
            }
        )
    } else {
        Box(modifier = modifier) {
            FallbackKitBox(teamShort = teamShort, isGoalkeeper = isGoalkeeper)
        }
    }
}

@Composable
private fun FallbackKitBox(teamShort: String, isGoalkeeper: Boolean) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(12.dp))
            .background(if (isGoalkeeper) Color(0xFFFFB703) else FplPurple),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = teamShort,
            color = if (isGoalkeeper) Color.Black else Color.White,
            fontWeight = FontWeight.Bold,
            fontSize = 10.sp
        )
    }
}

@Composable
fun PlayerListItem(
    player: PlayerDto,
    teamName: String,
    teamCode: Int? = null, // <-- بارامتر اختياري لكود النادي
    onClick: () -> Unit
) {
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
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                // عرض صورة تيشيرت النادي بدلاً من المربع القديم
                TeamKitIcon(
                    teamCode = teamCode ?: player.teamCode.takeIf { it > 0 },
                    teamShort = teamName.take(3).uppercase(),
                    isGoalkeeper = player.position == 1,
                    modifier = Modifier.size(44.dp)
                )

                Spacer(modifier = Modifier.width(12.dp))

                Column {
                    Text(
                        text = player.name,
                        color = Color.White,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "$teamName • ${player.positionName}",
                        color = Color.White.copy(alpha = 0.65f),
                        fontSize = 12.sp
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "£${player.price}m",
                        color = FplCyan,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Form: ${player.form}",
                        color = Color.White.copy(alpha = 0.5f),
                        fontSize = 11.sp
                    )
                }

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(FplGreen.copy(alpha = 0.15f))
                        .border(1.dp, FplGreen.copy(alpha = 0.5f), RoundedCornerShape(10.dp))
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "${player.totalPoints} pts",
                        color = FplGreen,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }
        }
    }
}
@Composable
fun PlayerDetailDialog(
    player: PlayerDto,
    teamName: String,
    teamsMap: Map<Int, com.example.fawrikapl.core.model.TeamDto> = emptyMap(),
    isFavorite: Boolean,
    isNotificationEnabled: Boolean = false,
    upcomingFixtures: List<UpcomingFixtureUi> = emptyList(),
    boards: List<com.example.fawrikapl.core.model.PlayerBoardDto> = emptyList(), // <-- جديد
    onTogglePlayerInBoard: (String, Int) -> Unit = { _, _ -> }, // <-- جديد
    onToggleFavorite: () -> Unit,
    onToggleNotification: () -> Unit = {},
    onDismiss: () -> Unit
) {
    var recentHistory by androidx.compose.runtime.remember {
        androidx.compose.runtime.mutableStateOf<List<com.example.fawrikapl.core.model.PlayerHistoryRawDto>>(emptyList())
    }
    var isLoadingHistory by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(true) }

    androidx.compose.runtime.LaunchedEffect(player.id) {
        isLoadingHistory = true
        recentHistory = com.example.fawrikapl.core.network.FplNativeNetwork.fetchPlayerRecentHistory(player.id)
        isLoadingHistory = false
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = FplSurface,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    // صورة تيشيرت النادي بجانب اسم اللاعب
                    TeamKitIcon(
                        teamCode = player.teamCode,
                        teamShort = teamName.take(3).uppercase(),
                        isGoalkeeper = player.position == 1,
                        modifier = Modifier.size(48.dp)
                    )

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = player.name,
                            color = Color.White,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            text = "$teamName • ${player.positionName}",
                            color = FplGreen,
                            fontSize = 13.sp
                        )
                    }

                    IconButton(onClick = onToggleNotification) {
                        Icon(
                            imageVector = if (isNotificationEnabled) {
                                Icons.Filled.NotificationsActive
                            } else {
                                Icons.Outlined.NotificationsNone
                            },
                            contentDescription = "Player Alerts",
                            tint = if (isNotificationEnabled) FplCyan else Color.White.copy(alpha = 0.5f)
                        )
                    }

                    IconButton(onClick = onToggleFavorite) {
                        Icon(
                            imageVector = if (isFavorite) Icons.Default.Favorite else Icons.Outlined.FavoriteBorder,
                            contentDescription = "Favorite",
                            tint = if (isFavorite) FplPink else Color.White
                        )
                    }
                }
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                // 1. شريط تنبيه الإصابة أو الإيقاف (إن وجد)
                if (player.news.isNotBlank()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(0xFFFF1751).copy(alpha = 0.2f))
                            .padding(8.dp)
                    ) {
                        Text(
                            text = "⚠️ ${player.news}",
                            color = Color(0xFFFFB703),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    if (boards.isNotEmpty()) {
                        HorizontalDivider(color = Color.White.copy(alpha = 0.1f))
                        Text(
                            text = "Add to Board:",
                            color = Color.White.copy(alpha = 0.8f),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            boards.take(3).forEach { board ->
                                val inBoard = board.playerIds.contains(player.id)
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(if (inBoard) FplGreen else FplPurple)
                                        .clickable { onTogglePlayerInBoard(board.id, player.id) }
                                        .padding(horizontal = 10.dp, vertical = 6.dp)
                                ) {
                                    Text(
                                        text = if (inBoard) "✓ ${board.name}" else "+ ${board.name}",
                                        color = if (inBoard) FplPurple else Color.White,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }

                }

                HorizontalDivider(color = Color.White.copy(alpha = 0.1f))

                // 2. الإحصائيات الأساسية
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceAround
                ) {
                    StatColumn(label = "Price", value = "£${player.price}m")
                    StatColumn(label = "Total Pts", value = "${player.totalPoints}", highlight = true)
                    StatColumn(label = "GW Pts", value = "${player.gwPoints}")
                }

                // 3. إحصائيات الأداء (أهداف، أسيست، بونص، ملكية)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(FplPurple.copy(alpha = 0.5f))
                        .padding(vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    MiniStatItem("Goals", "${player.goalsScored}")
                    MiniStatItem("Assists", "${player.assists}")
                    MiniStatItem("Bonus", "${player.bonus}")
                    MiniStatItem("Form", player.form)
                    MiniStatItem("Selected", "${player.ownership}%")
                }

                // 4. المباريات الـ 5 القادمة (FDR)
                if (upcomingFixtures.isNotEmpty()) {
                    HorizontalDivider(color = Color.White.copy(alpha = 0.1f))
                    FdrFixturesRow(fixtures = upcomingFixtures)
                }

                // 5. سجل آخر الجولات السابقة (Recent History)
                if (!isLoadingHistory && recentHistory.isNotEmpty()) {
                    HorizontalDivider(color = Color.White.copy(alpha = 0.1f))
                    Text(
                        text = "Recent Gameweeks",
                        color = Color.White.copy(alpha = 0.8f),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        recentHistory.take(4).forEach { match ->
                            val oppShort = teamsMap[match.opponentTeam]?.shortName ?: "OPP"
                            val venue = if (match.wasHome) "H" else "A"
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(Color.White.copy(alpha = 0.05f))
                                    .padding(horizontal = 8.dp, vertical = 5.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "GW${match.round} vs $oppShort ($venue)",
                                    color = Color.White,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = "${match.minutes}' | G:${match.goalsScored} A:${match.assists}",
                                    color = Color.White.copy(alpha = 0.7f),
                                    fontSize = 11.sp
                                )
                                Text(
                                    text = "${match.totalPoints} pts",
                                    color = FplGreen,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Close", color = FplGreen, fontWeight = FontWeight.Bold)
            }
        }
    )
}

@Composable
fun MiniStatItem(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(text = label, color = Color.White.copy(alpha = 0.6f), fontSize = 10.sp)
        Text(text = value, color = FplCyan, fontWeight = FontWeight.Bold, fontSize = 13.sp)
    }
}

@Composable
fun StatColumn(label: String, value: String, highlight: Boolean = false) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(text = label, color = Color.White.copy(alpha = 0.75f), fontSize = 12.sp)
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = value,
            color = if (highlight) FplGreen else Color.White,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 20.sp
        )
    }
}

@Composable
fun ErrorView(message: String, onRetry: () -> Unit) {
    Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(text = message, color = Color.White, fontSize = 15.sp, textAlign = TextAlign.Center)
            Spacer(modifier = Modifier.height(12.dp))
            Button(
                onClick = onRetry,
                colors = ButtonDefaults.buttonColors(containerColor = FplGreen)
            ) {
                Text("Try Again", color = FplPurple, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
fun FdrFixturesRow(fixtures: List<UpcomingFixtureUi>) {
    if (fixtures.isEmpty()) return

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
    ) {
        Text(
            text = "Upcoming Fixtures (FDR)",
            color = Color.White.copy(alpha = 0.8f),
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(bottom = 8.dp)
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            fixtures.forEach { fix ->
                val bgColor = when (fix.difficulty) {
                    1 -> Color(0xFF375523) // أخضر داكن
                    2 -> Color(0xFF01FC7A) // أخضر فاتح (سهل)
                    3 -> Color(0xFFE7E7E7) // رمادي (متوسط)
                    4 -> Color(0xFFFF1751) // أحمر (صعب)
                    5 -> Color(0xFF80072D) // عنابي داكن (صعب جداً)
                    else -> Color.Gray
                }

                val textColor = if (fix.difficulty == 2 || fix.difficulty == 3) Color.Black else Color.White

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(8.dp))
                        .background(bgColor)
                        .padding(vertical = 6.dp, horizontal = 2.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "GW${fix.event}",
                        color = textColor.copy(alpha = 0.75f),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Medium
                    )
                    Text(
                        text = "${fix.opponentShortName} (${if (fix.isHome) "H" else "A"})",
                        color = textColor,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1
                    )
                }
            }
        }
    }
}