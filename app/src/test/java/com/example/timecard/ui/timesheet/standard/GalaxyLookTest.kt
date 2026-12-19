package com.example.timecard.ui.timesheet.standard

import com.example.timecard.ui.theme.ACCENT_UNLOCKS
import com.example.timecard.ui.theme.GalaxySkin
import com.example.timecard.ui.theme.GalaxyTimecardColors
import com.example.timecard.ui.theme.accentColorFor
import com.example.timecard.ui.theme.withAccent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class GalaxyLookTest {

    @Test
    fun `galaxy keeps its old key and unlock item`() {
        assertSame(GalaxySkin.Galaxy, GalaxySkin.forKey("starwars"))
        assertNull(GalaxySkin.forKey("oregonrain"))
        assertNotNull(accentColorFor("starwars"))
        assertEquals("accent_starwars", ACCENT_UNLOCKS.associate { it.first to it.third }["starwars"])
    }

    @Test
    fun `the galaxy skin reaches the standard look and survives an accent change`() {
        assertTrue(GalaxyTimecardColors.isDark)
        assertNull(GalaxyTimecardColors.christmas)
        assertNull(GalaxyTimecardColors.rain)
        assertSame(GalaxySkin.Galaxy, standardLookFromTimecard(GalaxyTimecardColors).galaxy)
        assertSame(GalaxySkin.Galaxy, GalaxyTimecardColors.withAccent(GalaxyTimecardColors.accent).galaxy)
        assertNull(standardLookFromTimecard(GalaxyTimecardColors).rain)
    }

    @Test
    fun `jump words`() {
        assertEquals(JumpWords("8.25 hours to go", "79% charged", (31.75 / 40.0).toFloat()), jumpWords(31.75))
        assertEquals("1 hour to go", jumpWords(39.0).line)
        assertEquals("2.5 hours to go", jumpWords(37.5).line)
        assertEquals("Ready to jump", jumpWords(40.0).line)
        assertEquals("100% charged", jumpWords(40.0).charged)
        assertEquals("99% charged", jumpWords(39.9).charged)
        assertEquals("Ready, and 3 hours over", jumpWords(43.0).line)
        assertEquals(1f, jumpWords(43.0).fill, 0f)
        assertEquals("Charging starts with your first hours", jumpWords(0.0).line)
        assertEquals("0% charged", jumpWords(0.0).charged)
    }
}
