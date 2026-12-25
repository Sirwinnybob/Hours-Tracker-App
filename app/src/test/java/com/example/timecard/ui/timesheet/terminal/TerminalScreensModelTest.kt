package com.example.timecard.ui.timesheet.terminal

import com.example.timecard.domain.StatsPeriod
import com.example.timecard.domain.StatsResult
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.ZoneOffset

class TerminalScreensModelTest {

    @Test
    fun `stats command and labels follow the period`() {
        assertEquals("stats --this-week", termStatsCommand(StatsPeriod.ThisWeek))
        assertEquals("stats --2-weeks", termStatsCommand(StatsPeriod.TwoWeeks))
        assertEquals("stats --range 2026-11-01..2026-11-30", termStatsCommand(StatsPeriod.Custom("2026-11-01", "2026-11-30")))
        assertEquals("all time", termPeriodLabel(StatsPeriod.AllTime))
        assertEquals("range...", termPeriodLabel(StatsPeriod.Custom("a", "b")))
    }

    @Test
    fun `stats keys point at the right periods`() {
        val keys = termStatsKeys(snowball = true).associate { it.number to it.action }
        assertEquals("period_0", keys[1])
        assertEquals("period_5", keys[5])
        assertEquals(StatsPeriod.AllTime, TERM_STATS_PERIODS[5])
        assertEquals("range", keys[6])
        assertEquals("grep", keys[7])
        assertEquals(TermActions.SNOWBALL, keys[8])
        assertEquals(TermActions.HELP, keys[9])
        assertEquals(TermActions.BACK, keys[10])
    }

    @Test
    fun `summary figures match the stats screen sums`() {
        val s = termStatsSummary(totalHours = 40.0, shopHours = 10.0, jobCount = 3, workDays = 6)
        assertEquals(25, s.shopPercent)
        assertEquals(40.0 / 6, s.avgPerDay, 1e-9)
        val empty = termStatsSummary(0.0, 0.0, 0, 0)
        assertEquals(0, empty.shopPercent)
        assertEquals(0.0, empty.avgPerDay, 0.0)
    }

    @Test
    fun `job lines are largest first and drop empty jobs`() {
        val lines = termJobLines(mapOf("B-12" to 10.0, "A-1" to 10.0, "Shop" to 20.0, "Z" to 0.0), 40.0)
        assertEquals(listOf("Shop", "A-1", "B-12"), lines.map { it.job })
        assertEquals(50, lines[0].percent)
    }

    @Test
    fun `day lines average over weeks and check the target`() {
        val lines = termDayLines(StatsResult(26.0, 0.0, emptyMap(), mapOf("mon" to 18.0, "fri" to 6.0, "sat" to 2.0), 2)::averageOn)
        assertEquals(9.0, lines[0].hours, 0.0)
        assertTrue(lines[0].met)
        assertFalse(lines[1].met)
        assertEquals(3.0, lines[4].hours, 0.0)
        assertFalse(lines[4].met)
        assertFalse(lines[5].met) // Saturday has no target
        assertEquals("Mon 4.0  Fri 2.5", termDayBreakdown(mapOf("mon" to 4.0, "tue" to 0.0, "fri" to 2.5)))
    }

    @Test
    fun `range needs two dates in order`() {
        assertTrue(termRangeValid("2026-11-01", "2026-11-30"))
        assertTrue(termRangeValid(" 2026-11-01 ", "2026-11-01"))
        assertFalse(termRangeValid("2026-11-30", "2026-11-01"))
        assertFalse(termRangeValid("11/01/2026", "2026-11-30"))
    }

    @Test
    fun `goals and badges text`() {
        assertEquals("2 of 3 done", termGoalsHeadline(2, 3))
        assertEquals(" 95%", termGoalPercent(0.95))
        assertEquals("100%", termGoalPercent(1.4))
        assertEquals("[#] Perfect Week x3", termBadgeLine("Perfect Week", 3))
        assertEquals("[#] Early Bird", termBadgeLine("Early Bird", 1))
        assertEquals("[ ] Night Owl", termBadgeLine("Night Owl", 0))
        assertEquals("earned once", termBadgeTimes(1))
        assertEquals("earned 4 times", termBadgeTimes(4))
    }

    @Test
    fun `profile keys switch between mail and whoami`() {
        assertEquals("profile_mail", termProfileKeys(false, mail = false).first { it.number == 1 }.action)
        assertEquals("profile_main", termProfileKeys(false, mail = true).first { it.number == 1 }.action)
        assertEquals("profile_shop", termProfileKeys(false, mail = true).first { it.number == 2 }.action)
    }

    @Test
    fun `mail dates, subjects and header`() {
        assertEquals("Dec 11", termMailDate("2026-12-11T15:30:00Z", zone = ZoneOffset.UTC))
        assertEquals("Fri Dec 11 2026 15:30", termMailDate("2026-12-11T15:30:00Z", full = true, zone = ZoneOffset.UTC))
        assertEquals("not a date", termMailDate("not a date"))
        assertEquals("Shop closed Friday", termMailSubject("\n## **Shop closed** Friday\nmore"))
        assertEquals("see the list", termMailSubject("see [the list](https://x)"))
        assertEquals("abcdefghi~", termMailSubject("abcdefghijklmnop", max = 10))
        assertEquals("\"/var/mail/winston\": 1 message", termMailHeader("winston", 1, 0))
        assertEquals("\"/var/mail/winston\": 5 messages 2 new", termMailHeader("winston", 5, 2))
        assertFalse(termIsPeerNote(null))
        assertFalse(termIsPeerNote("Admin"))
        assertTrue(termIsPeerNote("Ike"))
    }

    @Test
    fun `note writer text`() {
        assertEquals("12/140", termNoteCounter(12))
        assertEquals("Ike (ike_s)", termRecipientLabel("Ike", "ike_s"))
        assertEquals("ike_s", termRecipientLabel(null, "ike_s"))
    }

    @Test
    fun `celebration helpers`() {
        assertEquals("", termTyped("hello", 0f))
        assertEquals("hello", termTyped("hello", 2f))
        assertEquals("hel", termTyped("hello", 0.6f))
        assertEquals(100, termCountUp(100, 150, 0f))
        assertEquals(150, termCountUp(100, 150, 1f))
        assertNull(termStreakLine(0, 1.5))
        assertNull(termStreakLine(5, 1.0))
        assertEquals("+5 KK from streak multiplier 1.5x", termStreakLine(5, 1.5))
        assertEquals("+5 KK from streak multiplier 2x", termStreakLine(5, 2.0))
        val drops = termConfettiDrops(40)
        assertEquals(drops, termConfettiDrops(40))
        assertTrue(drops.all { it.char in TERM_CONFETTI_CHARS && it.x in 0f..1f })
        assertTrue(termDropY(drops[0], 0f) <= 0f)
        assertEquals(1f, termBurstAlpha(0.5f), 0f)
        assertEquals(0f, termBurstAlpha(1f), 0f)
    }

    @Test
    fun `login text`() {
        assertEquals("Kustom Kraft Cabinets · Hours Tracker 2.4", termLoginBanner("2.4"))
        assertEquals("Kustom Kraft Cabinets · Hours Tracker", termLoginBanner(null))
        assertEquals("Welcome back, Winston.", termWelcome("Winston Smith"))
    }
}
