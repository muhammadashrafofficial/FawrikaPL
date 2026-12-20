// ==========================================
// File: FawrikaFirebaseMessagingService.kt
// ==========================================

package com.fawrika.app.core.notifications

import android.content.Context
import android.util.Log
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.stringSetPreferencesKey
import com.fawrika.app.core.data.AppDataStores
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class FawrikaFirebaseMessagingService : FirebaseMessagingService() {

    @Suppress("OVERRIDE_DEPRECATION", "DEPRECATION")
    override fun onNewToken(token: String) {
        super.onNewToken(token)
        Log.d(TAG, "FCM onNewToken received (len=${token.length})")
        val appCtx = applicationContext
        reconcileScope.launch {
            runCatching {
                FplAlertManager.reconcileAllTopics(appCtx, forceResubscribe = true)
            }.onFailure { e ->
                Log.w(TAG, "Failed to re-sync FCM topics on token refresh", e)
            }
        }
    }

    override fun onMessageReceived(message: RemoteMessage) {
        super.onMessageReceived(message)

        val title = message.data["title"] ?: message.notification?.title
        val body = message.data["body"] ?: message.notification?.body
        Log.d(
            TAG,
            "FCM onMessageReceived from=${message.from} channel=${message.data["channel_id"]} token=${message.data["token"]} title=$title"
        )
        if (title.isNullOrBlank() && body.isNullOrBlank()) {
            Log.d(TAG, "FCM message skipped: empty title and body")
            return
        }

        val dataToken = message.data["token"]
        val token = dataToken ?: "${title}_${System.currentTimeMillis()}"
        val channelId = message.data["channel_id"]
            ?.takeIf { it.isNotBlank() }
            ?: NotificationChannels.LIVE_MATCHES_AND_GOALS
        val pushedPlayerId = extractPlayerId(message, dataToken)
        val pushedEventType = extractEventType(message, dataToken, title, body)

        if (isDuplicate(applicationContext, dataToken, title, body, pushedPlayerId, pushedEventType)) {
            Log.d(TAG, "FCM message skipped as duplicate: token=$dataToken title=$title")
            return
        }

        Log.d(TAG, "Showing FCM notification on channel=$channelId key=$token")
        FplAlertManager.showNotification(
            context = applicationContext,
            uniqueKey = token,
            title = title,
            body = body,
            channelId = channelId
        )
    }

    internal companion object {
        private const val TAG = "FawrikaFCM"
        private val KEY_SEEN = stringSetPreferencesKey("seen")
        private const val TOKEN_WINDOW_MS = 15 * 60 * 1000L
        private const val TEXT_WINDOW_MS = 10 * 60 * 1000L
        private const val PLAYER_PUSH_WINDOW_MS = 12 * 60 * 1000L
        private const val PLAYER_PREFIX = "player_"
        private const val TOPIC_PLAYER_PREFIX = "/topics/player_"
        private const val TOKEN_TAG = "t:"
        private const val TEXT_TAG = "x:"
        private const val PLAYER_TAG = "p:"
        private const val PLAYER_EVENT_TAG = "pe:"
        private val lock = Any()
        private val reconcileScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

        private fun extractPlayerId(message: RemoteMessage, rawToken: String?): Int? {
            message.data["player_id"]?.trim()?.toIntOrNull()?.takeIf { it > 0 }?.let { return it }
            message.from?.takeIf { it.startsWith(TOPIC_PLAYER_PREFIX) }
                ?.removePrefix(TOPIC_PLAYER_PREFIX)
                ?.takeWhile { it.isDigit() }
                ?.toIntOrNull()
                ?.takeIf { it > 0 }
                ?.let { return it }
            rawToken?.takeIf { it.startsWith(PLAYER_PREFIX) }
                ?.removePrefix(PLAYER_PREFIX)
                ?.takeWhile { it.isDigit() }
                ?.toIntOrNull()
                ?.takeIf { it > 0 }
                ?.let { return it }
            return null
        }

        private fun extractEventType(
            message: RemoteMessage,
            rawToken: String?,
            title: String?,
            body: String?
        ): String? {
            val explicit = message.data["event_type"]?.trim()?.lowercase()?.takeIf { it.isNotBlank() }
            if (explicit != null) {
                return when {
                    "goal" in explicit -> "goal"
                    "assist" in explicit -> "assist"
                    else -> explicit
                }
            }
            val combined = "${rawToken.orEmpty()} ${title.orEmpty()} ${body.orEmpty()}".lowercase()
            val hasGoal = "goal" in combined || "هدف" in combined || "سجل" in combined || "سجّل" in combined
            val hasAssist = "assist" in combined || "أسيست" in combined || "اسيست" in combined || "صنع" in combined
            return when {
                hasGoal && !hasAssist -> "goal"
                hasAssist && !hasGoal -> "assist"
                else -> null
            }
        }

        private fun playerDedupeKey(playerId: Int, eventType: String?): String =
            if (eventType.isNullOrBlank()) "$PLAYER_TAG$playerId" else "$PLAYER_EVENT_TAG${playerId}:$eventType"

        fun wasPlayerRecentlyNotified(
            context: Context,
            playerId: Int,
            eventType: String? = null,
            windowMs: Long = PLAYER_PUSH_WINDOW_MS
        ): Boolean {
            synchronized(lock) {
                if (playerId <= 0) return false
                val now = System.currentTimeMillis()
                val prefs = AppDataStores.pushDedupe.read(context)
                val targetKey = playerDedupeKey(playerId, eventType)
                val genericKey = "$PLAYER_TAG$playerId"
                for (entry in prefs[KEY_SEEN].orEmpty()) {
                    val i = entry.lastIndexOf('|')
                    if (i <= 0) continue
                    val key = entry.substring(0, i)
                    if (key != targetKey && key != genericKey) continue
                    val time = entry.substring(i + 1).toLongOrNull() ?: continue
                    if (now - time in 0..windowMs) return true
                }
                return false
            }
        }

        fun markPlayerNotified(context: Context, playerId: Int, eventType: String? = null) {
            if (playerId <= 0) return
            synchronized(lock) {
                val now = System.currentTimeMillis()
                val prefs = AppDataStores.pushDedupe.read(context)
                val seen = loadActiveEntriesLocked(prefs, now)
                seen[playerDedupeKey(playerId, eventType)] = now
                val encoded = seen.map { "${it.key}|${it.value}" }.toSet()
                AppDataStores.pushDedupe.editSync(context) { mutable ->
                    mutable[KEY_SEEN] = encoded
                }
            }
        }

        private fun loadActiveEntriesLocked(
            prefs: Preferences,
            now: Long
        ): HashMap<String, Long> {
            val seen = HashMap<String, Long>()
            for (entry in prefs[KEY_SEEN].orEmpty()) {
                val i = entry.lastIndexOf('|')
                if (i <= 0) continue
                val key = entry.substring(0, i)
                val time = entry.substring(i + 1).toLongOrNull() ?: continue
                val window = when {
                    key.startsWith(TOKEN_TAG) -> TOKEN_WINDOW_MS
                    key.startsWith(PLAYER_TAG) || key.startsWith(PLAYER_EVENT_TAG) -> PLAYER_PUSH_WINDOW_MS
                    else -> TEXT_WINDOW_MS
                }
                if (now - time in 0..window) seen[key] = time
            }
            return seen
        }

        fun isDuplicate(
            context: Context,
            rawToken: String?,
            title: String?,
            body: String?,
            playerId: Int? = null,
            eventType: String? = null
        ): Boolean = synchronized(lock) {
            val now = System.currentTimeMillis()
            val prefs = AppDataStores.pushDedupe.read(context)

            val tokenKey = rawToken
                ?.takeIf { it.isNotBlank() }
                ?.let { TOKEN_TAG + it.removePrefix(PLAYER_PREFIX) }
            val textKey = if (!title.isNullOrBlank() || !body.isNullOrBlank()) {
                TEXT_TAG + "${title.orEmpty()}\u0001${body.orEmpty()}"
            } else null

            val seen = loadActiveEntriesLocked(prefs, now)

            val duplicate = (tokenKey != null && seen.containsKey(tokenKey)) ||
                    (textKey != null && seen.containsKey(textKey))

            if (!duplicate) {
                if (tokenKey != null) seen[tokenKey] = now
                if (textKey != null) seen[textKey] = now
                if (playerId != null && playerId > 0) seen[playerDedupeKey(playerId, eventType)] = now
            }

            val encoded = seen.map { "${it.key}|${it.value}" }.toSet()
            AppDataStores.pushDedupe.editSync(context) { mutable ->
                mutable[KEY_SEEN] = encoded
            }
            duplicate
        }
    }
}
