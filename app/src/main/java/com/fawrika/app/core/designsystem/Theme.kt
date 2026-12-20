// ==========================================
// File: Theme.kt
// ==========================================

package com.fawrika.app.core.designsystem

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.fawrika.app.core.data.AppDataStores
import com.fawrika.app.core.data.MainPrefsKeys
import com.fawrika.app.widget.LivePointsWidgetProvider

enum class AppThemeMode(val id: Int, val titleAr: String) {
    LIGHT(2, "Light Mode"),
    DARK(3, "Dark Mode");

    fun localizedTitle(isArabic: Boolean): String = when (this) {
        LIGHT -> if (isArabic) "الوضع الفاتح" else "Light Mode"
        DARK -> if (isArabic) "الوضع الداكن" else "Dark Mode"
    }
}

object ThemeState {
    var currentMode by mutableStateOf(AppThemeMode.DARK)
        private set

    private var listenerRegistered = false

    fun init(context: Context) {
        val prefs = AppDataStores.main.read(context)
        val savedId = prefs[MainPrefsKeys.APP_THEME_MODE] ?: AppThemeMode.DARK.id
        currentMode = AppThemeMode.entries.find { it.id == savedId } ?: AppThemeMode.DARK
        if (!listenerRegistered) {
            listenerRegistered = true
            AppDataStores.main.addListener { updated ->
                val id = updated[MainPrefsKeys.APP_THEME_MODE] ?: AppThemeMode.DARK.id
                val resolved = AppThemeMode.entries.find { it.id == id } ?: AppThemeMode.DARK
                if (currentMode != resolved) {
                    currentMode = resolved
                }
            }
        }
    }

    fun setTheme(context: Context, mode: AppThemeMode) {
        currentMode = mode
        AppDataStores.main.editAsync(context) { prefs ->
            prefs[MainPrefsKeys.APP_THEME_MODE] = mode.id
        }
        // الودجت بيتلون بنفس ثيم التطبيق، فبنرسمه تاني فوراً
        LivePointsWidgetProvider.updateAllWidgets(context)
    }
}
