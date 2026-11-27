// ==========================================
//              AlaNejila.kt
// ==========================================

package com.example.fawrikapl.features.alanejila

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.widget.Toast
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
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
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
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import com.example.fawrikapl.core.designsystem.FdrPalette
import com.example.fawrikapl.core.designsystem.TeamKitIcon
import com.example.fawrikapl.core.designsystem.bottomBarContentPadding
import com.example.fawrikapl.core.model.FixtureDto
import com.example.fawrikapl.core.model.MatchStatus
import com.example.fawrikapl.core.model.PlayerDto
import com.example.fawrikapl.core.model.TeamDto
import com.example.fawrikapl.core.network.FplNativeNetwork
import com.example.fawrikapl.ui.theme.FplCyan
import com.example.fawrikapl.ui.theme.FplDarkBg
import com.example.fawrikapl.ui.theme.FplGradientTop
import com.example.fawrikapl.ui.theme.FplGreen
import com.example.fawrikapl.ui.theme.FplOrange
import com.example.fawrikapl.ui.theme.FplPink
import com.example.fawrikapl.ui.theme.FplPurple
import com.example.fawrikapl.ui.theme.FplSurface
import com.example.fawrikapl.ui.theme.FplText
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
fun AlaNejilaScreen(
    players: List<PlayerDto>,
    teamsMap: Map<Int, TeamDto>,
    currentGwId: Int = 1,
    colorBlind: Boolean = false,
    teamStatuses: Map<Int, MatchStatus> = emptyMap(),
    upcomingFixtures: List<FixtureDto> = emptyList(),
    onLockNavigationChange: (Boolean, String?) -> Unit = { _, _ -> },
    onPlayerDetailsClick: (PlayerDto) -> Unit = {}
) {
    val context = LocalContext.current
    val pitchLayer = rememberGraphicsLayer()
    val scope = rememberCoroutineScope()

    fun sharePitch() {
        scope.launch {
            val bitmap = pitchLayer.toImageBitmap().asAndroidBitmap()
            val uri = withContext(Dispatchers.IO) {
                val dir = File(context.cacheDir, "shared_pitch").apply { mkdirs() }
                val file = File(dir, "my_team.png")
                file.outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
                FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            }
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "image/png"
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(intent, "Share team"))
        }
    }

    val prefs = remember { context.getSharedPreferences("fawrika_draft_prefs", Context.MODE_PRIVATE) }
    val playersById = remember(players) { players.associateBy { it.id } }

    val nextGwId = currentGwId + 1

    // false = Next Round (GW current+1) قابل للتعديل | true = Current Round (GW current) للعرض فقط
    var isViewingCurrentRound by remember { mutableStateOf(false) }
    val activeGwId = if (isViewingCurrentRound) currentGwId else nextGwId

    // الفريق اللي هيلاقيه كل فريق في الجولة اللي بنجهزها (نفس بيانات الـ fixtures بتاعة شاشة FDR)
    // لو مفيش fixture للفريق، بنرجع لسعر اللاعب زي الأول
    val nextOpponentByTeam = remember(upcomingFixtures, teamsMap, activeGwId) {
        teamsMap.keys.mapNotNull { teamId ->
            val teamFixtures = FplNativeNetwork.getNextFixturesForTeam(
                teamId = teamId,
                allFixtures = upcomingFixtures,
                teamsMap = teamsMap,
                limit = 5
            )
            val next = teamFixtures.firstOrNull { it.event.toString() == activeGwId.toString() }
                ?: teamFixtures.firstOrNull()
            next?.let {
                teamId to "${it.opponentShortName}(${if (it.isHome) "H" else "A"})"
            }
        }.toMap()
    }

    var statsDialogPlayer by remember { mutableStateOf<PlayerDto?>(null) }
    var swapSourceIndex by remember { mutableStateOf<Int?>(null) }
    var activeSlotIndex by remember { mutableStateOf<Int?>(null) }
    var showPickerDialog by remember { mutableStateOf(false) }
    var hasUnsavedChanges by remember { mutableStateOf(false) }
    var validationDialogErrors by remember { mutableStateOf<List<String>?>(null) }

    // أسماء اللاعبين المحفوظة لكل جولة على حدة
    val savedNames = remember(activeGwId) {
        prefs.getString("draft_names_gw_$activeGwId", null)?.split("|")
    }

    val slotPositions = remember(activeGwId) {
        mutableStateListOf<Int>().apply {
            val savedPos = prefs.getString("draft_positions_gw_$activeGwId", null)
            if (!savedPos.isNullOrBlank()) {
                val parts = savedPos.split(",")
                for (i in 0 until 15) {
                    add(parts.getOrNull(i)?.toIntOrNull()?.takeIf { it in 1..4 } ?: DEFAULT_SLOT_POSITIONS[i])
                }
            } else {
                addAll(DEFAULT_SLOT_POSITIONS)
            }
        }
    }

    // 15 خانة للاعبين مرتبطة برقم الجولة activeGwId (تفرغ تلقائياً عند كل جولة Next جديدة)
    val slotPlayerIds = remember(activeGwId) {
        mutableStateListOf<Int?>().apply {
            val saved = prefs.getString("draft_slots_gw_$activeGwId", null)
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

    LaunchedEffect(activeGwId, playersById) {
        if (playersById.isNotEmpty()) {
            val seen = mutableSetOf<Int>()
            slotPlayerIds.indices.forEach { i ->
                val id = slotPlayerIds[i]
                if (id != null) {
                    val player = playersById[id]
                    if (player == null || player.position != slotPositions[i] || !seen.add(id)) {
                        slotPlayerIds[i] = null
                    }
                }
            }
        }
    }

    var captainId by remember(activeGwId) {
        mutableStateOf(prefs.getInt("draft_captain_gw_$activeGwId", -1).takeIf { it != -1 })
    }
    var viceCaptainId by remember(activeGwId) {
        mutableStateOf(prefs.getInt("draft_vice_gw_$activeGwId", -1).takeIf { it != -1 })
    }

    // إعادة ضبط حالات التعديل المؤقتة عند التبديل بين Current و Next أو تغير الجولة
    LaunchedEffect(activeGwId) {
        swapSourceIndex = null
        activeSlotIndex = null
        showPickerDialog = false
        hasUnsavedChanges = false
    }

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

    fun persistDraftForNextRound() {
        if (isViewingCurrentRound) return
        prefs.edit()
            .putString("draft_slots_gw_$nextGwId", slotPlayerIds.joinToString(",") { it?.toString() ?: "" })
            .putString("draft_positions_gw_$nextGwId", slotPositions.joinToString(","))
            .putString(
                "draft_names_gw_$nextGwId",
                slotPlayerIds.joinToString("|") { id -> id?.let { playersById[it]?.name } ?: "" }
            )
            .putInt("draft_captain_gw_$nextGwId", captainId ?: -1)
            .putInt("draft_vice_gw_$nextGwId", viceCaptainId ?: -1)
            .apply()
    }

    // حفظ تلقائي لتقدم المستخدم في الجولة القادمة (Next Round) فقط
    LaunchedEffect(
        isViewingCurrentRound,
        nextGwId,
        slotPlayerIds.toList(),
        slotPositions.toList(),
        captainId,
        viceCaptainId
    ) {
        if (!isViewingCurrentRound && players.isNotEmpty()) {
            persistDraftForNextRound()
        }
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

    fun attemptSaveSquad() {
        if (isViewingCurrentRound) return
        val errors = getValidationErrors()
        if (errors.isNotEmpty()) {
            validationDialogErrors = errors
            return
        }

        persistDraftForNextRound()
        hasUnsavedChanges = false
        Toast.makeText(context, "Saved Squad GW$nextGwId!", Toast.LENGTH_SHORT).show()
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
        if (isViewingCurrentRound) return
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

        val playerMovedToB = slotPlayerIds[indexB]
        val playerMovedToA = slotPlayerIds[indexA]

        if (indexB in 11..14 && playerMovedToB != null) {
            if (playerMovedToB == captainId) captainId = null
            if (playerMovedToB == viceCaptainId) viceCaptainId = null
        }
        if (indexA in 11..14 && playerMovedToA != null) {
            if (playerMovedToA == captainId) captainId = null
            if (playerMovedToA == viceCaptainId) viceCaptainId = null
        }

        hasUnsavedChanges = true
        swapSourceIndex = null
    }

    // في Current Round تُحسب نقاط الجولة الفعلية، وفي Next Round تكون 0 حتى تبدأ الجولة
    fun getPlayerPoints(player: PlayerDto): Int {
        return if (isViewingCurrentRound) player.gwPoints else 0
    }

    val displayedStarterPoints = starterPlayers.sumOf { player ->
        val pts = getPlayerPoints(player)
        if (player.id == captainId) pts * 2 else pts
    }

    val displayedBenchPoints = benchPlayers.sumOf { player ->
        getPlayerPoints(player)
    }

    // دالة موحدة للتعامل مع الضغط على أي لاعب في الملعب أو الدكة
    fun onPitchOrBenchSlotClick(idx: Int) {
        if (isViewingCurrentRound) {
            // في الجولة الحالية: مسموح بعرض تفاصيل/إحصائيات اللاعب فقط ولا يُسمح بأي تعديل أو تبديل
            val existingPlayer = slotPlayerIds.getOrNull(idx)?.let { playersById[it] }
            if (existingPlayer != null) {
                statsDialogPlayer = existingPlayer
            } else {
                Toast.makeText(context, "لا يوجد لاعب مسجل في هذه الخانة للجولة الحالية", Toast.LENGTH_SHORT).show()
            }
            return
        }

        swapSourceIndex?.let { performSwap(it, idx) } ?: run { activeSlotIndex = idx }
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
                    color = FplText,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    text = when {
                        isViewingCurrentRound -> "Current Round (GW$currentGwId)🔒"
                        swapSourceIndex != null -> "Select other player..."
                        currentErrors.isNotEmpty() -> "Complete squad (15 players + C & V)"
                        hasUnsavedChanges -> "Squad complete! Press Save Team"
                        else -> "GW$nextGwId squad is saved ✅"
                    },
                    color = when {
                        isViewingCurrentRound -> FplCyan
                        swapSourceIndex != null -> FplOrange
                        currentErrors.isNotEmpty() -> FplPink
                        hasUnsavedChanges -> FplCyan
                        else -> FplGreen
                    },
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }

            // أزرار الحفظ وإعادة الضبط تظهر فقط في وضع Next Round القابل للتعديل
            if (!isViewingCurrentRound) {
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
                            hasUnsavedChanges = false
                            prefs.edit()
                                .remove("draft_slots_gw_$nextGwId")
                                .remove("draft_positions_gw_$nextGwId")
                                .remove("draft_names_gw_$nextGwId")
                                .remove("draft_captain_gw_$nextGwId")
                                .remove("draft_vice_gw_$nextGwId")
                                .apply()
                            Toast.makeText(context, "تم تفريغ تشكيلة GW$nextGwId بالكامل", Toast.LENGTH_SHORT).show()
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
        }

        Spacer(modifier = Modifier.height(10.dp))

        // تنبيه حالة التشكيلة في Next Round أو تنبيه القفل في Current Round
        if (isViewingCurrentRound) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(FplCyan.copy(alpha = 0.14f))
                    .border(1.dp, FplCyan.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.Lock,
                    contentDescription = null,
                    tint = FplCyan,
                    modifier = Modifier.size(15.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (isTeamCompletelyEmpty) {
                        "لم تقم ببناء تشكيلة للجولة الحالية (GW$currentGwId). انتقل إلى Next round لبناء تشكيلتك القادمة."
                    } else {
                        "الجولة الحالية مقفلة للتعديل • اضغط على أي لاعب لعرض إحصائياته وتفاصيله"
                    },
                    color = FplCyan,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
        } else if (!isTeamCompletelyEmpty && (currentErrors.isNotEmpty() || hasUnsavedChanges)) {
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

        // كارت الإحصائيات والميزانية (نسخة مدمجة تناسب الثيم: سطرين، بدون تدرج بنفسجي)
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .border(
                    width = 1.dp,
                    brush = Brush.horizontalGradient(
                        listOf(
                            FplCyan.copy(alpha = 0.45f),
                            FplGreen.copy(alpha = 0.35f)
                        )
                    ),
                    shape = RoundedCornerShape(18.dp)
                ),
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = FplSurface)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp)
            ) {
                // سطر 1: رقم الجولة + الحالة في شيب على اليمين
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(if (isViewingCurrentRound) FplGreen else FplCyan)
                    )
                    Spacer(modifier = Modifier.width(7.dp))
                    Text(
                        text = "GW$activeGwId POINTS",
                        color = FplText.copy(alpha = 0.78f),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1
                    )
                    Spacer(modifier = Modifier.weight(1f))
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .border(
                                1.dp,
                                (if (isViewingCurrentRound) FplGreen else FplCyan).copy(alpha = 0.55f),
                                RoundedCornerShape(50)
                            )
                            .padding(horizontal = 9.dp, vertical = 5.dp)
                    ) {
                        Text(
                            text = if (isViewingCurrentRound) "Live Round Score" else "Projected Squad",
                            color = if (isViewingCurrentRound) FplGreen else FplCyan,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // سطر 2: النقاط + الثلاثة (دكة | تكلفة | بنك)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(46.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row {
                        Text(
                            text = "$displayedStarterPoints",
                            color = FplGreen,
                            fontSize = 30.sp,
                            fontWeight = FontWeight.Black,
                            modifier = Modifier.alignByBaseline()
                        )
                        Text(
                            text = "pts",
                            color = FplText.copy(alpha = 0.5f),
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier
                                .alignByBaseline()
                                .padding(start = 3.dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(12.dp))
                    Box(
                        modifier = Modifier
                            .width(1.dp)
                            .height(38.dp)
                            .background(FplText.copy(alpha = 0.12f))
                    )
                    Spacer(modifier = Modifier.width(10.dp))

                    Row(modifier = Modifier.weight(1f)) {
                        DraftInlineStat(
                            label = "Bench Pts",
                            value = "$displayedBenchPoints",
                            valueColor = FplText,
                            modifier = Modifier.weight(1f)
                        )
                        Box(
                            modifier = Modifier
                                .width(1.dp)
                                .height(30.dp)
                                .background(FplText.copy(alpha = 0.10f))
                        )
                        DraftInlineStat(
                            label = "Squad Cost",
                            value = "£${String.format(Locale.US, "%.1f", totalSquadCost)}m",
                            valueColor = if (totalSquadCost > MAX_BUDGET) FplPink else FplText,
                            modifier = Modifier.weight(1f)
                        )
                        Box(
                            modifier = Modifier
                                .width(1.dp)
                                .height(30.dp)
                                .background(FplText.copy(alpha = 0.10f))
                        )
                        DraftInlineStat(
                            label = "In Bank",
                            value = "£${String.format(Locale.US, "%.1f", remainingBank)}m",
                            valueColor = if (remainingBank < 0) FplPink else FplCyan,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // شريط التبديل بين Next Round (GW current+1) و Current Round (GW current)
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
                    .background(if (!isViewingCurrentRound) FplGreen else Color.Transparent)
                    .clickable { isViewingCurrentRound = false }
                    .padding(vertical = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Next round (GW$nextGwId)",
                    color = if (!isViewingCurrentRound) FplPurple else FplText,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp
                )
            }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(8.dp))
                    .background(if (isViewingCurrentRound) FplCyan else Color.Transparent)
                    .clickable { isViewingCurrentRound = true }
                    .padding(vertical = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Current round (GW$currentGwId)",
                    color = if (isViewingCurrentRound) FplPurple else FplText,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp
                )
            }
        }

        if (!isViewingCurrentRound && swapSourceIndex != null) {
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
                    color = FplText,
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

        // رسم أرض الملعب (داخل Box خارجي عشان زرار الـ Share ميظهرش في الصورة)
        Box(modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(510.dp)
                    .drawWithContent {
                        pitchLayer.record { this@drawWithContent.drawContent() }
                        drawLayer(pitchLayer)
                    }
                    .clip(RoundedCornerShape(24.dp))
                    .background(Brush.verticalGradient(listOf(Color(0xFF0A7E46), Color(0xFF06552F))))
                    .border(2.dp, FplText.copy(alpha = 0.3f), RoundedCornerShape(24.dp))
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val strokeColor = FplText.copy(alpha = 0.25f)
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
                        nextOpponentByTeam = nextOpponentByTeam,
                        captainId = captainId,
                        viceCaptainId = viceCaptainId,
                        swapSourceIndex = if (isViewingCurrentRound) null else swapSourceIndex,
                        isReadOnly = isViewingCurrentRound,
                        getPoints = ::getPlayerPoints,
                        onSlotClick = ::onPitchOrBenchSlotClick
                    )
                    DraftPitchRow(
                        slotIndices = defIndices,
                        slotPositions = slotPositions,
                        slotPlayerIds = slotPlayerIds,
                        playersById = playersById,
                        teamsMap = teamsMap,
                        nextOpponentByTeam = nextOpponentByTeam,
                        captainId = captainId,
                        viceCaptainId = viceCaptainId,
                        swapSourceIndex = if (isViewingCurrentRound) null else swapSourceIndex,
                        isReadOnly = isViewingCurrentRound,
                        getPoints = ::getPlayerPoints,
                        onSlotClick = ::onPitchOrBenchSlotClick
                    )
                    DraftPitchRow(
                        slotIndices = midIndices,
                        slotPositions = slotPositions,
                        slotPlayerIds = slotPlayerIds,
                        playersById = playersById,
                        teamsMap = teamsMap,
                        nextOpponentByTeam = nextOpponentByTeam,
                        captainId = captainId,
                        viceCaptainId = viceCaptainId,
                        swapSourceIndex = if (isViewingCurrentRound) null else swapSourceIndex,
                        isReadOnly = isViewingCurrentRound,
                        getPoints = ::getPlayerPoints,
                        onSlotClick = ::onPitchOrBenchSlotClick
                    )
                    DraftPitchRow(
                        slotIndices = fwdIndices,
                        slotPositions = slotPositions,
                        slotPlayerIds = slotPlayerIds,
                        playersById = playersById,
                        teamsMap = teamsMap,
                        nextOpponentByTeam = nextOpponentByTeam,
                        captainId = captainId,
                        viceCaptainId = viceCaptainId,
                        swapSourceIndex = if (isViewingCurrentRound) null else swapSourceIndex,
                        isReadOnly = isViewingCurrentRound,
                        getPoints = ::getPlayerPoints,
                        onSlotClick = ::onPitchOrBenchSlotClick
                    )
                }
            }

            IconButton(
                onClick = { sharePitch() },
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(10.dp)
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.35f))
            ) {
                Icon(
                    imageVector = Icons.Default.Share,
                    contentDescription = "Share Squad",
                    tint = Color.White,
                    modifier = Modifier.size(20.dp)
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
                        color = if (missingBenchCount == 0 || isViewingCurrentRound) FplGreen else FplPink,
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
                    nextOpponentByTeam = nextOpponentByTeam,
                    captainId = captainId,
                    viceCaptainId = viceCaptainId,
                    swapSourceIndex = if (isViewingCurrentRound) null else swapSourceIndex,
                    isReadOnly = isViewingCurrentRound,
                    getPoints = ::getPlayerPoints,
                    onSlotClick = ::onPitchOrBenchSlotClick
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
                        color = FplText,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 18.sp
                    )
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "لا يمكن حفظ التشكيلة قبل استيفاء الشروط التالية:",
                        color = FplText.copy(alpha = 0.8f),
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

    // نافذة الخيارات عند الضغط على خانة (تعمل فقط في وضع Next Round)
    val currentIdx = activeSlotIndex
    if (!isViewingCurrentRound && currentIdx != null && !showPickerDialog) {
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
                                color = FplText,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 17.sp
                            )
                            Text(
                                text = "£${existingPlayer.price}m • ${existingPlayer.positionName}",
                                color = FplText,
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
                        Text("Close", color = FplText.copy(alpha = 0.7f))
                    }
                }
            )
        }
    }

    // نافذة إحصائيات اللاعب مع شريط الـ FDR الملون (متاحة في Current Round و Next Round)
    statsDialogPlayer?.let { player ->
        val team = teamsMap[player.teamId]
        DraftPlayerStatsWithFdrDialog(
            player = player,
            team = team,
            teamsMap = teamsMap,
            upcomingFixtures = upcomingFixtures,
            colorBlind = colorBlind,
            onDismiss = { statsDialogPlayer = null }
        )
    }

    // نافذة اختيار اللاعب (تعمل فقط في وضع Next Round)
    if (!isViewingCurrentRound && currentIdx != null && showPickerDialog) {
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
    colorBlind: Boolean = false,
    onDismiss: () -> Unit
) {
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
                        color = FplText,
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
                    HorizontalDivider(color = FplText.copy(alpha = 0.1f))

                    Text(
                        text = "Upcoming Fixtures (FDR)",
                        color = FplText,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.ExtraBold
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        upcomingFdrList.forEach { fix ->
                            val fdrBg = FdrPalette.bg(fix.difficulty)
                            val fdrTextCol = FdrPalette.text(fix.difficulty)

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
            color = FplText.copy(alpha = 0.65f),
            fontSize = 10.sp
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = value,
            color = if (highlight) FplGreen else FplText,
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
    nextOpponentByTeam: Map<Int, String> = emptyMap(),
    captainId: Int?,
    viceCaptainId: Int?,
    swapSourceIndex: Int?,
    isReadOnly: Boolean = false,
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

            Box(
                modifier = Modifier.weight(1f),
                contentAlignment = Alignment.Center
            ) {
                DraftPitchNode(
                    positionLabel = positionLabelOf(pos),
                    player = player,
                    teamShort = team?.shortName ?: "PL",
                    teamCode = team?.code,
                    nextOpponent = player?.let { nextOpponentByTeam[it.teamId] },
                    isCaptain = player != null && player.id == captainId && !isBench,
                    isViceCaptain = player != null && player.id == viceCaptainId && !isBench,
                    isSwapSelected = swapSourceIndex == slotIdx,
                    isReadOnly = isReadOnly,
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
    nextOpponent: String? = null,
    isCaptain: Boolean,
    isViceCaptain: Boolean,
    isSwapSelected: Boolean,
    isReadOnly: Boolean = false,
    points: Int,
    isFiveInRow: Boolean = false,
    onClick: () -> Unit
) {
    val borderMod = if (isSwapSelected) {
        Modifier
            .border(2.dp, FplOrange, RoundedCornerShape(10.dp))
            .background(FplOrange.copy(alpha = 0.2f), RoundedCornerShape(10.dp))
    } else Modifier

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
                        .border(
                            1.5.dp,
                            if (isReadOnly) FplText.copy(alpha = 0.3f) else FplGreen.copy(alpha = 0.8f),
                            RoundedCornerShape(10.dp)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isReadOnly) Icons.Default.Lock else Icons.Default.Add,
                        contentDescription = if (isReadOnly) "Locked" else "Add Player",
                        tint = if (isReadOnly) FplText.copy(alpha = 0.4f) else FplGreen,
                        modifier = Modifier.size(16.dp)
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
                        .background(FplText)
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
                        text = if (isReadOnly) "Empty" else "+ Add",
                        color = FplPurple.copy(alpha = 0.7f),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        } else {
            val displayedPoints = if (isCaptain) points * 2 else points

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
                            .background(FplSurface),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = badge,
                            color = FplText,
                            fontSize = 10.sp,
                            lineHeight = 9.sp,
                            fontWeight = FontWeight.ExtraBold,
                            textAlign = TextAlign.Center,
                            style = TextStyle(
                                platformStyle = PlatformTextStyle(
                                    includeFontPadding = false
                                )
                            ),
                            modifier = Modifier.offset(y = (-0.5).dp)
                        )
                    }
                }
            }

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
                        color = FplText,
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
                        .background(if (isCaptain) FplText.copy(0.7f) else FplText)
                        .padding(horizontal = 1.dp, vertical = 1.dp),
                    contentAlignment = Alignment.Center
                ) {
                    // سطر الكارت السفلي: النقط + الفريق اللي هيلاقيه اللاعب في الجولة الجاية بدل السعر
                    val bottomText = nextOpponent?.let { "$displayedPoints pts • $it" }
                        ?: "$displayedPoints pts • £${player.price}m"
                    Text(
                        text = bottomText,
                        color = FplGradientTop,
                        fontSize = when {
                            bottomText.length > 16 -> 7.sp
                            isFiveInRow || bottomText.length > 13 -> 8.sp
                            else -> 9.sp
                        },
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
                query.isBlank() || it.name.contains(query, ignoreCase = true) ||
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
                    color = FplText,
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
                    placeholder = { Text("Search player or club...", color = FplText.copy(alpha = 0.5f)) },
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
                                                "الميزانية غير كافية! (سعر اللاعب: £${player.price}m - المتاح: £${
                                                    String.format(
                                                        Locale.US,
                                                        "%.1f",
                                                        maxAffordablePrice
                                                    )
                                                }m)",
                                                Toast.LENGTH_SHORT
                                            ).show()
                                        }

                                        else -> onSelectPlayer(player)
                                    }
                                }
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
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
                                        color = if (isSelectable) FplText else FplText.copy(alpha = 0.4f),
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp
                                    )
                                    Text(
                                        text = "${team?.shortName ?: "PL"} • £${player.price}m • ${player.totalPoints} pts",
                                        color = if (isSelectable) FplText.copy(alpha = 0.65f) else FplText.copy(alpha = 0.3f),
                                        fontSize = 11.sp
                                    )
                                }
                            }

                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = "Form: ${player.form}",
                                    color = if (isSelectable) FplGreen else FplText.copy(alpha = 0.3f),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                if (!underClubLimit) {
                                    Text(
                                        text = "Max 3 from club",
                                        color = FplPink,
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                } else if (!canAfford) {
                                    Text(
                                        text = "Too expensive",
                                        color = FplPink,
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = FplCyan, fontWeight = FontWeight.Bold)
            }
        }
    )
}


@Composable
private fun DraftInlineStat(
    label: String,
    value: String,
    valueColor: Color = FplText,
    modifier: Modifier = Modifier
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
    ) {
        Text(
            text = label,
            color = FplText.copy(alpha = 0.55f),
            fontSize = 9.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1
        )
        Spacer(modifier = Modifier.height(3.dp))
        Text(
            text = value,
            color = valueColor,
            fontSize = 12.sp,
            fontWeight = FontWeight.ExtraBold,
            maxLines = 1
        )
    }
}

private fun positionLabelOf(pos: Int): String = when (pos) {
    1 -> "GKP"
    2 -> "DEF"
    3 -> "MID"
    else -> "FWD"
}
