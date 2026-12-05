package com.example.fawrikapl.core.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * اختبارات وحدة للمنطق النقي (JVM فقط، بدون Android).
 * ملاحظة: كُتبت بدون القدرة على تشغيلها (المشروع المرفوع بلا ملفات Gradle)؛
 * ضعها في src/test/java/... وشغّلها بـ ./gradlew testDebugUnitTest.
 */
class ModelsTest {

    private fun pick(id: Int, multiplier: Int) = PickDto(playerId = id, multiplier = multiplier)

    @Test
    fun squadPoints_appliesMultipliers_andIgnoresBenchAndMissingPlayers() {
        val picks = listOf(pick(1, 2), pick(2, 1), pick(3, 0), pick(99, 1))
        val points = mapOf(1 to 10, 2 to 5, 3 to 20)
        // 10*2 + 5*1 + 20*0 + (لاعب مفقود = 0)
        assertEquals(25, calculateSquadPoints(picks, points))
    }

    @Test
    fun squadPoints_emptyPicks_isZero() {
        assertEquals(0, calculateSquadPoints(emptyList(), mapOf(1 to 10)))
    }

    @Test
    fun validManagerId_acceptsOnlyPositive() {
        assertEquals(5, validManagerId(5))
        assertNull(validManagerId(0))
        assertNull(validManagerId(-3))
    }

    private fun gw(id: Int, current: Boolean = false, previous: Boolean = false) =
        GameweekDto(id = id, isCurrent = current, isPrevious = previous)

    @Test
    fun resolveCurrent_prefersCurrent_thenPrevious_thenFirst() {
        assertEquals(2, listOf(gw(1, previous = true), gw(2, current = true)).resolveCurrent()?.id)
        assertEquals(1, listOf(gw(1, previous = true), gw(2)).resolveCurrent()?.id)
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
        assertEquals("FWD", p.copy(position = 4).positionName)
    }
}
