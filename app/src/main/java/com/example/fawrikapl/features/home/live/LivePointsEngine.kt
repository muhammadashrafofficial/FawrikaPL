package com.example.fawrikapl.features.home.live

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.fawrikapl.core.model.FixtureDto
import com.example.fawrikapl.core.model.FixtureStatEntryDto
import com.example.fawrikapl.core.model.GameweekDto
import com.example.fawrikapl.core.model.ManagerDto
import com.example.fawrikapl.core.model.MatchStatus
import com.example.fawrikapl.core.model.PickDto
import com.example.fawrikapl.core.model.PlayerDto
import com.example.fawrikapl.ui.theme.FplCyan
import com.example.fawrikapl.ui.theme.FplDarkBg
import com.example.fawrikapl.ui.theme.FplGreen
import com.example.fawrikapl.ui.theme.FplPink
import com.example.fawrikapl.ui.theme.FplPurple
import com.example.fawrikapl.ui.theme.FplSurface
import com.example.fawrikapl.ui.theme.FplText
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.exp
import kotlin.math.pow
import kotlin.math.roundToInt

data class PreGwContext(
    val preGwOverallRank: Int?,
    val transferHitsCost: Int
)

data class LivePlayerBadgeInfo(
    val playerId: Int,
    val baseGwPoints: Int,
    val pendingBonus: Int,
    val effectiveOwnershipPercent: Double,
    val isPositiveForRank: Boolean,
    val isAutoSubbedOut: Boolean = false,
    val isAutoSubbedIn: Boolean = false
) {
    val totalLivePoints: Int get() = baseGwPoints + pendingBonus
}

data class LiveTeamInsights(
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
    val playerInsights: Map<Int, LivePlayerBadgeInfo>
)

object LivePointsEngine {

    private val preGwRankCache = ConcurrentHashMap<String, Int>()
    private val transferHitsCache = ConcurrentHashMap<String, Int>()

    /**
     * يجلب الترتيب العام عند نهاية الجولة السابقة وتكلفة السالب (Hits) للجولة الحالية بالتوازي
     * مع تخزينهما في الذاكرة المؤقتة طوال الجولة.
     */
    suspend fun fetchPreGwContext(
        managerId: Int,
        currentGwId: Int
    ): PreGwContext = coroutineScope {
        val rankDeferred = async { fetchPreGameweekRank(managerId, currentGwId) }
        val hitsDeferred = async { fetchTransferHitsCost(managerId, currentGwId) }
        PreGwContext(
            preGwOverallRank = rankDeferred.await(),
            transferHitsCost = hitsDeferred.await()
        )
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
                val url = URL("https://fantasy.premierleague.com/api/entry/$managerId/history/")
                val connection = (url.openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    connectTimeout = 8_000
                    readTimeout = 8_000
                    setRequestProperty("User-Agent", "Mozilla/5.0")
                }

                if (connection.responseCode != HttpURLConnection.HTTP_OK) {
                    connection.disconnect()
                    return@withContext null
                }

                val body = connection.inputStream.bufferedReader().use { it.readText() }
                connection.disconnect()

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
        transferHitsCache[cacheKey]?.let { return it }

        return withContext(Dispatchers.IO) {
            try {
                val url = URL("https://fantasy.premierleague.com/api/entry/$managerId/event/$currentGwId/picks/")
                val connection = (url.openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    connectTimeout = 8_000
                    readTimeout = 8_000
                    setRequestProperty("User-Agent", "Mozilla/5.0")
                }

                if (connection.responseCode != HttpURLConnection.HTTP_OK) {
                    connection.disconnect()
                    return@withContext 0
                }

                val body = connection.inputStream.bufferedReader().use { it.readText() }
                connection.disconnect()

                val root = JSONObject(body)
                val entryHistory = root.optJSONObject("entry_history")
                val cost = entryHistory?.optInt("event_transfers_cost", 0)?.coerceAtLeast(0) ?: 0

                if (entryHistory != null) {
                    transferHitsCache[cacheKey] = cost
                }
                cost
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                0
            }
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
        transferHitsCost: Int = 0
    ): LiveTeamInsights? {
        if (managerInfo == null || managerPicks.isEmpty() || players.isEmpty()) return null

        val playersById = players.associateBy { it.id }

        // 1. حساب البونص المتوقع (3, 2, 1) لكل مباراة لم يُعتمد بونصها الرسمي بعد
        val pendingBonusByPlayer = computeAllPendingBonus(fixtures, playersById)

        // 2. حساب نسبة الملكية المؤثرة (EO%) لكل لاعب
        val eoByPlayer = computeEffectiveOwnershipMap(players)

        // 3. تحديد حالة كل فريق (هل انتهت جميع مبارياته في الجولة أم لا)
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

        // 4. محاكاة التبديلات التلقائية (Auto-Subs)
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

        // 6. حساب إجمالي النقاط المباشرة للفريق + البونص + شارات اللاعبين
        var grossGwPoints = 0
        var projectedBonusTotal = 0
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
                isAutoSubbedIn = isSubIn
            )
        }

        // خصم تكلفة السالب للحصول على صافي نقاط الجولة الحقيقي
        val validHitsCost = transferHitsCost.coerceAtLeast(0)
        val netLiveGwPoints = grossGwPoints - validHitsCost

// 7. تثبيت خط الأساس عند نهاية الجولة السابقة إن توفر
        val validPreGwRank = preGameweekOverallRank?.takeIf { it > 0 }
        val isAnchored = validPreGwRank != null
        val baselineRank = validPreGwRank ?: managerInfo.overallRank.coerceAtLeast(1)

        // 8. حساب نقطة الأمان (Safety Score) بوزن 11 لاعب أساسي + الكابتن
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

        val tierSafetyMultiplier = when {
            baselineRank <= 10_000 -> 1.08
            baselineRank <= 50_000 -> 1.06
            baselineRank <= 100_000 -> 1.05
            baselineRank <= 500_000 -> 1.03
            baselineRank <= 1_000_000 -> 1.02
            else -> 1.00
        }
        val safetyScore = (rawGlobalSafety * tierSafetyMultiplier).roundToInt()

        val hasLive = teamStatuses.values.any { it == MatchStatus.LIVE } ||
                fixtures.any { it.started == true && !it.finished && !it.finishedProvisional }

        val startedMatchesCount = fixtures.count { it.started == true || it.finished || it.finishedProvisional }
        val totalMatchesCount = fixtures.size.coerceAtLeast(10)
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

        val chipDisplay = when (activeChip?.lowercase()) {
            "3xc" -> "TRIPLE CAP"
            "bboost" -> "BENCH BOOST"
            "freehit" -> "FREE HIT"
            "wildcard" -> "WILDCARD"
            else -> null
        }

        return LiveTeamInsights(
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
            playerInsights = badgeMap
        )
    }

    private fun estimateLiveRank(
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

@Composable
fun LiveRankHeaderCard(
    insights: LiveTeamInsights,
    gwId: Int,
    modifier: Modifier = Modifier
) {
    val isRankUp = insights.rankDelta >= 0
    val deltaColor = if (isRankUp) FplGreen else FplPink
    val arrowSymbol = if (isRankUp) "▲" else "▼"
    val formattedRank = String.format(Locale.US, "%,d", insights.liveOverallRank)
    val formattedDelta = String.format(Locale.US, "%,d", kotlin.math.abs(insights.rankDelta))
    val baselineSuffix = if (insights.isAnchoredToPreGwRank && gwId > 1) " vs GW${gwId - 1}" else ""

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        FplPurple.copy(alpha = 0.85f),
                        FplSurface,
                        FplDarkBg
                    )
                )
            )
            .border(
                width = 1.dp,
                color = if (insights.hasAnyLiveMatch) FplGreen.copy(alpha = 0.5f) else FplCyan.copy(alpha = 0.3f),
                shape = RoundedCornerShape(22.dp)
            )
            .padding(14.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                // 1. الترتيب العام اللحظي
                Column(modifier = Modifier.weight(1.3f)) {
                    Text(
                        text = "LIVE OVERALL RANK",
                        color = FplText.copy(alpha = 0.65f),
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 0.5.sp
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = formattedRank,
                        color = FplText,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Black,
                        maxLines = 1
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(deltaColor.copy(alpha = 0.16f))
                            .border(0.7.dp, deltaColor.copy(alpha = 0.5f), RoundedCornerShape(6.dp))
                            .padding(horizontal = 7.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = if (insights.rankDelta == 0) "• No change" else "$arrowSymbol ${if (isRankUp) "+" else "-"}$formattedDelta$baselineSuffix",
                            color = deltaColor,
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1
                        )
                    }
                }

                // 2. صافي نقاط الجولة بالبونص والسالب
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "GW$gwId POINTS",
                        color = FplText.copy(alpha = 0.65f),
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 0.5.sp
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text(
                            text = "${insights.liveGwPoints}",
                            color = FplGreen,
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Black
                        )
                        Spacer(modifier = Modifier.width(3.dp))
                        Text(
                            text = "PTS",
                            color = FplGreen.copy(alpha = 0.8f),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier.padding(bottom = 3.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    val pointsSubtitle = buildString {
                        if (insights.projectedBonusTotal > 0) {
                            append("+${insights.projectedBonusTotal} bonus")
                        } else {
                            append("Includes subs")
                        }
                        if (insights.transferHitsCost > 0) {
                            append(" (-${insights.transferHitsCost})")
                        }
                    }
                    Text(
                        text = pointsSubtitle,
                        color = if (insights.transferHitsCost > 0) FplPink else FplCyan,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                // 3. نقطة الأمان المعايرة للشريحة (Tier-Adjusted Safety Score)
                Column(modifier = Modifier.weight(0.95f)) {
                    Text(
                        text = "SAFETY SCORE",
                        color = FplText.copy(alpha = 0.65f),
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 0.5.sp
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text(
                            text = "${insights.safetyScore}",
                            color = FplText,
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Black
                        )
                        Spacer(modifier = Modifier.width(3.dp))
                        Text(
                            text = "PTS",
                            color = FplText.copy(alpha = 0.65f),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier.padding(bottom = 3.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    val margin = insights.liveGwPoints - insights.safetyScore
                    Text(
                        text = if (margin >= 0) "+$margin above safety" else "$margin vs safety",
                        color = if (margin >= 0) FplGreen.copy(alpha = 0.85f) else FplPink,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            // شريط الحالة السفلي
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(FplDarkBg.copy(alpha = 0.75f))
                        .border(0.8.dp, FplGreen.copy(alpha = 0.35f), CircleShape)
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Bolt,
                        contentDescription = null,
                        tint = FplGreen,
                        modifier = Modifier.size(13.dp)
                    )
                    Text(
                        text = "CHIP: ${insights.activeChipLabel ?: "NONE"}",
                        color = if (insights.activeChipLabel != null) FplGreen else FplText.copy(alpha = 0.75f),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }

                Row(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(FplDarkBg.copy(alpha = 0.75f))
                        .border(
                            0.8.dp,
                            if (insights.pendingAutoSubsCount > 0) Color(0xFFFFB703).copy(alpha = 0.6f)
                            else FplText.copy(alpha = 0.15f),
                            CircleShape
                        )
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Sync,
                        contentDescription = null,
                        tint = if (insights.pendingAutoSubsCount > 0) Color(0xFFFFB703) else FplCyan,
                        modifier = Modifier.size(13.dp)
                    )
                    Text(
                        text = "AUTO-SUBS: ${insights.pendingAutoSubsCount} ACTIVE",
                        color = if (insights.pendingAutoSubsCount > 0) Color(0xFFFFB703) else FplText.copy(alpha = 0.75f),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }
        }
    }
}