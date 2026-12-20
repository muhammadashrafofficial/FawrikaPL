package com.fawrika.app.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.widget.RemoteViews
import com.fawrika.app.MainActivity
import com.fawrika.app.R
import com.fawrika.app.core.data.AppDataStores
import com.fawrika.app.core.data.MainPrefsKeys
import com.fawrika.app.core.designsystem.AppThemeMode
import com.fawrika.app.core.localization.tr
import java.util.Locale
import kotlin.math.abs
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

// ألوان الودجت من ثيم التطبيق (core/designsystem/Color.kt): نفس الدرجات، ونفس الوضع اللي المستخدم مختاره جوه التطبيق
private class WidgetPalette(
    val cardBg: Int,
    val rowBg: Int,
    val refreshIcon: Int,
    val clockIcon: Int,
    val divider: Int,
    val primary: Int,
    val secondary: Int,
    val green: Int,
    val pink: Int,
    val cyan: Int
)

private val DarkWidgetPalette = WidgetPalette(
    cardBg = R.drawable.widget_bg_card_dark,
    rowBg = R.drawable.widget_row_bg_dark,
    refreshIcon = R.drawable.ic_widget_refresh_dark,
    clockIcon = R.drawable.ic_widget_clock_dark,
    divider = Color.parseColor("#1FF5F5F5"),
    primary = Color.parseColor("#F5F5F5"),
    secondary = Color.parseColor("#99F5F5F5"),
    green = Color.parseColor("#059669"),
    pink = Color.parseColor("#F43F5E"),
    cyan = Color.parseColor("#38BDF8")
)

private val LightWidgetPalette = WidgetPalette(
    cardBg = R.drawable.widget_bg_card_light,
    rowBg = R.drawable.widget_row_bg_light,
    refreshIcon = R.drawable.ic_widget_refresh_light,
    clockIcon = R.drawable.ic_widget_clock_light,
    divider = Color.parseColor("#1F0F172A"),
    primary = Color.parseColor("#0F172A"),
    secondary = Color.parseColor("#990F172A"),
    green = Color.parseColor("#059669"),
    pink = Color.parseColor("#E11D48"),
    cyan = Color.parseColor("#0284C7")
)

private fun paletteFor(context: Context): WidgetPalette {
    val prefs = AppDataStores.main.read(context)
    val savedMode = prefs[MainPrefsKeys.APP_THEME_MODE] ?: AppThemeMode.DARK.id
    return if (savedMode == AppThemeMode.LIGHT.id) LightWidgetPalette else DarkWidgetPalette
}

private fun applyPalette(views: RemoteViews, p: WidgetPalette) {
    views.setInt(R.id.widget_root, "setBackgroundResource", p.cardBg)
    views.setInt(R.id.row_player_1, "setBackgroundResource", p.rowBg)
    views.setInt(R.id.row_player_2, "setBackgroundResource", p.rowBg)
    views.setInt(R.id.row_player_3, "setBackgroundResource", p.rowBg)
    views.setInt(R.id.divider_v, "setBackgroundColor", p.divider)
    views.setImageViewResource(R.id.btn_refresh_widget, p.refreshIcon)
    views.setImageViewResource(R.id.icon_clock, p.clockIcon)
    views.setTextColor(R.id.tv_live_points, p.green)
    views.setTextColor(R.id.tv_pts_label, p.green)
    views.setTextColor(R.id.tv_rank_label, p.secondary)
    views.setTextColor(R.id.tv_live_rank, p.primary)
    views.setTextColor(R.id.tv_contrib_label, p.secondary)
    views.setTextColor(R.id.tv_p1_name, p.primary)
    views.setTextColor(R.id.tv_p2_name, p.primary)
    views.setTextColor(R.id.tv_p3_name, p.primary)
    views.setTextColor(R.id.tv_p1_pts, p.green)
    views.setTextColor(R.id.tv_p2_pts, p.green)
    views.setTextColor(R.id.tv_p3_pts, p.green)
    views.setTextColor(R.id.tv_players_left, p.cyan)
}

class LivePointsWidgetProvider : AppWidgetProvider() {

    companion object {
        const val ACTION_REFRESH_WIDGET = "com.fawrika.app.widget.ACTION_REFRESH_WIDGET"

        fun updateAllWidgets(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(
                ComponentName(context, LivePointsWidgetProvider::class.java)
            )
            if (ids.isNotEmpty()) {
                val snapshot = LiveWidgetStorage.loadSnapshot(context)
                ids.forEach { appWidgetId ->
                    renderWidget(context, manager, appWidgetId, snapshot)
                }
            }
        }

        private fun renderWidget(
            context: Context,
            appWidgetManager: AppWidgetManager,
            appWidgetId: Int,
            snapshot: LiveWidgetSnapshot?
        ) {
            val views = RemoteViews(context.packageName, R.layout.widget_live_points)
            val palette = paletteFor(context)
            applyPalette(views, palette)

            // فتح التطبيق عند الضغط على الكارت
            val openAppIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val openAppPending = PendingIntent.getActivity(
                context,
                0,
                openAppIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_root, openAppPending)

            // زر التحديث الفوري في الزاوية اليمنى
            val refreshIntent = Intent(context, WidgetRefreshReceiver::class.java).apply {
                action = ACTION_REFRESH_WIDGET
            }
            val refreshPending = PendingIntent.getBroadcast(
                context,
                1,
                refreshIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.btn_refresh_widget, refreshPending)

            if (snapshot != null) {
                val statusTag = if (snapshot.hasAnyLiveMatch) tr(context, "جولة ${snapshot.gwId} مباشر", "GW${snapshot.gwId} LIVE") else tr(context, "جولة ${snapshot.gwId}", "GW${snapshot.gwId}")
                views.setTextViewText(R.id.tv_gw_badge, statusTag)
                views.setTextViewText(R.id.tv_live_points, "${snapshot.liveGwPoints}")
                views.setTextViewText(
                    R.id.tv_live_rank,
                    String.format(Locale.US, "%,d", snapshot.liveOverallRank)
                )

                val isUp = snapshot.rankDelta >= 0
                val deltaFormatted = String.format(Locale.US, "%,d", abs(snapshot.rankDelta))
                views.setTextViewText(
                    R.id.tv_rank_delta,
                    if (snapshot.rankDelta == 0) "• 0" else "${if (isUp) "▲ +" else "▼ -"}$deltaFormatted"
                )
                views.setTextColor(
                    R.id.tv_rank_delta,
                    if (isUp) palette.green else palette.pink
                )
                views.setInt(
                    R.id.tv_rank_delta,
                    "setBackgroundResource",
                    if (isUp) R.drawable.widget_pill_delta_up else R.drawable.widget_pill_delta_down
                )

                val margin = snapshot.liveGwPoints - snapshot.safetyScore
                val sign = if (margin >= 0) "+" else ""
                views.setTextViewText(
                    R.id.tv_safety_line,
                    tr(context, "الأمان: ${snapshot.safetyScore} ($sign$margin)", "Safety: ${snapshot.safetyScore} ($sign$margin)")
                )
                val safetyColor = if (margin >= 0) palette.green else palette.pink
                views.setTextColor(R.id.tv_safety_line, safetyColor)
                views.setInt(R.id.bar_safety, "setBackgroundColor", safetyColor)

                val p1 = snapshot.topContributors.getOrNull(0)
                val p2 = snapshot.topContributors.getOrNull(1)
                val p3 = snapshot.topContributors.getOrNull(2)

                val ptsSuffix = tr(context, "نقطة", "pts")
                views.setTextViewText(R.id.tv_p1_name, p1?.displayName ?: "—")
                views.setTextViewText(R.id.tv_p1_pts, "${p1?.totalPoints ?: 0} $ptsSuffix")

                views.setTextViewText(R.id.tv_p2_name, p2?.displayName ?: "—")
                views.setTextViewText(R.id.tv_p2_pts, "${p2?.totalPoints ?: 0} $ptsSuffix")

                views.setTextViewText(R.id.tv_p3_name, p3?.displayName ?: "—")
                views.setTextViewText(R.id.tv_p3_pts, "${p3?.totalPoints ?: 0} $ptsSuffix")

                val leftStr = when {
                    snapshot.playersLeftCount == 0 -> tr(context, "انتهى جميع اللاعبين", "All players finished")
                    snapshot.isCaptainLeft -> tr(context, "متبقي ${snapshot.playersLeftCount} + (C)", "${snapshot.playersLeftCount} left + (C) to play")
                    else -> tr(context, "متبقي ${snapshot.playersLeftCount} لاعبين", "${snapshot.playersLeftCount} players left to play")
                }
                views.setTextViewText(R.id.tv_players_left, leftStr)
            } else {
                // مفيش snapshot من التطبيق لسه: منعرضش أصفار على إنها نقاط حقيقية
                views.setTextColor(R.id.tv_rank_delta, palette.green)
                views.setTextColor(R.id.tv_safety_line, palette.secondary)
                views.setInt(R.id.bar_safety, "setBackgroundColor", palette.secondary)
                views.setTextViewText(R.id.tv_gw_badge, "FPL")
                views.setTextViewText(R.id.tv_live_points, "—")
                views.setTextViewText(R.id.tv_live_rank, "—")
                views.setTextViewText(R.id.tv_rank_delta, "—")
                views.setTextViewText(R.id.tv_safety_line, tr(context, "افتح التطبيق لتحميل النقاط المباشرة", "Open the app to load live points"))
                views.setTextViewText(R.id.tv_p1_name, "—")
                views.setTextViewText(R.id.tv_p1_pts, "")
                views.setTextViewText(R.id.tv_p2_name, "—")
                views.setTextViewText(R.id.tv_p2_pts, "")
                views.setTextViewText(R.id.tv_p3_name, "—")
                views.setTextViewText(R.id.tv_p3_pts, "")
                views.setTextViewText(R.id.tv_players_left, "")
            }

            appWidgetManager.updateAppWidget(appWidgetId, views)
        }
    }

    // الودجت مابيحسبش أي رقم بنفسه: بيرسم آخر snapshot التطبيق حفظه
    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        if (AppDataStores.liveWidget.isLoaded && AppDataStores.main.isLoaded) {
            updateAllWidgets(context)
        } else {
            val appCtx = context.applicationContext
            val pendingResult = goAsync()
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    AppDataStores.main.awaitLoaded(appCtx)
                    AppDataStores.liveWidget.awaitLoaded(appCtx)
                    updateAllWidgets(appCtx)
                } finally {
                    pendingResult.finish()
                }
            }
        }
    }
}

class WidgetRefreshReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != LivePointsWidgetProvider.ACTION_REFRESH_WIDGET) return
        // إعادة رسم من الـsnapshot المحفوظ، مفيش حساب ولا طلب شبكة هنا
        if (AppDataStores.liveWidget.isLoaded && AppDataStores.main.isLoaded) {
            LivePointsWidgetProvider.updateAllWidgets(context)
        } else {
            val appCtx = context.applicationContext
            val pendingResult = goAsync()
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    AppDataStores.main.awaitLoaded(appCtx)
                    AppDataStores.liveWidget.awaitLoaded(appCtx)
                    LivePointsWidgetProvider.updateAllWidgets(appCtx)
                } finally {
                    pendingResult.finish()
                }
            }
        }
    }
}
