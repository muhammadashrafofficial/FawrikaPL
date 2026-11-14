package com.example.fawrikapl.core.network

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.ActivityCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.fawrikapl.core.database.FplRepository
import com.example.fawrikapl.core.model.PlayerDto
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlin.random.Random

private const val CHANNEL_ID = "fpl_live_alerts_channel"
private const val PREFS_NAME = "fpl_prefs"
private const val SNAPSHOT_PREFS = "fpl_notif_snapshots"
private const val LIVE_FAST_WORK_NAME = "fpl_live_match_fast_poll"

class FplNotificationWorker(
    private val appContext: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val myTeamAlertsEnabled = prefs.getBoolean("notify_my_team_enabled", false)

        val watchedPlayerIds = (prefs.getStringSet("watched_player_ids", emptySet()) ?: emptySet())
            .mapNotNull { it.toIntOrNull() }
            .toSet()

        val favoritePlayerIds = (prefs.getStringSet("favorite_player_ids", emptySet()) ?: emptySet())
            .mapNotNull { it.toIntOrNull() }
            .toSet()

        val savedManagerId = prefs.getInt("saved_manager_id", -1).takeIf { it > 0 }

        if (!myTeamAlertsEnabled && watchedPlayerIds.isEmpty() && favoritePlayerIds.isEmpty()) {
            return Result.success()
        }

        return try {
            val repo = FplRepository(appContext)
            val cachedGwId = repo.getCachedBootstrap()?.third?.id

            // 1. فحص خفيف جداً (~15KB) لمعرفة هل توجد مباريات تلعب الآن أم لا
            val hasLiveMatch = if (cachedGwId != null && cachedGwId > 0) {
                try {
                    val fixtures = RetrofitClient.api.getFixtures(cachedGwId)
                    fixtures.any { it.started == true && !it.finished && !it.finishedProvisional }
                } catch (_: Exception) {
                    false
                }
            } else {
                true // أول مرة: نسمح بالتحميل لمعرفة الجولة الحالية
            }

            // 2. خارج أوقات المباريات: نكتفي بتحديث الأسعار والإصابات مرة كل 3 ساعات لتوفير البيانات
            val lastFullSync = prefs.getLong("worker_last_full_sync_ms", 0L)
            val threeHoursMs = 3 * 60 * 60 * 1000L
            val isDueForOffMatchSync = (System.currentTimeMillis() - lastFullSync) >= threeHoursMs

            if (!hasLiveMatch && !isDueForOffMatchSync) {
                return Result.success()
            }

            // 3. تحميل البيانات الكاملة فقط أثناء المباريات الحية أو كل 3 ساعات
            val (freshPlayers, _, freshGw) = repo.refreshBootstrapFromNetwork()
            prefs.edit().putLong("worker_last_full_sync_ms", System.currentTimeMillis()).apply()

            val currentGwId = freshGw?.id ?: cachedGwId ?: 1

            // 4. قراءة تشكيلة فريقك من الكاش المحلي للجولة الحالية بدل تحميلها كل مرة
            val myTeamPlayerIds = if (myTeamAlertsEnabled && savedManagerId != null) {
                val teamCacheKey = "cached_team_ids_${savedManagerId}_gw_$currentGwId"
                val cachedSet = prefs.getStringSet(teamCacheKey, null)
                if (!cachedSet.isNullOrEmpty()) {
                    cachedSet.mapNotNull { it.toIntOrNull() }.toSet()
                } else {
                    val (_, picks) = FplNativeNetwork.fetchManagerAndPicks(savedManagerId, currentGwId)
                    val ids = picks.map { it.playerId }.toSet()
                    if (ids.isNotEmpty()) {
                        prefs.edit().putStringSet(teamCacheKey, ids.map { it.toString() }.toSet()).apply()
                    }
                    ids
                }
            } else {
                emptySet()
            }

            evaluateAndSendNotifications(
                context = appContext,
                freshPlayers = freshPlayers,
                myTeamIds = myTeamPlayerIds,
                watchedIds = watchedPlayerIds,
                favoriteIds = favoritePlayerIds
            )

            // 5. إذا كانت هناك مباراة حية الآن، نجدول الفحص القادم بعد 5 دقائق فقط!
            if (hasLiveMatch) {
                FplNotificationHelper.scheduleNextLiveMatchCheck(appContext, delayMinutes = 5)
            }

            Result.success()
        } catch (e: Exception) {
            e.printStackTrace()
            Result.retry()
        }
    }
}

object FplNotificationHelper {

    fun createNotificationChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "FPL Live Goals, Prices & Injury Alerts",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "إشعارات الأهداف والنقاط وتغيرات الأسعار وإصابات لاعبي فريقك والمفضلة"
            }
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            manager.createNotificationChannel(channel)
        }
    }

    fun schedulePeriodicChecks(context: Context) {
        createNotificationChannel(context)
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()

        // فحص دوري كل 30 دقيقة لاكتشاف بداية أي مباراة جديدة تلقائياً
        val request = PeriodicWorkRequestBuilder<FplNotificationWorker>(30, TimeUnit.MINUTES)
            .setConstraints(constraints)
            .build()

        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            "fpl_live_monitor_work",
            ExistingPeriodicWorkPolicy.KEEP,
            request
        )
    }

    fun scheduleNextLiveMatchCheck(context: Context, delayMinutes: Long = 5) {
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

    fun triggerImmediateCheck(context: Context) {
        createNotificationChannel(context)
        val request = OneTimeWorkRequestBuilder<FplNotificationWorker>().build()
        WorkManager.getInstance(context).enqueue(request)
    }

    fun sendNotification(context: Context, title: String, message: String) {
        createNotificationChannel(context)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ActivityCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED
            ) return
        }

        val builder = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_popup_reminder)
            .setContentTitle(title)
            .setContentText(message)
            .setStyle(NotificationCompat.BigTextStyle().bigText(message))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)

        NotificationManagerCompat.from(context).notify(Random.nextInt(1000, 999999), builder.build())
    }
}

fun evaluateAndSendNotifications(
    context: Context,
    freshPlayers: List<PlayerDto>,
    myTeamIds: Set<Int>,
    watchedIds: Set<Int>,
    favoriteIds: Set<Int> = emptySet()
) {
    val snapPrefs = context.getSharedPreferences(SNAPSHOT_PREFS, Context.MODE_PRIVATE)
    val allMonitoredIds = myTeamIds + watchedIds + favoriteIds
    if (allMonitoredIds.isEmpty() || freshPlayers.isEmpty()) return

    val maxNetRise = freshPlayers
        .maxOfOrNull { (it.transfersInEvent - it.transfersOutEvent).coerceAtLeast(1) }
        ?.coerceAtLeast(45_000) ?: 60_000

    val maxNetFall = freshPlayers
        .maxOfOrNull { (it.transfersOutEvent - it.transfersInEvent).coerceAtLeast(1) }
        ?.coerceAtLeast(35_000) ?: 50_000

    val todayDateKey = SimpleDateFormat("yyyy-MM-dd", Locale.ENGLISH).format(Date())
    val editor = snapPrefs.edit()

    freshPlayers.filter { it.id in allMonitoredIds }.forEach { player ->
        val key = "player_${player.id}"
        val oldJsonStr = snapPrefs.getString(key, null)

        val currentNews = player.news.trim()
        val isInjuredNow = currentNews.isNotEmpty()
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

        if (oldJsonStr != null) {
            val oldObj = JSONObject(oldJsonStr)
            val oldGoals = oldObj.optInt("goals", player.goalsScored)
            val oldAssists = oldObj.optInt("assists", player.assists)
            val oldBonus = oldObj.optInt("bonus", player.bonus)
            val oldGwPts = oldObj.optInt("gwPts", player.gwPoints)
            val oldNews = oldObj.optString("news", "")
            val oldNowCost = oldObj.optInt("nowCost", player.nowCost)
            lastPriceAlertDate = oldObj.optString("priceAlertDate", "")
            val wasInjured = oldNews.isNotEmpty()

            if (player.nowCost != oldNowCost && oldNowCost > 0) {
                val oldPrice = oldNowCost / 10.0
                val newPrice = player.price
                if (player.nowCost > oldNowCost) {
                    FplNotificationHelper.sendNotification(
                        context,
                        "📈 ارتفع سعر ${player.name} رسمياً!",
                        "زاد سعر ${player.name} من £${String.format(Locale.ENGLISH, "%.1f", oldPrice)}m إلى £${String.format(Locale.ENGLISH, "%.1f", newPrice)}m!"
                    )
                } else {
                    FplNotificationHelper.sendNotification(
                        context,
                        "📉 انخفض سعر ${player.name} رسمياً!",
                        "نزل سعر ${player.name} من £${String.format(Locale.ENGLISH, "%.1f", oldPrice)}m إلى £${String.format(Locale.ENGLISH, "%.1f", newPrice)}m."
                    )
                }
            }

            if (lastPriceAlertDate != todayDateKey) {
                if (priceTargetPercent >= 95.0) {
                    val expectedPrice = String.format(Locale.ENGLISH, "%.1f", player.price + 0.1)
                    FplNotificationHelper.sendNotification(
                        context,
                        "🔥 ${player.name} على وشك الزيادة الليلة!",
                        "وصل مؤشر ${player.name} إلى +${String.format(Locale.ENGLISH, "%.0f", priceTargetPercent)}% ومن المتوقع ارتفاع سعره الليلة إلى £${expectedPrice}m!"
                    )
                    lastPriceAlertDate = todayDateKey
                } else if (priceTargetPercent <= -95.0) {
                    val expectedPrice = String.format(Locale.ENGLISH, "%.1f", player.price - 0.1)
                    FplNotificationHelper.sendNotification(
                        context,
                        "⚠️ تحذير: سعر ${player.name} سينخفض الليلة!",
                        "وصل مؤشر ${player.name} إلى ${String.format(Locale.ENGLISH, "%.0f", priceTargetPercent)}% ومن المتوقع هبوط سعره الليلة إلى £${expectedPrice}m."
                    )
                    lastPriceAlertDate = todayDateKey
                }
            }

            if (isPointsAndInjuryWatched) {
                if (wasInjured && !isInjuredNow) {
                    FplNotificationHelper.sendNotification(
                        context,
                        "✅ اللاعب أصبح متاحاً: ${player.name}",
                        "تعافى ${player.name} من الإصابة وأصبح جاهزاً للمشاركة (السعر: £${player.price}m)!"
                    )
                } else if (!wasInjured && isInjuredNow) {
                    FplNotificationHelper.sendNotification(
                        context,
                        "⚠️ تنبيه إصابة / غياب: ${player.name}",
                        "تحديث حالة ${player.name}: $currentNews"
                    )
                }

                if (player.goalsScored > oldGoals) {
                    val diff = player.goalsScored - oldGoals
                    FplNotificationHelper.sendNotification(
                        context,
                        "⚽ جوووول من لاعبك ${player.name}!",
                        "سجل ${player.name} هدفاً جديداً (+$diff)! نقاطه في الجولة الآن: ${player.gwPoints} pts"
                    )
                }
                if (player.assists > oldAssists) {
                    val diff = player.assists - oldAssists
                    FplNotificationHelper.sendNotification(
                        context,
                        "👟 أسيست من ${player.name}!",
                        "صنع ${player.name} هدفاً (+$diff)! نقاطه في الجولة الآن: ${player.gwPoints} pts"
                    )
                }
                if (player.bonus > oldBonus) {
                    FplNotificationHelper.sendNotification(
                        context,
                        "⭐ نقاط بونص لـ ${player.name}!",
                        "حصل ${player.name} على ${player.bonus} نقاط بونص! إجمالي نقاط الجولة: ${player.gwPoints} pts"
                    )
                } else if (player.gwPoints > oldGwPts && player.goalsScored == oldGoals && player.assists == oldAssists) {
                    val diff = player.gwPoints - oldGwPts
                    FplNotificationHelper.sendNotification(
                        context,
                        "📈 زيادة نقاط لـ ${player.name}",
                        "ارتفعت نقاط ${player.name} بمقدار +$diff لتصبح ${player.gwPoints} نقطة في هذه الجولة!"
                    )
                }
            }
        }

        val newSnapshot = JSONObject().apply {
            put("goals", player.goalsScored)
            put("assists", player.assists)
            put("bonus", player.bonus)
            put("gwPts", player.gwPoints)
            put("news", currentNews)
            put("nowCost", player.nowCost)
            put("priceAlertDate", lastPriceAlertDate)
        }
        editor.putString(key, newSnapshot.toString())
    }

    editor.apply()
}