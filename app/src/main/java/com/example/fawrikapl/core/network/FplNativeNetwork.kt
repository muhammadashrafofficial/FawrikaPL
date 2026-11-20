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
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

object FplNativeNetwork {
      data class FixturesBundle(
        val statuses: Map<Int, MatchStatus> = emptyMap(),
        val upcoming: List<FixtureDto> = emptyList()
    )

    suspend fun fetchFixturesBundle(currentEventId: Int): FixturesBundle =
        withContext(Dispatchers.IO) {
            try {
                val allFixtures = FixturesRepository.getSeason()
                val statusMap = mutableMapOf<Int, MatchStatus>()

                allFixtures.filter { it.event == currentEventId }.forEach { fixture ->
                    val isFinished = fixture.finished || fixture.finishedProvisional
                    val status = when {
                        fixture.started == true && !isFinished -> MatchStatus.LIVE
                        isFinished -> MatchStatus.FINISHED
                        else -> MatchStatus.UPCOMING
                    }
                    listOf(fixture.teamH, fixture.teamA).forEach { teamId ->
                        if (statusMap[teamId] != MatchStatus.LIVE) {
                            statusMap[teamId] = status
                        }
                    }
                }

                val upcoming = allFixtures.filter { !it.finished && it.event != null }
                FixturesBundle(statuses = statusMap, upcoming = upcoming)

            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                android.util.Log.e("FplNetwork", "fetchFixturesBundle failed", e)
                FixturesBundle()
            }
        }

    suspend fun fetchTeamMatchStatuses(eventId: Int): Map<Int, MatchStatus> =
        withContext(Dispatchers.IO) {
            val statusMap = mutableMapOf<Int, MatchStatus>()
            try {

                val fixtures = FixturesRepository.getGameweek(eventId)

                fixtures.forEach { fixture ->
                    val isFinished = fixture.finished || fixture.finishedProvisional
                    val currentStatus = when {
                        fixture.started == true && !isFinished -> MatchStatus.LIVE
                        isFinished -> MatchStatus.FINISHED
                        else -> MatchStatus.UPCOMING
                    }

                    listOf(fixture.teamH, fixture.teamA).forEach { teamId ->
                        if (statusMap[teamId] != MatchStatus.LIVE) {
                            statusMap[teamId] = currentStatus
                        }
                    }
                }
            } catch (e:CancellationException) {
                throw e
            } catch (e: Exception) {
                android.util.Log.e("Network", "Error fetching match statuses", e)
            }
            statusMap
        }


    suspend fun fetchAllUpcomingFixtures(): List<FixtureDto> =
        withContext(Dispatchers.IO) {
            try {

                FixturesRepository.getSeason()
                    .filter { !it.finished && !it.finishedProvisional && it.event != null }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                android.util.Log.e("FplNetwork", "fetchAllUpcomingFixtures failed", e)
                emptyList()
            }
        }

    fun getNextFixturesForTeam(
        teamId: Int,
        allFixtures: List<FixtureDto>,
        teamsMap: Map<Int, TeamDto>,
        limit: Int = 5
    ): List<UpcomingFixtureUi> {
        return allFixtures
            .filter { it.teamH == teamId || it.teamA == teamId }
            .sortedBy { it.event ?: 99 }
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

    private val playerHistoryCache = java.util.concurrent.ConcurrentHashMap<Int, List<PlayerHistoryRawDto>>()

    suspend fun fetchPlayerRecentHistory(playerId: Int): List<PlayerHistoryRawDto> =
        withContext(Dispatchers.IO) {
            playerHistoryCache[playerId]?.let { return@withContext it }
            try {
                val res = RetrofitClient.api.getPlayerSummary(playerId)
                val list = res.history?.takeLast(5)?.reversed() ?: emptyList()
                if (list.isNotEmpty()) playerHistoryCache[playerId] = list
                list
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                android.util.Log.e("FplNetwork", "history failed for $playerId", e)
                emptyList()
            }
        }
    suspend fun fetchManagerAndPicks(managerId: Int, eventId: Int): Pair<ManagerDto, List<PickDto>> =
        withContext(Dispatchers.IO) {

            val entryRes = RetrofitClient.api.getManagerEntry(managerId)

            val picksRes = try {
                RetrofitClient.api.getManagerPicks(managerId, eventId)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                android.util.Log.w("FplNetwork", "picks unavailable for GW$eventId", e)
                null
            }

            val classicLeagues = entryRes.leagues?.classic?.map {
                LeagueSummaryDto(
                    id = it.id,
                    name = it.name ?: "League",
                    entryRank = it.entryRank,
                    entryLastRank = it.entryLastRank
                )
            } ?: emptyList()

            val managerDto = ManagerDto(
                id = entryRes.id,
                playerName = "${entryRes.firstName.orEmpty()} ${entryRes.lastName.orEmpty()}".trim(),
                teamName = entryRes.teamName ?: "FPL Team",
                overallPoints = picksRes?.entryHistory?.totalPoints?.takeIf { it > 0 } ?: entryRes.overallPoints,
                overallRank = picksRes?.entryHistory?.overallRank?.takeIf { it > 0 } ?: entryRes.overallRank,
                eventPoints = picksRes?.entryHistory?.points ?: entryRes.eventPoints,
                currentEvent = eventId,
                classicLeagues = classicLeagues,
                activeChip = picksRes?.activeChip
            )

            val picksList = picksRes?.picks?.map {
                PickDto(
                    playerId = it.element,
                    pitchPosition = it.position,
                    multiplier = it.multiplier,
                    isCaptain = it.isCaptain,
                    isViceCaptain = it.isViceCaptain
                )
            } ?: emptyList()
            Pair(managerDto, picksList)
        }}


suspend fun fetchAllSeasonFixtures(teamsMap: Map<Int, TeamDto>): Map<Int, Map<Int, String>> =
    withContext(Dispatchers.IO) {
        try {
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
        } catch (e:CancellationException) {
            throw e
        } catch (e: Exception) {
            e.printStackTrace()
            emptyMap()
        }
    }