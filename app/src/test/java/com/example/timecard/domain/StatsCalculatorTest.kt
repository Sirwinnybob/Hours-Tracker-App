package com.example.timecard.domain

import com.example.timecard.data.model.TimecardData
import com.example.timecard.data.model.TimecardRow
import com.google.gson.Gson
import org.junit.Assert.assertEquals
import org.junit.Test

class StatsCalculatorTest {
    @Test fun parsedWeeksReuseUnchangedContentAndInvalidateOnEdits() {
        val decoder = WeekDecoder()
        val date = "2026-12-14"
        val initial = TimecardData("Test", date, "", listOf(TimecardRow(job = "A", mon = "2")))
        val json = Gson().toJson(initial)
        val first = decoder.decode(date, json)
        org.junit.Assert.assertSame(first, decoder.decode(date, json.toCharArray().concatToString()))
        val edit = initial.copy(rows = listOf(TimecardRow(job = "A", mon = "4")))
        assertEquals("4", decoder.decode(date, Gson().toJson(edit))!!.rows.single().mon)
    }

    @Test
    fun `job history keeps the year and phase through saving and searching`() {
        val activeWeek = "2028-01-10"
        val previousWeek = "2028-01-03"
        val current = TimecardData("Test", activeWeek, "", listOf(
            TimecardRow(job = "365A-27", mon = "2"),
            TimecardRow(job = "365A-28", mon = "3"),
            TimecardRow(job = "365B-27", mon = "4"),
            TimecardRow(job = "365A", mon = "5")
        ))
        val previous = current.copy(weekStarting = previousWeek, rows = listOf(
            TimecardRow(job = "365a-27", tue = "1.5")
        ))
        val saved = Gson().toJson(previous)

        val (results, total) = StatsCalculator.searchJob(
            "365a-27", "Test", activeWeek, isViewingPrevious = false, currentData = current
        ) { _, date -> saved.takeIf { date == previousWeek } }

        assertEquals(listOf(activeWeek, previousWeek), results.map { it.date })
        assertEquals(listOf(2.0, 1.5), results.map { it.hours })
        assertEquals(3.5, total, 0.001)
        assertEquals(
            mapOf("365A-27" to 2.0, "365A-28" to 3.0, "365B-27" to 4.0, "365A" to 5.0),
            StatsCalculator.calculateStats(listOf(current)).jobMap
        )
    }
}
