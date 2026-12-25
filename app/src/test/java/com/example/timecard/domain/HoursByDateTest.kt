package com.example.timecard.domain

import com.example.timecard.data.model.Employee
import com.example.timecard.data.model.PlayerProfile
import com.example.timecard.data.model.TimecardData
import com.example.timecard.data.model.TimecardRow
import com.example.timecard.lossaudit.FakeShare
import com.example.timecard.lossaudit.newModel
import com.example.timecard.lossaudit.waitUntil
import com.example.timecard.ui.profile.LeaderboardViewModel
import com.example.timecard.ui.stats.StatsViewModel
import com.google.gson.Gson
import java.time.LocalDate
import java.time.YearMonth
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/** Months and picked ranges count each day's hours on the day they were worked, as on the server. */
@OptIn(ExperimentalCoroutinesApi::class)
class HoursByDateTest {
    private val newYear = "2026-12-28" // Monday December 28 to Saturday January 2
    private val spring = "2026-03-30"  // Monday March 30 to Saturday April 4

    @Before fun setUp() = Dispatchers.setMain(Dispatchers.Unconfined)
    @After fun tearDown() = Dispatchers.resetMain()

    private fun week(date: String, vararg rows: TimecardRow) = TimecardData("Test", date, "", rows.toList())

    private val cards = listOf(
        week(newYear, TimecardRow(job = "700", mon = "1", tue = "2", wed = "4", thu = "8", fri = "16", sat = "32"),
            TimecardRow(job = "SHOP", thu = "3")),
        week(spring, TimecardRow(job = "700", mon = "10", tue = "9", wed = "7", sat = "6")),
        week("2027-01-04", TimecardRow(job = "702", mon = "8"))
    )

    private fun total(range: StatsDateRange) = StatsCalculator.calculateStats(cards, range)
    private fun month(year: Int, month: Int) = total(StatsDateRange.of(YearMonth.of(year, month)))

    @Test fun `new year's week is split between the years`() {
        val december = month(2026, 12)
        val january = month(2027, 1)
        assertEquals(18.0, december.totalHours, 0.0)
        assertEquals(mapOf("700" to 15.0, "SHOP" to 3.0), december.jobMap)
        assertEquals(3.0, december.shopHours, 0.0)
        assertEquals(56.0, january.totalHours, 0.0)
        assertEquals("a job with no hours inside is not listed", mapOf("700" to 48.0, "702" to 8.0), january.jobMap)
        assertEquals(mapOf("mon" to 8.0, "tue" to 0.0, "wed" to 0.0, "thu" to 0.0, "fri" to 16.0, "sat" to 32.0), january.dailyTotals)
    }

    @Test fun `a week crossing into April`() {
        assertEquals(19.0, month(2026, 3).totalHours, 0.0)
        assertEquals(13.0, month(2026, 4).totalHours, 0.0)
    }

    @Test fun `every hour is counted once`() {
        val everything = StatsCalculator.calculateStats(cards).totalHours
        val months = (1..12).sumOf { month(2026, it).totalHours } + month(2027, 1).totalHours
        assertEquals(everything, months, 0.0)
        val years = listOf("2026", "2027").sumOf {
            total(StatsDateRange(LocalDate.parse("$it-01-01"), LocalDate.parse("$it-12-31"))).totalHours
        }
        assertEquals(everything, years, 0.0)
    }

    @Test fun `averages use the days the month really has`() {
        val full = TimecardRow(job = "700", mon = "8", tue = "8", wed = "8", thu = "8", fri = "8")
        val stats = StatsCalculator.calculateStats(
            listOf(week(newYear, full), week("2027-01-04", full), week("2027-01-11", full)),
            StatsDateRange.of(YearMonth.of(2027, 1))
        )
        assertEquals(88.0, stats.totalHours, 0.0)
        assertEquals(3, stats.weekCount)
        assertEquals(8.0, stats.averageOn("mon"), 0.0)
        assertEquals(8.0, stats.averageOn("fri"), 0.0)
        assertEquals(40.0, stats.averagePerWeek(), 1e-9)
        assertEquals(88.0 / 14, stats.averagePerDay(), 1e-9)
    }

    @Test fun `whole weeks keep their old figures`() {
        val stats = StatsCalculator.calculateStats(cards.take(1))
        assertEquals(66.0, stats.totalHours, 0.0)
        assertEquals(6, stats.workDays)
        assertEquals(66.0 / 6, stats.averagePerDay(), 1e-9)
        val asRange = StatsCalculator.calculateStats(cards.take(1), StatsDateRange(LocalDate.parse(newYear), LocalDate.parse("2027-01-03")))
        assertEquals(stats, asRange)
    }

    @Test fun `periods become dates`() {
        val today = LocalDate.parse("2027-01-02")
        assertEquals(StatsDateRange(LocalDate.parse("2027-01-01"), LocalDate.parse("2027-01-31")), StatsDateRange.of(StatsPeriod.ThisMonth, today))
        assertEquals(StatsDateRange(LocalDate.parse("2026-12-01"), LocalDate.parse("2026-12-31")), StatsDateRange.of(StatsPeriod.LastMonth, today))
        listOf(StatsPeriod.ThisWeek, StatsPeriod.LastWeek, StatsPeriod.TwoWeeks, StatsPeriod.AllTime, StatsPeriod.Custom("", ""))
            .forEach { assertNull(StatsDateRange.of(it, today)) }
        val oneDay = StatsDateRange.of(StatsPeriod.Custom("2026-12-28", "2026-12-28"), today)!!
        assertTrue("a range includes the week it starts and ends on", oneDay.touches(newYear))
        assertFalse(oneDay.touches("2026-12-21"))
        assertFalse(oneDay.touches("profile"))
    }

    private fun share() = FakeShare().apply {
        cards.forEach { files["101/${it.weekStarting}"] = Gson().toJson(it) }
        dates = cards.map { it.weekStarting }
    }

    private fun shown(share: FakeShare, on: String, period: StatsPeriod): StatsResult {
        val stats = StatsViewModel()
        stats.today = { LocalDate.parse(on) }
        stats.initialize("101", share.repository, newModel(share))
        stats.loadStats(period)
        waitUntil(what = "stats") { stats.stats != null }
        return stats.stats!!
    }

    @Test fun `the stats screen follows the real date, not the week's Monday`() {
        // Saturday January 2: the week still starts in December.
        assertEquals(56.0, shown(share(), "2027-01-02", StatsPeriod.ThisMonth).totalHours, 0.0)
        assertEquals(18.0, shown(share(), "2027-01-02", StatsPeriod.LastMonth).totalHours, 0.0)
        assertEquals(18.0, shown(share(), "2026-12-31", StatsPeriod.ThisMonth).totalHours, 0.0)
        assertEquals(48.0, shown(share(), "2027-01-20", StatsPeriod.Custom("2027-01-01", "2027-01-03")).totalHours, 0.0)
        assertEquals("no card has a day inside", 0, shown(share(), "2027-01-20", StatsPeriod.Custom("2026-07-01", "2026-07-31")).weekCount)
    }

    @Test fun `the leaderboard's month follows the same dates`() {
        val board = LeaderboardViewModel()
        board.today = { LocalDate.parse("2027-01-02") }
        board.load(listOf(Employee(id = "101", name = "Test")), newYear, share().repository)
        waitUntil(what = "leaderboard") { board.entries.isNotEmpty() }
        assertEquals("this week is still whole", 66.0, board.entries[0].weekHours, 0.0)
        assertEquals(56.0, board.entries[0].monthHours, 0.0)
    }

    @Test fun `the best month is a calendar month`() {
        val result = GamificationEngine.processTimecardSave(
            current = PlayerProfile(), employeeName = "Test", weekData = cards[0], monthWeeks = cards,
            recentWeeks = cards, isMonday = false, isBefore930 = false
        )
        assertEquals(56.0, result.profile.records.bestMonthHours, 0.0)
    }
}
