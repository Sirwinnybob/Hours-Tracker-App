package com.example.timecard.ui.timesheet.standard

import com.example.timecard.ui.theme.ACCENT_UNLOCKS
import com.example.timecard.ui.theme.ChristmasSkin
import com.example.timecard.ui.theme.SilentNightTimecardColors
import com.example.timecard.ui.theme.SweaterTimecardColors
import com.example.timecard.ui.theme.accentColorFor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class ChristmasLookTest {

    // ── Themes and looks ─────────────────────────────────────────────────────────

    @Test
    fun `both christmas themes are registered with their unlock items`() {
        assertSame(ChristmasSkin.SilentNight, ChristmasSkin.forKey("silentnight"))
        assertSame(ChristmasSkin.Sweater, ChristmasSkin.forKey("sweater"))
        assertNull(ChristmasSkin.forKey("retro"))
        assertNull(ChristmasSkin.forKey(null))
        assertNotNull(accentColorFor("silentnight"))
        assertNotNull(accentColorFor("sweater"))
        val unlocks = ACCENT_UNLOCKS.associate { it.first to it.third }
        assertEquals("accent_silentnight", unlocks["silentnight"])
        assertEquals("accent_sweater", unlocks["sweater"])
    }

    @Test
    fun `christmas colors carry their skin into the standard look`() {
        assertSame(ChristmasSkin.SilentNight, SilentNightTimecardColors.christmas)
        assertSame(ChristmasSkin.Sweater, SweaterTimecardColors.christmas)
        assertTrue(SilentNightTimecardColors.isDark)
        assertFalse(SweaterTimecardColors.isDark)
        assertSame(ChristmasSkin.SilentNight, standardLookFromTimecard(SilentNightTimecardColors).christmas)
        assertSame(ChristmasSkin.Sweater, standardLookFromTimecard(SweaterTimecardColors).christmas)
    }

    // ── Countdown ────────────────────────────────────────────────────────────────

    @Test
    fun `days until christmas counts to this year then rolls to next`() {
        assertEquals(14, daysUntilChristmas(LocalDate.of(2026, 12, 11)))
        assertEquals(1, daysUntilChristmas(LocalDate.of(2026, 12, 24)))
        assertEquals(0, daysUntilChristmas(LocalDate.of(2026, 12, 25)))
        assertEquals(364, daysUntilChristmas(LocalDate.of(2026, 12, 26)))
        assertEquals(359, daysUntilChristmas(LocalDate.of(2027, 1, 1)))
        // 2028 is a leap year.
        assertEquals(359, daysUntilChristmas(LocalDate.of(2028, 1, 1)))
    }

    @Test
    fun `countdown always says christmas`() {
        for (skin in ChristmasSkin.entries) {
            for (days in listOf(0, 1, 14)) {
                val w = countdownWords(skin, days, "Winston")
                assertTrue(w.word.equals("Christmas", ignoreCase = true))
                val all = (w.label + " " + w.word + " " + w.line).lowercase()
                assertFalse(all.contains("holiday"))
            }
        }
    }

    @Test
    fun `countdown words match the day`() {
        assertEquals("NIGHTS UNTIL", countdownWords(ChristmasSkin.SilentNight, 14, null).label)
        assertEquals("ONE NIGHT UNTIL", countdownWords(ChristmasSkin.SilentNight, 1, null).label)
        assertEquals("TODAY IS", countdownWords(ChristmasSkin.SilentNight, 0, null).label)
        assertEquals("DAYS TO", countdownWords(ChristmasSkin.Sweater, 14, null).label)
        assertEquals("DAY TO", countdownWords(ChristmasSkin.Sweater, 1, null).label)
        assertEquals("IT'S", countdownWords(ChristmasSkin.Sweater, 0, null).label)
        assertEquals("Merry Christmas, Winston!", countdownWords(ChristmasSkin.Sweater, 3, " Winston ").line)
        assertEquals("Merry Christmas!", countdownWords(ChristmasSkin.Sweater, 3, "  ").line)
        assertEquals("Merry Christmas!", countdownWords(ChristmasSkin.Sweater, 3, null).line)
    }

    // ── Snow: battery and frame cap ──────────────────────────────────────────────

    @Test
    fun `snow stops after the idle time and when animations are off`() {
        val touch = 1_000_000L
        assertTrue(snowShouldRun(touch + 1_000, touch, motionAllowed = true, kkcAnimDisabled = false))
        assertTrue(snowShouldRun(touch + SNOW_IDLE_MS - 1, touch, motionAllowed = true, kkcAnimDisabled = false))
        assertFalse(snowShouldRun(touch + SNOW_IDLE_MS, touch, motionAllowed = true, kkcAnimDisabled = false))
        assertFalse(snowShouldRun(touch + 1_000, touch, motionAllowed = false, kkcAnimDisabled = false))
        assertFalse(snowShouldRun(touch + 1_000, touch, motionAllowed = true, kkcAnimDisabled = true))
    }

    @Test
    fun `snow never draws faster than 60 fps`() {
        assertTrue(snowFrameDue(5_000_000L, 0L))
        val last = 1_000_000_000L
        // 120 Hz frame (8.3 ms later) is skipped, a 60 Hz frame (16.7 ms later) draws.
        assertFalse(snowFrameDue(last + 8_333_333L, last))
        assertTrue(snowFrameDue(last + 16_666_667L, last))
        // Count drawn frames over one second of 120 Hz vsync.
        var drawn = 0
        var lastDrawn = 0L
        var t = last
        repeat(120) {
            t += 8_333_333L
            if (snowFrameDue(t, lastDrawn)) { drawn++; lastDrawn = t }
        }
        assertTrue("drew $drawn frames", drawn in 59..61)
    }

    @Test
    fun `snow flakes stay on screen and wrap from bottom to top`() {
        val field = SnowField(count = 40, seed = 7)
        repeat(2_000) { field.step(1f / 60f) }
        for (i in 0 until field.count) {
            assertTrue(field.y[i] in -0.05f..1.05f)
            assertTrue(field.x[i] in -0.05f..1.05f)
        }
    }

    @Test
    fun `a long pause does not make the snow jump`() {
        val a = SnowField(count = 10, seed = 3)
        val b = SnowField(count = 10, seed = 3)
        a.step(5f)      // e.g. after the screen was off
        b.step(0.1f)    // clamp limit
        for (i in 0 until a.count) assertEquals(b.y[i], a.y[i], 0.0001f)
    }

    // ── Extras ───────────────────────────────────────────────────────────────────

    @Test
    fun `sleeps tag counts down and says merry christmas on the day`() {
        assertEquals("14 sleeps till Christmas", sleepsTag(ChristmasSkin.SilentNight, 14))
        assertEquals("1 sleep till Christmas", sleepsTag(ChristmasSkin.SilentNight, 1))
        assertEquals("Merry Christmas!", sleepsTag(ChristmasSkin.SilentNight, 0))
        assertEquals("14 SLEEPS TILL CHRISTMAS", sleepsTag(ChristmasSkin.Sweater, 14))
        assertEquals("14 sleeps", sleepsTag(ChristmasSkin.SilentNight, 14, compact = true))
        assertEquals("1 SLEEP", sleepsTag(ChristmasSkin.Sweater, 1, compact = true))
        assertEquals("MERRY CHRISTMAS!", sleepsTag(ChristmasSkin.Sweater, 0, compact = true))
    }

    @Test
    fun `sleigh flies now and then and only for a few seconds`() {
        assertNull(sleighProgress(0f))
        assertNull(sleighProgress(5.9f))
        assertEquals(0f, sleighProgress(6f)!!, 0.0001f)
        assertEquals(0.5f, sleighProgress(6f + SLEIGH_FLIGHT_S / 2)!!, 0.0001f)
        assertNull(sleighProgress(6f + SLEIGH_FLIGHT_S + 1f))
        assertEquals(0f, sleighProgress(6f + SLEIGH_PERIOD_S)!!, 0.001f)
        // Flying about 7 of every 40 seconds.
        var flying = 0
        for (i in 0 until 4_000) if (sleighProgress(6f + i * 0.01f) != null) flying++
        assertEquals(700.0, flying.toDouble(), 2.0)
    }

    @Test
    fun `snow burst only when a day becomes met`() {
        val before = listOf(true, false, false, false, false, false)
        assertFalse(dayJustMet(null, before))
        assertFalse(dayJustMet(before, before))
        assertTrue(dayJustMet(before, listOf(true, true, false, false, false, false)))
        assertFalse(dayJustMet(listOf(true, true, false, false, false, false), before))
        assertFalse(dayJustMet(before, listOf(true, true)))
    }

    @Test
    fun `a shake needs two hard jolts and then rests`() {
        val d = ShakeDetector()
        val g = 9.81f
        assertFalse(d.onReading(0f, 0f, g, 0))           // resting
        assertFalse(d.onReading(0f, 0f, g * 1.5f, 50))   // a bump
        assertFalse(d.onReading(g * 2.5f, 0f, 0f, 100))  // first jolt
        assertTrue(d.onReading(-g * 2.5f, 0f, 0f, 300))  // second jolt: shake
        assertFalse(d.onReading(g * 2.5f, 0f, 0f, 500))  // resting period
        assertFalse(d.onReading(-g * 2.5f, 0f, 0f, 700))
        // Two jolts too far apart are not a shake.
        val e = ShakeDetector()
        assertFalse(e.onReading(g * 2.5f, 0f, 0f, 10_000))
        assertFalse(e.onReading(g * 2.5f, 0f, 0f, 11_000))
        assertTrue(e.onReading(g * 2.5f, 0f, 0f, 11_300))
    }
}
