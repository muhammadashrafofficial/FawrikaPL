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
    val preGwOverallRank: Int? = null,
    val transferHitsCost: Int = 0,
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
    val estimatedRankImpact: Int = 0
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
    val liveOverallRank: Int = 0,
    val baselineOverallRank: Int = 0,
    val isAnchoredToPreGwRank: Boolean = false,
    val rankDelta: Int = 0,
    val liveGwPoints: Int,
    val transferHitsCost: Int,
    val projectedBonusTotal: Int,
    val safetyScore: Int,
    val activeChipLabel: String?,
    val pendingAutoSubsCount: Int,
    val hasAnyLiveMatch: Boolean,
    val playerInsights: Map<Int, LivePlayerBadgeInfo>,
    val grossGwPoints: Int = liveGwPoints + transferHitsCost,
    val rankDeltaPercent: Double = 0.0,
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

object LivePointsEngine {

    private const val LIVE_CACHE_TTL_MS = 5 * 60_000L

    private val transferHitsCache = ConcurrentHashMap<String, TimedValue<Int>>()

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
    ): PreGwContext {
        val hits = fetchTransferHitsCost(managerId, currentGwId)
        return PreGwContext(
            preGwOverallRank = null,
            transferHitsCost = hits,
            sampledPeerPicks = emptyList()
        )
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
        @Suppress("UNUSED_PARAMETER") preGameweekOverallRank: Int? = null,
        transferHitsCost: Int = 0,
        @Suppress("UNUSED_PARAMETER") sampledTierEntries: List<SampledManagerEntry> = emptyList()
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

        val eoByPlayer = computeEffectiveOwnershipMap(players)

        // 3. محاكاة التبديلات التلقائية (Auto-Subs) لتشكيلتك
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

        // 4. التحقق من انتقال شارة الكابتن للنائب إذا لم يشارك الكابتن وانتهت مباراته
        val captainPick = managerPicks.find { it.isCaptain }
        val vicePick = managerPicks.find { it.isViceCaptain }
        val captainPlayer = captainPick?.let { playersById[it.playerId] }
        val vicePlayer = vicePick?.let { playersById[it.playerId] }

        val captainDnp = captainPlayer != null && didNotPlayAndFinished(captainPlayer)
        val vicePlayed = vicePlayer != null && !didNotPlayAndFinished(vicePlayer)
        val effectiveCaptainId = if (captainDnp && vicePlayed) vicePlayer?.id else captainPlayer?.id
        val capMultiplier = if (captainPick != null && captainPick.multiplier >= 3) 3 else 2

        // 5. حساب إجمالي النقاط المباشرة + البونص + اللاعبين المتبقين
        var grossGwPoints = 0
        var projectedBonusTotal = 0
        var playersLeftCount = 0
        var isCaptainLeft = false
        val badgeMap = mutableMapOf<Int, LivePlayerBadgeInfo>()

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

            badgeMap[player.id] = LivePlayerBadgeInfo(
                playerId = player.id,
                baseGwPoints = basePts,
                pendingBonus = pendingBonus,
                effectiveOwnershipPercent = eo,
                isPositiveForRank = isPositive,
                isAutoSubbedOut = isSubOut,
                isAutoSubbedIn = isSubIn,
                estimatedRankImpact = 0
            )
        }

        // خصم تكلفة السالب للحصول على صافي نقاط الجولة الحقيقي
        val validHitsCost = transferHitsCost.coerceAtLeast(0)
        val netLiveGwPoints = grossGwPoints - validHitsCost

        // 6. حساب نقطة الأمان (Safety Score)
        val starterRatio = 11.0 / 15.0
        val weightedFieldScore = players.sumOf { p ->
            val pts = rawPointsOf(p) + (pendingBonusByPlayer[p.id] ?: 0)
            val rawOwn = p.ownership.toDoubleOrNull() ?: 0.0
            val fullEo = eoByPlayer[p.id] ?: rawOwn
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
        val safetyScore = rawGlobalSafety.roundToInt()

        val hasLive = teamStatuses.values.any { it == MatchStatus.LIVE } ||
                fixtures.any { it.started == true && !it.finished && !it.finishedProvisional }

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
            liveGwPoints = netLiveGwPoints,
            transferHitsCost = validHitsCost,
            projectedBonusTotal = projectedBonusTotal,
            safetyScore = safetyScore,
            activeChipLabel = chipDisplay,
            pendingAutoSubsCount = subbedInIds.size,
            hasAnyLiveMatch = hasLive,
            playerInsights = badgeMap,
            grossGwPoints = grossGwPoints
        )
    }

    /**
     * تُترك للتوافق مع الويدجت إن كان يستدعيها.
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