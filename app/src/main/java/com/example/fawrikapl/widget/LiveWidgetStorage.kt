package com.example.fawrikapl.widget

import android.content.Context
import com.example.fawrikapl.core.model.PickDto
import com.example.fawrikapl.features.home.live.LiveTeamInsights
import org.json.JSONArray
import org.json.JSONObject

data class WidgetContributor(
    val displayName: String,
    val totalPoints: Int
)

data class LiveWidgetSnapshot(
    val managerId: Int,
    val gwId: Int,
    val liveGwPoints: Int,
    val liveOverallRank: Int,
    val rankDelta: Int,
    val safetyScore: Int,
    val playersLeftCount: Int,
    val isCaptainLeft: Boolean,
    val hasAnyLiveMatch: Boolean,
    val topContributors: List<WidgetContributor>
)

object LiveWidgetStorage {
    private const val PREFS_NAME = "fawrikapl_live_widget_prefs"
    private const val KEY_SNAPSHOT_JSON = "snapshot_json"
    private const val KEY_MANAGER_ID = "manager_id"

    fun saveFromApp(
        context: Context,
        managerId: Int,
        gwId: Int,
        insights: LiveTeamInsights,
        picks: List<PickDto>,
        playerNamesById: Map<Int, String>
    ) {
        val contributors = picks.mapNotNull { pick ->
            val info = insights.playerInsights[pick.playerId] ?: return@mapNotNull null
            val isStarter = pick.pitchPosition <= 11
            val isActive = if (isStarter) !info.isAutoSubbedOut else info.isAutoSubbedIn
            if (!isActive && pick.multiplier == 0) return@mapNotNull null

            val mult = when {
                pick.isCaptain && pick.multiplier >= 3 -> 3
                pick.isCaptain -> 2
                else -> 1
            }
            val baseName = playerNamesById[pick.playerId] ?: "#${pick.playerId}"
            val label = when {
                pick.isCaptain && mult == 3 -> "$baseName (TC)"
                pick.isCaptain -> "$baseName (C)"
                else -> baseName
            }
            WidgetContributor(
                displayName = label,
                totalPoints = info.totalLivePoints * mult
            )
        }
            .sortedByDescending { it.totalPoints }
            .take(3)

        val snapshot = LiveWidgetSnapshot(
            managerId = managerId,
            gwId = gwId,
            liveGwPoints = insights.liveGwPoints,
            liveOverallRank = insights.liveOverallRank,
            rankDelta = insights.rankDelta,
            safetyScore = insights.safetyScore,
            playersLeftCount = insights.playersLeftCount,
            isCaptainLeft = insights.isCaptainLeft,
            hasAnyLiveMatch = insights.hasAnyLiveMatch,
            topContributors = contributors
        )

        saveSnapshot(context, snapshot)
        LivePointsWidgetProvider.updateAllWidgets(context)
    }

    fun saveSnapshot(context: Context, snapshot: LiveWidgetSnapshot) {
        val json = JSONObject().apply {
            put("managerId", snapshot.managerId)
            put("gwId", snapshot.gwId)
            put("liveGwPoints", snapshot.liveGwPoints)
            put("liveOverallRank", snapshot.liveOverallRank)
            put("rankDelta", snapshot.rankDelta)
            put("safetyScore", snapshot.safetyScore)
            put("playersLeftCount", snapshot.playersLeftCount)
            put("isCaptainLeft", snapshot.isCaptainLeft)
            put("hasAnyLiveMatch", snapshot.hasAnyLiveMatch)
            val arr = JSONArray()
            snapshot.topContributors.forEach { c ->
                arr.put(JSONObject().apply {
                    put("name", c.displayName)
                    put("pts", c.totalPoints)
                })
            }
            put("contributors", arr)
        }

        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putInt(KEY_MANAGER_ID, snapshot.managerId)
            .putString(KEY_SNAPSHOT_JSON, json.toString())
            .apply()
    }

    fun getSavedManagerId(context: Context): Int {
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getInt(KEY_MANAGER_ID, -1)
    }

    fun loadSnapshot(context: Context): LiveWidgetSnapshot? {
        val raw = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_SNAPSHOT_JSON, null) ?: return null
        return try {
            val obj = JSONObject(raw)
            val arr = obj.optJSONArray("contributors") ?: JSONArray()
            val list = mutableListOf<WidgetContributor>()
            for (i in 0 until arr.length()) {
                val item = arr.optJSONObject(i) ?: continue
                list.add(
                    WidgetContributor(
                        displayName = item.optString("name", "—"),
                        totalPoints = item.optInt("pts", 0)
                    )
                )
            }
            LiveWidgetSnapshot(
                managerId = obj.optInt("managerId", -1),
                gwId = obj.optInt("gwId", 1),
                liveGwPoints = obj.optInt("liveGwPoints", 0),
                liveOverallRank = obj.optInt("liveOverallRank", 0),
                rankDelta = obj.optInt("rankDelta", 0),
                safetyScore = obj.optInt("safetyScore", 0),
                playersLeftCount = obj.optInt("playersLeftCount", 0),
                isCaptainLeft = obj.optBoolean("isCaptainLeft", false),
                hasAnyLiveMatch = obj.optBoolean("hasAnyLiveMatch", false),
                topContributors = list
            )
        } catch (_: Exception) {
            null
        }
    }
}