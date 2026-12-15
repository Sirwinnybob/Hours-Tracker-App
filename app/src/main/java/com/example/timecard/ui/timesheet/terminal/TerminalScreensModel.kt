package com.example.timecard.ui.timesheet.terminal

import com.example.timecard.domain.StatsPeriod
import com.example.timecard.ui.timesheet.standard.DayTargets
import com.example.timecard.ui.timesheet.standard.formatHours
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.roundToInt

// Plain rules behind the Terminal windows added after the first build (2026-12-15 mockups):
// stats, goals, profile, mail, the alert popup, the person sheet, the note writer, the login form
// and the celebrations. Kept free of Compose so they can be unit tested.

// ── stats ───────────────────────────────────────────────────────────────

/** The periods on the stats window, in button order (range is its own button). */
val TERM_STATS_PERIODS: List<StatsPeriod> = listOf(
    StatsPeriod.ThisWeek, StatsPeriod.LastWeek, StatsPeriod.TwoWeeks,
    StatsPeriod.ThisMonth, StatsPeriod.LastMonth, StatsPeriod.AllTime
)

/** `stats --this-week`, `stats --range 2026-11-01..2026-11-30`. */
fun termStatsCommand(period: StatsPeriod): String = when (period) {
    is StatsPeriod.Custom -> "stats --range ${period.startDate}..${period.endDate}"
    else -> "stats --" + period.label.lowercase(Locale.US).replace(' ', '-')
}

/** Button label for a period: `this week`, `2 weeks`, `range...`. */
fun termPeriodLabel(period: StatsPeriod): String = when (period) {
    is StatsPeriod.Custom -> "range..."
    else -> period.label.lowercase(Locale.US)
}

/** The four figures across the top of the stats window. Same sums as StatsModal. */
data class TermStatsSummary(val total: Double, val shop: Double, val shopPercent: Int, val jobs: Int, val avgPerDay: Double)

fun termStatsSummary(totalHours: Double, shopHours: Double, jobCount: Int, weekCount: Int): TermStatsSummary = TermStatsSummary(
    total = totalHours,
    shop = shopHours,
    shopPercent = if (totalHours > 0) (shopHours / totalHours * 100).roundToInt() else 0,
    jobs = jobCount,
    avgPerDay = if (weekCount > 0) totalHours / (weekCount * 6) else 0.0
)

/** One job line: job, hours and its share of the total in whole percent. Largest first. */
data class TermJobLine(val job: String, val hours: Double, val percent: Int)

fun termJobLines(jobMap: Map<String, Double>, totalHours: Double): List<TermJobLine> =
    jobMap.filter { it.value > 0.0 }
        .entries.sortedWith(compareByDescending<Map.Entry<String, Double>> { it.value }.thenBy { it.key })
        .map { TermJobLine(it.key, it.value, if (totalHours > 0) (it.value / totalHours * 100).roundToInt() else 0) }

/** One weekday line: the average hours that weekday over the period, and whether it meets the day's target. */
data class TermDayLine(val day: String, val label: String, val hours: Double, val target: Double, val met: Boolean)

private val TERM_DAY_KEYS = listOf("mon", "tue", "wed", "thu", "fri", "sat")
private val TERM_DAY_NAMES = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat")

fun termDayLines(dailyTotals: Map<String, Double>, weekCount: Int): List<TermDayLine> = TERM_DAY_KEYS.mapIndexed { i, key ->
    val avg = if (weekCount > 0) (dailyTotals[key] ?: 0.0) / weekCount else 0.0
    val target = DayTargets.target(i)
    TermDayLine(key, TERM_DAY_NAMES[i], avg, target, target > 0 && avg >= target)
}

/** `Mon 4.0  Tue 2.5` for a grep result's day breakdown, days with hours only. */
fun termDayBreakdown(daily: Map<String, Double>): String =
    TERM_DAY_KEYS.mapIndexedNotNull { i, key -> daily[key]?.takeIf { it > 0 }?.let { "${TERM_DAY_NAMES[i]} ${formatHours(it)}" } }.joinToString("  ")

/** Both dates as YYYY-MM-DD and the start not after the end. */
fun termRangeValid(start: String, end: String): Boolean {
    val s = runCatching { LocalDate.parse(start.trim()) }.getOrNull() ?: return false
    val e = runCatching { LocalDate.parse(end.trim()) }.getOrNull() ?: return false
    return !s.isAfter(e)
}

/** Stats F-keys: F1-F5 the periods, F6 range, F7 grep, F8 snowball, F9 help, F10 back. */
fun termStatsKeys(snowball: Boolean): List<TermKey> = termWindowKeys(
    snowball,
    listOf(
        TermKey(1, "Week", "period_0"), TermKey(2, "Last", "period_1"), TermKey(3, "2wk", "period_2"),
        TermKey(4, "Month", "period_3"), TermKey(5, "All", "period_5"),
        TermKey(6, "Range", "range"), TermKey(7, "Grep", "grep")
    )
)

// ── goals ───────────────────────────────────────────────────────────────

fun termGoalsHeadline(done: Int, total: Int): String = "$done of $total done"

/** `  95%` for a goal that isn't done yet. */
fun termGoalPercent(progress: Double): String = "${(progress.coerceIn(0.0, 1.0) * 100).toInt()}%".padStart(4)

fun termGoalsKeys(snowball: Boolean): List<TermKey> = termWindowKeys(snowball, listOf(TermKey(1, "Load", "goals_reload")))

// ── profile & mail ──────────────────────────────────────────────────────

/** `[#] Perfect Week x3`, `[ ] Early Bird`. */
fun termBadgeLine(name: String, count: Int): String = when {
    count > 1 -> "[#] $name x$count"
    count == 1 -> "[#] $name"
    else -> "[ ] $name"
}

fun termBadgeHeadline(earned: Int, total: Int): String = "$earned of $total earned · tap one for details"

fun termBadgeTimes(count: Int): String = if (count == 1) "earned once" else "earned $count times"

fun termProfileKeys(snowball: Boolean, mail: Boolean): List<TermKey> = termWindowKeys(
    snowball,
    listOf(
        if (mail) TermKey(1, "Whoami", "profile_main") else TermKey(1, "Mail", "profile_mail"),
        TermKey(2, "Shop", "profile_shop")
    )
)

private val MAIL_DATE: DateTimeFormatter = DateTimeFormatter.ofPattern("MMM d", Locale.US)
private val MAIL_FULL: DateTimeFormatter = DateTimeFormatter.ofPattern("EEE MMM d yyyy HH:mm", Locale.US)

/** Alert time as `Dec 11` (short) or `Fri Dec 11 2026 07:30` in [zone]; the raw text when it won't parse. */
fun termMailDate(sentAt: String, full: Boolean = false, zone: ZoneId = ZoneId.systemDefault()): String =
    runCatching { (if (full) MAIL_FULL else MAIL_DATE).format(Instant.parse(sentAt).atZone(zone)) }.getOrDefault(sentAt)

/** The subject column: the message's first non-blank line with markdown marks taken out. */
fun termMailSubject(message: String, max: Int = 40): String {
    val line = message.lineSequence().map { it.trim() }.firstOrNull { it.isNotEmpty() } ?: ""
    val plain = line.replace(Regex("^#+\\s*|^[-*]\\s+|\\*\\*|~~|`|_"), "").replace(Regex("\\[([^\\]]*)]\\([^)]*\\)"), "$1").replace("*", "")
    return if (plain.length <= max) plain else plain.take(max - 1) + "~"
}

fun termMailHeader(user: String, count: Int, pending: Int): String =
    "\"/var/mail/$user\": $count ${if (count == 1) "message" else "messages"}" + if (pending > 0) " $pending new" else ""

/** True when the alert came from a coworker rather than the office. Same test as AlertModal. */
fun termIsPeerNote(sentBy: String?): Boolean = sentBy != null && sentBy != "Admin"

// ── note writer ─────────────────────────────────────────────────────────

const val TERM_NOTE_MAX = 140

fun termNoteCounter(length: Int): String = "$length/$TERM_NOTE_MAX"

fun termRecipientLabel(displayName: String?, folderName: String): String = if (displayName != null) "$displayName ($folderName)" else folderName

// ── celebrations ────────────────────────────────────────────────────────

/** How much of [text] is typed out at [progress] (0-1). */
fun termTyped(text: String, progress: Float): String = text.take((text.length * progress.coerceIn(0f, 1f)).roundToInt())

/** The wallet counter while it counts up from [from] to [to]. */
fun termCountUp(from: Int, to: Int, progress: Float): Int = from + ((to - from) * progress.coerceIn(0f, 1f)).roundToInt()

/** `+B KK from streak multiplier 1.5x`, or null when there's no bonus (same test as CoinBanner). */
fun termStreakLine(bonus: Int, multiplier: Double): String? =
    if (bonus <= 0 || multiplier <= 1.0) null else "+$bonus KK from streak multiplier ${String.format(Locale.US, "%.1f", multiplier).removeSuffix(".0")}x"

const val TERM_CONFETTI_CHARS = "*+.o#\$%&@~"

/** One falling character: column (0-1 across), start delay and speed as fractions of the burst. */
data class TermDrop(val x: Float, val delay: Float, val speed: Float, val char: Char, val colorIndex: Int)

fun termConfettiDrops(count: Int, seed: Long = 7L): List<TermDrop> {
    val rng = java.util.Random(seed)
    return List(count) {
        TermDrop(
            x = rng.nextFloat(),
            delay = rng.nextFloat() * 0.35f,
            speed = 0.8f + rng.nextFloat() * 0.9f,
            char = TERM_CONFETTI_CHARS[rng.nextInt(TERM_CONFETTI_CHARS.length)],
            colorIndex = rng.nextInt(3)
        )
    }
}

/** Height fraction a drop has fallen at time [t] (0-1 of the burst); negative before it starts. */
fun termDropY(drop: TermDrop, t: Float): Float = (t - drop.delay) * drop.speed * 1.6f

/** Fade for the whole burst: full until 75%, then out. */
fun termBurstAlpha(t: Float): Float = if (t > 0.75f) ((1f - t) / 0.25f).coerceIn(0f, 1f) else 1f

// ── login ───────────────────────────────────────────────────────────────

fun termLoginBanner(version: String?): String = "Kustom Kraft Cabinets · Hours Tracker" + (version?.takeIf { it.isNotBlank() }?.let { " $it" } ?: "")

fun termWelcome(name: String): String = "Welcome back, ${name.trim().substringBefore(' ').ifBlank { name }}."
