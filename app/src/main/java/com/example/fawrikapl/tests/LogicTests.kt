// ==========================================
// tests/LogicTests.kt
// ==========================================
// اختبارات للدوال النقية (بدون Android ولا شبكة ولا مكتبات خارجية).
// التشغيل:
//   kotlinc -cp gson.jar tests/LogicTests.kt core/model/*.kt \
//       features/home/home_cards/SquadBuilder.kt features/home/analysis/AnalysisWindows.kt \
//       features/home/analysis/TeamAnalysisCalculator.kt features/home/analysis/TeamAnalysisRepository.kt \
//       features/planner/PlannerModels.kt \
//       core/localization/*.kt main_activity/MainUiState.kt features/alanejila/AlaNejilaLogic.kt -include-runtime -d tests.jar
//   java -cp tests.jar:gson.jar com.example.fawrikapl.tests.LogicTestsKt
//
// الملف مش جزء من موديول التطبيق: مفيش أي اعتماديات جديدة على الـbuild.

package com.example.fawrikapl.tests

import com.example.fawrikapl.core.model.FixtureDto
import com.example.fawrikapl.core.model.GameweekDto
import com.example.fawrikapl.core.model.ManagerPicksResponse
import com.example.fawrikapl.core.model.MatchStatus
import com.example.fawrikapl.core.model.PickDto
import com.example.fawrikapl.core.model.PlayerDto
import com.example.fawrikapl.core.model.SquadDisplayMode
import com.example.fawrikapl.core.model.TeamDto
import com.example.fawrikapl.core.model.calculateSquadPoints
import com.example.fawrikapl.core.model.resolveCurrent
import com.example.fawrikapl.core.model.toPickDto
import com.example.fawrikapl.core.model.validManagerId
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

private var passed = 0
private var failed = 0

private fun check(name: String, condition: Boolean, detail: () -> String = { "" }) {
    if (condition) {
        passed++
        println("PASS  $name")
    } else {
        failed++
        println("FAIL  $name ${detail()}")
    }
}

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

private fun pick(id: Int, position: Int, multiplier: Int = 1, captain: Boolean = false, vice: Boolean = false) =
    PickDto(playerId = id, pitchPosition = position, multiplier = multiplier, isCaptain = captain, isViceCaptain = vice)

private fun fixture(id: Int, event: Int?, home: Int, away: Int, hDiff: Int = 3, aDiff: Int = 3) =
    FixtureDto(id = id, event = event, teamH = home, teamA = away, teamHDifficulty = hDiff, teamADifficulty = aDiff)

private fun team(id: Int, shortName: String): TeamDto =
    Gson().fromJson("""{"id":$id,"code":$id,"name":"Team$id","short_name":"$shortName"}""", TeamDto::class.java)

private fun alaNejilaLogic() {
    val positions = listOf(1, 2, 2, 2, 2, 3, 3, 3, 3, 4, 4, 1, 2, 3, 4)
    val squad: Map<Int, PlayerDto> = (1..15).associateWith { id ->
        player(id, team = 1 + id % 3, position = positions[id - 1])
    }
    val picks = (1..15).map { id -> pick(id, id, captain = id == 6, vice = id == 2) }
    val real = buildRealTeamSlots(picks, squad)
    check("real team keeps formation, order and captains",
        real != null && real.slotPositions == positions && real.slotPlayerIds == (1..15).toList() &&
                real.captainId == 6 && real.viceCaptainId == 2)
    check("real team is null when a player is missing", buildRealTeamSlots(picks, squad - 5) == null)

    val starters = (1..11).map { squad.getValue(it) }
    val bench = (12..15).map { squad.getValue(it) }
    val subDef = autoSubPlan(starters, bench) { it.id == 3 }
    check("auto-sub brings in same-type bench player", subDef[3]?.id == 13 && subDef.size == 1,
        { "got ${subDef.keys}" })
    val subGk = autoSubPlan(starters, bench) { it.id == 1 }
    check("auto-sub goalkeeper only for goalkeeper", subGk[1]?.id == 12 && subGk.size == 1)
    val noSub = autoSubPlan(starters, bench) { it.id in setOf(3, 13, 14, 15) }
    check("no auto-sub when no outfield bench player is available", noSub.isEmpty())

    check("captain passes to vice when captain did not play",
        effectiveCaptainId(6, 2, captainDnp = true, viceInXi = true, viceDnp = false) == 2)
    check("captain stays when vice did not play either",
        effectiveCaptainId(6, 2, captainDnp = true, viceInXi = true, viceDnp = true) == 6)

    check("transfers counted against real team", countTransfersIn(listOf(1, 2, 99, null), listOf(1, 2, 3, 4)) == 1)
    check("one free transfer assumed", transferHitPoints(1) == 0 && transferHitPoints(0) == 0)
    check("extra transfers cost 4 each", transferHitPoints(3) == 8)
}

fun main() {
    gameweekResolution()
    squadPoints()
    managerIdValidation()
    analysisWindows()
    plannerFixturesAndProjection()
    plannerFormationAndSwaps()
    plannerCandidates()
    plannerTimeline()
    autoSubs()
    benchBoost()
    captainFallback()
    dtoJson()
    alaNejilaLogic()

    println()
    println("passed=$passed failed=$failed")
    if (failed > 0) throw AssertionError("$failed test(s) failed")
}

private fun gameweekResolution() {
    val events = listOf(
        GameweekDto(id = 1, isPrevious = true),
        GameweekDto(id = 2, isCurrent = true),
        GameweekDto(id = 3)
    )
    check("resolveCurrent picks is_current", events.resolveCurrent()?.id == 2)
    check("resolveCurrent falls back to is_previous",
        listOf(GameweekDto(id = 5, isPrevious = true), GameweekDto(id = 6)).resolveCurrent()?.id == 5)
    check("resolveCurrent empty list is null", emptyList<GameweekDto>().resolveCurrent() == null)
}

private fun squadPoints() {
    val picks = listOf(pick(1, 1, multiplier = 2, captain = true), pick(2, 2, multiplier = 1))
    val points = mapOf(1 to 5, 2 to 3)
    check("calculateSquadPoints applies multiplier", calculateSquadPoints(picks, points) == 13,
        { "got ${calculateSquadPoints(picks, points)}" })
    check("calculateSquadPoints unknown player counts as 0",
        calculateSquadPoints(listOf(pick(99, 3)), points) == 0)
}

private fun managerIdValidation() {
    check("validManagerId rejects 0", validManagerId(0) == null)
    check("validManagerId rejects negative", validManagerId(-3) == null)
    check("validManagerId keeps positive", validManagerId(42) == 42)
}

private fun analysisWindows() {
    val events = listOf(
        AnalysisGameweek(1, true, 0L),
        AnalysisGameweek(2, true, 0L),
        AnalysisGameweek(3, true, 0L),
        AnalysisGameweek(4, false, 0L)
    )
    check("completedGameweeks newest first",
        AnalysisWindows.completedGameweeks(events, 3) == listOf(3, 2, 1),
        { "got ${AnalysisWindows.completedGameweeks(events, 3)}" })

    val now = 1_000L
    val upcoming = listOf(
        AnalysisGameweek(6, false, now + 10),
        AnalysisGameweek(5, false, now + 5),
        AnalysisGameweek(4, false, now - 5)
    )
    check("upcomingGameweeks skips passed deadlines",
        AnalysisWindows.upcomingGameweeks(upcoming, now, 3) == listOf(5, 6),
        { "got ${AnalysisWindows.upcomingGameweeks(upcoming, now, 3)}" })

    val incomplete = AnalysisWindows.summarize(listOf(1, 2, 3), emptyList(), historyComplete = false)
    check("summarize treats failed history as unknown",
        incomplete.points == null && incomplete.minutes == null && !incomplete.complete)

    val matches = listOf(
        AnalysisMatch(1, 1, null, 90, 8, 1, 0, 0.5, 0.2, null),
        AnalysisMatch(2, 2, null, 90, 2, 0, 0, 0.1, 0.1, null)
    )
    val complete = AnalysisWindows.summarize(listOf(1, 2, 3), matches, historyComplete = true)
    check("summarize adds points across matches", complete.points == 10, { "got ${complete.points}" })
    check("summarize adds minutes across matches", complete.minutes == 180, { "got ${complete.minutes}" })
    check("summarize empty window is not complete",
        AnalysisWindows.summarize(emptyList(), matches, historyComplete = true).complete.not())

    check("tiedExtremes on empty list", AnalysisWindows.tiedExtremes(emptyList<Int>()) { it }.first.isEmpty())
}

private fun plannerFixturesAndProjection() {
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

    check("resolveUpcomingGameweeks picks distinct upcoming GWs in order",
        resolveUpcomingGameweeks(fixtures, currentEventHint = 4, count = 3) == listOf(5, 6, 7))
    check("resolveUpcomingGameweeks falls back when fixtures are empty",
        resolveUpcomingGameweeks(emptyList(), currentEventHint = 10, count = 3) == listOf(11, 12, 13))

    val gw5Fix = resolvePlayerGwFixtures(teamId = 1, gw = 5, fixtures = fixtures, teamsMap = teamsMap)
    check("resolvePlayerGwFixtures maps opponent, home flag & difficulty",
        gw5Fix.size == 1 && gw5Fix[0].opponentShortName == "CHE" && gw5Fix[0].isHome && gw5Fix[0].difficulty == 2)

    val gw6Fix = resolvePlayerGwFixtures(teamId = 1, gw = 6, fixtures = fixtures, teamsMap = teamsMap)
    check("resolvePlayerGwFixtures detects Double GW", gw6Fix.size == 2)

    check("resolveNextDifficulties returns upcoming difficulty run",
        resolveNextDifficulties(teamId = 1, fromGw = 5, fixtures = fixtures, limit = 3) == listOf(2, 4, 2))

    val pAvailable = player(10, team = 1, form = "5.0", ppg = "5.0", status = "a")
    val pInjured = player(11, team = 1, form = "5.0", ppg = "5.0", status = "i")
    val pDoubtful = player(12, team = 1, form = "5.0", ppg = "5.0", status = "d")

    val ptsEasyHome = projectPlayerGwPoints(pAvailable, gw5Fix)
    val ptsHardAway = projectPlayerGwPoints(pAvailable, listOf(gw6Fix[0]))
    val ptsDoubleGw = projectPlayerGwPoints(pAvailable, gw6Fix)

    check("projectPlayerGwPoints scores easy home fixture higher than hard away",
        ptsEasyHome > ptsHardAway, { "home=$ptsEasyHome away=$ptsHardAway" })
    check("projectPlayerGwPoints sums double gameweek fixtures",
        ptsDoubleGw > ptsEasyHome, { "dgw=$ptsDoubleGw single=$ptsEasyHome" })
    check("projectPlayerGwPoints returns 0 for blank GW",
        projectPlayerGwPoints(pAvailable, emptyList()) == 0.0)
    check("projectPlayerGwPoints returns 0 for injured player",
        projectPlayerGwPoints(pInjured, gw5Fix) == 0.0)
    check("projectPlayerGwPoints discounts doubtful player",
        projectPlayerGwPoints(pDoubtful, gw5Fix) < ptsEasyHome)
}

private fun plannerFormationAndSwaps() {
    // 1 GK (1), 4 DEF (2..5), 4 MID (6..9), 2 FWD (10..11) + Bench: 12(GK), 13(DEF), 14(MID), 15(FWD)
    val positions = listOf(1, 2, 2, 2, 2, 3, 3, 3, 3, 4, 4, 1, 2, 3, 4)
    val playersById = (1..15).associateWith { id ->
        player(id, team = id, position = positions[id - 1])
    }
    val squadIds = (1..15).toList()

    check("isValidStartingXi accepts legal 4-4-2", isValidStartingXi(squadIds.take(11), playersById))
    check("isValidStartingXi rejects lineup without goalkeeper",
        !isValidStartingXi(listOf(13, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11), playersById))
    check("isValidStartingXi rejects fewer than 3 defenders",
        !isValidStartingXi(listOf(1, 2, 3, 14, 15, 6, 7, 8, 9, 10, 11), playersById))

    check("validSwapTargetsFor allows GK swap only with bench GK",
        validSwapTargetsFor(1, squadIds, playersById) == setOf(12))
    check("validSwapTargetsFor allows outfield starter swap with outfield bench",
        validSwapTargetsFor(10, squadIds, playersById) == setOf(13, 14, 15))

    // تشكيلة 4-5-1 بمهاجم وحيد (10): لا يُسمح بتبديله إلا مع المهاجم الاحتياطي (15)
    val singleFwdPlayers = playersById.toMutableMap().apply {
        this[11] = player(11, team = 11, position = 3)
    }
    check("validSwapTargetsFor prevents leaving 0 forwards",
        validSwapTargetsFor(10, squadIds, singleFwdPlayers) == setOf(15))
}

private fun plannerCandidates() {
    val out = player(6, team = 2, position = 3, cost = 70)
    val all = listOf(
        out,
        player(20, team = 3, position = 3, cost = 75, form = "6.5"), // صالح وفي حدود الميزانية (bank 5 + 70 = 75)
        player(21, team = 4, position = 3, cost = 85, form = "8.0"), // أغلى من الميزانية
        player(22, team = 5, position = 4, cost = 60, form = "7.0"), // مركز مختلف (مهاجم)
        player(23, team = 7, position = 3, cost = 50),
        player(24, team = 7, position = 3, cost = 50),
        player(25, team = 7, position = 3, cost = 50),
        player(26, team = 7, position = 3, cost = 50) // رابع لاعب من نفس النادي (team 7)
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

    check("findReplacementCandidates includes valid within-budget option", 20 in candidates, { "got $candidates" })
    check("findReplacementCandidates excludes over-budget option", 21 !in candidates)
    check("findReplacementCandidates excludes wrong position", 22 !in candidates)
    check("findReplacementCandidates excludes players already in squad", 23 !in candidates)
    check("findReplacementCandidates enforces max 3 players per club", 26 !in candidates)
}

private fun plannerTimeline() {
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
                PlannedTransfer(outId = 6, inId = 20), // تكلفة إضافية 10 (60 - 50)
                PlannedTransfer(outId = 7, inId = 21)  // صفقة ثانية في نفس الجولة -> -4 hit
            ),
            swaps = listOf(11 to 14), // تبديل 11 للدكة وإشراك 14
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

    check("buildPlannerTimeline builds all requested GWs", timeline.size == 3)

    val gw10 = timeline[0]
    val gw11 = timeline[1]
    val gw12 = timeline[2]

    check("GW10 updates bank after transfers", gw10.bankAfterTenths == 10, { "got ${gw10.bankAfterTenths}" })
    check("GW10 charges -4 hit for extra transfer", gw10.hitPoints == 4, { "got ${gw10.hitPoints}" })
    check("GW10 applies bench swap into starting XI", 14 in gw10.squadIds.take(11) && 11 in gw10.squadIds.drop(11))
    check("GW10 updates captaincy", gw10.captainId == 20)

    check("GW11 cascades transferred players and bank",
        20 in gw11.squadIds && 21 in gw11.squadIds && gw11.bankAfterTenths == 10)
    check("GW11 resets free transfers to 1 after consuming all in GW10", gw11.freeTransfersAvailable == 1)
    check("GW12 rolls over unused free transfer to 2", gw12.freeTransfersAvailable == 2)

    // اختبار تجاوز الميزانية وقاعدة 3 لاعبين من نفس النادي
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
                    PlannedTransfer(6, 22), // 120 - 50 = 70 > bank 10 -> overBudget
                    PlannedTransfer(2, 23), // team 3 (#2)
                    PlannedTransfer(4, 24), // team 3 (#3)
                    PlannedTransfer(5, 25)  // team 3 (#4) -> clubLimitBreached
                )
            )
        )
    )
    check("buildPlannerTimeline flags overBudget", invalidTimeline[0].overBudget)
    check("buildPlannerTimeline flags clubLimitBreached", invalidTimeline[0].clubLimitBreached)
}

private fun autoSubs() {
    // حارس أساسي غايب (ماتشه خلص بـ0 دقيقة) وحارس الدكة لعب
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
    // دكة FPL الحقيقية multiplier = 0 (غير بتلعب) — ده اللي بيفرّق بين التشكيلة العادية والـBench Boost
    val picks = starters.mapIndexed { i, p -> pick(p.id, i + 1) } +
            bench.mapIndexed { i, p -> pick(p.id, i + 12, multiplier = 0) }
    val squad = buildSquadForMode(
        players = starters + bench,
        managerPicks = picks,
        mode = SquadDisplayMode.MY_TEAM,
        teamStatuses = statuses
    )
    check("auto-sub replaces absent goalkeeper",
        squad.goalkeepers.map { it.id } == listOf(12), { "got ${squad.goalkeepers.map { it.id }}" })
    check("auto-sub reports the swap",
        squad.autoSubInIds.contains(12) && squad.autoSubOutIds.contains(1),
        { "in=${squad.autoSubInIds} out=${squad.autoSubOutIds}" })
    check("auto-sub keeps eleven starters",
        squad.goalkeepers.size + squad.defenders.size + squad.midfielders.size + squad.forwards.size == 11)

    // احترام قواعد التشكيل: مهاجمين غايبين والبدلاء وسط فقط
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
    check("auto-sub keeps at least one forward",
        squad2.forwards.isNotEmpty(), { "forwards=${squad2.forwards.map { it.id }}" })
    check("auto-sub never leaves an illegal formation",
        squad2.defenders.size in 3..5 && squad2.midfielders.size in 2..5 && squad2.forwards.size in 1..3,
        { "d=${squad2.defenders.size} m=${squad2.midfielders.size} f=${squad2.forwards.size}" })
}

private fun benchBoost() {
    val starters = (1..11).map { player(it, team = it, position = if (it == 1) 1 else 3) }
    val bench = listOf(player(12, team = 12, position = 1))
    val picks = starters.mapIndexed { i, p -> pick(p.id, i + 1, multiplier = 1) } + pick(12, 12, multiplier = 1)
    val squad = buildSquadForMode(
        starters + bench, picks, SquadDisplayMode.MY_TEAM,
        (1..12).associateWith { MatchStatus.FINISHED },
        activeChip = "bboost"
    )
    check("bench boost disables auto-subs", squad.autoSubInIds.isEmpty() && squad.autoSubOutIds.isEmpty())
    check("bench boost keeps bench", squad.bench.map { it.id } == listOf(12))
}

private fun captainFallback() {
    val starters = listOf(
        player(1, team = 1, position = 1, gwMinutes = 90, gwMinutesKnown = true),
        player(2, team = 2, position = 2, gwMinutes = 0, gwMinutesKnown = true) // captain did not play
    ) + (3..11).map { player(it, team = it, position = 3, gwMinutes = 90, gwMinutesKnown = true) }
    val bench = listOf(player(12, team = 12, position = 3, gwMinutes = 90, gwMinutesKnown = true))
    val picks = starters.mapIndexed { i, p ->
        pick(p.id, i + 1, multiplier = if (p.id == 2) 2 else 1, captain = p.id == 2, vice = p.id == 3)
    } + pick(12, 12, multiplier = 0)
    val squad = buildSquadForMode(
        starters + bench, picks, SquadDisplayMode.MY_TEAM,
        (1..12).associateWith { MatchStatus.FINISHED }
    )
    check("captaincy moves to the vice when the captain blanks",
        squad.captainId == 3, { "got ${squad.captainId}" })
}

private fun dtoJson() {
    val gson = Gson()

    // عيّنة من /api/bootstrap-static/ بنفس أسماء الحقول الحقيقية
    val bootstrapJson = """
        {"elements":[{"id":308,"web_name":"Salah","team":11,"element_type":3,"now_cost":131,
          "total_points":210,"event_points":12,"selected_by_percent":"31.4","form":"7.5",
          "points_per_game":"6.8","goals_scored":18,"assists":9,"bonus":22,"clean_sheets":7,
          "minutes":2700,"starts":30,"own_goals":0,"expected_goals":"17.20","expected_assists":"8.10",
          "expected_goal_involvements":"25.30","ict_index":"250.0","transfers_in_event":12000,
          "transfers_out_event":3000,"cost_change_event":2,"team_code":14,"code":118748,
          "status":"a","news":""}],
         "teams":[{"id":11,"code":14,"name":"Liverpool","short_name":"LIV"}],
         "events":[{"id":1,"name":"GW1","deadline_time":"2026-08-15T10:30:00Z","is_current":false,
                    "is_previous":true,"is_next":false,"finished":true,"average_entry_score":52},
                   {"id":2,"name":"GW2","deadline_time":"2026-08-22T10:30:00Z","is_current":true,
                    "is_previous":false,"is_next":false,"finished":false}]}
    """.trimIndent()

    val bootstrap = gson.fromJson(bootstrapJson, com.example.fawrikapl.core.model.BootstrapResponse::class.java)
    val p = bootstrap.elements.first()
    check("bootstrap maps web_name", p.name == "Salah", { "got '${p.name}'" })
    check("bootstrap maps team id", p.teamId == 11, { "got ${p.teamId}" })
    check("bootstrap maps now_cost", p.nowCost == 131, { "got ${p.nowCost}" })
    check("bootstrap maps event_points", p.gwPoints == 12, { "got ${p.gwPoints}" })
    check("bootstrap maps selected_by_percent", p.ownership == "31.4", { "got ${p.ownership}" })
    check("bootstrap maps points_per_game", p.pointsPerGame == "6.8", { "got ${p.pointsPerGame}" })
    check("bootstrap maps transfers_in_event", p.transfersInEvent == 12000, { "got ${p.transfersInEvent}" })
    check("bootstrap maps team_code", p.teamCode == 14, { "got ${p.teamCode}" })
    check("bootstrap keeps status/news", p.status == "a" && p.news.isEmpty())
    check("bootstrap price helper", kotlin.math.abs(p.price - 13.1) < 1e-9, { "got ${p.price}" })
    check("bootstrap teams map", bootstrap.teams.first().shortName == "LIV")
    check("bootstrap resolves current gw", bootstrap.events.resolveCurrent()?.id == 2)

    // عيّنة من /api/entry/{id}/event/{gw}/picks/
    val picksJson = """
        {"active_chip":null,
         "picks":[{"element":308,"position":1,"multiplier":2,"is_captain":true,"is_vice_captain":false},
                  {"element":101,"position":12,"multiplier":0,"is_captain":false,"is_vice_captain":false}],
         "entry_history":{"points":64,"total_points":812,"overall_rank":150000,"event_transfers_cost":4,"bank":17,"value":1004}}
    """.trimIndent()

    val picksRes = gson.fromJson(picksJson, ManagerPicksResponse::class.java)
    check("picks maps element/position", picksRes.picks?.first()?.element == 308 && picksRes.picks?.first()?.position == 1)
    check("picks maps captain flag", picksRes.picks?.first()?.isCaptain == true)
    check("picks maps multiplier", picksRes.picks?.first()?.multiplier == 2)
    check("picks maps entry history", picksRes.entryHistory?.totalPoints == 812 && picksRes.entryHistory?.transfersCost == 4)
    check("bank DTO reads entry_history.bank", picksRes.entryHistory?.bank == 17,
        detail = { "got ${picksRes.entryHistory?.bank}" })
    val dto = picksRes.picks!!.first().toPickDto()
    check("toPickDto keeps element/position", dto.playerId == 308 && dto.pitchPosition == 1)
}