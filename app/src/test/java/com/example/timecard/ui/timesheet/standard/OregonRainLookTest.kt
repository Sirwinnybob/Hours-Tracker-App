package com.example.timecard.ui.timesheet.standard

import com.example.timecard.ui.theme.ACCENT_UNLOCKS
import com.example.timecard.ui.theme.OregonRainTimecardColors
import com.example.timecard.ui.theme.RainSkin
import com.example.timecard.ui.theme.accentColorFor
import com.example.timecard.ui.theme.withAccent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class OregonRainLookTest {

    @Test
    fun `oregon rain is registered with its unlock item`() {
        assertSame(RainSkin.OregonRain, RainSkin.forKey("oregonrain"))
        assertNull(RainSkin.forKey("sweater"))
        assertNotNull(accentColorFor("oregonrain"))
        assertEquals("accent_oregonrain", ACCENT_UNLOCKS.associate { it.first to it.third }["oregonrain"])
    }

    @Test
    fun `the rain skin reaches the standard look and survives an accent change`() {
        assertTrue(OregonRainTimecardColors.isDark)
        assertNull(OregonRainTimecardColors.christmas)
        assertSame(RainSkin.OregonRain, standardLookFromTimecard(OregonRainTimecardColors).rain)
        assertSame(RainSkin.OregonRain, OregonRainTimecardColors.withAccent(OregonRainTimecardColors.accent).rain)
        assertNull(standardLookFromTimecard(OregonRainTimecardColors).christmas)
    }

    @Test
    fun `rain gauge words`() {
        assertEquals(RainGaugeWords("38", "2 hours to a full week", 0.95f), rainGaugeWords(38.0))
        assertEquals("1 hour to a full week", rainGaugeWords(39.0).line)
        assertEquals("37.5", rainGaugeWords(37.5).number)
        assertEquals("2.5 hours to a full week", rainGaugeWords(37.5).line)
        assertEquals("A full week", rainGaugeWords(40.0).line)
        assertEquals("Full, and 3 hours over", rainGaugeWords(43.0).line)
        assertEquals(1f, rainGaugeWords(43.0).fill, 0f)
        assertEquals("Empty so far this week", rainGaugeWords(0.0).line)
        assertEquals(0f, rainGaugeWords(0.0).fill, 0f)
    }
}
