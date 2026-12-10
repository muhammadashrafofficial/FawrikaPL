// ==========================================
// File: Theme.kt
// ==========================================

package com.example.fawrikapl.core.designsystem

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.edit
import com.example.fawrikapl.widget.LivePointsWidgetProvider

enum class AppThemeMode(val id: Int, val titleAr: String) {
    LIGHT(2, "Light Mode"),
    DARK(3, "Dark Mode")
}

object ThemeState {
    var currentMode by mutableStateOf(AppThemeMode.DARK)
        private set

    fun init(context: Context) {
        val prefs = context.getSharedPreferences("fpl_prefs", Context.MODE_PRIVATE)
        val savedId = prefs.getInt("app_theme_mode", AppThemeMode.DARK.id)
        currentMode = AppThemeMode.entries.find { it.id == savedId } ?: AppThemeMode.DARK
    }

    fun setTheme(context: Context, mode: AppThemeMode) {
        currentMode = mode
        context.getSharedPreferences("fpl_prefs", Context.MODE_PRIVATE)
            .edit {
                putInt("app_theme_mode", mode.id)
            }
        // الودجت بيتلون بنفس ثيم التطبيق، فبنرسمه تاني فوراً
        LivePointsWidgetProvider.updateAllWidgets(context)
    }
}
