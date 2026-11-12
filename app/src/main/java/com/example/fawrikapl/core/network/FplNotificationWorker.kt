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
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.fawrikapl.core.database.FplRepository
import com.example.fawrikapl.core.model.PlayerDto
import org.json.JSONObject
import java.util.concurrent.TimeUnit
import kotlin.random.Random

private const val CHANNEL_ID = "fpl_live_alerts_channel"
private const val PREFS_NAME = "fpl_prefs"
private const val SNAPSHOT_PREFS = "fpl_notif_snapshots"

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

        val savedManagerId = prefs.getInt("saved_manager_id", -1).takeIf { it > 0 }

        if (!myTeamAlertsEnabled && watchedPlayerIds.isEmpty()) {
            return Result.success()
        }

        return try {
            val repo = FplRepository(appContext)
            val (freshPlayers, _, freshGw) = repo.refreshBootstrapFromNetwork()

            val myTeamPlayerIds = if (myTeamAlertsEnabled && savedManagerId != null) {
                val (_, picks) = FplNativeNetwork.fetchManagerAndPicks(savedManagerId, freshGw?.id ?: 1)
                picks.map { it.playerId }.toSet()
            } else {
                emptySet()
            }

            evaluateAndSendNotifications(
                context = appContext,
                freshPlayers = freshPlayers,
                myTeamIds = myTeamPlayerIds,
                watchedIds = watchedPlayerIds
            )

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
                "FPL Live Goals & Injury Alerts",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "إشعارات أهداف ونقاط وإصابات لاعبي فريقك واللاعبين المتابعين"
            }
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            manager.createNotificationChannel(channel)
        }
    }

    fun schedulePeriodicChecks(context: Context) {
        createNotificationChannel(context)
        val request = PeriodicWorkRequestBuilder<FplNotificationWorker>(15, TimeUnit.MINUTES)
            .build()
        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            "fpl_live_monitor_work",
            ExistingPeriodicWorkPolicy.UPDATE,
            request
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
    watchedIds: Set<Int>
) {
    val snapPrefs = context.getSharedPreferences(SNAPSHOT_PREFS, Context.MODE_PRIVATE)
    val allMonitoredIds = myTeamIds + watchedIds
    if (allMonitoredIds.isEmpty()) return

    val editor = snapPrefs.edit()

    freshPlayers.filter { it.id in allMonitoredIds }.forEach { player ->
        val key = "player_${player.id}"
        val oldJsonStr = snapPrefs.getString(key, null)

        val currentNews = player.news.trim()
        val isInjuredNow = currentNews.isNotEmpty()

        if (oldJsonStr != null) {
            val oldObj = JSONObject(oldJsonStr)
            val oldGoals = oldObj.optInt("goals", player.goalsScored)
            val oldAssists = oldObj.optInt("assists", player.assists)
            val oldBonus = oldObj.optInt("bonus", player.bonus)
            val oldGwPts = oldObj.optInt("gwPts", player.gwPoints)
            val oldNews = oldObj.optString("news", "")
            val wasInjured = oldNews.isNotEmpty()

            // 1. إشعارات اللاعبين المتابعين بالجرس (أو لاعبي فريقي) عند التعافي من الإصابة أو حدوث إصابة
            if (player.id in watchedIds || player.id in myTeamIds) {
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
            }

            // 2. إشعارات أحداث المباراة والنقاط للاعبي فريقي (أو المتابعين)
            if (player.id in myTeamIds || player.id in watchedIds) {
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

        // حفظ الحالة الحالية للمقارنة في المرة القادمة
        val newSnapshot = JSONObject().apply {
            put("goals", player.goalsScored)
            put("assists", player.assists)
            put("bonus", player.bonus)
            put("gwPts", player.gwPoints)
            put("news", currentNews)
        }
        editor.putString(key, newSnapshot.toString())
    }

    editor.apply()
}