package com.example.fawrikapl.core.database

import android.content.Context
import com.example.fawrikapl.core.model.GameweekDto
import com.example.fawrikapl.core.model.PlayerDto
import com.example.fawrikapl.core.model.TeamDto
import com.example.fawrikapl.core.network.RetrofitClient
import com.google.gson.Gson
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

private data class SlimBootstrapCache(
    val players: List<PlayerDto>,
    val teams: List<TeamDto>,
    val currentGw: GameweekDto?
)

class FplRepository(context: Context) {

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
        // 1. العودة الفورية من الرامات (0ms) إذا كان التطبيق لا يزال في الذاكرة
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

    suspend fun refreshBootstrapFromNetwork(): Triple<List<PlayerDto>, Map<Int, TeamDto>, GameweekDto?> =
        withContext(Dispatchers.IO) {
            val response = RetrofitClient.api.getBootstrap()

            val teamsMap = response.teams.associateBy { it.id }
            val currentGw = response.events.find { it.isCurrent }
                ?: response.events.find { it.isPrevious }
                ?: response.events.firstOrNull()
            // ترتيب اللاعبين مرة واحدة فقط قبل الحفظ
            val sortedPlayers = response.elements.sortedByDescending { it.totalPoints }

            try {
                val slim = SlimBootstrapCache(
                    players = sortedPlayers,
                    teams = response.teams,
                    currentGw = currentGw
                )
                cacheFile.bufferedWriter().use { writer ->
                    gson.toJson(slim, writer)
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }

            val result = Triple(sortedPlayers, teamsMap, currentGw)
            inMemoryCache = result
            result
        }
}