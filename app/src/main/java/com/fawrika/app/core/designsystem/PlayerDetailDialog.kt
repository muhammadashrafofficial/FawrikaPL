package com.fawrika.app.core.designsystem

import android.content.Intent
import android.graphics.Bitmap
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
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
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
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

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 20.dp),
            shape = RoundedCornerShape(24.dp),
            color = FplSurface,
            border = BorderStroke(1.dp, FplText.copy(alpha = 0.14f))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // ─── 1. Player Header ───
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TeamKitIcon(
                        teamCode = player.teamCode,
                        teamShort = teamName.take(3).uppercase(),
                        isGoalkeeper = player.position == 1,
                        modifier = Modifier.size(48.dp)
                    )

                    Spacer(modifier = Modifier.width(10.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = player.name,
                            color = FplText,
                            fontSize = 18.sp,
                            lineHeight = 22.sp,
                            fontWeight = FontWeight.Black,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "$teamName • ${player.positionName}",
                            color = FplGreen,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(
                                    if (isNotificationEnabled) FplCyan.copy(alpha = 0.16f)
                                    else FplDarkBg.copy(alpha = 0.75f)
                                )
                                .border(
                                    width = 1.dp,
                                    color = if (isNotificationEnabled) FplCyan.copy(alpha = 0.55f)
                                    else FplText.copy(alpha = 0.14f),
                                    shape = CircleShape
                                )
                                .clickable(onClick = onToggleNotification),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (isNotificationEnabled) {
                                    Icons.Filled.NotificationsActive
                                } else {
                                    Icons.Outlined.NotificationsNone
                                },
                                contentDescription = tr("إشعارات اللاعب", "Player Alerts"),
                                tint = if (isNotificationEnabled) FplCyan else FplText.copy(alpha = 0.65f),
                                modifier = Modifier.size(19.dp)
                            )
                        }

                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(
                                    if (isFavorite) FplPink.copy(alpha = 0.16f)
                                    else FplDarkBg.copy(alpha = 0.75f)
                                )
                                .border(
                                    width = 1.dp,
                                    color = if (isFavorite) FplPink.copy(alpha = 0.55f)
                                    else FplText.copy(alpha = 0.14f),
                                    shape = CircleShape
                                )
                                .clickable(onClick = onToggleFavorite),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (isFavorite) Icons.Default.Favorite else Icons.Outlined.FavoriteBorder,
                                contentDescription = tr("المفضلة", "Favorite"),
                                tint = if (isFavorite) FplPink else FplText.copy(alpha = 0.75f),
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }
                }

                // ─── Scrollable Content Body ───
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 520.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // 2. Injury / News Banner
                    if (player.news.isNotBlank()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color(0xFFFFB020).copy(alpha = 0.14f))
                                .border(1.dp, Color(0xFFFFB020).copy(alpha = 0.45f), RoundedCornerShape(12.dp))
                                .padding(horizontal = 12.dp, vertical = 8.dp)
                        ) {
                            Text(
                                text = "⚠️ ${player.news}",
                                color = Color(0xFFFFB703),
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    // 3. Add to Board Chips
                    if (boards.isNotEmpty()) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = tr("إضافة إلى قائمة", "Add to Board"),
                                color = FplText.copy(alpha = 0.65f),
                                fontSize = 11.sp,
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
                                            .clip(CircleShape)
                                            .background(if (inBoard) FplGreen else FplDarkBg.copy(alpha = 0.78f))
                                            .border(
                                                width = 1.dp,
                                                color = if (inBoard) FplGreen else FplText.copy(alpha = 0.16f),
                                                shape = CircleShape
                                            )
                                            .clickable { onTogglePlayerInBoard(board.id, player.id) }
                                            .padding(horizontal = 12.dp, vertical = 6.dp)
                                    ) {
                                        Text(
                                            text = if (inBoard) "✓ ${board.name}" else "+ ${board.name}",
                                            color = if (inBoard) Color(0xFF052113) else FplText,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // 4. Hero KPI Bento Row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        PlayerBentoKpi(
                            label = tr("السعر", "PRICE"),
                            value = "£${player.price}m",
                            accent = FplText,
                            modifier = Modifier.weight(1f)
                        )
                        PlayerBentoKpi(
                            label = tr("الإجمالي", "TOTAL PTS"),
                            value = "${player.totalPoints}",
                            accent = FplGreen,
                            modifier = Modifier.weight(1f)
                        )
                        PlayerBentoKpi(
                            label = tr("الجولة", "GW PTS"),
                            value = "${player.gwPoints}",
                            accent = FplCyan,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    // 5. Compact 5-column Mini Stats Strip
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(FplDarkBg.copy(alpha = 0.72f))
                            .border(1.dp, FplText.copy(alpha = 0.10f), RoundedCornerShape(12.dp))
                            .padding(vertical = 9.dp, horizontal = 4.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        MiniStatItem(tr("أهداف", "G"), "${player.goalsScored}")
                        MiniStatItem(tr("صناعة", "A"), "${player.assists}")
                        MiniStatItem(tr("بونص", "B"), "${player.bonus}")
                        MiniStatItem(tr("فورمة", "FORM"), player.form)
                        MiniStatItem(tr("ملكية", "SEL"), "${player.ownership}%")
                    }

                    // 6. Upcoming Fixtures FDR Row
                    if (upcomingFixtures.isNotEmpty()) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = tr("المباريات القادمة", "UPCOMING FIXTURES"),
                                color = FplText.copy(alpha = 0.62f),
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                            FdrFixturesRow(fixtures = upcomingFixtures)
                        }
                    }

                    // 7. Advanced Metrics (xG/xA Over/Under + Minutes Security)
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = tr("مؤشرات الأداء المتقدمة", "ADVANCED METRICS"),
                            color = FplText.copy(alpha = 0.62f),
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                        AdvancedOverUnderSection(player = player)
                        MinutesSecurityCard(
                            player = player,
                            recentHistory = recentHistory
                        )
                    }

                    // 8. Last 6 GWs Sparkline + Recent Matches Log
                    if (!isLoadingHistory && recentHistory.isNotEmpty()) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(FplDarkBg.copy(alpha = 0.72f))
                                .border(1.dp, FplText.copy(alpha = 0.12f), RoundedCornerShape(14.dp))
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = tr("آخر ${minOf(recentHistory.size, 6)} جولات", "LAST ${minOf(recentHistory.size, 6)} GWs"),
                                color = FplText.copy(alpha = 0.62f),
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.ExtraBold
                            )

                            if (recentHistory.size >= 2) {
                                PointsSparklineChart(history = recentHistory)
                                HorizontalDivider(color = FplText.copy(alpha = 0.08f))
                            }

                            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                recentHistory.take(4).forEach { match ->
                                    val oppShort = teamsMap[match.opponentTeam]?.shortName ?: "OPP"
                                    val venue = if (match.wasHome) "H" else "A"
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(FplSurface.copy(alpha = 0.75f))
                                            .padding(horizontal = 8.dp, vertical = 6.dp),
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
                                            color = FplText.copy(alpha = 0.68f),
                                            fontSize = 10.5.sp
                                        )
                                        Text(
                                            text = tr("${match.totalPoints} ن", "${match.totalPoints} pts"),
                                            color = FplGreen,
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.ExtraBold
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // ─── 9. Bottom Action Bar ───
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (onRemoveFromBoard != null) {
                        TextButton(
                            onClick = { showRemoveConfirmDialog = true },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = tr("إزالة", "Remove"),
                                color = FplPink,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp
                            )
                        }
                    } else {
                        Spacer(modifier = Modifier.width(4.dp))
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedButton(
                            onClick = onShareCard,
                            enabled = !isSharingCard,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, FplCyan.copy(alpha = 0.65f)),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                        ) {
                            Text(
                                text = if (isSharingCard) tr("جاري...", "Sharing...") else tr("مشاركة", "Share"),
                                color = FplCyan,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.5.sp
                            )
                        }
                        Button(
                            onClick = onDismiss,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = FplGreen,
                                contentColor = Color(0xFF052113)
                            ),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)
                        ) {
                            Text(
                                text = tr("إغلاق", "Close"),
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 12.5.sp
                            )
                        }
                    }
                }
            }
        }
    }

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

    // Invisible share card layer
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
private fun PlayerBentoKpi(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(FplDarkBg.copy(alpha = 0.72f))
            .border(1.dp, accent.copy(alpha = 0.25f), RoundedCornerShape(14.dp))
            .padding(horizontal = 8.dp, vertical = 9.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            text = label,
            color = FplText.copy(alpha = 0.6f),
            fontSize = 9.5.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1
        )
        Text(
            text = value,
            color = accent,
            fontSize = 15.sp,
            fontWeight = FontWeight.Black,
            maxLines = 1
        )
    }
}
