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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.fawrikapl.core.model.PlayerBoardDto
import com.example.fawrikapl.core.model.PlayerDto
import com.example.fawrikapl.core.model.PlayerHistoryRawDto
import com.example.fawrikapl.core.model.TeamDto
import com.example.fawrikapl.core.model.UpcomingFixtureUi
import com.example.fawrikapl.core.network.FplNativeNetwork.fetchPlayerRecentHistory
import com.example.fawrikapl.ui.theme.FplCyan
import com.example.fawrikapl.ui.theme.FplGreen
import com.example.fawrikapl.ui.theme.FplPink
import com.example.fawrikapl.ui.theme.FplPurple
import com.example.fawrikapl.ui.theme.FplSurface
import com.example.fawrikapl.ui.theme.FplText
import android.graphics.BitmapFactory
import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.ConcurrentHashMap
import android.content.Intent
import android.graphics.Bitmap
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.foundation.layout.requiredSize
import kotlinx.coroutines.delay
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.core.content.FileProvider
import com.example.fawrikapl.ui.theme.FplDarkBg
import com.example.fawrikapl.ui.theme.FplOrange
import kotlinx.coroutines.launch
import java.io.File
import java.io.FileOutputStream


const val USE_SAFE_MODE = false

internal enum class KitPattern {
    SOLID,
    RAGLAN_SLEEVES,
    STRIPES
}

internal data class ClubKitSpec(
    val primary: Color,
    val secondary: Color,
    val pattern: KitPattern = KitPattern.SOLID,
    val border: Color = FplText.copy(alpha = 0.25f)
)

internal fun resolveClubKitSpec(
    teamCode: Int?,
    teamShort: String,
    isGoalkeeper: Boolean
): ClubKitSpec {
    if (isGoalkeeper) {
        return when {
            teamCode in listOf(3, 14, 36, 94, 40) || teamShort.uppercase() in listOf("ARS", "LIV", "BHA", "BRE", "IPS") ->
                ClubKitSpec(Color(0xFF10B981), Color(0xFF064E3B), KitPattern.SOLID)

            teamCode in listOf(43, 8, 11, 13, 2) || teamShort.uppercase() in listOf("MCI", "CHE", "EVE", "LEI", "LEE") ->
                ClubKitSpec(Color(0xFFF97316), Color(0xFF7C2D12), KitPattern.SOLID)

            teamCode in listOf(4, 1, 17, 21, 20) || teamShort.uppercase() in listOf("NEW", "MUN", "NFO", "COV", "SOU") ->
                ClubKitSpec(Color(0xFFFACC15), Color(0xFF713F12), KitPattern.SOLID)

            teamCode in listOf(6, 7, 31, 90) || teamShort.uppercase() in listOf("TOT", "AVL", "CRY", "BUR") ->
                ClubKitSpec(Color(0xFF0EA5E9), Color(0xFF0C4A6E), KitPattern.SOLID)

            else ->
                ClubKitSpec(Color(0xFFA855F7), Color(0xFF4C1D95), KitPattern.SOLID)
        }
    }
    return when (teamCode) {
        3 -> ClubKitSpec(Color(0xFFEF0107), Color(0xFFFFFFFF), KitPattern.RAGLAN_SLEEVES)
        7 -> ClubKitSpec(Color(0xFF670E36), Color(0xFF95BFE5), KitPattern.RAGLAN_SLEEVES)
        91 -> ClubKitSpec(Color(0xFFDA291C), Color(0xFF111111), KitPattern.STRIPES)
        94 -> ClubKitSpec(Color(0xFFE30613), Color(0xFFFFFFFF), KitPattern.STRIPES)
        36 -> ClubKitSpec(Color(0xFF0057B8), Color(0xFFFFFFFF), KitPattern.STRIPES)
        8 -> ClubKitSpec(Color(0xFF034694), Color(0xFFFFFFFF), KitPattern.SOLID)
        31 -> ClubKitSpec(Color(0xFF1B458F), Color(0xFFC4122E), KitPattern.STRIPES)
        11 -> ClubKitSpec(Color(0xFF003399), Color(0xFFFFFFFF), KitPattern.SOLID)
        54 -> ClubKitSpec(Color(0xFFFFFFFF), Color(0xFF111111), KitPattern.STRIPES)
        14 -> ClubKitSpec(Color(0xFFC8102E), Color(0xFFFFFFFF), KitPattern.SOLID)
        43 -> ClubKitSpec(Color(0xFF6CABDD), Color(0xFF1C2C5B), KitPattern.SOLID)
        1 -> ClubKitSpec(Color(0xFFDA291C), Color(0xFF111111), KitPattern.SOLID)
        4 -> ClubKitSpec(Color(0xFF111111), Color(0xFFFFFFFF), KitPattern.STRIPES)
        17 -> ClubKitSpec(Color(0xFFDD0000), Color(0xFFFFFFFF), KitPattern.SOLID)
        111 -> ClubKitSpec(Color(0xFFFFFFFF), Color(0xFFEB172B), KitPattern.STRIPES)
        6 -> ClubKitSpec(Color(0xFFFFFFFF), Color(0xFF132257), KitPattern.SOLID, Color(0xFF132257))
        21 -> ClubKitSpec(Color(0xFF77BBFF), Color(0xFF1B365D), KitPattern.SOLID)
        2 -> ClubKitSpec(Color(0xFFFFFFFF), Color(0xFFFFCD00), KitPattern.STRIPES)
        40 -> ClubKitSpec(Color(0xFF0044A9), Color(0xFFFFFFFF), KitPattern.RAGLAN_SLEEVES)
        88 -> ClubKitSpec(Color(0xFFF59E0B), Color(0xFF111111), KitPattern.STRIPES)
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
            "HUL" -> ClubKitSpec(Color(0xFFF59E0B), Color(0xFF111111), KitPattern.STRIPES)
            "IPS" -> ClubKitSpec(Color(0xFF0044A9), Color(0xFFFFFFFF), KitPattern.RAGLAN_SLEEVES)
            else -> ClubKitSpec(FplPurple, FplGreen, KitPattern.SOLID)
        }
    }
}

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

        with(kitPainter) {
            draw(size = size)
        }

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
    if (USE_SAFE_MODE) {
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
                        color = FplText,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "$teamName • ${player.positionName}",
                        color = FplText.copy(alpha = 0.65f),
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
                        color = FplText.copy(alpha = 0.5f),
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
    teamsMap: Map<Int, TeamDto> = emptyMap(),
    isFavorite: Boolean,
    onRemoveFromBoard: (() -> Unit)? = null,
    isNotificationEnabled: Boolean = false,
    upcomingFixtures: List<UpcomingFixtureUi> = emptyList(),
    boards: List<PlayerBoardDto> = emptyList(),
    onTogglePlayerInBoard: (String, Int) -> Unit = { _, _ -> },
    onToggleFavorite: () -> Unit,
    onToggleNotification: () -> Unit = {},
    onDismiss: () -> Unit
) {
    var showRemoveConfirmDialog by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val shareGraphicsLayer = rememberGraphicsLayer()
    var isSharingCard by remember { mutableStateOf(false) }

    val onShareCard: () -> Unit = shareCard@{
        if (isSharingCard) return@shareCard
        isSharingCard = true
        coroutineScope.launch {
            try {
                // the card below is composed invisibly; give Coil a moment in case
                // the kit image is still loading into the recorded layer
                delay(700)
                val bitmap = shareGraphicsLayer.toImageBitmap().asAndroidBitmap()
                val dir = File(context.cacheDir, "shared_pitch").apply { mkdirs() }
                val file = File(dir, "player_card.png")
                FileOutputStream(file).use { out ->
                    bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
                }
                val uri = FileProvider.getUriForFile(
                    context,
                    "${context.packageName}.fileprovider",
                    file
                )
                val sendIntent = Intent(Intent.ACTION_SEND).apply {
                    type = "image/png"
                    putExtra(Intent.EXTRA_STREAM, uri)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                context.startActivity(Intent.createChooser(sendIntent, "Share player card"))
            } catch (e: Exception) {
                Toast.makeText(context, "Couldn't share the card", Toast.LENGTH_SHORT).show()
            }
            isSharingCard = false
        }
    }

    var recentHistory by remember {
        mutableStateOf<List<PlayerHistoryRawDto>>(emptyList())
    }
    var isLoadingHistory by remember { mutableStateOf(true) }

    LaunchedEffect(player.id) {
        isLoadingHistory = true
        recentHistory = fetchPlayerRecentHistory(player.id)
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
                            color = FplText,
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
                            tint = if (isNotificationEnabled) FplCyan else FplText.copy(alpha = 0.5f)
                        )
                    }

                    IconButton(onClick = onToggleFavorite) {
                        Icon(
                            imageVector = if (isFavorite) Icons.Default.Favorite else Icons.Outlined.FavoriteBorder,
                            contentDescription = "Favorite",
                            tint = if (isFavorite) FplPink else FplText
                        )
                    }
                }
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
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

                if (boards.isNotEmpty()) {
                    HorizontalDivider(color = FplText.copy(alpha = 0.1f))
                    Text(
                        text = "Add to Board:",
                        color = FplText.copy(alpha = 0.8f),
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

                HorizontalDivider(color = FplText.copy(alpha = 0.1f))

                // 3. الإحصائيات الأساسية
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceAround
                ) {
                    StatColumn(label = "Price", value = "£${player.price}m")
                    StatColumn(label = "Total Pts", value = "${player.totalPoints}", highlight = true)
                    StatColumn(label = "GW Pts", value = "${player.gwPoints}")
                }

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

                if (upcomingFixtures.isNotEmpty()) {
                    HorizontalDivider(color = FplText.copy(alpha = 0.1f))
                    FdrFixturesRow(fixtures = upcomingFixtures)
                }

                if (!isLoadingHistory && recentHistory.isNotEmpty()) {
                    HorizontalDivider(color = FplText.copy(alpha = 0.1f))
                    Text(
                        text = "Recent Gameweeks",
                        color = FplText.copy(alpha = 0.8f),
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
                                    .background(FplText.copy(alpha = 0.05f))
                                    .padding(horizontal = 8.dp, vertical = 5.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "GW${match.round} vs $oppShort ($venue)",
                                    color = FplText,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = "${match.minutes}' | G:${match.goalsScored} A:${match.assists}",
                                    color = FplText.copy(alpha = 0.7f),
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
        dismissButton = {
            if (onRemoveFromBoard != null) {
                TextButton(onClick = { showRemoveConfirmDialog = true }) {
                    Text(
                        text = "Remove",
                        color = FplPink,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        },
        confirmButton = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = onShareCard, enabled = !isSharingCard) {
                    Text(
                        text = if (isSharingCard) "Sharing..." else "Share",
                        color = FplCyan,
                        fontWeight = FontWeight.Bold
                    )
                }
                TextButton(onClick = onDismiss) {
                    Text(
                        text = "Close",
                        color = FplGreen,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    )

    if (showRemoveConfirmDialog && onRemoveFromBoard != null) {
        AlertDialog(
            onDismissRequest = { showRemoveConfirmDialog = false },
            containerColor = FplSurface,
            shape = RoundedCornerShape(20.dp),
            title = {
                Text(
                    text = "Remove Player?",
                    color = FplText,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 18.sp
                )
            },
            text = {
                Text(
                    text = "Are you sure you want to remove ${player.name} from this board?",
                    color = FplText.copy(alpha = 0.8f),
                    fontSize = 14.sp
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showRemoveConfirmDialog = false
                        onRemoveFromBoard()
                        onDismiss()
                    },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = FplPink)
                ) {
                    Text(
                        text = "Remove",
                        color = Color.White,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showRemoveConfirmDialog = false }) {
                    Text(
                        text = "Cancel",
                        color = FplText.copy(alpha = 0.75f),
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        )
    }

    // Invisible share card: composed so the kit image loads and recorded into
    // shareGraphicsLayer on every draw, but never rendered on screen (record
    // output is not drawn) and takes zero space in the layout.
    Box(modifier = Modifier.size(0.dp)) {
        Box(
            modifier = Modifier
                .requiredSize(360.dp, 450.dp)
                .drawWithContent {
                    shareGraphicsLayer.record { this@drawWithContent.drawContent() }
                }
        ) {
            PlayerShareCard(
                player = player,
                teamName = teamName,
                nextFixture = upcomingFixtures.firstOrNull()
            )
        }
    }
}


@Composable
fun MiniStatItem(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(text = label, color = FplText.copy(alpha = 0.6f), fontSize = 11.sp)
        Text(text = value, color = FplText, fontWeight = FontWeight.Bold, fontSize = 13.sp)
    }
}

@Composable
fun StatColumn(label: String, value: String, highlight: Boolean = false) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(text = label, color = FplText.copy(alpha = 0.75f), fontSize = 12.sp)
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = value,
            color = if (highlight) FplGreen else FplText,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 20.sp
        )
    }
}

@Composable
fun ErrorView(message: String, onRetry: () -> Unit) {
    Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(text = message, color = FplText, fontSize = 15.sp, textAlign = TextAlign.Center)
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
            color = FplText.copy(alpha = 0.8f),
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(bottom = 8.dp)
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            fixtures.forEach { fix ->
                val bgColor = FdrPalette.bg(fix.difficulty)
                val textColor = FdrPalette.text(fix.difficulty)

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
        Triple(3, "ARS", false),
        Triple(7, "AVL", false),
        Triple(91, "BOU", false),
        Triple(94, "BRE", false),
        Triple(36, "BHA", false),
        Triple(8, "CHE", false),
        Triple(31, "CRY", false),
        Triple(11, "EVE", false),
        Triple(54, "FUL", false),
        Triple(14, "LIV", false),
        Triple(43, "MCI", false),
        Triple(1, "MUN", false),
        Triple(4, "NEW", false),
        Triple(17, "NFO", false),
        Triple(6, "TOT", false),
        Triple(111, "SUN", false),
        Triple(21, "COV", false),
        Triple(2, "LEE", false),
        Triple(40, "IPS", false),
        Triple(88, "HUL", false),
        Triple(14, "GK 1", true),
        Triple(43, "GK 2", true),
        Triple(4, "GK 3", true)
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
                            color = FplText,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

private val badgeBitmapCache = ConcurrentHashMap<Int, ImageBitmap?>()

internal enum class CrestPattern {
    SOLID,
    HALVES,
    STRIPES,
    DIAGONAL_SASH,
    TOP_BAND
}

internal data class ClubCrestSpec(
    val primary: Color,
    val secondary: Color,
    val rimColor: Color = Color(0xFFE2E8F0),
    val pattern: CrestPattern = CrestPattern.SOLID
)

internal fun resolveClubCrestSpec(teamCode: Int?, teamShort: String): ClubCrestSpec {
    return when (teamCode) {
        3 -> ClubCrestSpec(Color(0xFFEF0107), Color(0xFFFFFFFF), Color(0xFFD4AF37), CrestPattern.HALVES)       // ARS
        7 -> ClubCrestSpec(Color(0xFF670E36), Color(0xFF95BFE5), Color(0xFF95BFE5), CrestPattern.HALVES)       // AVL
        91 -> ClubCrestSpec(Color(0xFFDA291C), Color(0xFF111111), Color(0xFFD4AF37), CrestPattern.STRIPES)     // BOU
        94 -> ClubCrestSpec(Color(0xFFE30613), Color(0xFFFFFFFF), Color(0xFF111111), CrestPattern.STRIPES)     // BRE
        36 -> ClubCrestSpec(Color(0xFF0057B8), Color(0xFFFFFFFF), Color(0xFFFFCD00), CrestPattern.STRIPES)     // BHA
        8 -> ClubCrestSpec(Color(0xFF034694), Color(0xFFFFFFFF), Color(0xFFD4AF37), CrestPattern.TOP_BAND)     // CHE
        31 -> ClubCrestSpec(Color(0xFF1B458F), Color(0xFFC4122E), Color(0xFFFFFFFF), CrestPattern.HALVES)      // CRY
        11 -> ClubCrestSpec(Color(0xFF003399), Color(0xFFFFFFFF), Color(0xFFFFFFFF), CrestPattern.TOP_BAND)    // EVE
        54 -> ClubCrestSpec(Color(0xFFFFFFFF), Color(0xFF111111), Color(0xFFCC0000), CrestPattern.HALVES)      // FUL
        14 -> ClubCrestSpec(Color(0xFFC8102E), Color(0xFF00B2A9), Color(0xFFD4AF37), CrestPattern.SOLID)       // LIV
        43 -> ClubCrestSpec(Color(0xFF6CABDD), Color(0xFF1C2C5B), Color(0xFFD4AF37), CrestPattern.DIAGONAL_SASH) // MCI
        1 -> ClubCrestSpec(Color(0xFFDA291C), Color(0xFFFBE122), Color(0xFF111111), CrestPattern.TOP_BAND)     // MUN
        4 -> ClubCrestSpec(Color(0xFF111111), Color(0xFFFFFFFF), Color(0xFFD4AF37), CrestPattern.STRIPES)      // NEW
        17 -> ClubCrestSpec(Color(0xFFDD0000), Color(0xFFFFFFFF), Color(0xFFFFFFFF), CrestPattern.SOLID)       // NFO
        6 -> ClubCrestSpec(Color(0xFF132257), Color(0xFFFFFFFF), Color(0xFFFFFFFF), CrestPattern.TOP_BAND)     // TOT
        111 -> ClubCrestSpec(Color(0xFFEB172B), Color(0xFFFFFFFF), Color(0xFFD4AF37), CrestPattern.STRIPES)    // SUN
        2 -> ClubCrestSpec(Color(0xFFFFFFFF), Color(0xFFFFCD00), Color(0xFF1D428A), CrestPattern.DIAGONAL_SASH)// LEE
        40 -> ClubCrestSpec(Color(0xFF0044A9), Color(0xFFFFFFFF), Color(0xFFFFFFFF), CrestPattern.TOP_BAND)    // IPS
        96 -> ClubCrestSpec(Color(0xFF77BBFF), Color(0xFF1B365D), Color(0xFFFFFFFF), CrestPattern.STRIPES)     // COV
        88 -> ClubCrestSpec(Color(0xFFF59E0B), Color(0xFF111111), Color(0xFF111111), CrestPattern.STRIPES)     // HUL
        else -> when (teamShort.uppercase()) {
            "ARS" -> ClubCrestSpec(Color(0xFFEF0107), Color(0xFFFFFFFF), Color(0xFFD4AF37), CrestPattern.HALVES)
            "AVL" -> ClubCrestSpec(Color(0xFF670E36), Color(0xFF95BFE5), Color(0xFF95BFE5), CrestPattern.HALVES)
            "BOU" -> ClubCrestSpec(Color(0xFFDA291C), Color(0xFF111111), Color(0xFFD4AF37), CrestPattern.STRIPES)
            "BRE" -> ClubCrestSpec(Color(0xFFE30613), Color(0xFFFFFFFF), Color(0xFF111111), CrestPattern.STRIPES)
            "BHA" -> ClubCrestSpec(Color(0xFF0057B8), Color(0xFFFFFFFF), Color(0xFFFFCD00), CrestPattern.STRIPES)
            "CHE" -> ClubCrestSpec(Color(0xFF034694), Color(0xFFFFFFFF), Color(0xFFD4AF37), CrestPattern.TOP_BAND)
            "CRY" -> ClubCrestSpec(Color(0xFF1B458F), Color(0xFFC4122E), Color(0xFFFFFFFF), CrestPattern.HALVES)
            "EVE" -> ClubCrestSpec(Color(0xFF003399), Color(0xFFFFFFFF), Color(0xFFFFFFFF), CrestPattern.TOP_BAND)
            "FUL" -> ClubCrestSpec(Color(0xFFFFFFFF), Color(0xFF111111), Color(0xFFCC0000), CrestPattern.HALVES)
            "LIV" -> ClubCrestSpec(Color(0xFFC8102E), Color(0xFF00B2A9), Color(0xFFD4AF37), CrestPattern.SOLID)
            "MCI" -> ClubCrestSpec(Color(0xFF6CABDD), Color(0xFF1C2C5B), Color(0xFFD4AF37), CrestPattern.DIAGONAL_SASH)
            "MUN" -> ClubCrestSpec(Color(0xFFDA291C), Color(0xFFFBE122), Color(0xFF111111), CrestPattern.TOP_BAND)
            "NEW" -> ClubCrestSpec(Color(0xFF111111), Color(0xFFFFFFFF), Color(0xFFD4AF37), CrestPattern.STRIPES)
            "NFO" -> ClubCrestSpec(Color(0xFFDD0000), Color(0xFFFFFFFF), Color(0xFFFFFFFF), CrestPattern.SOLID)
            "TOT" -> ClubCrestSpec(Color(0xFF132257), Color(0xFFFFFFFF), Color(0xFFFFFFFF), CrestPattern.TOP_BAND)
            "SUN" -> ClubCrestSpec(Color(0xFFEB172B), Color(0xFFFFFFFF), Color(0xFFD4AF37), CrestPattern.STRIPES)
            "LEE" -> ClubCrestSpec(Color(0xFFFFFFFF), Color(0xFFFFCD00), Color(0xFF1D428A), CrestPattern.DIAGONAL_SASH)
            "IPS" -> ClubCrestSpec(Color(0xFF0044A9), Color(0xFFFFFFFF), Color(0xFFFFFFFF), CrestPattern.TOP_BAND)
            "COV" -> ClubCrestSpec(Color(0xFF77BBFF), Color(0xFF1B365D), Color(0xFFFFFFFF), CrestPattern.STRIPES)
            "HUL", "HULL" -> ClubCrestSpec(Color(0xFFF59E0B), Color(0xFF111111), Color(0xFF111111), CrestPattern.STRIPES)
            else -> ClubCrestSpec(FplPurple, FplGreen, FplCyan, CrestPattern.DIAGONAL_SASH)
        }
    }
}

@Composable
fun SafeVectorClubBadge(
    teamCode: Int?,
    teamShort: String,
    modifier: Modifier = Modifier
) {
    val spec = remember(teamCode, teamShort) { resolveClubCrestSpec(teamCode, teamShort) }
    val codeLabel = remember(teamShort) { teamShort.trim().uppercase().take(3).ifEmpty { "FC" } }
    val textMeasurer = rememberTextMeasurer()

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val pad = w * 0.06f

        // مسار الدرع متوافق مع جميع إصدارات Compose و Layoutlib
        val shieldPath = Path().apply {
            moveTo(pad, h * 0.14f)
            quadraticTo(w * 0.5f, pad * 0.4f, w - pad, h * 0.14f)
            lineTo(w - pad, h * 0.54f)
            cubicTo(
                w - pad, h * 0.78f,
                w * 0.68f, h * 0.90f,
                w * 0.5f, h - pad
            )
            cubicTo(
                w * 0.32f, h * 0.90f,
                pad, h * 0.78f,
                pad, h * 0.54f
            )
            close()
        }

        clipPath(shieldPath) {
            drawRect(color = spec.primary)

            when (spec.pattern) {
                CrestPattern.SOLID -> Unit

                CrestPattern.HALVES -> {
                    drawRect(
                        color = spec.secondary,
                        topLeft = Offset(w * 0.5f, 0f),
                        size = Size(w * 0.5f, h)
                    )
                }

                CrestPattern.STRIPES -> {
                    val stripeCount = 5
                    val sw = w / stripeCount
                    for (i in 0 until stripeCount) {
                        if (i % 2 == 1) {
                            drawRect(
                                color = spec.secondary,
                                topLeft = Offset(i * sw, 0f),
                                size = Size(sw, h)
                            )
                        }
                    }
                }

                CrestPattern.DIAGONAL_SASH -> {
                    val sash = Path().apply {
                        moveTo(0f, h * 0.75f)
                        lineTo(w * 0.75f, 0f)
                        lineTo(w, 0f)
                        lineTo(w, h * 0.25f)
                        lineTo(w * 0.25f, h)
                        lineTo(0f, h)
                        close()
                    }
                    drawPath(sash, color = spec.secondary)
                }

                CrestPattern.TOP_BAND -> {
                    drawRect(
                        color = spec.secondary,
                        topLeft = Offset(0f, 0f),
                        size = Size(w, h * 0.32f)
                    )
                }
            }

            val bandTop = h * 0.36f
            val bandHeight = h * 0.30f
            drawRect(
                color = Color(0xFF0B0F19).copy(alpha = 0.84f),
                topLeft = Offset(0f, bandTop),
                size = Size(w, bandHeight)
            )
            drawLine(
                color = spec.rimColor.copy(alpha = 0.75f),
                start = Offset(0f, bandTop),
                end = Offset(w, bandTop),
                strokeWidth = (h * 0.022f).coerceAtLeast(1f)
            )
            drawLine(
                color = spec.rimColor.copy(alpha = 0.75f),
                start = Offset(0f, bandTop + bandHeight),
                end = Offset(w, bandTop + bandHeight),
                strokeWidth = (h * 0.022f).coerceAtLeast(1f)
            )
        }

        drawPath(
            path = shieldPath,
            color = spec.rimColor,
            style = Stroke(width = (w * 0.065f).coerceAtLeast(1.5f))
        )

        val fontSizeSp = (w.toDp().value * 0.24f).coerceIn(7f, 22f).sp
        val measured = textMeasurer.measure(
            text = codeLabel,
            style = TextStyle(
                color = Color.White,
                fontSize = fontSizeSp,
                fontWeight = FontWeight.Black,
                letterSpacing = 0.5.sp
            )
        )
        drawText(
            textLayoutResult = measured,
            topLeft = Offset(
                x = (w - measured.size.width) / 2f,
                y = (h * 0.51f) - (measured.size.height / 2f)
            )
        )
    }
}

@Composable
fun TeamBadgeIcon(
    teamCode: Int?,
    teamShort: String,
    modifier: Modifier = Modifier
) {
    if (USE_SAFE_MODE || teamCode == null || teamCode <= 0) {
        SafeVectorClubBadge(
            teamCode = teamCode,
            teamShort = teamShort,
            modifier = modifier
        )
        return
    }

    var loadedBitmap by remember(teamCode) {
        mutableStateOf(badgeBitmapCache[teamCode])
    }
    var loadFailed by remember(teamCode) { mutableStateOf(false) }

    LaunchedEffect(teamCode) {
        if (loadedBitmap == null && !loadFailed) {
            val bmp = withContext(Dispatchers.IO) {
                try {
                    val url = URL("https://resources.premierleague.com/premierleague/badges/70/t${teamCode}.png")
                    val conn = (url.openConnection() as HttpURLConnection).apply {
                        connectTimeout = 5000
                        readTimeout = 5000
                        setRequestProperty("User-Agent", "Mozilla/5.0")
                    }
                    if (conn.responseCode == HttpURLConnection.HTTP_OK) {
                        conn.inputStream.use { stream ->
                            BitmapFactory.decodeStream(stream)?.asImageBitmap()
                        }
                    } else null
                } catch (_: Exception) {
                    null
                }
            }
            if (bmp != null) {
                badgeBitmapCache[teamCode] = bmp
                loadedBitmap = bmp
            } else {
                loadFailed = true
            }
        }
    }

    val currentBmp = loadedBitmap
    if (currentBmp != null) {
        Image(
            bitmap = currentBmp,
            contentDescription = "$teamShort Badge",
            contentScale = ContentScale.Fit,
            modifier = modifier
        )
    } else {
        SafeVectorClubBadge(
            teamCode = teamCode,
            teamShort = teamShort,
            modifier = modifier
        )
    }
}


@androidx.compose.ui.tooling.preview.Preview(
    name = "All Club Badges Preview",
    showBackground = true,
    backgroundColor = 0xFF0A0A0A,
    widthDp = 380,
    heightDp = 640
)
@Composable
private fun AllClubBadgesPreview() {
    val clubs = listOf(
        3 to "ARS",
        7 to "AVL",
        91 to "BOU",
        94 to "BRE",
        36 to "BHA",
        8 to "CHE",
        31 to "CRY",
        11 to "EVE",
        54 to "FUL",
        14 to "LIV",
        43 to "MCI",
        1 to "MUN",
        4 to "NEW",
        17 to "NFO",
        6 to "TOT",
        96 to "COV",
        88 to "HUL",
        111 to "SUN",
        2 to "LEE",
        40 to "IPS"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text(
            text = "معاينة دروع الأندية (Safe Mode Canvas)",
            color = FplGreen,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 15.sp
        )

        clubs.chunked(4).forEach { rowItems ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceAround
            ) {
                rowItems.forEach { (code, shortName) ->
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        SafeVectorClubBadge(
                            teamCode = code,
                            teamShort = shortName,
                            modifier = Modifier.size(56.dp)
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

// ---------------------------------------------------------------------------
// Player share card
// ---------------------------------------------------------------------------

@Composable
fun PlayerShareCard(
    player: PlayerDto,
    teamName: String,
    nextFixture: UpcomingFixtureUi?,
    modifier: Modifier = Modifier
) {
    val nameParts = remember(player.name) {
        player.name.trim().split(" ").filter { it.isNotBlank() }
    }
    val firstName = nameParts.dropLast(1).joinToString(" ").ifBlank { player.name }
    val lastName = if (nameParts.size > 1) nameParts.last() else ""
    val posLabel = player.positionName
    val teamShort = teamName.take(3).uppercase()

    Column(
        modifier = modifier
            .width(360.dp)
            .height(450.dp)
            .background(FplDarkBg)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(4.dp)
                .background(FplOrange)
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp, vertical = 14.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "FAWRIKA",
                        color = FplOrange,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Black
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = "FPL",
                        color = FplText.copy(alpha = 0.5f),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
                if (nextFixture != null) {
                    Text(
                        text = "GW${nextFixture.event}",
                        color = FplText.copy(alpha = 0.6f),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Hero block: chips + name + kit + price/points
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(FplSurface)
                    .padding(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Top
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .background(FplOrange)
                                    .padding(horizontal = 10.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = posLabel,
                                    color = Color(0xFF14100A),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .background(FplPurple)
                                    .padding(horizontal = 10.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = teamName,
                                    color = FplText.copy(alpha = 0.85f),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = firstName,
                            color = FplText,
                            fontSize = 27.sp,
                            fontWeight = FontWeight.Black,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (lastName.isNotBlank()) {
                            Text(
                                text = lastName,
                                color = FplOrange,
                                fontSize = 27.sp,
                                fontWeight = FontWeight.Black,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    TeamKitIcon(
                        teamCode = player.teamCode.takeIf { it > 0 },
                        teamShort = teamShort,
                        isGoalkeeper = player.position == 1,
                        modifier = Modifier.size(84.dp)
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(28.dp)
                ) {
                    Column {
                        Text(
                            text = "£${player.price}m",
                            color = FplText,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            text = "PRICE",
                            color = FplText.copy(alpha = 0.55f),
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                    Column {
                        Text(
                            text = "${player.totalPoints} pts",
                            color = FplOrange,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            text = "TOTAL POINTS",
                            color = FplText.copy(alpha = 0.55f),
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Stats grid 2 x 3
            val stats = listOf(
                "GOALS" to "${player.goalsScored}",
                "ASSISTS" to "${player.assists}",
                "BONUS" to "${player.bonus}",
                "FORM" to player.form,
                "GW PTS" to "${player.gwPoints}",
                "SELECTED" to "${player.ownership}%"
            )
            stats.chunked(3).forEach { rowItems ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    rowItems.forEach { (label, value) ->
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(14.dp))
                                .background(FplSurface)
                                .padding(vertical = 10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = value,
                                color = FplText,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = label,
                                color = FplText.copy(alpha = 0.55f),
                                fontSize = 8.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
            }

            // Next fixture strip
            if (nextFixture != null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(FplSurface)
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "NEXT:  $teamShort vs ${nextFixture.opponentShortName} (${if (nextFixture.isHome) "H" else "A"})",
                        color = FplText,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(modifier = Modifier.weight(1f))

            // Footer
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "Shared from Fawrika FPL",
                    color = FplText.copy(alpha = 0.55f),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Medium
                )
                Spacer(modifier = Modifier.height(6.dp))
                Box(
                    modifier = Modifier
                        .width(40.dp)
                        .height(3.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(FplOrange)
                )
            }
        }
    }
}
