package com.fawrika.app.core.notifications

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.ServiceInfo
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.ForegroundInfo
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.OutOfQuotaPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.fawrika.app.R
import com.fawrika.app.core.localization.tr
import java.util.Calendar
import java.util.TimeZone
import java.util.concurrent.TimeUnit

class PriceAlertsWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun getForegroundInfo(): ForegroundInfo {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = applicationContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val ch = NotificationChannel(
                "fawrika_bg_sync_silent",
                tr(applicationContext, "مزامنة الإشعارات في الخلفية", "Background Notification Sync"),
                NotificationManager.IMPORTANCE_LOW
            ).apply { setShowBadge(false) }
            nm.createNotificationChannel(ch)
        }
        val notification = NotificationCompat.Builder(applicationContext, "fawrika_bg_sync_silent")
            .setSmallIcon(R.drawable.notification)
            .setContentTitle(applicationContext.getString(R.string.app_name))
            .setContentText(tr(applicationContext, "جاري فحص توقعات الأسعار...", "Checking price predictions..."))
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setOngoing(true)
            .build()
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ForegroundInfo(9413, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC)
        } else {
            ForegroundInfo(9413, notification)
        }
    }

    override suspend fun doWork(): Result {
        val completed = FplAlertsEngines.checkAndNotifyPriceChanges(applicationContext)
        if (completed) {
            FplAlertsScheduler.scheduleAll(applicationContext)
        }
        return if (completed) Result.success() else Result.retry()
    }
}

class LiveDefconWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {
    override suspend fun doWork(): Result {
        val completed = FplAlertsEngines.checkAndNotifyLiveDefcon(applicationContext)
        return if (completed) Result.success() else Result.retry()
    }
}

object FplAlertsScheduler {

    private const val LEGACY_WORK_PRICE_ALERTS = "fpl_periodic_price_alerts"
    private const val WORK_PRICE_ALERTS = "fpl_daily_price_alerts_2h_before"
    private const val WORK_PRICE_IMMEDIATE = "fpl_immediate_price_alert_window"
    private const val WORK_DEFCON_ALERTS = "fpl_periodic_defcon_alerts"

    fun scheduleAll(context: Context) {
        FplAlertNotificationHelper.ensureChannels(context)

        val networkConstraint = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()

        val wm = WorkManager.getInstance(context)

        // إلغاء الجدولة القديمة (WorkManager) ليحل محلها AlarmManager الدقيق
        wm.cancelUniqueWork(LEGACY_WORK_PRICE_ALERTS)
        wm.cancelUniqueWork(WORK_PRICE_ALERTS)

        // 1. جدولة إشعار الأسعار يومياً قبل التحديث الرسمي بساعتين عبر المنبه الدقيق
        if (FplAlertNotificationHelper.isPriceAlertsEnabled(context)) {
            scheduleExactPriceAlarm(context)

            // لو التطبيق اتفتح بالفعل خلال نافذة الساعتين، افحص فوراً
            if (isInsideTwoHourPriceWindow()) {
                val immediateWork = OneTimeWorkRequestBuilder<PriceAlertsWorker>()
                    .setConstraints(networkConstraint)
                    .build()
                wm.enqueueUniqueWork(
                    WORK_PRICE_IMMEDIATE,
                    ExistingWorkPolicy.KEEP,
                    immediateWork
                )
            }
        } else {
            wm.cancelUniqueWork(WORK_PRICE_IMMEDIATE)
            cancelExactPriceAlarm(context)
        }

        // 2. فحص DEFCON كل 15 دقيقة أثناء المباريات
        if (FplAlertNotificationHelper.isDefconAlertsEnabled(context)) {
            val defconWork = PeriodicWorkRequestBuilder<LiveDefconWorker>(15, TimeUnit.MINUTES)
                .setConstraints(networkConstraint)
                .build()

            wm.enqueueUniquePeriodicWork(
                WORK_DEFCON_ALERTS,
                ExistingPeriodicWorkPolicy.KEEP,
                defconWork
            )
        } else {
            wm.cancelUniqueWork(WORK_DEFCON_ALERTS)
        }
    }

    /**
     * يحسب الوقت المتبقي حتى الساعة 23:30 بتوقيت بريطانيا (قبل تحديث الأسعار الرسمي 01:30 بساعتين)
     */
    private fun calculateDelayUntilTwoHoursBeforePriceChange(): Long {
        val ukTimeZone = TimeZone.getTimeZone("Europe/London")
        val now = Calendar.getInstance(ukTimeZone)

        val target = Calendar.getInstance(ukTimeZone).apply {
            set(Calendar.HOUR_OF_DAY, 23)
            set(Calendar.MINUTE, 30)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }

        if (!target.after(now)) {
            target.add(Calendar.DAY_OF_YEAR, 1)
        }

        return (target.timeInMillis - now.timeInMillis).coerceAtLeast(0L)
    }

    /**
     * يتحقق هل الوقت الحالي يقع بين 23:30 و 01:20 بتوقيت بريطانيا (نافذة الساعتين قبل التحديث)
     */
    private fun isInsideTwoHourPriceWindow(): Boolean {
        val ukNow = Calendar.getInstance(TimeZone.getTimeZone("Europe/London"))
        val hour = ukNow.get(Calendar.HOUR_OF_DAY)
        val minute = ukNow.get(Calendar.MINUTE)
        return (hour == 23 && minute >= 30) || (hour == 0) || (hour == 1 && minute < 20)
    }

    private fun scheduleExactPriceAlarm(context: Context) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as android.app.AlarmManager
        val intent = android.content.Intent(context, PriceAlarmReceiver::class.java)
        val pendingIntent = android.app.PendingIntent.getBroadcast(
            context,
            9412,
            intent,
            android.app.PendingIntent.FLAG_UPDATE_CURRENT or android.app.PendingIntent.FLAG_IMMUTABLE
        )
        val triggerAtMillis = System.currentTimeMillis() + calculateDelayUntilTwoHoursBeforePriceChange()

        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S) {
            if (alarmManager.canScheduleExactAlarms()) {
                alarmManager.setExactAndAllowWhileIdle(
                    android.app.AlarmManager.RTC_WAKEUP,
                    triggerAtMillis,
                    pendingIntent
                )
            } else {
                alarmManager.setAndAllowWhileIdle(
                    android.app.AlarmManager.RTC_WAKEUP,
                    triggerAtMillis,
                    pendingIntent
                )
            }
        } else {
            alarmManager.setExactAndAllowWhileIdle(
                android.app.AlarmManager.RTC_WAKEUP,
                triggerAtMillis,
                pendingIntent
            )
        }
    }

    private fun cancelExactPriceAlarm(context: Context) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as android.app.AlarmManager
        val intent = android.content.Intent(context, PriceAlarmReceiver::class.java)
        val pendingIntent = android.app.PendingIntent.getBroadcast(
            context,
            9412,
            intent,
            android.app.PendingIntent.FLAG_NO_CREATE or android.app.PendingIntent.FLAG_IMMUTABLE
        )
        if (pendingIntent != null) {
            alarmManager.cancel(pendingIntent)
        }
    }
}

class PriceAlarmReceiver : android.content.BroadcastReceiver() {
    override fun onReceive(context: Context, intent: android.content.Intent) {
        val appContext = context.applicationContext
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()
        val request = OneTimeWorkRequestBuilder<PriceAlertsWorker>()
            .setConstraints(constraints)
            .setExpedited(OutOfQuotaPolicy.RUN_AS_NON_EXPEDITED_WORK_REQUEST)
            .build()
        WorkManager.getInstance(appContext).enqueueUniqueWork(
            "fpl_immediate_price_alert_window",
            ExistingWorkPolicy.REPLACE,
            request
        )
    }
}