// ==========================================
// File: FdrPalette.kt
// ==========================================

package com.fawrika.app.core.designsystem

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import com.fawrika.app.core.data.AppDataStores
import com.fawrika.app.core.data.MainPrefsKeys

enum class FdrPaletteMode(val id: Int, val title: String) {
    CLASSIC(0, "Classic (green / red)"),
    COLOR_BLIND(1, "Color-blind friendly (blue / orange)");

    fun localizedTitle(isArabic: Boolean): String = when (this) {
        CLASSIC -> if (isArabic) "كلاسيكي (أخضر / أحمر)" else "Classic (green / red)"
        COLOR_BLIND -> if (isArabic) "مناسب لعمى الألوان (أزرق / برتقالي)" else "Color-blind friendly (blue / orange)"
    }
}

object FdrPalette {
    var mode by mutableStateOf(FdrPaletteMode.CLASSIC)
        private set

    private var listenerRegistered = false

    /** في وضع عمى الألوان بنعرض رقم الصعوبة جوه الخلية كمان، عشان اللون مش هو المؤشر الوحيد. */
    val showNumbers: Boolean get() = mode == FdrPaletteMode.COLOR_BLIND

    fun init(context: Context) {
        val prefs = AppDataStores.main.read(context)
        val savedId = prefs[MainPrefsKeys.FDR_PALETTE_MODE] ?: 0
        mode = FdrPaletteMode.entries.find { it.id == savedId } ?: FdrPaletteMode.CLASSIC
        if (!listenerRegistered) {
            listenerRegistered = true
            AppDataStores.main.addListener { updated ->
                val id = updated[MainPrefsKeys.FDR_PALETTE_MODE] ?: 0
                val resolved = FdrPaletteMode.entries.find { it.id == id } ?: FdrPaletteMode.CLASSIC
                if (mode != resolved) {
                    mode = resolved
                }
            }
        }
    }

    fun setMode(context: Context, newMode: FdrPaletteMode) {
        mode = newMode
        AppDataStores.main.editAsync(context) { prefs ->
            prefs[MainPrefsKeys.FDR_PALETTE_MODE] = newMode.id
        }
    }

    fun bg(difficulty: Int): Color = bgFor(mode, difficulty)
    fun text(difficulty: Int): Color = textFor(mode, difficulty)

    fun bgFor(mode: FdrPaletteMode, difficulty: Int): Color = when (mode) {
        FdrPaletteMode.CLASSIC -> when (difficulty) {
            1 -> Color(0xFF375523)
            2 -> Color(0xFF01FC7A)
            3 -> Color(0xFFE7E7E7)
            4 -> Color(0xFFFF1751)
            5 -> Color(0xFF80072D)
            else -> Color.Gray
        }
        // أزرق ← رمادي ← برتقالي: يتفرق حتى مع عمى الأحمر/الأخضر
        FdrPaletteMode.COLOR_BLIND -> when (difficulty) {
            1 -> Color(0xFF1F4E9C)
            2 -> Color(0xFF8DBBE8)
            3 -> Color(0xFFE7E7E7)
            4 -> Color(0xFFF4A259)
            5 -> Color(0xFFB3261E)
            else -> Color.Gray
        }
    }

    fun textFor(mode: FdrPaletteMode, difficulty: Int): Color = when (mode) {
        FdrPaletteMode.CLASSIC -> if (difficulty == 2 || difficulty == 3) Color.Black else Color.White
        FdrPaletteMode.COLOR_BLIND -> if (difficulty in 2..4) Color.Black else Color.White
    }
}
