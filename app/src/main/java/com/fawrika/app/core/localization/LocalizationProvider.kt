package com.fawrika.app.core.localization

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import com.fawrika.app.core.data.AppDataStores
import com.fawrika.app.core.data.MainPrefsKeys

val LocalAppStrings = staticCompositionLocalOf { StringsEn }
val LocalAppLanguage = staticCompositionLocalOf { AppLanguage.ENGLISH }

object AppLanguageManager {

    var currentLanguage by mutableStateOf(AppLanguage.ENGLISH)
        private set

    private var listenerRegistered = false

    fun init(context: Context) {
        currentLanguage = getSavedLanguage(context)
        if (!listenerRegistered) {
            listenerRegistered = true
            AppDataStores.main.addListener { updated ->
                val resolved = AppLanguage.fromCode(updated[MainPrefsKeys.APP_LANGUAGE] ?: AppLanguage.ENGLISH.code)
                if (currentLanguage != resolved) {
                    currentLanguage = resolved
                }
            }
        }
    }

    fun getSavedLanguage(context: Context): AppLanguage {
        if (listenerRegistered) return currentLanguage
        val prefs = AppDataStores.main.read(context)
        return AppLanguage.fromCode(prefs[MainPrefsKeys.APP_LANGUAGE] ?: AppLanguage.ENGLISH.code)
    }

    fun saveLanguage(context: Context, language: AppLanguage) {
        currentLanguage = language
        AppDataStores.main.editAsync(context) { prefs ->
            prefs[MainPrefsKeys.APP_LANGUAGE] = language.code
        }
    }

    fun getStrings(language: AppLanguage): AppStrings =
        if (language == AppLanguage.ARABIC) StringsAr else StringsEn

    // مفيدة للاستخدام خارج Compose مثل إشعارات FplNotificationWorker
    fun getStrings(context: Context): AppStrings =
        getStrings(getSavedLanguage(context))
}

@Composable
fun ProvideAppLocalization(
    language: AppLanguage,
    content: @Composable () -> Unit
) {
    val strings = AppLanguageManager.getStrings(language)
    val layoutDirection = if (language == AppLanguage.ARABIC) {
        LayoutDirection.Rtl
    } else {
        LayoutDirection.Ltr
    }

    CompositionLocalProvider(
        LocalAppLanguage provides language,
        LocalAppStrings provides strings,
        LocalLayoutDirection provides layoutDirection,
        content = content
    )
}

@Composable
fun tr(ar: String, en: String): String =
    if (LocalAppLanguage.current == AppLanguage.ARABIC) ar else en

fun tr(context: Context, ar: String, en: String): String =
    if (AppLanguageManager.getSavedLanguage(context) == AppLanguage.ARABIC) ar else en

fun tr(language: AppLanguage, ar: String, en: String): String =
    if (language == AppLanguage.ARABIC) ar else en

