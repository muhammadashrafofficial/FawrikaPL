package com.example.fawrikapl.core.data

import android.content.Context
import androidx.core.content.edit
import com.example.fawrikapl.core.model.GameweekDto
import com.example.fawrikapl.core.model.PickDto
import com.example.fawrikapl.core.model.PlayerDto
import com.example.fawrikapl.core.model.TeamDto
import com.example.fawrikapl.core.model.resolveCurrent
import com.example.fawrikapl.core.network.RetrofitClient
import com.google.gson.Gson
import com.google.gson.annotations.SerializedName
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.coroutines.cancellation.CancellationException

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
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                android.util.Log.e("FplRepository", "cache read failed", e)
                null
            }
        }
    }

    suspend fun refreshBootstrapFromNetwork(): Triple<List<PlayerDto>, Map<Int, TeamDto>, GameweekDto?> =
        withContext(Dispatchers.IO) {
            val response = RetrofitClient.api.getBootstrap()

            val teamsMap = response.teams.associateBy { it.id }
            val currentGw = response.events.resolveCurrent()

            val upcomingDeadlineGw = response.events.firstOrNull { it.isNext }
                ?: response.events.firstOrNull { !it.finished && it.deadlineTime.isNotBlank() }

            if (upcomingDeadlineGw != null) {
                context.getSharedPreferences("fpl_prefs", Context.MODE_PRIVATE)
                    .edit {
                        putInt("next_deadline_gw_id", upcomingDeadlineGw.id)
                            .putString("next_deadline_iso", upcomingDeadlineGw.deadlineTime)
                    }
            }

            // جلب الدقائق والنقاط الحية للجولة الحالية
            val liveStatsMap = if (currentGw != null && currentGw.id > 0) {
                try {
                    RetrofitClient.api.getEventLive(currentGw.id)
                        .elements
                        ?.associate { it.id to it.stats }
                        ?: emptyMap()
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Exception) {
                    emptyMap()
                }
            } else {
                emptyMap()
            }

            val sortedPlayers = response.elements
                .map { player ->
                    val live = liveStatsMap[player.id]
                    if (live != null) {
                        player.copy(
                            gwMinutes = live.minutes,
                            gwPoints = live.totalPoints,
                            bonus = live.bonus
                        )
                    } else {
                        player
                    }
                }
                .sortedByDescending { it.totalPoints }

            try {
                val slim = SlimBootstrapCache(
                    players = sortedPlayers,
                    teams = response.teams,
                    currentGw = currentGw
                )
                val tmpFile = File(cacheFile.parentFile, cacheFile.name + ".tmp")
                tmpFile.bufferedWriter().use { writer ->
                    gson.toJson(slim, writer)
                }
                if (!tmpFile.renameTo(cacheFile)) {
                    cacheFile.delete()
                    tmpFile.renameTo(cacheFile)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                android.util.Log.e("FplRepository", "cache write failed", e)
            }

            val result = Triple(sortedPlayers, teamsMap, currentGw)
            inMemoryCache = result
            result
        }}

fun cacheMyTeamIds(context: Context, managerId: Int, gwId: Int, picks: List<PickDto>) {
    if (picks.isEmpty()) return
    context.getSharedPreferences("fpl_prefs", Context.MODE_PRIVATE)
        .edit {
            putStringSet(
                "cached_team_ids_${managerId}_gw_$gwId",
                picks.map { it.playerId.toString() }.toSet()
            )
        }
}
