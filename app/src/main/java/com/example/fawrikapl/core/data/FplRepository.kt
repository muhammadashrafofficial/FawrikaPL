package com.example.fawrikapl.core.data

import android.content.Context
import com.example.fawrikapl.core.model.GameweekDto
import com.example.fawrikapl.core.model.PickDto
import com.example.fawrikapl.core.model.PlayerDto
import com.example.fawrikapl.core.model.TeamDto
import com.example.fawrikapl.core.network.RetrofitClient
import com.example.fawrikapl.core.notification.evaluateAndSendNotifications
import com.google.gson.Gson
import com.google.gson.annotations.SerializedName
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import androidx.core.content.edit

private data class SlimBootstrapCache(
    @SerializedName("players") val players: List<PlayerDto>,
    @SerializedName("teams") val teams: List<TeamDto>,
    @SerializedName("currentGw") val currentGw: GameweekDto?
)

class FplRepository(private val context: Context) {

    private val gson = Gson()
    private val cacheFile = File(context.filesDir, "fpl_slim_bootstrap_cache.json")

    companion object {
        @Volatile
        private var inMemoryCache: Triple<List<PlayerDto>, Map<Int, TeamDto>, GameweekDto?>? = null
    }

    fun isBootstrapCacheFresh(maxAgeMinutes: Int = 10): Boolean {
        if (!cacheFile.exists()) return false
        val ageMillis = System.currentTimeMillis() - cacheFile.lastModified()
        return ageMillis < maxAgeMinutes * 60 * 1000L
    }

    suspend fun getCachedBootstrap(): Triple<List<PlayerDto>, Map<Int, TeamDto>, GameweekDto?>? {

        inMemoryCache?.let { return it }

        return withContext(Dispatchers.IO) {
            try {
                if (!cacheFile.exists()) return@withContext null

                val slim = cacheFile.bufferedReader().use { reader ->
                    gson.fromJson(reader, SlimBootstrapCache::class.java)
                }

                if (slim == null || slim.players.isEmpty() || slim.teams.isEmpty()) {
                    return@withContext null
                }

                val teamsMap = slim.teams.associateBy { it.id }
                val result = Triple(slim.players, teamsMap, slim.currentGw)
                inMemoryCache = result
                result
            } catch (e: Exception) {
                e.printStackTrace()
                null
            }
        }
    }

    suspend fun refreshBootstrapFromNetwork(
        runNotificationCheck: Boolean = true
    ): Triple<List<PlayerDto>, Map<Int, TeamDto>, GameweekDto?> =
        withContext(Dispatchers.IO) {
            val response = RetrofitClient.api.getBootstrap()

            val teamsMap = response.teams.associateBy { it.id }
            val currentGw = response.events.find { it.isCurrent }
                ?: response.events.find { it.isPrevious }
                ?: response.events.firstOrNull()

            val upcomingDeadlineGw = response.events.firstOrNull { it.isNext }
                ?: response.events.firstOrNull { !it.finished && it.deadlineTime.isNotBlank() }

            if (upcomingDeadlineGw != null) {
                context.getSharedPreferences("fpl_prefs", Context.MODE_PRIVATE)
                    .edit {
                        putInt("next_deadline_gw_id", upcomingDeadlineGw.id)
                            .putString("next_deadline_iso", upcomingDeadlineGw.deadlineTime)
                    }
            }

            val sortedPlayers = response.elements.sortedByDescending { it.totalPoints }

            try {
                val slim = SlimBootstrapCache(
                    players = sortedPlayers,
                    teams = response.teams,
                    currentGw = currentGw
                )
                // كتابة آمنة: ملف مؤقت ثم rename حتى لا يقرأ التطبيق ملفاً نصف مكتوب
                val tmpFile = File(cacheFile.parentFile, cacheFile.name + ".tmp")
                tmpFile.bufferedWriter().use { writer ->
                    gson.toJson(slim, writer)
                }
                if (!tmpFile.renameTo(cacheFile)) {
                    cacheFile.delete()
                    tmpFile.renameTo(cacheFile)
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }

            // بعد جلب freshPlayers بنجاح للواجهة:
            if (runNotificationCheck) {
                val prefs = context.getSharedPreferences("fpl_prefs", Context.MODE_PRIVATE)
                val allPricesEnabled = prefs.getBoolean("notify_all_prices_enabled", false)
                val watchedIds =
                    (prefs.getStringSet("watched_player_ids", emptySet()) ?: emptySet())
                        .mapNotNull { it.toIntOrNull() }.toSet()
                val favIds = (prefs.getStringSet("favorite_player_ids", emptySet()) ?: emptySet())
                    .mapNotNull { it.toIntOrNull() }.toSet()

                val myTeamAlertsEnabled = prefs.getBoolean("notify_my_team_enabled", false)
                val savedManagerId = prefs.getInt("saved_manager_id", -1).takeIf { it > 0 }
                val myTeamIds: Set<Int> =
                    if (myTeamAlertsEnabled && savedManagerId != null) {
                        val key = "cached_team_ids_${savedManagerId}_gw_${currentGw?.id ?: 1}"
                        (prefs.getStringSet(key, null) ?: emptySet())
                            .mapNotNull { it.toIntOrNull() }.toSet()
                    } else emptySet()

                // لو إشعارات الفريق مفعلة ومعرفناش لاعبين الفريق بعد، نسيب الـ snapshot للـ Worker
                // عشان ما نستهلكش تغييرات (أهداف/أسيست) من غير ما نبعت إشعار.
                val canEvaluate = !(myTeamAlertsEnabled && myTeamIds.isEmpty())
                if (canEvaluate) {
                    evaluateAndSendNotifications(
                        context = context,
                        freshPlayers = sortedPlayers,
                        myTeamIds = myTeamIds,
                        watchedIds = watchedIds,
                        favoriteIds = favIds,
                        trackAllPlayersPrices = allPricesEnabled
                    )
                }
            }

            val result = Triple(sortedPlayers, teamsMap, currentGw)
            inMemoryCache = result
            result


        }
}

/** يخزّن IDs لاعبي الفريق لجولة معينة ليستخدمها الـ Worker والـ Repository في إشعارات الفريق. */
fun cacheMyTeamIds(context: Context, managerId: Int, gwId: Int, picks: List<PickDto>) {
    if (picks.isEmpty()) return
    context.getSharedPreferences("fpl_prefs", Context.MODE_PRIVATE)
        .edit()
        .putStringSet(
            "cached_team_ids_${managerId}_gw_$gwId",
            picks.map { it.playerId.toString() }.toSet()
        )
        .apply()
}
