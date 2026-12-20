package com.fawrika.app.core.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.fawrika.app.core.data.AppDataStores
import com.fawrika.app.core.data.MainPrefsKeys
import com.fawrika.app.core.data.UserPrefs
import com.fawrika.app.core.localization.tr
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.withLock

class DeadlineAlarmReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val gwId = intent.getIntExtra("gw_id", -1)
        val deadlineMillis = intent.getLongExtra("deadline_millis", 0L)
        if (gwId <= 0 || deadlineMillis <= System.currentTimeMillis()) return

        val appContext = context.applicationContext
        val pendingResult = goAsync()
        receiverScope.launch {
            try {
                val userPrefs = UserPrefs(appContext).apply { awaitLoaded() }
                deliverDeadlineAlarm(appContext, userPrefs, gwId, deadlineMillis)
            } finally {
                pendingResult.finish()
            }
        }
    }

    private suspend fun deliverDeadlineAlarm(
        context: Context,
        userPrefs: UserPrefs,
        gwId: Int,
        deadlineMillis: Long
    ) = FplNotificationHelper.deadlineAlertMutex.withLock {
        if (deadlineMillis <= System.currentTimeMillis()) return@withLock
        val prefs = AppDataStores.main.awaitLoaded(context)
        if (!userPrefs.deadlineNotificationsEnabled) return@withLock
        if ((prefs[MainPrefsKeys.LAST_ALERTED_DEADLINE_GW] ?: -1) == gwId) return@withLock

        val minutesLeft = ((deadlineMillis - System.currentTimeMillis()) / 60_000L).coerceAtLeast(1)
        val localTimeFormat = SimpleDateFormat("hh:mm a", Locale.ENGLISH)
        val formattedDeadline = localTimeFormat.format(Date(deadlineMillis))

        val checkResult = SmartPreDeadlineChecker.evaluate(
            context = context,
            userPrefs = userPrefs,
            targetGwId = gwId
        )

        val title = if (checkResult.hasIssues) {
            tr(
                context,
                "⚠️ تنبيه ذكي قبل ديدلاين GW$gwId!",
                "⚠️ Smart Alert Before GW$gwId Deadline!"
            )
        } else {
            tr(
                context,
                "⏰ اقترب ديدلاين الجولة GW$gwId!",
                "⏰ GW$gwId Deadline Approaching!"
            )
        }

        val message = checkResult.formatBody(
            context = context,
            minutesLeft = minutesLeft,
            formattedDeadline = formattedDeadline
        )

        val sent = FplNotificationHelper.sendNotification(
            context = context,
            title = title,
            message = message,
            channelId = NotificationChannels.DEADLINE_ALERTS,
            uniqueKey = "deadline_gw_$gwId"
        )
        if (sent) {
            AppDataStores.main.editSuspend(context) { mutable ->
                mutable[MainPrefsKeys.LAST_ALERTED_DEADLINE_GW] = gwId
            }
        }
    }

    private companion object {
        val receiverScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    }
}
