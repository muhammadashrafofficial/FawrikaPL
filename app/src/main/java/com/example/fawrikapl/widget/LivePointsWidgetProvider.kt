package com.example.fawrikapl.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.widget.RemoteViews
import com.example.fawrikapl.MainActivity
import com.example.fawrikapl.R
import java.util.Locale
import kotlin.math.abs

class LivePointsWidgetProvider : AppWidgetProvider() {

    companion object {
        const val ACTION_REFRESH_WIDGET = "com.example.fawrikapl.widget.ACTION_REFRESH_WIDGET"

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
            val refreshIntent = Intent(context, LivePointsWidgetProvider::class.java).apply {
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
                val statusTag = if (snapshot.hasAnyLiveMatch) "GW${snapshot.gwId} LIVE" else "GW${snapshot.gwId}"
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
                    if (isUp) Color.parseColor("#00FF87") else Color.parseColor("#FF2882")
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
                    "Safety: ${snapshot.safetyScore} ($sign$margin)"
                )
                views.setTextColor(
                    R.id.tv_safety_line,
                    if (margin >= 0) Color.parseColor("#04F5FF") else Color.parseColor("#FF2882")
                )

                val p1 = snapshot.topContributors.getOrNull(0)
                val p2 = snapshot.topContributors.getOrNull(1)
                val p3 = snapshot.topContributors.getOrNull(2)

                views.setTextViewText(R.id.tv_p1_name, p1?.displayName ?: "—")
                views.setTextViewText(R.id.tv_p1_pts, "${p1?.totalPoints ?: 0} pts")

                views.setTextViewText(R.id.tv_p2_name, p2?.displayName ?: "—")
                views.setTextViewText(R.id.tv_p2_pts, "${p2?.totalPoints ?: 0} pts")

                views.setTextViewText(R.id.tv_p3_name, p3?.displayName ?: "—")
                views.setTextViewText(R.id.tv_p3_pts, "${p3?.totalPoints ?: 0} pts")

                val leftStr = when {
                    snapshot.playersLeftCount == 0 -> "All players finished"
                    snapshot.isCaptainLeft -> "${snapshot.playersLeftCount} left + (C) to play"
                    else -> "${snapshot.playersLeftCount} players left to play"
                }
                views.setTextViewText(R.id.tv_players_left, leftStr)
            } else {
                // مفيش snapshot من التطبيق لسه: منعرضش أصفار على إنها نقاط حقيقية
                views.setTextViewText(R.id.tv_gw_badge, "FPL")
                views.setTextViewText(R.id.tv_live_points, "—")
                views.setTextViewText(R.id.tv_live_rank, "—")
                views.setTextViewText(R.id.tv_rank_delta, "—")
                views.setTextViewText(R.id.tv_safety_line, "Open the app to load live points")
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

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        // الودجت مابيحسبش أي رقم بنفسه: بيرسم آخر snapshot التطبيق حفظه
        updateAllWidgets(context)
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == ACTION_REFRESH_WIDGET) {
            // إعادة رسم من الـsnapshot المحفوظ، مفيش حساب ولا طلب شبكة هنا
            updateAllWidgets(context)
        }
    }
}
