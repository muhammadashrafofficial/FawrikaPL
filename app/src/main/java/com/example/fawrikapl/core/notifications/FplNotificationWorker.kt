// ==========================================
//         FplNotificationWorker.kt
// ==========================================

package com.example.fawrikapl.core.notifications

import android.Manifest
import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.ActivityCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.core.content.edit
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.fawrikapl.MainActivity
import com.example.fawrikapl.R
import com.example.fawrikapl.core.data.FixturesRepository
import com.example.fawrikapl.core.data.FplRepository
import com.example.fawrikapl.core.data.UserPrefs
import com.example.fawrikapl.core.model.PlayerDto
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlin.coroutines.cancellation.CancellationException
import kotlin.math.abs

private const val PREFS_NAME = "fpl_prefs"
private const val SNAPSHOT_PREFS = "fpl_notif_snapshots"
private const val LIVE_FAST_WORK_NAME = "fpl_live_match_fast_poll"
private const val PRICE_SNIPER_WORK_NAME = "fpl_daily_price_sniper"
private const val KEY_LAST_PRICE_CHANGE_UTC_DAY = "last_price_change_utc_day"

class FplNotificationWorker(
    private val appContext: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        // لو المستخدم رفض صلاحية الإشعارات مفيش داعي نعمل polling ونستهلك بطارية/شبكة
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ActivityCompat.checkSelfPermission(appContext, Manifest.permission.POST_NOTIFICATIONS)
            != PackageManager.PERMISSION_GRANTED
        ) {
            return Result.success()
        }

        val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val userPrefs = UserPrefs(appContext).apply { awaitLoaded() }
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
            val cachedGwId = repo.getCachedBootstrap()?.third?.id

            val hasLiveMatch = !(cachedGwId != null && cachedGwId > 0) || try {
                val fixtures = FixturesRepository.getGameweek(cachedGwId)
                fixtures.any { it.started == true && !it.finished && !it.finishedProvisional }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                false
            }

            val inPriceWindow = shouldPollForDailyPriceChange(prefs)

            val lastFullSync = prefs.getLong("worker_last_full_sync_ms", 0L)
            val oneHourMs = 60 * 60 * 1000L
            val savedDeadlineIso = prefs.getString("next_deadline_iso", "").orEmpty()
            val savedDeadlineMs = FplNotificationHelper.parseIsoDeadlineMillis(savedDeadlineIso)
            val needsDeadlineSync =
                deadlineAlertsEnabled && savedDeadlineMs <= System.currentTimeMillis()
            val isDueForHourlySync =
                (System.currentTimeMillis() - lastFullSync) >= oneHourMs || needsDeadlineSync

            if (deadlineAlertsEnabled) {
                FplNotificationHelper.evaluateAndSendDeadlineAlert(appContext)
                FplNotificationHelper.scheduleDeadlineReminderCheck(appContext)
            }

            if (!hasLiveMatch && !inPriceWindow && !isDueForHourlySync) {
                return Result.success()
            }

            val (freshPlayers, _, freshGw) = repo.refreshBootstrapFromNetwork()
            prefs.edit { putLong("worker_last_full_sync_ms", System.currentTimeMillis()) }

            val currentGwId = freshGw?.id ?: cachedGwId ?: 1

            NotificationCoordinator.evaluate(
                context = appContext,
                players = freshPlayers,
                currentGwId = currentGwId,
                fetchMissingTeamIds = true
            )

            // إعادة فحص ما إذا تم رصد تغير أسعار اليوم بعد التقييم لإيقاف الفحص المكثف تلقائياً
            val stillWaitingForPriceChange = shouldPollForDailyPriceChange(prefs)
            if (hasLiveMatch || stillWaitingForPriceChange) {
                FplNotificationHelper.scheduleNextFastCheck(appContext, delayMinutes = 5)
            }

            FplNotificationHelper.scheduleDailyPriceWindowCheck(appContext)

            Result.success()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            e.printStackTrace()
            Result.retry()
        }
    }

    private fun shouldPollForDailyPriceChange(prefs: SharedPreferences): Boolean {
        val utcCal = Calendar.getInstance(TimeZone.getTimeZone("UTC"))
        val todayKey = utcCal.get(Calendar.YEAR) * 1000 + utcCal.get(Calendar.DAY_OF_YEAR)
        val lastDetectedDay = prefs.getInt(KEY_LAST_PRICE_CHANGE_UTC_DAY, -1)
        if (lastDetectedDay == todayKey) return false

        val totalMinutes = utcCal.get(Calendar.HOUR_OF_DAY) * 60 + utcCal.get(Calendar.MINUTE)
        // نافذة مرنة من 01:25 UTC حتى 03:30 UTC (85 إلى 210 دقيقة) لاستيعاب أي تأخير من السيرفر
        return totalMinutes in 85..210
    }
}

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
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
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

object FplNotificationHelper {

    fun savedNextDeadline(context: Context): Pair<Int, String>? {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val id = prefs.getInt("next_deadline_gw_id", -1)
        val iso = prefs.getString("next_deadline_iso", "").orEmpty()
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
        val request = OneTimeWorkRequestBuilder<FplNotificationWorker>().build()
        WorkManager.getInstance(context).enqueue(request)
    }


    fun scheduleDeadlineReminderCheck(context: Context) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        if (!UserPrefs(context).deadlineNotificationsEnabled) return

        val gwId = prefs.getInt("next_deadline_gw_id", -1)
        val deadlineIso = prefs.getString("next_deadline_iso", "").orEmpty()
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

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !alarmManager.canScheduleExactAlarms()) {
            // Fallback آمن في حال لم يمنح المستخدم إذن المنبهات الدقيقة
            alarmManager.setAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                triggerAtMillis,
                pendingIntent
            )
        } else {
            alarmManager.setExactAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                triggerAtMillis,
                pendingIntent
            )
        }
    }

    fun evaluateAndSendDeadlineAlert(context: Context) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        if (!UserPrefs(context).deadlineNotificationsEnabled) return

        val gwId = prefs.getInt("next_deadline_gw_id", -1)
        val deadlineIso = prefs.getString("next_deadline_iso", "").orEmpty()
        if (gwId <= 0 || deadlineIso.isBlank()) return

        val lastAlertedGw = prefs.getInt("last_alerted_deadline_gw", -1)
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
                title = "⏰ اقترب ديدلاين الجولة GW$gwId!",
                message = "متبقي $minutesLeft دقيقة فقط على إغلاق الانتقالات ($formattedDeadline). لا تنسَ حفظ تشكيلتك وتحديد الكابتن!",
                channelId = NotificationChannels.DEADLINE_ALERTS,
                uniqueKey = "deadline_gw_$gwId"
            )
            if (sent) prefs.edit { putInt("last_alerted_deadline_gw", gwId) }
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

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager =
                context.getSystemService(Context.NOTIFICATION_SERVICE) as android.app.NotificationManager
            if (manager.getNotificationChannel(channelId)?.importance == android.app.NotificationManager.IMPORTANCE_NONE) {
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

        val notification = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.price_change)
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
            ExistingPeriodicWorkPolicy.UPDATE,
            request
        )

        scheduleDailyPriceWindowCheck(context)
    }

    fun scheduleDailyPriceWindowCheck(context: Context) {
        val nowUtc = Calendar.getInstance(TimeZone.getTimeZone("UTC"))
        val targetUtc = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            set(Calendar.HOUR_OF_DAY, 1)
            set(Calendar.MINUTE, 31)
            set(Calendar.SECOND, 0)
            if (before(nowUtc)) {
                add(Calendar.DAY_OF_YEAR, 1)
            }
        }

        val delayMs = (targetUtc.timeInMillis - nowUtc.timeInMillis).coerceAtLeast(60_000L)
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()

        val sniperRequest = OneTimeWorkRequestBuilder<FplNotificationWorker>()
            .setInitialDelay(delayMs, TimeUnit.MILLISECONDS)
            .setConstraints(constraints)
            .build()

        WorkManager.getInstance(context).enqueueUniqueWork(
            PRICE_SNIPER_WORK_NAME,
            ExistingWorkPolicy.REPLACE,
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

private val evaluationLock = Any()

fun evaluateAndSendNotifications(
    context: Context,
    freshPlayers: List<PlayerDto>,
    myTeamIds: Set<Int>,
    watchedIds: Set<Int>,
    favoriteIds: Set<Int> = emptySet(),
    trackAllPlayersPrices: Boolean = true,
    currentGwId: Int? = null
) = synchronized(evaluationLock) {
    evaluateAndSendNotificationsLocked(
        context,
        freshPlayers,
        myTeamIds,
        watchedIds,
        favoriteIds,
        trackAllPlayersPrices,
        currentGwId
    )
}

private data class PendingNotification(
    val title: String,
    val message: String,
    val player: PlayerDto? = null,
    val channelId: String = NotificationChannels.LIVE_MATCHES_AND_GOALS,
    val bonusKey: String? = null
)

private const val KEY_BONUS_NOTIFIED = "bonus_notified"

/** true لو كل ماتشات الفريق في الجولة خلصت (finished أو finishedProvisional). بتتنادى من thread خلفي بس. */
private fun isTeamFinishedInGw(teamId: Int, gwId: Int): Boolean {
    if (gwId <= 0 || teamId <= 0) return false
    return try {
        val fixtures = kotlinx.coroutines.runBlocking {
            FixturesRepository.getGameweek(gwId)
        }.filter { it.teamH == teamId || it.teamA == teamId }
        fixtures.isNotEmpty() && fixtures.all { it.finished || it.finishedProvisional }
    } catch (e: CancellationException) {
        throw e
    } catch (_: Exception) {
        false
    }
}

private fun evaluateAndSendNotificationsLocked(
    context: Context,
    freshPlayers: List<PlayerDto>,
    myTeamIds: Set<Int>,
    watchedIds: Set<Int>,
    favoriteIds: Set<Int> = emptySet(),
    trackAllPlayersPrices: Boolean = true,
    currentGwId: Int? = null
) {
    // 1. خروج مبكر قبل لمس الـ Snapshots لو الإذن مسحوب أو الإشعارات مقفولة من النظام
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
        ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.POST_NOTIFICATIONS
        ) != PackageManager.PERMISSION_GRANTED
    ) {
        return
    }
    if (!NotificationManagerCompat.from(context).areNotificationsEnabled()) {
        return
    }

    val mainPrefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    val snapPrefs = context.getSharedPreferences(SNAPSHOT_PREFS, Context.MODE_PRIVATE)
    val priorityIds = myTeamIds + watchedIds + favoriteIds

    val targetPlayers = if (trackAllPlayersPrices) {
        freshPlayers
    } else {
        freshPlayers.filter { it.id in priorityIds }
    }

    if (targetPlayers.isEmpty()) return

    val maxNetRise = freshPlayers
        .maxOfOrNull { (it.transfersInEvent - it.transfersOutEvent).coerceAtLeast(1) }
        ?.coerceAtLeast(45_000) ?: 60_000

    val maxNetFall = freshPlayers
        .maxOfOrNull { (it.transfersOutEvent - it.transfersInEvent).coerceAtLeast(1) }
        ?.coerceAtLeast(35_000) ?: 50_000

    val todayDateKey = SimpleDateFormat("yyyy-MM-dd", Locale.ENGLISH).format(Date())
    val risers = mutableListOf<PlayerDto>()
    val fallers = mutableListOf<PlayerDto>()
    val pendingNotifications = mutableListOf<PendingNotification>()
    val pendingSnapshots = mutableMapOf<String, String>()
    // بونص: إشعار واحد بس لكل لاعب في كل جولة (playerId + gwId)
    val bonusNotified =
        snapPrefs.getStringSet(KEY_BONUS_NOTIFIED, emptySet()).orEmpty().toMutableSet()
    val newBonusNotified = mutableSetOf<String>()
    var detectedAnyPriceChange = false

    targetPlayers.forEach { player ->
        val key = "player_${player.id}"
        val oldJsonStr = snapPrefs.getString(key, null)

        val currentNews = player.news.trim()
        val isInjuredNow = currentNews.isNotEmpty()
        val isPriorityPlayer = player.id in priorityIds
        val isPointsAndInjuryWatched = player.id in myTeamIds || player.id in watchedIds

        val netTransfers = player.transfersInEvent - player.transfersOutEvent
        val own = (player.ownership.toDoubleOrNull() ?: 1.0).coerceAtLeast(0.5)
        val priceTargetPercent = if (netTransfers >= 0) {
            val threshold = (maxNetRise * 0.62) + (own * 900.0)
            ((netTransfers / threshold) * 100.0).coerceIn(0.0, 130.0)
        } else {
            val injuryFactor = if (player.status != "a" && isInjuredNow) 1.25 else 1.0
            val threshold = ((maxNetFall * 0.52) + (own * 1_200.0)) * injuryFactor
            ((netTransfers / threshold) * 100.0).coerceIn(-130.0, 0.0)
        }

        var lastPriceAlertDate = ""

        val oldObj = oldJsonStr?.let { raw ->
            runCatching { JSONObject(raw) }.getOrNull()
        }

        if (oldObj != null) {
            val oldGoals = oldObj.optInt("goals", player.goalsScored)
            val oldAssists = oldObj.optInt("assists", player.assists)
            val oldBonus = oldObj.optInt("bonus", player.gwBonus)
            val oldGwPts = oldObj.optInt("gwPts", player.gwPoints)
            val oldNews = oldObj.optString("news", "")
            val oldNowCost = oldObj.optInt("nowCost", player.nowCost)
            lastPriceAlertDate = oldObj.optString("priceAlertDate", "")
            val wasInjured = oldNews.isNotEmpty()

            if (player.nowCost != oldNowCost && oldNowCost > 0) {
                detectedAnyPriceChange = true
                if (!isPriorityPlayer) {
                    if (player.nowCost > oldNowCost) risers.add(player) else fallers.add(player)
                }
            }

            if (player.nowCost != oldNowCost && oldNowCost > 0 && isPriorityPlayer) {
                val oldPrice = oldNowCost / 10.0
                val newPrice = player.nowCost / 10.0
                val diff = abs(newPrice - oldPrice)
                val tag = if (player.id in myTeamIds) " (في تشكيلتك)" else ""

                if (player.nowCost > oldNowCost) {
                    pendingNotifications.add(
                        PendingNotification(
                            title = "📈 ارتفاع سعر ${player.name}$tag",
                            message = "ارتفع سعر ${player.name} بمقدار +£${
                                String.format(
                                    Locale.ENGLISH,
                                    "%.1f",
                                    diff
                                )
                            }m ليصبح £${
                                String.format(
                                    Locale.ENGLISH,
                                    "%.1f",
                                    newPrice
                                )
                            }m (كان £${String.format(Locale.ENGLISH, "%.1f", oldPrice)}m).",
                            player = player,
                            channelId = NotificationChannels.PRICE_CHANGES
                        )
                    )
                } else {
                    pendingNotifications.add(
                        PendingNotification(
                            title = "📉 انخفاض سعر ${player.name}$tag",
                            message = "انخفض سعر ${player.name} بمقدار -£${
                                String.format(
                                    Locale.ENGLISH,
                                    "%.1f",
                                    diff
                                )
                            }m ليصبح £${
                                String.format(
                                    Locale.ENGLISH,
                                    "%.1f",
                                    newPrice
                                )
                            }m (كان £${String.format(Locale.ENGLISH, "%.1f", oldPrice)}m).",
                            player = player,
                            channelId = NotificationChannels.PRICE_CHANGES
                        )
                    )
                }
            }

            if (isPriorityPlayer && lastPriceAlertDate != todayDateKey) {
                if (priceTargetPercent >= 95.0) {
                    val expectedPrice =
                        String.format(Locale.ENGLISH, "%.1f", (player.nowCost / 10.0) + 0.1)
                    pendingNotifications.add(
                        PendingNotification(
                            title = "🔥 ${player.name} على وشك الزيادة الليلة!",
                            message = "وصل مؤشر ${player.name} إلى +${
                                String.format(
                                    Locale.ENGLISH,
                                    "%.0f",
                                    priceTargetPercent
                                )
                            }% ومن المتوقع ارتفاع سعره إلى £${expectedPrice}m!",
                            player = player,
                            channelId = NotificationChannels.PRICE_CHANGES
                        )
                    )
                    lastPriceAlertDate = todayDateKey
                } else if (priceTargetPercent <= -95.0) {
                    val expectedPrice =
                        String.format(Locale.ENGLISH, "%.1f", (player.nowCost / 10.0) - 0.1)
                    pendingNotifications.add(
                        PendingNotification(
                            title = "⚠️ تحذير: سعر ${player.name} سينخفض الليلة!",
                            message = "وصل مؤشر ${player.name} إلى ${
                                String.format(
                                    Locale.ENGLISH,
                                    "%.0f",
                                    priceTargetPercent
                                )
                            }% ومن المتوقع هبوط سعره إلى £${expectedPrice}m.",
                            player = player,
                            channelId = NotificationChannels.PRICE_CHANGES
                        )
                    )
                    lastPriceAlertDate = todayDateKey
                }
            }

            if (isPointsAndInjuryWatched) {
                if (wasInjured && !isInjuredNow) {
                    pendingNotifications.add(
                        PendingNotification(
                            title = "✅ اللاعب أصبح متاحاً: ${player.name}",
                            message = "تعافى ${player.name} من الإصابة وأصبح جاهزاً للمشاركة (السعر: £${player.nowCost / 10.0}m)!",
                            player = player,
                            channelId = NotificationChannels.INJURIES_AND_NEWS
                        )
                    )
                } else if (!wasInjured && isInjuredNow) {
                    pendingNotifications.add(
                        PendingNotification(
                            title = "⚠️ تنبيه إصابة / غياب: ${player.name}",
                            message = "تحديث حالة ${player.name}: $currentNews",
                            player = player,
                            channelId = NotificationChannels.INJURIES_AND_NEWS
                        )
                    )
                }

                val sameGameweek = currentGwId == null || oldObj.optInt("gwId", -1) == currentGwId
                val bonusKey = "${currentGwId ?: oldObj.optInt("gwId", -1)}_${player.id}"
                // بونص: مرة واحدة بس لكل لاعب في الجولة، وبعد ما كل ماتشات فريقه تخلص (القيمة النهائية).
                val bonusReady = sameGameweek && player.gwBonus > 0 &&
                        bonusKey !in bonusNotified &&
                        isTeamFinishedInGw(player.teamId, currentGwId ?: oldObj.optInt("gwId", -1))
                if (bonusReady) {
                    pendingNotifications.add(
                        PendingNotification(
                            title = "⭐ نقاط بونص لـ ${player.name}!",
                            message = "حصل ${player.name} على +${player.gwBonus} نقاط بونص! نقاطه في الجولة الآن: ${player.gwPoints} pts",
                            player = player,
                            bonusKey = bonusKey
                        )
                    )
                } else if (sameGameweek && player.gwBonus <= oldBonus && player.gwPoints > oldGwPts && player.goalsScored == oldGoals && player.assists == oldAssists) {
                    val diff = player.gwPoints - oldGwPts
                    pendingNotifications.add(
                        PendingNotification(
                            title = "📈 زيادة نقاط لـ ${player.name}",
                            message = "ارتفعت نقاط ${player.name} بمقدار +$diff لتصبح ${player.gwPoints} نقطة في هذه الجولة!",
                            player = player
                        )
                    )
                }
            }
        }

        val newSnapshot = JSONObject().apply {
            put("goals", player.goalsScored)
            put("assists", player.assists)
            put("bonus", player.gwBonus)
            put("gwPts", player.gwPoints)
            put("gwId", currentGwId ?: oldObj?.optInt("gwId", -1) ?: -1)
            put("news", currentNews)
            put("nowCost", player.nowCost)
            put("priceAlertDate", lastPriceAlertDate)
        }
        pendingSnapshots[key] = newSnapshot.toString()
    }

    val failedPlayerKeys = mutableSetOf<String>()
    pendingNotifications.forEach { notif ->
        val sent = FplNotificationHelper.sendNotification(
            context = context,
            title = notif.title,
            message = notif.message,
            player = notif.player,
            channelId = notif.channelId
        )
        if (!sent && notif.player != null) {
            failedPlayerKeys.add("player_${notif.player.id}")
        }
        if (sent && notif.bonusKey != null) newBonusNotified.add(notif.bonusKey)
    }

    val summarySent = sendPriceSummary(context, risers, fallers)
    if (!summarySent) {
        (risers + fallers).forEach { failedPlayerKeys.add("player_${it.id}") }
    }

    // 4. نحفظ فقط الـ Snapshots اللي اتبعتت بنجاح (أو اللي مكنش ليها إشعار)
    val editor = snapPrefs.edit()
    pendingSnapshots.forEach { (key, jsonValue) ->
        if (key !in failedPlayerKeys) {
            editor.putString(key, jsonValue)
        }
    }
    if (newBonusNotified.isNotEmpty()) {
        editor.putStringSet(KEY_BONUS_NOTIFIED, HashSet(bonusNotified + newBonusNotified))
    }
    editor.commit()

    if (detectedAnyPriceChange && failedPlayerKeys.isEmpty()) {
        val utcCal = Calendar.getInstance(TimeZone.getTimeZone("UTC"))
        val utcDay = utcCal.get(Calendar.YEAR) * 1000 + utcCal.get(Calendar.DAY_OF_YEAR)
        mainPrefs.edit {
            putInt(KEY_LAST_PRICE_CHANGE_UTC_DAY, utcDay)
        }
    }
}
fun sendPriceSummary(
    context: Context,
    risers: List<PlayerDto>,
    fallers: List<PlayerDto>
): Boolean {
    fun describe(list: List<PlayerDto>): String {
        val top = list.sortedByDescending { it.ownership.toDoubleOrNull() ?: 0.0 }.take(5)
        val names = top.joinToString("، ") {
            "${it.name} (£${String.format(Locale.ENGLISH, "%.1f", it.nowCost / 10.0)}m)"
        }
        val rest = list.size - top.size
        return if (rest > 0) "$names + $rest آخرين" else names
    }

    var allSent = true
    if (risers.isNotEmpty()) {
        val sent = FplNotificationHelper.sendNotification(
            context = context,
            title = "📈 ارتفع سعر ${risers.size} لاعب",
            message = describe(risers),
            channelId = NotificationChannels.PRICE_CHANGES
        )
        if (!sent) allSent = false
    }
    if (fallers.isNotEmpty()) {
        val sent = FplNotificationHelper.sendNotification(
            context = context,
            title = "📉 انخفض سعر ${fallers.size} لاعب",
            message = describe(fallers),
            channelId = NotificationChannels.PRICE_CHANGES
        )
        if (!sent) allSent = false
    }
    return allSent
}
