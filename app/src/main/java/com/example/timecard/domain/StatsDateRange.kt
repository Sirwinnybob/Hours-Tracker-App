package com.example.timecard.domain

import com.example.timecard.data.model.DAYS
import com.example.timecard.data.model.TimecardData
import java.time.LocalDate
import java.time.YearMonth

/**
 * The dates a month or a picked range covers. A timecard is one week, named by its Monday, so
 * months count each day's hours on the day they were worked: the card of December 28, 2026 is
 * split between December and January. Week views don't use this.
 *
 * Hours Tracker's server uses the same rule: backend/hours_periods.py.
 */
data class StatsDateRange(val start: LocalDate, val end: LocalDate) {

    /** The working days of the week starting [monday] that are inside. */
    fun daysOf(monday: LocalDate): List<String> =
        DAYS.filterIndexed { offset, _ -> monday.plusDays(offset.toLong()) in start..end }

    /** Whether the week named [weekDate] has a working day inside. False for anything that isn't a date. */
    fun touches(weekDate: String): Boolean = parse(weekDate)?.let { daysOf(it).isNotEmpty() } ?: false

    companion object {
        /** Null for the week views and All Time, and for a range that isn't two dates. */
        fun of(period: StatsPeriod, today: LocalDate): StatsDateRange? = when (period) {
            is StatsPeriod.ThisMonth -> of(YearMonth.from(today))
            is StatsPeriod.LastMonth -> of(YearMonth.from(today).minusMonths(1))
            is StatsPeriod.Custom -> {
                val start = parse(period.startDate)
                val end = parse(period.endDate)
                if (start != null && end != null) StatsDateRange(start, end) else null
            }
            else -> null
        }

        fun of(month: YearMonth) = StatsDateRange(month.atDay(1), month.atEndOfMonth())

        /** The one or two months the week named [weekDate] has working days in. */
        fun monthsOf(weekDate: String): List<YearMonth> {
            val monday = parse(weekDate) ?: return emptyList()
            return listOf(YearMonth.from(monday), YearMonth.from(monday.plusDays(DAYS.size - 1L))).distinct()
        }

        /** Hours worked in [month] on these cards. */
        fun hoursIn(month: YearMonth, weeks: List<TimecardData>): Double {
            val range = of(month)
            return weeks.sumOf { week ->
                val days = parse(week.weekStarting)?.let(range::daysOf) ?: emptyList()
                week.rows.sumOf { row -> days.sumOf { row.getHours(it).toDoubleOrNull() ?: 0.0 } }
            }
        }

        fun parse(date: String): LocalDate? = runCatching { LocalDate.parse(date.trim()) }.getOrNull()
    }
}
