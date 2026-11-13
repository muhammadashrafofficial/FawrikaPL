package com.example.fawrikapl.ui.theme

import androidx.compose.ui.graphics.Color
import com.example.fawrikapl.core.designsystem.AppThemeMode
import com.example.fawrikapl.core.designsystem.ThemeState



val Purple80 = Color(0xFFD0BCFF)
val PurpleGrey80 = Color(0xFFCCC2DC)
val Pink80 = Color(0xFFEFB8C8)

val Purple40 = Color(0xFF6650a4)
val PurpleGrey40 = Color(0xFF625b71)
val Pink40 = Color(0xFF7D5260)
val FplSilver = Color(0xFFB0BEC5)

val FplOrange = Color(0xFFFF9800)





val FplDarkBg: Color
    get() = when (ThemeState.currentMode) {
        AppThemeMode.DEFAULT -> Color(0xFF140021)
        AppThemeMode.DARK -> Color(0xFF090C10)
        AppThemeMode.LIGHT -> Color(0xFF949CA4)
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