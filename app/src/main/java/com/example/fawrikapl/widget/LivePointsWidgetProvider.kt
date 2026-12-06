package com.example.fawrikapl.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.widget.RemoteViews
import com.example.fawrikapl.MainActivity
import com.example.fawrikapl.R
import com.example.fawrikapl.features.home.live.LivePointsEngine
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale
import kotlin.math.abs

class LivePointsWidgetProvider : AppWidgetProvider() {

    companion object {
        const val ACTION_REFRESH_WIDGET = "com.example.fawrikapl.widget.ACTION_REFRESH_WIDGET"

        fun updateAllWidgets(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(
                ComponentName(context, LivePointsWidgetProvider::class.java)
            )
            if (ids.isNotEmpty()) {
                val snapshot = LiveWidgetStorage.loadSnapshot(context)
                ids.forEach { appWidgetId ->
                    renderWidget(context, manager, appWidgetId, snapshot)
                }
            }
        }

        private fun renderWidget(
            context: Context,
            appWidgetManager: AppWidgetManager,
            appWidgetId: Int,
            snapshot: LiveWidgetSnapshot?
        ) {
            val views = RemoteViews(context.packageName, R.layout.widget_live_points)

            // فتح التطبيق عند الضغط على الكارت
            val openAppIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val openAppPending = PendingIntent.getActivity(
                context,
                0,
                openAppIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_root, openAppPending)

            // زر التحديث الفوري في الزاوية اليمنى
            val refreshIntent = Intent(context, LivePointsWidgetProvider::class.java).apply {
                action = ACTION_REFRESH_WIDGET
            }
            val refreshPending = PendingIntent.getBroadcast(
                context,
                1,
                refreshIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.btn_refresh_widget, refreshPending)

            if (snapshot != null) {
                val statusTag = if (snapshot.hasAnyLiveMatch) "GW${snapshot.gwId} LIVE" else "GW${snapshot.gwId}"
                views.setTextViewText(R.id.tv_gw_badge, statusTag)
                views.setTextViewText(R.id.tv_live_points, "${snapshot.liveGwPoints}")
                views.setTextViewText(
                    R.id.tv_live_rank,
                    String.format(Locale.US, "%,d", snapshot.liveOverallRank)
                )

                val isUp = snapshot.rankDelta >= 0
                val deltaFormatted = String.format(Locale.US, "%,d", abs(snapshot.rankDelta))
                views.setTextViewText(
                    R.id.tv_rank_delta,
                    if (snapshot.rankDelta == 0) "• 0" else "${if (isUp) "▲ +" else "▼ -"}$deltaFormatted"
                )
                views.setTextColor(
                    R.id.tv_rank_delta,
                    if (isUp) Color.parseColor("#00FF87") else Color.parseColor("#FF2882")
                )
                views.setInt(
                    R.id.tv_rank_delta,
                    "setBackgroundResource",
                    if (isUp) R.drawable.widget_pill_delta_up else R.drawable.widget_pill_delta_down
                )

                val margin = snapshot.liveGwPoints - snapshot.safetyScore
                val sign = if (margin >= 0) "+" else ""
                views.setTextViewText(
                    R.id.tv_safety_line,
                    "Safety: ${snapshot.safetyScore} ($sign$margin)"
                )
                views.setTextColor(
                    R.id.tv_safety_line,
                    if (margin >= 0) Color.parseColor("#04F5FF") else Color.parseColor("#FF2882")
                )

                val p1 = snapshot.topContributors.getOrNull(0)
                val p2 = snapshot.topContributors.getOrNull(1)
                val p3 = snapshot.topContributors.getOrNull(2)

                views.setTextViewText(R.id.tv_p1_name, p1?.displayName ?: "—")
                views.setTextViewText(R.id.tv_p1_pts, "${p1?.totalPoints ?: 0} pts")

                views.setTextViewText(R.id.tv_p2_name, p2?.displayName ?: "—")
                views.setTextViewText(R.id.tv_p2_pts, "${p2?.totalPoints ?: 0} pts")

                views.setTextViewText(R.id.tv_p3_name, p3?.displayName ?: "—")
                views.setTextViewText(R.id.tv_p3_pts, "${p3?.totalPoints ?: 0} pts")

                val leftStr = when {
                    snapshot.playersLeftCount == 0 -> "All players finished"
                    snapshot.isCaptainLeft -> "${snapshot.playersLeftCount} left + (C) to play"
                    else -> "${snapshot.playersLeftCount} players left to play"
                }
                views.setTextViewText(R.id.tv_players_left, leftStr)
            }

            appWidgetManager.updateAppWidget(appWidgetId, views)
        }
    }

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        updateAllWidgets(context)
        refreshInBackground(context)
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == ACTION_REFRESH_WIDGET) {
            refreshInBackground(context)
        }
    }

    private fun refreshInBackground(context: Context) {
        val managerId = LiveWidgetStorage.getSavedManagerId(context)
        if (managerId <= 0) return

        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val fresh = fetchLatestLiveSnapshot(managerId)
                if (fresh != null) {
                    LiveWidgetStorage.saveSnapshot(context, fresh)
                    updateAllWidgets(context)
                }
            } catch (_: Exception) {
            } finally {
                pendingResult.finish()
            }
        }
    }

    private suspend fun fetchLatestLiveSnapshot(managerId: Int): LiveWidgetSnapshot? {
        val bootstrapBody = httpGet("https://fantasy.premierleague.com/api/bootstrap-static/") ?: return null
        val bootstrap = JSONObject(bootstrapBody)

        val events = bootstrap.optJSONArray("events") ?: return null
        var currentGwId = 1
        var avgScore = 0
        for (i in 0 until events.length()) {
            val ev = events.optJSONObject(i) ?: continue
            if (ev.optBoolean("is_current", false)) {
                currentGwId = ev.optInt("id", 1)
                avgScore = ev.optInt("average_score", 0)
                break
            }
        }

        val elements = bootstrap.optJSONArray("elements") ?: return null
        val namesMap = mutableMapOf<Int, String>()
        val teamsMap = mutableMapOf<Int, Int>()
        for (i in 0 until elements.length()) {
            val el = elements.optJSONObject(i) ?: continue
            val id = el.optInt("id", -1)
            if (id > 0) {
                namesMap[id] = el.optString("web_name", "#$id")
                teamsMap[id] = el.optInt("team", 0)
            }
        }

        val preGw = LivePointsEngine.fetchPreGwContext(managerId, currentGwId)
        val liveBreakdown = LivePointsEngine.fetchEventLiveBreakdown(currentGwId)

        val picksBody = httpGet("https://fantasy.premierleague.com/api/entry/$managerId/event/$currentGwId/picks/")
            ?: return null
        val picksRoot = JSONObject(picksBody)
        val picksArr = picksRoot.optJSONArray("picks") ?: return null
        val activeChip = picksRoot.optString("active_chip", "")
        val isBenchBoost = activeChip.equals("bboost", ignoreCase = true)

        val fixturesBody = httpGet("https://fantasy.premierleague.com/api/fixtures/?event=$currentGwId")
        val teamFinished = mutableMapOf<Int, Boolean>()
        var hasAnyLive = false
        var startedCount = 0
        var totalFixtures = 10

        if (fixturesBody != null) {
            val fArr = org.json.JSONArray(fixturesBody)
            totalFixtures = fArr.length().coerceAtLeast(10)
            for (i in 0 until fArr.length()) {
                val f = fArr.optJSONObject(i) ?: continue
                val started = f.optBoolean("started", false)
                val finished = f.optBoolean("finished", false) || f.optBoolean("finished_provisional", false)
                if (started || finished) startedCount++
                if (started && !finished) hasAnyLive = true

                val th = f.optInt("team_h", 0)
                val ta = f.optInt("team_a", 0)
                teamFinished[th] = (teamFinished[th] ?: true) && finished
                teamFinished[ta] = (teamFinished[ta] ?: true) && finished
            }
        }

        var grossPts = 0
        var playersLeft = 0
        var isCapLeft = false
        val contributors = mutableListOf<WidgetContributor>()

        for (i in 0 until picksArr.length()) {
            val p = picksArr.optJSONObject(i) ?: continue
            val elId = p.optInt("element", -1)
            val mult = p.optInt("multiplier", 0)
            val isCap = p.optBoolean("is_captain", false)
            if (elId <= 0) continue

            val pts = liveBreakdown[elId]?.totalPoints ?: 0
            if (mult > 0 || isBenchBoost) {
                val effectiveMult = if (mult > 0) mult else 1
                grossPts += pts * effectiveMult
                val teamId = teamsMap[elId] ?: 0
                if (teamFinished[teamId] != true) {
                    playersLeft++
                    if (isCap) isCapLeft = true
                }
                val label = when {
                    isCap && effectiveMult >= 3 -> "${namesMap[elId]} (TC)"
                    isCap -> "${namesMap[elId]} (C)"
                    else -> namesMap[elId] ?: "#$elId"
                }
                contributors.add(WidgetContributor(label, pts * effectiveMult))
            }
        }

        val netPts = grossPts - preGw.transferHitsCost
        val peerTotals = preGw.sampledPeerPicks.map { peer ->
            if (peer.picks.isEmpty()) peer.fallbackEventTotal
            else peer.picks.sumOf { slot ->
                (liveBreakdown[slot.playerId]?.totalPoints ?: 0) * slot.multiplier
            } - peer.transferHitsCost
        }.sorted()

        val safety = if (peerTotals.size >= 5) {
            medianOf(peerTotals)
        } else {
            avgScore
        }

        val baselineRank = preGw.preGwOverallRank ?: 500_000
        val progress = (startedCount.toDouble() / totalFixtures.toDouble()).coerceIn(0.0, 1.0)
        val deltaPts = (netPts - safety).coerceIn(-45, 45)
        val liveRank = if (progress == 0.0 || safety == 0) baselineRank
        else LivePointsEngine.estimateLiveRank(
            baselineRank = baselineRank,
            scoreDelta = deltaPts,
            progressRatio = progress
        )

        return LiveWidgetSnapshot(
            managerId = managerId,
            gwId = currentGwId,
            liveGwPoints = netPts,
            liveOverallRank = liveRank,
            rankDelta = baselineRank - liveRank,
            safetyScore = safety,
            playersLeftCount = playersLeft,
            isCaptainLeft = isCapLeft,
            hasAnyLiveMatch = hasAnyLive,
            topContributors = contributors.sortedByDescending { it.totalPoints }.take(3)
        )
    }

    private fun httpGet(urlStr: String): String? {
        val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 8_000
            readTimeout = 8_000
            setRequestProperty("User-Agent", "Mozilla/5.0")
        }
        return try {
            if (conn.responseCode == HttpURLConnection.HTTP_OK) {
                conn.inputStream.bufferedReader().use { it.readText() }
            } else null
        } finally {
            conn.disconnect()
        }
    }

    /** نفس طريقة الشاشة: الوسيط، ومتوسط الرقمين في النص لو العدد زوجي. */
    private fun medianOf(sorted: List<Int>): Int {
        if (sorted.isEmpty()) return 0
        val mid = sorted.size / 2
        return if (sorted.size % 2 == 1) sorted[mid] else (sorted[mid - 1] + sorted[mid]) / 2
    }
}