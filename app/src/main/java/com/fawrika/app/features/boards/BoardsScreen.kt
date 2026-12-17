// ==========================================
// File: BoardsScreen.kt
// ==========================================

package com.fawrika.app.features.boards

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fawrika.app.core.designsystem.EmptyState
import com.fawrika.app.core.designsystem.PlayerListItem
import com.fawrika.app.core.designsystem.TeamKitIcon
import com.fawrika.app.core.designsystem.bottomBarContentPadding
import com.fawrika.app.core.localization.tr
import com.fawrika.app.core.model.FAVORITES_BOARD_ID
import com.fawrika.app.core.model.PlayerBoardDto
import com.fawrika.app.core.model.PlayerDto
import com.fawrika.app.core.model.TeamDto
import com.fawrika.app.core.designsystem.FplCyan
import com.fawrika.app.core.designsystem.FplDarkBg
import com.fawrika.app.core.designsystem.FplGreen
import com.fawrika.app.core.designsystem.FplPink
import com.fawrika.app.core.designsystem.FplPurple
import com.fawrika.app.core.designsystem.FplSurface
import com.fawrika.app.core.designsystem.FplText

@Composable
fun BoardsScreen(
    boards: List<PlayerBoardDto>,
    players: List<PlayerDto>,
    teamsMap: Map<Int, TeamDto>,
    favoriteIds: Set<Int>,
    onToggleFav: (Int) -> Unit,
    onCreateBoard: (String) -> Unit,
    onDeleteBoard: (String) -> Unit,
    onTogglePlayerInBoard: (String, Int) -> Unit,
    onPlayerClick: (PlayerDto, String?) -> Unit
) {
    val playersById = remember(players) { players.associateBy { it.id } }
    var selectedBoardId by remember { mutableStateOf<String?>(null) }
    var showCreateDialog by remember { mutableStateOf(false) }
    var showAddPlayersModal by remember { mutableStateOf(false) }
    var newBoardName by remember { mutableStateOf("") }

    val activeBoard = boards.find { it.id == selectedBoardId }

    // إذا كان المستخدم داخل مجموعة معينة، نعرض محتوى المجموعة
    if (activeBoard != null) {
        BackHandler { selectedBoardId = null }

        BoardDetailView(
            board = activeBoard,
            playersById = playersById,
            teamsMap = teamsMap,
            favoriteIds = favoriteIds,
            onBack = { selectedBoardId = null },
            onDeleteBoard = {
                onDeleteBoard(activeBoard.id)
                selectedBoardId = null
            },
            onOpenAddPlayers = { showAddPlayersModal = true },
            onToggleFav = onToggleFav,
            onPlayerClick = onPlayerClick
        )

        if (showAddPlayersModal) {
            AddPlayersToBoardDialog(
                board = activeBoard,
                allPlayers = players,
                teamsMap = teamsMap,
                onTogglePlayer = { playerId -> onTogglePlayerInBoard(activeBoard.id, playerId) },
                onDismiss = { showAddPlayersModal = false }
            )
        }
        return
    }

    // الشاشة الرئيسية للمجموعات
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = tr("قوائمك", "Your boards"),
                color = FplText,
                fontSize = 22.sp,
                fontWeight = FontWeight.ExtraBold
            )
            Text(
                text = tr("${boards.size} قوائم", "${boards.size} groups"),
                color = FplCyan,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold
            )
        }

        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(top = 8.dp, bottom = bottomBarContentPadding()),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            items(boards, key = { it.id }) { board ->
                val previewPlayers = board.playerIds.mapNotNull { playersById[it] }.take(4)
                BoardGridCard(
                    title = board.name,
                    totalCount = board.playerIds.size,
                    previewPlayers = previewPlayers,
                    teamsMap = teamsMap,
                    onClick = { selectedBoardId = board.id }
                )
            }

            // بطاقة (+ New) ذات الإطار المتقطع
            item {
                NewBoardDashedCard(onClick = {
                    newBoardName = ""
                    showCreateDialog = true
                })
            }
        }
    }

    // نافذة إنشاء مجموعة جديدة
    if (showCreateDialog) {
        AlertDialog(
            onDismissRequest = { showCreateDialog = false },
            containerColor = FplSurface,
            title = {
                Text(tr("إنشاء قائمة جديدة", "Create New Board"), color = FplText, fontWeight = FontWeight.ExtraBold)
            },
            text = {
                OutlinedTextField(
                    value = newBoardName,
                    onValueChange = { newBoardName = it },
                    placeholder = { Text(tr("اسم القائمة", "Name of board"), color = FplText.copy(alpha = 0.4f)) },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = FplText,
                        unfocusedTextColor = FplText,
                        focusedBorderColor = FplGreen,
                        unfocusedBorderColor = FplText.copy(alpha = 0.3f)
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (newBoardName.isNotBlank()) {
                            onCreateBoard(newBoardName.trim())
                            showCreateDialog = false
                        }
                    }
                ) {
                    Text(tr("إنشاء", "Create"), color = FplGreen, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showCreateDialog = false }) {
                    Text(tr("إلغاء", "Cancel"), color = FplText.copy(alpha = 0.7f))
                }
            }
        )
    }
}

@Composable
private fun BoardGridCard(
    title: String,
    totalCount: Int,
    previewPlayers: List<PlayerDto>,
    teamsMap: Map<Int, TeamDto>,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(0.92f)
                .clip(RoundedCornerShape(28.dp))
                .background(FplSurface)
                .border(1.dp, FplText.copy(alpha = 0.08f), RoundedCornerShape(28.dp))
                .padding(12.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    MiniPlayerSlot(
                        player = previewPlayers.getOrNull(0),
                        teamsMap = teamsMap,
                        modifier = Modifier.weight(1f)
                    )
                    MiniPlayerSlot(
                        player = previewPlayers.getOrNull(1),
                        teamsMap = teamsMap,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    MiniPlayerSlot(
                        player = previewPlayers.getOrNull(2),
                        teamsMap = teamsMap,
                        modifier = Modifier.weight(1f)
                    )
                    MiniPlayerSlot(
                        player = previewPlayers.getOrNull(3),
                        teamsMap = teamsMap,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = title,
            color = FplText,
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = tr("$totalCount لاعب", "$totalCount players"),
            color = FplText.copy(alpha = 0.5f),
            fontSize = 11.sp
        )
    }
}

@Composable
private fun MiniPlayerSlot(
    player: PlayerDto?,
    teamsMap: Map<Int, TeamDto>,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(16.dp))
            .background(FplDarkBg.copy(alpha = 0.7f)),
        contentAlignment = Alignment.Center
    ) {
        if (player != null) {
            val team = teamsMap[player.teamId]
            val teamShort = team?.shortName ?: "PL"

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
                modifier = Modifier.padding(4.dp)
            ) {
                TeamKitIcon(
                    teamCode = team?.code,
                    teamShort = teamShort,
                    isGoalkeeper = player.position == 1,
                    modifier = Modifier.size(38.dp)
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = player.name,
                    color = FplText,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center
                )
            }
        } else {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(FplText.copy(alpha = 0.08f))
            )
        }
    }
}

@Composable
private fun NewBoardDashedCard(onClick: () -> Unit) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(0.92f)
                .clip(RoundedCornerShape(28.dp))
                .background(FplSurface.copy(alpha = 0.6f))
                .padding(14.dp),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val stroke = Stroke(
                    width = 3.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(18f, 14f), 0f)
                )
                drawRoundRect(
                    color = FplText.copy(alpha = 0.35f),
                    cornerRadius = CornerRadius(20.dp.toPx(), 20.dp.toPx()),
                    style = stroke
                )
            }

            Icon(
                imageVector = Icons.Default.Add,
                contentDescription = tr("قائمة جديدة", "New Board"),
                tint = FplText.copy(alpha = 0.85f),
                modifier = Modifier.size(36.dp)
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = tr("جديدة", "New"),
            color = FplText,
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = tr("إنشاء قائمة", "Create board"),
            color = FplText.copy(alpha = 0.5f),
            fontSize = 11.sp
        )
    }
}

@Composable
private fun BoardDetailView(
    board: PlayerBoardDto,
    playersById: Map<Int, PlayerDto>,
    teamsMap: Map<Int, TeamDto>,
    favoriteIds: Set<Int>,
    onBack: () -> Unit,
    onDeleteBoard: () -> Unit,
    onOpenAddPlayers: () -> Unit,
    onPlayerClick: (PlayerDto, String?) -> Unit,
    onToggleFav: (Int) -> Unit,
) {
    val boardPlayers = board.playerIds.mapNotNull { playersById[it] }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(FplSurface)
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = tr("رجوع", "Back"), tint = FplGreen)
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text = board.name,
                        color = FplText,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 18.sp
                    )
                    Text(
                        text = tr("${boardPlayers.size} لاعب في القائمة", "${boardPlayers.size} players in board"),
                        color = FplCyan,
                        fontSize = 12.sp
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                IconButton(
                    onClick = onOpenAddPlayers,
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(FplGreen)
                ) {
                    Icon(Icons.Default.Add, contentDescription = tr("إضافة لاعبين", "Add Players"), tint = FplPurple)
                }

                // إخفاء زر الحذف إذا كانت هذه هي مجموعة المفضلة الأساسية
                if (board.id != FAVORITES_BOARD_ID) {
                    IconButton(
                        onClick = onDeleteBoard,
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(FplSurface)
                    ) {
                        Icon(Icons.Default.Delete, contentDescription = tr("حذف القائمة", "Delete Board"), tint = FplPink)
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        if (boardPlayers.isEmpty()) {
            EmptyState(
                icon = Icons.Default.Folder,
                title = tr("هذه القائمة فارغة", "This board is empty"),
                subtitle = tr("اضغط على زر + بالأعلى أو أضف لاعبين من السوق", "Tap the + button above or add players from Market")
            )
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(bottom = bottomBarContentPadding())
            ) {
                items(boardPlayers, key = { it.id }) { player ->
                    val team = teamsMap[player.teamId]
                    PlayerListItem(
                        player = player,
                        teamName = team?.name ?: "PL",
                        teamCode = team?.code,
                        onClick = { onPlayerClick(player, board.id) }
                    )
                }
            }
        }
    }
}

@Composable
private fun AddPlayersToBoardDialog(
    board: PlayerBoardDto,
    allPlayers: List<PlayerDto>,
    teamsMap: Map<Int, TeamDto>,
    onTogglePlayer: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    var query by remember { mutableStateOf("") }

    val filtered = remember(allPlayers, query) {
        if (query.isBlank()) allPlayers.take(40)
        else allPlayers.filter { it.name.contains(query, ignoreCase = true) }.take(40)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = FplSurface,
        title = {
            Text(tr("إضافة إلى ${board.name}", "Add to ${board.name}"), color = FplText, fontWeight = FontWeight.ExtraBold)
        },
        text = {
            Column(modifier = Modifier.height(380.dp)) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text(tr("ابحث عن لاعب...", "Search player..."), color = FplText.copy(alpha = 0.5f)) },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = FplGreen) },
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
                LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(filtered, key = { it.id }) { player ->
                        val isAdded = board.playerIds.contains(player.id)
                        val team = teamsMap[player.teamId]

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(
                                    if (isAdded) FplGreen.copy(alpha = 0.15f)
                                    else FplDarkBg.copy(alpha = 0.5f)
                                )
                                .clickable { onTogglePlayer(player.id) }
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                TeamKitIcon(
                                    teamCode = team?.code,
                                    teamShort = team?.shortName ?: "PL",
                                    isGoalkeeper = player.position == 1,
                                    modifier = Modifier.size(36.dp)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = player.name,
                                        color = FplText,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp
                                    )
                                    Text(
                                        text = "${team?.shortName ?: "PL"} • ${player.positionName} • £${player.price}m",
                                        color = FplText.copy(alpha = 0.6f),
                                        fontSize = 11.sp
                                    )
                                }
                            }
                            Text(
                                text = if (isAdded) tr("تمت الإضافة ✓", "Added ✓") else tr("+ إضافة", "+ Add"),
                                color = if (isAdded) FplGreen else FplCyan,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 12.sp
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(tr("تم", "Done"), color = FplGreen, fontWeight = FontWeight.Bold)
            }
        }
    )
}
