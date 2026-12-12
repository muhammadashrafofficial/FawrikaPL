package com.example.fawrikapl.features.hub.leagues

import android.content.Context
import com.example.fawrikapl.core.data.FplRepository
import com.example.fawrikapl.core.model.LeagueStandingEntryDto
import com.example.fawrikapl.core.model.MatchStatus
import com.example.fawrikapl.core.model.PickDto
import com.example.fawrikapl.core.model.PlayerDto
import java.net.HttpURLConnection
import java.net.URL
import java.util.Collections
import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

data class ManagerLiveGwResult(
    val netGwPoints: Int,
    val grossGwPoints: Int,
    val transferHitsCost: Int,
    val gwTransfersCount: Int,
    val playersLeftCount: Int,
    val activeChip: String?
)

data class LeagueGwCalculationOutcome(
    val entries: List<LeagueStandingEntryDto>,
    val isLiveCalculated: Boolean,
    val skippedReason: String? = null
)

private data class CachedManagerGwPicks(
    val activeChip: String?,
    val transferHitsCost: Int,
    val gwTransfersCount: Int,
    val picks: List<PickDto>
)

private data class LiveElementSnapshot(
    val minutes: Int,
    val totalPoints: Int,
    val officialBonus: Int
)

private data class BpsStatEntry(
    val elementId: Int,
    val value: Int
)

private data class LiveFixtureSnapshot(
    val teamH: Int,
    val teamA: Int,
    val started: Boolean,
    val finished: Boolean,
    val finishedProvisional: Boolean,
    val hasConfirmedBonus: Boolean,
    val officialBonusByPlayer: Map<Int, Int>,
    val bpsEntries: List<BpsStatEntry>
)

private class LiveElementsCacheEntry(
    val data: Map<Int, LiveElementSnapshot>,
    val timestampMs: Long = System.currentTimeMillis()
) {
    fun isValid(ttlMs: Long): Boolean = System.currentTimeMillis() - timestampMs < ttlMs
}

private class FixturesCacheEntry(
    val data: List<LiveFixtureSnapshot>,
    val timestampMs: Long = System.currentTimeMillis()
) {
    fun isValid(ttlMs: Long): Boolean = System.currentTimeMillis() - timestampMs < ttlMs
}

object LeagueLiveGwEngine {

    /** الحد الأقصى لعدد أعضاء الدوري لحساب التشكيلات الحية التفصيلية لحماية الشبكة والذاكرة */
    const val MAX_LIVE_CALC_MANAGERS = 1000

    /** عدد الطلبات المتزامنة المسموح بها لتجنب HTTP 429 من خوادم FPL */
    private const val MAX_CONCURRENT_REQUESTS = 5

    /** مدة صلاحية كاش النقاط الحية والمباريات (45 ثانية) */
    private const val LIVE_FEED_TTL_MS = 45_000L

    /** الحد الأقصى لتخزين تشكيلات المديرين في الذاكرة (LRU) */
    private const val MAX_PICKS_CACHE_SIZE = 2500

    private val picksCache: MutableMap<String, CachedManagerGwPicks> =
        Collections.synchronizedMap(
            object : LinkedHashMap<String, CachedManagerGwPicks>(256, 0.75f, true) {
                override fun removeEldestEntry(
                    eldest: MutableMap.MutableEntry<String, CachedManagerGwPicks>?
                ): Boolean = size > MAX_PICKS_CACHE_SIZE
            }
        )

    private val liveElementsCache = ConcurrentHashMap<Int, LiveElementsCacheEntry>()
    private val fixturesCache = ConcurrentHashMap<Int, FixturesCacheEntry>()

    private val liveFetchMutex = Mutex()
    private val fixturesFetchMutex = Mutex()
    private val networkSemaphore = Semaphore(MAX_CONCURRENT_REQUESTS)

    /**
     * يحسب ترتيب الأسبوع الدقيق للدوري بالكامل مع الكاش والحماية من الضغط العالي.
     */
    suspend fun calculateLeagueGwStandings(
        context: Context,
        rawEntries: List<LeagueStandingEntryDto>,
        gwId: Int,
        players: List<PlayerDto> = emptyList(),
        teamStatuses: Map<Int, MatchStatus> = emptyMap(),
        forceLiveRefresh: Boolean = false
    ): LeagueGwCalculationOutcome {
        if (rawEntries.isEmpty()) {
            return LeagueGwCalculationOutcome(entries = emptyList(), isLiveCalculated = false)
        }

        if (gwId <= 0) {
            return LeagueGwCalculationOutcome(
                entries = sortAndRankEntries(rawEntries),
                isLiveCalculated = false
            )
        }

        // حماية الدوريات العملاقة من إرسال مئات الطلبات
        if (rawEntries.size > MAX_LIVE_CALC_MANAGERS) {
            return LeagueGwCalculationOutcome(
                entries = sortAndRankEntries(rawEntries),
                isLiveCalculated = false,
                skippedReason = "Large league (${rawEntries.size} managers): using official GW scores"
            )
        }

        val resolvedPlayers = players.ifEmpty {
            FplRepository(context).getCachedBootstrap()?.first.orEmpty()
        }
        val playersById = resolvedPlayers.associateBy { it.id }

        // جلب النقاط الحية والمباريات بطلبين فقط لكامل الدوري
        val (liveMap, fixtures) = coroutineScope {
            val liveDef = async { getLiveElements(gwId, forceLiveRefresh) }
            val fixDef = async { getGwFixtures(gwId, forceLiveRefresh) }
            Pair(liveDef.await(), fixDef.await())
        }

        // إذا تعذر جلب بيانات اللاعبين الأساسية أو اللايف، نعتمد الترتيب الاحتياطي بدون خطأ
        if (playersById.isEmpty() && liveMap.isEmpty()) {
            return LeagueGwCalculationOutcome(
                entries = sortAndRankEntries(rawEntries),
                isLiveCalculated = false
            )
        }

        val pendingBonusByPlayer = computeAllPendingBonus(fixtures, liveMap, playersById)
        val teamAllFinished = computeTeamFinishedMap(fixtures, teamStatuses)

        // جلب تشكيلات أعضاء الدوري بالتوازي المنضبط (5 طلبات كحد أقصى) + كاش دائم للجولة
        val computedEntries = coroutineScope {
            rawEntries.map { entry ->
                async {
                    runCatching {
                        val picksData = getOrFetchManagerPicks(entry.entryId, gwId)
                        if (picksData == null || picksData.picks.isEmpty()) {
                            entry
                        } else {
                            val result = evaluateManagerScore(
                                picksData = picksData,
                                playersById = playersById,
                                liveMap = liveMap,
                                pendingBonusByPlayer = pendingBonusByPlayer,
                                teamAllFinished = teamAllFinished
                            )
                            val delta = result.netGwPoints - entry.eventPoints
                            entry.copy(
                                eventPoints = result.netGwPoints,
                                totalPoints = entry.totalPoints + delta,
                                transferHitsCost = result.transferHitsCost,
                                gwTransfersCount = result.gwTransfersCount,
                                playersLeftCount = result.playersLeftCount,
                                activeChip = result.activeChip,
                                isLiveCalculated = true
                            )
                        }
                    }.getOrElse { entry }
                }
            }.awaitAll()
        }

        val anyLiveCalculated = computedEntries.any { it.isLiveCalculated }
        return LeagueGwCalculationOutcome(
            entries = sortAndRankEntries(computedEntries),
            isLiveCalculated = anyLiveCalculated
        )
    }

    /**
     * يحسب نقاط مدير واحد بنفس معادلة الدوري لضمان التطابق الكامل في نافذة التشكيلة.
     */
    suspend fun calculateSingleManagerLiveScore(
        context: Context,
        managerId: Int,
        gwId: Int,
        players: List<PlayerDto> = emptyList(),
        teamStatuses: Map<Int, MatchStatus> = emptyMap(),
        preloadedPicks: List<PickDto> = emptyList(),
        preloadedActiveChip: String? = null
    ): ManagerLiveGwResult? {
        if (managerId <= 0 || gwId <= 0) return null

        val resolvedPlayers = players.ifEmpty {
            FplRepository(context).getCachedBootstrap()?.first.orEmpty()
        }
        val playersById = resolvedPlayers.associateBy { it.id }

        val (liveMap, fixtures, cachedOrFetchedPicks) = coroutineScope {
            val liveDef = async { getLiveElements(gwId, forceRefresh = false) }
            val fixDef = async { getGwFixtures(gwId, forceRefresh = false) }
            val picksDef = async { getOrFetchManagerPicks(managerId, gwId) }
            Triple(liveDef.await(), fixDef.await(), picksDef.await())
        }

        val effectivePicksData = cachedOrFetchedPicks ?: if (preloadedPicks.isNotEmpty()) {
            CachedManagerGwPicks(
                activeChip = preloadedActiveChip,
                transferHitsCost = 0,
                gwTransfersCount = 0,
                picks = preloadedPicks
            )
        } else {
            return null
        }

        val pendingBonusByPlayer = computeAllPendingBonus(fixtures, liveMap, playersById)
        val teamAllFinished = computeTeamFinishedMap(fixtures, teamStatuses)

        return evaluateManagerScore(
            picksData = effectivePicksData,
            playersById = playersById,
            liveMap = liveMap,
            pendingBonusByPlayer = pendingBonusByPlayer,
            teamAllFinished = teamAllFinished
        )
    }

    private fun sortAndRankEntries(entries: List<LeagueStandingEntryDto>): List<LeagueStandingEntryDto> {
        val sorted = entries.sortedWith(
            compareByDescending<LeagueStandingEntryDto> { it.eventPoints }
                .thenBy { it.gwTransfersCount }
                .thenByDescending { it.totalPoints }
        )

        var currentRank = 0
        var prevKey: Triple<Int, Int, Int>? = null
        return sorted.mapIndexed { index, entry ->
            val key = Triple(entry.eventPoints, entry.gwTransfersCount, entry.totalPoints)
            if (key != prevKey) {
                currentRank = index + 1
                prevKey = key
            }
            entry.copy(rank = currentRank)
        }
    }

    private fun evaluateManagerScore(
        picksData: CachedManagerGwPicks,
        playersById: Map<Int, PlayerDto>,
        liveMap: Map<Int, LiveElementSnapshot>,
        pendingBonusByPlayer: Map<Int, Int>,
        teamAllFinished: Map<Int, Boolean>
    ): ManagerLiveGwResult {
        val picks = picksData.picks
        val activeChip = picksData.activeChip
        val isBenchBoost = activeChip.equals("bboost", ignoreCase = true) ||
                picks.count { it.multiplier > 0 } > 11

        fun rawPointsOf(playerId: Int): Int {
            return liveMap[playerId]?.totalPoints ?: playersById[playerId]?.gwPoints ?: 0
        }

        fun didNotPlayAndFinished(playerId: Int): Boolean {
            val player = playersById[playerId] ?: return false
            val finished = teamAllFinished[player.teamId] == true
            if (!finished) return false
            val liveSnap = liveMap[playerId]
            return when {
                liveSnap != null -> liveSnap.minutes == 0
                player.gwMinutesKnown -> player.gwMinutes == 0
                else -> rawPointsOf(playerId) == 0 && (pendingBonusByPlayer[playerId] ?: 0) == 0
            }
        }

        val starters = picks.filter { it.pitchPosition <= 11 }.sortedBy { it.pitchPosition }
        val bench = picks.filter { it.pitchPosition > 11 }.sortedBy { it.pitchPosition }

        val subbedOutIds = mutableSetOf<Int>()
        val subbedInIds = mutableSetOf<Int>()

        if (!isBenchBoost && playersById.isNotEmpty()) {
            val activeStarters = starters.mapNotNull { playersById[it.playerId] }.toMutableList()
            val availableBench = bench.mapNotNull { playersById[it.playerId] }
                .filter { !didNotPlayAndFinished(it.id) }
                .toMutableList()

            for (pick in starters) {
                val starterPlayer = playersById[pick.playerId] ?: continue
                if (!didNotPlayAndFinished(starterPlayer.id)) continue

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

        val captainPick = picks.find { it.isCaptain }
        val vicePick = picks.find { it.isViceCaptain }
        val captainDnp = captainPick != null && didNotPlayAndFinished(captainPick.playerId)
        val vicePlayed = vicePick != null && !didNotPlayAndFinished(vicePick.playerId)

        val effectiveCaptainId = if (captainDnp && vicePlayed) {
            vicePick?.playerId
        } else {
            captainPick?.playerId
        }
        val capMultiplier = when {
            activeChip.equals("3xc", ignoreCase = true) -> 3
            captainPick != null && captainPick.multiplier >= 3 -> 3
            else -> 2
        }

        var grossPoints = 0
        var playersLeft = 0

        for (pick in picks) {
            val player = playersById[pick.playerId]
            val isStarter = pick.pitchPosition <= 11
            val isSubOut = pick.playerId in subbedOutIds
            val isSubIn = pick.playerId in subbedInIds

            val isActiveForPoints = when {
                playersById.isEmpty() -> pick.multiplier > 0
                isBenchBoost -> true
                isStarter -> !isSubOut
                else -> isSubIn
            }

            if (isActiveForPoints && player != null && teamAllFinished[player.teamId] != true) {
                playersLeft++
            }

            val mult = when {
                !isActiveForPoints -> 0
                playersById.isEmpty() -> pick.multiplier
                pick.playerId == effectiveCaptainId -> capMultiplier
                else -> 1
            }

            if (mult > 0) {
                val basePts = rawPointsOf(pick.playerId)
                val pendingBonus = pendingBonusByPlayer[pick.playerId] ?: 0
                grossPoints += (basePts + pendingBonus) * mult
            }
        }

        val hits = picksData.transferHitsCost.coerceAtLeast(0)
        val netPoints = grossPoints - hits

        return ManagerLiveGwResult(
            netGwPoints = netPoints,
            grossGwPoints = grossPoints,
            transferHitsCost = hits,
            gwTransfersCount = picksData.gwTransfersCount,
            playersLeftCount = playersLeft,
            activeChip = activeChip
        )
    }

    private suspend fun getOrFetchManagerPicks(
        managerId: Int,
        gwId: Int
    ): CachedManagerGwPicks? {
        if (managerId <= 0 || gwId <= 0) return null
        val key = "${managerId}_$gwId"
        picksCache[key]?.let { return it }

        return networkSemaphore.withPermit {
            picksCache[key]?.let { return@withPermit it }
            val fetched = fetchManagerPicksFromApi(managerId, gwId)
            if (fetched != null && fetched.picks.isNotEmpty()) {
                picksCache[key] = fetched
            }
            fetched
        }
    }

    private suspend fun fetchManagerPicksFromApi(
        managerId: Int,
        gwId: Int
    ): CachedManagerGwPicks? = withContext(Dispatchers.IO) {
        val body = httpGetWithRetry(
            "https://fantasy.premierleague.com/api/entry/$managerId/event/$gwId/picks/"
        ) ?: return@withContext null

        try {
            val root = JSONObject(body)
            val activeChip = if (root.isNull("active_chip")) {
                null
            } else {
                root.optString("active_chip", "").takeIf { it.isNotBlank() && it != "null" }
            }

            val historyObj = root.optJSONObject("entry_history")
            val hitsCost = historyObj?.optInt("event_transfers_cost", 0)?.coerceAtLeast(0) ?: 0
            val transfersCount = historyObj?.optInt("event_transfers", 0)?.coerceAtLeast(0) ?: 0

            val picksArr = root.optJSONArray("picks") ?: return@withContext null
            val picksList = ArrayList<PickDto>(picksArr.length())
            for (i in 0 until picksArr.length()) {
                val item = picksArr.optJSONObject(i) ?: continue
                val element = item.optInt("element", -1)
                if (element <= 0) continue
                picksList.add(
                    PickDto(
                        playerId = element,
                        pitchPosition = item.optInt("position", i + 1),
                        multiplier = item.optInt("multiplier", 1),
                        isCaptain = item.optBoolean("is_captain", false),
                        isViceCaptain = item.optBoolean("is_vice_captain", false)
                    )
                )
            }

            CachedManagerGwPicks(
                activeChip = activeChip,
                transferHitsCost = hitsCost,
                gwTransfersCount = transfersCount,
                picks = picksList
            )
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            null
        }
    }

    private suspend fun getLiveElements(
        gwId: Int,
        forceRefresh: Boolean
    ): Map<Int, LiveElementSnapshot> {
        if (!forceRefresh) {
            liveElementsCache[gwId]?.takeIf { it.isValid(LIVE_FEED_TTL_MS) }?.let { return it.data }
        }

        return liveFetchMutex.withLock {
            if (!forceRefresh) {
                liveElementsCache[gwId]?.takeIf { it.isValid(LIVE_FEED_TTL_MS) }?.let { return@withLock it.data }
            }

            val parsed = withContext(Dispatchers.IO) {
                val body = httpGetWithRetry("https://fantasy.premierleague.com/api/event/$gwId/live/")
                    ?: return@withContext null
                try {
                    val root = JSONObject(body)
                    val elements = root.optJSONArray("elements") ?: return@withContext emptyMap()
                    val map = HashMap<Int, LiveElementSnapshot>(elements.length())
                    for (i in 0 until elements.length()) {
                        val el = elements.optJSONObject(i) ?: continue
                        val id = el.optInt("id", -1)
                        if (id <= 0) continue
                        val stats = el.optJSONObject("stats")
                        map[id] = LiveElementSnapshot(
                            minutes = stats?.optInt("minutes", 0) ?: 0,
                            totalPoints = stats?.optInt("total_points", 0) ?: 0,
                            officialBonus = stats?.optInt("bonus", 0) ?: 0
                        )
                    }
                    map
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Exception) {
                    null
                }
            }

            if (parsed != null) {
                liveElementsCache[gwId] = LiveElementsCacheEntry(parsed)
                parsed
            } else {
                liveElementsCache[gwId]?.data ?: emptyMap()
            }
        }
    }

    private suspend fun getGwFixtures(
        gwId: Int,
        forceRefresh: Boolean
    ): List<LiveFixtureSnapshot> {
        if (!forceRefresh) {
            fixturesCache[gwId]?.takeIf { it.isValid(LIVE_FEED_TTL_MS) }?.let { return it.data }
        }

        return fixturesFetchMutex.withLock {
            if (!forceRefresh) {
                fixturesCache[gwId]?.takeIf { it.isValid(LIVE_FEED_TTL_MS) }?.let { return@withLock it.data }
            }

            val parsed = withContext(Dispatchers.IO) {
                val body = httpGetWithRetry("https://fantasy.premierleague.com/api/fixtures/?event=$gwId")
                    ?: return@withContext null
                try {
                    val arr = JSONArray(body)
                    val list = ArrayList<LiveFixtureSnapshot>(arr.length())
                    for (i in 0 until arr.length()) {
                        val obj = arr.optJSONObject(i) ?: continue
                        val teamH = obj.optInt("team_h", -1)
                        val teamA = obj.optInt("team_a", -1)
                        if (teamH <= 0 || teamA <= 0) continue

                        val started = obj.optBoolean("started", false)
                        val finished = obj.optBoolean("finished", false)
                        val finishedProv = obj.optBoolean("finished_provisional", false)

                        val officialBonus = mutableMapOf<Int, Int>()
                        val bpsList = mutableListOf<BpsStatEntry>()

                        val statsArr = obj.optJSONArray("stats")
                        if (statsArr != null) {
                            for (j in 0 until statsArr.length()) {
                                val st = statsArr.optJSONObject(j) ?: continue
                                when (st.optString("identifier", "")) {
                                    "bonus" -> {
                                        extractStatEntries(st).forEach { entry ->
                                            officialBonus[entry.elementId] = entry.value
                                        }
                                    }
                                    "bps" -> {
                                        bpsList.addAll(extractStatEntries(st))
                                    }
                                }
                            }
                        }

                        list.add(
                            LiveFixtureSnapshot(
                                teamH = teamH,
                                teamA = teamA,
                                started = started,
                                finished = finished,
                                finishedProvisional = finishedProv,
                                hasConfirmedBonus = finished && officialBonus.isNotEmpty(),
                                officialBonusByPlayer = officialBonus,
                                bpsEntries = bpsList
                            )
                        )
                    }
                    list
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Exception) {
                    null
                }
            }

            if (parsed != null) {
                fixturesCache[gwId] = FixturesCacheEntry(parsed)
                parsed
            } else {
                fixturesCache[gwId]?.data ?: emptyList()
            }
        }
    }

    private fun extractStatEntries(statGroup: JSONObject): List<BpsStatEntry> {
        val result = mutableListOf<BpsStatEntry>()
        listOf("h", "a").forEach { side ->
            val arr = statGroup.optJSONArray(side) ?: return@forEach
            for (k in 0 until arr.length()) {
                val item = arr.optJSONObject(k) ?: continue
                val el = item.optInt("element", -1)
                if (el > 0) {
                    result.add(BpsStatEntry(elementId = el, value = item.optInt("value", 0)))
                }
            }
        }
        return result
    }

    private fun computeTeamFinishedMap(
        fixtures: List<LiveFixtureSnapshot>,
        fallbackStatuses: Map<Int, MatchStatus>
    ): Map<Int, Boolean> {
        if (fixtures.isEmpty()) {
            return fallbackStatuses.mapValues { (_, status) -> status == MatchStatus.FINISHED }
        }
        val map = mutableMapOf<Int, Boolean>()
        val allTeams = fixtures.flatMap { listOf(it.teamH, it.teamA) }.distinct()
        for (tId in allTeams) {
            val teamFix = fixtures.filter { it.teamH == tId || it.teamA == tId }
            map[tId] = teamFix.isNotEmpty() && teamFix.all { it.finished || it.finishedProvisional }
        }
        return map
    }

    private fun computeAllPendingBonus(
        fixtures: List<LiveFixtureSnapshot>,
        liveMap: Map<Int, LiveElementSnapshot>,
        playersById: Map<Int, PlayerDto>
    ): Map<Int, Int> {
        val result = mutableMapOf<Int, Int>()
        for (fixture in fixtures) {
            if (!fixture.started && !fixture.finished && !fixture.finishedProvisional) continue

            val matchBonusMap = if (fixture.hasConfirmedBonus) {
                fixture.officialBonusByPlayer
            } else {
                projectBonusFromBps(fixture.bpsEntries)
            }

            matchBonusMap.forEach { (playerId, bonusPts) ->
                val alreadyInGw = liveMap[playerId]?.officialBonus
                    ?: playersById[playerId]?.gwBonus
                    ?: 0
                val pending = (bonusPts - alreadyInGw).coerceAtLeast(0)
                if (pending > 0) {
                    result[playerId] = (result[playerId] ?: 0) + pending
                }
            }
        }
        return result
    }

    private fun projectBonusFromBps(bpsEntries: List<BpsStatEntry>): Map<Int, Int> {
        if (bpsEntries.isEmpty()) return emptyMap()
        val sorted = bpsEntries.sortedByDescending { it.value }
        val result = mutableMapOf<Int, Int>()

        val top1Val = sorted[0].value
        if (top1Val <= 0) return result
        val top1List = sorted.filter { it.value == top1Val }

        if (top1List.size >= 3) {
            top1List.forEach { result[it.elementId] = 3 }
        } else if (top1List.size == 2) {
            top1List.forEach { result[it.elementId] = 3 }
            val rem = sorted.filter { it.value < top1Val }
            if (rem.isNotEmpty() && rem[0].value > 0) {
                rem.filter { it.value == rem[0].value }.forEach { result[it.elementId] = 1 }
            }
        } else {
            result[top1List[0].elementId] = 3
            val rem1 = sorted.filter { it.value < top1Val }
            if (rem1.isNotEmpty() && rem1[0].value > 0) {
                val top2Val = rem1[0].value
                val top2List = rem1.filter { it.value == top2Val }
                if (top2List.size >= 2) {
                    top2List.forEach { result[it.elementId] = 2 }
                } else {
                    result[top2List[0].elementId] = 2
                    val rem2 = rem1.filter { it.value < top2Val }
                    if (rem2.isNotEmpty() && rem2[0].value > 0) {
                        rem2.filter { it.value == rem2[0].value }.forEach { result[it.elementId] = 1 }
                    }
                }
            }
        }
        return result
    }

    private suspend fun httpGetWithRetry(
        urlStr: String,
        attempts: Int = 3,
        timeoutMs: Int = 8_000
    ): String? {
        repeat(attempts) { attempt ->
            var connection: HttpURLConnection? = null
            try {
                val url = URL(urlStr)
                connection = (url.openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    connectTimeout = timeoutMs
                    readTimeout = timeoutMs
                    setRequestProperty("User-Agent", "Mozilla/5.0")
                }
                val code = connection.responseCode
                if (code == HttpURLConnection.HTTP_OK) {
                    return connection.inputStream.bufferedReader().use { it.readText() }
                }
                if (code in 400..499 && code != 429) {
                    return null
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                // تجاهل لإعادة المحاولة مع تراجع تدريجي
            } finally {
                connection?.disconnect()
            }
            if (attempt < attempts - 1) {
                delay(450L * (attempt + 1))
            }
        }
        return null
    }
}