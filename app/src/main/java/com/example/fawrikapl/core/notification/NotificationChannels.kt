// ==========================================
// File: NotificationChannels.kt
// ==========================================

package com.example.fawrikapl.core.notification

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.os.Build

object NotificationChannels {

    // IDs جديدة تماماً لتجاوز إعدادات القنوات القديمة المخزنة على أجهزة المستخدمين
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
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return

        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        // 1. تنظيف القنوات القديمة من إعدادات التطبيق في الأندرويد
        LEGACY_CHANNEL_IDS.forEach { oldId ->
            manager.deleteNotificationChannel(oldId)
        }

        // 2. إنشاء القنوات الجديدة بتصنيف واضح وأولوية مناسبة لكل نوع
        val channels = listOf(
            NotificationChannel(
                LIVE_MATCHES_AND_GOALS,
                "الأهداف وأحداث المباريات المباشرة",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "إشعارات الأهداف، الأسيست، البونص، وبداية ونهاية المباريات"
            },
            NotificationChannel(
                DEADLINE_ALERTS,
                "تذكير الديدلاين",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "تنبيهات اقتراب موعد إغلاق الانتقالات للجولة"
            },
            NotificationChannel(
                INJURIES_AND_NEWS,
                "الإصابات وأخبار اللاعبين",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "تحديثات إصابات اللاعبين وعودتهم للمشاركة"
            },
            NotificationChannel(
                PRICE_CHANGES,
                "تغيرات الأسعار",
                NotificationManager.IMPORTANCE_LOW // بدون صوت مزعج، تظهر في شريط الإشعارات بهدوء
            ).apply {
                description = "ملخصات وتوقعات ارتفاع وانخفاض أسعار اللاعبين"
            }
        )

        manager.createNotificationChannels(channels)
    }
}
