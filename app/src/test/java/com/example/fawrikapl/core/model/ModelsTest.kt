package com.example.fawrikapl.core.model

import com.google.gson.Gson
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * اختبارات وحدة لنماذج البيانات والـ DTOs وتحويلات JSON (JVM فقط، بدون Android).
 */
class ModelsTest {

    private fun pick(
        id: Int,
        multiplier: Int,
        position: Int = 1,
        captain: Boolean = false,
        vice: Boolean = false
    ) = PickDto(
        playerId = id,
        pitchPosition = position,
        multiplier = multiplier,
        isCaptain = captain,
        isViceCaptain = vice
    )

    @Test
    fun squadPoints_appliesMultipliers_andIgnoresBenchAndMissingPlayers() {
        val picks = listOf(
            pick(1, multiplier = 2, captain = true),
            pick(2, multiplier = 1),
            pick(3, multiplier = 0),
            pick(99, multiplier = 1)
        )
        val points = mapOf(1 to 10, 2 to 5, 3 to 20)
        // 10*2 + 5*1 + 20*0 + (لاعب مفقود = 0)
        assertEquals(25, calculateSquadPoints(picks, points))
        assertEquals(0, calculateSquadPoints(listOf(pick(99, multiplier = 1, position = 3)), points))
    }

    @Test
    fun squadPoints_emptyPicks_isZero() {
        assertEquals(0, calculateSquadPoints(emptyList(), mapOf(1 to 10)))
    }

    @Test
    fun validManagerId_acceptsOnlyPositive() {
        assertEquals(5, validManagerId(5))
        assertEquals(42, validManagerId(42))
        assertNull(validManagerId(0))
        assertNull(validManagerId(-3))
    }

    private fun gw(id: Int, current: Boolean = false, previous: Boolean = false) =
        GameweekDto(id = id, isCurrent = current, isPrevious = previous)

    @Test
    fun resolveCurrent_prefersCurrent_thenPrevious_thenFirst() {
        assertEquals(
            2,
            listOf(gw(1, previous = true), gw(2, current = true), gw(3)).resolveCurrent()?.id
        )
        assertEquals(5, listOf(gw(5, previous = true), gw(6)).resolveCurrent()?.id)
        assertEquals(1, listOf(gw(1), gw(2)).resolveCurrent()?.id)
        assertNull(emptyList<GameweekDto>().resolveCurrent())
    }

    @Test
    fun fixtureIsFinished_coversProvisional() {
        val base = FixtureDto(id = 1, event = 1, teamH = 1, teamA = 2)
        assertFalse(base.isFinished)
        assertTrue(base.copy(finished = true).isFinished)
        assertTrue(base.copy(finishedProvisional = true).isFinished)
    }

    @Test
    fun playerDto_priceAndPositionName() {
        val p = PlayerDto(id = 1, nowCost = 125, position = 3)
        assertEquals(12.5, p.price, 0.0001)
        assertEquals("MID", p.positionName)
        assertEquals("GKP", p.copy(position = 1).positionName)
        assertEquals("DEF", p.copy(position = 2).positionName)
        assertEquals("FWD", p.copy(position = 4).positionName)
    }

    @Test
    fun bootstrapResponse_gsonDeserialization_mapsFieldsCorrectly() {
        val gson = Gson()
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

        val bootstrap = gson.fromJson(bootstrapJson, BootstrapResponse::class.java)
        val p = bootstrap.elements.first()

        assertEquals("Salah", p.name)
        assertEquals(11, p.teamId)
        assertEquals(131, p.nowCost)
        assertEquals(12, p.gwPoints)
        assertEquals("31.4", p.ownership)
        assertEquals("6.8", p.pointsPerGame)
        assertEquals(12000, p.transfersInEvent)
        assertEquals(14, p.teamCode)
        assertEquals("a", p.status)
        assertTrue(p.news.isEmpty())
        assertEquals(13.1, p.price, 1e-9)
        assertEquals("LIV", bootstrap.teams.first().shortName)
        assertEquals(2, bootstrap.events.resolveCurrent()?.id)
    }

    @Test
    fun managerPicksResponse_gsonDeserialization_andToPickDto() {
        val gson = Gson()
        val picksJson = """
            {"active_chip":null,
             "picks":[{"element":308,"position":1,"multiplier":2,"is_captain":true,"is_vice_captain":false},
                      {"element":101,"position":12,"multiplier":0,"is_captain":false,"is_vice_captain":false}],
             "entry_history":{"points":64,"total_points":812,"overall_rank":150000,"event_transfers_cost":4,"bank":17,"value":1004}}
        """.trimIndent()

        val picksRes = gson.fromJson(picksJson, ManagerPicksResponse::class.java)
        val firstRaw = picksRes.picks?.first()
        assertNotNull(firstRaw)
        assertEquals(308, firstRaw!!.element)
        assertEquals(1, firstRaw.position)
        assertTrue(firstRaw.isCaptain)
        assertEquals(2, firstRaw.multiplier)

        assertEquals(812, picksRes.entryHistory?.totalPoints)
        assertEquals(4, picksRes.entryHistory?.transfersCost)
        assertEquals(17, picksRes.entryHistory?.bank)

        val dto = firstRaw.toPickDto()
        assertEquals(308, dto.playerId)
        assertEquals(1, dto.pitchPosition)
        assertEquals(2, dto.multiplier)
        assertTrue(dto.isCaptain)
        assertFalse(dto.isViceCaptain)
    }
}
