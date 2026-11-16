package com.example.fawrikapl.core.designsystem

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.fawrikapl.core.model.PlayerDto
import com.example.fawrikapl.core.model.UpcomingFixtureUi
import com.example.fawrikapl.ui.theme.FplCyan
import com.example.fawrikapl.ui.theme.FplGreen
import com.example.fawrikapl.ui.theme.FplPink
import com.example.fawrikapl.ui.theme.FplPurple
import com.example.fawrikapl.ui.theme.FplSurface

// اجعلها true قبل الرفع على Google Play لاستخدام التيشيرتات النظيفة الخالية من حقوق الملكية
const val USE_SAFE_KITS = true

internal enum class KitPattern {
    SOLID,
    RAGLAN_SLEEVES,
    STRIPES
}

internal data class ClubKitSpec(
    val primary: Color,
    val secondary: Color,
    val pattern: KitPattern = KitPattern.SOLID,
    val border: Color = Color.White.copy(alpha = 0.25f)
)

internal fun resolveClubKitSpec(
    teamCode: Int?,
    teamShort: String,
    isGoalkeeper: Boolean
): ClubKitSpec {
    if (isGoalkeeper) {
        return when {
            teamCode in listOf(3, 14, 36, 94, 40) || teamShort.uppercase() in listOf("ARS", "LIV", "BHA", "BRE", "IPS") ->
                ClubKitSpec(Color(0xFF10B981), Color(0xFF064E3B), KitPattern.SOLID) // أخضر زمردي

            teamCode in listOf(43, 8, 11, 13, 2) || teamShort.uppercase() in listOf("MCI", "CHE", "EVE", "LEI", "LEE") ->
                ClubKitSpec(Color(0xFFF97316), Color(0xFF7C2D12), KitPattern.SOLID) // برتقالي

            teamCode in listOf(4, 1, 17, 96, 20) || teamShort.uppercase() in listOf("NEW", "MUN", "NFO", "COV", "SOU") ->
                ClubKitSpec(Color(0xFFFACC15), Color(0xFF713F12), KitPattern.SOLID) // أصفر ذهبي

            teamCode in listOf(6, 7, 31, 90) || teamShort.uppercase() in listOf("TOT", "AVL", "CRY", "BUR") ->
                ClubKitSpec(Color(0xFF0EA5E9), Color(0xFF0C4A6E), KitPattern.SOLID) // أزرق سماوي

            else ->
                ClubKitSpec(Color(0xFFA855F7), Color(0xFF4C1D95), KitPattern.SOLID) // بنفسجي لباقي الحراس
        }
    }
    return when (teamCode) {
        3 -> ClubKitSpec(Color(0xFFEF0107), Color(0xFFFFFFFF), KitPattern.RAGLAN_SLEEVES) // Arsenal
        7 -> ClubKitSpec(Color(0xFF670E36), Color(0xFF95BFE5), KitPattern.RAGLAN_SLEEVES) // Aston Villa
        91 -> ClubKitSpec(Color(0xFFDA291C), Color(0xFF111111), KitPattern.STRIPES) // Bournemouth
        94 -> ClubKitSpec(Color(0xFFE30613), Color(0xFFFFFFFF), KitPattern.STRIPES) // Brentford
        36 -> ClubKitSpec(Color(0xFF0057B8), Color(0xFFFFFFFF), KitPattern.STRIPES) // Brighton
        8 -> ClubKitSpec(Color(0xFF034694), Color(0xFFFFFFFF), KitPattern.SOLID) // Chelsea
        31 -> ClubKitSpec(Color(0xFF1B458F), Color(0xFFC4122E), KitPattern.STRIPES) // Crystal Palace
        11 -> ClubKitSpec(Color(0xFF003399), Color(0xFFFFFFFF), KitPattern.SOLID) // Everton
        54 -> ClubKitSpec(Color(0xFFFFFFFF), Color(0xFF111111), KitPattern.STRIPES) // Fulham
        14 -> ClubKitSpec(Color(0xFFC8102E), Color(0xFFFFFFFF), KitPattern.SOLID) // Liverpool
        43 -> ClubKitSpec(Color(0xFF6CABDD), Color(0xFF1C2C5B), KitPattern.SOLID) // Man City
        1 -> ClubKitSpec(Color(0xFFDA291C), Color(0xFF111111), KitPattern.SOLID) // Man Utd
        4 -> ClubKitSpec(Color(0xFF111111), Color(0xFFFFFFFF), KitPattern.STRIPES) // Newcastle
        17 -> ClubKitSpec(Color(0xFFDD0000), Color(0xFFFFFFFF), KitPattern.SOLID) // Nottm Forest
        111 -> ClubKitSpec(Color(0xFFFFFFFF), Color(0xFFEB172B), KitPattern.STRIPES) // Sunderland
        6 -> ClubKitSpec(Color(0xFFFFFFFF), Color(0xFF132257), KitPattern.SOLID, Color(0xFF132257)) // Spurs
        96 -> ClubKitSpec(Color(0xFF77BBFF), Color(0xFF1B365D), KitPattern.SOLID) // Coventry
        2 -> ClubKitSpec(Color(0xFFFFFFFF), Color(0xFFFFCD00), KitPattern.STRIPES) // Leeds
        88 -> ClubKitSpec(Color(0xFFF59E0B), Color(0xFF111111), KitPattern.STRIPES) // Hull
        else -> when (teamShort.uppercase()) {
            "ARS" -> ClubKitSpec(Color(0xFFEF0107), Color(0xFFFFFFFF), KitPattern.RAGLAN_SLEEVES)
            "AVL" -> ClubKitSpec(Color(0xFF670E36), Color(0xFF95BFE5), KitPattern.RAGLAN_SLEEVES)
            "BOU" -> ClubKitSpec(Color(0xFFDA291C), Color(0xFF111111), KitPattern.STRIPES)
            "BRE" -> ClubKitSpec(Color(0xFFE30613), Color(0xFFFFFFFF), KitPattern.STRIPES)
            "BHA" -> ClubKitSpec(Color(0xFF0057B8), Color(0xFFFFFFFF), KitPattern.STRIPES)
            "CHE" -> ClubKitSpec(Color(0xFF034694), Color(0xFFFFFFFF), KitPattern.SOLID)
            "CRY" -> ClubKitSpec(Color(0xFF1B458F), Color(0xFFC4122E), KitPattern.STRIPES)
            "EVE" -> ClubKitSpec(Color(0xFF003399), Color(0xFFFFFFFF), KitPattern.SOLID)
            "FUL" -> ClubKitSpec(Color(0xFFFFFFFF), Color(0xFF111111), KitPattern.STRIPES)
            "LEE" -> ClubKitSpec(Color(0xFFFFFFFF), Color(0xFFFFCD00), KitPattern.STRIPES, Color(0xFF333333))
            "LIV" -> ClubKitSpec(Color(0xFFC8102E), Color(0xFFFFFFFF), KitPattern.SOLID)
            "MCI" -> ClubKitSpec(Color(0xFF6CABDD), Color(0xFF1C2C5B), KitPattern.SOLID)
            "MUN" -> ClubKitSpec(Color(0xFFDA291C), Color(0xFF111111), KitPattern.SOLID)
            "NEW" -> ClubKitSpec(Color(0xFF111111), Color(0xFFFFFFFF), KitPattern.STRIPES)
            "NFO" -> ClubKitSpec(Color(0xFFDD0000), Color(0xFFFFFFFF), KitPattern.SOLID)
            "SUN" -> ClubKitSpec(Color(0xFFEB172B), Color(0xFFFFFFFF), KitPattern.STRIPES)
            "TOT" -> ClubKitSpec(Color(0xFFFFFFFF), Color(0xFF132257), KitPattern.SOLID, Color(0xFF132257))
            "COV" -> ClubKitSpec(Color(0xFF77BBFF), Color(0xFFFFFFFF), KitPattern.STRIPES)
            "HUL" -> ClubKitSpec(Color(0xFFF59E0B), Color(0xFF111111), KitPattern.STRIPES) // Hull
// Coventry
         else -> ClubKitSpec(FplPurple, FplGreen, KitPattern.SOLID)
        }
    }
}

/*
ClubKitSpec(
    Color(0xFFFFFFFF),
    Color(0xFFFFCD00),
    KitPattern.SOLID,
    Color(0xFF1D428A)
)
 */

@Composable
fun SafeVectorKitIcon(
    teamCode: Int?,
    teamShort: String,
    isGoalkeeper: Boolean,
    modifier: Modifier = Modifier
) {
    val spec = remember(teamCode, teamShort, isGoalkeeper) {
        resolveClubKitSpec(teamCode, teamShort, isGoalkeeper)
    }

    val kitPainter = painterResource(
        id = com.example.fawrikapl.R.drawable.dkit
    )

    Canvas(
        modifier = modifier.graphicsLayer(
            compositingStrategy = CompositingStrategy.Offscreen
        )
    ) {
        val w = size.width
        val h = size.height

        // 1. رسم صورة القماش الـ 3D الرمادية كقاعدة أساسية
        with(kitPainter) {
            draw(size = size)
        }

        // 2. دمج ألوان ونقشة كل نادي فوق ثنيات القماش بدون التأثير على الخلفية الشفافة
        when (spec.pattern) {
            KitPattern.SOLID -> {
                drawRect(
                    color = spec.primary,
                    blendMode = BlendMode.Modulate
                )
            }

            KitPattern.RAGLAN_SLEEVES -> {
                // تلوين الأكمام باللون الثانوي
                drawRect(
                    color = spec.secondary,
                    topLeft = Offset(0f, 0f),
                    size = Size(w * 0.26f, h),
                    blendMode = BlendMode.Modulate
                )
                drawRect(
                    color = spec.secondary,
                    topLeft = Offset(w * 0.74f, 0f),
                    size = Size(w * 0.26f, h),
                    blendMode = BlendMode.Modulate
                )
                // تلوين منتصف الصدر باللون الأساسي
                drawRect(
                    color = spec.primary,
                    topLeft = Offset(w * 0.26f, 0f),
                    size = Size(w * 0.48f, h),
                    blendMode = BlendMode.Modulate
                )
            }

            KitPattern.STRIPES -> {
                // الأكمام باللون الأساسي
                drawRect(
                    color = spec.primary,
                    topLeft = Offset(0f, 0f),
                    size = Size(w * 0.24f, h),
                    blendMode = BlendMode.Modulate
                )
                drawRect(
                    color = spec.primary,
                    topLeft = Offset(w * 0.76f, 0f),
                    size = Size(w * 0.24f, h),
                    blendMode = BlendMode.Modulate
                )
                // تقسيم الصدر إلى خطوط طولية متبادلة بين اللون الأساسي والثانوي
                val torsoLeft = w * 0.24f
                val torsoWidth = w * 0.52f
                val stripeCount = 5
                val stripeWidth = torsoWidth / stripeCount
                for (i in 0 until stripeCount) {
                    val stripeColor = if (i % 2 == 0) spec.primary else spec.secondary
                    drawRect(
                        color = stripeColor,
                        topLeft = Offset(torsoLeft + i * stripeWidth, 0f),
                        size = Size(stripeWidth, h),
                        blendMode = BlendMode.Modulate
                    )
                }
            }
        }
    }
}
@Composable
fun TeamKitIcon(
    teamCode: Int?,
    teamShort: String,
    isGoalkeeper: Boolean,
    modifier: Modifier = Modifier
) {
    if (USE_SAFE_KITS) {
        SafeVectorKitIcon(
            teamCode = teamCode,
            teamShort = teamShort,
            isGoalkeeper = isGoalkeeper,
            modifier = modifier
        )
        return
    }

    val kitUrl = remember(teamCode, isGoalkeeper) {
        if (teamCode != null && teamCode > 0) {
            val gkSuffix = if (isGoalkeeper) "_1" else ""
            "https://fantasy.premierleague.com/dist/img/shirts/standard/shirt_${teamCode}${gkSuffix}-110.png"
        } else null
    }

    if (kitUrl != null) {
        AsyncImage(
            model = kitUrl,
            contentDescription = "$teamShort Kit",
            contentScale = ContentScale.Fit,
            modifier = modifier
        )
    } else {
        SafeVectorKitIcon(
            teamCode = teamCode,
            teamShort = teamShort,
            isGoalkeeper = isGoalkeeper,
            modifier = modifier
        )
    }
}

@Composable
fun PlayerListItem(
    player: PlayerDto,
    teamName: String,
    teamCode: Int? = null,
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
    boards: List<com.example.fawrikapl.core.model.PlayerBoardDto> = emptyList(),
    onTogglePlayerInBoard: (String, Int) -> Unit = { _, _ -> },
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
                    TeamKitIcon(
                        teamCode = player.teamCode,
                        teamShort = teamName.take(3).uppercase(),
                        isGoalkeeper = player.position == 1,
                        modifier = Modifier.size(48.dp)
                    )

                    Spacer(modifier = Modifier.width(8.dp))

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
                }

                // 2. إضافة اللاعب إلى البوردات (متاح لكل اللاعبين)
                if (boards.isNotEmpty()) {
                    HorizontalDivider(color = Color.White.copy(alpha = 0.1f))
                    Text(
                        text = "Add to Board:",
                        color = Color.White.copy(alpha = 0.8f),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        boards.forEach { board ->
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

                HorizontalDivider(color = Color.White.copy(alpha = 0.1f))

                // 3. الإحصائيات الأساسية
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceAround
                ) {
                    StatColumn(label = "Price", value = "£${player.price}m")
                    StatColumn(label = "Total Pts", value = "${player.totalPoints}", highlight = true)
                    StatColumn(label = "GW Pts", value = "${player.gwPoints}")
                }

                // 4. إحصائيات الأداء (أهداف، أسيست، بونص، ملكية)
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

                // 5. المباريات الـ 5 القادمة (FDR)
                if (upcomingFixtures.isNotEmpty()) {
                    HorizontalDivider(color = Color.White.copy(alpha = 0.1f))
                    FdrFixturesRow(fixtures = upcomingFixtures)
                }

                // 6. سجل آخر الجولات السابقة (Recent History)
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
                    1 -> Color(0xFF375523)
                    2 -> Color(0xFF01FC7A)
                    3 -> Color(0xFFE7E7E7)
                    4 -> Color(0xFFFF1751)
                    5 -> Color(0xFF80072D)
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



@androidx.compose.ui.tooling.preview.Preview(
    name = "All Club Kits Preview",
    showBackground = true,
    backgroundColor = 0xFF12071A,
    widthDp = 380,
    heightDp = 620
)
@Composable
private fun AllKitsPreview() {
    val sampleClubs = listOf(
        Triple(3, "ARS", false),   // أكمام مختلفة
        Triple(7, "AVL", false),   // أكمام مختلفة
        Triple(91, "BOU", false),  // مقلم
        Triple(94, "BRE", false),  // مقلم
        Triple(36, "BHA", false),  // مقلم
        Triple(8, "CHE", false),   // سادة
        Triple(31, "CRY", false),  // مقلم
        Triple(11, "EVE", false),  // سادة
        Triple(54, "FUL", false),  // أبيض
        Triple(14, "LIV", false),  // سادة
        Triple(43, "MCI", false),  // سماوي
        Triple(1, "MUN", false),   // أحمر
        Triple(4, "NEW", false),   // مقلم أبيض وأسود
        Triple(17, "NFO", false),  // سادة
        Triple(6, "TOT", false),   // أبيض كحلي
        Triple(111, "SUN", false),   // أبيض كحلي
        Triple(21, "COV", false),  // أكمام مختلفة
        Triple(2, "LEE", false),  // أصفر
        Triple(88, "HUL", false),  // أصفر
        Triple(14, "GK 1", true),  // حارس مرمى 1
        Triple(43, "GK 2", true),  // حارس مرمى 2
        Triple(4, "GK 3", true)    // حارس مرمى 3
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text(
            text = "معاينة أطقم الأندية (Compose Canvas)",
            color = FplGreen,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 15.sp
        )

        sampleClubs.chunked(4).forEach { rowItems ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceAround
            ) {
                rowItems.forEach { (code, shortName, isGk) ->
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        SafeVectorKitIcon(
                            teamCode = code,
                            teamShort = shortName,
                            isGoalkeeper = isGk,
                            modifier = Modifier.size(64.dp)
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = shortName,
                            color = Color.White,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}