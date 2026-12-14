// ==========================================
// File: FplAlertManager.kt
// ==========================================

package com.fawrika.app.core.notifications

import android.Manifest
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.fawrika.app.MainActivity
import com.fawrika.app.R
import com.fawrika.app.core.data.UserPrefs
import com.google.firebase.messaging.FirebaseMessaging

internal data class TopicSyncPlan(
    val toSubscribe: Set<String>,
    val toUnsubscribe: Set<String>
)

internal fun computeTopicSyncPlan(
    desiredTopics: Set<String>,
    syncedTopics: Set<String>,
    forceResubscribe: Boolean = false
): TopicSyncPlan {
    val toSubscribe = if (forceResubscribe) desiredTopics else desiredTopics - syncedTopics
    val toUnsubscribe = syncedTopics - desiredTopics
    return TopicSyncPlan(toSubscribe = toSubscribe, toUnsubscribe = toUnsubscribe)
}

object FplAlertManager {

    private const val TAG = "FplAlertManager"
    private const val PREFS_NAME = "fawrika_match_alerts_prefs"
    private const val KEY_SUBSCRIBED_IDS = "subscribed_fixture_ids"
    private const val KEY_MY_TEAM_PLAYER_IDS = "my_team_player_ids"
    private const val KEY_SYNCED_TOPICS = "synced_fcm_topics"
    private val syncedTopicsLock = Any()

    fun subscribeTopicConfirmed(context: Context, topic: String) {
        val appCtx = context.applicationContext
        FirebaseMessaging.getInstance().subscribeToTopic(topic)
            .addOnSuccessListener {
                updateSyncedTopics(appCtx, add = topic)
            }
            .addOnFailureListener { e ->
                Log.w(TAG, "Failed to subscribe to FCM topic: $topic", e)
            }
    }

    fun unsubscribeTopicConfirmed(context: Context, topic: String) {
        val appCtx = context.applicationContext
        FirebaseMessaging.getInstance().unsubscribeFromTopic(topic)
            .addOnSuccessListener {
                updateSyncedTopics(appCtx, remove = topic)
            }
            .addOnFailureListener { e ->
                Log.w(TAG, "Failed to unsubscribe from FCM topic: $topic", e)
            }
    }

    fun getSyncedTopics(context: Context): Set<String> = synchronized(syncedTopicsLock) {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.getStringSet(KEY_SYNCED_TOPICS, emptySet()).orEmpty().toSet()
    }

    private fun updateSyncedTopics(
        context: Context,
        add: String? = null,
        remove: String? = null
    ) = synchronized(syncedTopicsLock) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val updated = prefs.getStringSet(KEY_SYNCED_TOPICS, emptySet()).orEmpty().toMutableSet()
        if (add != null) updated.add(add)
        if (remove != null) updated.remove(remove)
        prefs.edit().putStringSet(KEY_SYNCED_TOPICS, HashSet(updated)).apply()
    }

    suspend fun reconcileAllTopics(
        context: Context,
        forceResubscribe: Boolean = false
    ) {
        val appCtx = context.applicationContext
        val userPrefs = UserPrefs(appCtx).apply { awaitLoaded() }

        val desiredTopics = buildSet {
            getSubscribedFixtureIds(appCtx).forEach { add("fixture_$it") }
            userPrefs.watchedPlayerIds.forEach { add("player_$it") }
            if (userPrefs.myTeamNotificationsEnabled) {
                getSavedMyTeamIds(appCtx).forEach { add("player_$it") }
            }
        }

        val plan = computeTopicSyncPlan(
            desiredTopics = desiredTopics,
            syncedTopics = getSyncedTopics(appCtx),
            forceResubscribe = forceResubscribe
        )

        plan.toUnsubscribe.forEach { topic -> unsubscribeTopicConfirmed(appCtx, topic) }
        plan.toSubscribe.forEach { topic -> subscribeTopicConfirmed(appCtx, topic) }
    }

    fun syncMyTeamSubscriptions(
        context: Context,
        newTeamIds: Set<Int>,
        isEnabled: Boolean,
        watchedPlayerIds: Set<Int> = emptySet()
    ) {
        val appCtx = context.applicationContext
        val prefs = appCtx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val oldTeamIds = getSavedMyTeamIds(appCtx)

        if (!isEnabled) {
            oldTeamIds.filter { it !in watchedPlayerIds }.forEach { id ->
                unsubscribeTopicConfirmed(appCtx, "player_$id")
            }
            prefs.edit().remove(KEY_MY_TEAM_PLAYER_IDS).apply()
            return
        }

        // 1. إلغاء الاشتراك من اللاعبين اللي اتباعوا (بشرط ميكونوش مفعلين يدوياً)
        val removed = oldTeamIds - newTeamIds
        removed.filter { it !in watchedPlayerIds }.forEach { id ->
            unsubscribeTopicConfirmed(appCtx, "player_$id")
        }

        // 2. الاشتراك للاعبين الجدد أو اللي فشل اشتراكهم سابقاً ولم يتأكد في syncedTopics
        val synced = getSyncedTopics(appCtx)
        newTeamIds.forEach { id ->
            val topic = "player_$id"
            if (topic !in synced) {
                subscribeTopicConfirmed(appCtx, topic)
            }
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
        if (title.isNullOrBlank() && body.isNullOrBlank()) return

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

        NotificationChannels.registerAll(context)
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        val intent = (context.packageManager.getLaunchIntentForPackage(context.packageName)
            ?: Intent(context, MainActivity::class.java)).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            uniqueKey.hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.notification)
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
        val appCtx = context.applicationContext
        val prefs = appCtx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val current = getSubscribedFixtureIds(appCtx).toMutableSet()
        val topic = "fixture_$fixtureId"

        val nowSubscribed = if (fixtureId in current) {
            current.remove(fixtureId)
            unsubscribeTopicConfirmed(appCtx, topic)
            false
        } else {
            current.add(fixtureId)
            subscribeTopicConfirmed(appCtx, topic)
            true
        }

        prefs.edit()
            .putStringSet(KEY_SUBSCRIBED_IDS, current.map { it.toString() }.toSet())
            .apply()

        return nowSubscribed
    }
}
