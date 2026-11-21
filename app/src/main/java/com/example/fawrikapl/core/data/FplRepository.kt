package com.example.fawrikapl.core.data

import android.content.Context
import androidx.core.content.edit
import com.example.fawrikapl.core.model.GameweekDto
import com.example.fawrikapl.core.model.LiveElementStatsDto
import com.example.fawrikapl.core.model.PickDto
import com.example.fawrikapl.core.model.PlayerDto
import com.example.fawrikapl.core.model.TeamDto
import com.example.fawrikapl.core.model.resolveCurrent
import com.example.fawrikapl.core.network.RetrofitClient
import com.example.fawrikapl.core.network.safeApiCall
import com.google.gson.Gson
import com.google.gson.annotations.SerializedName
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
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
            // الجولة الحالية مش معروفة إلا بعد bootstrap، فبنخمّنها من آخر كاش
            // ونبدأ طلب اللايف بالتوازي. لو التخمين طلع غلط بنلغيه ونطلب الصح.
            val guessedGwId = inMemoryCache?.third?.id?.takeIf { it > 0 }

            coroutineScope {
                val bootstrapDeferred = async { RetrofitClient.api.getBootstrap() }
                val guessedLiveDeferred = guessedGwId?.let { id -> async { fetchLiveStats(id) } }

                val response = bootstrapDeferred.await()

                val teamsMap = response.teams.associateBy { it.id }
                val currentGw = response.events.resolveCurrent()
                val currentGwId = currentGw?.id?.takeIf { it > 0 }

                val upcomingDeadlineGw = response.events.firstOrNull { it.isNext }
                    ?: response.events.firstOrNull { !it.finished && it.deadlineTime.isNotBlank() }

                if (upcomingDeadlineGw != null) {
                    context.getSharedPreferences("fpl_prefs", Context.MODE_PRIVATE)
                        .edit {
                            putInt("next_deadline_gw_id", upcomingDeadlineGw.id)
                                .putString("next_deadline_iso", upcomingDeadlineGw.deadlineTime)
                        }
                }

                // الدقائق والنقاط الحية للجولة الحالية
                val liveStats: Map<Int, LiveElementStatsDto?> = when {
                    currentGwId == null -> {
                        guessedLiveDeferred?.cancel()
                        emptyMap()
                    }

                    currentGwId == guessedGwId && guessedLiveDeferred != null ->
                        guessedLiveDeferred.await() ?: emptyMap()

                    else -> {
                        guessedLiveDeferred?.cancel()
                        fetchLiveStats(currentGwId) ?: emptyMap()
                    }
                }

                val sortedPlayers = applyLive(response.elements, liveStats)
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
            }
        }

    /**
     * تحديث خفيف أثناء المباريات: بيجيب بس نقاط/دقائق اللايف (من غير تحميل bootstrap كامل)
     * ويرجّع قائمة اللاعبين محدّثة، أو null لو الطلب فشل.
     */
    suspend fun overlayLiveStats(players: List<PlayerDto>, gwId: Int): List<PlayerDto>? =
        withContext(Dispatchers.IO) {
            val live = fetchLiveStats(gwId) ?: return@withContext null
            val updated = applyLive(players, live)
            inMemoryCache = inMemoryCache?.let { Triple(updated, it.second, it.third) }
            updated
        }

    private suspend fun fetchLiveStats(gwId: Int): Map<Int, LiveElementStatsDto?>? =
        safeApiCall("eventLive gw$gwId") {
            RetrofitClient.api.getEventLive(gwId).elements
                ?.associate { it.id to it.stats }
                ?: emptyMap()
        }

    // ملحوظة: bonus هنا بيتحوّل لبونص الجولة (live.bonus) زي ما كان.
    // نظام الإشعارات (مقارنة oldBonus) معتمد على كده، فمتغيّرش ده من غير ما تعدّل الإشعارات.
    private fun applyLive(
        players: List<PlayerDto>,
        live: Map<Int, LiveElementStatsDto?>
    ): List<PlayerDto> = players.map { player ->
        live[player.id]?.let {
            player.copy(gwMinutes = it.minutes, gwPoints = it.totalPoints, bonus = it.bonus)
        } ?: player
    }
}

private const val TEAM_IDS_KEY_PREFIX = "cached_team_ids_"

fun cacheMyTeamIds(context: Context, managerId: Int, gwId: Int, picks: List<PickDto>) {
    if (picks.isEmpty()) return
    val prefs = context.getSharedPreferences("fpl_prefs", Context.MODE_PRIVATE)
    val currentKey = "${TEAM_IDS_KEY_PREFIX}${managerId}_gw_$gwId"
    prefs.edit {
        // المفاتيح القديمة (جولات/مديرين سابقين) مبتتقراش، فبنمسحها بدل ما تتراكم كل جولة
        prefs.all.keys
            .filter { it.startsWith(TEAM_IDS_KEY_PREFIX) && it != currentKey }
            .forEach { remove(it) }
        putStringSet(currentKey, picks.map { it.playerId.toString() }.toSet())
    }
}