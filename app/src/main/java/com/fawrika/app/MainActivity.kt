// ==========================================
// File: MainActivity.kt
// ==========================================

package com.fawrika.app

import android.Manifest
import android.app.Activity
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import com.fawrika.app.core.designsystem.AppThemeMode
import com.fawrika.app.core.designsystem.FdrPalette
import com.fawrika.app.core.designsystem.ThemeState
import com.fawrika.app.core.localization.AppLanguage
import com.fawrika.app.core.localization.AppLanguageManager
import com.fawrika.app.core.localization.ProvideAppLocalization
import com.fawrika.app.core.notifications.FplAlertNotificationHelper
import com.fawrika.app.core.notifications.FplAlertsScheduler
import com.fawrika.app.core.notifications.NotificationChannels
import com.fawrika.app.main.FplMainScreen
import com.fawrika.app.core.designsystem.FplCyan
import com.fawrika.app.core.designsystem.FplDarkBg
import com.fawrika.app.core.designsystem.FplGreen
import com.fawrika.app.core.designsystem.FplPink
import com.fawrika.app.core.designsystem.FplPurple
import com.fawrika.app.core.designsystem.FplSurface
import com.fawrika.app.core.designsystem.FplText
import com.fawrika.app.core.designsystem.FplTypography

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        enableEdgeToEdge()

        ThemeState.init(applicationContext)
        FdrPalette.init(applicationContext)
        AppLanguageManager.init(applicationContext)

        setContent {
            val isLight = ThemeState.currentMode == AppThemeMode.LIGHT
            val context = LocalContext.current

            val notificationPermissionLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.RequestPermission()
            ) { isGranted ->
                if (isGranted) {
                    FplAlertsScheduler.scheduleAll(context.applicationContext)
                }
            }

            LaunchedEffect(Unit) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                    !FplAlertNotificationHelper.hasNotificationPermission(context) &&
                    (FplAlertNotificationHelper.isPriceAlertsEnabled(context) ||
                            FplAlertNotificationHelper.isDefconAlertsEnabled(context))
                ) {
                    notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
            }

            val currentLanguage = AppLanguageManager.currentLanguage

            fun updateAppLanguage(newLanguage: AppLanguage) {
                if (currentLanguage == newLanguage) return
                AppLanguageManager.saveLanguage(context, newLanguage)
                NotificationChannels.registerAll(context.applicationContext)
                FplAlertNotificationHelper.ensureChannels(context.applicationContext)
            }

            val colorScheme = if (isLight) {
                lightColorScheme(
                    primary = FplGreen, secondary = FplCyan, tertiary = FplPink,
                    background = FplDarkBg, surface = FplSurface,
                    onPrimary = FplPurple, onBackground = FplText, onSurface = FplText
                )
            } else {
                darkColorScheme(
                    primary = FplGreen, secondary = FplCyan, tertiary = FplPink,
                    background = FplDarkBg, surface = FplSurface,
                    onPrimary = FplPurple, onBackground = FplText, onSurface = FplText
                )
            }

            // أيقونات شريط الحالة تتبع ثيم التطبيق مش ثيم النظام
            val view = LocalView.current
            SideEffect {
                val window = (view.context as Activity).window
                WindowCompat.getInsetsController(window, view).apply {
                    isAppearanceLightStatusBars = isLight
                    isAppearanceLightNavigationBars = isLight
                }
            }

            ProvideAppLocalization(language = currentLanguage) {
                MaterialTheme(colorScheme = colorScheme, typography = FplTypography) {
                    FplMainScreen(
                        currentLanguage = currentLanguage,
                        onLanguageSelected = ::updateAppLanguage
                    )
                }
            }
        }
    }
}