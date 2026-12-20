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
import androidx.datastore.preferences.core.stringSetPreferencesKey
import com.fawrika.app.MainActivity
import com.fawrika.app.R
import com.fawrika.app.core.data.AppDataStores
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
    private val KEY_SUBSCRIBED_IDS = stringSetPreferencesKey("subscribed_fixture_ids")
    private val KEY_MY_TEAM_PLAYER_IDS = stringSetPreferencesKey("my_team_player_ids")
    private val KEY_SYNCED_TOPICS = stringSetPreferencesKey("synced_fcm_topics")
    private val syncedTopicsLock = Any()

    fun subscribeTopicConfirmed(context: Context, topic: String) {
        val appCtx = context.applicationContext
        FirebaseMessaging.getInstance().subscribeToTopic(topic)
            .addOnSuccessListener {
                Log.d(TAG, "Subscribed to FCM topic: $topic")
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
                Log.d(TAG, "Unsubscribed from FCM topic: $topic")
                updateSyncedTopics(appCtx, remove = topic)
            }
            .addOnFailureListener { e ->
                Log.w(TAG, "Failed to unsubscribe from FCM topic: $topic", e)
            }
    }

    fun getSyncedTopics(context: Context): Set<String> = synchronized(syncedTopicsLock) {
        AppDataStores.matchAlerts.read(context.applicationContext)[KEY_SYNCED_TOPICS].orEmpty().toSet()
    }

    private fun updateSyncedTopics(
        context: Context,
        add: String? = null,
        remove: String? = null
    ) = synchronized(syncedTopicsLock) {
        val appCtx = context.applicationContext
        val updated = AppDataStores.matchAlerts.read(appCtx)[KEY_SYNCED_TOPICS].orEmpty().toMutableSet()
        if (add != null) updated.add(add)
        if (remove != null) updated.remove(remove)
        val snapshot = HashSet(updated)
        AppDataStores.matchAlerts.editAsync(appCtx) { mutable ->
            mutable[KEY_SYNCED_TOPICS] = snapshot
        }
    }

    suspend fun reconcileAllTopics(
        context: Context,
        forceResubscribe: Boolean = false
    ) {
        val appCtx = context.applicationContext
        AppDataStores.matchAlerts.awaitLoaded(appCtx)
        val userPrefs = UserPrefs(appCtx).apply { awaitLoaded() }

        val desiredTopics = buildSet {
            getSubscribedFixtureIds(appCtx).forEach { add("fixture_$it") }
            userPrefs.watchedPlayerIds.forEach { add("player_$it") }
            if (userPrefs.myTeamNotificationsEnabled) {
                getSavedMyTeamIds(appCtx).forEach { add("player_$it") }
            }
        }

        val syncedTopics = getSyncedTopics(appCtx)
        val plan = computeTopicSyncPlan(
            desiredTopics = desiredTopics,
            syncedTopics = syncedTopics,
            forceResubscribe = forceResubscribe
        )
        Log.d(
            TAG,
            "reconcileAllTopics(force=$forceResubscribe) desired=$desiredTopics synced=$syncedTopics toSub=${plan.toSubscribe} toUnsub=${plan.toUnsubscribe}"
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
        val oldTeamIds = getSavedMyTeamIds(appCtx)

        if (!isEnabled) {
            oldTeamIds.filter { it !in watchedPlayerIds }.forEach { id ->
                unsubscribeTopicConfirmed(appCtx, "player_$id")
            }
            AppDataStores.matchAlerts.editAsync(appCtx) { mutable ->
                mutable.remove(KEY_MY_TEAM_PLAYER_IDS)
            }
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

        val encoded = newTeamIds.map { it.toString() }.toSet()
        AppDataStores.matchAlerts.editAsync(appCtx) { mutable ->
            mutable[KEY_MY_TEAM_PLAYER_IDS] = encoded
        }
    }

    fun getSavedMyTeamIds(context: Context): Set<Int> {
        return AppDataStores.matchAlerts.read(context.applicationContext)[KEY_MY_TEAM_PLAYER_IDS]
            .orEmpty()
            .mapNotNull { it.toIntOrNull() }
            .toSet()
    }

    fun getSubscribedFixtureIds(context: Context): Set<Int> {
        return AppDataStores.matchAlerts.read(context.applicationContext)[KEY_SUBSCRIBED_IDS]
            .orEmpty()
            .mapNotNull { it.toIntOrNull() }
            .toSet()
    }

    fun isSubscribed(context: Context, fixtureId: Int): Boolean =
        fixtureId in getSubscribedFixtureIds(context)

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

        val priority = when (channelId) {
            NotificationChannels.PRICE_CHANGES -> NotificationCompat.PRIORITY_LOW
            NotificationChannels.INJURIES_AND_NEWS -> NotificationCompat.PRIORITY_DEFAULT
            else -> NotificationCompat.PRIORITY_HIGH
        }
        val smallIcon = if (channelId == NotificationChannels.PRICE_CHANGES) {
            R.drawable.price_change
        } else {
            R.drawable.notification
        }

        val notification = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(smallIcon)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(priority)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        manager.notify(uniqueKey.hashCode(), notification)
    }

    fun toggleSubscription(context: Context, fixtureId: Int): Boolean {
        val appCtx = context.applicationContext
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

        val encoded = current.map { it.toString() }.toSet()
        AppDataStores.matchAlerts.editAsync(appCtx) { mutable ->
            mutable[KEY_SUBSCRIBED_IDS] = encoded
        }

        return nowSubscribed
    }
}
