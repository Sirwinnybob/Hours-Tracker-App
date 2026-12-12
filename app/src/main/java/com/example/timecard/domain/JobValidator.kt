package com.example.timecard.domain

object JobValidator {

    private const val FIRST_JOB_YEAR = 2027
    private const val YEAR_JOB_BASE = "[0-9]{3}[A-Za-z]?"
    internal const val JOB_NUMBER_PATTERN = "(?:[0-9]+[A-Za-z]?|$YEAR_JOB_BASE-[0-9]{2})"
    private val JOB_NUMBER = Regex(JOB_NUMBER_PATTERN)
    private val DELIVERY_JOB = Regex("${JOB_NUMBER_PATTERN}[Dd]")
    private val YEAR_SHORTCUT_INPUT = Regex("($YEAR_JOB_BASE)(?:-(?:[0-9]{2}([Dd])?|[0-9]?))?")
    private val ALLOWED_JOB_WORDS = listOf("SHOP", "DELIVERY", "VACATION", "HOLIDAY", "SICK", "PERSONAL", "PTO")

    fun isValidJobEntry(value: String): Boolean {
        val entry = value.trim()
        return entry.isEmpty() || entry.uppercase() in ALLOWED_JOB_WORDS ||
            JOB_NUMBER.matches(entry) || DELIVERY_JOB.matches(entry)
    }

    fun isJobNumber(value: String): Boolean = JOB_NUMBER.matches(value.trim())

    // A final D also keeps its original meaning on legacy entries such as 365D.
    fun isDeliveryJob(value: String): Boolean = DELIVERY_JOB.matches(value.trim())

    fun jobYearSuffixes(currentYear: Int): List<String> {
        val first = maxOf(FIRST_JOB_YEAR, currentYear - 1)
        val last = maxOf(FIRST_JOB_YEAR, currentYear)
        return (first..last).map { "-" + (it % 100).toString().padStart(2, '0') }
    }

    fun withJobYearSuffix(value: String, suffix: String): String? {
        val match = YEAR_SHORTCUT_INPUT.matchEntire(value.trim()) ?: return null
        val (number, deliveryTag) = match.destructured
        return "$number$suffix$deliveryTag"
    }

    fun snapToQuarter(value: Double): Double {
        if (value.isNaN()) return 0.0
        val snapped = Math.round(value * 4.0) / 4.0
        return if (snapped > 0) snapped else 0.0
    }

    fun snapToQuarter(value: String): String {
        if (value.isBlank()) return ""
        val num = value.toDoubleOrNull() ?: return ""
        val snapped = snapToQuarter(num)
        return if (snapped > 0) String.format(java.util.Locale.US, "%.2f", snapped) else ""
    }
}
