package com.example.fawrikapl.features.boards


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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.fawrikapl.core.designsystem.PlayerListItem
import com.example.fawrikapl.core.designsystem.TeamKitIcon
import com.example.fawrikapl.core.model.PlayerBoardDto
import com.example.fawrikapl.core.model.PlayerDto
import com.example.fawrikapl.core.model.TeamDto
import com.example.fawrikapl.ui.theme.FplCyan
import com.example.fawrikapl.ui.theme.FplDarkBg
import com.example.fawrikapl.ui.theme.FplGreen
import com.example.fawrikapl.ui.theme.FplPink
import com.example.fawrikapl.ui.theme.FplPurple
import com.example.fawrikapl.ui.theme.FplSurface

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
    onPlayerClick: (PlayerDto) -> Unit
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
            onRemovePlayer = { playerId -> onTogglePlayerInBoard(activeBoard.id, playerId) },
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

    // الشاشة الرئيسية للمجموعات (مطابقة للصورة)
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
                text = "Your boards",
                color = Color.White,
                fontSize = 22.sp,
                fontWeight = FontWeight.ExtraBold
            )
            Text(
                text = "${boards.size} groups",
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

            // بطاقة (+ New) ذات الإطار المتقطع مثل الصورة تماماً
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
                Text("Create New Board", color = Color.White, fontWeight = FontWeight.ExtraBold)
            },
            text = {
                OutlinedTextField(
                    value = newBoardName,
                    onValueChange = { newBoardName = it },
                    placeholder = { Text("Name of board", color = Color.White.copy(alpha = 0.4f)) },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White,
                        focusedBorderColor = FplGreen,
                        unfocusedBorderColor = Color.White.copy(alpha = 0.3f)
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
                    Text("Create", color = FplGreen, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showCreateDialog = false }) {
                    Text("Cancel", color = Color.White.copy(alpha = 0.7f))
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
        // المربع الكبير للحافظة
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(0.92f)
                .clip(RoundedCornerShape(28.dp))
                .background(FplSurface)
                .border(1.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(28.dp))
                .padding(12.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // الصف الأول (مربعان)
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
                // الصف الثاني (مربعان)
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
            color = Color.White,
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = "$totalCount players",
            color = Color.White.copy(alpha = 0.5f),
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
                // عرض صورة تيشيرت النادي بدلاً من المربع الملون
                TeamKitIcon(
                    teamCode = team?.code,
                    teamShort = teamShort,
                    isGoalkeeper = player.position == 1,
                    modifier = Modifier.size(38.dp)
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = player.name,
                    color = Color.White,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center
                )
            }
        } else {
            // خانة فارغة أنيقة إذا كان عدد اللاعبين أقل من 4
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.08f))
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
            // رسم الإطار المتقطع الداخلي كما في الصورة
            Canvas(modifier = Modifier.fillMaxSize()) {
                val stroke = Stroke(
                    width = 3.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(18f, 14f), 0f)
                )
                drawRoundRect(
                    color = Color.White.copy(alpha = 0.35f),
                    cornerRadius = CornerRadius(20.dp.toPx(), 20.dp.toPx()),
                    style = stroke
                )
            }

            Icon(
                imageVector = Icons.Default.Add,
                contentDescription = "New Board",
                tint = Color.White.copy(alpha = 0.85f),
                modifier = Modifier.size(36.dp)
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = "New",
            color = Color.White,
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = "Create board",
            color = Color.White.copy(alpha = 0.5f),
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
    onRemovePlayer: (Int) -> Unit,
    onToggleFav: (Int) -> Unit,
    onPlayerClick: (PlayerDto) -> Unit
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
                    Icon(Icons.Default.ArrowBack, contentDescription = "Back", tint = FplGreen)
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text = board.name,
                        color = Color.White,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 18.sp
                    )
                    Text(
                        text = "${boardPlayers.size} players in board",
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
                    Icon(Icons.Default.Add, contentDescription = "Add Players", tint = FplPurple)
                }

                // إخفاء زر الحذف إذا كانت هذه هي مجموعة المفضلة الأساسية
                if (board.id != "board_favorites") {
                    IconButton(
                        onClick = onDeleteBoard,
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(FplSurface)
                    ) {
                        Icon(Icons.Default.Delete, contentDescription = "Delete Board", tint = FplPink)
                    }
                }
            }        }

        Spacer(modifier = Modifier.height(8.dp))

        if (boardPlayers.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "This board is empty",
                        color = Color.White.copy(alpha = 0.7f),
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Tap the + button above or add players from Market",
                        color = Color.White.copy(alpha = 0.5f),
                        fontSize = 13.sp
                    )
                }
            }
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
                        teamCode = team?.code, // <-- تمرير كود الفريق لعرض التيشيرت
                        onClick = { onPlayerClick(player) }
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
            Text("Add to ${board.name}", color = Color.White, fontWeight = FontWeight.ExtraBold)
        },
        text = {
            Column(modifier = Modifier.height(380.dp)) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("Search player...", color = Color.White.copy(alpha = 0.5f)) },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = FplGreen) },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White,
                        focusedBorderColor = FplGreen,
                        unfocusedBorderColor = Color.White.copy(alpha = 0.2f)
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
                                // صورة تيشيرت النادي بجانب اسم اللاعب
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
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp
                                    )
                                    Text(
                                        text = "${team?.shortName ?: "PL"} • ${player.positionName} • £${player.price}m",
                                        color = Color.White.copy(alpha = 0.6f),
                                        fontSize = 11.sp
                                    )
                                }
                            }
                            Text(
                                text = if (isAdded) "Added ✓" else "+ Add",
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
                Text("Done", color = FplGreen, fontWeight = FontWeight.Bold)
            }
        }
    )
}