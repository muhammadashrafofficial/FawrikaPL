package com.example.fawrikapl.features.draft

import android.content.Context
import android.widget.Toast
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SportsSoccer
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.SwapCalls
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.fawrikapl.core.designsystem.TeamKitIcon
import com.example.fawrikapl.core.model.FixtureDto
import com.example.fawrikapl.core.model.MatchStatus
import com.example.fawrikapl.core.model.PlayerDto
import com.example.fawrikapl.core.model.TeamDto
import com.example.fawrikapl.core.network.FplNativeNetwork
import com.example.fawrikapl.ui.theme.FplCyan
import com.example.fawrikapl.ui.theme.FplDarkBg
import com.example.fawrikapl.ui.theme.FplGreen
import com.example.fawrikapl.ui.theme.FplOrange
import com.example.fawrikapl.ui.theme.FplPink
import com.example.fawrikapl.ui.theme.FplPurple
import com.example.fawrikapl.ui.theme.FplSurface
import com.example.fawrikapl.ui.theme.Pink40
import java.util.Locale

private const val MAX_BUDGET = 100.0

private val DEFAULT_SLOT_POSITIONS = listOf(
    1, // 0: GK أساسي
    2, 2, 2, 2, // 1..4: DEF
    3, 3, 3, 3, // 5..8: MID
    4, 4, // 9..10: FWD
    1, // 11: GK دكة
    2, 3, 4 // 12..14: 3 بدلاء
)

@Composable
fun PitchDraftScreen(
    players: List<PlayerDto>,
    teamsMap: Map<Int, TeamDto>,
    currentGwId: Int = 1,
    teamStatuses: Map<Int, MatchStatus> = emptyMap(),
    upcomingFixtures: List<FixtureDto> = emptyList(),
    onLockNavigationChange: (Boolean, String?) -> Unit = { _, _ -> },
    onPlayerDetailsClick: (PlayerDto) -> Unit = {}
) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("fawrika_draft_prefs", Context.MODE_PRIVATE) }
    val playersById = remember(players) { players.associateBy { it.id } }

    var statsDialogPlayer by remember { mutableStateOf<PlayerDto?>(null) }
    // أسماء اللاعبين المحفوظة: بنقارنها عند التحميل لأن IDs اللاعبين بتتغير كل موسم
    val savedNames = remember { prefs.getString("draft_names_v1", null)?.split("|") }

    val slotPositions = remember {
        mutableStateListOf<Int>().apply {
            val savedPos = prefs.getString("draft_positions_v2", null)
            if (!savedPos.isNullOrBlank()) {
                val parts = savedPos.split(",")
                for (i in 0 until 15) {
                    add(parts.getOrNull(i)?.toIntOrNull() ?: DEFAULT_SLOT_POSITIONS[i])
                }
            } else {
                addAll(DEFAULT_SLOT_POSITIONS)
            }
        }
    }

    // 15 خانة للاعبين (مع التحقق من أن اللاعب المحفوظ لسه نفس اللاعب ونفس المركز)
    val slotPlayerIds = remember {
        mutableStateListOf<Int?>().apply {
            val saved = prefs.getString("draft_slots_v2", null)
            if (!saved.isNullOrBlank()) {
                val parts = saved.split(",")
                for (i in 0 until 15) {
                    val id = parts.getOrNull(i)?.toIntOrNull()
                    val p = id?.let { playersById[it] }
                    val nameOk = savedNames == null ||
                            savedNames.getOrNull(i).isNullOrBlank() ||
                            savedNames[i] == p?.name
                    val valid = players.isEmpty() ||
                            (p != null && p.position == slotPositions[i] && nameOk)
                    add(if (valid) id else null)
                }
            } else {
                repeat(15) { add(null) }
            }
        }
    }

    var captainId by remember {
        mutableStateOf(prefs.getInt("draft_captain", -1).takeIf { it != -1 })
    }
    var viceCaptainId by remember {
        mutableStateOf(prefs.getInt("draft_vice", -1).takeIf { it != -1 })
    }

    var targetGwId by remember {
        mutableIntStateOf(prefs.getInt("draft_target_gw", currentGwId + 1))
    }

    var hasUnsavedChanges by remember { mutableStateOf(false) }
    var validationDialogErrors by remember { mutableStateOf<List<String>?>(null) }

    var previewCurrentGwPoints by remember { mutableStateOf(false) }
    var swapSourceIndex by remember { mutableStateOf<Int?>(null) }
    var activeSlotIndex by remember { mutableStateOf<Int?>(null) }
    var showPickerDialog by remember { mutableStateOf(false) }

    val starterPlayers = (0..10).mapNotNull { idx -> slotPlayerIds[idx]?.let { playersById[it] } }
    val benchPlayers = (11..14).mapNotNull { idx -> slotPlayerIds[idx]?.let { playersById[it] } }
    val allSelectedPlayers = starterPlayers + benchPlayers

    val totalSquadCost = allSelectedPlayers.sumOf { it.price }
    val remainingBank = (MAX_BUDGET - totalSquadCost).coerceAtLeast(-99.0)

    val starterIds = (0..10).mapNotNull { slotPlayerIds[it] }.toSet()
    val hasValidCaptain = captainId != null && starterIds.contains(captainId)
    val hasValidViceCaptain = viceCaptainId != null && starterIds.contains(viceCaptainId) && viceCaptainId != captainId

    val missingPitchCount = (0..10).count { slotPlayerIds[it] == null }
    val missingBenchCount = (11..14).count { slotPlayerIds[it] == null }
    val isTeamCompletelyEmpty = allSelectedPlayers.isEmpty()

    fun persistDraft() {
        prefs.edit()
            .putString("draft_slots_v2", slotPlayerIds.joinToString(",") { it?.toString() ?: "" })
            .putString("draft_positions_v2", slotPositions.joinToString(","))
            .putString(
                "draft_names_v1",
                slotPlayerIds.joinToString("|") { id -> id?.let { playersById[it]?.name } ?: "" }
            )
            .putInt("draft_captain", captainId ?: -1)
            .putInt("draft_vice", viceCaptainId ?: -1)
            .putInt("draft_target_gw", targetGwId)
            .apply()
    }

    // حفظ تلقائي لأي تقدم (حتى لو التشكيلة لسه ناقصة) بدل حبس المستخدم في الشاشة
    LaunchedEffect(
        slotPlayerIds.toList(),
        slotPositions.toList(),
        captainId,
        viceCaptainId,
        targetGwId
    ) {
        if (players.isNotEmpty()) persistDraft()
    }

    fun getValidationErrors(): List<String> {
        val errors = mutableListOf<String>()
        if (missingPitchCount > 0) {
            errors.add("• ينقصك $missingPitchCount لاعب في التشكيلة الأساسية (الملعب).")
        }
        if (missingBenchCount > 0) {
            errors.add("• ينقصك $missingBenchCount لاعب في دكة البدلاء (Bench).")
        }
        if (!hasValidCaptain) {
            errors.add("• Select Captain (C)")
        }
        if (!hasValidViceCaptain) {
            errors.add("• Select Vice (V)")
        }
        if (totalSquadCost > MAX_BUDGET + 0.001) {
            errors.add("• Exceeded 100.0m budget.")
        }
        val exceededTeam = allSelectedPlayers.groupingBy { it.teamId }.eachCount().entries.find { it.value > 3 }
        if (exceededTeam != null) {
            val teamName = teamsMap[exceededTeam.key]?.shortName ?: "Club"
            errors.add("• Max 3 players allowed from $teamName.")
        }
        return errors
    }

    val currentErrors = getValidationErrors()
    val isSquadComplete = !isTeamCompletelyEmpty && currentErrors.isEmpty()

    // لم يعد هناك قفل للخروج: التقدم بيتحفظ تلقائياً، والتحقق الكامل يحصل عند زر Save Team
    val shouldLockExit = false

    val lockReasonMessage = remember(currentErrors, hasUnsavedChanges, isTeamCompletelyEmpty) {
        when {
            isTeamCompletelyEmpty -> null
            currentErrors.isNotEmpty() -> (listOf("لا يمكن الخروج قبل إكمال التشكيلة:") + currentErrors).joinToString("\n")
            hasUnsavedChanges -> "لديك تعديلات غير محفوظة! اضغط على زر (Save Team) أولاً لحفظ تشكيلتك قبل الخروج."
            else -> null
        }
    }

    LaunchedEffect(shouldLockExit, lockReasonMessage) {
        onLockNavigationChange(shouldLockExit, lockReasonMessage)
    }

    BackHandler(enabled = shouldLockExit) {
        if (currentErrors.isNotEmpty()) {
            validationDialogErrors = currentErrors
        } else if (hasUnsavedChanges) {
            validationDialogErrors = listOf("• قمت بتعديل التشكيلة، يرجى الضغط على زر (Save Team) لحفظ الفريق أولاً.")
        }
    }

    fun attemptSaveSquad() {
        val errors = getValidationErrors()
        if (errors.isNotEmpty()) {
            validationDialogErrors = errors
            return
        }

        persistDraft()
        hasUnsavedChanges = false
        Toast.makeText(context, "Saved Squad GW$targetGwId!", Toast.LENGTH_SHORT).show()
    }

    fun canSwapSlots(indexA: Int, indexB: Int): Boolean {
        if (indexA == indexB) return false
        val posA = slotPositions[indexA]
        val posB = slotPositions[indexB]

        if (posA == 1 || posB == 1) return posA == 1 && posB == 1

        val aInPitch = indexA in 0..10
        val bInPitch = indexB in 0..10
        if (aInPitch == bInPitch || posA == posB) return true

        val tempPositions = slotPositions.toMutableList()
        tempPositions[indexA] = posB
        tempPositions[indexB] = posA

        val pitchPositions = tempPositions.subList(0, 11)
        val defCount = pitchPositions.count { it == 2 }
        val midCount = pitchPositions.count { it == 3 }
        val fwdCount = pitchPositions.count { it == 4 }

        return defCount in 3..5 && midCount in 2..5 && fwdCount in 1..3
    }

    fun performSwap(indexA: Int, indexB: Int) {
        if (!canSwapSlots(indexA, indexB)) {
            Toast.makeText(
                context,
                "لا يمكن إجراء هذا التبديل! يجب وجود حارس، وعلى الأقل 3 مدافعين ومهاجم واحد في الملعب.",
                Toast.LENGTH_SHORT
            ).show()
            swapSourceIndex = null
            return
        }

        val tempPlayer = slotPlayerIds[indexA]
        slotPlayerIds[indexA] = slotPlayerIds[indexB]
        slotPlayerIds[indexB] = tempPlayer

        val tempPos = slotPositions[indexA]
        slotPositions[indexA] = slotPositions[indexB]
        slotPositions[indexB] = tempPos

        val newPlayerAtA = slotPlayerIds[indexA]
        val newPlayerAtB = slotPlayerIds[indexB]

        if (indexB in 11..14 && newPlayerAtB != null) {
            if (newPlayerAtB == captainId) captainId = newPlayerAtA
            if (newPlayerAtB == viceCaptainId) viceCaptainId = newPlayerAtA
        } else if (indexA in 11..14 && newPlayerAtA != null) {
            if (newPlayerAtA == captainId) captainId = newPlayerAtB
            if (newPlayerAtA == viceCaptainId) viceCaptainId = newPlayerAtB
        }

        hasUnsavedChanges = true
        swapSourceIndex = null
    }

    val shouldCountPoints = currentGwId >= targetGwId || previewCurrentGwPoints

    fun getPlayerPoints(player: PlayerDto): Int {
        return if (shouldCountPoints) player.gwPoints else 0
    }

    val predictedStarterPoints = starterPlayers.sumOf { player ->
        val pts = getPlayerPoints(player)
        if (player.id == captainId) pts * 2 else pts
    }

    val predictedBenchPoints = benchPlayers.sumOf { player ->
        getPlayerPoints(player)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .padding(bottom = bottomBarContentPadding())
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "ع النجيله",
                    color = Color.White,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    text = when {
                        swapSourceIndex != null -> "Select other player..."
                        currentErrors.isNotEmpty() -> "Complete squad (15 players + C & V)"
                        hasUnsavedChanges -> "Squad complete! Press Save Team"
                        else -> "The squad is saved ✅"
                    },
                    color = when {
                        swapSourceIndex != null -> FplOrange
                        currentErrors.isNotEmpty() -> FplPink
                        hasUnsavedChanges -> FplCyan
                        else -> FplGreen
                    },
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (isSquadComplete && hasUnsavedChanges) {
                    Button(
                        onClick = { attemptSaveSquad() },
                        colors = ButtonDefaults.buttonColors(containerColor = FplGreen),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = null,
                            tint = FplPurple,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Save Team",
                            color = FplPurple,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 14.sp
                        )
                    }
                }

                IconButton(
                    onClick = {
                        for (i in 0 until 15) {
                            slotPlayerIds[i] = null
                            slotPositions[i] = DEFAULT_SLOT_POSITIONS[i]
                        }
                        captainId = null
                        viceCaptainId = null
                        swapSourceIndex = null
                        targetGwId = currentGwId + 1
                        hasUnsavedChanges = false
                        prefs.edit().clear().apply()
                        Toast.makeText(context, "تم تفريغ التشكيلة بالكامل", Toast.LENGTH_SHORT).show()
                    },
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(FplSurface)
                ) {
                    Icon(
                        imageVector = Icons.Default.Refresh,
                        contentDescription = "Reset Squad",
                        tint = FplPink
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        if (!isTeamCompletelyEmpty && (currentErrors.isNotEmpty() || hasUnsavedChanges)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(
                        if (currentErrors.isNotEmpty()) FplPink.copy(alpha = 0.15f) else FplCyan.copy(
                            alpha = 0.15f
                        )
                    )
                    .border(
                        1.dp,
                        if (currentErrors.isNotEmpty()) FplPink.copy(alpha = 0.6f) else FplCyan.copy(
                            alpha = 0.6f
                        ),
                        RoundedCornerShape(12.dp)
                    )
                    .clickable {
                        if (currentErrors.isNotEmpty()) validationDialogErrors = currentErrors
                        else attemptSaveSquad()
                    }
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                val statusSummary = buildString {
                    val parts = mutableListOf<String>()
                    if (missingPitchCount > 0) parts.add("The field is missing $missingPitchCount")
                    if (missingBenchCount > 0) parts.add("The bench is missing $missingBenchCount")
                    if (!hasValidCaptain) parts.add("Select captain (C)")
                    if (!hasValidViceCaptain) parts.add("Select Vice (V)")
                    if (parts.isEmpty() && hasUnsavedChanges) parts.add("Press Save Team above to save")
                    append(parts.joinToString(" • "))
                }
                Text(
                    text = statusSummary,
                    color = if (currentErrors.isNotEmpty()) FplPink else FplCyan,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = FplSurface)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.horizontalGradient(
                            listOf(Pink40.copy(alpha = 0.85f), FplPurple)
                        )
                    )
                    .padding(vertical = 14.dp, horizontal = 12.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                DraftStatColumn(
                    label = "GW$targetGwId Points",
                    value = "$predictedStarterPoints",
                    highlight = true
                )

                VerticalDividerBox()

                DraftStatColumn(
                    label = "Bench Pts",
                    value = "$predictedBenchPoints"
                )

                VerticalDividerBox()

                DraftStatColumn(
                    label = "Squad Cost",
                    value = "£${String.format(Locale.US, "%.1f", totalSquadCost)}m",
                    valueColor = if (totalSquadCost > MAX_BUDGET) FplPink else Color.White
                )

                VerticalDividerBox()

                DraftStatColumn(
                    label = "In Bank",
                    value = "£${String.format(Locale.US, "%.1f", remainingBank)}m",
                    valueColor = if (remainingBank < 0) FplPink else FplCyan
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(FplSurface)
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(8.dp))
                    .background(if (!previewCurrentGwPoints) FplGreen else Color.Transparent)
                    .clickable { previewCurrentGwPoints = false }
                    .padding(vertical = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Next round (GW$targetGwId)",
                    color = if (!previewCurrentGwPoints) FplPurple else Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp
                )
            }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(8.dp))
                    .background(if (previewCurrentGwPoints) FplCyan else Color.Transparent)
                    .clickable { previewCurrentGwPoints = true }
                    .padding(vertical = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Current round",
                    color = if (previewCurrentGwPoints) FplPurple else Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp
                )
            }
        }

        if (swapSourceIndex != null) {
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(FplOrange.copy(alpha = 0.2f))
                    .border(1.dp, FplOrange, RoundedCornerShape(12.dp))
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "اضغط على أي لاعب في الملعب أو الدكة لإتمام التبديل",
                    color = FplOrange,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Cancel",
                    color = Color.White,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.ExtraBold,
                    modifier = Modifier.clickable { swapSourceIndex = null }
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        val pitchIndices = (0..10).toList()
        val gkIndices = pitchIndices.filter { slotPositions[it] == 1 }
        val defIndices = pitchIndices.filter { slotPositions[it] == 2 }
        val midIndices = pitchIndices.filter { slotPositions[it] == 3 }
        val fwdIndices = pitchIndices.filter { slotPositions[it] == 4 }

        // رسم أرض الملعب
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(510.dp)
                .clip(RoundedCornerShape(24.dp))
                .background(Brush.verticalGradient(listOf(Color(0xFF0A7E46), Color(0xFF06552F))))
                .border(2.dp, Color.White.copy(alpha = 0.3f), RoundedCornerShape(24.dp))
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val strokeColor = Color.White.copy(alpha = 0.25f)
                val strokeWidth = 3f

                drawLine(strokeColor, Offset(0f, size.height / 2), Offset(size.width, size.height / 2), strokeWidth)
                drawCircle(strokeColor, 110f, Offset(size.width / 2, size.height / 2), style = Stroke(strokeWidth))

                val rectWidth = size.width * 0.56f
                val rectX = (size.width - rectWidth) / 2f

                drawRect(strokeColor, Offset(rectX, 0f), Size(rectWidth, 140f), style = Stroke(strokeWidth))
                drawRect(strokeColor, Offset(rectX, size.height - 140f), Size(rectWidth, 140f), style = Stroke(strokeWidth))
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(vertical = 14.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                DraftPitchRow(
                    slotIndices = gkIndices,
                    slotPositions = slotPositions,
                    slotPlayerIds = slotPlayerIds,
                    playersById = playersById,
                    teamsMap = teamsMap,
                    captainId = captainId,
                    viceCaptainId = viceCaptainId,
                    swapSourceIndex = swapSourceIndex,
                    getPoints = ::getPlayerPoints,
                    onSlotClick = { idx ->
                        if (swapSourceIndex != null) performSwap(swapSourceIndex!!, idx)
                        else activeSlotIndex = idx
                    }
                )
                DraftPitchRow(
                    slotIndices = defIndices,
                    slotPositions = slotPositions,
                    slotPlayerIds = slotPlayerIds,
                    playersById = playersById,
                    teamsMap = teamsMap,
                    captainId = captainId,
                    viceCaptainId = viceCaptainId,
                    swapSourceIndex = swapSourceIndex,
                    getPoints = ::getPlayerPoints,
                    onSlotClick = { idx ->
                        if (swapSourceIndex != null) performSwap(swapSourceIndex!!, idx)
                        else activeSlotIndex = idx
                    }
                )
                DraftPitchRow(
                    slotIndices = midIndices,
                    slotPositions = slotPositions,
                    slotPlayerIds = slotPlayerIds,
                    playersById = playersById,
                    teamsMap = teamsMap,
                    captainId = captainId,
                    viceCaptainId = viceCaptainId,
                    swapSourceIndex = swapSourceIndex,
                    getPoints = ::getPlayerPoints,
                    onSlotClick = { idx ->
                        if (swapSourceIndex != null) performSwap(swapSourceIndex!!, idx)
                        else activeSlotIndex = idx
                    }
                )
                DraftPitchRow(
                    slotIndices = fwdIndices,
                    slotPositions = slotPositions,
                    slotPlayerIds = slotPlayerIds,
                    playersById = playersById,
                    teamsMap = teamsMap,
                    captainId = captainId,
                    viceCaptainId = viceCaptainId,
                    swapSourceIndex = swapSourceIndex,
                    getPoints = ::getPlayerPoints,
                    onSlotClick = { idx ->
                        if (swapSourceIndex != null) performSwap(swapSourceIndex!!, idx)
                        else activeSlotIndex = idx
                    }
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // دكة البدلاء (Slots 11..14)
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = FplSurface)
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 8.dp, start = 4.dp, end = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Your Bench (${4 - missingBenchCount}/4)",
                        color = if (missingBenchCount == 0) FplGreen else FplPink,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                DraftPitchRow(
                    slotIndices = listOf(11, 12, 13, 14),
                    slotPositions = slotPositions,
                    slotPlayerIds = slotPlayerIds,
                    playersById = playersById,
                    teamsMap = teamsMap,
                    captainId = captainId,
                    viceCaptainId = viceCaptainId,
                    swapSourceIndex = swapSourceIndex,
                    getPoints = ::getPlayerPoints,
                    onSlotClick = { idx ->
                        if (swapSourceIndex != null) performSwap(swapSourceIndex!!, idx)
                        else activeSlotIndex = idx
                    }
                )
            }
        }
    }

    validationDialogErrors?.let { errorsList ->
        AlertDialog(
            onDismissRequest = { validationDialogErrors = null },
            containerColor = FplSurface,
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Warning, contentDescription = null, tint = FplPink)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "أكمل تشكيلتك أولاً",
                        color = Color.White,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 18.sp
                    )
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "لا يمكن حفظ التشكيلة أو مغادرة الملعب قبل استيفاء الشروط التالية:",
                        color = Color.White.copy(alpha = 0.8f),
                        fontSize = 13.sp
                    )
                    errorsList.forEach { err ->
                        Text(
                            text = err,
                            color = FplGreen,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = { validationDialogErrors = null },
                    colors = ButtonDefaults.buttonColors(containerColor = FplGreen)
                ) {
                    Text("حسناً، سأكملها الآن", color = FplPurple, fontWeight = FontWeight.ExtraBold)
                }
            }
        )
    }

    // نافذة الخيارات عند الضغط على خانة
    val currentIdx = activeSlotIndex
    if (currentIdx != null && !showPickerDialog) {
        val existingPlayerId = slotPlayerIds[currentIdx]
        val existingPlayer = existingPlayerId?.let { playersById[it] }
        val isBenchSlot = currentIdx >= 11

        if (existingPlayer == null) {
            LaunchedEffect(currentIdx) {
                showPickerDialog = true
            }
        } else {
            AlertDialog(
                onDismissRequest = { activeSlotIndex = null },
                containerColor = FplSurface,
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        val team = teamsMap[existingPlayer.teamId]
                        TeamKitIcon(
                            teamCode = team?.code,
                            teamShort = team?.shortName ?: "PL",
                            isGoalkeeper = existingPlayer.position == 1,
                            modifier = Modifier.size(38.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = existingPlayer.name,
                                color = Color.White,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 17.sp
                            )
                            Text(
                                text = "£${existingPlayer.price}m • ${existingPlayer.positionName}",
                                color = FplCyan,
                                fontSize = 12.sp
                            )
                        }
                    }
                },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = {
                                swapSourceIndex = currentIdx
                                activeSlotIndex = null
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = FplOrange),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Default.SwapVert, contentDescription = null, tint = Color.Black)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (isBenchSlot) "Substitute In" else "Substitute / Swap",
                                color = FplPurple,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        if (!isBenchSlot) {
                            Button(
                                onClick = {
                                    captainId = existingPlayer.id
                                    if (viceCaptainId == existingPlayer.id) viceCaptainId = null
                                    hasUnsavedChanges = true
                                    activeSlotIndex = null
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = FplGreen),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Default.Star, contentDescription = null, tint = Color.Black)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Captain (C) ×2", color = FplPurple, fontWeight = FontWeight.Bold)
                            }

                            Button(
                                onClick = {
                                    viceCaptainId = existingPlayer.id
                                    if (captainId == existingPlayer.id) captainId = null
                                    hasUnsavedChanges = true
                                    activeSlotIndex = null
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = FplGreen),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Default.SportsSoccer, contentDescription = null, tint = Color.Black)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Vice-Captain (V)", color = FplPurple, fontWeight = FontWeight.Bold)
                            }
                        }

                        Button(
                            onClick = { showPickerDialog = true },
                            colors = ButtonDefaults.buttonColors(containerColor = FplGreen),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Default.SwapCalls, contentDescription = null, tint = Color.Black)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Transfer / Replace", color = FplPurple, fontWeight = FontWeight.Bold)
                        }

                        Button(
                            onClick = {
                                val playerToOpen = existingPlayer
                                activeSlotIndex = null
                                statsDialogPlayer = playerToOpen
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = FplGreen),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Default.BarChart, contentDescription = null, tint = Color.Black)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Player Stats", color = FplPurple, fontWeight = FontWeight.Bold)
                        }

                        Button(
                            onClick = {
                                if (captainId == existingPlayer.id) captainId = null
                                if (viceCaptainId == existingPlayer.id) viceCaptainId = null
                                slotPlayerIds[currentIdx] = null
                                hasUnsavedChanges = true
                                activeSlotIndex = null
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = FplPink.copy(alpha = 0.2f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Default.Delete, contentDescription = null, tint = FplPink)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Remove from Squad", color = FplPink, fontWeight = FontWeight.Bold)
                        }
                    }
                },
                confirmButton = {
                    TextButton(onClick = { activeSlotIndex = null }) {
                        Text("Close", color = Color.White.copy(alpha = 0.7f))
                    }
                }
            )
        }
    }

    // استدعاء نافذة إحصائيات اللاعب مع شريط الـ FDR الملون
    statsDialogPlayer?.let { player ->
        val team = teamsMap[player.teamId]
        DraftPlayerStatsWithFdrDialog(
            player = player,
            team = team,
            teamsMap = teamsMap,
            upcomingFixtures = upcomingFixtures,
            onDismiss = { statsDialogPlayer = null }
        )
    }

    // نافذة اختيار اللاعب
    if (currentIdx != null && showPickerDialog) {
        val requiredPos = slotPositions[currentIdx]
        val currentOccupant = slotPlayerIds[currentIdx]?.let { playersById[it] }
        val maxAffordableForSlot = remainingBank + (currentOccupant?.price ?: 0.0)
        val alreadyChosenIds = slotPlayerIds.filterNotNull().toSet()

        val teamCounts = remember(slotPlayerIds.toList(), currentIdx, playersById) {
            slotPlayerIds
                .mapIndexedNotNull { index, playerId ->
                    if (index == currentIdx || playerId == null) null
                    else playersById[playerId]?.teamId
                }
                .groupingBy { it }
                .eachCount()
        }

        DraftPlayerPickerDialog(
            requiredPosition = requiredPos,
            maxAffordablePrice = maxAffordableForSlot,
            teamCounts = teamCounts,
            allPlayers = players,
            teamsMap = teamsMap,
            alreadySelectedIds = alreadyChosenIds,
            onSelectPlayer = { chosen ->
                slotPlayerIds[currentIdx] = chosen.id
                targetGwId = currentGwId + 1
                hasUnsavedChanges = true
                showPickerDialog = false
                activeSlotIndex = null
            },
            onDismiss = {
                showPickerDialog = false
                activeSlotIndex = null
            }
        )
    }
}

@Composable
private fun DraftPlayerStatsWithFdrDialog(
    player: PlayerDto,
    team: TeamDto?,
    teamsMap: Map<Int, TeamDto>,
    upcomingFixtures: List<FixtureDto>,
    onDismiss: () -> Unit
) {

    // جلب الـ 5 مباريات القادمة الحقيقية وصعوبتها الفعلية من جدول الدوري
    val upcomingFdrList = remember(player.teamId, upcomingFixtures, teamsMap) {
        FplNativeNetwork.getNextFixturesForTeam(
            teamId = player.teamId,
            allFixtures = upcomingFixtures,
            teamsMap = teamsMap,
            limit = 5
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = FplSurface,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                TeamKitIcon(
                    teamCode = team?.code,
                    teamShort = team?.shortName ?: "PL",
                    isGoalkeeper = player.position == 1,
                    modifier = Modifier.size(46.dp)
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text = player.name,
                        color = Color.White,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = "${team?.name ?: "Premier League"} • ${player.positionName} • £${player.price}m",
                        color = FplCyan,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (player.news.isNotBlank()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(FplPink.copy(alpha = 0.15f))
                            .border(1.dp, FplPink.copy(alpha = 0.5f), RoundedCornerShape(10.dp))
                            .padding(8.dp)
                    ) {
                        Text(
                            text = player.news,
                            color = FplPink,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                // الصف الأول: النقاط، الفورمة، الملكية
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(FplDarkBg.copy(alpha = 0.7f))
                        .padding(vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    StatMiniBox(label = "Total Pts", value = "${player.totalPoints}", highlight = true)
                    StatMiniBox(label = "GW Pts", value = "${player.gwPoints}")
                    StatMiniBox(label = "Form", value = player.form)
                    StatMiniBox(label = "Selected", value = "${player.ownership}%")
                }

                // الصف الثاني: الأهداف، الصناعة، البونص، الكلين شيت، الدقائق
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(FplPurple.copy(alpha = 0.45f))
                        .padding(vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    StatMiniBox(label = "Goals", value = "${player.goalsScored}")
                    StatMiniBox(label = "Assists", value = "${player.assists}")
                    StatMiniBox(label = "Bonus", value = "${player.bonus}")
                    StatMiniBox(label = "CS", value = "${player.cleanSheets}")
                    StatMiniBox(label = "Mins", value = "${player.minutes}")
                }

                if (upcomingFdrList.isNotEmpty()) {
                    HorizontalDivider(color = Color.White.copy(alpha = 0.1f))

                    Text(
                        text = "Upcoming Fixtures (FDR)",
                        color = Color.White,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.ExtraBold
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        upcomingFdrList.forEach { fix ->
                            val fdrBg = when (fix.difficulty) {
                                1 -> Color(0xFF375523)
                                2 -> Color(0xFF01FC7A)
                                3 -> Color(0xFFE7E7E7)
                                4 -> Color(0xFFFF1751)
                                else -> Color(0xFF80072D)
                            }
                            val fdrTextCol = if (fix.difficulty == 2 || fix.difficulty == 3) Color.Black else Color.White

                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(fdrBg)
                                    .padding(vertical = 6.dp, horizontal = 2.dp)
                            ) {
                                Text(
                                    text = "GW${fix.event}",
                                    color = fdrTextCol.copy(alpha = 0.75f),
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "${fix.opponentShortName} (${if (fix.isHome) "H" else "A"})",
                                    color = fdrTextCol,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                colors = ButtonDefaults.buttonColors(containerColor = FplGreen)
            ) {
                Text("Close", color = FplPurple, fontWeight = FontWeight.ExtraBold)
            }
        }
    )
}
@Composable
private fun StatMiniBox(
    label: String,
    value: String,
    highlight: Boolean = false
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = label,
            color = Color.White.copy(alpha = 0.65f),
            fontSize = 10.sp
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = value,
            color = if (highlight) FplGreen else Color.White,
            fontSize = 14.sp,
            fontWeight = FontWeight.ExtraBold
        )
    }
}

@Composable
private fun DraftPitchRow(
    slotIndices: List<Int>,
    slotPositions: List<Int>,
    slotPlayerIds: List<Int?>,
    playersById: Map<Int, PlayerDto>,
    teamsMap: Map<Int, TeamDto>,
    captainId: Int?,
    viceCaptainId: Int?,
    swapSourceIndex: Int?,
    getPoints: (PlayerDto) -> Int,
    onSlotClick: (Int) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        slotIndices.forEach { slotIdx ->
            val player = slotPlayerIds.getOrNull(slotIdx)?.let { playersById[it] }
            val team = player?.let { teamsMap[it.teamId] }
            val pos = slotPositions.getOrNull(slotIdx) ?: 1
            val isBench = slotIdx >= 11

            // وضع كل لاعب داخل Box بـ weight(1f) يضمن أن الـ 5 لاعبين يأخذون نفس المساحة بالضبط
            Box(
                modifier = Modifier.weight(1f),
                contentAlignment = Alignment.Center
            ) {
                DraftPitchNode(
                    positionLabel = positionLabelOf(pos),
                    player = player,
                    teamShort = team?.shortName ?: "PL",
                    teamCode = team?.code,
                    isCaptain = player != null && player.id == captainId && !isBench,
                    isViceCaptain = player != null && player.id == viceCaptainId && !isBench,
                    isSwapSelected = swapSourceIndex == slotIdx,
                    points = player?.let { getPoints(it) } ?: 0,
                    isFiveInRow = slotIndices.size >= 5,
                    onClick = { onSlotClick(slotIdx) }
                )
            }
        }
    }
}

@Composable
private fun DraftPitchNode(
    positionLabel: String,
    player: PlayerDto?,
    teamShort: String,
    teamCode: Int?,
    isCaptain: Boolean,
    isViceCaptain: Boolean,
    isSwapSelected: Boolean,
    points: Int,
    isFiveInRow: Boolean = false,
    onClick: () -> Unit
) {
    val borderMod = if (isSwapSelected) {
        Modifier
            .border(2.dp, FplOrange, RoundedCornerShape(10.dp))
            .background(FplOrange.copy(alpha = 0.2f), RoundedCornerShape(10.dp))
    } else Modifier

    // لو الصف فيه 5 لاعبين يأخذ كل لاعب 62.dp بالتساوي، ولو 4 أو أقل يأخذ 70.dp
    val cardWidth = if (isFiveInRow) 62.dp else 70.dp

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .width(cardWidth)
            .then(borderMod)
            .clickable { onClick() }
            .padding(1.dp)
    ) {
        if (player == null) {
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
                        .border(1.5.dp, FplGreen.copy(alpha = 0.8f), RoundedCornerShape(10.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = "Add Player",
                        tint = FplGreen,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .offset(y = (-2).dp)
                    .clip(RoundedCornerShape(6.dp))
                    .border(0.5.dp, Color.Black.copy(alpha = 0.1f), RoundedCornerShape(6.dp))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color.White)
                        .padding(vertical = 2.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = positionLabel,
                        color = FplPurple,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0xFFF3EFF6))
                        .padding(vertical = 2.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "+ Add",
                        color = FplPurple.copy(alpha = 0.7f),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        } else {
            val displayedPoints = if (isCaptain) points * 2 else points

            // 1. المربع العلوي المقصوص خلف التيشيرت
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
                    teamShort = teamShort,
                    isGoalkeeper = player.position == 1,
                    modifier = Modifier
                        .size(54.dp)
                        .align(Alignment.BottomCenter)
                        .offset(y = 13.dp)
                )

                val badgeText = when {
                    isCaptain -> "C"
                    isViceCaptain -> "V"
                    else -> null
                }

                badgeText?.let { badge ->
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(3.dp)
                            .size(17.dp)
                            .clip(CircleShape)
                            .background( FplSurface),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = badge,
                            color = Color.White,
                            fontSize = 10.sp,
                            lineHeight = 9.sp,
                            fontWeight = FontWeight.ExtraBold,
                            textAlign = TextAlign.Center,
                            style = TextStyle(
                                platformStyle = PlatformTextStyle(
                                    includeFontPadding = false
                                )
                            ),
                            modifier = Modifier.offset(y = (-0.5).dp) // ضبط بصري دقيق في السنتر
                        )
                    }
                }
            }

            // 2. الكارت المزدوج السفلي (تم حذف .size(54.dp) التي كانت تصغر العرض!)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .offset(y = (-2).dp)
                    .clip(RoundedCornerShape(6.dp))
                    .border(0.5.dp, Color.Black.copy(alpha = 0.12f), RoundedCornerShape(6.dp))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(FplSurface)
                        .padding(horizontal = 2.dp, vertical = 1.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = player.name,
                        color = Color.White,
                        fontSize = if (isFiveInRow) 9.sp else 10.sp,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center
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
                        .background(if (isCaptain) Color(0xFFE7D2EE) else Color.White)
                        .padding(horizontal = 1.dp, vertical = 1.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "$displayedPoints pts • £${player.price}m",
                        color = Color(0xFF25082B),
                        fontSize = if (isFiveInRow) 8.sp else 9.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Clip,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}
@Composable
private fun DraftPlayerPickerDialog(
    requiredPosition: Int,
    maxAffordablePrice: Double,
    teamCounts: Map<Int, Int>,
    allPlayers: List<PlayerDto>,
    teamsMap: Map<Int, TeamDto>,
    alreadySelectedIds: Set<Int>,
    onSelectPlayer: (PlayerDto) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var query by remember { mutableStateOf("") }

    val filteredPlayers = remember(allPlayers, requiredPosition, query, alreadySelectedIds) {
        allPlayers
            .asSequence()
            .filter { it.position == requiredPosition }
            .filter { !alreadySelectedIds.contains(it.id) }
            .filter {
                if (query.isBlank()) true
                else it.name.contains(query, ignoreCase = true) ||
                        (teamsMap[it.teamId]?.shortName?.contains(query, ignoreCase = true) == true)
            }
            .sortedByDescending { it.totalPoints }
            .take(80)
            .toList()
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = FplSurface,
        title = {
            Column {
                Text(
                    text = "Select ${positionLabelOf(requiredPosition)} Player",
                    color = Color.White,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 17.sp
                )
                Text(
                    text = "Budget: £${String.format(Locale.US, "%.1f", maxAffordablePrice)}m • Max 3 per club",
                    color = FplGreen,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        },
        text = {
            Column(modifier = Modifier.height(400.dp)) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("Search player or club...", color = Color.White.copy(alpha = 0.5f)) },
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

                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(bottom = 8.dp)
                ) {
                    items(filteredPlayers, key = { it.id }) { player ->
                        val team = teamsMap[player.teamId]
                        val canAfford = player.price <= (maxAffordablePrice + 0.001)
                        val currentTeamCount = teamCounts[player.teamId] ?: 0
                        val underClubLimit = currentTeamCount < 3
                        val isSelectable = canAfford && underClubLimit

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    if (isSelectable) FplDarkBg.copy(alpha = 0.65f)
                                    else FplDarkBg.copy(alpha = 0.25f)
                                )
                                .clickable {
                                    when {
                                        !underClubLimit -> {
                                            Toast.makeText(
                                                context,
                                                "لا يمكن اختيار أكثر من 3 لاعبين من فريق ${team?.name ?: "واحد"}!",
                                                Toast.LENGTH_SHORT
                                            ).show()
                                        }

                                        !canAfford -> {
                                            Toast.makeText(
                                                context,
                                                "Player price (£${player.price}m) exceeds remaining budget (£${
                                                    String.format(
                                                        Locale.US,
                                                        "%.1f",
                                                        maxAffordablePrice
                                                    )
                                                }m)!",
                                                Toast.LENGTH_SHORT
                                            ).show()
                                        }

                                        else -> onSelectPlayer(player)
                                    }
                                }
                                .padding(horizontal = 10.dp, vertical = 8.dp),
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
                                        color = if (isSelectable) Color.White else Color.White.copy(alpha = 0.4f),
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp
                                    )
                                    Text(
                                        text = "${team?.shortName ?: "PL"} ($currentTeamCount/3) • Form: ${player.form}",
                                        color = if (underClubLimit) Color.White.copy(alpha = 0.6f) else FplPink,
                                        fontSize = 11.sp
                                    )
                                }
                            }

                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = "£${player.price}m",
                                    color = if (isSelectable) FplGreen else FplPink,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 13.sp
                                )
                                Text(
                                    text = when {
                                        !underClubLimit -> "Max 3/club"
                                        !canAfford -> "Over budget"
                                        else -> "${player.totalPoints} pts"
                                    },
                                    color = if (isSelectable) FplCyan else FplPink,
                                    fontSize = 10.sp
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = Color.White.copy(alpha = 0.7f))
            }
        }
    )
}

private fun positionLabelOf(pos: Int): String = when (pos) {
    1 -> "GKP"
    2 -> "DEF"
    3 -> "MID"
    else -> "FWD"
}

@Composable
private fun VerticalDividerBox() {
    Box(
        modifier = Modifier
            .width(1.dp)
            .height(34.dp)
            .background(Color.White.copy(alpha = 0.2f))
    )
}

@Composable
private fun DraftStatColumn(
    label: String,
    value: String,
    highlight: Boolean = false,
    valueColor: Color? = null
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = label,
            color = Color.White.copy(alpha = 0.75f),
            fontSize = 10.sp,
            fontWeight = FontWeight.Medium
        )
        Spacer(modifier = Modifier.height(3.dp))
        Text(
            text = value,
            color = valueColor ?: if (highlight) FplGreen else Color.White,
            fontSize = 16.sp,
            fontWeight = FontWeight.ExtraBold
        )
    }
}
