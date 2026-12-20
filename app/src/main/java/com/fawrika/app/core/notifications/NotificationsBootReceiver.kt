package com.fawrika.app.core.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.fawrika.app.core.data.UserPrefs
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * يعيد تفعيل جدولة الإشعارات والمنبهات واشتراكات FCM تلقائياً بعد إعادة تشغيل الجهاز أو تحديث التطبيق
 * حتى لو لم يفتح المستخدم التطبيق يدوياً.
 */
class NotificationsBootReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return
        if (action != Intent.ACTION_BOOT_COMPLETED &&
            action != Intent.ACTION_MY_PACKAGE_REPLACED &&
            action != ACTION_QUICKBOOT_POWERON &&
            action != ACTION_HTC_QUICKBOOT_POWERON
        ) {
            return
        }

        val appContext = context.applicationContext
        NotificationChannels.registerAll(appContext)
        FplAlertNotificationHelper.ensureChannels(appContext)
        FplNotificationHelper.schedulePeriodicChecks(appContext)
        FplAlertsScheduler.scheduleAll(appContext)

        val pendingResult = goAsync()
        receiverScope.launch {
            try {
                val userPrefs = UserPrefs(appContext).apply { awaitLoaded() }
                try {
                    FplAlertManager.reconcileAllTopics(appContext)
                } catch (e: kotlinx.coroutines.CancellationException) {
                    throw e
                } catch (_: Exception) {
                }

                if (userPrefs.deadlineNotificationsEnabled) {
                    FplNotificationHelper.scheduleDeadlineReminderCheck(
                        appContext,
                        deadlineEnabledOverride = true
                    )
                }

                val hasAnyAlert = userPrefs.myTeamNotificationsEnabled ||
                    userPrefs.allPricesNotificationsEnabled ||
                    userPrefs.deadlineNotificationsEnabled ||
                    userPrefs.watchedPlayerIds.isNotEmpty() ||
                    userPrefs.favoriteIds.isNotEmpty()

                if (hasAnyAlert) {
                    FplNotificationHelper.triggerImmediateCheck(appContext)
                }
            } finally {
                pendingResult.finish()
            }
        }
    }

    private companion object {
        const val ACTION_QUICKBOOT_POWERON = "android.intent.action.QUICKBOOT_POWERON"
        const val ACTION_HTC_QUICKBOOT_POWERON = "com.htc.intent.action.QUICKBOOT_POWERON"
        val receiverScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    }
}

/**
 * مستقبِل منبّه الفحص الخلفي المسموح أثناء وضع السكون (setAndAllowWhileIdle)
 * لإيقاظ الفحص الفوري أثناء المباريات الجارية ونافذة تغير الأسعار حتى لو التطبيق مغلق تماماً.
 */
class BackgroundCheckAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val appContext = context.applicationContext
        FplNotificationHelper.triggerImmediateCheck(appContext)
    }
}
