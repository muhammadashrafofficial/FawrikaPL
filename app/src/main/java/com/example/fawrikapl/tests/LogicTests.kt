// ==========================================
// tests/LogicTests.kt
// ==========================================
// اختبارات للدوال النقية (بدون Android ولا شبكة ولا مكتبات خارجية).
// التشغيل:
//   kotlinc -cp gson.jar tests/LogicTests.kt core/model/*.kt \
//       features/home/home_cards/SquadBuilder.kt features/home/analysis/AnalysisWindows.kt \
//       features/home/analysis/TeamAnalysisCalculator.kt features/home/analysis/TeamAnalysisRepository.kt \
//       features/home/chips/ChipsPlannerCalculator.kt features/home/transfers/TransferPlannerCalculator.kt \
//       core/localization/*.kt main_activity/MainUiState.kt features/alanejila/AlaNejilaLogic.kt -include-runtime -d tests.jar
//   java -cp tests.jar:gson.jar com.example.fawrikapl.tests.LogicTestsKt
//
// الملف مش جزء من موديول التطبيق: مفيش أي اعتماديات جديدة على الـbuild.

package com.example.fawrikapl.tests

import com.example.fawrikapl.core.model.ChipUsageRawDto
import com.example.fawrikapl.core.model.FixtureDto
import com.example.fawrikapl.core.model.GameweekDto
import com.example.fawrikapl.core.model.MatchStatus
import com.example.fawrikapl.core.model.PickDto
import com.example.fawrikapl.core.model.PlayerDto
import com.example.fawrikapl.core.model.SquadDisplayMode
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
import com.example.fawrikapl.features.home.chips.ChipType
import com.example.fawrikapl.features.home.chips.buildChipsPlan
import com.example.fawrikapl.features.home.chips.chipHalf
import com.example.fawrikapl.features.home.chips.isChipAvailableInHalf
import com.example.fawrikapl.features.home.home_cards.buildSquadForMode
import com.example.fawrikapl.features.home.transfers.CandidateSort
import com.example.fawrikapl.features.home.transfers.PlannedMove
import com.example.fawrikapl.features.home.transfers.buildOutlooks
import com.example.fawrikapl.features.home.transfers.replacementCandidates
import com.example.fawrikapl.features.home.transfers.summarize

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
    transferOutlooks()
    transferCandidates()
    transferSummary()
    autoSubs()
    benchBoost()
    captainFallback()
    chips()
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

private fun transferOutlooks() {
    val fixtures = listOf(
        fixture(1, 5, home = 1, away = 2, hDiff = 2, aDiff = 4),
        fixture(2, 6, home = 3, away = 1, hDiff = 3, aDiff = 5),
        fixture(3, 9, home = 1, away = 4) // outside the lookahead window
    )
    val p = player(10, team = 1, form = "4.0", ppg = "4.0")
    val outlook = buildOutlooks(listOf(p), fixtures, startGw = 5)[10]
    check("buildOutlooks counts only window fixtures", outlook != null && outlook.upcomingDifficulties == listOf(2, 5),
        { "got ${outlook?.upcomingDifficulties}" })
    check("buildOutlooks averages per gameweek", outlook != null && kotlin.math.abs(outlook.xPtsPerGw - 2.0) < 1e-9,
        { "got ${outlook?.xPtsPerGw}" })
    check("buildOutlooks blank team has zero xPts",
        buildOutlooks(listOf(player(11, team = 20)), fixtures, 5)[11]?.xPtsPerGw == 0.0)
}

private fun transferCandidates() {
    val out = player(1, team = 2, position = 3, cost = 50)
    val all = listOf(
        out,
        player(2, team = 3, position = 3, cost = 55),   // within budget (bank 10)
        player(3, team = 4, position = 3, cost = 65),   // over budget
        player(4, team = 5, position = 4, cost = 45),   // wrong position
        player(5, team = 6, position = 3, cost = 40, status = "i"), // injured
        player(6, team = 7, position = 3, cost = 40),
        player(7, team = 7, position = 3, cost = 40),
        player(8, team = 7, position = 3, cost = 40)
    )
    val squad = setOf(1, 6, 7, 8) // 7,8 in squad; team 7 already has 2 in squad after out
    val result = replacementCandidates(out, all, squad, bankTenths = 10, outlooks = emptyMap(), sort = CandidateSort.PRICE)
    val ids = result.map { it.id }
    check("replacementCandidates excludes over-budget", 3 !in ids, { "got $ids" })
    check("replacementCandidates excludes other positions", 4 !in ids)
    check("replacementCandidates excludes unavailable", 5 !in ids)
    check("replacementCandidates excludes squad members", 6 !in ids && 7 !in ids)
    check("replacementCandidates keeps valid option", 2 in ids, { "got $ids" })

    val capped = replacementCandidates(
        player(20, team = 2, position = 3, cost = 50), all, setOf(6, 7, 8),
        bankTenths = 100, outlooks = emptyMap(), sort = CandidateSort.PRICE
    ).map { it.id }
    check("replacementCandidates respects 3-per-club", capped.none { it in setOf(6, 7, 8) }, { "got $capped" })
}

private fun transferSummary() {
    val players = mapOf(
        1 to player(1, cost = 50), 2 to player(2, cost = 60),
        3 to player(3, cost = 40), 4 to player(4, cost = 55)
    )
    val moves = listOf(PlannedMove(1, 2), PlannedMove(3, 4), PlannedMove(1, null))
    val s = summarize(moves, players, setOf(1, 3, 9), bankBeforeTenths = 20, freeTransfers = 1, outlooks = emptyMap())
    check("summarize counts completed moves only", s.completedMoves == 2, { "got ${s.completedMoves}" })
    check("summarize charges hits above free transfers", s.hitPoints == 4, { "got ${s.hitPoints}" })
    check("summarize bank math", s.bankAfterTenths == 20 + (50 - 60) + (40 - 55), { "got ${s.bankAfterTenths}" })
    check("summarize flags over budget", s.overBudget)

    val unmatched = summarize(
        listOf(PlannedMove(1, 2), PlannedMove(7, 8)),
        mapOf(1 to player(1, cost = 50), 2 to player(2, cost = 60)),
        setOf(1, 7), bankBeforeTenths = 20, freeTransfers = 1, outlooks = emptyMap()
    )
    check("summarize ignores moves with unknown players", unmatched.completedMoves == 1 && unmatched.hitPoints == 0 &&
            unmatched.bankAfterTenths == 10,
        { "got moves=${unmatched.completedMoves} hit=${unmatched.hitPoints} bank=${unmatched.bankAfterTenths}" })

    val breach = summarize(
        listOf(PlannedMove(1, 2)),
        mapOf(
            1 to player(1, team = 9),
            2 to player(2, team = 7),
            6 to player(6, team = 7),
            7 to player(7, team = 7),
            8 to player(8, team = 7)
        ),
        setOf(1, 6, 7, 8), 100, 1, emptyMap()
    )
    check("summarize flags club limit breach", breach.clubLimitBreached)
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
    val gson = com.google.gson.Gson()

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

    val picksRes = gson.fromJson(picksJson, com.example.fawrikapl.core.model.ManagerPicksResponse::class.java)
    check("picks maps element/position", picksRes.picks?.first()?.element == 308 && picksRes.picks?.first()?.position == 1)
    check("picks maps captain flag", picksRes.picks?.first()?.isCaptain == true)
    check("picks maps multiplier", picksRes.picks?.first()?.multiplier == 2)
    check("picks maps entry history", picksRes.entryHistory?.totalPoints == 812 && picksRes.entryHistory?.transfersCost == 4)
    val bankRes = gson.fromJson(picksJson, com.example.fawrikapl.core.model.ManagerPicksBankResponse::class.java)
    check("bank DTO reads entry_history.bank", bankRes.entryHistory?.bank == 17,
        { "got ${bankRes.entryHistory?.bank}" })

    val dto = picksRes.picks!!.first().toPickDto()
    check("toPickDto keeps element/position", dto.playerId == 308 && dto.pitchPosition == 1)
}

private fun chips() {
    check("chipHalf splits at GW19", chipHalf(19) == 1 && chipHalf(20) == 2)
    val history = listOf(ChipUsageRawDto("wildcard", 5))
    check("used chip is unavailable in its half", !isChipAvailableInHalf(ChipType.WILDCARD, 1, history))
    check("used chip stays available in the other half", isChipAvailableInHalf(ChipType.WILDCARD, 2, history))
    check("unused chip is available", isChipAvailableInHalf(ChipType.BENCH_BOOST, 1, history))

    val plan = buildChipsPlan(
        fixtures = emptyList(),
        picks = listOf(pick(1, 1, multiplier = 2, captain = true)),
        players = listOf(player(1)),
        startGw = 10,
        history = emptyList()
    )
    check("plan covers the horizon", plan.horizon.map { it.gw } == (10..17).toList(),
        { "got ${plan.horizon.map { it.gw }}" })
    check("all chips available with no history", plan.availableNow.size == ChipType.entries.size)
    check("no recommendation without fixtures", plan.best.values.all { it == null })

    val threeFromOneTeam = buildChipsPlan(
        fixtures = listOf(fixture(1, 10, home = 1, away = 2, hDiff = 4, aDiff = 2)),
        picks = listOf(pick(1, 1), pick(2, 2), pick(3, 3)),
        players = listOf(player(1, team = 1), player(2, team = 1), player(3, team = 1)),
        startGw = 10,
        history = emptyList()
    )
    check("hard fixtures counted once per team in the squad",
        threeFromOneTeam.horizon.first { it.gw == 10 }.hardFixtures == 1,
        { "got ${threeFromOneTeam.horizon.first { it.gw == 10 }.hardFixtures}" })
}
