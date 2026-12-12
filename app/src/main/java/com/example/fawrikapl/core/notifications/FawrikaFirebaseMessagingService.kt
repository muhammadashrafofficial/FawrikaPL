// ==========================================
// File: FawrikaFirebaseMessagingService.kt
// ==========================================

package com.example.fawrikapl.core.notifications


import android.annotation.SuppressLint
import android.content.Context
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage

@SuppressLint("MissingFirebaseInstanceTokenRefresh")
class FawrikaFirebaseMessagingService : FirebaseMessagingService() {

    override fun onMessageReceived(message: RemoteMessage) {
        super.onMessageReceived(message)

        val title = message.data["title"] ?: message.notification?.title
        val body = message.data["body"] ?: message.notification?.body
        val dataToken = message.data["token"]
        val token = dataToken ?: "${title}_${System.currentTimeMillis()}"

        if (isDuplicate(applicationContext, dataToken, title, body)) {
            return
        }

        FplAlertManager.showNotification(
            context = applicationContext,
            uniqueKey = token,
            title = title,
            body = body
        )
    }

    private companion object {
        const val DEDUPE_PREFS = "fawrika_push_dedupe"
        const val TOKEN_WINDOW_MS = 15 * 60 * 1000L
        const val TEXT_WINDOW_MS = 10 * 60 * 1000L
        const val PLAYER_PREFIX = "player_"
        const val TOKEN_TAG = "t:"
        const val TEXT_TAG = "x:"
        val lock = Any()

        fun isDuplicate(
            context: Context,
            rawToken: String?,
            title: String?,
            body: String?
        ): Boolean = synchronized(lock) {
            val now = System.currentTimeMillis()
            val prefs = context.getSharedPreferences(DEDUPE_PREFS, Context.MODE_PRIVATE)

            val tokenKey = rawToken
                ?.takeIf { it.isNotBlank() }
                ?.let { TOKEN_TAG + it.removePrefix(PLAYER_PREFIX) }
            val textKey = if (!title.isNullOrBlank() || !body.isNullOrBlank()) {
                TEXT_TAG + "${title.orEmpty()}\u0001${body.orEmpty()}"
            } else null


            val seen = HashMap<String, Long>()
            for (entry in prefs.getStringSet("seen", emptySet()).orEmpty()) {
                val i = entry.lastIndexOf('|')
                if (i <= 0) continue
                val key = entry.substring(0, i)
                val time = entry.substring(i + 1).toLongOrNull() ?: continue
                val window = if (key.startsWith(TOKEN_TAG)) TOKEN_WINDOW_MS else TEXT_WINDOW_MS
                if (now - time in 0..window) seen[key] = time
            }

            val duplicate = (tokenKey != null && seen.containsKey(tokenKey)) ||
                    (textKey != null && seen.containsKey(textKey))

            if (!duplicate) {
                if (tokenKey != null) seen[tokenKey] = now
                if (textKey != null) seen[textKey] = now
            }

            prefs.edit()
                .putStringSet("seen", seen.map { "${it.key}|${it.value}" }.toSet())
                .apply()
            duplicate
        }
    }
}
