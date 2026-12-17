package com.fawrika.app.features.home.analysis

import com.fawrika.app.core.data.FixturesRepository
import com.fawrika.app.core.model.FixtureDto
import com.fawrika.app.core.model.GameweekDto
import com.fawrika.app.core.model.ManagerPicksResponse
import com.fawrika.app.core.model.ManagerTransferRawDto
import com.fawrika.app.core.model.PickDto
import com.fawrika.app.core.model.PlayerDto
import com.fawrika.app.core.model.SeasonHistoryEventRawDto
import com.fawrika.app.core.model.TeamDto
import com.fawrika.app.core.network.RetrofitClient
import com.fawrika.app.core.network.safeApiCall
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope

data class RawAnalysisBundle(
    val teamName: String,
    val managerName: String,
    val gameweek: Int,
    val gwPoints: Int,
    val averageGwPoints: Int,
    val highestGwPoints: Int,
    val totalPoints: Int,
    val overallRank: Int,
    val previousRank: Int,
    val rankDelta: Int, // موجب = سهم أخضر (تقدم)، سالب = سهم أحمر (تراجع)
    val squadValueMillion: Double,
    val bankMillion: Double,
    val benchPoints: Int,
    val transfersCount: Int,
    val transfersHit: Int,
    val activeChip: String?,
    val captainName: String,
    val captainPoints: Int,
    val starPlayerName: String,
    val starPlayerPoints: Int,
    val picks: List<PickDto>,
    val squadPlayers: List<SquadPlayerAnalysis>,
    val rankHistory: List<SeasonHistoryEventRawDto>,
    val usedChips: Map<Int, String>,
    val teamsById: Map<Int, TeamDto>,
    val playersById: Map<Int, PlayerDto>,
    val upcomingGameweeks: List<GameweekDto>,
    val transfers: List<ManagerTransferRawDto>,
    val historicalPicksByGw: Map<Int, ManagerPicksResponse>,
    val historicalLiveByGw: Map<Int, Map<Int, Int>>
)

data class SquadPlayerAnalysis(
    val pick: PickDto,
    val player: PlayerDto,
    val teamShortName: String,
    val liveRawPoints: Int,
    val appliedPoints: Int,
    val isAvailable: Boolean,
    val nextThreeFixtures: List<PlayerGwFixture>
)

data class PlayerGwFixture(
    val gameweek: Int,
    val opponents: List<String>, // فارغة = Blank GW، عنصران أو أكثر = Double GW
    val maxDifficulty: Int
)

object AnalyzeRepository {

    private const val AUDIT_WINDOW_GWS = 6

    suspend fun loadFullAnalysis(managerId: Int, requestedGameweek: Int): RawAnalysisBundle =
        coroutineScope {
            val api = RetrofitClient.api

            val bootstrapDeferred = async { api.getBootstrap() }
            val fixturesDeferred = async { FixturesRepository.getSeason() }
            val entryDeferred = async { api.getManagerEntry(managerId) }
            val historyDeferred = async { api.getManagerHistory(managerId) }
            val transfersDeferred = async {
                safeApiCall("analyze_transfers") { api.getManagerTransfers(managerId) }.orEmpty()
            }

            val bootstrap = bootstrapDeferred.await()
            val entry = entryDeferred.await()
            val targetGw = requestedGameweek.takeIf { it > 0 } ?: entry.currentEvent

            val picksDeferred = async { api.getManagerPicks(managerId, targetGw) }
            val liveDeferred = async {
                safeApiCall("analyze_live_$targetGw") { api.getEventLive(targetGw) }
            }

            val fixtures = fixturesDeferred.await()
            val history = historyDeferred.await()
            val transfers = transfersDeferred.await()
            val picksResponse = picksDeferred.await()
            val liveResponse = liveDeferred.await()

            val historyList = history.current.orEmpty().sortedBy { it.event }
            val auditGws = historyList
                .map { it.event }
                .filter { it in 1..targetGw }
                .distinct()
                .takeLast(AUDIT_WINDOW_GWS)

            val earlierGws = auditGws.filter { it != targetGw }

            val historicalPicksMap = mutableMapOf<Int, ManagerPicksResponse>()
            historicalPicksMap[targetGw] = picksResponse

            val historicalLiveMap = mutableMapOf<Int, Map<Int, Int>>()
            liveResponse?.elements?.let { elements ->
                historicalLiveMap[targetGw] = elements.associate { it.id to (it.stats?.totalPoints ?: 0) }
            }

            if (earlierGws.isNotEmpty()) {
                val earlierPicksJobs = earlierGws.map { gw ->
                    async {
                        gw to safeApiCall("analyze_picks_$gw") {
                            api.getManagerPicks(managerId, gw)
                        }
                    }
                }
                val earlierLiveJobs = earlierGws.map { gw ->
                    async {
                        gw to safeApiCall("analyze_live_$gw") {
                            api.getEventLive(gw)
                        }
                    }
                }
                earlierPicksJobs.awaitAll().forEach { (gw, resp) ->
                    if (resp != null) historicalPicksMap[gw] = resp
                }
                earlierLiveJobs.awaitAll().forEach { (gw, resp) ->
                    resp?.elements?.let { elements ->
                        historicalLiveMap[gw] = elements.associate { it.id to (it.stats?.totalPoints ?: 0) }
                    }
                }
            }

            val playersById = bootstrap.elements.associateBy { it.id }
            val teamsById = bootstrap.teams.associateBy { it.id }
            val gwInfo = bootstrap.events.firstOrNull { it.id == targetGw }
            val liveById = liveResponse?.elements.orEmpty().associateBy { it.id }

            val futureGws = bootstrap.events
                .filter { !it.finished && it.id >= targetGw }
                .sortedBy { it.id }
                .take(3)

            val fixturesByEvent = fixtures.groupBy { it.event }

            val picks = picksResponse.picks.orEmpty()
            val squadPlayers = picks.mapNotNull { pick ->
                val player = playersById[pick.playerId] ?: return@mapNotNull null
                val rawPts = liveById[player.id]?.stats?.totalPoints ?: player.gwPoints
                val appliedPts = rawPts * pick.multiplier

                val nextThree = futureGws.map { gw ->
                    val teamFixtures = fixturesByEvent[gw.id].orEmpty()
                        .filter { it.teamH == player.teamId || it.teamA == player.teamId }
                    buildPlayerGwFixture(gw.id, player.teamId, teamFixtures, teamsById)
                }

                SquadPlayerAnalysis(
                    pick = pick,
                    player = player,
                    teamShortName = teamsById[player.teamId]?.shortName ?: "?",
                    liveRawPoints = rawPts,
                    appliedPoints = appliedPts,
                    isAvailable = player.status == "a" && player.news.isBlank(),
                    nextThreeFixtures = nextThree
                )
            }

            val currentHist = historyList.firstOrNull { it.event == targetGw }
            val prevHist = historyList.lastOrNull { it.event < targetGw && it.overallRank > 0 }

            val entryHist = picksResponse.entryHistory
            val gwPoints = entryHist?.points ?: currentHist?.points ?: entry.eventPoints
            val transfersCost = entryHist?.transfersCost ?: currentHist?.eventTransfersCost ?: 0
            val overallRank = entryHist?.overallRank?.takeIf { it > 0 }
                ?: currentHist?.overallRank?.takeIf { it > 0 }
                ?: entry.overallRank
            val prevRank = prevHist?.overallRank ?: overallRank
            val rankDelta = if (prevRank > 0 && overallRank > 0) prevRank - overallRank else 0

            val captain = squadPlayers.firstOrNull { it.pick.isCaptain }
            val starPlayer = squadPlayers
                .filter { it.pick.pitchPosition in 1..11 || it.pick.multiplier > 0 }
                .maxByOrNull { it.liveRawPoints }
                ?: squadPlayers.maxByOrNull { it.liveRawPoints }

            val benchPoints = entryHist?.pointsOnBench
                ?: squadPlayers.filter { it.pick.pitchPosition in 12..15 }.sumOf { it.liveRawPoints }

            val rawValue = entryHist?.value?.takeIf { it > 0 } ?: currentHist?.value ?: 0
            val rawBank = entryHist?.bank ?: currentHist?.bank ?: 0

            val fullManagerName = listOfNotNull(entry.firstName, entry.lastName)
                .joinToString(" ")
                .trim()
                .ifBlank { "Manager" }

            RawAnalysisBundle(
                teamName = entry.teamName?.ifBlank { "My FPL Team" } ?: "My FPL Team",
                managerName = fullManagerName,
                gameweek = targetGw,
                gwPoints = gwPoints,
                averageGwPoints = gwInfo?.averageScore ?: 0,
                highestGwPoints = gwInfo?.highestScore ?: 0,
                totalPoints = entryHist?.totalPoints?.takeIf { it > 0 } ?: entry.overallPoints,
                overallRank = overallRank,
                previousRank = prevRank,
                rankDelta = rankDelta,
                squadValueMillion = rawValue / 10.0,
                bankMillion = rawBank / 10.0,
                benchPoints = benchPoints,
                transfersCount = entryHist?.eventTransfers ?: currentHist?.eventTransfers ?: 0,
                transfersHit = transfersCost,
                activeChip = picksResponse.activeChip,
                captainName = captain?.player?.name ?: "-",
                captainPoints = captain?.appliedPoints ?: 0,
                starPlayerName = starPlayer?.player?.name ?: "-",
                starPlayerPoints = starPlayer?.liveRawPoints ?: 0,
                picks = picks,
                squadPlayers = squadPlayers,
                rankHistory = historyList,
                usedChips = history.chips.orEmpty().associate { it.event to it.name },
                teamsById = teamsById,
                playersById = playersById,
                upcomingGameweeks = futureGws,
                transfers = transfers,
                historicalPicksByGw = historicalPicksMap,
                historicalLiveByGw = historicalLiveMap
            )
        }

    private fun buildPlayerGwFixture(
        gw: Int,
        teamId: Int,
        teamFixtures: List<FixtureDto>,
        teamsById: Map<Int, TeamDto>
    ): PlayerGwFixture {
        val opponents = teamFixtures.map { f ->
            val isHome = f.teamH == teamId
            val oppId = if (isHome) f.teamA else f.teamH
            val short = teamsById[oppId]?.shortName ?: "?"
            if (isHome) "$short (H)" else "$short (A)"
        }
        val maxDiff = teamFixtures.maxOfOrNull { f ->
            if (f.teamH == teamId) f.teamHDifficulty else f.teamADifficulty
        } ?: 3
        return PlayerGwFixture(gameweek = gw, opponents = opponents, maxDifficulty = maxDiff)
    }
}
