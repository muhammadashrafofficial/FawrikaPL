package com.example.fawrikapl.tests

import com.example.fawrikapl.core.model.FixtureDto
import com.example.fawrikapl.core.model.MatchStatus
import com.example.fawrikapl.core.model.PickDto
import com.example.fawrikapl.core.model.PlayerDto
import com.example.fawrikapl.core.model.SquadDisplayMode
import com.example.fawrikapl.core.model.TeamDto
import com.example.fawrikapl.features.alanejila.autoSubPlan
import com.example.fawrikapl.features.alanejila.buildRealTeamSlots
import com.example.fawrikapl.features.alanejila.countTransfersIn
import com.example.fawrikapl.features.alanejila.effectiveCaptainId
import com.example.fawrikapl.features.alanejila.transferHitPoints
import com.example.fawrikapl.features.home.analysis.AnalysisGameweek
import com.example.fawrikapl.features.home.analysis.AnalysisMatch
import com.example.fawrikapl.features.home.analysis.AnalysisWindows
import com.example.fawrikapl.features.home.home_cards.buildSquadForMode
import com.example.fawrikapl.features.planner.GwUserActions
import com.example.fawrikapl.features.planner.PlannedTransfer
import com.example.fawrikapl.features.planner.PlannerCandidateSort
import com.example.fawrikapl.features.planner.buildPlannerTimeline
import com.example.fawrikapl.features.planner.findReplacementCandidates
import com.example.fawrikapl.features.planner.isValidStartingXi
import com.example.fawrikapl.features.planner.projectPlayerGwPoints
import com.example.fawrikapl.features.planner.resolveNextDifficulties
import com.example.fawrikapl.features.planner.resolvePlayerGwFixtures
import com.example.fawrikapl.features.planner.resolveUpcomingGameweeks
import com.example.fawrikapl.features.planner.validSwapTargetsFor
import com.google.gson.Gson
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * اختبارات وحدة للدوال النقية لمنطق الأعمال (على النجيلة، التحليل، المخطط، والتشكيلة الحية).
 */
class LogicTests {

    private fun player(
        id: Int,
        team: Int = 1,
        position: Int = 3,
        cost: Int = 50,
        gwPoints: Int = 0,
        totalPoints: Int = 0,
        gwMinutes: Int = 0,
        gwMinutesKnown: Boolean = false,
        form: String = "0.0",
        ppg: String = "0.0",
        status: String = "a"
    ) = PlayerDto(
        id = id,
        name = "P$id",
        teamId = team,
        position = position,
        nowCost = cost,
        totalPoints = totalPoints,
        gwPoints = gwPoints,
        form = form,
        pointsPerGame = ppg,
        gwMinutes = gwMinutes,
        gwMinutesKnown = gwMinutesKnown,
        status = status
    )

    private fun pick(
        id: Int,
        position: Int,
        multiplier: Int = 1,
        captain: Boolean = false,
        vice: Boolean = false
    ) = PickDto(
        playerId = id,
        pitchPosition = position,
        multiplier = multiplier,
        isCaptain = captain,
        isViceCaptain = vice
    )

    private fun fixture(
        id: Int,
        event: Int?,
        home: Int,
        away: Int,
        hDiff: Int = 3,
        aDiff: Int = 3
    ) = FixtureDto(
        id = id,
        event = event,
        teamH = home,
        teamA = away,
        teamHDifficulty = hDiff,
        teamADifficulty = aDiff
    )

    private fun team(id: Int, shortName: String): TeamDto =
        Gson().fromJson(
            """{"id":$id,"code":$id,"name":"Team$id","short_name":"$shortName"}""",
            TeamDto::class.java
        )

    @Test
    fun alaNejilaLogic_formationAutoSubsCaptainsAndHits() {
        val positions = listOf(1, 2, 2, 2, 2, 3, 3, 3, 3, 4, 4, 1, 2, 3, 4)
        val squad: Map<Int, PlayerDto> = (1..15).associateWith { id ->
            player(id, team = 1 + id % 3, position = positions[id - 1])
        }
        val picks = (1..15).map { id -> pick(id, id, captain = id == 6, vice = id == 2) }
        val real = buildRealTeamSlots(picks, squad)

        assertNotNull(real)
        assertEquals(positions, real!!.slotPositions)
        assertEquals((1..15).toList(), real.slotPlayerIds)
        assertEquals(6, real.captainId)
        assertEquals(2, real.viceCaptainId)
        assertNull(buildRealTeamSlots(picks, squad - 5))

        val starters = (1..11).map { squad.getValue(it) }
        val bench = (12..15).map { squad.getValue(it) }

        val subDef = autoSubPlan(starters, bench) { it.id == 3 }
        assertEquals(1, subDef.size)
        assertEquals(13, subDef[3]?.id)

        val subGk = autoSubPlan(starters, bench) { it.id == 1 }
        assertEquals(1, subGk.size)
        assertEquals(12, subGk[1]?.id)

        val noSub = autoSubPlan(starters, bench) { it.id in setOf(3, 13, 14, 15) }
        assertTrue(noSub.isEmpty())

        assertEquals(
            2,
            effectiveCaptainId(6, 2, captainDnp = true, viceInXi = true, viceDnp = false)
        )
        assertEquals(
            6,
            effectiveCaptainId(6, 2, captainDnp = true, viceInXi = true, viceDnp = true)
        )

        assertEquals(1, countTransfersIn(listOf(1, 2, 99, null), listOf(1, 2, 3, 4)))
        assertEquals(0, transferHitPoints(1))
        assertEquals(0, transferHitPoints(0))
        assertEquals(8, transferHitPoints(3))
    }

    @Test
    fun analysisWindows_completedUpcomingAndSummarize() {
        val events = listOf(
            AnalysisGameweek(1, true, 0L),
            AnalysisGameweek(2, true, 0L),
            AnalysisGameweek(3, true, 0L),
            AnalysisGameweek(4, false, 0L)
        )
        assertEquals(listOf(3, 2, 1), AnalysisWindows.completedGameweeks(events, 3))

        val now = 1_000L
        val upcoming = listOf(
            AnalysisGameweek(6, false, now + 10),
            AnalysisGameweek(5, false, now + 5),
            AnalysisGameweek(4, false, now - 5)
        )
        assertEquals(listOf(5, 6), AnalysisWindows.upcomingGameweeks(upcoming, now, 3))

        val incomplete = AnalysisWindows.summarize(listOf(1, 2, 3), emptyList(), historyComplete = false)
        assertNull(incomplete.points)
        assertNull(incomplete.minutes)
        assertFalse(incomplete.complete)

        val matches = listOf(
            AnalysisMatch(1, 1, null, 90, 8, 1, 0, 0.5, 0.2, null),
            AnalysisMatch(2, 2, null, 90, 2, 0, 0, 0.1, 0.1, null)
        )
        val complete = AnalysisWindows.summarize(listOf(1, 2, 3), matches, historyComplete = true)
        assertEquals(10, complete.points)
        assertEquals(180, complete.minutes)
        assertFalse(AnalysisWindows.summarize(emptyList(), matches, historyComplete = true).complete)

        assertTrue(AnalysisWindows.tiedExtremes(emptyList<Int>()) { it }.first.isEmpty())
    }

    @Test
    fun plannerFixturesAndProjection_handlesSingleDoubleBlankAndInjuries() {
        val fixtures = listOf(
            fixture(1, 5, home = 1, away = 2, hDiff = 2, aDiff = 4),
            fixture(2, 6, home = 3, away = 1, hDiff = 3, aDiff = 4),
            fixture(3, 6, home = 1, away = 4, hDiff = 2, aDiff = 4), // Double GW6 for team 1
            fixture(4, 7, home = 2, away = 3, hDiff = 3, aDiff = 3),
            fixture(5, 8, home = 1, away = 5, hDiff = 3, aDiff = 3)
        )
        val teamsMap = mapOf(
            1 to team(1, "ARS"),
            2 to team(2, "CHE"),
            3 to team(3, "LIV"),
            4 to team(4, "WOL")
        )

        assertEquals(
            listOf(5, 6, 7),
            resolveUpcomingGameweeks(fixtures, currentEventHint = 4, count = 3)
        )
        assertEquals(
            listOf(11, 12, 13),
            resolveUpcomingGameweeks(emptyList(), currentEventHint = 10, count = 3)
        )

        val gw5Fix = resolvePlayerGwFixtures(teamId = 1, gw = 5, fixtures = fixtures, teamsMap = teamsMap)
        assertEquals(1, gw5Fix.size)
        assertEquals("CHE", gw5Fix[0].opponentShortName)
        assertTrue(gw5Fix[0].isHome)
        assertEquals(2, gw5Fix[0].difficulty)

        val gw6Fix = resolvePlayerGwFixtures(teamId = 1, gw = 6, fixtures = fixtures, teamsMap = teamsMap)
        assertEquals(2, gw6Fix.size)

        assertEquals(
            listOf(2, 4, 2),
            resolveNextDifficulties(teamId = 1, fromGw = 5, fixtures = fixtures, limit = 3)
        )

        val pAvailable = player(10, team = 1, form = "5.0", ppg = "5.0", status = "a")
        val pInjured = player(11, team = 1, form = "5.0", ppg = "5.0", status = "i")
        val pDoubtful = player(12, team = 1, form = "5.0", ppg = "5.0", status = "d")

        val ptsEasyHome = projectPlayerGwPoints(pAvailable, gw5Fix)
        val ptsHardAway = projectPlayerGwPoints(pAvailable, listOf(gw6Fix[0]))
        val ptsDoubleGw = projectPlayerGwPoints(pAvailable, gw6Fix)

        assertTrue("home=$ptsEasyHome away=$ptsHardAway", ptsEasyHome > ptsHardAway)
        assertTrue("dgw=$ptsDoubleGw single=$ptsEasyHome", ptsDoubleGw > ptsEasyHome)
        assertEquals(0.0, projectPlayerGwPoints(pAvailable, emptyList()), 1e-9)
        assertEquals(0.0, projectPlayerGwPoints(pInjured, gw5Fix), 1e-9)
        assertTrue(projectPlayerGwPoints(pDoubtful, gw5Fix) < ptsEasyHome)
    }

    @Test
    fun plannerFormationAndSwaps_enforcesLegalFormations() {
        val positions = listOf(1, 2, 2, 2, 2, 3, 3, 3, 3, 4, 4, 1, 2, 3, 4)
        val playersById = (1..15).associateWith { id ->
            player(id, team = id, position = positions[id - 1])
        }
        val squadIds = (1..15).toList()

        assertTrue(isValidStartingXi(squadIds.take(11), playersById))
        assertFalse(isValidStartingXi(listOf(13, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11), playersById))
        assertFalse(isValidStartingXi(listOf(1, 2, 3, 14, 15, 6, 7, 8, 9, 10, 11), playersById))

        assertEquals(setOf(12), validSwapTargetsFor(1, squadIds, playersById))
        assertEquals(setOf(13, 14, 15), validSwapTargetsFor(10, squadIds, playersById))

        val singleFwdPlayers = playersById.toMutableMap().apply {
            this[11] = player(11, team = 11, position = 3)
        }
        assertEquals(setOf(15), validSwapTargetsFor(10, squadIds, singleFwdPlayers))
    }

    @Test
    fun plannerCandidates_filtersByBudgetPositionDuplicatesAndClubLimit() {
        val out = player(6, team = 2, position = 3, cost = 70)
        val all = listOf(
            out,
            player(20, team = 3, position = 3, cost = 75, form = "6.5"),
            player(21, team = 4, position = 3, cost = 85, form = "8.0"),
            player(22, team = 5, position = 4, cost = 60, form = "7.0"),
            player(23, team = 7, position = 3, cost = 50),
            player(24, team = 7, position = 3, cost = 50),
            player(25, team = 7, position = 3, cost = 50),
            player(26, team = 7, position = 3, cost = 50)
        )
        val squadIds = listOf(1, 2, 3, 4, 5, 6, 23, 24, 25, 10, 11, 12, 13, 14, 15)
        val playersById = all.associateBy { it.id }

        val candidates = findReplacementCandidates(
            outPlayer = out,
            allPlayers = all,
            currentSquadIds = squadIds,
            playersById = playersById,
            maxBudgetTenths = 75,
            targetGw = 10,
            fixtures = emptyList(),
            teamsMap = emptyMap(),
            query = "",
            sort = PlannerCandidateSort.FORM
        ).map { it.id }

        assertTrue("got $candidates", 20 in candidates)
        assertFalse(21 in candidates)
        assertFalse(22 in candidates)
        assertFalse(23 in candidates)
        assertFalse(26 in candidates)
    }

    @Test
    fun plannerTimeline_cascadesTransfersBankHitsAndConstraintFlags() {
        val positions = listOf(1, 2, 2, 2, 2, 3, 3, 3, 3, 4, 4, 1, 2, 3, 4)
        val basePlayers = (1..15).map { id ->
            player(id, team = id, position = positions[id - 1], cost = 50, form = "4.0", ppg = "4.0")
        }
        val extraPlayers = listOf(
            player(20, team = 3, position = 3, cost = 60, form = "7.0", ppg = "7.0"),
            player(21, team = 4, position = 3, cost = 50, form = "5.0", ppg = "5.0"),
            player(22, team = 5, position = 3, cost = 120, form = "8.0", ppg = "8.0"),
            player(23, team = 3, position = 2, cost = 45),
            player(24, team = 3, position = 4, cost = 45),
            player(25, team = 3, position = 2, cost = 45)
        )
        val playersById = (basePlayers + extraPlayers).associateBy { it.id }
        val picks = (1..15).map { id -> pick(id, id, captain = id == 10, vice = id == 9) }
        val fixtures = listOf(
            fixture(1, 10, home = 3, away = 1, hDiff = 2, aDiff = 3),
            fixture(2, 11, home = 1, away = 3, hDiff = 3, aDiff = 2),
            fixture(3, 12, home = 3, away = 2, hDiff = 2, aDiff = 3)
        )

        val actions = mapOf(
            10 to GwUserActions(
                transfers = listOf(
                    PlannedTransfer(outId = 6, inId = 20),
                    PlannedTransfer(outId = 7, inId = 21)
                ),
                swaps = listOf(11 to 14),
                captainId = 20
            )
        )

        val timeline = buildPlannerTimeline(
            upcomingGws = listOf(10, 11, 12),
            initialPicks = picks,
            playersById = playersById,
            fixtures = fixtures,
            teamsMap = emptyMap(),
            initialBankTenths = 20,
            initialFreeTransfers = 1,
            actionsByGw = actions
        )

        assertEquals(3, timeline.size)

        val gw10 = timeline[0]
        val gw11 = timeline[1]
        val gw12 = timeline[2]

        assertEquals(10, gw10.bankAfterTenths)
        assertEquals(4, gw10.hitPoints)
        assertTrue(14 in gw10.squadIds.take(11) && 11 in gw10.squadIds.drop(11))
        assertEquals(20, gw10.captainId)

        assertTrue(20 in gw11.squadIds && 21 in gw11.squadIds)
        assertEquals(10, gw11.bankAfterTenths)
        assertEquals(1, gw11.freeTransfersAvailable)
        assertEquals(2, gw12.freeTransfersAvailable)

        val invalidTimeline = buildPlannerTimeline(
            upcomingGws = listOf(10),
            initialPicks = picks,
            playersById = playersById,
            fixtures = fixtures,
            teamsMap = emptyMap(),
            initialBankTenths = 10,
            initialFreeTransfers = 4,
            actionsByGw = mapOf(
                10 to GwUserActions(
                    transfers = listOf(
                        PlannedTransfer(6, 22),
                        PlannedTransfer(2, 23),
                        PlannedTransfer(4, 24),
                        PlannedTransfer(5, 25)
                    )
                )
            )
        )
        assertTrue(invalidTimeline[0].overBudget)
        assertTrue(invalidTimeline[0].clubLimitBreached)
    }

    @Test
    fun squadBuilder_autoSubs_respectsGoalkeeperAndFormationRules() {
        val starters = listOf(
            player(1, team = 1, position = 1, gwMinutes = 0, gwMinutesKnown = true),
            player(2, team = 2, position = 2, gwMinutes = 90, gwMinutesKnown = true),
            player(3, team = 3, position = 2, gwMinutes = 90, gwMinutesKnown = true),
            player(4, team = 4, position = 2, gwMinutes = 90, gwMinutesKnown = true),
            player(5, team = 5, position = 2, gwMinutes = 90, gwMinutesKnown = true),
            player(6, team = 6, position = 3, gwMinutes = 90, gwMinutesKnown = true),
            player(7, team = 7, position = 3, gwMinutes = 90, gwMinutesKnown = true),
            player(8, team = 8, position = 3, gwMinutes = 90, gwMinutesKnown = true),
            player(9, team = 9, position = 3, gwMinutes = 90, gwMinutesKnown = true),
            player(10, team = 10, position = 4, gwMinutes = 90, gwMinutesKnown = true),
            player(11, team = 11, position = 4, gwMinutes = 90, gwMinutesKnown = true)
        )
        val bench = listOf(
            player(12, team = 12, position = 1, gwMinutes = 90, gwMinutesKnown = true),
            player(13, team = 13, position = 2, gwMinutes = 90, gwMinutesKnown = true),
            player(14, team = 14, position = 3, gwMinutes = 90, gwMinutesKnown = true),
            player(15, team = 15, position = 4, gwMinutes = 90, gwMinutesKnown = true)
        )
        val statuses = (1..15).associateWith { MatchStatus.FINISHED }
        val picks = starters.mapIndexed { i, p -> pick(p.id, i + 1) } +
                bench.mapIndexed { i, p -> pick(p.id, i + 12, multiplier = 0) }
        val squad = buildSquadForMode(
            players = starters + bench,
            managerPicks = picks,
            mode = SquadDisplayMode.MY_TEAM,
            teamStatuses = statuses
        )

        assertEquals(listOf(12), squad.goalkeepers.map { it.id })
        assertTrue(squad.autoSubInIds.contains(12) && squad.autoSubOutIds.contains(1))
        assertEquals(
            11,
            squad.goalkeepers.size + squad.defenders.size + squad.midfielders.size + squad.forwards.size
        )

        val starters2 = listOf(
            player(21, team = 21, position = 1, gwMinutes = 90, gwMinutesKnown = true),
            player(22, team = 22, position = 2, gwMinutes = 90, gwMinutesKnown = true),
            player(23, team = 23, position = 2, gwMinutes = 90, gwMinutesKnown = true),
            player(24, team = 24, position = 2, gwMinutes = 90, gwMinutesKnown = true),
            player(25, team = 25, position = 3, gwMinutes = 90, gwMinutesKnown = true),
            player(26, team = 26, position = 3, gwMinutes = 90, gwMinutesKnown = true),
            player(27, team = 27, position = 3, gwMinutes = 90, gwMinutesKnown = true),
            player(28, team = 28, position = 3, gwMinutes = 90, gwMinutesKnown = true),
            player(29, team = 29, position = 3, gwMinutes = 90, gwMinutesKnown = true),
            player(30, team = 30, position = 4, gwMinutes = 0, gwMinutesKnown = true),
            player(31, team = 31, position = 4, gwMinutes = 0, gwMinutesKnown = true)
        )
        val bench2 = listOf(
            player(32, team = 32, position = 1, gwMinutes = 90, gwMinutesKnown = true),
            player(33, team = 33, position = 3, gwMinutes = 90, gwMinutesKnown = true),
            player(34, team = 34, position = 3, gwMinutes = 90, gwMinutesKnown = true),
            player(35, team = 35, position = 2, gwMinutes = 90, gwMinutesKnown = true)
        )
        val statuses2 = (21..35).associateWith { MatchStatus.FINISHED }
        val picks2 = starters2.mapIndexed { i, p -> pick(p.id, i + 1) } +
                bench2.mapIndexed { i, p -> pick(p.id, i + 12, multiplier = 0) }
        val squad2 = buildSquadForMode(starters2 + bench2, picks2, SquadDisplayMode.MY_TEAM, statuses2)

        assertTrue(squad2.forwards.isNotEmpty())
        assertTrue(
            squad2.defenders.size in 3..5 &&
                    squad2.midfielders.size in 2..5 &&
                    squad2.forwards.size in 1..3
        )
    }

    @Test
    fun squadBuilder_benchBoost_disablesAutoSubs() {
        val starters = (1..11).map { player(it, team = it, position = if (it == 1) 1 else 3) }
        val bench = listOf(player(12, team = 12, position = 1))
        val picks = starters.mapIndexed { i, p -> pick(p.id, i + 1, multiplier = 1) } +
                pick(12, 12, multiplier = 1)
        val squad = buildSquadForMode(
            starters + bench,
            picks,
            SquadDisplayMode.MY_TEAM,
            (1..12).associateWith { MatchStatus.FINISHED },
            activeChip = "bboost"
        )
        assertTrue(squad.autoSubInIds.isEmpty() && squad.autoSubOutIds.isEmpty())
        assertEquals(listOf(12), squad.bench.map { it.id })
    }

    @Test
    fun squadBuilder_captainFallback_passesCaptaincyToViceWhenCaptainBlanks() {
        val starters = listOf(
            player(1, team = 1, position = 1, gwMinutes = 90, gwMinutesKnown = true),
            player(2, team = 2, position = 2, gwMinutes = 0, gwMinutesKnown = true)
        ) + (3..11).map { player(it, team = it, position = 3, gwMinutes = 90, gwMinutesKnown = true) }
        val bench = listOf(player(12, team = 12, position = 3, gwMinutes = 90, gwMinutesKnown = true))
        val picks = starters.mapIndexed { i, p ->
            pick(
                p.id,
                i + 1,
                multiplier = if (p.id == 2) 2 else 1,
                captain = p.id == 2,
                vice = p.id == 3
            )
        } + pick(12, 12, multiplier = 0)
        val squad = buildSquadForMode(
            starters + bench,
            picks,
            SquadDisplayMode.MY_TEAM,
            (1..12).associateWith { MatchStatus.FINISHED }
        )
        assertEquals(3, squad.captainId)
    }
}
