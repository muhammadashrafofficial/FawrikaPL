package com.fawrika.app.core.notifications

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.OutOfQuotaPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.fawrika.app.MainActivity
import com.fawrika.app.R
import com.fawrika.app.core.data.AppDataStores
import com.fawrika.app.core.data.MainPrefsKeys
import com.fawrika.app.core.data.UserPrefs
import com.fawrika.app.core.localization.tr
import com.fawrika.app.core.model.PlayerDto
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

private const val LIVE_FAST_WORK_NAME = "fpl_live_match_fast_poll"
private const val PRICE_SNIPER_WORK_NAME = "fpl_daily_price_sniper"
private const val IMMEDIATE_EXPEDITED_WORK_NAME = "fpl_immediate_expedited_check"
private const val BG_WAKE_ALARM_REQUEST_CODE = 9411

object FplNotificationHelper {

    internal val deadlineAlertMutex = Mutex()

    fun savedNextDeadline(context: Context): Pair<Int, String>? {
        val prefs = AppDataStores.main.read(context)
        val id = prefs[MainPrefsKeys.NEXT_DEADLINE_GW_ID] ?: -1
        val iso = prefs[MainPrefsKeys.NEXT_DEADLINE_ISO].orEmpty()
        if (id <= 0 || iso.isBlank()) return null
        return id to iso
    }

    fun parseIsoDeadlineMillis(iso: String): Long {
        if (iso.isBlank()) return 0L
        val cleanIso = iso.trim()
        val formats = listOf(
            "yyyy-MM-dd'T'HH:mm:ss'Z'",
            "yyyy-MM-dd'T'HH:mm:ss.SSS'Z'",
            "yyyy-MM-dd'T'HH:mm:ssX"
        )
        for (pattern in formats) {
            try {
                val sdf = SimpleDateFormat(pattern, Locale.US).apply {
                    timeZone = TimeZone.getTimeZone("UTC")
                }
                val parsed = sdf.parse(cleanIso)?.time
                if (parsed != null && parsed > 0L) return parsed
            } catch (_: Exception) {
            }
        }
        return 0L
    }

    fun triggerImmediateCheck(context: Context) {
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()
        val request = OneTimeWorkRequestBuilder<FplNotificationWorker>()
            .setConstraints(constraints)
            .setExpedited(OutOfQuotaPolicy.RUN_AS_NON_EXPEDITED_WORK_REQUEST)
            .build()
        WorkManager.getInstance(context).enqueueUniqueWork(
            IMMEDIATE_EXPEDITED_WORK_NAME,
            ExistingWorkPolicy.REPLACE,
            request
        )
    }

    fun scheduleBackgroundWakeAlarm(context: Context, triggerAtMillis: Long) {
        val minSafeTrigger = System.currentTimeMillis() + 60_000L
        val safeTrigger = maxOf(triggerAtMillis, minSafeTrigger)
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, BackgroundCheckAlarmReceiver::class.java)
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            BG_WAKE_ALARM_REQUEST_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        setExactAlarmSafely(context, alarmManager, safeTrigger, pendingIntent)
    }

    fun nextDailyPriceWindowUtcMillis(): Long {
        val ukTz = TimeZone.getTimeZone("Europe/London")
        val nowUk = Calendar.getInstance(ukTz)
        val targetUk = Calendar.getInstance(ukTz).apply {
            set(Calendar.HOUR_OF_DAY, 1)
            set(Calendar.MINUTE, 31)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (!after(nowUk)) {
                add(Calendar.DAY_OF_YEAR, 1)
            }
        }
        return targetUk.timeInMillis
    }

    fun cancelDeadlineReminderAlarm(context: Context, gwIdOverride: Int? = null) {
        val prefs = AppDataStores.main.read(context)
        val gwId = gwIdOverride ?: prefs[MainPrefsKeys.NEXT_DEADLINE_GW_ID] ?: -1
        if (gwId <= 0) return
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, DeadlineAlarmReceiver::class.java)
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            gwId,
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (pendingIntent != null) {
            alarmManager.cancel(pendingIntent)
            pendingIntent.cancel()
        }
    }

    fun scheduleDeadlineReminderCheck(
        context: Context,
        deadlineEnabledOverride: Boolean? = null
    ) {
        val prefs = AppDataStores.main.read(context)
        val isEnabled = deadlineEnabledOverride ?: UserPrefs(context).deadlineNotificationsEnabled
        if (!isEnabled) return

        val gwId = prefs[MainPrefsKeys.NEXT_DEADLINE_GW_ID] ?: -1
        val deadlineIso = prefs[MainPrefsKeys.NEXT_DEADLINE_ISO].orEmpty()
        val deadlineMillis = parseIsoDeadlineMillis(deadlineIso)
        val now = System.currentTimeMillis()
        if (gwId <= 0 || deadlineMillis <= now) return

        val triggerAtMillis = deadlineMillis - (60 * 60 * 1000L)
        if (triggerAtMillis <= now) return

        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, DeadlineAlarmReceiver::class.java).apply {
            putExtra("gw_id", gwId)
            putExtra("deadline_millis", deadlineMillis)
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            gwId,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        setExactAlarmSafely(context, alarmManager, triggerAtMillis, pendingIntent)
    }

    private fun setExactAlarmSafely(
        context: Context,
        alarmManager: AlarmManager,
        triggerAtMillis: Long,
        pendingIntent: PendingIntent
    ) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            if (alarmManager.canScheduleExactAlarms()) {
                alarmManager.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerAtMillis,
                    pendingIntent
                )
            } else {
                alarmManager.setAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerAtMillis,
                    pendingIntent
                )
            }
        } else {
            alarmManager.setExactAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                triggerAtMillis,
                pendingIntent
            )
        }
    }

    fun evaluateAndSendDeadlineAlert(
        context: Context,
        deadlineEnabledOverride: Boolean? = null
    ) {
        val prefs = AppDataStores.main.read(context)
        val isEnabled = deadlineEnabledOverride ?: UserPrefs(context).deadlineNotificationsEnabled
        if (!isEnabled) return

        val gwId = prefs[MainPrefsKeys.NEXT_DEADLINE_GW_ID] ?: -1
        val deadlineIso = prefs[MainPrefsKeys.NEXT_DEADLINE_ISO].orEmpty()
        if (gwId <= 0 || deadlineIso.isBlank()) return

        val lastAlertedGw = prefs[MainPrefsKeys.LAST_ALERTED_DEADLINE_GW] ?: -1
        if (lastAlertedGw == gwId) return

        val deadlineMillis = parseIsoDeadlineMillis(deadlineIso)
        val now = System.currentTimeMillis()
        val remainingMillis = deadlineMillis - now

        val minWindowMs = 60 * 1000L
        val maxWindowMs = 75 * 60 * 1000L

        if (remainingMillis in minWindowMs..maxWindowMs) {
            val minutesLeft = (remainingMillis / (60 * 1000L)).coerceAtLeast(1)
            val localTimeFormat = SimpleDateFormat("hh:mm a", Locale.ENGLISH)
            val formattedDeadline = localTimeFormat.format(Date(deadlineMillis))

            val sent = sendNotification(
                context = context,
                title = tr(context, "⏰ اقترب ديدلاين الجولة GW$gwId!", "⏰ GW$gwId Deadline Approaching!"),
                message = tr(
                    context,
                    "متبقي $minutesLeft دقيقة فقط على إغلاق الانتقالات ($formattedDeadline). لا تنسَ حفظ تشكيلتك وتحديد الكابتن!",
                    "Only $minutesLeft min left until transfer deadline ($formattedDeadline). Don't forget to save your squad and pick your captain!"
                ),
                channelId = NotificationChannels.DEADLINE_ALERTS,
                uniqueKey = "deadline_gw_$gwId"
            )
            if (sent) {
                AppDataStores.main.editSync(context) { mutable ->
                    mutable[MainPrefsKeys.LAST_ALERTED_DEADLINE_GW] = gwId
                }
            }
        }
    }

    suspend fun evaluateAndSendSmartDeadlineAlert(
        context: Context,
        deadlineEnabledOverride: Boolean? = null
    ) = deadlineAlertMutex.withLock {
        val prefs = AppDataStores.main.awaitLoaded(context)
        val userPrefs = UserPrefs(context).apply { awaitLoaded() }
        val isEnabled = deadlineEnabledOverride ?: userPrefs.deadlineNotificationsEnabled
        if (!isEnabled) return@withLock

        val gwId = prefs[MainPrefsKeys.NEXT_DEADLINE_GW_ID] ?: -1
        val deadlineIso = prefs[MainPrefsKeys.NEXT_DEADLINE_ISO].orEmpty()
        if (gwId <= 0 || deadlineIso.isBlank()) return@withLock

        val lastAlertedGw = prefs[MainPrefsKeys.LAST_ALERTED_DEADLINE_GW] ?: -1
        if (lastAlertedGw == gwId) return@withLock

        val deadlineMillis = parseIsoDeadlineMillis(deadlineIso)
        val now = System.currentTimeMillis()
        val remainingMillis = deadlineMillis - now

        val minWindowMs = 60 * 1000L
        val maxWindowMs = 75 * 60 * 1000L

        if (remainingMillis in minWindowMs..maxWindowMs) {
            val minutesLeft = (remainingMillis / (60 * 1000L)).coerceAtLeast(1)
            val localTimeFormat = SimpleDateFormat("hh:mm a", Locale.ENGLISH)
            val formattedDeadline = localTimeFormat.format(Date(deadlineMillis))

            val checkResult = SmartPreDeadlineChecker.evaluate(
                context = context,
                userPrefs = userPrefs,
                targetGwId = gwId
            )

            val title = if (checkResult.hasIssues) {
                tr(context, "⚠️ تنبيه ذكي قبل ديدلاين GW$gwId!", "⚠️ Smart Alert Before GW$gwId Deadline!")
            } else {
                tr(context, "⏰ اقترب ديدلاين الجولة GW$gwId!", "⏰ GW$gwId Deadline Approaching!")
            }

            val sent = sendNotification(
                context = context,
                title = title,
                message = checkResult.formatBody(
                    context = context,
                    minutesLeft = minutesLeft,
                    formattedDeadline = formattedDeadline
                ),
                channelId = NotificationChannels.DEADLINE_ALERTS,
                uniqueKey = "deadline_gw_$gwId"
            )
            if (sent) {
                AppDataStores.main.editSuspend(context) { mutable ->
                    mutable[MainPrefsKeys.LAST_ALERTED_DEADLINE_GW] = gwId
                }
            }
        }
    }

    fun sendNotification(
        context: Context,
        title: String,
        message: String,
        player: PlayerDto? = null,
        channelId: String = NotificationChannels.LIVE_MATCHES_AND_GOALS,
        uniqueKey: String = "${player?.id ?: 0}|$title|$message"
    ): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            return false
        }

        val notificationManager = NotificationManagerCompat.from(context)
        if (!notificationManager.areNotificationsEnabled()) {
            return false
        }

        NotificationChannels.registerAll(context)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager =
                context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            if (manager.getNotificationChannel(channelId)?.importance == NotificationManager.IMPORTANCE_NONE) {
                return false
            }
        }
        val notificationId = uniqueKey.hashCode()

        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            player?.let { putExtra("player_id", it.id) }
        }

        val pendingIntent = PendingIntent.getActivity(
            context,
            notificationId,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val priority = when (channelId) {
            NotificationChannels.PRICE_CHANGES -> NotificationCompat.PRIORITY_LOW
            NotificationChannels.INJURIES_AND_NEWS -> NotificationCompat.PRIORITY_DEFAULT
            else -> NotificationCompat.PRIORITY_HIGH
        }
        val smallIcon = if (channelId == NotificationChannels.PRICE_CHANGES) {
            R.drawable.price_change
        } else {
            R.drawable.notification
        }

        val notification = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(smallIcon)
            .setContentTitle(title)
            .setContentText(message)
            .setStyle(NotificationCompat.BigTextStyle().bigText(message))
            .setPriority(priority)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        return try {
            notificationManager.notify(notificationId, notification)
            true
        } catch (_: SecurityException) {
            false
        }
    }

    fun schedulePeriodicChecks(context: Context) {
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()

        val request = PeriodicWorkRequestBuilder<FplNotificationWorker>(15, TimeUnit.MINUTES)
            .setConstraints(constraints)
            .build()

        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            "fpl_live_monitor_work",
            ExistingPeriodicWorkPolicy.KEEP,
            request
        )

        scheduleDailyPriceWindowCheck(context)
    }

    fun scheduleDailyPriceWindowCheck(context: Context) {
        val delayMs = (nextDailyPriceWindowUtcMillis() - System.currentTimeMillis()).coerceAtLeast(60_000L)
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()

        val sniperRequest = OneTimeWorkRequestBuilder<FplNotificationWorker>()
            .setInitialDelay(delayMs, TimeUnit.MILLISECONDS)
            .setConstraints(constraints)
            .build()

        WorkManager.getInstance(context).enqueueUniqueWork(
            PRICE_SNIPER_WORK_NAME,
            ExistingWorkPolicy.KEEP,
            sniperRequest
        )
    }

    fun scheduleNextFastCheck(context: Context, delayMinutes: Long = 5) {
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()

        val fastRequest = OneTimeWorkRequestBuilder<FplNotificationWorker>()
            .setInitialDelay(delayMinutes, TimeUnit.MINUTES)
            .setConstraints(constraints)
            .build()

        WorkManager.getInstance(context).enqueueUniqueWork(
            LIVE_FAST_WORK_NAME,
            ExistingWorkPolicy.REPLACE,
            fastRequest
        )
    }
}
