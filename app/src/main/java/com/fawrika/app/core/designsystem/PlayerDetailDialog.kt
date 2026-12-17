package com.fawrika.app.core.designsystem

import android.content.Intent
import android.graphics.Bitmap
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import com.fawrika.app.core.localization.tr
import com.fawrika.app.core.model.PlayerBoardDto
import com.fawrika.app.core.model.PlayerDto
import com.fawrika.app.core.model.PlayerHistoryRawDto
import com.fawrika.app.core.model.TeamDto
import com.fawrika.app.core.model.UpcomingFixtureUi
import com.fawrika.app.core.network.FplNativeNetwork.fetchPlayerRecentHistory
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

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
                val file = withContext(Dispatchers.IO) {
                    try {
                        val dir = File(context.cacheDir, "shared_pitch").apply { mkdirs() }
                        File(dir, "player_card.png").also { outFile ->
                            FileOutputStream(outFile).use { out ->
                                bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
                            }
                        }
                    } finally {
                        bitmap.recycle()
                    }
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
                context.startActivity(Intent.createChooser(sendIntent, tr(context, "مشاركة بطاقة اللاعب", "Share player card")))
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                Toast.makeText(context, tr(context, "تعذرت مشاركة البطاقة", "Couldn't share the card"), Toast.LENGTH_SHORT).show()
            } finally {
                isSharingCard = false
            }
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
                            fontSize = 16.sp,
                            lineHeight = 20.sp,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "$teamName • ${player.positionName}",
                            color = FplGreen,
                            fontSize = 12.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    IconButton(onClick = onToggleNotification) {
                        Icon(
                            imageVector = if (isNotificationEnabled) {
                                Icons.Filled.NotificationsActive
                            } else {
                                Icons.Outlined.NotificationsNone
                            },
                            contentDescription = tr("إشعارات اللاعب", "Player Alerts"),
                            tint = if (isNotificationEnabled) FplCyan else FplText.copy(alpha = 0.5f)
                        )
                    }

                    IconButton(onClick = onToggleFavorite) {
                        Icon(
                            imageVector = if (isFavorite) Icons.Default.Favorite else Icons.Outlined.FavoriteBorder,
                            contentDescription = tr("المفضلة", "Favorite"),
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
                        text = tr("إضافة إلى قائمة:", "Add to Board:"),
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
                    StatColumn(label = tr("السعر", "Price"), value = "£${player.price}m")
                    StatColumn(label = tr("إجمالي النقاط", "Total Pts"), value = "${player.totalPoints}", highlight = true)
                    StatColumn(label = tr("نقاط الجولة", "GW Pts"), value = "${player.gwPoints}")
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(FplPurple.copy(alpha = 0.5f))
                        .padding(vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    MiniStatItem(tr("أهداف", "Goals"), "${player.goalsScored}")
                    MiniStatItem(tr("صناعة", "Assists"), "${player.assists}")
                    MiniStatItem(tr("بونص", "Bonus"), "${player.bonus}")
                    MiniStatItem(tr("الفورمة", "Form"), player.form)
                    MiniStatItem(tr("الملكية", "Selected"), "${player.ownership}%")
                }

                if (upcomingFixtures.isNotEmpty()) {
                    HorizontalDivider(color = FplText.copy(alpha = 0.1f))
                    FdrFixturesRow(fixtures = upcomingFixtures)
                }

                if (!isLoadingHistory && recentHistory.isNotEmpty()) {
                    HorizontalDivider(color = FplText.copy(alpha = 0.1f))
                    Text(
                        text = tr("الجولات الأخيرة", "Recent Gameweeks"),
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
                                    text = tr("${match.totalPoints} نقطة", "${match.totalPoints} pts"),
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
                        text = tr("إزالة", "Remove"),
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
                        text = if (isSharingCard) tr("جاري المشاركة...", "Sharing...") else tr("مشاركة", "Share"),
                        color = FplCyan,
                        fontWeight = FontWeight.Bold
                    )
                }
                TextButton(onClick = onDismiss) {
                    Text(
                        text = tr("إغلاق", "Close"),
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
                    text = tr("إزالة اللاعب؟", "Remove Player?"),
                    color = FplText,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 18.sp
                )
            },
            text = {
                Text(
                    text = tr(
                        "هل أنت متأكد من إزالة ${player.name} من هذه القائمة؟",
                        "Are you sure you want to remove ${player.name} from this board?"
                    ),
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
                        text = tr("إزالة", "Remove"),
                        color = Color.White,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showRemoveConfirmDialog = false }) {
                    Text(
                        text = tr("إلغاء", "Cancel"),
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
