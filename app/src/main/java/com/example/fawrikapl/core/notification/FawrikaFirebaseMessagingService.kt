// ==========================================
// File: FawrikaFirebaseMessagingService.kt
// ==========================================

package com.example.fawrikapl.core.notification


import android.annotation.SuppressLint
import android.content.Context
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import androidx.core.content.edit

@SuppressLint("MissingFirebaseInstanceTokenRefresh")
class FawrikaFirebaseMessagingService : FirebaseMessagingService() {

    override fun onMessageReceived(message: RemoteMessage) {
        super.onMessageReceived(message)

        val title = message.data["title"] ?: message.notification?.title
        val body = message.data["body"] ?: message.notification?.body
        val dataToken = message.data["token"]
        val token = dataToken ?: "${title}_${System.currentTimeMillis()}"


        if (!dataToken.isNullOrBlank() && isDuplicate(applicationContext, dataToken)) {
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
        const val DEDUPE_WINDOW_MS = 15 * 60 * 1000L
        const val PLAYER_PREFIX = "player_"
        val lock = Any()


        fun isDuplicate(context: Context, rawToken: String): Boolean = synchronized(lock) {
            val canonical = rawToken.removePrefix(PLAYER_PREFIX)
            val now = System.currentTimeMillis()
            val prefs = context.getSharedPreferences(DEDUPE_PREFS, Context.MODE_PRIVATE)


            val fresh = HashMap<String, Long>()
            for (entry in prefs.getStringSet("seen", emptySet()).orEmpty()) {
                val i = entry.lastIndexOf('|')
                if (i <= 0) continue
                val time = entry.substring(i + 1).toLongOrNull() ?: continue
                if (now - time in 0..DEDUPE_WINDOW_MS) fresh[entry.substring(0, i)] = time
            }

            val duplicate = fresh.containsKey(canonical)
            if (!duplicate) fresh[canonical] = now

            prefs.edit {
                putStringSet("seen", fresh.map { "${it.key}|${it.value}" }.toSet())
            }
            duplicate
        }
    }
}
