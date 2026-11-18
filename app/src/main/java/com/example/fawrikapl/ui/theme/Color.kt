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
        AppThemeMode.LIGHT -> Color(0xFFF1F5F9)
    }

val FplSurface: Color
    get() = when (ThemeState.currentMode) {
        AppThemeMode.DEFAULT -> Color(0xFF230038)
        AppThemeMode.DARK -> Color(0xFF161B22)
        AppThemeMode.LIGHT -> Color(0xFFFFFFFF)
    }




val FplText: Color
    get() = when (ThemeState.currentMode) {
        AppThemeMode.LIGHT -> Color(0xFF0F172A)
        else -> Color.White
    }

val FplGradientTop: Color
    get() = when (ThemeState.currentMode) {
        AppThemeMode.DEFAULT -> Color(0xFF37003C)
        AppThemeMode.DARK -> Color(0xFF0D1117)
        AppThemeMode.LIGHT -> Color(0xFFE2E8F0)
    }

val FplPurple: Color
    get() = when (ThemeState.currentMode) {
        AppThemeMode.DEFAULT -> Color(0xFF37003C)
        AppThemeMode.DARK -> Color(0xFF0D1117)
        AppThemeMode.LIGHT -> Color(0xFF24293F)
    }


val FplGreen: Color
    get() = when (ThemeState.currentMode) {
        AppThemeMode.DEFAULT -> Color(0xFF00FF87)
        AppThemeMode.DARK -> Color(0xFF00E676)
        AppThemeMode.LIGHT -> Color(0xFF059669)
    }

val FplCyan: Color
    get() = when (ThemeState.currentMode) {
        AppThemeMode.DEFAULT -> Color(0xFF04F5FF)
        AppThemeMode.DARK -> Color(0xFF00E5FF)
        AppThemeMode.LIGHT -> Color(0xFF0284C7)
    }

val FplPink: Color
    get() = when (ThemeState.currentMode) {
        AppThemeMode.DEFAULT -> Color(0xFFFF1751)
        AppThemeMode.DARK -> Color(0xFFFF4081)
        AppThemeMode.LIGHT -> Color(0xFFE11D48)
    }

