// ==========================================
// File: MainActivity.kt
// ==========================================

package com.example.fawrikapl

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
import com.example.fawrikapl.core.designsystem.AppThemeMode
import com.example.fawrikapl.core.designsystem.FdrPalette
import com.example.fawrikapl.core.designsystem.ThemeState
import com.example.fawrikapl.core.localization.AppLanguage
import com.example.fawrikapl.core.localization.AppLanguageManager
import com.example.fawrikapl.core.localization.ProvideAppLocalization
import com.example.fawrikapl.core.notifications.FplAlertNotificationHelper
import com.example.fawrikapl.core.notifications.FplAlertsScheduler
import com.example.fawrikapl.main_activity.FplMainScreen
import com.example.fawrikapl.ui.theme.FplCyan
import com.example.fawrikapl.ui.theme.FplDarkBg
import com.example.fawrikapl.ui.theme.FplGreen
import com.example.fawrikapl.ui.theme.FplPink
import com.example.fawrikapl.ui.theme.FplPurple
import com.example.fawrikapl.ui.theme.FplSurface
import com.example.fawrikapl.ui.theme.FplText
import com.example.fawrikapl.ui.theme.FplTypography

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        enableEdgeToEdge()

        ThemeState.init(applicationContext)
        FdrPalette.init(applicationContext)
        FplAlertsScheduler.scheduleAll(applicationContext)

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

            var currentLanguage by remember {
                mutableStateOf(AppLanguageManager.getSavedLanguage(context))
            }

            fun updateAppLanguage(newLanguage: AppLanguage) {
                if (currentLanguage == newLanguage) return
                currentLanguage = newLanguage
                AppLanguageManager.saveLanguage(context, newLanguage)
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