package com.example.timecard.ui.login

import com.example.timecard.data.model.Employee

internal sealed interface EmployeeLoginMatch {
    data class Matched(val employee: Employee) : EmployeeLoginMatch
    data object Ambiguous : EmployeeLoginMatch
    data object NoMatch : EmployeeLoginMatch
}

internal fun resolveEmployeeLogin(input: String, employees: List<Employee>): EmployeeLoginMatch {
    val query = input.trim()
    if (query.isEmpty()) return EmployeeLoginMatch.NoMatch

    employees.firstOrNull { it.id == query }?.let { return EmployeeLoginMatch.Matched(it) }

    val matches = employees.filter { employee ->
        val fullName = employee.name.trim()
        val firstName = fullName.takeWhile { !it.isWhitespace() }
        fullName.equals(query, ignoreCase = true) || firstName.equals(query, ignoreCase = true)
    }
    return when (matches.size) {
        0 -> EmployeeLoginMatch.NoMatch
        1 -> EmployeeLoginMatch.Matched(matches.single())
        else -> EmployeeLoginMatch.Ambiguous
    }
}
