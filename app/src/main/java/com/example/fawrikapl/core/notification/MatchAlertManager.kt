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
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.example.fawrikapl.MainActivity
import com.example.fawrikapl.R
import com.example.fawrikapl.core.model.FixtureDto
import com.example.fawrikapl.core.model.PlayerDto
import com.example.fawrikapl.core.model.TeamDto
import java.util.concurrent.TimeUnit

object MatchAlertManager {

    private const val PREFS_NAME = "fawrika_match_alerts_prefs"
    private const val KEY_SUBSCRIBED_IDS = "subscribed_fixture_ids"
    private const val KEY_EMITTED_EVENTS = "emitted_event_tokens"
    private const val CHANNEL_ID = "match_live_events_channel"
    private const val WORK_NAME = "fawrika_match_alert_worker"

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

    fun toggleSubscription(
        context: Context,
        fixture: FixtureDto,
        homeTeam: TeamDto?,
        awayTeam: TeamDto?,
        playersById: Map<Int, PlayerDto>
    ): Boolean {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val current = getSubscribedFixtureIds(context).toMutableSet()
        val nowSubscribed: Boolean

        if (fixture.id in current) {
            current.remove(fixture.id)
            nowSubscribed = false
        } else {
            current.add(fixture.id)
            nowSubscribed = true
            // تسجيل الأحداث الحالية للمباراة كمقروءة حتى لا يرسل إشعارات قديمة بأثر رجعي
            seedCurrentEventsAsSeen(context, fixture)
        }

        prefs.edit()
            .putStringSet(KEY_SUBSCRIBED_IDS, current.map { it.toString() }.toSet())
            .apply()

        if (current.isNotEmpty()) {
            scheduleBackgroundWorker(context)
        } else {
            WorkManager.getInstance(context).cancelUniqueWork(WORK_NAME)
        }

        return nowSubscribed
    }

    private fun seedCurrentEventsAsSeen(context: Context, fixture: FixtureDto) {
        val tokens = extractEventTokens(fixture, null, null, emptyMap()).keys
        markTokensEmitted(context, tokens)
    }

    fun evaluateAndNotify(
        context: Context,
        fixtures: List<FixtureDto>,
        teamsMap: Map<Int, TeamDto>,
        playersById: Map<Int, PlayerDto>,
        espnStatuses: Map<Int, String> = emptyMap()
    ) {
        val subscribedIds = getSubscribedFixtureIds(context)
        if (subscribedIds.isEmpty()) return

        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val emitted = prefs.getStringSet(KEY_EMITTED_EVENTS, emptySet()).orEmpty().toMutableSet()
        val newlyEmitted = mutableListOf<String>()

        for (fix in fixtures) {
            if (fix.id !in subscribedIds) continue
            val home = teamsMap[fix.teamH]
            val away = teamsMap[fix.teamA]
            val eventsMap = extractEventTokens(
                fixture = fix,
                home = home,
                away = away,
                playersById = playersById,
                espnStatus = espnStatuses[fix.id]
            )

            for ((token, payload) in eventsMap) {
                if (token !in emitted) {
                    sendMatchNotification(
                        context = context,
                        notificationId = token.hashCode(),
                        title = payload.first,
                        body = payload.second
                    )
                    emitted.add(token)
                    newlyEmitted.add(token)
                }
            }
        }

        if (newlyEmitted.isNotEmpty()) {
            // الاحتفاظ بآخر 300 حدث لمنع تضخم التخزين
            val trimmed = emitted.toList().takeLast(300).toSet()
            prefs.edit().putStringSet(KEY_EMITTED_EVENTS, trimmed).apply()
        }
    }

    private fun markTokensEmitted(context: Context, tokens: Set<String>) {
        if (tokens.isEmpty()) return
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val emitted = prefs.getStringSet(KEY_EMITTED_EVENTS, emptySet()).orEmpty().toMutableSet()
        emitted.addAll(tokens)
        prefs.edit().putStringSet(KEY_EMITTED_EVENTS, emitted.toList().takeLast(300).toSet()).apply()
    }

    private fun extractEventTokens(
        fixture: FixtureDto,
        home: TeamDto?,
        away: TeamDto?,
        playersById: Map<Int, PlayerDto>,
        espnStatus: String? = null
    ): Map<String, Pair<String, String>> {
        val map = LinkedHashMap<String, Pair<String, String>>()
        val hName = home?.shortName ?: "HOME"
        val aName = away?.shortName ?: "AWAY"
        val scoreLine = "$hName ${fixture.teamHScore ?: 0} - ${fixture.teamAScore ?: 0} $aName"
        val isFinished = fixture.finished || fixture.finishedProvisional || espnStatus == "STATUS_FULL_TIME"

        // 1. بداية المباراة (من ESPN أو FPL)
        if (fixture.started == true || espnStatus == "STATUS_FIRST_HALF") {
            map["fix_${fixture.id}_kickoff"] =
                "⚽ Kick-off: $hName vs $aName" to "The match has just started!"
        }

        // 2. نهاية الشوط الأول (بناءً على حالة ESPN الدقيقة STATUS_HALFTIME)
        if (espnStatus == "STATUS_HALFTIME") {
            map["fix_${fixture.id}_halftime"] =
                "⏸️ Half-Time: $scoreLine" to "End of the first half."
        }

        // 3. بداية الشوط الثاني (بناءً على حالة ESPN الدقيقة STATUS_SECOND_HALF)
        if (espnStatus == "STATUS_SECOND_HALF") {
            map["fix_${fixture.id}_second_half"] =
                "▶️ 2nd Half Started: $scoreLine" to "Second half is now underway!"
        }

        val trackedIdentifiers = mapOf(
            "goals_scored" to "⚽ GOAL!",
            "assists" to "👟 Assist",
            "penalties_saved" to "🧤 Penalty Saved!",
            "penalties_missed" to "❌ Penalty Missed",
            "own_goals" to "🥅 Own Goal",
            "red_cards" to "🟥 Red Card!"
        )

        for (stat in fixture.stats.orEmpty()) {
            val label = trackedIdentifiers[stat.identifier] ?: continue
            val allEntries = stat.home.orEmpty().map { it to hName } +
                    stat.away.orEmpty().map { it to aName }

            for ((entry, teamShort) in allEntries) {
                for (count in 1..entry.value) {
                    val token = "fix_${fixture.id}_${stat.identifier}_${entry.element}_$count"
                    val playerName = playersById[entry.element]?.name ?: "Player #${entry.element}"
                    val title = "$label $playerName ($teamShort)"
                    val body = "$scoreLine • ${fixture.minutes}'"
                    map[token] = title to body
                }
            }
        }

        // 4. نهاية المباراة
        if (isFinished) {
            map["fix_${fixture.id}_fulltime"] =
                "🏁 Full Time: $scoreLine" to "Tap to check final BPS & Bonus points."
        }

        return map
    }

    private fun sendMatchNotification(
        context: Context,
        notificationId: Int,
        title: String,
        body: String
    ) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return
        }

        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Live Match Alerts",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Goals, assists, red cards and kick-off alerts for followed matches"
            }
            manager.createNotificationChannel(channel)
        }

        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            notificationId,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(body)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        NotificationManagerCompat.from(context).notify(notificationId, notification)
    }

    fun scheduleBackgroundWorker(context: Context) {
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()

        val request = PeriodicWorkRequestBuilder<MatchAlertWorker>(15, TimeUnit.MINUTES)
            .setConstraints(constraints)
            .build()

        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            WORK_NAME,
            ExistingPeriodicWorkPolicy.KEEP,
            request
        )
    }
}