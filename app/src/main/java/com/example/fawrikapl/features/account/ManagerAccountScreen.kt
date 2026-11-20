package com.example.fawrikapl.features.account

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
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.NotificationsNone
import androidx.compose.material.icons.filled.Timer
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
    myTeamNotificationsEnabled: Boolean = false,
    onToggleMyTeamNotifications: () -> Unit = {},
    priceAlertsEnabled: Boolean = false,
    onTogglePriceAlerts: () -> Unit = {},
    deadlineAlertsEnabled: Boolean = false,
    onToggleDeadlineAlerts: () -> Unit = {},
    currentLanguage: AppLanguage = AppLanguage.ENGLISH,
    onLanguageSelected: (AppLanguage) -> Unit = {},
    onGoToMyTeamPitch: () -> Unit,
) {
    val strings = LocalAppStrings.current
    var isEditingCode by remember(savedManagerId) { mutableStateOf(savedManagerId == null) }
    var managerIdInput by remember(savedManagerId) {
        mutableStateOf(savedManagerId?.toString() ?: "")
    }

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
                                        isEditingCode = false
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
                                        isEditingCode = false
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

        // ─── بطاقة اختيار اللغة (مُصححة للوضع النهاري والليلي) ───
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(FplSurface)
                    .border(1.dp, FplText.copy(alpha = 0.15f), RoundedCornerShape(16.dp))
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Language,
                        contentDescription = strings.appLanguage,
                        tint = FplCyan,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = strings.appLanguage,
                            color = FplText,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            text = strings.appLanguageSubtitle,
                            color = FplText.copy(alpha = 0.65f),
                            fontSize = 11.sp
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    AppLanguage.entries.forEach { lang ->
                        val isSelected = currentLanguage == lang
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    if (isSelected) FplGreen.copy(alpha = 0.2f)
                                    else FplText.copy(alpha = 0.05f)
                                )
                                .border(
                                    width = 1.dp,
                                    color = if (isSelected) FplGreen else FplText.copy(alpha = 0.12f),
                                    shape = RoundedCornerShape(12.dp)
                                )
                                .clickable { onLanguageSelected(lang) }
                                .padding(vertical = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = lang.displayName,
                                color = if (isSelected) FplGreen else FplText.copy(alpha = 0.75f),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }
                }
            }
        }

        // ─── إشعارات فريقي ───
        if (managerInfo != null) {
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(if (myTeamNotificationsEnabled) FplGreen.copy(alpha = 0.15f) else FplSurface)
                        .border(
                            width = 1.dp,
                            color = if (myTeamNotificationsEnabled) FplGreen else FplText.copy(
                                alpha = 0.15f
                            ),
                            shape = RoundedCornerShape(16.dp)
                        )
                        .clickable { onToggleMyTeamNotifications() }
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = if (myTeamNotificationsEnabled) {
                                Icons.Default.NotificationsActive
                            } else {
                                Icons.Default.NotificationsNone
                            },
                            contentDescription = "My Team Alerts",
                            tint = if (myTeamNotificationsEnabled) FplGreen else FplText.copy(
                                alpha = 0.7f
                            ),
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = if (myTeamNotificationsEnabled) {
                                    "My Team Alerts: ON"
                                } else {
                                    "My Team Alerts: OFF"
                                },
                                color = if (myTeamNotificationsEnabled) FplGreen else FplText,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }

                    Switch(
                        checked = myTeamNotificationsEnabled,
                        onCheckedChange = { onToggleMyTeamNotifications() },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = FplPurple,
                            checkedTrackColor = FplGreen
                        )
                    )
                }
            }
        }

        // ─── تنبيه تغير الأسعار (مُصحح لون الأيقونة والوصف) ───
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(if (priceAlertsEnabled) FplCyan.copy(alpha = 0.15f) else FplSurface)
                    .border(
                        width = 1.dp,
                        color = if (priceAlertsEnabled) FplCyan else FplText.copy(alpha = 0.15f),
                        shape = RoundedCornerShape(16.dp)
                    )
                    .clickable { onTogglePriceAlerts() }
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.MonetizationOn,
                    contentDescription = "Price Alert",
                    tint = if (priceAlertsEnabled) FplCyan else FplText.copy(alpha = 0.7f),
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (priceAlertsEnabled) strings.priceAlertsReminderOn else strings.priceAlertsReminderOff,
                        color = if (priceAlertsEnabled) FplCyan else FplText,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
                Switch(
                    checked = priceAlertsEnabled,
                    onCheckedChange = { onTogglePriceAlerts() },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = FplPurple,
                        checkedTrackColor = FplCyan
                    )
                )
            }
        }

        // ─── تنبيه الديدلاين (مُصحح نص الإيقاف وحدود الوضع النهاري) ───
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(if (deadlineAlertsEnabled) FplOrange.copy(alpha = 0.15f) else FplSurface)
                    .border(
                        width = 1.dp,
                        color = if (deadlineAlertsEnabled) FplOrange else FplText.copy(alpha = 0.15f),
                        shape = RoundedCornerShape(16.dp)
                    )
                    .clickable { onToggleDeadlineAlerts() }
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Default.Timer,
                        contentDescription = "Deadline Alert",
                        tint = if (deadlineAlertsEnabled) FplOrange else FplText.copy(alpha = 0.7f),
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = if (deadlineAlertsEnabled) strings.deadlineReminderOn else strings.deadlineReminderOff,
                            color = if (deadlineAlertsEnabled) FplOrange else FplText,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
                Switch(
                    checked = deadlineAlertsEnabled,
                    onCheckedChange = { onToggleDeadlineAlerts() },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = FplPurple,
                        checkedTrackColor = FplOrange
                    )
                )
            }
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
                            StatColumn(label = strings.gwPointWord, value = "${manager.eventPoints}")
                            StatColumn(label = strings.overallRank, value = "#${manager.overallRank}")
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
                            Text(strings.displayMyTeam, color = FplGreen, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ThemeSelectorCard() {
    val strings = LocalAppStrings.current
    val context = LocalContext.current
    val currentTheme = ThemeState.currentMode

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = FplSurface),
        border = BorderStroke(1.dp, FplText.copy(alpha = 0.08f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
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
            }

            AppThemeMode.entries.forEach { mode ->
                val isSelected = currentTheme == mode
                val previewBg = when (mode) {
                    AppThemeMode.DEFAULT -> Color(0xFF37003C)
                    AppThemeMode.DARK -> Color(0xFF0A0A0A)
                    AppThemeMode.LIGHT -> Color(0xFFF0F4F8)
                }
                val previewAccent = when (mode) {
                    AppThemeMode.DEFAULT -> Color(0xFF00FF87)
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
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(previewBg)
                                .border(2.dp, previewAccent, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(12.dp)
                                    .clip(CircleShape)
                                    .background(previewAccent)
                            )
                        }

                        Spacer(modifier = Modifier.width(12.dp))

                        Column {
                            Text(
                                text = mode.titleAr,
                                color = if (isSelected) FplGreen else FplText,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 14.sp
                            )
                        }
                    }

                    RadioButton(
                        selected = isSelected,
                        onClick = {
                            ThemeState.setTheme(context, mode)
                        },
                        colors = RadioButtonDefaults.colors(
                            selectedColor = FplGreen,
                            unselectedColor = FplText.copy(alpha = 0.5f)
                        )
                    )
                }
            }
        }
    }
}

@Composable
fun FdrPaletteCard() {
    val strings = LocalAppStrings.current

    val context = LocalContext.current
    val current = FdrPalette.mode

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(FplSurface)
            .border(1.dp, FplText.copy(alpha = 0.1f), RoundedCornerShape(16.dp))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = strings.fdrTitle,
            color = FplText,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 15.sp
        )
        Text(
            text = strings.fdrSubtitle,
            color = FplText.copy(alpha = 0.6f),
            fontSize = 12.sp
        )

        FdrPaletteMode.entries.forEach { mode ->
            val selected = current == mode
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (selected) FplGreen.copy(alpha = 0.12f) else Color.Transparent)
                    .border(
                        1.dp,
                        if (selected) FplGreen else FplText.copy(alpha = 0.12f),
                        RoundedCornerShape(12.dp)
                    )
                    .clickable { FdrPalette.setMode(context, mode) }
                    .padding(10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = mode.title,
                    color = FplText,
                    fontWeight = FontWeight.Bold,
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
}