package com.example.fawrikapl.features.home.analysis

import com.example.fawrikapl.core.data.FixturesRepository
import com.example.fawrikapl.core.model.FixtureDto
import com.example.fawrikapl.core.model.GameweekDto
import com.example.fawrikapl.core.model.PickDto
import com.example.fawrikapl.core.model.PlayerDto
import com.example.fawrikapl.core.model.SeasonHistoryEventRawDto
import com.example.fawrikapl.core.model.TeamDto
import com.example.fawrikapl.core.model.toPickDto
import com.example.fawrikapl.core.network.RetrofitClient
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.async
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
    val upcomingGameweeks: List<GameweekDto>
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

    suspend fun loadFullAnalysis(managerId: Int, requestedGameweek: Int): RawAnalysisBundle =
        coroutineScope {
            val api = RetrofitClient.api

            val bootstrapDeferred = async { api.getBootstrap() }
            val fixturesDeferred = async { FixturesRepository.getSeason() }
            val entryDeferred = async { api.getManagerEntry(managerId) }
            val historyDeferred = async { api.getManagerHistory(managerId) }

            val bootstrap = bootstrapDeferred.await()
            val entry = entryDeferred.await()
            val targetGw = requestedGameweek.takeIf { it > 0 } ?: entry.currentEvent

            val picksDeferred = async { api.getManagerPicks(managerId, targetGw) }
            val liveDeferred = async {
                try {
                    api.getEventLive(targetGw)
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Exception) {
                    null
                }
            }

            val fixtures = fixturesDeferred.await()
            val history = historyDeferred.await()
            val picksResponse = picksDeferred.await()
            val liveResponse = liveDeferred.await()

            val playersById = bootstrap.elements.associateBy { it.id }
            val teamsById = bootstrap.teams.associateBy { it.id }
            val gwInfo = bootstrap.events.firstOrNull { it.id == targetGw }
            val liveById = liveResponse?.elements.orEmpty().associateBy { it.id }

            val futureGws = bootstrap.events
                .filter { !it.finished && it.id >= targetGw }
                .sortedBy { it.id }
                .take(3)

            val fixturesByEvent = fixtures.groupBy { it.event }

            val picks = picksResponse.picks.orEmpty().map { it.toPickDto() }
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

            val historyList = history.current.orEmpty().sortedBy { it.event }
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
                upcomingGameweeks = futureGws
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