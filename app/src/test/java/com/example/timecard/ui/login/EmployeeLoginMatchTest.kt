package com.example.timecard.ui.login

import com.example.timecard.data.model.Employee
import org.junit.Assert.assertEquals
import org.junit.Test

class EmployeeLoginMatchTest {
    private val jordan = Employee("042", "Jordan Chen")
    private val kevinOlson = Employee("284", "Kevin Olson")
    private val kevinPalmer = Employee("539", "Kevin Palmer")
    private val employees = listOf(jordan, kevinOlson, kevinPalmer)

    @Test
    fun `a unique first name identifies the employee regardless of case or outer spaces`() {
        assertEquals(EmployeeLoginMatch.Matched(jordan), resolveEmployeeLogin(" jOrDaN ", employees))
    }

    @Test
    fun `a shared first name requires disambiguation`() {
        assertEquals(EmployeeLoginMatch.Ambiguous, resolveEmployeeLogin("Kevin", employees))
    }

    @Test
    fun `a full name identifies an employee who shares a first name`() {
        assertEquals(EmployeeLoginMatch.Matched(kevinOlson), resolveEmployeeLogin("kevin olson", employees))
    }

    @Test
    fun `a PIN with a leading zero still identifies the employee`() {
        assertEquals(EmployeeLoginMatch.Matched(jordan), resolveEmployeeLogin("042", employees))
    }

    @Test
    fun `blank partial last-name-only and unknown inputs cannot identify an employee`() {
        for (input in listOf(" ", "Jord", "Chen", "Jodran")) {
            assertEquals(input, EmployeeLoginMatch.NoMatch, resolveEmployeeLogin(input, employees))
        }
    }
}
