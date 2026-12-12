package com.example.timecard.ui.theme

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SurfaceSnowSimulationTest {
    @Test
    fun snowBuildsGraduallyOnBothNarrowAndWideSurfaces() {
        for (width in listOf(76f, 740f)) {
            val snow = SurfaceSnowSimulation(width, 20f)
            assertEquals(0f, snow.pile.sum(), 0f)
            repeat(120) { snow.step(1f / 60f) }
            val early = snow.pile.average()
            repeat(1_200) { snow.step(1f / 60f) }
            assertTrue("snow should accumulate at width $width", snow.pile.average() > early + 1.0)
            val maxDepth = if (width < 100f) 5.1f else 8f
            assertTrue("the pile should stay shallow", snow.pile.all { it in 0f..maxDepth })
        }
    }

    @Test
    fun roundedEndsShedClumpsThatFallOffTheSurface() {
        val snow = SurfaceSnowSimulation(76f, 20f)
        assertEquals(0f, snow.edgeAt(38f), 0f)
        assertEquals(20f, snow.edgeAt(0f), 0f)

        var clump: SurfaceSnowSimulation.Clump? = null
        repeat(2_400) {
            snow.step(1f / 60f)
            if (clump == null) clump = snow.clumps.firstOrNull { it.x < 0f || it.x > snow.width }
        }
        val fallen = checkNotNull(clump) { "expected the rounded end to shed snow" }
        assertTrue(fallen.y > 20f)
        assertFalse(fallen in snow.clumps)
    }

    @Test
    fun aStoppedClockLeavesTheSnowInPlace() {
        val snow = SurfaceSnowSimulation(76f, 20f)
        repeat(300) { snow.step(1f / 60f) }
        val pile = snow.pile.toList()
        val flakes = snow.flakes.map { it.x to it.y }
        snow.step(0f)
        assertEquals(pile, snow.pile.toList())
        assertEquals(flakes, snow.flakes.map { it.x to it.y })
    }
}
