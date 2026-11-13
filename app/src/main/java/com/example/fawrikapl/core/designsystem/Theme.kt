package com.example.fawrikapl.core.designsystem

import android.content.Context
import android.os.Build
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import com.example.fawrikapl.ui.theme.FplGreen
import com.example.fawrikapl.ui.theme.FplPink
import com.example.fawrikapl.ui.theme.FplPurple
import com.example.fawrikapl.ui.theme.FplSurface
import com.example.fawrikapl.ui.theme.Typography

private val FplDarkColorScheme = darkColorScheme(
    primary = FplGreen,
    secondary = FplPink,
    tertiary = FplGreen,
    background = FplPurple,
    surface = FplSurface,
    onPrimary = FplPurple,
    onSecondary = Color.White,
    onBackground = Color.White,
    onSurface = Color.White
)


@Composable
fun FawrikaPLTheme(
    darkTheme: Boolean = true,
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        else -> FplDarkColorScheme
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}


enum class AppThemeMode(val id: Int, val titleAr: String, val subtitleAr: String) {
    DEFAULT(0, "FPL", "ثيم الفانتازي البنفسجي والأخضر الأساسي"),
    DARK(1, "Dark", "أسود عميق مريح للعين وموفر للبطارية"),
    LIGHT(2, "Light", "خلفية نهارية ساطعة وهادئة")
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
            .edit()
            .putInt("app_theme_mode", mode.id)
            .apply()
    }
}

val FplDarkBg: Color
    get() = when (ThemeState.currentMode) {
        AppThemeMode.DEFAULT -> Color(0xFF140021) // البنفسجي الغامق الحالي
        AppThemeMode.DARK -> Color(0xFF090C10)    // أسود AMOLED
        AppThemeMode.LIGHT -> Color(0xFFF0F4F8)   // رمادي ثلجي فاتح للخلفية
    }

val FplSurface: Color
    get() = when (ThemeState.currentMode) {
        AppThemeMode.DEFAULT -> Color(0xFF230038) // لون الكروت الحالي
        AppThemeMode.DARK -> Color(0xFF161B22)    // رمادي فحمي داكن للكروت
        AppThemeMode.LIGHT -> Color(0xFF1E293B)   // كحلي عصري يحافظ على وضوح النصوص البيضاء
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
