package com.fawrika.app.core.data

import android.content.Context
import androidx.core.content.edit
import com.fawrika.app.core.model.LeagueStandingsResponse
import com.fawrika.app.core.model.StandingResultRawDto
import kotlinx.coroutines.delay
import retrofit2.HttpException
import com.fawrika.app.core.model.GameweekDto
import com.fawrika.app.core.model.LeagueStandingEntryDto
import com.fawrika.app.core.model.LiveElementStatsDto
import com.fawrika.app.core.model.PickDto
import com.fawrika.app.core.model.PlayerDto
import com.fawrika.app.core.model.TeamDto
import com.fawrika.app.core.model.resolveCurrent
import com.fawrika.app.core.network.RetrofitClient
import com.fawrika.app.core.network.safeApiCall
import com.google.gson.Gson
import com.google.gson.annotations.SerializedName
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.io.File
import kotlin.coroutines.cancellation.CancellationException

data class StandingsLoadResult(
    val entries: List<LeagueStandingEntryDto>,
    val isComplete: Boolean,
    val hasFailedPages: Boolean = false
)

private fun StandingResultRawDto.toEntryDto() = LeagueStandingEntryDto(
    id = id.toInt(),
    entryId = entry.toInt(),
    playerName = playerName.orEmpty(),
    teamName = teamName.orEmpty(),
    rank = rank,
    lastRank = lastRank,
    eventPoints = eventPoints,
    totalPoints = total
)

private suspend fun fetchStandingsPage(
    leagueId: Int,
    page: Int,
    phaseId: Int,
    attempts: Int = 3
): LeagueStandingsResponse? {
    repeat(attempts) { attempt ->
        try {
            return RetrofitClient.api.getLeagueStandings(leagueId, page, phaseId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: HttpException) {
            android.util.Log.w("Leagues", "page $page HTTP ${e.code()}", e)
            // أخطاء العميل (زي 404) مفيش فايدة من إعادتها، ما عدا 429 (ضغط على السيرفر)
            if (e.code() in 400..499 && e.code() != 429) return null
        } catch (e: Exception) {
            android.util.Log.w("Leagues", "page $page attempt ${attempt + 1} failed", e)
        }
        if (attempt < attempts - 1) delay(500L * (attempt + 1))
    }
    return null
}

suspend fun fetchLeagueStandingsByPhase(
    leagueId: Int,
    phaseId: Int,
    maxPages: Int = 300,
    batchSize: Int = 5,
    onBatchLoaded: (suspend (List<LeagueStandingEntryDto>) -> Unit)? = null
): StandingsLoadResult = coroutineScope {
    val list = ArrayList<LeagueStandingEntryDto>()

    // 1. تحميل الصفحة الأولى فوراً لعرض البيانات بدون انتظار باقي الصفحات
    val firstResponse = fetchStandingsPage(leagueId, page = 1, phaseId = phaseId)
        ?: return@coroutineScope StandingsLoadResult(
            entries = emptyList(),
            isComplete = false,
            hasFailedPages = true
        )

    val firstResults = firstResponse.standings?.results ?: firstResponse.newEntries?.results
    ?: return@coroutineScope StandingsLoadResult(
        entries = emptyList(),
        isComplete = false,
        hasFailedPages = true
    )

    firstResults.mapTo(list) { it.toEntryDto() }
    var hasNext = firstResponse.standings?.hasNext ?: false
    var failed = false

    onBatchLoaded?.invoke(list.toList())

    // 2. تحميل باقي الصفحات بالتوازي (5 صفحات في كل دفعة)
    var nextPage = 2
    while (hasNext && nextPage <= maxPages) {
        val endPage = minOf(nextPage + batchSize - 1, maxPages)
        val batchResponses = (nextPage..endPage).map { p ->
            async { p to fetchStandingsPage(leagueId, page = p, phaseId = phaseId) }
        }.awaitAll()

        for ((_, response) in batchResponses) {
            if (!hasNext) break

            if (response == null) {
                failed = true
                hasNext = false
                break
            }

            val results = response.standings?.results ?: response.newEntries?.results
            if (results == null) {
                failed = true
                hasNext = false
                break
            }

            if (results.isEmpty()) {
                hasNext = false
                break
            }

            results.mapTo(list) { it.toEntryDto() }
            hasNext = response.standings?.hasNext ?: false
        }

        if (list.isNotEmpty()) {
            onBatchLoaded?.invoke(list.toList())
        }
        nextPage = endPage + 1
    }

    StandingsLoadResult(
        entries = list,
        isComplete = !failed && !hasNext,
        hasFailedPages = failed
    )
}


private data class SlimBootstrapCache(
    @SerializedName("players") val players: List<PlayerDto>,
    @SerializedName("teams") val teams: List<TeamDto>,
    @SerializedName("currentGw") val currentGw: GameweekDto?
)

interface BootstrapRepository {
    fun isBootstrapCacheFresh(maxAgeMinutes: Int = 10): Boolean
    suspend fun getCachedBootstrap(): Triple<List<PlayerDto>, Map<Int, TeamDto>, GameweekDto?>?
    suspend fun refreshBootstrapFromNetwork(): Triple<List<PlayerDto>, Map<Int, TeamDto>, GameweekDto?>
    suspend fun overlayLiveStats(players: List<PlayerDto>, gwId: Int): List<PlayerDto>?
}

class FplRepository(private val context: Context) : BootstrapRepository {

    private val gson = Gson()
    private val cacheFile = File(context.filesDir, "fpl_slim_bootstrap_cache.json")

    companion object {
        private val refreshMutex = Mutex()
        @Volatile
        private var inMemoryCache: Triple<List<PlayerDto>, Map<Int, TeamDto>, GameweekDto?>? = null
    }

    override fun isBootstrapCacheFresh(maxAgeMinutes: Int): Boolean {
        if (!cacheFile.exists()) return false
        val hasSetPieceData = inMemoryCache?.first?.any {
            it.penaltiesOrder != null ||
                it.directFreekicksOrder != null ||
                it.cornersAndIndirectFreekicksOrder != null
        } ?: true
        if (!hasSetPieceData) return false
        val ageMillis = System.currentTimeMillis() - cacheFile.lastModified()
        return ageMillis >= 0L && ageMillis < maxAgeMinutes * 60 * 1000L
    }

    override suspend fun getCachedBootstrap(): Triple<List<PlayerDto>, Map<Int, TeamDto>, GameweekDto?>? {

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

    override suspend fun refreshBootstrapFromNetwork(): Triple<List<PlayerDto>, Map<Int, TeamDto>, GameweekDto?> =
        refreshMutex.withLock {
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

        }

    /**
     * تحديث خفيف أثناء المباريات: بيجيب بس نقاط/دقائق اللايف (من غير تحميل bootstrap كامل)
     * ويرجّع قائمة اللاعبين محدّثة، أو null لو الطلب فشل.
     */
    override suspend fun overlayLiveStats(players: List<PlayerDto>, gwId: Int): List<PlayerDto>? =
        withContext(Dispatchers.IO) {
            val live = fetchLiveStats(gwId) ?: return@withContext null
            val updated = applyLive(players, live)
            synchronized(FplRepository::class.java) {
                inMemoryCache = inMemoryCache?.let {
                    if (it.first === players && it.third?.id == gwId) Triple(updated, it.second, it.third)
                    else it
                }
            }
            updated
        }

    private suspend fun fetchLiveStats(gwId: Int): Map<Int, LiveElementStatsDto?>? =
        safeApiCall("eventLive gw$gwId") {
            RetrofitClient.api.getEventLive(gwId).elements
                ?.associate { it.id to it.stats }
                ?: emptyMap()
        }

    // Preserve season totals; live values belong to the gameweek fields.
    private fun applyLive(
        players: List<PlayerDto>,
        live: Map<Int, LiveElementStatsDto?>
    ): List<PlayerDto> = players.map { player ->
        live[player.id]?.let {
            player.copy(
                gwMinutes = it.minutes,
                gwPoints = it.totalPoints,
                gwBonus = it.bonus,
                gwMinutesKnown = true
            )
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