package com.example.timecard.ui.timesheet.standard

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

/** The Silent Night village: houses must stand on the drawn hill line, not a fixed height. */
class ChristmasVillageTest {

    private fun quad(a: Float, c: Float, b: Float, t: Float): Float {
        val m = 1f - t
        return m * m * a + 2f * m * t * c + t * t * b
    }

    @Test
    fun surfaceFollowsTheDrawnHillCurve() {
        // Same curve as groundPath: start (0, 0.92) then three quadratic segments.
        val segments = listOf(
            floatArrayOf(0f, 0.92f, 0.18f, 0.87f, 0.38f, 0.91f),
            floatArrayOf(0.38f, 0.91f, 0.60f, 0.95f, 0.78f, 0.89f),
            floatArrayOf(0.78f, 0.89f, 0.90f, 0.86f, 1.00f, 0.915f),
        )
        for (seg in segments) {
            val (sx, sy, cx, cy, ex) = seg
            val ey = seg[5]
            for (i in 0..20) {
                val t = i / 20f
                val x = quad(sx, cx, ex, t)
                val y = quad(sy, cy, ey, t)
                assertEquals("hill y at x=$x", y, hillSurfaceY(x), 1e-4f)
            }
        }
    }

    @Test
    fun endsAndOutOfRangeClampToTheHillEnds() {
        assertEquals(0.92f, hillSurfaceY(0f), 1e-5f)
        assertEquals(0.915f, hillSurfaceY(1f), 1e-5f)
        assertEquals(hillSurfaceY(0f), hillSurfaceY(-0.5f), 1e-6f)
        assertEquals(hillSurfaceY(1f), hillSurfaceY(1.5f), 1e-6f)
    }

    @Test
    fun middleHousesFollowTheDipInsteadOfFloatingAboveIt() {
        // The old layout put every house near 0.915 of the height; the dip between 0.5 and 0.7
        // is lower than that, which left the middle houses hanging in the air.
        val middle = VILLAGE_SPOTS.filter { it in 0.5f..0.7f }
        assertTrue("expected houses in the dip", middle.isNotEmpty())
        middle.forEach { fx -> assertTrue("house at $fx must sit lower than the old line", hillSurfaceY(fx) > 0.915f) }
    }

    @Test
    fun surfaceHasNoJumps() {
        var prev = hillSurfaceY(0f)
        for (i in 1..1000) {
            val y = hillSurfaceY(i / 1000f)
            assertTrue("jump at ${i / 1000f}", abs(y - prev) < 0.002f)
            prev = y
        }
    }

    @Test
    fun houseFootprintsStayBuriedAcrossPortraitAndLandscapeLayouts() {
        val viewports = listOf(320f to 900f, 824f to 1318f, 1318f to 824f)
        for ((width, height) in viewports) {
            val houses = villageHouseLayout(width, height, dpPx = 1f)
            assertEquals(7, houses.size)
            for (house in houses) {
                val surfaceAtCenter = hillSurfaceY(house.centerX / width) * height
                assertEquals("house sinks slightly at its center", surfaceAtCenter + 3f, house.floorY, 0.001f)
                assertEquals("the footing continues behind the hill to the bottom", height, house.wallBottomY, 0f)
                assertTrue(house.floorY - house.wallHeight < surfaceAtCenter)
            }
        }
    }
}
