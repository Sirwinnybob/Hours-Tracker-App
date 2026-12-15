package com.example.timecard.ui.timesheet.terminal

import androidx.compose.ui.graphics.Color
import com.example.timecard.ui.timesheet.standard.DayState
import com.example.timecard.ui.timesheet.standard.DaySummary
import com.example.timecard.ui.timesheet.standard.DayTargets
import com.example.timecard.ui.timesheet.standard.formatHours
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.time.temporal.IsoFields
import java.util.Locale

// Terminal layout (Terminal theme, accent key "hacker"): the plain rules behind the screen, kept
// free of Compose so they can be unit tested. See TerminalFrame.kt for the layout itself
// (2026-12-15 mockups: tmux status line, shell prompts, boxed grid, F-key bar, htop board).

/** Phosphor colors for one variant of the Terminal theme. */
data class TermPalette(
    val bg: Color,
    /** Normal text and box lines in use. */
    val fg: Color,
    /** Headings, typed commands, the cursor. */
    val bright: Color,
    /** Labels and quiet text. */
    val dim: Color,
    /** Empty cells, unused box lines, the dotted part of a bar. */
    val faint: Color,
    /** Totals. */
    val total: Color,
    /** Short / error lines. */
    val warn: Color,
    /** Text drawn on an inverse (selected) cell. */
    val onInverse: Color,
    /** 0..1: how much the text and lines glow. 0 = no glow (light mode). */
    val glow: Float,
    /** 0..1: scanline strength. */
    val scan: Float,
    /** 0..1: dark corners. */
    val vignette: Float,
    /** 0..1: the slow bright band that rolls down the screen. */
    val band: Float,
    val isLight: Boolean
)

val TermDark = TermPalette(
    bg = Color(0xFF010601), fg = Color(0xFF33FF66), bright = Color(0xFFB8FFC8), dim = Color(0xFF14A33A),
    faint = Color(0xFF0B4A1C), total = Color(0xFF00FFAA), warn = Color(0xFFFFB000), onInverse = Color(0xFF010601),
    glow = 0.55f, scan = 0.16f, vignette = 0.55f, band = 0.05f, isLight = false
)

/** OLED: pure black, a little less glow and no rolling band (keeps pixels off). */
val TermOled = TermDark.copy(bg = Color(0xFF000000), onInverse = Color(0xFF000000), glow = 0.4f, scan = 0.1f, vignette = 0.3f, band = 0f)

/** Light: green ink on pale paper, no CRT effects. */
val TermLight = TermPalette(
    bg = Color(0xFFEEF5E6), fg = Color(0xFF0B5D1E), bright = Color(0xFF053312), dim = Color(0xFF3F7F4C),
    faint = Color(0xFFB9D3B0), total = Color(0xFF007A4D), warn = Color(0xFFA15C00), onInverse = Color(0xFFEEF5E6),
    glow = 0f, scan = 0f, vignette = 0f, band = 0f, isLight = true
)

fun terminalPalette(isDark: Boolean, isOled: Boolean): TermPalette = when {
    !isDark -> TermLight
    isOled -> TermOled
    else -> TermDark
}

/** How a block bar of [cells] characters is filled for [progress]: whole blocks plus one partial block (0..1). */
data class BarFill(val full: Int, val partial: Float)

fun barFill(progress: Float, cells: Int): BarFill {
    if (cells <= 0) return BarFill(0, 0f)
    val exact = progress.coerceIn(0f, 1f) * cells
    val full = exact.toInt().coerceAtMost(cells)
    val partial = if (full >= cells) 0f else exact - full
    return BarFill(full, partial)
}

/** The status word after a day's bar: "ok", "-3.5 short", "4.0" (Saturday), "" (nothing yet on a day off). */
fun termDayStatus(d: DaySummary): String = when (d.state) {
    DayState.Met -> "ok"
    DayState.NoTarget -> if (d.total > 0) formatHours(d.total) else ""
    else -> "-${formatHours(d.shortBy)} short"
}

/** "38.0/40.0 h". */
fun termWeekLine(total: Double, target: Double = DayTargets.WEEK_TARGET): String = "${formatHours(total)}/${formatHours(target)} h"

private val MONTH_DAY: DateTimeFormatter = DateTimeFormatter.ofPattern("MMM d", Locale.US)

/** "week 50 · Dec 7 - Dec 12" (Mon to Sat), or "week" when the date is unknown. */
fun termWeekTitle(weekStart: LocalDate?): String {
    if (weekStart == null) return "week"
    val week = weekStart.get(IsoFields.WEEK_OF_WEEK_BASED_YEAR)
    return "week $week · ${weekStart.format(MONTH_DAY)} - ${weekStart.plusDays(5).format(MONTH_DAY)}"
}

/** ISO week number of [weekStart] as text ("50"), or "" when unknown. */
fun termWeekNumber(weekStart: LocalDate?): String = weekStart?.get(IsoFields.WEEK_OF_WEEK_BASED_YEAR)?.toString() ?: ""

/**
 * The shell user name for a display name: the first word, lower case, letters and digits only
 * ("Sam K." → "sam", "Mia-Jo T" → "miajo"). Falls back to "user".
 */
fun termUser(displayName: String?): String {
    val first = displayName?.trim()?.split(Regex("\\s+"))?.firstOrNull().orEmpty()
    val clean = first.lowercase(Locale.US).filter { it in 'a'..'z' || it in '0'..'9' }
    return clean.ifEmpty { "user" }.take(12)
}

/** "sam@kkc:~$". */
fun termPrompt(user: String, path: String = "~"): String = "$user@kkc:$path$"

private val CLOCK: DateTimeFormatter = DateTimeFormatter.ofPattern("EEE HH:mm", Locale.US)

/** "Fri 09:02" for the status line. */
fun termClock(now: LocalDateTime): String = now.format(CLOCK)

private val LOG_TIME: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm:ss", Locale.US)

fun termLogTime(now: LocalDateTime): String = now.format(LOG_TIME)

/** The windows in the tmux-style status line, in order. Numbers are their place in the list. */
enum class TermTab(val label: String) { Hours("hours"), Stats("stats"), Board("board"), Goals("goals"), Shop("shop"), Profile("profile") }

/** Windows that exist for this login (the board, goals, shop and profile need their view models). */
fun termTabs(board: Boolean, goals: Boolean, shop: Boolean, profile: Boolean): List<TermTab> = buildList {
    add(TermTab.Hours)
    add(TermTab.Stats)
    if (board) add(TermTab.Board)
    if (goals) add(TermTab.Goals)
    if (shop) add(TermTab.Shop)
    if (profile) add(TermTab.Profile)
}

/** One function key on the bottom bar. [action] says what it does; [label] is what it shows. */
data class TermKey(val number: Int, val label: String, val action: String, val snowball: Boolean = false)

object TermActions {
    const val THIS_WEEK = "this_week"
    const val LAST_WEEK = "last_week"
    const val SAVE = "save"
    const val UNDO = "undo"
    const val REDO = "redo"
    const val ADD_ROW = "add_row"
    const val FILL = "fill"
    const val SNOWBALL = "snowball"
    const val HELP = "help"
    const val EXIT = "exit"
    const val BACK = "back"
}

/**
 * The F-key bar for the hours window. F8 throws a snowball only while snowballs are in the shop;
 * F10 leaves (back to KKC when it launched us, else log out).
 */
fun termHoursKeys(snowball: Boolean): List<TermKey> = listOf(
    TermKey(1, "Week", TermActions.THIS_WEEK),
    TermKey(2, "Last", TermActions.LAST_WEEK),
    TermKey(3, "Save", TermActions.SAVE),
    TermKey(4, "Undo", TermActions.UNDO),
    TermKey(5, "Redo", TermActions.REDO),
    TermKey(6, "Row+", TermActions.ADD_ROW),
    TermKey(7, "Fill", TermActions.FILL),
    if (snowball) TermKey(8, "Snow", TermActions.SNOWBALL, snowball = true) else TermKey(8, "", ""),
    TermKey(9, "Help", TermActions.HELP),
    TermKey(10, "Exit", TermActions.EXIT)
)

/** F-keys for the other inline windows (board, shop): F8 snowball, F9 help, F10 back to hours. */
fun termWindowKeys(snowball: Boolean, extra: List<TermKey> = emptyList()): List<TermKey> {
    val byNumber = extra.associateBy { it.number }
    return (1..10).map { n ->
        byNumber[n] ?: when (n) {
            8 -> if (snowball) TermKey(8, "Snow", TermActions.SNOWBALL, snowball = true) else TermKey(8, "", "")
            9 -> TermKey(9, "Help", TermActions.HELP)
            10 -> TermKey(10, "Back", TermActions.BACK)
            else -> TermKey(n, "", "")
        }
    }
}

/** The day F7 fills with SHOP: today when it is short, else the first short weekday; null when none is short. */
fun termFillDay(days: List<DaySummary>): Int? =
    days.firstOrNull { it.isToday && it.canFillShop }?.index ?: days.firstOrNull { it.canFillShop }?.index

enum class TermTag { OK, INFO, WARN }

data class TermLogLine(val time: String, val tag: TermTag, val text: String)

/**
 * Log lines for a change in the week: a day that just reached its target, and the week reaching
 * 40 h. [before] is null on the first load (nothing is logged for what was already there).
 */
fun termProgressEvents(before: List<DaySummary>?, after: List<DaySummary>): List<Pair<TermTag, String>> {
    if (before == null) return emptyList()
    val out = mutableListOf<Pair<TermTag, String>>()
    after.forEach { d ->
        val was = before.getOrNull(d.index) ?: return@forEach
        if (d.state == DayState.Met && was.state != DayState.Met) out += TermTag.OK to "${d.label} hit ${formatHours(d.total)} h"
    }
    val weekBefore = before.sumOf { it.total }
    val weekAfter = after.sumOf { it.total }
    if (weekBefore < DayTargets.WEEK_TARGET && weekAfter >= DayTargets.WEEK_TARGET) out += TermTag.OK to "week done: ${formatHours(weekAfter)} h"
    return out
}

/** Keeps the newest [max] lines. */
fun List<TermLogLine>.termTail(max: Int): List<TermLogLine> = if (size <= max) this else subList(size - max, size)

/** The lines the screen prints when it opens (after the typed command). */
fun termBootLines(weekTitle: String, jobCount: Int): List<String> = listOf(
    "kkc hours v4 · tty1",
    "loading $weekTitle ...",
    "$jobCount ${if (jobCount == 1) "job" else "jobs"} on the card"
)

/** Short lower-case names for the KKC destinations on the terminal status line / side pane. */
fun termKkcLabel(route: String): String = when (route) {
    "dashboard" -> "dash"
    "jobs" -> "jobs"
    "search" -> "search"
    "calculator" -> "calc"
    "hours" -> "hours"
    "timecard" -> "clock"
    "supply" -> "supply"
    "settings" -> "settings"
    "standards" -> "library"
    else -> route.lowercase(Locale.US).take(8)
}

/** Shop window: words for an item's action, in shell style ("buy", "use", "in use", "need 40"). */
fun termShopAction(owned: Boolean, isTheme: Boolean, isCurrentTheme: Boolean, comingSoon: Boolean, soldOut: Boolean, pending: Boolean, need: Int?, limited: Boolean): String = when {
    owned -> if (!isTheme) "owned" else if (isCurrentTheme) "in use" else "use"
    comingSoon -> "soon"
    soldOut -> "sold out"
    pending -> "pending"
    need != null -> "need $need"
    limited -> "claim"
    else -> "buy"
}

/** The board's sort columns (htop F-keys). */
enum class TermBoardSort(val label: String) { Week("week"), Month("month"), Streak("streak"), Coins("coins") }

/** Board meter: fraction of the busiest person's value, 0..1. */
fun termShare(value: Double, max: Double): Float = if (max <= 0.0) 0f else (value / max).toFloat().coerceIn(0f, 1f)

/** Coworkers whose name contains [query] (case ignored), for `throw snowball --to <query>`. Blank → everyone. */
fun <T> termMatches(items: List<T>, query: String, name: (T) -> String): List<T> {
    val q = query.trim()
    return if (q.isEmpty()) items else items.filter { name(it).contains(q, ignoreCase = true) }
}

/** F9 help text: what each key and window does. Lines starting with two spaces are details. */
fun termHelpLines(tabs: List<TermTab>, launchedByKkc: Boolean): List<String> = buildList {
    add("windows (tap the top line)")
    tabs.forEachIndexed { i, t ->
        add("  $i:${t.label}  " + when (t) {
            TermTab.Hours -> "your week: type hours, pick jobs"
            TermTab.Stats -> "totals, jobs, hours by day, job search"
            TermTab.Board -> "leaderboard (tap a person for their profile)"
            TermTab.Goals -> "this week's challenges"
            TermTab.Shop -> "spend KK"
            TermTab.Profile -> "settings, theme, alerts"
        })
    }
    add("keys (bottom line)")
    add("  F1 this week   F2 last week   F3 save now")
    add("  F4 undo        F5 redo        F6 add a row")
    add("  F7 fill the short day with SHOP")
    add("  F8 throw a snowball (while they are in the shop)")
    add("  F10 " + if (launchedByKkc) "back to KKC" else "log out")
    add("on the board: F1-F4 sort, F5 activity feed, F10 back")
    add("in stats: F1-F5 period, F6 date range, F7 job search")
    add("in goals: F1 reload · in profile: F1 mail, F2 shop")
}
