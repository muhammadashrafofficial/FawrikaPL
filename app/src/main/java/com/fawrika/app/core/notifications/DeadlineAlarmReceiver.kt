package com.fawrika.app.core.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.content.edit
import com.fawrika.app.core.data.UserPrefs
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class DeadlineAlarmReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val gwId = intent.getIntExtra("gw_id", -1)
        val deadlineMillis = intent.getLongExtra("deadline_millis", 0L)
        if (gwId <= 0 || deadlineMillis <= System.currentTimeMillis()) return

        val appContext = context.applicationContext
        val userPrefs = UserPrefs(appContext)
        if (userPrefs.isLoaded) {
            deliverDeadlineAlarm(appContext, userPrefs, gwId, deadlineMillis)
        } else {
            val pendingResult = goAsync()
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    userPrefs.awaitLoaded()
                    deliverDeadlineAlarm(appContext, userPrefs, gwId, deadlineMillis)
                } finally {
                    pendingResult.finish()
                }
            }
        }
    }

    private fun deliverDeadlineAlarm(
        context: Context,
        userPrefs: UserPrefs,
        gwId: Int,
        deadlineMillis: Long
    ) {
        if (deadlineMillis <= System.currentTimeMillis()) return
        val prefs = context.getSharedPreferences(FPL_MAIN_PREFS_NAME, Context.MODE_PRIVATE)
        if (!userPrefs.deadlineNotificationsEnabled) return
        if (prefs.getInt("last_alerted_deadline_gw", -1) == gwId) return

        val minutesLeft = ((deadlineMillis - System.currentTimeMillis()) / 60_000L).coerceAtLeast(1)
        val localTimeFormat = SimpleDateFormat("hh:mm a", Locale.ENGLISH)
        val formattedDeadline = localTimeFormat.format(Date(deadlineMillis))

        val sent = FplNotificationHelper.sendNotification(
            context = context,
            title = "⏰ اقترب ديدلاين الجولة GW$gwId!",
            message = "متبقي $minutesLeft دقيقة فقط على إغلاق الانتقالات ($formattedDeadline). لا تنسَ حفظ تشكيلتك وتحديد الكابتن!",
            channelId = NotificationChannels.DEADLINE_ALERTS,
            uniqueKey = "deadline_gw_$gwId"
        )
        if (sent) prefs.edit { putInt("last_alerted_deadline_gw", gwId) }
    }
}
