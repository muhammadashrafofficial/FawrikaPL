// ==========================================
// File: NotificationChannels.kt
// ==========================================

package com.fawrika.app.core.notifications

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.os.Build
import com.fawrika.app.core.localization.tr

object NotificationChannels {

    const val LIVE_MATCHES_AND_GOALS = "fawrika_ch_live_v2"
    const val DEADLINE_ALERTS = "fawrika_ch_deadline_v2"
    const val INJURIES_AND_NEWS = "fawrika_ch_injuries_v2"
    const val PRICE_CHANGES = "fawrika_ch_prices_v2"

    // القنوات القديمة ليتم حذفها من إعدادات النظام عند المستخدم
    private val LEGACY_CHANNEL_IDS = listOf(
        "fawrika_match_alerts",
        "match_live_events_channel",
        "fpl_live_alerts_channel"
    )

    fun registerAll(context: Context) {

        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        // 1. تنظيف القنوات القديمة من إعدادات التطبيق في الأندرويد
        LEGACY_CHANNEL_IDS.forEach { oldId ->
            manager.deleteNotificationChannel(oldId)
        }

        // 2. إنشاء القنوات الجديدة بتصنيف واضح وأولوية مناسبة لكل نوع
        val channels = listOf(
            NotificationChannel(
                LIVE_MATCHES_AND_GOALS,
                tr(context, "الأهداف وأحداث المباريات المباشرة", "Goals & Live Match Events"),
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = tr(
                    context,
                    "إشعارات الأهداف، الأسيست، البونص، وبداية ونهاية المباريات",
                    "Notifications for goals, assists, bonus points, kickoffs, and full-time"
                )
            },
            NotificationChannel(
                DEADLINE_ALERTS,
                tr(context, "تذكير الديدلاين", "Deadline Reminders"),
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = tr(
                    context,
                    "تنبيهات اقتراب موعد إغلاق الانتقالات للجولة",
                    "Alerts before the upcoming gameweek transfer deadline"
                )
            },
            NotificationChannel(
                INJURIES_AND_NEWS,
                tr(context, "الإصابات وأخبار اللاعبين", "Injuries & Player News"),
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = tr(
                    context,
                    "تحديثات إصابات اللاعبين وعودتهم للمشاركة",
                    "Updates on player injuries and return to availability"
                )
            },
            NotificationChannel(
                PRICE_CHANGES,
                tr(context, "تغيرات الأسعار", "Price Changes"),
                NotificationManager.IMPORTANCE_LOW // بدون صوت مزعج، تظهر في شريط الإشعارات بهدوء
            ).apply {
                description = tr(
                    context,
                    "ملخصات وتوقعات ارتفاع وانخفاض أسعار اللاعبين",
                    "Summaries and predictions for player price rises and falls"
                )
            }
        )

        manager.createNotificationChannels(channels)
    }
}
