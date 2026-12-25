package com.example.timecard.domain

import com.example.timecard.data.model.DAYS
import com.example.timecard.data.model.TimecardData

data class StatsResult(
    val totalHours: Double,
    val shopHours: Double,
    val jobMap: Map<String, Double>,
    val dailyTotals: Map<String, Double>,
    val weekCount: Int,
    /** How many of each weekday the period has. A month's first and last weeks are usually partial. */
    val dayCounts: Map<String, Int> = DAYS.associateWith { weekCount },
    /** Weeks for a weekly average, a partial week counting as the part of its Mon-Fri inside. */
    val weeksCovered: Double = weekCount.toDouble()
) {
    val workDays: Int get() = dayCounts.values.sum()

    fun averagePerDay(): Double = if (workDays > 0) totalHours / workDays else 0.0

    fun averageOn(day: String): Double {
        val count = dayCounts[day] ?: 0
        return if (count > 0) (dailyTotals[day] ?: 0.0) / count else 0.0
    }

    fun averagePerWeek(): Double = if (weeksCovered > 0) totalHours / weeksCovered else 0.0
}

data class JobSearchResult(
    val date: String,
    val hours: Double,
    val dailyBreakdown: Map<String, Double>
)

object StatsCalculator {

    /** Totals for these cards, or only for the days inside [range] when there is one. */
    fun calculateStats(weeks: List<TimecardData>, range: StatsDateRange? = null): StatsResult {
        var totalHours = 0.0
        var shopHours = 0.0
        val jobMap = mutableMapOf<String, Double>()
        val dailyTotals = DAYS.associateWith { 0.0 }.toMutableMap()
        val dayCounts = DAYS.associateWith { 0 }.toMutableMap()
        var weekCount = 0
        var weekdays = 0

        for (data in weeks) {
            val days = if (range == null) DAYS else StatsDateRange.parse(data.weekStarting)?.let(range::daysOf).orEmpty()
            val partial = days.size < DAYS.size
            val rows = if (!partial) data.rows else data.rows.filter { row ->
                days.any { (row.getHours(it).toDoubleOrNull() ?: 0.0) != 0.0 }
            }
            if (partial && rows.none { it.job.isNotBlank() }) continue // nothing worked on the days inside
            weekCount++
            days.forEach { dayCounts[it] = (dayCounts[it] ?: 0) + 1 }
            weekdays += days.count { it != "sat" }
            for (row in rows) {
                val job = row.job.trim()
                if (job.isEmpty()) continue
                val rowTotal = days.sumOf { day ->
                    try {
                        row.getHours(day).toDouble()
                    } catch (e: Exception) {
                        0.0
                    }
                }
                totalHours += rowTotal
                if (job.uppercase() == "SHOP") shopHours += rowTotal
                jobMap[job] = (jobMap[job] ?: 0.0) + rowTotal
                days.forEach { day ->
                    val v = try {
                        row.getHours(day).toDouble()
                    } catch (e: Exception) {
                        0.0
                    }
                    dailyTotals[day] = (dailyTotals[day] ?: 0.0) + v
                }
            }
        }

        val weeksCovered = if (weekdays > 0) weekdays / 5.0 else weekCount.toDouble()
        return StatsResult(totalHours, shopHours, jobMap, dailyTotals, weekCount, dayCounts, weeksCovered)
    }

    fun searchJob(
        query: String,
        employeeName: String,
        activeWeekDate: String,
        isViewingPrevious: Boolean,
        currentData: TimecardData?,
        decoder: WeekDecoder = WeekDecoder(),
        loadFile: (String, String) -> String?
    ): Pair<List<JobSearchResult>, Double> {
        val results = mutableListOf<JobSearchResult>()
        var totalHours = 0.0

        for (i in 0 until 52) {
            val date = if (i == 0) activeWeekDate else DateUtils.getMondayNWeeksAgo(activeWeekDate, i)
            val data: TimecardData? = if (i == 0 && !isViewingPrevious) {
                currentData
            } else {
                val json = loadFile(employeeName, date) ?: continue
                try {
                    decoder.decode(date, json)
                } catch (e: Exception) {
                    null
                }
            }

            if (data == null) continue

            var weekHours = 0.0
            val dailyBreakdown = mutableMapOf<String, Double>()

            for (row in data.rows) {
                val job = row.job.trim()
                if (job.equals(query, ignoreCase = true)) {
                    DAYS.forEach { day ->
                        val v = try {
                            row.getHours(day).toDouble()
                        } catch (e: Exception) {
                            0.0
                        }
                        weekHours += v
                        dailyBreakdown[day] = (dailyBreakdown[day] ?: 0.0) + v
                    }
                }
            }

            if (weekHours > 0) {
                results.add(JobSearchResult(date, weekHours, dailyBreakdown))
                totalHours += weekHours
            }
        }

        return Pair(results, totalHours)
    }
}
