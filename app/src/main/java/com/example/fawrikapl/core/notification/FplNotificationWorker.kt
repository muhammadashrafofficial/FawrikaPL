package com.example.fawrikapl.core.notification

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.ActivityCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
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
import com.example.fawrikapl.R
import com.example.fawrikapl.core.data.FplRepository
import com.example.fawrikapl.core.designsystem.USE_SAFE_KITS
import com.example.fawrikapl.core.model.PlayerDto
import com.example.fawrikapl.core.network.FplNativeNetwork
import com.example.fawrikapl.core.network.RetrofitClient
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.concurrent.TimeUnit
import kotlin.math.abs
import kotlin.random.Random

private const val DEADLINE_SNIPER_WORK_NAME = "fpl_deadline_sniper"
private const val CHANNEL_ID = "fpl_live_alerts_channel"
private const val PREFS_NAME = "fpl_prefs"
private const val SNAPSHOT_PREFS = "fpl_notif_snapshots"
private const val LIVE_FAST_WORK_NAME = "fpl_live_match_fast_poll"
private const val PRICE_SNIPER_WORK_NAME = "fpl_daily_price_sniper"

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
        val myTeamAlertsEnabled = prefs.getBoolean("notify_my_team_enabled", false)
        val allPricesAlertsEnabled = prefs.getBoolean("notify_all_prices_enabled", false)
        val deadlineAlertsEnabled = prefs.getBoolean("notify_deadline_enabled", false)

        val watchedPlayerIds = (prefs.getStringSet("watched_player_ids", emptySet()) ?: emptySet())
            .mapNotNull { it.toIntOrNull() }
            .toSet()

        val favoritePlayerIds = (prefs.getStringSet("favorite_player_ids", emptySet()) ?: emptySet())
            .mapNotNull { it.toIntOrNull() }
            .toSet()

        val savedManagerId = prefs.getInt("saved_manager_id", -1).takeIf { it > 0 }


        if (!myTeamAlertsEnabled && !allPricesAlertsEnabled && !deadlineAlertsEnabled &&
            watchedPlayerIds.isEmpty() && favoritePlayerIds.isEmpty()
        ) {
            return Result.success()
        }

        return try {
            val repo = FplRepository(appContext)
            val cachedGwId = repo.getCachedBootstrap()?.third?.id


            val hasLiveMatch = if (cachedGwId != null && cachedGwId > 0) {
                try {
                    val fixtures = RetrofitClient.api.getFixtures(cachedGwId)
                    fixtures.any { it.started == true && !it.finished && !it.finishedProvisional }
                } catch (_: Exception) {
                    false
                }
            } else {
                true
            }


            val inPriceWindow = isPriceChangeWindowUtc()


            val lastFullSync = prefs.getLong("worker_last_full_sync_ms", 0L)
            val oneHourMs = 60 * 60 * 1000L
            val savedDeadlineIso = prefs.getString("next_deadline_iso", "").orEmpty()
            val savedDeadlineMs = FplNotificationHelper.parseIsoDeadlineMillis(savedDeadlineIso)
            val needsDeadlineSync = deadlineAlertsEnabled && savedDeadlineMs <= System.currentTimeMillis()
            val isDueForHourlySync = (System.currentTimeMillis() - lastFullSync) >= oneHourMs || needsDeadlineSync


            if (deadlineAlertsEnabled) {
                FplNotificationHelper.evaluateAndSendDeadlineAlert(appContext)
                FplNotificationHelper.scheduleDeadlineReminderCheck(appContext)
            }

            if (!hasLiveMatch && !inPriceWindow && !isDueForHourlySync) {
                if (deadlineAlertsEnabled) {
                    FplNotificationHelper.evaluateAndSendDeadlineAlert(appContext)
                    FplNotificationHelper.scheduleDeadlineReminderCheck(appContext)
                }
                return Result.success()
            }

            val (freshPlayers, _, freshGw) = repo.refreshBootstrapFromNetwork(runNotificationCheck = false)
            prefs.edit().putLong("worker_last_full_sync_ms", System.currentTimeMillis()).apply()

            val currentGwId = freshGw?.id ?: cachedGwId ?: 1


            val myTeamPlayerIds = if (myTeamAlertsEnabled && savedManagerId != null) {
                val teamCacheKey = "cached_team_ids_${savedManagerId}_gw_$currentGwId"
                val cachedSet = prefs.getStringSet(teamCacheKey, null)
                if (!cachedSet.isNullOrEmpty()) {
                    cachedSet.mapNotNull { it.toIntOrNull() }.toSet()
                } else {
                    val (_, picks) = FplNativeNetwork.fetchManagerAndPicks(savedManagerId, currentGwId)
                    val ids = picks.map { it.playerId }.toSet()
                    if (ids.isNotEmpty()) {
                        prefs.edit { putStringSet(teamCacheKey, ids.map { it.toString() }.toSet()) }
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
                favoriteIds = favoritePlayerIds,
                trackAllPlayersPrices = allPricesAlertsEnabled
            )


            if (hasLiveMatch || inPriceWindow) {
                FplNotificationHelper.scheduleNextFastCheck(appContext, delayMinutes = 5)
            }


            FplNotificationHelper.scheduleDailyPriceWindowCheck(appContext)

            Result.success()
        } catch (e: Exception) {
            e.printStackTrace()
            Result.retry()
        }
    }

    private fun isPriceChangeWindowUtc(): Boolean {
        val utcCal = Calendar.getInstance(TimeZone.getTimeZone("UTC"))
        val hour = utcCal.get(Calendar.HOUR_OF_DAY)
        val minute = utcCal.get(Calendar.MINUTE)
        val totalMinutes = hour * 60 + minute

        return totalMinutes in 85..135
    }
}

object FplNotificationHelper {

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

    fun scheduleDeadlineReminderCheck(context: Context) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        if (!prefs.getBoolean("notify_deadline_enabled", false)) return

        val deadlineIso = prefs.getString("next_deadline_iso", "").orEmpty()
        val deadlineMillis = parseIsoDeadlineMillis(deadlineIso)
        val now = System.currentTimeMillis()
        if (deadlineMillis <= now) return

        // موعد التنبيه: قبل الديدلاين بـ 60 دقيقة
        val triggerAtMillis = deadlineMillis - (60 * 60 * 1000L)
        val delayMs = (triggerAtMillis - now).coerceAtLeast(60_000L)

        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()

        val deadlineRequest = OneTimeWorkRequestBuilder<FplNotificationWorker>()
            .setInitialDelay(delayMs, TimeUnit.MILLISECONDS)
            .setConstraints(constraints)
            .build()

        WorkManager.getInstance(context).enqueueUniqueWork(
            DEADLINE_SNIPER_WORK_NAME,
            ExistingWorkPolicy.REPLACE,
            deadlineRequest
        )
    }

    fun evaluateAndSendDeadlineAlert(context: Context) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        if (!prefs.getBoolean("notify_deadline_enabled", false)) return

        val gwId = prefs.getInt("next_deadline_gw_id", -1)
        val deadlineIso = prefs.getString("next_deadline_iso", "").orEmpty()
        if (gwId <= 0 || deadlineIso.isBlank()) return

        val lastAlertedGw = prefs.getInt("last_alerted_deadline_gw", -1)
        if (lastAlertedGw == gwId) return

        val deadlineMillis = parseIsoDeadlineMillis(deadlineIso)
        val now = System.currentTimeMillis()
        val remainingMillis = deadlineMillis - now

        // إرسال الإشعار إذا تبقى على الديدلاين بين دقيقة واحدة و75 دقيقة
        val minWindowMs = 60 * 1000L
        val maxWindowMs = 75 * 60 * 1000L

        if (remainingMillis in minWindowMs..maxWindowMs) {
            val minutesLeft = (remainingMillis / (60 * 1000L)).coerceAtLeast(1)
            val localTimeFormat = SimpleDateFormat("hh:mm a", Locale.ENGLISH)
            val formattedDeadline = localTimeFormat.format(Date(deadlineMillis))

            sendNotification(
                context = context,
                title = "⏰ اقترب ديدلاين الجولة GW$gwId!",
                message = "متبقي $minutesLeft دقيقة فقط على إغلاق الانتقالات ($formattedDeadline). لا تنسَ حفظ تشكيلتك وتحديد الكابتن!"
            )
            prefs.edit { putInt("last_alerted_deadline_gw", gwId) }
        }
    }
    fun createNotificationChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Fawrika PL Live Goals, Prices & Injury Alerts",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "إشعارات تغير أسعار اللاعبين والأهداف والنقاط والإصابات"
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

    fun triggerImmediateCheck(context: Context) {
        createNotificationChannel(context)
        val request = OneTimeWorkRequestBuilder<FplNotificationWorker>().build()
        WorkManager.getInstance(context).enqueue(request)
    }

    fun sendNotification(
        context: Context,
        title: String,
        message: String,
        player: PlayerDto? = null
    ) {
        createNotificationChannel(context)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ActivityCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED
            ) {
                android.util.Log.w("FawrikaWorker", "Notification blocked: POST_NOTIFICATIONS permission not granted")
                return
            }
        }

        val largeIconBitmap = try {
            if (USE_SAFE_KITS && player != null) {
                NotificationKitBitmapGenerator.getKitBitmap(
                    context = context,
                    teamCode = player.teamCode,
                    teamShort = "",
                    isGoalkeeper = player.position == 1
                )
            } else null
        } catch (e: Exception) {
            android.util.Log.e("FawrikaWorker", "Kit bitmap error: ${e.message}")
            null
        }

        val builder = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification_fawrika)
            .setLargeIcon(largeIconBitmap)
            .setContentTitle(title)
            .setContentText(message)
            .setStyle(NotificationCompat.BigTextStyle().bigText(message))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)

        NotificationManagerCompat.from(context).notify(Random.nextInt(1000, 999999), builder.build())
        android.util.Log.d("FawrikaWorker", "Notification sent: $title")
    }}

fun evaluateAndSendNotifications(
    context: Context,
    freshPlayers: List<PlayerDto>,
    myTeamIds: Set<Int>,
    watchedIds: Set<Int>,
    favoriteIds: Set<Int> = emptySet(),
    trackAllPlayersPrices: Boolean = true
) {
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
    // لاعبين غير مهمّين (مش في فريقك/مراقبة/مفضلة) تتجمع تغييرات أسعارهم في إشعار واحد
    val risers = mutableListOf<PlayerDto>()
    val fallers = mutableListOf<PlayerDto>()

    snapPrefs.edit {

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

                if (player.nowCost != oldNowCost && oldNowCost > 0 && !isPriorityPlayer) {
                    if (player.nowCost > oldNowCost) risers.add(player) else fallers.add(player)
                }

                if (player.nowCost != oldNowCost && oldNowCost > 0 && isPriorityPlayer) {
                    val oldPrice = oldNowCost / 10.0
                    val newPrice = player.nowCost / 10.0
                    val diff = abs(newPrice - oldPrice)
                    val tag = if (player.id in myTeamIds) " (في تشكيلتك)" else ""

                    if (player.nowCost > oldNowCost) {
                        FplNotificationHelper.sendNotification(
                            context = context,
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
                            player = player
                        )
                    } else {
                        FplNotificationHelper.sendNotification(
                            context = context,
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
                            player = player
                        )
                    }
                }


                if (isPriorityPlayer && lastPriceAlertDate != todayDateKey) {
                    if (priceTargetPercent >= 95.0) {
                        val expectedPrice =
                            String.format(Locale.ENGLISH, "%.1f", (player.nowCost / 10.0) + 0.1)
                        FplNotificationHelper.sendNotification(
                            context = context,
                            title = "🔥 ${player.name} على وشك الزيادة الليلة!",
                            message = "وصل مؤشر ${player.name} إلى +${
                                String.format(
                                    Locale.ENGLISH,
                                    "%.0f",
                                    priceTargetPercent
                                )
                            }% ومن المتوقع ارتفاع سعره إلى £${expectedPrice}m!",
                            player = player
                        )
                        lastPriceAlertDate = todayDateKey
                    } else if (priceTargetPercent <= -95.0) {
                        val expectedPrice =
                            String.format(Locale.ENGLISH, "%.1f", (player.nowCost / 10.0) - 0.1)
                        FplNotificationHelper.sendNotification(
                            context = context,
                            title = "⚠️ تحذير: سعر ${player.name} سينخفض الليلة!",
                            message = "وصل مؤشر ${player.name} إلى ${
                                String.format(
                                    Locale.ENGLISH,
                                    "%.0f",
                                    priceTargetPercent
                                )
                            }% ومن المتوقع هبوط سعره إلى £${expectedPrice}m.",
                            player = player
                        )
                        lastPriceAlertDate = todayDateKey
                    }
                }

                if (isPointsAndInjuryWatched) {
                    if (wasInjured && !isInjuredNow) {
                        FplNotificationHelper.sendNotification(
                            context = context,
                            title = "✅ اللاعب أصبح متاحاً: ${player.name}",
                            message = "تعافى ${player.name} من الإصابة وأصبح جاهزاً للمشاركة (السعر: £${player.nowCost / 10.0}m)!",
                            player = player
                        )
                    } else if (!wasInjured && isInjuredNow) {
                        FplNotificationHelper.sendNotification(
                            context = context,
                            title = "⚠️ تنبيه إصابة / غياب: ${player.name}",
                            message = "تحديث حالة ${player.name}: $currentNews",
                            player = player
                        )
                    }

                    if (player.goalsScored > oldGoals) {
                        val diff = player.goalsScored - oldGoals
                        FplNotificationHelper.sendNotification(
                            context = context,
                            title = "⚽ جوووول من لاعبك ${player.name}!",
                            message = "سجل ${player.name} هدفاً جديداً (+$diff)! نقاطه في الجولة الآن: ${player.gwPoints} pts",
                            player = player
                        )
                    }
                    if (player.assists > oldAssists) {
                        val diff = player.assists - oldAssists
                        FplNotificationHelper.sendNotification(
                            context = context,
                            title = "👟 أسيست من ${player.name}!",
                            message = "صنع ${player.name} هدفاً (+$diff)! نقاطه في الجولة الآن: ${player.gwPoints} pts",
                            player = player
                        )
                    }
                    if (player.bonus > oldBonus) {
                        FplNotificationHelper.sendNotification(
                            context = context,
                            title = "⭐ نقاط بونص لـ ${player.name}!",
                            message = "حصل ${player.name} على +${player.bonus - oldBonus} نقاط بونص! إجمالي نقاط الجولة: ${player.gwPoints} pts",
                            player = player
                        )
                    } else if (player.gwPoints > oldGwPts && player.goalsScored == oldGoals && player.assists == oldAssists) {
                        val diff = player.gwPoints - oldGwPts
                        FplNotificationHelper.sendNotification(
                            context = context,
                            title = "📈 زيادة نقاط لـ ${player.name}",
                            message = "ارتفعت نقاط ${player.name} بمقدار +$diff لتصبح ${player.gwPoints} نقطة في هذه الجولة!",
                            player = player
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
            putString(key, newSnapshot.toString())
        }

        sendPriceSummary(context, risers, fallers)
    }
}

private fun sendPriceSummary(
    context: Context,
    risers: List<PlayerDto>,
    fallers: List<PlayerDto>
) {
    fun describe(list: List<PlayerDto>): String {
        val top = list.sortedByDescending { it.ownership.toDoubleOrNull() ?: 0.0 }.take(5)
        val names = top.joinToString("، ") {
            "${it.name} (£${String.format(Locale.ENGLISH, "%.1f", it.nowCost / 10.0)}m)"
        }
        val rest = list.size - top.size
        return if (rest > 0) "$names + $rest آخرين" else names
    }

    if (risers.isNotEmpty()) {
        FplNotificationHelper.sendNotification(
            context = context,
            title = "📈 ارتفع سعر ${risers.size} لاعب",
            message = describe(risers)
        )
    }
    if (fallers.isNotEmpty()) {
        FplNotificationHelper.sendNotification(
            context = context,
            title = "📉 انخفض سعر ${fallers.size} لاعب",
            message = describe(fallers)
        )
    }
}
