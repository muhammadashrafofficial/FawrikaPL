// ==========================================
// File: FplAlertManager.kt
// ==========================================

package com.example.fawrikapl.core.notification

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.fawrikapl.MainActivity
import com.example.fawrikapl.R
import com.example.fawrikapl.core.model.FixtureDto
import com.example.fawrikapl.core.model.PlayerDto
import com.example.fawrikapl.core.model.TeamDto
import com.google.firebase.messaging.FirebaseMessaging

object FplAlertManager {

    private const val PREFS_NAME = "fawrika_match_alerts_prefs"
    private const val KEY_SUBSCRIBED_IDS = "subscribed_fixture_ids"
    private const val KEY_MY_TEAM_PLAYER_IDS = "my_team_player_ids"

    fun syncMyTeamSubscriptions(
        context: Context,
        newTeamIds: Set<Int>,
        isEnabled: Boolean,
        watchedPlayerIds: Set<Int> = emptySet()
    ) {

        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val oldTeamIds = getSavedMyTeamIds(context)
        val messaging = FirebaseMessaging.getInstance()

        if (!isEnabled) {
            oldTeamIds.filter { it !in watchedPlayerIds }.forEach { id ->
                messaging.unsubscribeFromTopic("player_$id")
            }
            prefs.edit().remove(KEY_MY_TEAM_PLAYER_IDS).apply()
            return
        }

        if (newTeamIds.isEmpty()) return

        // 1. إلغاء الاشتراك من اللاعبين اللي اتباعوا (بشرط ميكونوش مفعلين يدوياً)
        val removed = oldTeamIds - newTeamIds
        removed.filter { it !in watchedPlayerIds }.forEach { id ->
            messaging.unsubscribeFromTopic("player_$id")
        }

        // 2. الاشتراك التلقائي للاعبين الجدد في التشكيلة
        val added = newTeamIds - oldTeamIds
        added.forEach { id ->
            messaging.subscribeToTopic("player_$id")
        }

        prefs.edit()
            .putStringSet(KEY_MY_TEAM_PLAYER_IDS, newTeamIds.map { it.toString() }.toSet())
            .apply()
    }

    fun getSavedMyTeamIds(context: Context): Set<Int> {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getStringSet(KEY_MY_TEAM_PLAYER_IDS, emptySet())
            .orEmpty()
            .mapNotNull { it.toIntOrNull() }
            .toSet()
    }

    fun getSubscribedFixtureIds(context: Context): Set<Int> {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getStringSet(KEY_SUBSCRIBED_IDS, emptySet())
            .orEmpty()
            .mapNotNull { it.toIntOrNull() }
            .toSet()
    }

    fun isSubscribed(context: Context, fixtureId: Int): Boolean {
        return fixtureId in getSubscribedFixtureIds(context)
    }

    fun showNotification(
        context: Context,
        uniqueKey: String,
        title: String?,
        body: String?,
        channelId: String = NotificationChannels.LIVE_MATCHES_AND_GOALS
    ) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            return
        }

        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        val intent = context.packageManager.getLaunchIntentForPackage(context.packageName)?.apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            uniqueKey.hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(android.R.drawable.ic_popup_reminder)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        manager.notify(uniqueKey.hashCode(), notification)
    }

    fun toggleSubscription(context: Context, fixtureId: Int): Boolean {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val current = getSubscribedFixtureIds(context).toMutableSet()
        val topic = "fixture_$fixtureId"

        val nowSubscribed = if (fixtureId in current) {
            current.remove(fixtureId)
            FirebaseMessaging.getInstance().unsubscribeFromTopic(topic)
            false
        } else {
            current.add(fixtureId)
            FirebaseMessaging.getInstance().subscribeToTopic(topic)
            true
        }

        prefs.edit()
            .putStringSet(KEY_SUBSCRIBED_IDS, current.map { it.toString() }.toSet())
            .apply()

        return nowSubscribed
    }
}
