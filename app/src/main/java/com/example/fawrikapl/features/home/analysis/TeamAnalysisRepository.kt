package com.example.fawrikapl.features.home.analysis

import com.google.gson.annotations.SerializedName
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.GET
import retrofit2.http.Path
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

data class AnalysisPlayer(
    val id: Int,
    @SerializedName("web_name") val name: String?,
    @SerializedName("team") val teamId: Int,
    @SerializedName("team_code") val teamCode: Int?,
    @SerializedName("element_type") val position: Int,
    @SerializedName("now_cost") val cost: Int?,
    @SerializedName("event_points") val currentPoints: Int?,
    val form: String?,
    val status: String?,
    val news: String?,
    @SerializedName("chance_of_playing_next_round") val nextChance: Int?,
    val minutes: Int?,
    val starts: Int?
)

data class AnalysisEventRaw(val id: Int, val finished: Boolean,
                            @SerializedName("is_current") val current: Boolean,
                            @SerializedName("deadline_time") val deadline: String?)
data class AnalysisTeam(val id: Int, @SerializedName("short_name") val shortName: String?)
data class AnalysisBootstrap(val elements: List<AnalysisPlayer>?, val events: List<AnalysisEventRaw>?, val teams: List<AnalysisTeam>?)
data class AnalysisHistoryRaw(
    val fixture: Int?, val round: Int?,
    @SerializedName("kickoff_time") val kickoff: String?,
    val minutes: Int?, @SerializedName("total_points") val points: Int?,
    @SerializedName("goals_scored") val goals: Int?, val assists: Int?,
    @SerializedName("expected_goals") val xg: String?,
    @SerializedName("expected_assists") val xa: String?,
    @SerializedName("expected_goals_conceded") val xgc: String?
)
data class AnalysisHistoryResponse(val history: List<AnalysisHistoryRaw>?)
data class AnalysisFixtureRaw(
    val id: Int, val event: Int?, @SerializedName("kickoff_time") val kickoff: String?,
    @SerializedName("team_h") val home: Int, @SerializedName("team_a") val away: Int,
    @SerializedName("team_h_difficulty") val homeDifficulty: Int?,
    @SerializedName("team_a_difficulty") val awayDifficulty: Int?, val finished: Boolean
)

private interface AnalysisApi {
    @GET("api/bootstrap-static/") suspend fun bootstrap(): AnalysisBootstrap
    @GET("api/fixtures/") suspend fun fixtures(): List<AnalysisFixtureRaw>
    @GET("api/element-summary/{id}/") suspend fun history(@Path("id") id: Int): AnalysisHistoryResponse
}

data class AnalysisHistory(val matches: List<AnalysisMatch>, val fetchedAt: Long, val stale: Boolean)
data class AnalysisInputs(
    val bootstrap: AnalysisBootstrap,
    val fixtures: List<AnalysisFixture>,
    val histories: Map<Int, AnalysisHistory?>,
    val fetchedAt: Long,
    val stale: Boolean
)

/** Isolated read-only source. No account identifiers, tokens, images or external AI calls. */
object TeamAnalysisRepository {
    private const val TTL = 5 * 60_000L
    private data class Entry<T>(val value: T, val at: Long)
    private val historyCache = ConcurrentHashMap<Int, Entry<List<AnalysisMatch>>>()
    @Volatile private var baseCache: Entry<Pair<AnalysisBootstrap, List<AnalysisFixture>>>? = null
    private val permits = Semaphore(3)
    private val api: AnalysisApi by lazy {
        val client = OkHttpClient.Builder().connectTimeout(12, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS).callTimeout(30, TimeUnit.SECONDS)
            .addInterceptor { chain -> chain.proceed(chain.request().newBuilder()
                .header("User-Agent", "FawrikaPL/1.0 (Android)")
                .header("Accept", "application/json").build()) }.build()
        Retrofit.Builder().baseUrl("https://fantasy.premierleague.com/")
            .client(client).addConverterFactory(GsonConverterFactory.create()).build()
            .create(AnalysisApi::class.java)
    }

    private suspend fun history(id: Int, force: Boolean = false): AnalysisHistory? = permits.withPermit {
        val cached = historyCache[id]
        if (!force && cached != null && System.currentTimeMillis() - cached.at < TTL) {
            return@withPermit AnalysisHistory(cached.value, cached.at, false)
        }
        try {
            val raw = api.history(id).history ?: error("Missing player history")
            // Missing fixture/round makes the response incomplete, not an empty valid history.
            require(raw.all { it.fixture != null && it.round != null })
            val rows = raw.map { r -> AnalysisMatch(r.fixture!!, r.round!!, r.kickoff,
                r.minutes, r.points, r.goals, r.assists, r.xg?.toDoubleOrNull(),
                r.xa?.toDoubleOrNull(), r.xgc?.toDoubleOrNull()) }
            val at = System.currentTimeMillis()
            historyCache[id] = Entry(rows, at)
            AnalysisHistory(rows, at, false)
        } catch (e: CancellationException) { throw e
        } catch (_: Exception) { cached?.let { AnalysisHistory(it.value, it.at, true) } }
    }

    suspend fun load(squadIds: Set<Int>, force: Boolean = false): AnalysisInputs = withContext(Dispatchers.IO) {
        val cached = baseCache
        var stale = false
        val base = if (!force && cached != null && System.currentTimeMillis() - cached.at < TTL) cached else {
            try {
                val fetched = coroutineScope {
                    val boot = async { api.bootstrap() }
                    val fixtures = async { api.fixtures() }
                    val b = boot.await()
                    require(!b.elements.isNullOrEmpty() && !b.events.isNullOrEmpty())
                    b to fixtures.await().map { f -> AnalysisFixture(f.id, f.event, f.kickoff,
                        f.home, f.away, f.homeDifficulty, f.awayDifficulty, f.finished) }
                }
                Entry(fetched, System.currentTimeMillis()).also { baseCache = it }
            } catch (e: CancellationException) { throw e
            } catch (e: Exception) { stale = true; cached ?: throw e }
        }
        val histories = loadHistories(squadIds, force)
        AnalysisInputs(base.value.first, base.value.second, histories, base.at,
            stale || histories.values.any { it?.stale == true })
    }

    suspend fun loadHistories(ids: Set<Int>, force: Boolean = false): Map<Int, AnalysisHistory?> = coroutineScope {
        ids.map { id -> async(Dispatchers.IO) { id to history(id, force) } }.awaitAll().toMap()
    }
}


/** Process-memory snapshots only. Never reused across a different GW or squad. */
object TeamAnalysisSnapshots {
    private data class SquadKey(val gw: Int, val ids: List<Int>)
    private data class OptionKey(val squad: SquadKey, val price: String, val sourceAt: Long, val targets: List<Int>)
    private val inputs = linkedMapOf<SquadKey, AnalysisInputs>()
    private val options = linkedMapOf<OptionKey, Map<Int, PerformanceSummary?>>()
    private fun key(gw: Int, ids: Set<Int>) = SquadKey(gw, ids.sorted())
    @Synchronized fun peek(gw: Int, ids: Set<Int>): AnalysisInputs? = inputs[key(gw, ids)]
    @Synchronized fun save(gw: Int, ids: Set<Int>, value: AnalysisInputs) {
        inputs[key(gw, ids)] = value
        while (inputs.size > 4) inputs.remove(inputs.keys.first())
    }
    @Synchronized fun peekOptions(gw: Int, ids: Set<Int>, price: String, sourceAt: Long, targets: List<Int>): Map<Int, PerformanceSummary?>? =
        options[OptionKey(key(gw, ids), price, sourceAt, targets.sorted())]
    @Synchronized fun saveOptions(gw: Int, ids: Set<Int>, price: String, sourceAt: Long, targets: List<Int>, value: Map<Int, PerformanceSummary?>) {
        options[OptionKey(key(gw, ids), price, sourceAt, targets.sorted())] = value.toMap()
        while (options.size > 8) options.remove(options.keys.first())
    }
}
