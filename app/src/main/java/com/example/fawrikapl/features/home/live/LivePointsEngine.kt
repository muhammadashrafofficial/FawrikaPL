package com.example.fawrikapl.features.home.live

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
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
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.pow
import kotlin.math.roundToInt
import androidx.compose.material3.HorizontalDivider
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
    val playerInsights: Map<Int, LivePlayerBadgeInfo>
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
     * وجلب تشكيلات 20 فريقاً منهم بالتوازي لحساب الوسيط الفعلي لنقاطهم الصافية.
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

                // اختيار 20 فريقاً موزعين بالتساوي عبر الصفحة المكونة من 50 فريقاً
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

        // خصم تكلفة السالب للحصول على صافي نقاط الجولة الحقيقي
        val validHitsCost = transferHitsCost.coerceAtLeast(0)
        val netLiveGwPoints = grossGwPoints - validHitsCost

        // 8. حساب نقطة الأمان (Safety Score) من الوسيط الفعلي لعينة شريحة الترتيب
        val effectiveSample = sampledTierEntries.ifEmpty {
            currentGw?.id?.let { latestSampleByGw[it] }.orEmpty()
        }

        val sampledMedianSafety: Int? = if (effectiveSample.size >= 5) {
            val netScores = effectiveSample.map { peer ->
                computePeerLiveNetPoints(
                    peer = peer,
                    playersById = playersById,
                    pendingBonusByPlayer = pendingBonusByPlayer,
                    rawPointsOf = ::rawPointsOf,
                    didNotPlayAndFinished = ::didNotPlayAndFinished
                )
            }.sorted()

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
            playerInsights = badgeMap
        )
    }

    /**
     * يحسب صافي النقاط المباشرة لكل فريق في عينة الشريحة شاملاً التبديلات التلقائية والكابتن والبونص والسالب.
     */
    private fun computePeerLiveNetPoints(
        peer: SampledManagerEntry,
        playersById: Map<Int, PlayerDto>,
        pendingBonusByPlayer: Map<Int, Int>,
        rawPointsOf: (PlayerDto) -> Int,
        didNotPlayAndFinished: (PlayerDto) -> Boolean
    ): Int {
        if (peer.picks.isEmpty()) return peer.fallbackEventTotal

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
        for (pick in peer.picks) {
            val player = playersById[pick.playerId] ?: continue
            val isStarter = pick.pitchPosition <= 11
            val isActive = when {
                isBenchBoost -> true
                isStarter -> player.id !in subbedOutIds
                else -> player.id in subbedInIds
            }
            if (!isActive) continue

            val mult = if (player.id == effectiveCaptainId) capMultiplier else 1
            val pts = rawPointsOf(player) + (pendingBonusByPlayer[player.id] ?: 0)
            grossPts += pts * mult
        }

        return grossPts - peer.transferHitsCost.coerceAtLeast(0)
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
    val formattedDelta = String.format(Locale.US, "%,d", abs(insights.rankDelta))

    val safety = insights.safetyScore.coerceAtLeast(0)
    val userPts = insights.liveGwPoints.coerceAtLeast(0)
    val margin = insights.liveGwPoints - insights.safetyScore
    val isAboveSafety = margin >= 0
    val safetyStatusColor = if (isAboveSafety) FplGreen else FplPink

    val pointsSubtitle = buildString {
        if (insights.projectedBonusTotal > 0) {
            append("+${insights.projectedBonusTotal} bonus")
        } else {
            append("Subs")
        }
        if (insights.transferHitsCost > 0) {
            append(" (-${insights.transferHitsCost})")
        }
    }
    val pointsSubColor = if (insights.transferHitsCost > 0) FplPink else FplCyan

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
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
                shape = RoundedCornerShape(18.dp)
            )
            .padding(horizontal = 12.dp, vertical = 10.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            // 1. الصف العلوي المدمج: الترتيب العام (يسار) مقابل نقاط الجولة (يمين)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1.3f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "LIVE OVERALL RANK",
                            color = FplText.copy(alpha = 0.65f),
                            fontSize = 9.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 0.5.sp
                        )
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(deltaColor.copy(alpha = 0.16f))
                                .border(0.7.dp, deltaColor.copy(alpha = 0.5f), RoundedCornerShape(6.dp))
                                .padding(horizontal = 6.dp, vertical = 1.5.dp)
                        ) {
                            Text(
                                text = if (insights.rankDelta == 0) "• 0" else "$arrowSymbol ${if (isRankUp) "+" else "-"}$formattedDelta",
                                color = deltaColor,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = formattedRank,
                        color = FplText,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Black,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.End
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "GW$gwId POINTS",
                            color = FplText.copy(alpha = 0.65f),
                            fontSize = 9.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 0.5.sp
                        )
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(pointsSubColor.copy(alpha = 0.14f))
                                .border(0.7.dp, pointsSubColor.copy(alpha = 0.45f), RoundedCornerShape(6.dp))
                                .padding(horizontal = 6.dp, vertical = 1.5.dp)
                        ) {
                            Text(
                                text = pointsSubtitle,
                                color = pointsSubColor,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(2.dp))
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
                            color = FplGreen.copy(alpha = 0.85f),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier.padding(bottom = 3.dp)
                        )
                    }
                }
            }

            HorizontalDivider(
                thickness = 0.8.dp,
                color = FplText.copy(alpha = 0.1f)
            )

            // 2. شريط قياس الأمان (Safety Score Gauge) بدون سطر تكرار سفلي
            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "SAFETY: $safety PTS",
                        color = FplText.copy(alpha = 0.9f),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 0.4.sp
                    )

                    Text(
                        text = if (isAboveSafety) "+$margin ABOVE SAFETY" else "${abs(margin)} BELOW SAFETY",
                        color = safetyStatusColor,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 0.3.sp
                    )
                }

                BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                    val trackWidth = maxWidth
                    val scaleMax = maxOf(
                        (safety * 1.42f).toInt(),
                        (userPts * 1.18f).toInt(),
                        10
                    ).toFloat()
                    val safetyFraction = (safety / scaleMax).coerceIn(0.08f, 0.90f)
                    val userFraction = (userPts / scaleMax).coerceIn(0.03f, 0.96f)

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(14.dp),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        // المسار الخلفي
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(CircleShape)
                                .background(FplText.copy(alpha = 0.12f))
                        )

                        // شريط نقاطك الحالي
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(userFraction)
                                .height(6.dp)
                                .clip(CircleShape)
                                .background(
                                    Brush.horizontalGradient(
                                        colors = listOf(
                                            safetyStatusColor.copy(alpha = 0.65f),
                                            safetyStatusColor
                                        )
                                    )
                                )
                        )

                        // علامة خط الأمان (Safety Threshold Tick)
                        val safetyOffsetX = (trackWidth * safetyFraction - 1.25.dp)
                            .coerceIn(0.dp, trackWidth - 2.5.dp)
                        Box(
                            modifier = Modifier
                                .offset(x = safetyOffsetX)
                                .width(2.5.dp)
                                .height(13.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(FplCyan)
                        )

                        // مؤشر نقاطك الدائري
                        val dotOffsetX = (trackWidth * userFraction - 5.dp)
                            .coerceIn(0.dp, trackWidth - 10.dp)
                        Box(
                            modifier = Modifier
                                .offset(x = dotOffsetX)
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(safetyStatusColor)
                                .border(1.5.dp, FplDarkBg, CircleShape)
                        )
                    }
                }
            }

            // 3. شريط الحالة السفلي الموحد (الخاصية | التبديلات | المتبقي)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(FplDarkBg.copy(alpha = 0.72f))
                    .border(0.8.dp, FplText.copy(alpha = 0.1f), RoundedCornerShape(10.dp))
                    .padding(vertical = 5.dp, horizontal = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Bolt,
                        contentDescription = null,
                        tint = FplGreen,
                        modifier = Modifier.size(11.dp)
                    )
                    Spacer(modifier = Modifier.width(3.dp))
                    Text(
                        text = "CHIP: ${insights.activeChipLabel ?: "NONE"}",
                        color = if (insights.activeChipLabel != null) FplGreen else FplText.copy(alpha = 0.78f),
                        fontSize = 9.sp,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Box(
                    modifier = Modifier
                        .width(1.dp)
                        .height(12.dp)
                        .background(FplText.copy(alpha = 0.14f))
                )

                Row(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Sync,
                        contentDescription = null,
                        tint = if (insights.pendingAutoSubsCount > 0) Color(0xFFFFB703) else FplCyan,
                        modifier = Modifier.size(11.dp)
                    )
                    Spacer(modifier = Modifier.width(3.dp))
                    Text(
                        text = "SUBS: ${insights.pendingAutoSubsCount}",
                        color = if (insights.pendingAutoSubsCount > 0) Color(0xFFFFB703) else FplText.copy(alpha = 0.78f),
                        fontSize = 9.sp,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1
                    )
                }

                Box(
                    modifier = Modifier
                        .width(1.dp)
                        .height(12.dp)
                        .background(FplText.copy(alpha = 0.14f))
                )

                val leftText = when {
                    insights.playersLeftCount == 0 -> "ALL PLAYED"
                    insights.isCaptainLeft -> "${insights.playersLeftCount} LEFT + (C)"
                    else -> "${insights.playersLeftCount} LEFT"
                }
                Row(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Schedule,
                        contentDescription = null,
                        tint = if (insights.playersLeftCount > 0) FplCyan else FplText.copy(alpha = 0.6f),
                        modifier = Modifier.size(11.dp)
                    )
                    Spacer(modifier = Modifier.width(3.dp))
                    Text(
                        text = leftText,
                        color = if (insights.playersLeftCount > 0) FplCyan else FplText.copy(alpha = 0.68f),
                        fontSize = 9.sp,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlayerLiveBreakdownSheet(
    player: PlayerDto,
    playerTitle: String,
    badgeInfo: LivePlayerBadgeInfo?,
    breakdown: PlayerLiveBreakdown?,
    fixtures: List<FixtureDto>,
    onDismiss: () -> Unit
) {
    val bpsRankInfo = remember(player.id, player.teamId, fixtures) {
        val match = fixtures.find { it.teamH == player.teamId || it.teamA == player.teamId }
        val bpsGroup = match?.stats?.find { it.identifier == "bps" }
        val allBps = (bpsGroup?.home.orEmpty() + bpsGroup?.away.orEmpty()).sortedByDescending { it.value }
        val idx = allBps.indexOfFirst { it.element == player.id }
        if (idx != -1) Pair(idx + 1, allBps[idx].value) else null
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = FplSurface,
        contentColor = FplText,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = playerTitle,
                        color = FplText,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Black
                    )
                    if (bpsRankInfo != null) {
                        Text(
                            text = "Match BPS Rank: #${bpsRankInfo.first} (${bpsRankInfo.second} BPS)",
                            color = FplCyan,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .background(FplGreen.copy(alpha = 0.18f))
                        .border(1.dp, FplGreen.copy(alpha = 0.6f), RoundedCornerShape(14.dp))
                        .padding(horizontal = 14.dp, vertical = 8.dp)
                ) {
                    val total = badgeInfo?.totalLivePoints ?: breakdown?.totalPoints ?: player.gwPoints
                    Text(
                        text = "$total PTS",
                        color = FplGreen,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Black
                    )
                }
            }

            if (badgeInfo != null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(FplDarkBg.copy(alpha = 0.75f))
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(
                            text = "EFFECTIVE OWNERSHIP",
                            color = FplText.copy(alpha = 0.6f),
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = String.format(Locale.US, "%.1f%%", badgeInfo.effectiveOwnershipPercent),
                            color = FplText,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = "RANK IMPACT",
                            color = FplText.copy(alpha = 0.6f),
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                        val impact = badgeInfo.estimatedRankImpact
                        val impactColor = if (impact >= 0) FplGreen else FplPink
                        val formatted = String.format(Locale.US, "%,d", abs(impact))
                        Text(
                            text = if (impact == 0) "Neutral" else "${if (impact > 0) "▲ +" else "▼ -"}$formatted",
                            color = impactColor,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            }

            Text(
                text = "POINTS BREAKDOWN",
                color = FplText.copy(alpha = 0.65f),
                fontSize = 11.sp,
                fontWeight = FontWeight.ExtraBold
            )

            val statRows = breakdown?.stats.orEmpty()
            if (statRows.isEmpty()) {
                Text(
                    text = "No live match events recorded yet.",
                    color = FplText.copy(alpha = 0.6f),
                    fontSize = 13.sp
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    statRows.forEach { item ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(FplDarkBg.copy(alpha = 0.55f))
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = item.label,
                                color = FplText,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            val ptsColor = if (item.points >= 0) FplGreen else FplPink
                            Text(
                                text = "${if (item.points > 0) "+" else ""}${item.points} pts",
                                color = ptsColor,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }
                }
            }

            if (badgeInfo != null && badgeInfo.pendingBonus > 0) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(FplCyan.copy(alpha = 0.14f))
                        .border(0.8.dp, FplCyan.copy(alpha = 0.5f), RoundedCornerShape(10.dp))
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Projected Live Bonus (BPS)",
                        color = FplCyan,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "+${badgeInfo.pendingBonus} pts",
                        color = FplCyan,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }
        }
    }
}