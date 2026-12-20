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

@Composable
internal fun AccountBentoGridSection(
    hasManager: Boolean,
    myTeamNotificationsEnabled: Boolean,
    priceAlertsEnabled: Boolean,
    deadlineAlertsEnabled: Boolean,
    watchedPlayersCount: Int,
    currentLanguage: AppLanguage,
    onOpenAlertsDialog: () -> Unit,
    onOpenFollowedNotificationsSheet: () -> Unit,
    onOpenThemeDialog: () -> Unit,
    onOpenLanguageDialog: () -> Unit,
    onOpenFdrDialog: () -> Unit
) {
    val strings = LocalAppStrings.current
    val isArabic = LocalAppLanguage.current == AppLanguage.ARABIC
    val currentTheme = ThemeState.currentMode
    val currentFdr = FdrPalette.mode

    val totalAlerts = if (hasManager) 3 else 2
    val activeCount = listOfNotNull(
        if (hasManager) myTeamNotificationsEnabled else null,
        priceAlertsEnabled,
        deadlineAlertsEnabled
    ).count { it }

    val fdrLabels = if (isArabic) {
        listOf("سهل جداً", "سهل", "متوسط", "صعب", "صعب جداً")
    } else {
        listOf("Very Easy", "Easy", "Moderate", "Hard", "Very Hard")
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // الصف الأول: الإشعارات + اللاعبين المتابعين
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            BentoTileCard(
                modifier = Modifier.weight(1f),
                title = tr("التنبيهات الذكية", "Smart Alerts"),
                icon = if (activeCount > 0) Icons.Default.NotificationsActive else Icons.Default.NotificationsNone,
                iconTint = if (activeCount > 0) FplGreen else FplText.copy(alpha = 0.65f),
                borderTint = if (activeCount > 0) FplGreen.copy(alpha = 0.30f) else FplText.copy(alpha = 0.10f),
                onClick = onOpenAlertsDialog
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(if (activeCount > 0) FplGreen else FplDarkBg)
                        .border(
                            1.dp,
                            if (activeCount > 0) FplGreen else FplText.copy(alpha = 0.14f),
                            RoundedCornerShape(50)
                        )
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = if (activeCount > 0) {
                            tr("مفعّل ($activeCount/$totalAlerts)", "ON ($activeCount/$totalAlerts)")
                        } else {
                            tr("متوقف", "OFF")
                        },
                        color = if (activeCount > 0) Color.White else FplText.copy(alpha = 0.7f),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = tr("إشعارات الجولة والمباريات", "Matchday notifications"),
                    color = FplText.copy(alpha = 0.58f),
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            BentoTileCard(
                modifier = Modifier.weight(1f),
                title = tr("اللاعبين المتابعين", "Followed Players"),
                icon = Icons.Default.NotificationsActive,
                iconTint = if (watchedPlayersCount > 0) FplCyan else FplText.copy(alpha = 0.65f),
                borderTint = if (watchedPlayersCount > 0) FplCyan.copy(alpha = 0.30f) else FplText.copy(alpha = 0.10f),
                onClick = onOpenFollowedNotificationsSheet
            ) {
                Text(
                    text = "$watchedPlayersCount",
                    color = if (watchedPlayersCount > 0) FplCyan else FplText,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Black,
                    lineHeight = 26.sp
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = tr("قائمة المراقبة", "Watchlist"),
                    color = FplText.copy(alpha = 0.58f),
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        // الصف الثاني: الثيم + اللغة
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            BentoTileCard(
                modifier = Modifier.weight(1f),
                title = strings.themeState,
                icon = Icons.Default.Palette,
                iconTint = FplOrange,
                borderTint = FplText.copy(alpha = 0.10f),
                onClick = onOpenThemeDialog
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = currentTheme.localizedTitle(isArabic),
                        color = FplText,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = null,
                        tint = FplText.copy(alpha = 0.5f),
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            BentoTileCard(
                modifier = Modifier.weight(1f),
                title = strings.appLanguage,
                icon = Icons.Default.Language,
                iconTint = FplCyan,
                borderTint = FplText.copy(alpha = 0.10f),
                onClick = onOpenLanguageDialog
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(FplDarkBg)
                            .border(1.dp, FplText.copy(alpha = 0.12f), RoundedCornerShape(8.dp))
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = currentLanguage.displayName,
                            color = FplText,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = null,
                        tint = FplText.copy(alpha = 0.5f),
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }

        // كارت عريض: ألوان صعوبة المباريات (FDR Color Palette)
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { onOpenFdrDialog() },
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = FplSurface),
            border = BorderStroke(1.dp, FplText.copy(alpha = 0.10f))
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = strings.fdrTitle,
                            color = FplText,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Icon(
                            imageVector = Icons.Default.Info,
                            contentDescription = null,
                            tint = FplText.copy(alpha = 0.45f),
                            modifier = Modifier.size(15.dp)
                        )
                    }
                    Text(
                        text = currentFdr.localizedTitle(isArabic),
                        color = FplGreen,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = tr("رموز ألوان صعوبة المباريات", "Fixture Difficulty Rating color codes"),
                    color = FplText.copy(alpha = 0.58f),
                    fontSize = 11.sp
                )
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    (1..5).forEach { d ->
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(7.dp))
                                .background(FdrPalette.bgFor(currentFdr, d))
                                .padding(vertical = 6.dp, horizontal = 2.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "$d",
                                color = FdrPalette.textFor(currentFdr, d),
                                fontSize = 10.sp,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    fdrLabels.forEach { label ->
                        Text(
                            text = label,
                            color = FplText.copy(alpha = 0.5f),
                            fontSize = 8.5.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun BentoTileCard(
    modifier: Modifier = Modifier,
    title: String,
    icon: ImageVector,
    iconTint: Color,
    borderTint: Color,
    onClick: () -> Unit,
    content: @Composable () -> Unit
) {
    Card(
        modifier = modifier
            .height(114.dp)
            .clickable { onClick() },
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = FplSurface),
        border = BorderStroke(1.dp, borderTint)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = title,
                    color = FplText,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = iconTint,
                    modifier = Modifier.size(18.dp)
                )
            }
            Column {
                content()
            }
        }
    }
}
