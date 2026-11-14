package com.example.fawrikapl.core.database

import android.content.Context
import com.example.fawrikapl.core.model.BootstrapResponse
import com.example.fawrikapl.core.model.GameweekDto
import com.example.fawrikapl.core.model.PlayerDto
import com.example.fawrikapl.core.model.TeamDto
import com.example.fawrikapl.core.network.RetrofitClient
import com.google.gson.Gson
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

class FplRepository(context: Context) {

    private val gson = Gson()
    private val cacheFile = File(context.filesDir, "fpl_bootstrap_cache.json")

    fun isBootstrapCacheFresh(maxAgeMinutes: Int = 10): Boolean {
        if (!cacheFile.exists()) return false
        val ageMillis = System.currentTimeMillis() - cacheFile.lastModified()
        return ageMillis < maxAgeMinutes * 60 * 1000L
    }
    suspend fun getCachedBootstrap(): Triple<List<PlayerDto>, Map<Int, TeamDto>, GameweekDto?>? =
        withContext(Dispatchers.IO) { // <-- ضروري جداً لتجنب اللاج
            try {
                if (!cacheFile.exists()) return@withContext null

                val jsonString = cacheFile.readText()
                val response = gson.fromJson(jsonString, BootstrapResponse::class.java)

                if (response == null || response.elements.isEmpty() || response.teams.isEmpty()) {
                    return@withContext null
                }

                val teamsMap = response.teams.associateBy { it.id }
                val currentGw = response.events.find { it.isCurrent }
                    ?: response.events.find { it.isPrevious }
                    ?: response.events.firstOrNull()
                val sortedPlayers = response.elements.sortedByDescending { it.totalPoints }

                Triple(sortedPlayers, teamsMap, currentGw)
            } catch (e: Exception) {
                e.printStackTrace()
                null
            }
        }

    suspend fun refreshBootstrapFromNetwork(): Triple<List<PlayerDto>, Map<Int, TeamDto>, GameweekDto?> =
        withContext(Dispatchers.IO) { // <-- الخيط الخلفي للشبكة والكتابة
            val response = RetrofitClient.api.getBootstrap()

            try {
                val jsonString = gson.toJson(response)
                cacheFile.writeText(jsonString)
            } catch (e: Exception) {
                e.printStackTrace()
            }

            val teamsMap = response.teams.associateBy { it.id }
            val currentGw = response.events.find { it.isCurrent }
                ?: response.events.find { it.isPrevious }
                ?: response.events.firstOrNull()
            val sortedPlayers = response.elements.sortedByDescending { it.totalPoints }

            Triple(sortedPlayers, teamsMap, currentGw)
        }
}