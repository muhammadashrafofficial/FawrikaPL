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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.NotificationsNone
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Policy
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fawrika.app.core.designsystem.AppThemeMode
import com.fawrika.app.core.designsystem.FdrPalette
import com.fawrika.app.core.designsystem.FplCyan
import com.fawrika.app.core.designsystem.FplDarkBg
import com.fawrika.app.core.designsystem.FplGreen
import com.fawrika.app.core.designsystem.FplOrange
import com.fawrika.app.core.designsystem.FplSurface
import com.fawrika.app.core.designsystem.FplText
import com.fawrika.app.core.designsystem.ThemeState
import com.fawrika.app.core.localization.AppLanguage
import com.fawrika.app.core.localization.LocalAppLanguage
import com.fawrika.app.core.localization.LocalAppStrings
import com.fawrika.app.core.localization.tr

@Composable
internal fun AccountNotificationsSection(
    hasManager: Boolean,
    myTeamNotificationsEnabled: Boolean,
    priceAlertsEnabled: Boolean,
    deadlineAlertsEnabled: Boolean,
    watchedPlayersCount: Int,
    onOpenAlertsDialog: () -> Unit,
    onOpenFollowedNotificationsSheet: () -> Unit
) {
    val totalAlerts = if (hasManager) 3 else 2
    val activeCount = listOfNotNull(
        if (hasManager) myTeamNotificationsEnabled else null,
        priceAlertsEnabled,
        deadlineAlertsEnabled
    ).count { it }
    val hasAnyActive = activeCount > 0 || watchedPlayersCount > 0

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        AccountSectionHeader(title = tr("الإشعارات والتنبيهات", "NOTIFICATIONS & ALERTS"))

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
                    title = tr("الإشعارات والتنبيهات", "Notifications & Alerts"),
                    subtitle = tr("إدارة تنبيهات الديدلاين والأسعار وتشكيلتك", "Manage deadline, price & squad alerts"),
                    onClick = onOpenAlertsDialog,
                    trailingContent = {
                        StatusChipBadge(
                            text = if (activeCount > 0) tr("$activeCount / $totalAlerts مفعّل", "$activeCount / $totalAlerts Active") else tr("الكل متوقف", "All Off"),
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
                    iconTint = if (watchedPlayersCount > 0) FplGreen else FplCyan,
                    title = tr("إشعارات اللاعبين", "Player Alerts"),
                    subtitle = if (watchedPlayersCount == 0) {
                        tr("لا توجد تنبيهات مفعّلة حالياً", "No active player alerts")
                    } else {
                        tr("متابعة $watchedPlayersCount لاعب", "Tracking $watchedPlayersCount players")
                    },
                    onClick = onOpenFollowedNotificationsSheet,
                    trailingContent = {
                        if (watchedPlayersCount > 0) {
                            StatusChipBadge(
                                text = tr("$watchedPlayersCount متابَع", "$watchedPlayersCount Tracked"),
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

@Composable
internal fun AccountPreferencesSection(
    currentLanguage: AppLanguage,
    onOpenLanguageDialog: () -> Unit,
    onOpenThemeDialog: () -> Unit,
    onOpenFdrDialog: () -> Unit
) {
    val strings = LocalAppStrings.current
    val isArabic = LocalAppLanguage.current == AppLanguage.ARABIC
    val currentTheme = ThemeState.currentMode
    val (currentBg, currentAccent) = when (currentTheme) {
        AppThemeMode.DARK -> Color(0xFF0A0A0A) to Color(0xFFFFFFFF)
        AppThemeMode.LIGHT -> Color(0xFFF0F4F8) to Color(0xFF10B981)
    }
    val currentFdr = FdrPalette.mode

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        AccountSectionHeader(title = tr("تفضيلات التطبيق", "APP PREFERENCES"))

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
                    onClick = onOpenLanguageDialog,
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
                    onClick = onOpenThemeDialog,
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
                                text = currentTheme.localizedTitle(isArabic),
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
                    subtitle = currentFdr.localizedTitle(isArabic),
                    onClick = onOpenFdrDialog,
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

@Composable
internal fun AccountLegalSection(
    onOpenPrivacyDialog: () -> Unit,
    onOpenDisclaimerDialog: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        AccountSectionHeader(title = tr("الخصوصية والمعلومات القانونية", "LEGAL & PRIVACY"))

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
                    title = tr("سياسة الخصوصية", "Privacy Policy"),
                    subtitle = tr("كيف نتعامل مع بياناتك وتنبيهاتك", "How your data and alerts are handled"),
                    onClick = onOpenPrivacyDialog
                )

                HorizontalDivider(
                    color = FplText.copy(alpha = 0.07f),
                    modifier = Modifier.padding(horizontal = 14.dp)
                )

                AccountSettingsRow(
                    icon = Icons.Default.Info,
                    iconTint = FplOrange,
                    title = tr("إخلاء المسؤولية", "Disclaimer"),
                    subtitle = tr("تطبيق مساعد غير رسمي لفانتازي الدوري الإنجليزي", "Unofficial Fantasy Premier League companion"),
                    onClick = onOpenDisclaimerDialog
                )
            }
        }
    }
}

@Composable
internal fun AccountSectionHeader(title: String) {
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
internal fun AccountSettingsRow(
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
internal fun StatusChipBadge(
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
