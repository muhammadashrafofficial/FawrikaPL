package com.fawrika.app.features.account

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BatteryAlert
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.NotificationsNone
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fawrika.app.core.designsystem.AppThemeMode
import com.fawrika.app.core.designsystem.FdrPalette
import com.fawrika.app.core.designsystem.FdrPaletteMode
import com.fawrika.app.core.designsystem.FplCyan
import com.fawrika.app.core.designsystem.FplDarkBg
import com.fawrika.app.core.designsystem.FplGreen
import com.fawrika.app.core.designsystem.FplOrange
import com.fawrika.app.core.designsystem.FplPurple
import com.fawrika.app.core.designsystem.FplSurface
import com.fawrika.app.core.designsystem.FplText
import com.fawrika.app.core.designsystem.ThemeState
import com.fawrika.app.core.localization.AppLanguage
import com.fawrika.app.core.localization.LocalAppStrings
import com.fawrika.app.core.notifications.BackgroundDeliveryHelper

@Composable
internal fun AccountPrivacyDialog(onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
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
            TextButton(onClick = onDismiss) {
                Text("OK", color = FplGreen, fontWeight = FontWeight.Bold)
            }
        }
    )
}

@Composable
internal fun AccountDisclaimerDialog(onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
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
            TextButton(onClick = onDismiss) {
                Text("OK", color = FplGreen, fontWeight = FontWeight.Bold)
            }
        }
    )
}

@Composable
internal fun AccountAlertsDialog(
    hasManager: Boolean,
    myTeamNotificationsEnabled: Boolean,
    onToggleMyTeamNotifications: () -> Unit,
    priceAlertsEnabled: Boolean,
    onTogglePriceAlerts: () -> Unit,
    deadlineAlertsEnabled: Boolean,
    onToggleDeadlineAlerts: () -> Unit,
    isUnrestrictedBg: Boolean,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val strings = LocalAppStrings.current

    AlertDialog(
        onDismissRequest = onDismiss,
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

                if (!isUnrestrictedBg && (myTeamNotificationsEnabled || priceAlertsEnabled || deadlineAlertsEnabled)) {
                    Surface(
                        onClick = { BackgroundDeliveryHelper.openAppBatterySettings(context) },
                        shape = RoundedCornerShape(14.dp),
                        color = FplOrange.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, FplOrange.copy(alpha = 0.4f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.BatteryAlert,
                                contentDescription = null,
                                tint = FplOrange,
                                modifier = Modifier.size(20.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "تفعيل التشغيل بدون قيود للبطارية",
                                    color = FplText,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp
                                )
                                Text(
                                    text = "اضغط لاختيار Battery ← Unrestricted لضمان وصول الإشعارات والتطبيق مغلق",
                                    color = FplText.copy(alpha = 0.72f),
                                    fontSize = 11.sp
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Done", color = FplGreen, fontWeight = FontWeight.ExtraBold)
            }
        }
    )
}

@Composable
internal fun AccountLanguageDialog(
    currentLanguage: AppLanguage,
    onLanguageSelected: (AppLanguage) -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalAppStrings.current

    AlertDialog(
        onDismissRequest = onDismiss,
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
                                onDismiss()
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
                                onDismiss()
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
            TextButton(onClick = onDismiss) {
                Text("Close", color = FplCyan, fontWeight = FontWeight.Bold)
            }
        }
    )
}

@Composable
internal fun AccountThemeDialog(onDismiss: () -> Unit) {
    val context = LocalContext.current
    val strings = LocalAppStrings.current
    val currentTheme = ThemeState.currentMode

    AlertDialog(
        onDismissRequest = onDismiss,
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
                                onDismiss()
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
                                onDismiss()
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
            TextButton(onClick = onDismiss) {
                Text("Close", color = FplCyan, fontWeight = FontWeight.Bold)
            }
        }
    )
}

@Composable
internal fun AccountFdrDialog(onDismiss: () -> Unit) {
    val context = LocalContext.current
    val strings = LocalAppStrings.current
    val current = FdrPalette.mode

    AlertDialog(
        onDismissRequest = onDismiss,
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
                                onDismiss()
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
            TextButton(onClick = onDismiss) {
                Text("Close", color = FplCyan, fontWeight = FontWeight.Bold)
            }
        }
    )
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
