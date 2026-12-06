// ==========================================
// File: FplNativeNetwork.kt
// ==========================================

package com.example.fawrikapl.core.network

import com.example.fawrikapl.core.data.FixturesRepository
import com.example.fawrikapl.core.model.FixtureDto
import com.example.fawrikapl.core.model.LeagueSummaryDto
import com.example.fawrikapl.core.model.ManagerDto
import com.example.fawrikapl.core.model.MatchStatus
import com.example.fawrikapl.core.model.PickDto
import com.example.fawrikapl.core.model.PlayerHistoryRawDto
import com.example.fawrikapl.core.model.TeamDto
import com.example.fawrikapl.core.model.UpcomingFixtureUi
import com.example.fawrikapl.core.model.isFinished
import com.example.fawrikapl.core.model.toPickDto
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import java.util.concurrent.ConcurrentHashMap

// ------------------------------------------------------------------
// حالة الماتش + بناء خريطة حالة الفرق (مشتركة بين كل الدوال)
// ------------------------------------------------------------------
private fun FixtureDto.matchStatus(): MatchStatus = when {
    started == true && !isFinished -> MatchStatus.LIVE
    isFinished -> MatchStatus.FINISHED
    else -> MatchStatus.UPCOMING
}

/** الأولوية لو الفريق عنده أكتر من ماتش في الجولة (دبل جيم ويك): جاري > قادم > منتهي. */
private fun MatchStatus.priority(): Int = when (this) {
    MatchStatus.LIVE -> 2
    MatchStatus.UPCOMING -> 1
    MatchStatus.FINISHED -> 0
}

private fun buildTeamStatuses(fixtures: List<FixtureDto>): Map<Int, MatchStatus> {
    val result = HashMap<Int, MatchStatus>()
    for (fixture in fixtures) {
        val status = fixture.matchStatus()
        for (teamId in intArrayOf(fixture.teamH, fixture.teamA)) {
            val existing = result[teamId]
            if (existing == null || status.priority() > existing.priority()) {
                result[teamId] = status
            }
        }
    }
    return result
}

object FplNativeNetwork {

    data class FixturesBundle(
        val statuses: Map<Int, MatchStatus> = emptyMap(),
        val upcoming: List<FixtureDto> = emptyList()
    )

    /**
     * الحالات (LIVE/FINISHED/UPCOMING) بتيجي من ماتشات الجولة نفسها (TTL قصير وقت اللايف)،
     * مش من الموسم كله (TTL 10 دقايق). والقادمة للموسم. الاتنين مستقلين: فشل واحد مش بيمسح التاني.
     */
    suspend fun fetchFixturesBundle(currentEventId: Int): FixturesBundle = coroutineScope {
        val statuses = async { fetchTeamMatchStatuses(currentEventId) }
        val upcoming = async { fetchAllUpcomingFixtures() }
        FixturesBundle(statuses = statuses.await(), upcoming = upcoming.await())
    }

    suspend fun fetchTeamMatchStatuses(
        eventId: Int,
        force: Boolean = false
    ): Map<Int, MatchStatus> =
        safeApiCall("matchStatuses gw$eventId") {
            buildTeamStatuses(FixturesRepository.getGameweek(eventId, force))
        } ?: emptyMap()

    suspend fun fetchAllUpcomingFixtures(): List<FixtureDto> =
        safeApiCall("upcomingFixtures") {
            FixturesRepository.getSeason().filter { !it.isFinished && it.event != null }
        } ?: emptyList()

    fun getNextFixturesForTeam(
        teamId: Int,
        allFixtures: List<FixtureDto>,
        teamsMap: Map<Int, TeamDto>,
        limit: Int = 5
    ): List<UpcomingFixtureUi> {
        return allFixtures
            .filter { it.teamH == teamId || it.teamA == teamId }
            // الجولة أولاً، وجوّاها وقت الانطلاق (صيغة ISO بترتّب أبجدياً زي الزمن)
            .sortedWith(compareBy<FixtureDto>({ it.event ?: 99 }, { it.kickoffTime ?: "\uFFFF" }))
            .take(limit)
            .map { fix ->
                val isHome = fix.teamH == teamId
                val opponentId = if (isHome) fix.teamA else fix.teamH
                val difficulty = if (isHome) fix.teamHDifficulty else fix.teamADifficulty
                val opponentShort = teamsMap[opponentId]?.shortName ?: "PL"

                UpcomingFixtureUi(
                    event = fix.event ?: 0,
                    opponentShortName = opponentShort,
                    isHome = isHome,
                    difficulty = difficulty
                )
            }
    }

    // ------------------------------------------------------------------
    // تاريخ اللاعب (كاش بصلاحية)
    // ------------------------------------------------------------------
    private class HistoryEntry(val data: List<PlayerHistoryRawDto>, val savedAt: Long)

    private const val HISTORY_TTL_MS = 5 * 60_000L
    private val playerHistoryCache = ConcurrentHashMap<Int, HistoryEntry>()

    suspend fun fetchPlayerRecentHistory(playerId: Int): List<PlayerHistoryRawDto> {
        val cached = playerHistoryCache[playerId]
        if (cached != null && System.currentTimeMillis() - cached.savedAt < HISTORY_TTL_MS) {
            return cached.data
        }

        val fresh = safeApiCall("history $playerId") {
            withContext(Dispatchers.IO) {
                RetrofitClient.api.getPlayerSummary(playerId).history
                    ?.takeLast(5)?.reversed().orEmpty()
            }
        }

        // فشل الطلب: نرجّع النسخة القديمة لو موجودة بدل قائمة فاضية
        if (fresh == null) return cached?.data ?: emptyList()

        if (fresh.isNotEmpty()) {
            playerHistoryCache[playerId] = HistoryEntry(fresh, System.currentTimeMillis())
        }
        return fresh
    }

    // ------------------------------------------------------------------
    // المدير + اختياراته
    // ------------------------------------------------------------------
    suspend fun fetchManagerAndPicks(managerId: Int, eventId: Int): Pair<ManagerDto, List<PickDto>> =
        coroutineScope {
            val entryDeferred = async(Dispatchers.IO) {
                RetrofitClient.api.getManagerEntry(managerId)
            }
            val picksDeferred = async(Dispatchers.IO) {
                safeApiCall("picks gw$eventId") {
                    RetrofitClient.api.getManagerPicks(managerId, eventId)
                }
            }

            val entryRes = entryDeferred.await()
            val picksRes = picksDeferred.await()

            val classicLeagues = entryRes.leagues?.classic?.map {
                LeagueSummaryDto(
                    id = it.id,
                    name = it.name ?: "League",
                    entryRank = it.entryRank,
                    entryLastRank = it.entryLastRank,
                    leagueType = it.leagueType,
                    shortName = it.shortName
                )
            } ?: emptyList()

            val history = picksRes?.entryHistory
            // لو /entry/{id}/ استلم تحديث النقاط والترتيب قبل /picks/ على سيرفر CDN، ناخد الأحدث
            val useEntrySummary = history == null || (
                    entryRes.currentEvent == eventId &&
                            entryRes.overallRank > 0 &&
                            entryRes.overallRank != history.overallRank &&
                            entryRes.overallPoints >= history.totalPoints
                    )

            val resolvedOverallPoints = if (useEntrySummary) {
                entryRes.overallPoints
            } else {
                history?.totalPoints ?: entryRes.overallPoints
            }

            val resolvedOverallRank = if (useEntrySummary) {
                entryRes.overallRank.takeIf { it > 0 } ?: (history?.overallRank ?: 0)
            } else {
                history?.overallRank?.takeIf { it > 0 } ?: entryRes.overallRank
            }

            val resolvedEventPoints = if (useEntrySummary) {
                entryRes.eventPoints
            } else {
                history?.points ?: entryRes.eventPoints
            }

            val managerDto = ManagerDto(
                id = entryRes.id,
                playerName = "${entryRes.firstName.orEmpty()} ${entryRes.lastName.orEmpty()}".trim(),
                teamName = entryRes.teamName ?: "FPL Team",
                overallPoints = resolvedOverallPoints,
                overallRank = resolvedOverallRank,
                eventPoints = resolvedEventPoints,
                currentEvent = if (picksRes != null) eventId else entryRes.currentEvent,
                classicLeagues = classicLeagues,
                activeChip = picksRes?.activeChip
            )

            val picksList = picksRes?.picks?.map { it.toPickDto() } ?: emptyList()
            Pair(managerDto, picksList)
        }
    // ------------------------------------------------------------------
    // دقائق اللاعبين الفعلية في الجولة (لضبط التشكيلة الأساسية vs البدلاء)
    // ------------------------------------------------------------------
    private class LiveMinutesEntry(val minutesMap: Map<Int, Int>, val savedAt: Long)
    private const val LIVE_MINUTES_TTL_MS = 45_000L
    private val liveMinutesCache = ConcurrentHashMap<Int, LiveMinutesEntry>()

    suspend fun fetchEventPlayerMinutes(eventId: Int): Map<Int, Int> {
        val cached = liveMinutesCache[eventId]
        if (cached != null && System.currentTimeMillis() - cached.savedAt < LIVE_MINUTES_TTL_MS) {
            return cached.minutesMap
        }

        val fresh = safeApiCall("liveMinutes gw$eventId") {
            withContext(Dispatchers.IO) {
                val res = RetrofitClient.api.getEventLive(eventId)
                res.elements?.associate { it.id to (it.stats?.minutes ?: 0) }
            }
        }

        if (fresh == null) return cached?.minutesMap ?: emptyMap()
        if (fresh.isNotEmpty()) {
            liveMinutesCache[eventId] = LiveMinutesEntry(fresh, System.currentTimeMillis())
        }
        return fresh
    }
}

suspend fun fetchEventLivePoints(eventId: Int): Map<Int, Int> =
    safeApiCall("eventLivePoints gw$eventId") {
        RetrofitClient.api.getEventLive(eventId).elements.orEmpty()
            .associate { it.id to (it.stats?.totalPoints ?: 0) }
    } ?: emptyMap()

suspend fun fetchAllSeasonFixtures(teamsMap: Map<Int, TeamDto>): Map<Int, Map<Int, String>> =
    safeApiCall("allSeasonFixtures") {
        withContext(Dispatchers.IO) {
            val tempMap = mutableMapOf<Int, MutableMap<Int, MutableList<String>>>()

            FixturesRepository.getSeason().forEach { fix ->
                val gw = fix.event ?: return@forEach
                val shortH = teamsMap[fix.teamH]?.shortName ?: "PL"
                val shortA = teamsMap[fix.teamA]?.shortName ?: "PL"
                val gwMap = tempMap.getOrPut(gw) { mutableMapOf() }
                gwMap.getOrPut(fix.teamH) { mutableListOf() }.add("$shortA (H)")
                gwMap.getOrPut(fix.teamA) { mutableListOf() }.add("$shortH (A)")
            }

            tempMap.mapValues { (_, teamMap) ->
                teamMap.mapValues { (_, matches) -> matches.joinToString(", ") }
            }
        }
    } ?: emptyMap()

