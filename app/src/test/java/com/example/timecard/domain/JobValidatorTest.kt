package com.example.timecard.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class JobValidatorTest {
    @Test
    fun `timesheets accept legacy phases and year numbers with optional phases`() {
        for (job in listOf("365", "365a", "365B", "123-27", "123a-27", "123d-27", "SHOP", "PTO", "")) {
            assertTrue(job, JobValidator.isValidJobEntry(job))
            assertFalse(job, JobValidator.isDeliveryJob(job))
        }
    }

    @Test
    fun `delivery tag follows the complete job number`() {
        for (job in listOf("365D", "365aD", "123-27d", "123A-27D", "123D-27D")) {
            assertTrue(job, JobValidator.isValidJobEntry(job))
            assertTrue(job, JobValidator.isDeliveryJob(job))
        }
    }

    @Test
    fun `malformed year and phase entries still fail validation`() {
        for (job in listOf("123-7", "123-2027", "123-27A", "123AA-27", "12-27", "ABC", "SHOPD")) {
            assertFalse(job, JobValidator.isValidJobEntry(job))
            assertFalse(job, JobValidator.isDeliveryJob(job))
        }
    }

    @Test
    fun `year shortcuts start at 2027 and roll forward automatically`() {
        assertEquals(listOf("-27"), JobValidator.jobYearSuffixes(2026))
        assertEquals(listOf("-27"), JobValidator.jobYearSuffixes(2027))
        assertEquals(listOf("-27", "-28"), JobValidator.jobYearSuffixes(2028))
        assertEquals(listOf("-28", "-29"), JobValidator.jobYearSuffixes(2029))
        assertEquals(listOf("-29", "-30"), JobValidator.jobYearSuffixes(2030))
    }

    @Test
    fun `year shortcut appends or replaces a year without changing the phase or delivery tag`() {
        assertEquals("365-27", JobValidator.withJobYearSuffix("365", "-27"))
        assertEquals("365a-27", JobValidator.withJobYearSuffix(" 365a ", "-27"))
        assertEquals("365a-28", JobValidator.withJobYearSuffix("365a-27", "-28"))
        assertEquals("365D-28", JobValidator.withJobYearSuffix("365D-2", "-28"))
        assertEquals("365D-28D", JobValidator.withJobYearSuffix("365D-27D", "-28"))
        assertEquals("365a-27", JobValidator.withJobYearSuffix("365a-27", "-27"))
        for (query in listOf("", "SHOP", "36", "365 Forks", "365-2027")) {
            assertNull(query, JobValidator.withJobYearSuffix(query, "-27"))
        }
    }
}
