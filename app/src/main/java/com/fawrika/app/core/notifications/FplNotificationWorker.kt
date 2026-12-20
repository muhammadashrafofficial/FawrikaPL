// ==========================================
//         FplNotificationWorker.kt
// ==========================================

package com.fawrika.app.core.notifications

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.os.Build
import androidx.core.app.ActivityCompat
import androidx.core.app.NotificationCompat
import androidx.datastore.preferences.core.Preferences
import androidx.work.CoroutineWorker
import androidx.work.ForegroundInfo
import androidx.work.WorkerParameters
import com.fawrika.app.R
import com.fawrika.app.core.data.AppDataStores
import com.fawrika.app.core.data.FixturesRepository
import com.fawrika.app.core.data.FplRepository
import com.fawrika.app.core.data.MainPrefsKeys
import com.fawrika.app.core.data.UserPrefs
import com.fawrika.app.core.localization.tr
import java.util.Calendar
import java.util.TimeZone
import kotlin.coroutines.cancellation.CancellationException

private const val BG_SYNC_SILENT_CHANNEL = "fawrika_bg_sync_silent"
private const val BG_SYNC_NOTIFICATION_ID = 9410

class FplNotificationWorker(
    private val appContext: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun getForegroundInfo(): ForegroundInfo {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = appContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val ch = NotificationChannel(
                BG_SYNC_SILENT_CHANNEL,
                tr(appContext, "مزامنة الإشعارات في الخلفية", "Background Notification Sync"),
                NotificationManager.IMPORTANCE_LOW
            ).apply { setShowBadge(false) }
            nm.createNotificationChannel(ch)
        }
        val notification = NotificationCompat.Builder(appContext, BG_SYNC_SILENT_CHANNEL)
            .setSmallIcon(R.drawable.notification)
            .setContentTitle(appContext.getString(R.string.app_name))
            .setContentText(tr(appContext, "جاري تحديث تنبيهات الفانتازي...", "Updating FPL alerts..."))
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setOngoing(true)
            .build()
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ForegroundInfo(
                BG_SYNC_NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC
            )
        } else {
            ForegroundInfo(BG_SYNC_NOTIFICATION_ID, notification)
        }
    }

    override suspend fun doWork(): Result {
        // لو المستخدم رفض صلاحية الإشعارات مفيش داعي نعمل polling ونستهلك بطارية/شبكة
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ActivityCompat.checkSelfPermission(appContext, Manifest.permission.POST_NOTIFICATIONS)
            != PackageManager.PERMISSION_GRANTED
        ) {
            return Result.success()
        }

        val prefs = AppDataStores.main.awaitLoaded(appContext)
        val userPrefs = UserPrefs(appContext).apply { awaitLoaded() }

        // إعادة مزامنة أي اشتراكات FCM فشلت سابقاً (مثلاً أثناء انقطاع الإنترنت)
        try {
            FplAlertManager.reconcileAllTopics(appContext)
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
        }

        val myTeamAlertsEnabled = userPrefs.myTeamNotificationsEnabled
        val allPricesAlertsEnabled = userPrefs.allPricesNotificationsEnabled
        val deadlineAlertsEnabled = userPrefs.deadlineNotificationsEnabled

        val watchedPlayerIds = userPrefs.watchedPlayerIds
        val favoritePlayerIds = userPrefs.favoriteIds

        if (!myTeamAlertsEnabled && !allPricesAlertsEnabled && !deadlineAlertsEnabled &&
            watchedPlayerIds.isEmpty() && favoritePlayerIds.isEmpty()
        ) {
            return Result.success()
        }

        return try {
            val repo = FplRepository(appContext)
            val cachedBootstrap = repo.getCachedBootstrap()
            val cachedGw = cachedBootstrap?.third
            val cachedGwId = cachedGw?.id

            // فحص المباريات الجارية أو التي انطلقت للتو (مع اكتشاف انتهاء الجولة المخزنة في الكاش)
            val preFixtureStatus = if (cachedGw != null && cachedGwId != null && cachedGwId > 0 && !cachedGw.finished) {
                inspectGwMatchWindow(cachedGwId)
            } else null

            val preHasLiveMatch = preFixtureStatus?.first ?: true
            val inPriceWindow = shouldPollForDailyPriceChange(prefs)

            val lastFullSync = prefs[MainPrefsKeys.WORKER_LAST_FULL_SYNC_MS] ?: 0L
            val oneHourMs = 60 * 60 * 1000L
            val savedDeadlineIso = prefs[MainPrefsKeys.NEXT_DEADLINE_ISO].orEmpty()
            val savedDeadlineMs = FplNotificationHelper.parseIsoDeadlineMillis(savedDeadlineIso)
            val needsDeadlineSync =
                deadlineAlertsEnabled && savedDeadlineMs <= System.currentTimeMillis()
            val isDueForHourlySync =
                (System.currentTimeMillis() - lastFullSync) >= oneHourMs ||
                    needsDeadlineSync ||
                    cachedGw == null ||
                    cachedGw.finished

            if (deadlineAlertsEnabled) {
                FplNotificationHelper.evaluateAndSendSmartDeadlineAlert(
                    appContext,
                    deadlineEnabledOverride = true
                )
                FplNotificationHelper.scheduleDeadlineReminderCheck(
                    appContext,
                    deadlineEnabledOverride = true
                )
            }

            if (!preHasLiveMatch && !inPriceWindow && !isDueForHourlySync) {
                scheduleNextWakeupStrategy(
                    hasLiveMatch = false,
                    stillWaitingForPriceChange = false,
                    nextKickoffMs = preFixtureStatus.second
                )
                return Result.success()
            }

            val (freshPlayers, _, freshGw) = repo.refreshBootstrapFromNetwork()
            AppDataStores.main.editSuspend(appContext) { mutable ->
                mutable[MainPrefsKeys.WORKER_LAST_FULL_SYNC_MS] = System.currentTimeMillis()
            }

            if (deadlineAlertsEnabled) {
                FplNotificationHelper.evaluateAndSendSmartDeadlineAlert(
                    appContext,
                    deadlineEnabledOverride = true
                )
                FplNotificationHelper.scheduleDeadlineReminderCheck(
                    appContext,
                    deadlineEnabledOverride = true
                )
            }

            val currentGwId = freshGw?.id ?: cachedGwId ?: 1

            NotificationCoordinator.evaluate(
                context = appContext,
                players = freshPlayers,
                currentGwId = currentGwId,
                fetchMissingTeamIds = true
            )

            // إعادة فحص حالة المباريات للجولة الحقيقية المحدثة + نافذة تغير الأسعار
            val postFixtureStatus = inspectGwMatchWindow(currentGwId)
            val hasLiveMatchNow = postFixtureStatus?.first ?: preHasLiveMatch
            val latestPrefs = AppDataStores.main.awaitLoaded(appContext)
            val stillWaitingForPriceChange = shouldPollForDailyPriceChange(latestPrefs)

            scheduleNextWakeupStrategy(
                hasLiveMatch = hasLiveMatchNow,
                stillWaitingForPriceChange = stillWaitingForPriceChange,
                nextKickoffMs = postFixtureStatus?.second
            )

            FplNotificationHelper.scheduleDailyPriceWindowCheck(appContext)

            Result.success()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            e.printStackTrace()
            Result.retry()
        }
    }

    /**
     * يرجّع Pair(hasLiveOrJustStarted, nextUpcomingKickoffMillis) أو null في حال فشل الشبكة.
     */
    private suspend fun inspectGwMatchWindow(gwId: Int): Pair<Boolean, Long?>? {
        if (gwId <= 0) return null
        return try {
            val fixtures = FixturesRepository.getGameweek(gwId)
            val now = System.currentTimeMillis()
            val matchWindowPastMs = 150 * 60_000L
            val preKickoffLeadMs = 5 * 60_000L

            var hasActive = false
            var nextKickoff: Long? = null

            for (fix in fixtures) {
                if (fix.finished || fix.finishedProvisional) continue
                val kickoffMs = fix.kickoffTime?.let(FplNotificationHelper::parseIsoDeadlineMillis) ?: 0L
                val isStarted = fix.started == true
                val isWithinLiveKickoffWindow =
                    kickoffMs > 0L && kickoffMs in (now - matchWindowPastMs)..(now + preKickoffLeadMs)

                if (isStarted || isWithinLiveKickoffWindow) {
                    hasActive = true
                } else if (kickoffMs > now) {
                    if (nextKickoff == null || kickoffMs < nextKickoff) {
                        nextKickoff = kickoffMs
                    }
                }
            }
            hasActive to nextKickoff
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            null
        }
    }

    private fun scheduleNextWakeupStrategy(
        hasLiveMatch: Boolean,
        stillWaitingForPriceChange: Boolean,
        nextKickoffMs: Long?
    ) {
        val now = System.currentTimeMillis()
        if (hasLiveMatch || stillWaitingForPriceChange) {
            FplNotificationHelper.scheduleNextFastCheck(appContext, delayMinutes = 5)
            // منبّه مسموح أثناء السكون (Doze) لضمان استمرار وصول الإشعارات حتى لو التطبيق ممسوح من الخلفية
            FplNotificationHelper.scheduleBackgroundWakeAlarm(
                appContext,
                triggerAtMillis = now + 10 * 60_000L
            )
        } else if (nextKickoffMs != null && nextKickoffMs > now) {
            // إيقاظ التطبيق تلقائياً بعد انطلاق المباراة القادمة بدقيقتين لبدء التتبع الحي
            val nextPriceMs = FplNotificationHelper.nextDailyPriceWindowUtcMillis()
            val wakeTarget = minOf(nextKickoffMs + 2 * 60_000L, nextPriceMs)
            FplNotificationHelper.scheduleBackgroundWakeAlarm(appContext, triggerAtMillis = wakeTarget)
        } else {
            FplNotificationHelper.scheduleBackgroundWakeAlarm(
                appContext,
                triggerAtMillis = FplNotificationHelper.nextDailyPriceWindowUtcMillis()
            )
        }
    }

    private fun shouldPollForDailyPriceChange(prefs: Preferences): Boolean {
        val ukCal = Calendar.getInstance(TimeZone.getTimeZone("Europe/London"))
        val todayKey = ukCal.get(Calendar.YEAR) * 1000 + ukCal.get(Calendar.DAY_OF_YEAR)
        val lastDetectedDay = prefs[MainPrefsKeys.LAST_PRICE_CHANGE_UTC_DAY] ?: -1
        if (lastDetectedDay == todayKey) return false

        val totalMinutes = ukCal.get(Calendar.HOUR_OF_DAY) * 60 + ukCal.get(Calendar.MINUTE)
        // نافذة مرنة من 01:25 بتوقيت بريطانيا حتى 03:30 (85 إلى 210 دقيقة) لاستيعاب التوقيت الصيفي وأي تأخير
        return totalMinutes in 85..210
    }
}
