package com.example.fawrikapl.core.designsystem

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.core.content.edit


enum class AppThemeMode(val id: Int, val titleAr: String) {
    DEFAULT(0, "FPL Mode"),
    DARK(1, "Dark Mode"),
    LIGHT(2, "Light Mode")
}

object ThemeState {
    var currentMode by mutableStateOf(AppThemeMode.DEFAULT)
        private set

    fun init(context: Context) {
        val prefs = context.getSharedPreferences("fpl_prefs", Context.MODE_PRIVATE)
        val savedId = prefs.getInt("app_theme_mode", 0)
        currentMode = AppThemeMode.entries.find { it.id == savedId } ?: AppThemeMode.DEFAULT
    }

    fun setTheme(context: Context, mode: AppThemeMode) {
        currentMode = mode
        context.getSharedPreferences("fpl_prefs", Context.MODE_PRIVATE)
            .edit {
                putInt("app_theme_mode", mode.id)
            }
    }
}

val FplDarkBg: Color
    get() = when (ThemeState.currentMode) {
        AppThemeMode.DEFAULT -> Color(0xFF140021)
        AppThemeMode.DARK -> Color(0xFF090C10)
        AppThemeMode.LIGHT -> Color(0xFFF0F4F8)
    }

val FplSurface: Color
    get() = when (ThemeState.currentMode) {
        AppThemeMode.DEFAULT -> Color(0xFF230038)
        AppThemeMode.DARK -> Color(0xFF161B22)
        AppThemeMode.LIGHT -> Color(0xFF1E293B)
    }

val FplPurple: Color
    get() = when (ThemeState.currentMode) {
        AppThemeMode.DEFAULT -> Color(0xFF37003C)
        AppThemeMode.DARK -> Color(0xFF0D1117)
        AppThemeMode.LIGHT -> Color(0xFF0F172A)
    }

val FplGreen: Color
    get() = when (ThemeState.currentMode) {
        AppThemeMode.DEFAULT -> Color(0xFF00FF87)
        AppThemeMode.DARK -> Color(0xFF00E676)
        AppThemeMode.LIGHT -> Color(0xFF10B981)
    }

val FplCyan: Color
    get() = when (ThemeState.currentMode) {
        AppThemeMode.DEFAULT -> Color(0xFF04F5FF)
        AppThemeMode.DARK -> Color(0xFF00E5FF)
        AppThemeMode.LIGHT -> Color(0xFF38BDF8)
    }

val FplPink: Color
    get() = when (ThemeState.currentMode) {
        AppThemeMode.DEFAULT -> Color(0xFFFF1751)
        AppThemeMode.DARK -> Color(0xFFFF4081)
        AppThemeMode.LIGHT -> Color(0xFFF43F5E)
    }
