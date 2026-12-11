package com.example.fawrikapl.features.home.live

import com.example.fawrikapl.core.model.FixtureDto
import com.example.fawrikapl.core.model.FixtureStatEntryDto
import com.example.fawrikapl.core.model.GameweekDto
import com.example.fawrikapl.core.model.ManagerDto
import com.example.fawrikapl.core.model.MatchStatus
import com.example.fawrikapl.core.model.PickDto
import com.example.fawrikapl.core.model.PlayerDto
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.exp
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import org.json.JSONObject

data class SampledPickSlot(
    val playerId: Int,
    val pitchPosition: Int,
    val multiplier: Int,
    val isCaptain: Boolean,
    val isViceCaptain: Boolean
)

data class SampledManagerEntry(
    val entryId: Int,
    val activeChip: String?,
    val transferHitsCost: Int,
    val picks: List<SampledPickSlot>,
    val fallbackEventTotal: Int
)

data class PreGwContext(
    val preGwOverallRank: Int?,
    val transferHitsCost: Int,
    val sampledPeerPicks: List<SampledManagerEntry> = emptyList()
)

data class LivePlayerBadgeInfo(
    val playerId: Int,
    val baseGwPoints: Int,
    val pendingBonus: Int,
    val effectiveOwnershipPercent: Double,
    val isPositiveForRank: Boolean,
    val isAutoSubbedOut: Boolean = false,
    val isAutoSubbedIn: Boolean = false,
    val estimatedRankImpact: Int = 0 // موجب = رفع ترتيبك، سالب = نزّل ترتيبك
) {
    val totalLivePoints: Int get() = baseGwPoints + pendingBonus
}

data class RankMoverInfo(
    val playerId: Int,
    val playerName: String,
    val totalPoints: Int,
    val effectiveOwnershipPercent: Double,
    val userMultiplier: Int,
    val netPointsGainVsTier: Double,
    val estimatedRankImpact: Int
)

data class LiveTeamInsights(
    val playersLeftCount: Int,
    val isCaptainLeft: Boolean,
    val liveOverallRank: Int,
    val baselineOverallRank: Int,
    val isAnchoredToPreGwRank: Boolean,
    val rankDelta: Int, // موجب = صعود (سهم أخضر)، سالب = هبوط (سهم أحمر)
    val liveGwPoints: Int,
    val transferHitsCost: Int,
    val projectedBonusTotal: Int,
    val safetyScore: Int,
    val activeChipLabel: String?,
    val pendingAutoSubsCount: Int,
    val hasAnyLiveMatch: Boolean,
    val playerInsights: Map<Int, LivePlayerBadgeInfo>,
    val grossGwPoints: Int = liveGwPoints + transferHitsCost,
    val rankDeltaPercent: Double = if (baselineOverallRank > 0) {
        (rankDelta.toDouble() / baselineOverallRank.toDouble()) * 100.0
    } else {
        0.0
    },
    val tierAvgPlayersLeft: Double? = null,
    val topRankHero: RankMoverInfo? = null,
    val topRankThreat: RankMoverInfo? = null,
    val isUsingTierSampleEo: Boolean = false
)

data class StatBreakdownItem(
    val label: String,
    val count: Int,
    val points: Int
)

data class PlayerLiveBreakdown(
    val playerId: Int,
    val totalPoints: Int,
    val bpsValue: Int,
    val bpsRankInMatch: Int?,
    val stats: List<StatBreakdownItem>
)

private class TimedValue<T>(val value: T, val savedAtMs: Long = System.currentTimeMillis())

private data class PeerResolvedOutcome(
    val netPoints: Int,
    val activeMultipliers: Map<Int, Int>,
    val playersLeftCount: Int
)

object LivePointsEngine {

    private const val OVERALL_LEAGUE_ID = 314
    private const val STANDINGS_PAGE_SIZE = 50
    private const val TIER_SAMPLE_SIZE = 20
    private const val LIVE_CACHE_TTL_MS = 5 * 60_000L

    private val preGwRankCache = ConcurrentHashMap<String, Int>()
    private val transferHitsCache = ConcurrentHashMap<String, TimedValue<Int>>()
    private val tierSampleCache = ConcurrentHashMap<String, TimedValue<List<SampledManagerEntry>>>()
    private val latestSampleByGw = ConcurrentHashMap<Int, List<SampledManagerEntry>>()

    private fun isFresh(entry: TimedValue<*>): Boolean =
        System.currentTimeMillis() - entry.savedAtMs < LIVE_CACHE_TTL_MS

    suspend fun fetchEventLiveBreakdown(gwId: Int): Map<Int, PlayerLiveBreakdown> {
        if (gwId <= 0) return emptyMap()
        return withContext(Dispatchers.IO) {
            try {
                val body = httpGet("https://fantasy.premierleague.com/api/event/$gwId/live/")
                    ?: return@withContext emptyMap()

                val root = JSONObject(body)
                val elements = root.optJSONArray("elements") ?: return@withContext emptyMap()
                val result = mutableMapOf<Int, PlayerLiveBreakdown>()

                for (i in 0 until elements.length()) {
                    val el = elements.optJSONObject(i) ?: continue
                    val id = el.optInt("id", -1)
                    if (id <= 0) continue

                    val statsObj = el.optJSONObject("stats")
                    val totalPts = statsObj?.optInt("total_points", 0) ?: 0
                    val bpsVal = statsObj?.optInt("bps", 0) ?: 0

                    val items = mutableListOf<StatBreakdownItem>()
                    val explainArr = el.optJSONArray("explain")
                    if (explainArr != null) {
                        for (j in 0 until explainArr.length()) {
                            val fixtureExplain = explainArr.optJSONObject(j) ?: continue
                            val statList = fixtureExplain.optJSONArray("stats") ?: continue
                            for (k in 0 until statList.length()) {
                                val st = statList.optJSONObject(k) ?: continue
                                val identifier = st.optString("identifier", "")
                                val pts = st.optInt("points", 0)
                                val valCount = st.optInt("value", 0)
                                if (pts != 0 || identifier == "minutes") {
                                    items.add(
                                        StatBreakdownItem(
                                            label = formatStatIdentifier(identifier, valCount),
                                            count = valCount,
                                            points = pts
                                        )
                                    )
                                }
                            }
                        }
                    }

                    result[id] = PlayerLiveBreakdown(
                        playerId = id,
                        totalPoints = totalPts,
                        bpsValue = bpsVal,
                        bpsRankInMatch = null,
                        stats = items
                    )
                }
                result
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                emptyMap()
            }
        }
    }

    private fun formatStatIdentifier(identifier: String, value: Int): String {
        return when (identifier) {
            "minutes" -> "${value}m Played"
            "goals_scored" -> if (value == 1) "1 Goal" else "$value Goals"
            "assists" -> if (value == 1) "1 Assist" else "$value Assists"
            "clean_sheets" -> "Clean Sheet"
            "goals_conceded" -> "$value Goals Conceded"
            "own_goals" -> if (value == 1) "Own Goal" else "$value Own Goals"
            "penalties_saved" -> "Penalty Saved"
            "penalties_missed" -> "Penalty Missed"
            "yellow_cards" -> "Yellow Card"
            "red_cards" -> "Red Card"
            "saves" -> "$value Saves"
            "bonus" -> "Official Bonus"
            "bps" -> "BPS"
            else -> identifier.replace('_', ' ').replaceFirstChar { it.uppercase() }
        }
    }

    suspend fun fetchPreGwContext(
        managerId: Int,
        currentGwId: Int
    ): PreGwContext = coroutineScope {
        val rankDeferred = async { fetchPreGameweekRank(managerId, currentGwId) }
        val hitsDeferred = async { fetchTransferHitsCost(managerId, currentGwId) }

        val preGwRank = rankDeferred.await()
        val hits = hitsDeferred.await()

        val targetRank = preGwRank?.takeIf { it > 0 }
            ?: fetchCurrentEntryOverallRank(managerId)?.takeIf { it > 0 }
            ?: 500_000

        val sampledPeers = fetchTierSample(
            targetRank = targetRank,
            currentGwId = currentGwId,
            excludeManagerId = managerId
        )

        PreGwContext(
            preGwOverallRank = preGwRank,
            transferHitsCost = hits,
            sampledPeerPicks = sampledPeers
        )
    }

    /**
     * سحب صفحة واحدة (50 فريقاً) من الدوري العام (314) عند رقم الصفحة المطابق لترتيبك،
     * وجلب تشكيلات 20 فريقاً منهم بالتوازي لحساب الوسيط الفعلي لنقاطهم الصافية وملكية الشريحة.
     */
    suspend fun fetchTierSample(
        targetRank: Int,
        currentGwId: Int,
        excludeManagerId: Int = -1
    ): List<SampledManagerEntry> {
        if (currentGwId <= 0) return emptyList()
        val safeRank = targetRank.coerceAtLeast(1)
        val page = ((safeRank - 1) / STANDINGS_PAGE_SIZE) + 1
        val cacheKey = "${currentGwId}_$page"

        tierSampleCache[cacheKey]?.let { cached ->
            if (cached.value.isNotEmpty() && isFresh(cached)) {
                latestSampleByGw[currentGwId] = cached.value
                return cached.value
            }
        }

        return withContext(Dispatchers.IO) {
            try {
                val url = "https://fantasy.premierleague.com/api/leagues-classic/$OVERALL_LEAGUE_ID/standings/?page_standings=$page"
                val body = httpGet(url) ?: return@withContext emptyList()

                val root = JSONObject(body)
                val standingsObj = root.optJSONObject("standings") ?: return@withContext emptyList()
                val resultsArr = standingsObj.optJSONArray("results") ?: return@withContext emptyList()

                data class StandingRow(val entryId: Int, val eventTotal: Int)

                val allRows = mutableListOf<StandingRow>()
                for (i in 0 until resultsArr.length()) {
                    val row = resultsArr.optJSONObject(i) ?: continue
                    val entryId = row.optInt("entry", -1)
                    if (entryId > 0 && entryId != excludeManagerId) {
                        allRows.add(
                            StandingRow(
                                entryId = entryId,
                                eventTotal = row.optInt("event_total", 0)
                            )
                        )
                    }
                }

                if (allRows.isEmpty()) return@withContext emptyList()

                val selectedRows = if (allRows.size <= TIER_SAMPLE_SIZE) {
                    allRows
                } else {
                    val step = allRows.size.toDouble() / TIER_SAMPLE_SIZE.toDouble()
                    (0 until TIER_SAMPLE_SIZE).map { idx ->
                        allRows[(idx * step).toInt().coerceIn(0, allRows.lastIndex)]
                    }.distinctBy { it.entryId }
                }

                val semaphore = Semaphore(10)
                val sampledEntries = coroutineScope {
                    selectedRows.map { row ->
                        async {
                            semaphore.withPermit {
                                fetchSinglePeerPicks(
                                    entryId = row.entryId,
                                    currentGwId = currentGwId,
                                    fallbackEventTotal = row.eventTotal
                                )
                            }
                        }
                    }.awaitAll()
                }

                if (sampledEntries.isNotEmpty()) {
                    tierSampleCache[cacheKey] = TimedValue(sampledEntries)
                    latestSampleByGw[currentGwId] = sampledEntries
                }
                sampledEntries
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                emptyList()
            }
        }
    }

    private fun fetchSinglePeerPicks(
        entryId: Int,
        currentGwId: Int,
        fallbackEventTotal: Int
    ): SampledManagerEntry {
        return try {
            val url = "https://fantasy.premierleague.com/api/entry/$entryId/event/$currentGwId/picks/"
            val body = httpGet(url, timeoutMs = 6_000)
                ?: return SampledManagerEntry(
                    entryId = entryId,
                    activeChip = null,
                    transferHitsCost = 0,
                    picks = emptyList(),
                    fallbackEventTotal = fallbackEventTotal
                )

            val root = JSONObject(body)
            val rawChip = root.optString("active_chip", "")
            val chip = rawChip.takeIf { it.isNotBlank() && !it.equals("null", ignoreCase = true) }

            val entryHistory = root.optJSONObject("entry_history")
            val hits = entryHistory?.optInt("event_transfers_cost", 0)?.coerceAtLeast(0) ?: 0

            val picksArr = root.optJSONArray("picks")
            val slots = mutableListOf<SampledPickSlot>()
            if (picksArr != null) {
                for (i in 0 until picksArr.length()) {
                    val p = picksArr.optJSONObject(i) ?: continue
                    val elementId = p.optInt("element", -1)
                    if (elementId > 0) {
                        slots.add(
                            SampledPickSlot(
                                playerId = elementId,
                                pitchPosition = p.optInt("position", i + 1),
                                multiplier = p.optInt("multiplier", 1),
                                isCaptain = p.optBoolean("is_captain", false),
                                isViceCaptain = p.optBoolean("is_vice_captain", false)
                            )
                        )
                    }
                }
            }

            SampledManagerEntry(
                entryId = entryId,
                activeChip = chip,
                transferHitsCost = hits,
                picks = slots,
                fallbackEventTotal = fallbackEventTotal
            )
        } catch (_: Exception) {
            SampledManagerEntry(
                entryId = entryId,
                activeChip = null,
                transferHitsCost = 0,
                picks = emptyList(),
                fallbackEventTotal = fallbackEventTotal
            )
        }
    }

    private suspend fun fetchCurrentEntryOverallRank(managerId: Int): Int? {
        if (managerId <= 0) return null
        return withContext(Dispatchers.IO) {
            try {
                val body = httpGet("https://fantasy.premierleague.com/api/entry/$managerId/")
                    ?: return@withContext null
                val root = JSONObject(body)
                root.optInt("summary_overall_rank", 0).takeIf { it > 0 }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                null
            }
        }
    }

    suspend fun fetchPreGameweekRank(
        managerId: Int,
        currentGwId: Int
    ): Int? {
        if (managerId <= 0 || currentGwId <= 1) return null
        val cacheKey = "${managerId}_$currentGwId"
        preGwRankCache[cacheKey]?.let { return it }

        return withContext(Dispatchers.IO) {
            try {
                val body = httpGet("https://fantasy.premierleague.com/api/entry/$managerId/history/")
                    ?: return@withContext null

                val root = JSONObject(body)
                val currentArray = root.optJSONArray("current") ?: return@withContext null

                var bestPrevEvent = -1
                var prevOverallRank: Int? = null

                for (i in 0 until currentArray.length()) {
                    val item = currentArray.optJSONObject(i) ?: continue
                    val eventId = item.optInt("event", -1)
                    val rank = item.optInt("overall_rank", 0)
                    if (eventId in 1 until currentGwId && eventId > bestPrevEvent && rank > 0) {
                        bestPrevEvent = eventId
                        prevOverallRank = rank
                    }
                }

                if (prevOverallRank != null && prevOverallRank > 0) {
                    preGwRankCache[cacheKey] = prevOverallRank
                }
                prevOverallRank
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                null
            }
        }
    }

    suspend fun fetchTransferHitsCost(
        managerId: Int,
        currentGwId: Int
    ): Int {
        if (managerId <= 0 || currentGwId <= 0) return 0
        val cacheKey = "${managerId}_$currentGwId"
        transferHitsCache[cacheKey]?.let { cached ->
            if (isFresh(cached)) return cached.value
        }

        return withContext(Dispatchers.IO) {
            try {
                val body = httpGet("https://fantasy.premierleague.com/api/entry/$managerId/event/$currentGwId/picks/")
                    ?: return@withContext 0

                val root = JSONObject(body)
                val entryHistory = root.optJSONObject("entry_history")
                val cost = entryHistory?.optInt("event_transfers_cost", 0)?.coerceAtLeast(0) ?: 0

                if (entryHistory != null) {
                    transferHitsCache[cacheKey] = TimedValue(cost)
                }
                cost
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                0
            }
        }
    }

    private fun httpGet(urlStr: String, timeoutMs: Int = 8_000): String? {
        val url = URL(urlStr)
        val connection = (url.openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = timeoutMs
            readTimeout = timeoutMs
            setRequestProperty("User-Agent", "Mozilla/5.0")
        }
        return try {
            if (connection.responseCode != HttpURLConnection.HTTP_OK) {
                null
            } else {
                connection.inputStream.bufferedReader().use { it.readText() }
            }
        } finally {
            connection.disconnect()
        }
    }

    fun calculate(
        players: List<PlayerDto>,
        managerInfo: ManagerDto?,
        managerPicks: List<PickDto>,
        teamStatuses: Map<Int, MatchStatus>,
        fixtures: List<FixtureDto>,
        currentGw: GameweekDto?,
        livePointsOverride: Map<Int, Int> = emptyMap(),
        preGameweekOverallRank: Int? = null,
        transferHitsCost: Int = 0,
        sampledTierEntries: List<SampledManagerEntry> = emptyList()
    ): LiveTeamInsights? {
        if (managerInfo == null || managerPicks.isEmpty() || players.isEmpty()) return null

        val playersById = players.associateBy { it.id }

        // 1. حساب البونص المتوقع (3, 2, 1) لكل مباراة لم يُعتمد بونصها الرسمي بعد
        val pendingBonusByPlayer = computeAllPendingBonus(fixtures, playersById)

        // 2. تحديد حالة كل فريق (هل انتهت جميع مبارياته في الجولة أم لا)
        val teamAllFinished = mutableMapOf<Int, Boolean>()

        if (fixtures.isNotEmpty()) {
            val allTeamIds = fixtures.flatMap { listOf(it.teamH, it.teamA) }.distinct()
            for (tId in allTeamIds) {
                val teamFixtures = fixtures.filter { it.teamH == tId || it.teamA == tId }
                val allDone = teamFixtures.isNotEmpty() && teamFixtures.all { it.finished || it.finishedProvisional }
                teamAllFinished[tId] = allDone
            }
        } else {
            teamStatuses.forEach { (tId, status) ->
                teamAllFinished[tId] = status == MatchStatus.FINISHED
            }
        }

        fun rawPointsOf(player: PlayerDto): Int {
            return livePointsOverride[player.id] ?: player.gwPoints
        }

        fun didNotPlayAndFinished(player: PlayerDto): Boolean {
            val finished = teamAllFinished[player.teamId] == true
            if (!finished) return false
            return if (player.gwMinutesKnown) {
                player.gwMinutes == 0
            } else {
                rawPointsOf(player) == 0 && (pendingBonusByPlayer[player.id] ?: 0) == 0
            }
        }

        // 3. تحليل عينة الشريحة مرة واحدة لحساب Safety + Tier EO% + متوسط المتبقي
        val effectiveSample = sampledTierEntries.ifEmpty {
            currentGw?.id?.let { latestSampleByGw[it] }.orEmpty()
        }

        val peerOutcomePairs = if (effectiveSample.size >= 5) {
            effectiveSample.map { peer ->
                peer to computePeerLiveOutcome(
                    peer = peer,
                    playersById = playersById,
                    pendingBonusByPlayer = pendingBonusByPlayer,
                    teamAllFinished = teamAllFinished,
                    rawPointsOf = ::rawPointsOf,
                    didNotPlayAndFinished = ::didNotPlayAndFinished
                )
            }
        } else {
            emptyList()
        }

        val peerOutcomes = peerOutcomePairs.map { it.second }
        val outcomesWithPicks = peerOutcomePairs
            .filter { it.first.picks.isNotEmpty() }
            .map { it.second }
        val useSampledTierStats = outcomesWithPicks.size >= 5

        val globalEoByPlayer = computeEffectiveOwnershipMap(players)
        val eoByPlayer: Map<Int, Double> = if (useSampledTierStats) {
            val multiplierSum = mutableMapOf<Int, Int>()
            for (outcome in outcomesWithPicks) {
                outcome.activeMultipliers.forEach { (pid, mult) ->
                    multiplierSum[pid] = (multiplierSum[pid] ?: 0) + mult
                }
            }
            val sampleSize = outcomesWithPicks.size.toDouble()
            players.associate { p ->
                val sampledEo = ((multiplierSum[p.id] ?: 0) / sampleSize) * 100.0
                p.id to sampledEo
            }
        } else {
            globalEoByPlayer
        }

        val tierAvgPlayersLeft: Double? = if (useSampledTierStats) {
            outcomesWithPicks.map { it.playersLeftCount }.average()
        } else {
            null
        }

        // 4. محاكاة التبديلات التلقائية (Auto-Subs) لتشكيلتك
        val activeChip = managerInfo.activeChip
        val isBenchBoost = activeChip.equals("bboost", ignoreCase = true) ||
                managerPicks.count { it.multiplier > 0 } > 11

        val starters = managerPicks.filter { it.pitchPosition <= 11 }.sortedBy { it.pitchPosition }
        val bench = managerPicks.filter { it.pitchPosition > 11 }.sortedBy { it.pitchPosition }

        val subbedOutIds = mutableSetOf<Int>()
        val subbedInIds = mutableSetOf<Int>()

        if (!isBenchBoost) {
            val activeStarters = starters.mapNotNull { playersById[it.playerId] }.toMutableList()
            val availableBench = bench.mapNotNull { playersById[it.playerId] }
                .filter { !didNotPlayAndFinished(it) }
                .toMutableList()

            for (pick in starters) {
                val starterPlayer = playersById[pick.playerId] ?: continue
                if (!didNotPlayAndFinished(starterPlayer)) continue

                val candidateIndex = availableBench.indexOfFirst { benchCandidate ->
                    if (starterPlayer.position == 1) {
                        benchCandidate.position == 1
                    } else {
                        if (benchCandidate.position == 1) return@indexOfFirst false
                        val simulated = activeStarters.filter { it.id != starterPlayer.id } + benchCandidate
                        val defCount = simulated.count { it.position == 2 }
                        val midCount = simulated.count { it.position == 3 }
                        val fwdCount = simulated.count { it.position == 4 }
                        defCount >= 3 && midCount >= 2 && fwdCount >= 1
                    }
                }

                if (candidateIndex != -1) {
                    val subIn = availableBench.removeAt(candidateIndex)
                    activeStarters.removeAll { it.id == starterPlayer.id }
                    activeStarters.add(subIn)
                    subbedOutIds.add(starterPlayer.id)
                    subbedInIds.add(subIn.id)
                }
            }
        }

        // 5. التحقق من انتقال شارة الكابتن للنائب إذا لم يشارك الكابتن وانتهت مباراته
        val captainPick = managerPicks.find { it.isCaptain }
        val vicePick = managerPicks.find { it.isViceCaptain }
        val captainPlayer = captainPick?.let { playersById[it.playerId] }
        val vicePlayer = vicePick?.let { playersById[it.playerId] }

        val captainDnp = captainPlayer != null && didNotPlayAndFinished(captainPlayer)
        val vicePlayed = vicePlayer != null && !didNotPlayAndFinished(vicePlayer)
        val effectiveCaptainId = if (captainDnp && vicePlayed) vicePlayer?.id else captainPlayer?.id
        val capMultiplier = if (captainPick != null && captainPick.multiplier >= 3) 3 else 2

        // 6. تثبيت خط الأساس عند نهاية الجولة السابقة إن توفر
        val validPreGwRank = preGameweekOverallRank?.takeIf { it > 0 }
        val isAnchored = validPreGwRank != null
        val baselineRank = validPreGwRank ?: managerInfo.overallRank.coerceAtLeast(1)

        // 7. حساب إجمالي النقاط المباشرة + البونص + اللاعبين المتبقين + تأثير كل لاعب على الترتيب
        var grossGwPoints = 0
        var projectedBonusTotal = 0
        var playersLeftCount = 0
        var isCaptainLeft = false
        val badgeMap = mutableMapOf<Int, LivePlayerBadgeInfo>()
        val userActiveMultMap = mutableMapOf<Int, Int>()

        for (pick in managerPicks) {
            val player = playersById[pick.playerId] ?: continue
            val isStarter = pick.pitchPosition <= 11
            val isSubOut = player.id in subbedOutIds
            val isSubIn = player.id in subbedInIds

            val isActiveForPoints = when {
                isBenchBoost -> true
                isStarter -> !isSubOut
                else -> isSubIn
            }

            if (isActiveForPoints && teamAllFinished[player.teamId] != true) {
                playersLeftCount++
                if (player.id == effectiveCaptainId) {
                    isCaptainLeft = true
                }
            }

            val mult = when {
                !isActiveForPoints -> 0
                player.id == effectiveCaptainId -> capMultiplier
                else -> 1
            }
            userActiveMultMap[player.id] = mult

            val basePts = rawPointsOf(player)
            val pendingBonus = pendingBonusByPlayer[player.id] ?: 0
            val totalPlayerPts = basePts + pendingBonus

            if (mult > 0) {
                grossGwPoints += totalPlayerPts * mult
                projectedBonusTotal += pendingBonus * mult
            }

            val eo = eoByPlayer[player.id] ?: (player.ownership.toDoubleOrNull() ?: 0.0)
            val userExposure = mult * 100.0
            val isPositive = userExposure >= eo

            val netOwnershipDiff = (userExposure - eo) / 100.0
            val impactScore = netOwnershipDiff * totalPlayerPts
            val rankImpact = (baselineRank * (1.0 - exp(-0.042 * impactScore.coerceIn(-25.0, 25.0)))).roundToInt()

            badgeMap[player.id] = LivePlayerBadgeInfo(
                playerId = player.id,
                baseGwPoints = basePts,
                pendingBonus = pendingBonus,
                effectiveOwnershipPercent = eo,
                isPositiveForRank = isPositive,
                isAutoSubbedOut = isSubOut,
                isAutoSubbedIn = isSubIn,
                estimatedRankImpact = rankImpact
            )
        }

        // 8. تحديد أكبر رافع (Hero) وأكبر مهدد (Threat) لترتيبك في الجولة
        val allMovers = players.mapNotNull { player ->
            val totalPts = rawPointsOf(player) + (pendingBonusByPlayer[player.id] ?: 0)
            val userMult = userActiveMultMap[player.id] ?: 0
            if (totalPts <= 0 && userMult == 0) return@mapNotNull null

            val eo = eoByPlayer[player.id] ?: (player.ownership.toDoubleOrNull() ?: 0.0)
            val userExposure = userMult * 100.0
            val netGainVsTier = ((userExposure - eo) / 100.0) * totalPts
            val rankImpact = (baselineRank * (1.0 - exp(-0.042 * netGainVsTier.coerceIn(-25.0, 25.0)))).roundToInt()

            RankMoverInfo(
                playerId = player.id,
                playerName = player.name,
                totalPoints = totalPts,
                effectiveOwnershipPercent = eo,
                userMultiplier = userMult,
                netPointsGainVsTier = netGainVsTier,
                estimatedRankImpact = rankImpact
            )
        }

        val topHero = allMovers
            .filter { it.netPointsGainVsTier >= 1.2 && it.userMultiplier > 0 }
            .maxByOrNull { it.netPointsGainVsTier }

        val topThreat = allMovers
            .filter { it.netPointsGainVsTier <= -1.2 && it.totalPoints > 0 }
            .minByOrNull { it.netPointsGainVsTier }

        // خصم تكلفة السالب للحصول على صافي نقاط الجولة الحقيقي
        val validHitsCost = transferHitsCost.coerceAtLeast(0)
        val netLiveGwPoints = grossGwPoints - validHitsCost

        // 9. حساب نقطة الأمان (Safety Score) من الوسيط الفعلي لعينة شريحة الترتيب
        val sampledMedianSafety: Int? = if (peerOutcomes.size >= 5) {
            val netScores = peerOutcomes.map { it.netPoints }.sorted()
            val mid = netScores.size / 2
            val medianValue = if (netScores.size % 2 == 1) {
                netScores[mid].toDouble()
            } else {
                (netScores[mid - 1] + netScores[mid]) / 2.0
            }
            medianValue.roundToInt()
        } else {
            null
        }

        val safetyScore = sampledMedianSafety ?: run {
            val starterRatio = 11.0 / 15.0
            val weightedFieldScore = players.sumOf { p ->
                val pts = rawPointsOf(p) + (pendingBonusByPlayer[p.id] ?: 0)
                val rawOwn = p.ownership.toDoubleOrNull() ?: 0.0
                val fullEo = globalEoByPlayer[p.id] ?: rawOwn
                val capShareOnly = (fullEo - rawOwn).coerceAtLeast(0.0)
                val activeEffectiveWeight = (rawOwn * starterRatio + capShareOnly) / 100.0
                pts * activeEffectiveWeight
            }

            val apiAvg = (currentGw?.averageScore ?: 0).toDouble()
            val rawGlobalSafety = when {
                weightedFieldScore > 0.0 && apiAvg > 0.0 -> maxOf(weightedFieldScore, apiAvg)
                weightedFieldScore > 0.0 -> weightedFieldScore
                else -> apiAvg
            }

            val tierSafetyMultiplier = when {
                baselineRank <= 10_000 -> 1.08
                baselineRank <= 50_000 -> 1.06
                baselineRank <= 100_000 -> 1.05
                baselineRank <= 500_000 -> 1.03
                baselineRank <= 1_000_000 -> 1.02
                else -> 1.00
            }
            (rawGlobalSafety * tierSafetyMultiplier).roundToInt()
        }

        val hasLive = teamStatuses.values.any { it == MatchStatus.LIVE } ||
                fixtures.any { it.started == true && !it.finished && !it.finishedProvisional }

        val startedMatchesCount = fixtures.count { it.started == true || it.finished || it.finishedProvisional }
        val totalMatchesCount = fixtures.size
        val progressRatio = if (fixtures.isNotEmpty()) {
            (startedMatchesCount.toDouble() / totalMatchesCount.toDouble()).coerceIn(0.0, 1.0)
        } else if (hasLive || teamStatuses.values.any { it == MatchStatus.FINISHED }) {
            0.5
        } else {
            0.0
        }

        val scoreDelta = netLiveGwPoints - safetyScore
        val liveRank = if (progressRatio == 0.0 || safetyScore == 0) {
            baselineRank
        } else {
            estimateLiveRank(
                baselineRank = baselineRank,
                scoreDelta = scoreDelta,
                progressRatio = progressRatio
            )
        }

        val rankDelta = baselineRank - liveRank
        val rankDeltaPct = if (baselineRank > 0) {
            (rankDelta.toDouble() / baselineRank.toDouble()) * 100.0
        } else {
            0.0
        }

        val chipDisplay = when (activeChip?.lowercase()) {
            "3xc" -> "TRIPLE CAP"
            "bboost" -> "BENCH BOOST"
            "freehit" -> "FREE HIT"
            "wildcard" -> "WILDCARD"
            else -> null
        }

        return LiveTeamInsights(
            playersLeftCount = playersLeftCount,
            isCaptainLeft = isCaptainLeft,
            liveOverallRank = liveRank,
            baselineOverallRank = baselineRank,
            isAnchoredToPreGwRank = isAnchored,
            rankDelta = rankDelta,
            liveGwPoints = netLiveGwPoints,
            transferHitsCost = validHitsCost,
            projectedBonusTotal = projectedBonusTotal,
            safetyScore = safetyScore,
            activeChipLabel = chipDisplay,
            pendingAutoSubsCount = subbedInIds.size,
            hasAnyLiveMatch = hasLive,
            playerInsights = badgeMap,
            grossGwPoints = grossGwPoints,
            rankDeltaPercent = rankDeltaPct,
            tierAvgPlayersLeft = tierAvgPlayersLeft,
            topRankHero = topHero,
            topRankThreat = topThreat,
            isUsingTierSampleEo = useSampledTierStats
        )
    }

    private fun computePeerLiveOutcome(
        peer: SampledManagerEntry,
        playersById: Map<Int, PlayerDto>,
        pendingBonusByPlayer: Map<Int, Int>,
        teamAllFinished: Map<Int, Boolean>,
        rawPointsOf: (PlayerDto) -> Int,
        didNotPlayAndFinished: (PlayerDto) -> Boolean
    ): PeerResolvedOutcome {
        if (peer.picks.isEmpty()) {
            return PeerResolvedOutcome(
                netPoints = peer.fallbackEventTotal,
                activeMultipliers = emptyMap(),
                playersLeftCount = 0
            )
        }

        val isBenchBoost = peer.activeChip.equals("bboost", ignoreCase = true) ||
                peer.picks.count { it.multiplier > 0 } > 11

        val starters = peer.picks.filter { it.pitchPosition <= 11 }.sortedBy { it.pitchPosition }
        val bench = peer.picks.filter { it.pitchPosition > 11 }.sortedBy { it.pitchPosition }

        val subbedOutIds = mutableSetOf<Int>()
        val subbedInIds = mutableSetOf<Int>()

        if (!isBenchBoost) {
            val activeStarters = starters.mapNotNull { playersById[it.playerId] }.toMutableList()
            val availableBench = bench.mapNotNull { playersById[it.playerId] }
                .filter { !didNotPlayAndFinished(it) }
                .toMutableList()

            for (pick in starters) {
                val starterPlayer = playersById[pick.playerId] ?: continue
                if (!didNotPlayAndFinished(starterPlayer)) continue

                val candidateIndex = availableBench.indexOfFirst { benchCandidate ->
                    if (starterPlayer.position == 1) {
                        benchCandidate.position == 1
                    } else {
                        if (benchCandidate.position == 1) return@indexOfFirst false
                        val simulated = activeStarters.filter { it.id != starterPlayer.id } + benchCandidate
                        val defCount = simulated.count { it.position == 2 }
                        val midCount = simulated.count { it.position == 3 }
                        val fwdCount = simulated.count { it.position == 4 }
                        defCount >= 3 && midCount >= 2 && fwdCount >= 1
                    }
                }

                if (candidateIndex != -1) {
                    val subIn = availableBench.removeAt(candidateIndex)
                    activeStarters.removeAll { it.id == starterPlayer.id }
                    activeStarters.add(subIn)
                    subbedOutIds.add(starterPlayer.id)
                    subbedInIds.add(subIn.id)
                }
            }
        }

        val captainPick = peer.picks.find { it.isCaptain }
        val vicePick = peer.picks.find { it.isViceCaptain }
        val captainPlayer = captainPick?.let { playersById[it.playerId] }
        val vicePlayer = vicePick?.let { playersById[it.playerId] }

        val captainDnp = captainPlayer != null && didNotPlayAndFinished(captainPlayer)
        val vicePlayed = vicePlayer != null && !didNotPlayAndFinished(vicePlayer)
        val effectiveCaptainId = if (captainDnp && vicePlayed) vicePlayer?.id else captainPlayer?.id
        val capMultiplier = if (captainPick != null && captainPick.multiplier >= 3) 3 else 2

        var grossPts = 0
        var leftCount = 0
        val multMap = mutableMapOf<Int, Int>()

        for (pick in peer.picks) {
            val player = playersById[pick.playerId] ?: continue
            val isStarter = pick.pitchPosition <= 11
            val isActive = when {
                isBenchBoost -> true
                isStarter -> player.id !in subbedOutIds
                else -> player.id in subbedInIds
            }
            if (!isActive) continue

            if (teamAllFinished[player.teamId] != true) {
                leftCount++
            }

            val mult = if (player.id == effectiveCaptainId) capMultiplier else 1
            multMap[player.id] = mult

            val pts = rawPointsOf(player) + (pendingBonusByPlayer[player.id] ?: 0)
            grossPts += pts * mult
        }

        return PeerResolvedOutcome(
            netPoints = grossPts - peer.transferHitsCost.coerceAtLeast(0),
            activeMultipliers = multMap,
            playersLeftCount = leftCount
        )
    }

    /**
     * تقدير الترتيب اللحظي. الحساسية بتتغيّر حسب شريحة الترتيب.
     * الويدجت (LivePointsWidgetProvider) بينادي نفس الدالة عشان رقمه يطابق الشاشة.
     */
    fun estimateLiveRank(
        baselineRank: Int,
        scoreDelta: Int,
        progressRatio: Double
    ): Int {
        val sensitivity = when {
            baselineRank <= 10_000 -> 0.052
            baselineRank <= 100_000 -> 0.046
            baselineRank <= 1_000_000 -> 0.040
            else -> 0.035
        }
        val clampedDelta = scoreDelta.coerceIn(-45, 45)
        val multiplier = exp(-sensitivity * clampedDelta * (0.45 + 0.55 * progressRatio))
        return (baselineRank * multiplier).roundToInt().coerceAtLeast(1)
    }

    private fun computeEffectiveOwnershipMap(players: List<PlayerDto>): Map<Int, Double> {
        val rawOwnerships = players.associate { it.id to (it.ownership.toDoubleOrNull() ?: 0.0) }
        val captainWeights = players.associate { p ->
            val own = rawOwnerships[p.id] ?: 0.0
            val formVal = (p.form.toDoubleOrNull() ?: 0.0).coerceAtLeast(1.0)
            val weight = if (own >= 8.0) own.pow(1.65) * (0.7 + formVal * 0.08) else 0.0
            p.id to weight
        }
        val totalWeight = captainWeights.values.sum().takeIf { it > 0.0 } ?: 1.0

        return players.associate { p ->
            val own = rawOwnerships[p.id] ?: 0.0
            val capSharePercent = ((captainWeights[p.id] ?: 0.0) / totalWeight) * 102.0
            val eo = (own + capSharePercent).coerceAtMost(210.0)
            p.id to eo
        }
    }

    private fun computeAllPendingBonus(
        fixtures: List<FixtureDto>,
        playersById: Map<Int, PlayerDto>
    ): Map<Int, Int> {
        val result = mutableMapOf<Int, Int>()
        for (fixture in fixtures) {
            if (fixture.started != true && !fixture.finished && !fixture.finishedProvisional) continue

            val officialBonus = fixture.stats?.find { it.identifier == "bonus" }
            val hasConfirmedBonus = fixture.finished &&
                    (!officialBonus?.home.isNullOrEmpty() || !officialBonus?.away.isNullOrEmpty())

            val matchBonusMap: Map<Int, Int> = if (hasConfirmedBonus) {
                (officialBonus?.home.orEmpty() + officialBonus?.away.orEmpty())
                    .associate { it.element to it.value }
            } else {
                val bpsGroup = fixture.stats?.find { it.identifier == "bps" }
                val allBps = bpsGroup?.home.orEmpty() + bpsGroup?.away.orEmpty()
                projectBonusFromBps(allBps)
            }

            matchBonusMap.forEach { (playerId, bonusPts) ->
                val alreadyInGwPoints = playersById[playerId]?.gwBonus ?: 0
                val pending = (bonusPts - alreadyInGwPoints).coerceAtLeast(0)
                if (pending > 0) {
                    result[playerId] = (result[playerId] ?: 0) + pending
                }
            }
        }
        return result
    }

    private fun projectBonusFromBps(bpsEntries: List<FixtureStatEntryDto>): Map<Int, Int> {
        if (bpsEntries.isEmpty()) return emptyMap()
        val sorted = bpsEntries.sortedByDescending { it.value }
        val result = mutableMapOf<Int, Int>()

        val top1Val = sorted[0].value
        if (top1Val <= 0) return result
        val top1List = sorted.filter { it.value == top1Val }

        if (top1List.size >= 3) {
            top1List.forEach { result[it.element] = 3 }
        } else if (top1List.size == 2) {
            top1List.forEach { result[it.element] = 3 }
            val rem = sorted.filter { it.value < top1Val }
            if (rem.isNotEmpty() && rem[0].value > 0) {
                rem.filter { it.value == rem[0].value }.forEach { result[it.element] = 1 }
            }
        } else {
            result[top1List[0].element] = 3
            val rem1 = sorted.filter { it.value < top1Val }
            if (rem1.isNotEmpty() && rem1[0].value > 0) {
                val top2Val = rem1[0].value
                val top2List = rem1.filter { it.value == top2Val }
                if (top2List.size >= 2) {
                    top2List.forEach { result[it.element] = 2 }
                } else {
                    result[top2List[0].element] = 2
                    val rem2 = rem1.filter { it.value < top2Val }
                    if (rem2.isNotEmpty() && rem2[0].value > 0) {
                        rem2.filter { it.value == rem2[0].value }.forEach { result[it.element] = 1 }
                    }
                }
            }
        }
        return result
    }
}