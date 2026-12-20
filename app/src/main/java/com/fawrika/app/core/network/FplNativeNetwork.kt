// ==========================================
// File: FplNativeNetwork.kt
// ==========================================

package com.fawrika.app.core.network

import com.fawrika.app.core.data.FixturesRepository
import com.fawrika.app.core.model.CupMatchDto
import com.fawrika.app.core.model.CupMatchRawDto
import com.fawrika.app.core.model.CupStatus
import com.fawrika.app.core.model.CupSummaryDto
import com.fawrika.app.core.model.FixtureDto
import com.fawrika.app.core.model.LeagueCategory
import com.fawrika.app.core.model.LeagueSummaryDto
import com.fawrika.app.core.model.ManagerDto
import com.fawrika.app.core.model.MatchStatus
import com.fawrika.app.core.model.PickDto
import com.fawrika.app.core.model.PlayerHistoryRawDto
import com.fawrika.app.core.model.TeamDto
import com.fawrika.app.core.model.UpcomingFixtureUi
import com.fawrika.app.core.model.isFinished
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
    ): List<UpcomingFixtureUi> = allFixtures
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
                    shortName = it.shortName,
                    hasCup = it.hasCup,
                    cupLeagueId = it.cupLeague,
                    cupQualified = it.cupQualified
                )
            } ?: emptyList()

            val allCupMatchesRaw = buildList {
                entryRes.leagues?.cupMatches?.let { addAll(it) }
                entryRes.leagues?.cup?.matches?.let { addAll(it) }
            }.distinctBy { "${it.league}_${it.event}_${it.id}" }

            val cupMatchesByLeague = allCupMatchesRaw
                .map { it.toCupMatchDto() }
                .groupBy { it.cupLeagueId }
                .mapValues { (_, list) -> list.sortedByDescending { it.event } }

            val cupsMap = LinkedHashMap<Int, CupSummaryDto>()
            classicLeagues.forEach { league ->
                val cupId = league.cupLeagueId
                if (league.hasCup || cupId != null) {
                    val keyId = cupId ?: -league.id
                    val matches = if (cupId != null) cupMatchesByLeague[cupId].orEmpty() else emptyList()
                    val cupName = if (league.name.contains("cup", ignoreCase = true)) {
                        league.name
                    } else {
                        "${league.name} Cup"
                    }
                    cupsMap[keyId] = CupSummaryDto(
                        cupLeagueId = cupId ?: 0,
                        parentLeagueId = league.id,
                        name = cupName,
                        category = league.category,
                        qualified = league.cupQualified,
                        matches = matches
                    )
                }
            }

            val legacyCup = entryRes.leagues?.cup
            val legacyCupId = legacyCup?.cupLeague
            val legacyMatches = legacyCup?.matches?.map { it.toCupMatchDto() }?.sortedByDescending { it.event }.orEmpty()
            if (legacyCup != null && (legacyCupId == null || !cupsMap.containsKey(legacyCupId))) {
                val state = legacyCup.status?.qualificationState
                val isQual = when {
                    state.equals("QUALIFIED", ignoreCase = true) -> true
                    state != null && state.contains("NOT_QUALIFIED", ignoreCase = true) -> false
                    legacyMatches.isNotEmpty() -> true
                    else -> null
                }
                if (isQual != null || legacyMatches.isNotEmpty() || legacyCup.status?.qualificationEvent != null) {
                    val resolvedId = legacyCupId ?: legacyMatches.firstOrNull()?.cupLeagueId ?: 0
                    if (!cupsMap.containsKey(resolvedId)) {
                        cupsMap[resolvedId] = CupSummaryDto(
                            cupLeagueId = resolvedId,
                            parentLeagueId = 0,
                            name = "FPL Overall Cup",
                            category = LeagueCategory.GENERAL,
                            qualified = isQual,
                            qualificationEvent = legacyCup.status?.qualificationEvent,
                            matches = legacyMatches
                        )
                    }
                }
            }

            val statusOrder = mapOf(
                CupStatus.ACTIVE to 0,
                CupStatus.UPCOMING to 1,
                CupStatus.ELIMINATED to 2,
                CupStatus.NOT_QUALIFIED to 3
            )
            val cups = cupsMap.values.sortedWith(
                compareBy<CupSummaryDto> { statusOrder[it.statusFor(entryRes.id)] ?: 9 }
                    .thenBy { if (it.category == LeagueCategory.INVITATIONAL) 0 else 1 }
                    .thenBy { it.name.lowercase() }
            )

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

            val resolvedValueTenths = picksRes?.entryHistory?.value?.takeIf { it > 0 }
                ?: entryRes.lastDeadlineValue
            val resolvedBankTenths = if (picksRes?.entryHistory != null && picksRes.entryHistory.value > 0) {
                picksRes.entryHistory.bank
            } else {
                entryRes.lastDeadlineBank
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
                cups = cups,
                activeChip = picksRes?.activeChip,
                teamValueTenths = resolvedValueTenths,
                bankTenths = resolvedBankTenths
            )

            val picksList = picksRes?.picks ?: emptyList()
            Pair(managerDto, picksList)
        }

    suspend fun fetchCupRoundMatches(cupLeagueId: Int, event: Int? = null): List<CupMatchDto> {
        if (cupLeagueId <= 0) return emptyList()
        return safeApiCall("cupMatches $cupLeagueId gw$event") {
            withContext(Dispatchers.IO) {
                RetrofitClient.api.getCupMatches(cupLeagueId = cupLeagueId, page = 1, event = event)
                    .results.orEmpty()
                    .map { it.toCupMatchDto() }
            }
        } ?: emptyList()
    }
}

private fun CupMatchRawDto.toCupMatchDto(): CupMatchDto = CupMatchDto(
    id = id,
    event = event,
    cupLeagueId = league,
    entry1Id = entry1Entry,
    entry1Name = entry1Name?.takeIf { it.isNotBlank() } ?: "Team #$entry1Entry",
    entry1PlayerName = entry1PlayerName.orEmpty(),
    entry1Points = entry1Points,
    entry2Id = entry2Entry,
    entry2Name = entry2Name?.takeIf { it.isNotBlank() } ?: "Team #$entry2Entry",
    entry2PlayerName = entry2PlayerName.orEmpty(),
    entry2Points = entry2Points,
    winnerId = winner,
    tiebreak = tiebreak,
    isBye = isBye,
    knockoutName = knockoutName.orEmpty()
)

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

