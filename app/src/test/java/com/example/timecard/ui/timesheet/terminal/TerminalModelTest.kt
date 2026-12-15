package com.example.timecard.ui.timesheet.terminal

import com.example.timecard.ui.timesheet.standard.summarizeDays
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime

class TerminalModelTest {

    private val monday = LocalDate.of(2026, 12, 7)

    @Test
    fun `palette follows dark, oled and light`() {
        assertEquals(TermDark, terminalPalette(isDark = true, isOled = false))
        assertEquals(TermOled, terminalPalette(isDark = true, isOled = true))
        assertEquals(TermLight, terminalPalette(isDark = false, isOled = true))
    }

    @Test
    fun `bar fill splits whole and partial blocks and clamps`() {
        assertEquals(BarFill(5, 0f), barFill(0.5f, 10))
        assertEquals(BarFill(10, 0f), barFill(1.4f, 10))
        assertEquals(BarFill(0, 0f), barFill(-1f, 10))
        assertEquals(BarFill(0, 0f), barFill(0.5f, 0))
        val f = barFill(0.25f, 10)
        assertEquals(2, f.full)
        assertEquals(0.5f, f.partial, 0.001f)
    }

    @Test
    fun `day status reads ok, short or plain hours on saturday`() {
        // Targets: 9 h Mon-Thu, 4 h Fri, none Sat.
        val days = summarizeDays(listOf(9.0, 6.5, 0.0, 0.0, 0.0, 4.0), monday, todayIndex = 1)
        assertEquals("ok", termDayStatus(days[0]))
        assertEquals("-2.5 short", termDayStatus(days[1]))
        assertEquals("4.0", termDayStatus(days[5]))
        assertEquals("38.0/40.0 h", termWeekLine(38.0))
    }

    @Test
    fun `fill picks today first, then the first short weekday`() {
        val days = summarizeDays(listOf(9.0, 5.5, 6.0, 0.0, 0.0, 0.0), monday, todayIndex = 2)
        assertEquals(2, termFillDay(days))
        val noToday = summarizeDays(listOf(9.0, 5.5, 6.0, 0.0, 0.0, 0.0), monday, todayIndex = null)
        assertEquals(1, termFillDay(noToday))
        val full = summarizeDays(listOf(9.0, 9.0, 9.0, 9.0, 4.0, 0.0), monday, todayIndex = 5)
        assertNull(termFillDay(full))
    }

    @Test
    fun `week title, user and prompt`() {
        assertEquals("week 50 · Dec 7 - Dec 12", termWeekTitle(monday))
        assertEquals("week", termWeekTitle(null))
        assertEquals("50", termWeekNumber(monday))
        assertEquals("sam", termUser("Sam K."))
        assertEquals("miajo", termUser("Mia-Jo T"))
        assertEquals("user", termUser("  "))
        assertEquals("user", termUser(null))
        assertEquals("sam@kkc:~$", termPrompt("sam"))
        assertEquals("Mon 09:02", termClock(LocalDateTime.of(2026, 12, 7, 9, 2)))
    }

    @Test
    fun `windows only appear when their screens exist`() {
        assertEquals(listOf(TermTab.Hours, TermTab.Stats), termTabs(board = false, goals = false, shop = false, profile = false))
        assertEquals(TermTab.entries.toList(), termTabs(board = true, goals = true, shop = true, profile = true))
    }

    @Test
    fun `hours keys put snowball on F8 only while it is in the shop`() {
        val keys = termHoursKeys(snowball = false)
        assertEquals((1..10).toList(), keys.map { it.number })
        assertEquals("", keys[7].action)
        assertEquals(TermActions.SNOWBALL, termHoursKeys(snowball = true)[7].action)
        assertEquals(TermActions.EXIT, keys[9].action)
    }

    @Test
    fun `window keys keep extras and end with help and back`() {
        val keys = termWindowKeys(snowball = true, extra = listOf(TermKey(1, "Week", "sort_Week"), TermKey(5, "Feed", "feed")))
        assertEquals(10, keys.size)
        assertEquals("sort_Week", keys[0].action)
        assertEquals("feed", keys[4].action)
        assertEquals(TermActions.SNOWBALL, keys[7].action)
        assertEquals(TermActions.HELP, keys[8].action)
        assertEquals(TermActions.BACK, keys[9].action)
    }

    @Test
    fun `progress logs a day reaching its target and the week reaching 40`() {
        val before = summarizeDays(listOf(9.0, 9.0, 9.0, 9.0, 2.0, 0.0), monday, null)
        val after = summarizeDays(listOf(9.0, 9.0, 9.0, 9.0, 4.0, 0.0), monday, null)
        val events = termProgressEvents(before, after)
        assertEquals(2, events.size)
        assertTrue(events.all { it.first == TermTag.OK })
        assertEquals("Fri hit 4.0 h", events[0].second)
        assertEquals("week done: 40.0 h", events[1].second)
        assertTrue(termProgressEvents(null, after).isEmpty())
    }

    @Test
    fun `log keeps the newest lines`() {
        val lines = (1..5).map { TermLogLine("00:00:0$it", TermTag.INFO, "line $it") }
        assertEquals(listOf("line 4", "line 5"), lines.termTail(2).map { it.text })
        assertEquals(5, lines.termTail(10).size)
    }

    @Test
    fun `shop actions read like a shell`() {
        fun a(owned: Boolean = false, theme: Boolean = false, current: Boolean = false, soon: Boolean = false,
              sold: Boolean = false, pending: Boolean = false, need: Int? = null, limited: Boolean = false) =
            termShopAction(owned, theme, current, soon, sold, pending, need, limited)
        assertEquals("in use", a(owned = true, theme = true, current = true))
        assertEquals("use", a(owned = true, theme = true))
        assertEquals("owned", a(owned = true))
        assertEquals("soon", a(soon = true))
        assertEquals("sold out", a(sold = true))
        assertEquals("pending", a(pending = true))
        assertEquals("need 40", a(need = 40))
        assertEquals("claim", a(limited = true))
        assertEquals("buy", a())
    }

    @Test
    fun `board share, kkc labels and name matching`() {
        assertEquals(0.5f, termShare(20.0, 40.0), 0.001f)
        assertEquals(0f, termShare(5.0, 0.0), 0.001f)
        assertEquals(1f, termShare(50.0, 40.0), 0.001f)
        assertEquals("dash", termKkcLabel("dashboard"))
        assertEquals("library", termKkcLabel("standards"))
        val names = listOf("Sam", "Samira", "Jo")
        assertEquals(listOf("Sam", "Samira"), termMatches(names, " sam ") { it })
        assertEquals(names, termMatches(names, "") { it })
    }

    @Test
    fun `help names every window and the exit key`() {
        val tabs = termTabs(board = true, goals = false, shop = true, profile = false)
        val help = termHelpLines(tabs, launchedByKkc = true)
        assertTrue(help.any { it.startsWith("  2:board") })
        assertTrue(help.any { it.contains("F10 back to KKC") })
        assertTrue(termHelpLines(tabs, launchedByKkc = false).any { it.contains("F10 log out") })
    }
}
