package com.example.timecard.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ActiveJobsTest {

    // Real Ready Jobs root listing (2026-11-19), including the non-job folders that must be skipped.
    private val folders = listOf(
        "00 INSTALLATION DRAWINGS (FILLERS, CROWN)",
        "106b - WEAVER FOYER",
        "591 - BHC 2555 MOON MOUNTAIN",
        "614 - KLUMP",
        "679 - LIZ NAYADLEY 235 PORTLAND ST",
        "690r - TRUNORTH 892 CHATEAU MEADOWS",
        "711 - WIECHERT 88141 WYMORE",
        "723 - WIECHERT 88129 WYMORE",
        "725 - WIECHERT 34 CHURCHVIEW",
        ".time_cards"
    )
    private val jobs = ActiveJobs.fromFolderNames(folders)

    @Test
    fun `parses job folders, skips everything else, sorts by number`() {
        assertEquals(listOf("106b", "591", "614", "679", "690r", "711", "723", "725"), jobs.map { it.number })
        assertEquals(ActiveJob("725", "WIECHERT 34 CHURCHVIEW"), ActiveJobs.parseFolderName("725 - WIECHERT 34 CHURCHVIEW"))
        assertNull(ActiveJobs.parseFolderName("00 INSTALLATION DRAWINGS (FILLERS, CROWN)"))
        assertNull(ActiveJobs.parseFolderName("701-PULLS.pdf"))
    }

    @Test
    fun `jobs sort by year, then number, then letter, with old numbers first`() {
        val shuffled = listOf("002-27 - B", "001-28 - C", "725 - D", "001b-27 - E", "010-27 - F", "001-27 - G", "106b - H", "001a-27 - I", "1000 - J")
        val sorted = ActiveJobs.fromFolderNames(shuffled)
        assertEquals(
            listOf("106b", "725", "1000", "001-27", "001a-27", "001b-27", "002-27", "010-27", "001-28"),
            sorted.map { it.number }
        )
        assertEquals(listOf("001-27", "001a-27", "001b-27", "001-28"), ActiveJobs.search("001", sorted).map { it.number })
    }

    @Test
    fun `number prefix matches come first, then names`() {
        assertEquals(listOf("723", "725"), ActiveJobs.search("72", jobs).map { it.number })
        assertEquals(listOf("711", "723"), ActiveJobs.search("wymore", jobs).map { it.number })
        // "7" matches numbers 711/723/725 first; nothing by name is needed to fill the limit.
        assertEquals(listOf("711", "723", "725"), ActiveJobs.search("7", jobs, limit = 3).map { it.number })
        assertTrue(ActiveJobs.search("   ", jobs).isEmpty())
        assertTrue(ActiveJobs.search("9999", jobs).isEmpty())
    }

    @Test
    fun `exact number decides whether the not-on-the-floor choice is offered`() {
        assertTrue(ActiveJobs.isExactNumber("725", jobs))
        assertTrue(ActiveJobs.isExactNumber("106B", jobs))
        assertFalse(ActiveJobs.isExactNumber("72", jobs))
        assertFalse(ActiveJobs.isExactNumber("684", jobs))
        assertFalse(ActiveJobs.isExactNumber("", jobs))
    }

    @Test
    fun `find resolves stored entries including the delivery suffix`() {
        assertEquals("WIECHERT 34 CHURCHVIEW", ActiveJobs.find("725", jobs)?.name)
        assertEquals("WIECHERT 34 CHURCHVIEW", ActiveJobs.find("725D", jobs)?.name)
        assertEquals("WEAVER FOYER", ActiveJobs.find("106B", jobs)?.name)
        assertNull(ActiveJobs.find("SHOP", jobs))
        assertNull(ActiveJobs.find("684", jobs))
    }

    @Test
    fun `year and phase stay part of the job number from folder to timesheet`() {
        val yearJobs = ActiveJobs.fromFolderNames(
            listOf(
                "123-27 - MAIN JOB - KITCHEN",
                "123a-27 - PHASE A",
                "123d-27 - PHASE D",
                "123-28 - NEXT YEAR",
                "123 - LEGACY",
                "123-7 - MALFORMED",
                "123-27A - PHASE IN WRONG POSITION"
            )
        )

        assertEquals(
            setOf("123", "123-27", "123a-27", "123d-27", "123-28"),
            yearJobs.map { it.number }.toSet()
        )
        assertEquals(listOf("123-27"), ActiveJobs.search("123-27", yearJobs).map { it.number })
        assertTrue(ActiveJobs.isExactNumber("123A-27", yearJobs))
        assertEquals("MAIN JOB - KITCHEN", ActiveJobs.find("123-27D", yearJobs)?.name)
        assertEquals("PHASE A", ActiveJobs.find("123A-27", yearJobs)?.name)
        assertEquals("PHASE D", ActiveJobs.find("123D-27D", yearJobs)?.name)
        assertEquals("NEXT YEAR", ActiveJobs.find("123-28", yearJobs)?.name)
        assertEquals("LEGACY", ActiveJobs.find("123", yearJobs)?.name)
    }
}
