package com.fawrika.app.core.notifications

import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import java.util.Calendar
import java.util.TimeZone
import java.util.concurrent.TimeUnit

class PriceAlertsWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {
    override suspend fun doWork(): Result {
        val completed = FplAlertsEngines.checkAndNotifyPriceChanges(applicationContext)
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

        // إلغاء الجدولة القديمة (كل ساعتين) إن وجدت
        wm.cancelUniqueWork(LEGACY_WORK_PRICE_ALERTS)

        // 1. جدولة إشعار الأسعار يومياً قبل التحديث الرسمي بساعتين (23:30 بتوقيت بريطانيا)
        if (FplAlertNotificationHelper.isPriceAlertsEnabled(context)) {
            val initialDelayMs = calculateDelayUntilTwoHoursBeforePriceChange()
            val priceWork = PeriodicWorkRequestBuilder<PriceAlertsWorker>(24, TimeUnit.HOURS)
                .setInitialDelay(initialDelayMs, TimeUnit.MILLISECONDS)
                .setConstraints(networkConstraint)
                .build()

            wm.enqueueUniquePeriodicWork(
                WORK_PRICE_ALERTS,
                ExistingPeriodicWorkPolicy.KEEP,
                priceWork
            )

            // لو التطبيق اتفتح بالفعل خلال نافذة الساعتين قبل تحديث الأسعار (23:30 إلى 01:20 UK)، افحص فوراً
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
            wm.cancelUniqueWork(WORK_PRICE_ALERTS)
            wm.cancelUniqueWork(WORK_PRICE_IMMEDIATE)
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
}