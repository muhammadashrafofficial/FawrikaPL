package com.example.fawrikapl.features.account

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.NotificationsNone
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.fawrikapl.core.designsystem.AppThemeMode
import com.example.fawrikapl.core.designsystem.FdrPalette
import com.example.fawrikapl.core.designsystem.FdrPaletteMode
import com.example.fawrikapl.core.designsystem.StatColumn
import com.example.fawrikapl.core.designsystem.ThemeState
import com.example.fawrikapl.core.designsystem.bottomBarContentPadding
import com.example.fawrikapl.core.localization.AppLanguage
import com.example.fawrikapl.core.localization.LocalAppStrings
import com.example.fawrikapl.core.model.ManagerDto
import com.example.fawrikapl.core.model.PlayerDto
import com.example.fawrikapl.core.model.TeamDto
import com.example.fawrikapl.ui.theme.FplCyan
import com.example.fawrikapl.ui.theme.FplDarkBg
import com.example.fawrikapl.ui.theme.FplGreen
import com.example.fawrikapl.ui.theme.FplOrange
import com.example.fawrikapl.ui.theme.FplPink
import com.example.fawrikapl.ui.theme.FplPurple
import com.example.fawrikapl.ui.theme.FplSurface
import com.example.fawrikapl.ui.theme.FplText

@Composable
fun ManagerAccountScreen(
    savedManagerId: Int?,
    managerInfo: ManagerDto?,
    isManagerLoading: Boolean,
    managerError: String?,
    onLoadManager: (String) -> Unit,
    onClearManager: () -> Unit,
    players: List<PlayerDto> = emptyList(),
    teamsMap: Map<Int, TeamDto> = emptyMap(),
    watchedPlayerIds: Set<Int> = emptySet(),
    onToggleWatchPlayer: (PlayerDto) -> Unit = {},
    myTeamNotificationsEnabled: Boolean = false,
    onToggleMyTeamNotifications: () -> Unit = {},
    priceAlertsEnabled: Boolean = false,
    onTogglePriceAlerts: () -> Unit = {},
    deadlineAlertsEnabled: Boolean = false,
    onClearAllWatchedPlayers: () -> Unit = {},
    onToggleDeadlineAlerts: () -> Unit = {},
    currentLanguage: AppLanguage = AppLanguage.ENGLISH,
    onLanguageSelected: (AppLanguage) -> Unit = {},
    onGoToMyTeamPitch: () -> Unit,
) {
    val context = LocalContext.current
    val strings = LocalAppStrings.current
    var isEditingCode by remember(savedManagerId) { mutableStateOf(savedManagerId == null) }
    var managerIdInput by remember(savedManagerId) {
        mutableStateOf(savedManagerId?.toString() ?: "")
    }

    var showFollowedNotificationsSheet by remember { mutableStateOf(false) }
    val playersById = remember(players) { players.associateBy { it.id } }
    val focusManager = LocalFocusManager.current

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        contentPadding = PaddingValues(bottom = bottomBarContentPadding(), top = 8.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {

        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = FplSurface)
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (savedManagerId != null && !isEditingCode) strings.stateOfAccount else strings.stateOfID,
                            color = FplText,
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp
                        )
                        if (savedManagerId != null && !isEditingCode) {
                            Surface(
                                color = FplGreen.copy(alpha = 0.15f),
                                shape = RoundedCornerShape(50)
                            ) {
                                Text(
                                    text = "ID: #$savedManagerId",
                                    color = FplGreen,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 13.sp,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    if (!isEditingCode && savedManagerId != null) {
                        Text(
                            text = strings.autoSaveState,
                            color = FplText.copy(alpha = 0.7f),
                            fontSize = 13.sp
                        )
                        Spacer(modifier = Modifier.height(16.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = { isEditingCode = true },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp),
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = FplGreen)
                            ) {
                                Icon(
                                    Icons.Default.Edit,
                                    contentDescription = null,
                                    tint = FplPurple,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = strings.changeID,
                                    color = FplPurple,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 14.sp
                                )
                            }

                            OutlinedButton(
                                onClick = {
                                    onClearManager()
                                    managerIdInput = ""
                                    isEditingCode = true
                                },
                                modifier = Modifier.height(48.dp),
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, FplPink)
                            ) {
                                Icon(
                                    Icons.Default.Delete,
                                    contentDescription = null,
                                    tint = FplPink,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = strings.linkState,
                                    color = FplPink,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp
                                )
                            }
                        }
                    } else {
                        Text(
                            text = strings.autoSaveID,
                            color = FplText.copy(alpha = 0.7f),
                            fontSize = 13.sp
                        )
                        Spacer(modifier = Modifier.height(14.dp))

                        OutlinedTextField(
                            value = managerIdInput,
                            onValueChange = { newValue ->
                                if (newValue.all { it.isDigit() }) {
                                    managerIdInput = newValue
                                }
                            },
                            label = { Text("Write ID here (ex: 123456)") },
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Number,
                                imeAction = ImeAction.Done
                            ),
                            keyboardActions = KeyboardActions(
                                onDone = {
                                    focusManager.clearFocus()
                                    if (managerIdInput.isNotBlank()) {
                                        onLoadManager(managerIdInput)
                                    }
                                }
                            ),
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = FplGreen,
                                unfocusedBorderColor = FplText.copy(alpha = 0.3f),
                                focusedTextColor = FplText,
                                unfocusedTextColor = FplText
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )

                        Spacer(modifier = Modifier.height(14.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = {
                                    focusManager.clearFocus()
                                    if (managerIdInput.isNotBlank()) {
                                        onLoadManager(managerIdInput)
                                    }
                                },
                                enabled = managerIdInput.isNotBlank(),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(50.dp),
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = FplGreen)
                            ) {
                                if (isManagerLoading) {
                                    CircularProgressIndicator(
                                        color = FplPurple,
                                        modifier = Modifier.size(24.dp)
                                    )
                                } else {
                                    Text(
                                        text = strings.saveTeam,
                                        color = FplPurple,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 14.sp
                                    )
                                }
                            }

                            if (savedManagerId != null) {
                                OutlinedButton(
                                    onClick = {
                                        managerIdInput = savedManagerId.toString()
                                        isEditingCode = false
                                        focusManager.clearFocus()
                                    },
                                    modifier = Modifier.height(50.dp),
                                    shape = RoundedCornerShape(14.dp),
                                    border = BorderStroke(
                                        1.dp,
                                        FplText.copy(alpha = 0.3f)
                                    )
                                ) {
                                    Text("Cancel", color = FplText)
                                }
                            }
                        }

                        managerError?.let { err ->
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = err,
                                color = FplPink,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }
        }

        item {
            FollowedNotificationsAccountCard(
                playersCount = watchedPlayerIds.size,
                onClick = { showFollowedNotificationsSheet = true }
            )
        }

        // ─── زر اختيار اللغة مع Dialog ───
        item {
            LanguageSelectorCard(
                currentLanguage = currentLanguage,
                onLanguageSelected = onLanguageSelected
            )
        }

        // ─── زر موحد لإدارة جميع التنبيهات ───
        item {
            AlertsSelectorCard(
                hasManager = managerInfo != null,
                myTeamNotificationsEnabled = myTeamNotificationsEnabled,
                onToggleMyTeamNotifications = onToggleMyTeamNotifications,
                priceAlertsEnabled = priceAlertsEnabled,
                onTogglePriceAlerts = onTogglePriceAlerts,
                deadlineAlertsEnabled = deadlineAlertsEnabled,
                onToggleDeadlineAlerts = onToggleDeadlineAlerts
            )
        }

        item { ThemeSelectorCard() }

        item { FdrPaletteCard() }

        managerInfo?.let { manager ->
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = FplSurface),
                    border = BorderStroke(
                        1.dp,
                        FplGreen.copy(alpha = 0.5f)
                    )
                ) {
                    Column(modifier = Modifier.padding(20.dp)) {
                        Text(
                            text = manager.teamName,
                            color = FplGreen,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 22.sp
                        )
                        Text(
                            text = "Manager: ${manager.playerName}",
                            color = FplText.copy(alpha = 0.8f),
                            fontSize = 14.sp
                        )
                        Spacer(modifier = Modifier.height(18.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            StatColumn(
                                label = strings.totalPointWord,
                                value = "${manager.overallPoints}",
                                highlight = true
                            )
                            StatColumn(
                                label = strings.gwPointWord,
                                value = "${manager.eventPoints}"
                            )
                            StatColumn(
                                label = strings.overallRank,
                                value = "#${manager.overallRank}"
                            )
                        }
                        Spacer(modifier = Modifier.height(18.dp))
                        Button(
                            onClick = onGoToMyTeamPitch,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = FplText.copy(
                                    alpha = 0.1f
                                )
                            )
                        ) {
                            Icon(
                                Icons.Default.Home,
                                contentDescription = null,
                                tint = FplGreen,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                strings.displayMyTeam,
                                color = FplGreen,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }

    if (showFollowedNotificationsSheet) {
        FollowedNotificationsBottomSheet(
            followedPlayerIds = watchedPlayerIds,
            playersById = playersById,
            teamsMap = teamsMap,
            onTogglePlayerNotification = { playerId ->
                playersById[playerId]?.let { player ->
                    onToggleWatchPlayer(player)
                }
            },
            onClearAllNotifications = {
                val clearedCount = watchedPlayerIds.size
                if (clearedCount > 0) {
                    onClearAllWatchedPlayers()
                    Toast.makeText(
                        context,
                        "🔕 تم إلغاء إشعارات جميع اللاعبين ($clearedCount)",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            },
            onDismiss = { showFollowedNotificationsSheet = false }
        )
    }
}


@Composable
fun ThemeSelectorCard() {
    val strings = LocalAppStrings.current
    val context = LocalContext.current
    val currentTheme = ThemeState.currentMode
    var showThemeDialog by remember { mutableStateOf(false) }

    val (currentBg, currentAccent) = when (currentTheme) {
        AppThemeMode.DARK -> Color(0xFF0A0A0A) to Color(0xFFFFFFFF)
        AppThemeMode.LIGHT -> Color(0xFFF0F4F8) to Color(0xFF10B981)
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(FplSurface)
            .border(1.dp, FplText.copy(alpha = 0.15f), RoundedCornerShape(16.dp))
            .clickable { showThemeDialog = true }
            .padding(horizontal = 14.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f)
        ) {
            Icon(
                imageVector = Icons.Default.Palette,
                contentDescription = strings.themeState,
                tint = FplGreen,
                modifier = Modifier.size(22.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column {
                Text(
                    text = strings.themeState,
                    color = FplText,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    text = strings.chooseTheme,
                    color = FplText.copy(alpha = 0.6f),
                    fontSize = 11.sp
                )
            }
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .clip(RoundedCornerShape(10.dp))
                .background(FplDarkBg)
                .border(1.dp, FplGreen.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
                .padding(horizontal = 10.dp, vertical = 6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(16.dp)
                    .clip(CircleShape)
                    .background(currentBg)
                    .border(1.5.dp, currentAccent, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(currentAccent)
                )
            }
            Text(
                text = currentTheme.titleAr,
                color = FplGreen,
                fontSize = 12.sp,
                fontWeight = FontWeight.ExtraBold
            )
        }
    }

    if (showThemeDialog) {
        AlertDialog(
            onDismissRequest = { showThemeDialog = false },
            containerColor = FplSurface,
            shape = RoundedCornerShape(24.dp),
            title = {
                Column {
                    Text(
                        text = strings.themeState,
                        color = FplText,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 18.sp
                    )
                    Text(
                        text = strings.chooseTheme,
                        color = FplText.copy(alpha = 0.65f),
                        fontSize = 12.sp
                    )
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    AppThemeMode.entries.forEach { mode ->
                        val isSelected = currentTheme == mode
                        val previewBg = when (mode) {

                            AppThemeMode.DARK -> Color(0xFF0A0A0A)
                            AppThemeMode.LIGHT -> Color(0xFFF0F4F8)
                        }
                        val previewAccent = when (mode) {

                            AppThemeMode.DARK -> Color(0xFFFFFFFF)
                            AppThemeMode.LIGHT -> Color(0xFF10B981)
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(if (isSelected) FplGreen.copy(alpha = 0.14f) else FplDarkBg)
                                .border(
                                    width = if (isSelected) 1.5.dp else 1.dp,
                                    color = if (isSelected) FplGreen else FplText.copy(alpha = 0.08f),
                                    shape = RoundedCornerShape(14.dp)
                                )
                                .clickable {
                                    ThemeState.setTheme(context, mode)
                                    showThemeDialog = false
                                }
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clip(CircleShape)
                                        .background(previewBg)
                                        .border(2.dp, previewAccent, CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(11.dp)
                                            .clip(CircleShape)
                                            .background(previewAccent)
                                    )
                                }

                                Spacer(modifier = Modifier.width(12.dp))

                                Text(
                                    text = mode.titleAr,
                                    color = if (isSelected) FplGreen else FplText,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 14.sp
                                )
                            }

                            RadioButton(
                                selected = isSelected,
                                onClick = {
                                    ThemeState.setTheme(context, mode)
                                    showThemeDialog = false
                                },
                                colors = RadioButtonDefaults.colors(
                                    selectedColor = FplGreen,
                                    unselectedColor = FplText.copy(alpha = 0.5f)
                                )
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showThemeDialog = false }) {
                    Text("Close", color = FplCyan, fontWeight = FontWeight.Bold)
                }
            }
        )
    }
}

@Composable
fun LanguageSelectorCard(
    currentLanguage: AppLanguage,
    onLanguageSelected: (AppLanguage) -> Unit
) {
    val strings = LocalAppStrings.current
    var showLanguageDialog by remember { mutableStateOf(false) }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(FplSurface)
            .border(1.dp, FplText.copy(alpha = 0.15f), RoundedCornerShape(16.dp))
            .clickable { showLanguageDialog = true }
            .padding(horizontal = 14.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f)
        ) {
            Icon(
                imageVector = Icons.Default.Language,
                contentDescription = strings.appLanguage,
                tint = FplCyan,
                modifier = Modifier.size(22.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column {
                Text(
                    text = strings.appLanguage,
                    color = FplText,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    text = strings.appLanguageSubtitle,
                    color = FplText.copy(alpha = 0.6f),
                    fontSize = 11.sp
                )
            }
        }

        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(10.dp))
                .background(FplDarkBg)
                .border(1.dp, FplCyan.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
                .padding(horizontal = 10.dp, vertical = 6.dp)
        ) {
            Text(
                text = currentLanguage.displayName,
                color = FplCyan,
                fontSize = 12.sp,
                fontWeight = FontWeight.ExtraBold
            )
        }
    }

    if (showLanguageDialog) {
        AlertDialog(
            onDismissRequest = { showLanguageDialog = false },
            containerColor = FplSurface,
            shape = RoundedCornerShape(24.dp),
            title = {
                Column {
                    Text(
                        text = strings.appLanguage,
                        color = FplText,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 18.sp
                    )
                    Text(
                        text = strings.appLanguageSubtitle,
                        color = FplText.copy(alpha = 0.65f),
                        fontSize = 12.sp
                    )
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    AppLanguage.entries.forEach { lang ->
                        val isSelected = currentLanguage == lang
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(if (isSelected) FplGreen.copy(alpha = 0.14f) else FplDarkBg)
                                .border(
                                    width = if (isSelected) 1.5.dp else 1.dp,
                                    color = if (isSelected) FplGreen else FplText.copy(alpha = 0.08f),
                                    shape = RoundedCornerShape(14.dp)
                                )
                                .clickable {
                                    onLanguageSelected(lang)
                                    showLanguageDialog = false
                                }
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = lang.displayName,
                                color = if (isSelected) FplGreen else FplText,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 14.sp
                            )

                            RadioButton(
                                selected = isSelected,
                                onClick = {
                                    onLanguageSelected(lang)
                                    showLanguageDialog = false
                                },
                                colors = RadioButtonDefaults.colors(
                                    selectedColor = FplGreen,
                                    unselectedColor = FplText.copy(alpha = 0.5f)
                                )
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showLanguageDialog = false }) {
                    Text("Close", color = FplCyan, fontWeight = FontWeight.Bold)
                }
            }
        )
    }
}

@Composable
fun FdrPaletteCard() {
    val strings = LocalAppStrings.current
    val context = LocalContext.current
    val current = FdrPalette.mode
    var showFdrDialog by remember { mutableStateOf(false) }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(FplSurface)
            .border(1.dp, FplText.copy(alpha = 0.15f), RoundedCornerShape(16.dp))
            .clickable { showFdrDialog = true }
            .padding(horizontal = 14.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = strings.fdrTitle,
                color = FplText,
                fontSize = 14.sp,
                fontWeight = FontWeight.ExtraBold
            )
            Text(
                text = current.title,
                color = FplText.copy(alpha = 0.6f),
                fontSize = 11.sp
            )
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(3.dp),
            modifier = Modifier
                .clip(RoundedCornerShape(10.dp))
                .background(FplDarkBg)
                .border(1.dp, FplText.copy(alpha = 0.12f), RoundedCornerShape(10.dp))
                .padding(horizontal = 8.dp, vertical = 6.dp)
        ) {
            (1..5).forEach { d ->
                Box(
                    modifier = Modifier
                        .size(20.dp)
                        .clip(RoundedCornerShape(5.dp))
                        .background(FdrPalette.bgFor(current, d)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "$d",
                        color = FdrPalette.textFor(current, d),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }
        }
    }

    if (showFdrDialog) {
        AlertDialog(
            onDismissRequest = { showFdrDialog = false },
            containerColor = FplSurface,
            shape = RoundedCornerShape(24.dp),
            title = {
                Column {
                    Text(
                        text = strings.fdrTitle,
                        color = FplText,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 18.sp
                    )
                    Text(
                        text = strings.fdrSubtitle,
                        color = FplText.copy(alpha = 0.65f),
                        fontSize = 12.sp
                    )
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    FdrPaletteMode.entries.forEach { mode ->
                        val selected = current == mode
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(if (selected) FplGreen.copy(alpha = 0.14f) else FplDarkBg)
                                .border(
                                    width = if (selected) 1.5.dp else 1.dp,
                                    color = if (selected) FplGreen else FplText.copy(alpha = 0.08f),
                                    shape = RoundedCornerShape(14.dp)
                                )
                                .clickable {
                                    FdrPalette.setMode(context, mode)
                                    showFdrDialog = false
                                }
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = mode.title,
                                color = if (selected) FplGreen else FplText,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 12.sp,
                                modifier = Modifier.weight(1f)
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                (1..5).forEach { d ->
                                    Box(
                                        modifier = Modifier
                                            .size(24.dp)
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(FdrPalette.bgFor(mode, d)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = "$d",
                                            color = FdrPalette.textFor(mode, d),
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.ExtraBold
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showFdrDialog = false }) {
                    Text("Close", color = FplCyan, fontWeight = FontWeight.Bold)
                }
            }
        )
    }
}

@Composable
fun AlertsSelectorCard(
    hasManager: Boolean,
    myTeamNotificationsEnabled: Boolean,
    onToggleMyTeamNotifications: () -> Unit,
    priceAlertsEnabled: Boolean,
    onTogglePriceAlerts: () -> Unit,
    deadlineAlertsEnabled: Boolean,
    onToggleDeadlineAlerts: () -> Unit
) {
    val strings = LocalAppStrings.current
    var showAlertsDialog by remember { mutableStateOf(false) }

    val totalAlerts = if (hasManager) 3 else 2
    val activeCount = listOfNotNull(
        if (hasManager) myTeamNotificationsEnabled else null,
        priceAlertsEnabled,
        deadlineAlertsEnabled
    ).count { it }

    val hasAnyActive = activeCount > 0

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(FplSurface)
            .border(1.dp, FplText.copy(alpha = 0.15f), RoundedCornerShape(16.dp))
            .clickable { showAlertsDialog = true }
            .padding(horizontal = 14.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f)
        ) {
            Icon(
                imageVector = if (hasAnyActive) Icons.Default.NotificationsActive else Icons.Default.NotificationsNone,
                contentDescription = "Notifications",
                tint = if (hasAnyActive) FplCyan else FplText.copy(alpha = 0.7f),
                modifier = Modifier.size(22.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column {
                Text(
                    text = "Notifications & Alerts",
                    color = FplText,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    text = "Manage deadline, price & squad alerts",
                    color = FplText.copy(alpha = 0.6f),
                    fontSize = 11.sp
                )
            }
        }

        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(10.dp))
                .background(FplDarkBg)
                .border(
                    width = 1.dp,
                    color = if (hasAnyActive) FplCyan.copy(alpha = 0.45f) else FplText.copy(alpha = 0.15f),
                    shape = RoundedCornerShape(10.dp)
                )
                .padding(horizontal = 10.dp, vertical = 6.dp)
        ) {
            Text(
                text = if (hasAnyActive) "$activeCount / $totalAlerts Active" else "All Off",
                color = if (hasAnyActive) FplCyan else FplText.copy(alpha = 0.65f),
                fontSize = 12.sp,
                fontWeight = FontWeight.ExtraBold
            )
        }
    }

    if (showAlertsDialog) {
        AlertDialog(
            onDismissRequest = { showAlertsDialog = false },
            containerColor = FplSurface,
            shape = RoundedCornerShape(24.dp),
            title = {
                Column {
                    Text(
                        text = "Notifications & Alerts",
                        color = FplText,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 18.sp
                    )
                    Text(
                        text = "Choose which FPL alerts you want to receive",
                        color = FplText.copy(alpha = 0.65f),
                        fontSize = 12.sp
                    )
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (hasManager) {
                        AlertToggleDialogItem(
                            icon = if (myTeamNotificationsEnabled) Icons.Default.NotificationsActive else Icons.Default.NotificationsNone,
                            title = if (myTeamNotificationsEnabled) "My Team Alerts: ON" else "My Team Alerts: OFF",
                            accentColor = FplGreen,
                            checked = myTeamNotificationsEnabled,
                            onToggle = onToggleMyTeamNotifications
                        )
                    }

                    AlertToggleDialogItem(
                        icon = Icons.Default.MonetizationOn,
                        title = if (priceAlertsEnabled) strings.priceAlertsReminderOn else strings.priceAlertsReminderOff,
                        accentColor = FplCyan,
                        checked = priceAlertsEnabled,
                        onToggle = onTogglePriceAlerts
                    )

                    AlertToggleDialogItem(
                        icon = Icons.Default.Timer,
                        title = if (deadlineAlertsEnabled) strings.deadlineReminderOn else strings.deadlineReminderOff,
                        accentColor = FplOrange,
                        checked = deadlineAlertsEnabled,
                        onToggle = onToggleDeadlineAlerts
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { showAlertsDialog = false }) {
                    Text("Done", color = FplGreen, fontWeight = FontWeight.ExtraBold)
                }
            }
        )
    }
}

@Composable
private fun AlertToggleDialogItem(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    accentColor: Color,
    checked: Boolean,
    onToggle: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(if (checked) accentColor.copy(alpha = 0.14f) else FplDarkBg)
            .border(
                width = if (checked) 1.5.dp else 1.dp,
                color = if (checked) accentColor else FplText.copy(alpha = 0.08f),
                shape = RoundedCornerShape(14.dp)
            )
            .clickable { onToggle() }
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = if (checked) accentColor else FplText.copy(alpha = 0.65f),
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = title,
                color = if (checked) accentColor else FplText,
                fontSize = 13.sp,
                fontWeight = FontWeight.ExtraBold
            )
        }

        Switch(
            checked = checked,
            onCheckedChange = { onToggle() },
            colors = SwitchDefaults.colors(
                checkedThumbColor = FplPurple,
                checkedTrackColor = accentColor
            )
        )
    }
}

@Composable
fun FollowedNotificationsAccountCard(
    playersCount: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable { onClick() },
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = FplSurface),
        border = BorderStroke(
            width = 1.dp,
            color = if (playersCount > 0) FplGreen.copy(alpha = 0.35f) else FplText.copy(alpha = 0.08f)
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(
                            FplPurple.copy(alpha = 0.35f),
                            FplSurface
                        )
                    )
                )
                .padding(horizontal = 14.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(FplDarkBg)
                        .border(
                            width = 1.dp,
                            color = if (playersCount > 0) FplGreen.copy(alpha = 0.45f) else FplCyan.copy(
                                alpha = 0.25f
                            ),
                            shape = RoundedCornerShape(12.dp)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.NotificationsActive,
                        contentDescription = null,
                        tint = if (playersCount > 0) FplGreen else FplCyan,
                        modifier = Modifier.size(22.dp)
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column {
                    Text(
                        text = "إشعارات اللاعبين",
                        color = FplText,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = if (playersCount == 0) {
                            "لا توجد تنبيهات مفعّلة حالياً"
                        } else {
                            "متابعة $playersCount لاعب"
                        },
                        color = if (playersCount > 0) FplCyan else FplText.copy(alpha = 0.6f),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (playersCount > 0) {
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(FplGreen.copy(alpha = 0.18f))
                            .border(1.dp, FplGreen.copy(alpha = 0.5f), CircleShape)
                            .padding(horizontal = 9.dp, vertical = 3.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "$playersCount",
                            color = FplGreen,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(FplDarkBg.copy(alpha = 0.7f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = "Manage Notifications",
                        tint = FplText.copy(alpha = 0.75f),
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}