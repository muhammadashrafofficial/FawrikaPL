package com.fawrika.app.features.account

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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.NotificationsNone
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Policy
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fawrika.app.core.designsystem.AppThemeMode
import com.fawrika.app.core.designsystem.FdrPalette
import com.fawrika.app.core.designsystem.FdrPaletteMode
import com.fawrika.app.core.designsystem.StatColumn
import com.fawrika.app.core.designsystem.ThemeState
import com.fawrika.app.core.designsystem.bottomBarContentPadding
import com.fawrika.app.core.localization.AppLanguage
import com.fawrika.app.core.localization.LocalAppStrings
import com.fawrika.app.core.model.ManagerDto
import com.fawrika.app.core.model.PlayerDto
import com.fawrika.app.core.model.TeamDto
import com.fawrika.app.core.model.resolveGwPoints
import com.fawrika.app.core.notifications.BackgroundDeliveryHelper
import com.fawrika.app.widget.LiveWidgetStorage
import com.fawrika.app.core.designsystem.FplCyan
import com.fawrika.app.core.designsystem.FplDarkBg
import com.fawrika.app.core.designsystem.FplGreen
import com.fawrika.app.core.designsystem.FplOrange
import com.fawrika.app.core.designsystem.FplPink
import com.fawrika.app.core.designsystem.FplPurple
import com.fawrika.app.core.designsystem.FplSurface
import com.fawrika.app.core.designsystem.FplText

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
    val clipboardManager = LocalClipboardManager.current
    val focusManager = LocalFocusManager.current

    // نفس رقم الجولة اللي الهوم بيعرضه: آخر snapshot لايف لنفس المدير ونفس الجولة، وإلا الرقم الرسمي.
    val liveGwPoints: Int? = remember(managerInfo, savedManagerId) {
        val info = managerInfo ?: return@remember null
        val snapshot = LiveWidgetStorage.loadSnapshot(context)
        snapshot?.liveGwPoints?.takeIf {
            snapshot.managerId == info.id && snapshot.gwId == info.currentEvent
        }
    }
    val displayedGwPoints: Int? = managerInfo?.let { resolveGwPoints(liveGwPoints, it.eventPoints) }

    var isEditingCode by remember(savedManagerId) { mutableStateOf(savedManagerId == null) }
    var managerIdInput by remember(savedManagerId) {
        mutableStateOf(savedManagerId?.toString() ?: "")
    }

    var showFollowedNotificationsSheet by remember { mutableStateOf(false) }
    var showAlertsDialog by remember { mutableStateOf(false) }
    var showLanguageDialog by remember { mutableStateOf(false) }
    var showThemeDialog by remember { mutableStateOf(false) }
    var showFdrDialog by remember { mutableStateOf(false) }
    var showPrivacyDialog by remember { mutableStateOf(false) }
    var showDisclaimerDialog by remember { mutableStateOf(false) }

    val lifecycleOwner = LocalLifecycleOwner.current
    var isUnrestrictedBg by remember {
        mutableStateOf(BackgroundDeliveryHelper.isUnrestrictedInBackground(context))
    }
    DisposableEffect(lifecycleOwner, context) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                isUnrestrictedBg = BackgroundDeliveryHelper.isUnrestrictedInBackground(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val playersById = remember(players) { players.associateBy { it.id } }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        contentPadding = PaddingValues(bottom = bottomBarContentPadding(), top = 10.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // ─── 1. بطاقة الحساب الرئيسية (بيانات المدير + الإحصائيات + التحكم بالـ ID) ───
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = FplSurface),
                border = BorderStroke(
                    width = 1.dp,
                    color = if (managerInfo != null && !isEditingCode) {
                        FplGreen.copy(alpha = 0.35f)
                    } else {
                        FplText.copy(alpha = 0.12f)
                    }
                )
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            if (managerInfo != null && !isEditingCode) {
                                Brush.verticalGradient(
                                    colors = listOf(
                                        FplPurple.copy(alpha = 0.32f),
                                        FplSurface
                                    )
                                )
                            } else {
                                Brush.verticalGradient(listOf(FplSurface, FplSurface))
                            }
                        )
                        .padding(18.dp)
                ) {
                    if (!isEditingCode && savedManagerId != null) {
                        Column {
                            if (managerInfo != null) {
                                // اسم الفريق + اسم المدير + شارة الـ ID القابلة للنسخ
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.Top
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = managerInfo.teamName,
                                            color = FplGreen,
                                            fontWeight = FontWeight.Black,
                                            fontSize = 21.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Spacer(modifier = Modifier.height(3.dp))
                                        Text(
                                            text = "Manager: ${managerInfo.playerName}",
                                            color = FplText.copy(alpha = 0.78f),
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }

                                    Spacer(modifier = Modifier.width(10.dp))

                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(FplDarkBg.copy(alpha = 0.8f))
                                            .border(
                                                1.dp,
                                                FplText.copy(alpha = 0.14f),
                                                RoundedCornerShape(10.dp)
                                            )
                                            .clickable {
                                                clipboardManager.setText(
                                                    AnnotatedString(savedManagerId.toString())
                                                )
                                                Toast.makeText(
                                                    context,
                                                    "Copied ID: #$savedManagerId",
                                                    Toast.LENGTH_SHORT
                                                ).show()
                                            }
                                            .padding(horizontal = 10.dp, vertical = 6.dp)
                                    ) {
                                        Text(
                                            text = "ID: #$savedManagerId",
                                            color = FplText,
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 12.sp
                                        )
                                        Icon(
                                            imageVector = Icons.Default.ContentCopy,
                                            contentDescription = "Copy ID",
                                            tint = FplText.copy(alpha = 0.65f),
                                            modifier = Modifier.size(13.dp)
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.height(16.dp))

                                // شريط الإحصائيات الثلاثي
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(FplDarkBg.copy(alpha = 0.55f))
                                        .border(
                                            1.dp,
                                            FplText.copy(alpha = 0.06f),
                                            RoundedCornerShape(16.dp)
                                        )
                                        .padding(vertical = 12.dp, horizontal = 8.dp),
                                    horizontalArrangement = Arrangement.SpaceEvenly,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    StatColumn(
                                        label = strings.totalPointWord,
                                        value = "${managerInfo.overallPoints}",
                                        highlight = true
                                    )
                                    Box(
                                        modifier = Modifier
                                            .width(1.dp)
                                            .height(30.dp)
                                            .background(FplText.copy(alpha = 0.1f))
                                    )
                                    StatColumn(
                                        label = strings.gwPointWord,
                                        value = "${displayedGwPoints ?: 0}"
                                    )
                                    Box(
                                        modifier = Modifier
                                            .width(1.dp)
                                            .height(30.dp)
                                            .background(FplText.copy(alpha = 0.1f))
                                    )
                                    StatColumn(
                                        label = strings.overallRank,
                                        value = "#${managerInfo.overallRank}"
                                    )
                                }

                                Spacer(modifier = Modifier.height(14.dp))

                                // زر عرض التشكيلة الرئيسي
                                Button(
                                    onClick = onGoToMyTeamPitch,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp),
                                    shape = RoundedCornerShape(14.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = FplGreen)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Home,
                                        contentDescription = null,
                                        tint = FplPurple,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = strings.displayMyTeam,
                                        color = FplPurple,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 14.sp
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                        contentDescription = null,
                                        tint = FplPurple,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            } else {
                                // حالة حفظ الـ ID قبل اكتمال تحميل بيانات المدير
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = strings.stateOfAccount,
                                        color = FplText,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 17.sp
                                    )
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(50))
                                            .background(FplGreen.copy(alpha = 0.15f))
                                            .padding(horizontal = 12.dp, vertical = 4.dp)
                                    ) {
                                        Text(
                                            text = "ID: #$savedManagerId",
                                            color = FplGreen,
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 13.sp
                                        )
                                        if (isManagerLoading) {
                                            CircularProgressIndicator(
                                                color = FplGreen,
                                                strokeWidth = 2.dp,
                                                modifier = Modifier.size(13.dp)
                                            )
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.height(6.dp))

                                Text(
                                    text = strings.autoSaveState,
                                    color = FplText.copy(alpha = 0.7f),
                                    fontSize = 12.sp
                                )
                            }

                            Spacer(modifier = Modifier.height(12.dp))

                            // أزرار التحكم بالحساب (تغيير الـ ID / فك الربط)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(40.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(FplDarkBg.copy(alpha = 0.75f))
                                        .border(
                                            1.dp,
                                            FplText.copy(alpha = 0.12f),
                                            RoundedCornerShape(12.dp)
                                        )
                                        .clickable { isEditingCode = true }
                                        .padding(horizontal = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Edit,
                                        contentDescription = null,
                                        tint = FplText.copy(alpha = 0.85f),
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = strings.changeID,
                                        color = FplText,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp
                                    )
                                }

                                Row(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(40.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(FplPink.copy(alpha = 0.1f))
                                        .border(
                                            1.dp,
                                            FplPink.copy(alpha = 0.4f),
                                            RoundedCornerShape(12.dp)
                                        )
                                        .clickable {
                                            onClearManager()
                                            managerIdInput = ""
                                            isEditingCode = true
                                        }
                                        .padding(horizontal = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Delete,
                                        contentDescription = null,
                                        tint = FplPink,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = strings.linkState,
                                        color = FplPink,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp
                                    )
                                }
                            }
                        }
                    } else {
                        // وضع إدخال أو تعديل الـ ID
                        Column {
                            Text(
                                text = strings.stateOfID,
                                color = FplText,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 18.sp
                            )
                            Spacer(modifier = Modifier.height(6.dp))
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
                                        .height(48.dp),
                                    shape = RoundedCornerShape(14.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = FplGreen)
                                ) {
                                    if (isManagerLoading) {
                                        CircularProgressIndicator(
                                            color = FplPurple,
                                            modifier = Modifier.size(22.dp)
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
                                        modifier = Modifier.height(48.dp),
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
        }

        // ─── 2. قسم التنبيهات الموحد (Notifications & Alerts + إشعارات اللاعبين) ───
        item {
            val hasManager = managerInfo != null
            val totalAlerts = if (hasManager) 3 else 2
            val activeCount = listOfNotNull(
                if (hasManager) myTeamNotificationsEnabled else null,
                priceAlertsEnabled,
                deadlineAlertsEnabled
            ).count { it }
            val hasAnyActive = activeCount > 0 || watchedPlayerIds.isNotEmpty()

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                AccountSectionHeader(title = "NOTIFICATIONS & ALERTS")

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = FplSurface),
                    border = BorderStroke(
                        width = 1.dp,
                        color = if (hasAnyActive) FplCyan.copy(alpha = 0.28f) else FplText.copy(alpha = 0.1f)
                    )
                ) {
                    Column {
                        // الصف الأول: تنبيهات الفانتازي العامة
                        AccountSettingsRow(
                            icon = if (activeCount > 0) Icons.Default.NotificationsActive else Icons.Default.NotificationsNone,
                            iconTint = if (activeCount > 0) FplCyan else FplText.copy(alpha = 0.7f),
                            title = "Notifications & Alerts",
                            subtitle = "Manage deadline, price & squad alerts",
                            onClick = { showAlertsDialog = true },
                            trailingContent = {
                                StatusChipBadge(
                                    text = if (activeCount > 0) "$activeCount / $totalAlerts Active" else "All Off",
                                    accentColor = if (activeCount > 0) FplCyan else FplText.copy(alpha = 0.65f),
                                    isHighlighted = activeCount > 0
                                )
                            }
                        )

                        HorizontalDivider(
                            color = FplText.copy(alpha = 0.07f),
                            modifier = Modifier.padding(horizontal = 14.dp)
                        )

                        // الصف الثاني: إشعارات اللاعبين المتابعين
                        AccountSettingsRow(
                            icon = Icons.Default.NotificationsActive,
                            iconTint = if (watchedPlayerIds.isNotEmpty()) FplGreen else FplCyan,
                            title = "إشعارات اللاعبين",
                            subtitle = if (watchedPlayerIds.isEmpty()) {
                                "لا توجد تنبيهات مفعّلة حالياً"
                            } else {
                                "متابعة ${watchedPlayerIds.size} لاعب"
                            },
                            onClick = { showFollowedNotificationsSheet = true },
                            trailingContent = {
                                if (watchedPlayerIds.isNotEmpty()) {
                                    StatusChipBadge(
                                        text = "${watchedPlayerIds.size} Tracked",
                                        accentColor = FplGreen,
                                        isHighlighted = true
                                    )
                                }
                            }
                        )

                        HorizontalDivider(
                            color = FplText.copy(alpha = 0.07f),
                            modifier = Modifier.padding(horizontal = 14.dp)
                        )
                    }
                }
            }
        }

        // ─── 3. قسم تفضيلات التطبيق الموحد (APP PREFERENCES) ───
        item {
            val currentTheme = ThemeState.currentMode
            val (currentBg, currentAccent) = when (currentTheme) {
                AppThemeMode.DARK -> Color(0xFF0A0A0A) to Color(0xFFFFFFFF)
                AppThemeMode.LIGHT -> Color(0xFFF0F4F8) to Color(0xFF10B981)
            }
            val currentFdr = FdrPalette.mode

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                AccountSectionHeader(title = "APP PREFERENCES")

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = FplSurface),
                    border = BorderStroke(1.dp, FplText.copy(alpha = 0.1f))
                ) {
                    Column {
                        // 1. لغة التطبيق
                        AccountSettingsRow(
                            icon = Icons.Default.Language,
                            iconTint = FplCyan,
                            title = strings.appLanguage,
                            subtitle = strings.appLanguageSubtitle,
                            onClick = { showLanguageDialog = true },
                            trailingContent = {
                                StatusChipBadge(
                                    text = currentLanguage.displayName,
                                    accentColor = FplCyan,
                                    isHighlighted = true
                                )
                            }
                        )

                        HorizontalDivider(
                            color = FplText.copy(alpha = 0.07f),
                            modifier = Modifier.padding(horizontal = 14.dp)
                        )

                        // 2. ثيم التطبيق
                        AccountSettingsRow(
                            icon = Icons.Default.Palette,
                            iconTint = FplOrange,
                            title = strings.themeState,
                            subtitle = strings.chooseTheme,
                            onClick = { showThemeDialog = true },
                            trailingContent = {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(FplDarkBg)
                                        .border(
                                            1.dp,
                                            FplGreen.copy(alpha = 0.4f),
                                            RoundedCornerShape(10.dp)
                                        )
                                        .padding(horizontal = 9.dp, vertical = 5.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(14.dp)
                                            .clip(CircleShape)
                                            .background(currentBg)
                                            .border(1.5.dp, currentAccent, CircleShape),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(5.dp)
                                                .clip(CircleShape)
                                                .background(currentAccent)
                                        )
                                    }
                                    Text(
                                        text = currentTheme.titleAr,
                                        color = FplGreen,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }
                            }
                        )

                        HorizontalDivider(
                            color = FplText.copy(alpha = 0.07f),
                            modifier = Modifier.padding(horizontal = 14.dp)
                        )

                        // 3. ألوان صعوبة المباريات (FDR)
                        AccountSettingsRow(
                            icon = Icons.Default.GridView,
                            iconTint = FplGreen,
                            title = strings.fdrTitle,
                            subtitle = currentFdr.title,
                            onClick = { showFdrDialog = true },
                            trailingContent = {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(9.dp))
                                        .background(FplDarkBg)
                                        .border(
                                            1.dp,
                                            FplText.copy(alpha = 0.1f),
                                            RoundedCornerShape(9.dp)
                                        )
                                        .padding(horizontal = 6.dp, vertical = 5.dp)
                                ) {
                                    (1..5).forEach { d ->
                                        Box(
                                            modifier = Modifier
                                                .size(18.dp)
                                                .clip(RoundedCornerShape(4.dp))
                                                .background(FdrPalette.bgFor(currentFdr, d)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = "$d",
                                                color = FdrPalette.textFor(currentFdr, d),
                                                fontSize = 9.sp,
                                                fontWeight = FontWeight.ExtraBold
                                            )
                                        }
                                    }
                                }
                            }
                        )
                    }
                }
            }
        }

        // ─── 4. قسم الخصوصية وإخلاء المسؤولية (LEGAL & PRIVACY) ───
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                AccountSectionHeader(title = "LEGAL & PRIVACY")

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = FplSurface),
                    border = BorderStroke(1.dp, FplText.copy(alpha = 0.1f))
                ) {
                    Column {
                        AccountSettingsRow(
                            icon = Icons.Default.Policy,
                            iconTint = FplCyan,
                            title = "Privacy Policy · سياسة الخصوصية",
                            subtitle = "How your data and alerts are handled",
                            onClick = { showPrivacyDialog = true }
                        )

                        HorizontalDivider(
                            color = FplText.copy(alpha = 0.07f),
                            modifier = Modifier.padding(horizontal = 14.dp)
                        )

                        AccountSettingsRow(
                            icon = Icons.Default.Info,
                            iconTint = FplOrange,
                            title = "Disclaimer · إخلاء المسؤولية",
                            subtitle = "Unofficial Fantasy Premier League companion",
                            onClick = { showDisclaimerDialog = true }
                        )
                    }
                }
            }
        }
    }

    // ─── Dialogs & BottomSheet (نفس المنطق والبيانات بدون أي تغيير) ───

    if (showPrivacyDialog) {
        AlertDialog(
            onDismissRequest = { showPrivacyDialog = false },
            containerColor = FplSurface,
            shape = RoundedCornerShape(24.dp),
            title = {
                Text(
                    text = "Privacy Policy · سياسة الخصوصية",
                    color = FplText,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 18.sp
                )
            },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Fawrika PL respects your privacy and does not require account registration or passwords.",
                        color = FplText,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "• Local Data: Your public FPL Manager ID, followed players, saved boards, and app preferences are stored locally on your device.\n" +
                            "• Push Notifications: When you enable alerts, Firebase Cloud Messaging (FCM) uses a device notification token and topic subscriptions solely to deliver your selected FPL updates.\n" +
                            "• Third-Party APIs: Match schedules, player stats, and public manager data are fetched directly from public Fantasy Premier League and ESPN endpoints.\n" +
                            "• No Data Selling: We do not sell, rent, or share personal data with third-party advertisers, and analytics collection is disabled.\n" +
                            "• Control: You can disable notifications or clear your saved Manager ID and local data at any time from the app or device settings.",
                        color = FplText.copy(alpha = 0.85f),
                        fontSize = 12.sp,
                        lineHeight = 18.sp
                    )
                    HorizontalDivider(color = FplText.copy(alpha = 0.1f))
                    Text(
                        text = "• البيانات المحلية: يُحفظ رقم معرف المدير (Manager ID) واللاعبون المتابعون والتفضيلات محلياً على جهازك فقط.\n" +
                            "• الإشعارات: عند تفعيل التنبيهات، يُستخدم Firebase Cloud Messaging لإرسال الإشعارات التي اخترتها فقط.\n" +
                            "• لا نجمع كلمات مرور ولا نبيع أو نشارك بياناتك مع جهات إعلانية، ويمكنك مسح بياناتك أو إيقاف الإشعارات في أي وقت.",
                        color = FplText.copy(alpha = 0.85f),
                        fontSize = 12.sp,
                        lineHeight = 18.sp
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { showPrivacyDialog = false }) {
                    Text("OK", color = FplGreen, fontWeight = FontWeight.Bold)
                }
            }
        )
    }

    if (showDisclaimerDialog) {
        AlertDialog(
            onDismissRequest = { showDisclaimerDialog = false },
            containerColor = FplSurface,
            shape = RoundedCornerShape(24.dp),
            title = {
                Text(
                    text = "Disclaimer · إخلاء المسؤولية",
                    color = FplText,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 18.sp
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Fawrika PL is an independent, unofficial companion app for Fantasy Premier League managers. It is not affiliated with, endorsed by, sponsored by, or officially connected to the Premier League or Fantasy Premier League.",
                        color = FplText.copy(alpha = 0.9f),
                        fontSize = 13.sp,
                        lineHeight = 19.sp
                    )
                    HorizontalDivider(color = FplText.copy(alpha = 0.1f))
                    Text(
                        text = "تطبيق Fawrika PL هو تطبيق مساعد غير رسمي لمدربي فانتازي الدوري الإنجليزي الممتاز، ولا يتبع بأي شكل للدوري الإنجليزي الممتاز (Premier League) أو موقعه الرسمي.",
                        color = FplText.copy(alpha = 0.85f),
                        fontSize = 12.sp,
                        lineHeight = 18.sp
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { showDisclaimerDialog = false }) {
                    Text("OK", color = FplGreen, fontWeight = FontWeight.Bold)
                }
            }
        )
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
                    if (managerInfo != null) {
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

    if (showThemeDialog) {
        val currentTheme = ThemeState.currentMode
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

    if (showFdrDialog) {
        val current = FdrPalette.mode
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
private fun AccountSectionHeader(title: String) {
    Text(
        text = title,
        color = FplText.copy(alpha = 0.55f),
        fontSize = 11.sp,
        fontWeight = FontWeight.ExtraBold,
        letterSpacing = 1.sp,
        modifier = Modifier.padding(horizontal = 4.dp)
    )
}

@Composable
private fun AccountSettingsRow(
    icon: ImageVector,
    iconTint: Color,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    trailingContent: @Composable (() -> Unit)? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(horizontal = 14.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f)
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(11.dp))
                    .background(iconTint.copy(alpha = 0.14f))
                    .border(1.dp, iconTint.copy(alpha = 0.25f), RoundedCornerShape(11.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = iconTint,
                    modifier = Modifier.size(19.dp)
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    color = FplText,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    color = FplText.copy(alpha = 0.6f),
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Spacer(modifier = Modifier.width(8.dp))

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            trailingContent?.invoke()
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = FplText.copy(alpha = 0.45f),
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
private fun StatusChipBadge(
    text: String,
    accentColor: Color,
    isHighlighted: Boolean
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(9.dp))
            .background(if (isHighlighted) accentColor.copy(alpha = 0.14f) else FplDarkBg)
            .border(
                width = 1.dp,
                color = if (isHighlighted) accentColor.copy(alpha = 0.4f) else FplText.copy(alpha = 0.12f),
                shape = RoundedCornerShape(9.dp)
            )
            .padding(horizontal = 9.dp, vertical = 5.dp)
    ) {
        Text(
            text = text,
            color = accentColor,
            fontSize = 11.sp,
            fontWeight = FontWeight.ExtraBold
        )
    }
}

@Composable
private fun AlertToggleDialogItem(
    icon: ImageVector,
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