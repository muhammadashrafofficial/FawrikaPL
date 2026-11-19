package com.example.fawrikapl.core.localization

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.core.content.edit

private const val PREFS_NAME = "fpl_prefs"
private const val KEY_APP_LANGUAGE = "app_language"

val LocalAppStrings = staticCompositionLocalOf { StringsEn }
val LocalAppLanguage = staticCompositionLocalOf { AppLanguage.ENGLISH }

object AppLanguageManager {

    fun getSavedLanguage(context: Context): AppLanguage {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return AppLanguage.fromCode(prefs.getString(KEY_APP_LANGUAGE, AppLanguage.ENGLISH.code))
    }

    fun saveLanguage(context: Context, language: AppLanguage) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit { putString(KEY_APP_LANGUAGE, language.code) }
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