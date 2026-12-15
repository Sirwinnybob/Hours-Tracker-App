package com.example.timecard.ui.timesheet.terminal

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.timecard.domain.ActiveJob
import com.example.timecard.domain.ActiveJobs
import com.example.timecard.domain.JobValidator
import com.example.timecard.ui.timesheet.SaveStatus
import com.example.timecard.ui.timesheet.TimesheetUiState
import com.example.timecard.ui.timesheet.getDayTotal
import com.example.timecard.ui.timesheet.getGrandTotal
import com.example.timecard.ui.timesheet.getRowTotal
import com.example.timecard.ui.timesheet.standard.DayState
import com.example.timecard.ui.timesheet.standard.DaySummary
import com.example.timecard.ui.timesheet.standard.GridActions
import com.example.timecard.ui.timesheet.standard.JobPick
import com.example.timecard.ui.timesheet.standard.firstEmptyRow
import com.example.timecard.ui.timesheet.standard.formatHours
import com.example.timecard.ui.timesheet.standard.summarizeDays
import com.example.timecard.ui.timesheet.standard.todayIndexIn
import com.example.timecard.ui.timesheet.standard.visibleRowIndices
import com.example.timecard.ui.timesheet.standard.weekStartOf
import java.time.LocalDate
import java.time.LocalDateTime
import java.util.Locale

private const val JOB_COL_DP = 150
private const val TOTAL_COL_DP = 64

/**
 * Remembers the hours screen's log: saves, week switches and days reaching their target, as
 * `HH:mm:ss [ OK ] ...` lines. Kept by TerminalFrame's caller so it survives tab switches.
 */
class TerminalLog {
    var lines by mutableStateOf(listOf<TermLogLine>())
        private set

    fun add(tag: TermTag, text: String) {
        lines = (lines + TermLogLine(termLogTime(LocalDateTime.now()), tag, text)).termTail(40)
    }
}

/** Week summary for [uiState]: today only when the current week is showing. */
internal fun terminalDays(uiState: TimesheetUiState): List<DaySummary> {
    val weekStart = weekStartOf(uiState.activeWeekDate)
    val today = if (uiState.isViewingPrevious) null else todayIndexIn(weekStart, LocalDate.now())
    return summarizeDays((0 until 6).map { uiState.getDayTotal(it) }, weekStart, today)
}

/**
 * The hours window: `hours --week N` prints the week (a WEEK meter and one line per day with its
 * shop top-up), then `edit` opens the boxed grid with the job column, the hour cells, totals and
 * the lunch switches, then the log and a prompt with a blinking cursor. Landscape puts the summary
 * and log on the left and the grid on the right, like two tmux panes.
 */
@Composable
internal fun TerminalTimesheet(
    uiState: TimesheetUiState,
    user: String,
    activeJobs: List<ActiveJob>,
    canUndo: Boolean,
    canRedo: Boolean,
    actions: GridActions,
    log: TerminalLog,
    onSnowball: (() -> Unit)?,
    modifier: Modifier = Modifier,
    /** Bumped by F6: adds a row and opens the job lookup on it, like [ add row ]. */
    addRowRequest: Int = 0
) {
    val pal = LocalTermPalette.current
    if (uiState.isLockedByAnotherUser) {
        Column(modifier.fillMaxSize().padding(16.dp).verticalScroll(rememberScrollState())) {
            TermPromptLine(user, "hours --week ${termWeekNumber(weekStartOf(uiState.activeWeekDate))}")
            TermText("error: timecard is locked", color = pal.warn)
            Spacer(Modifier.height(TERM_LINE))
            TermText(
                "Another tablet is using this timecard, or it was changed in the last 5 minutes.\n\n" +
                    "If the lock stays:\n  1. wait 5 minutes\n  2. sync your tablet\n  3. restart, then sync your tablet\n\n" +
                    "Still locked? Tell Winston and he will unlock it.",
                color = pal.fg, maxLines = 20
            )
            Spacer(Modifier.height(TERM_LINE))
            TermPromptLine(user, "", cursor = true)
        }
        return
    }

    val days = terminalDays(uiState)
    val weekStart = weekStartOf(uiState.activeWeekDate)
    val weekNo = termWeekNumber(weekStart)
    val jobCount = uiState.jobs.count { it.isNotBlank() }

    // Log: days that reach their target and the week reaching 40 h (not what was already there on load).
    var lastDays by remember { mutableStateOf<List<DaySummary>?>(null) }
    var lastWeek by remember { mutableStateOf("") }
    LaunchedEffect(days, uiState.activeWeekDate, uiState.isDataLoaded) {
        if (!uiState.isDataLoaded) return@LaunchedEffect
        if (lastWeek != uiState.activeWeekDate) {
            if (lastWeek.isNotEmpty()) log.add(TermTag.INFO, "switched to ${termWeekTitle(weekStart)}")
            lastWeek = uiState.activeWeekDate
            lastDays = days
            return@LaunchedEffect
        }
        termProgressEvents(lastDays, days).forEach { (tag, text) -> log.add(tag, text) }
        lastDays = days
    }
    var lastSave by remember { mutableStateOf(uiState.saveStatus) }
    LaunchedEffect(uiState.saveStatus) {
        val now = uiState.saveStatus
        if (now != lastSave) {
            when (now) {
                SaveStatus.SAVED -> if (lastSave == SaveStatus.SYNCING) log.add(TermTag.OK, "saved")
                SaveStatus.ERROR -> log.add(TermTag.WARN, if (uiState.loadFailed) "could not load the week" else "save failed, will retry")
                SaveStatus.SYNCING -> {}
            }
            lastSave = now
        }
    }

    BoxWithConstraints(modifier.fillMaxSize()) {
        val wide = maxWidth > maxHeight && maxWidth >= 900.dp
        if (wide) {
            Row(Modifier.fillMaxSize()) {
                Column(Modifier.weight(0.42f).fillMaxHeight().verticalScroll(rememberScrollState()).padding(start = 12.dp, end = 6.dp, top = 6.dp)) {
                    TermPromptLine(user, "hours --week $weekNo", typeOnOpen = true)
                    termBootLines(termWeekTitle(weekStart), jobCount).forEach { TermText(it, color = pal.dim) }
                    WeekSummary(days, uiState.getGrandTotal(), weekStart, actions, onSnowball)
                    LogTail(log, user, 8)
                }
                PaneDivider()
                Column(Modifier.weight(0.58f).fillMaxHeight().imePadding().verticalScroll(rememberScrollState()).padding(start = 6.dp, end = 12.dp, top = 6.dp)) {
                    TermPromptLine(user, "edit --week $weekNo")
                    EditGrid(uiState, days, activeJobs, canUndo, canRedo, actions, addRowRequest)
                }
            }
        } else {
            Column(Modifier.fillMaxSize().imePadding().verticalScroll(rememberScrollState()).padding(horizontal = 12.dp, vertical = 6.dp)) {
                TermPromptLine(user, "hours --week $weekNo", typeOnOpen = true)
                termBootLines(termWeekTitle(weekStart), jobCount).forEach { TermText(it, color = pal.dim) }
                WeekSummary(days, uiState.getGrandTotal(), weekStart, actions, onSnowball)
                TermPromptLine(user, "edit --week $weekNo")
                EditGrid(uiState, days, activeJobs, canUndo, canRedo, actions, addRowRequest)
                LogTail(log, user, 5)
            }
        }
    }
}

@Composable
private fun PaneDivider() {
    val pal = LocalTermPalette.current
    Box(
        Modifier.width(3.dp).fillMaxHeight().drawBehind {
            termLine(pal.dim, pal.glow, androidx.compose.ui.geometry.Offset(size.width / 2, 0f), androidx.compose.ui.geometry.Offset(size.width / 2, size.height), 1.4.dp.toPx())
        }
    )
}

/** `week 50 · Dec 7 - Dec 12`, the WEEK meter, then one line per day: bar, hours, status, top-up. */
@Composable
private fun WeekSummary(days: List<DaySummary>, total: Double, weekStart: LocalDate?, actions: GridActions, onSnowball: (() -> Unit)?) {
    val pal = LocalTermPalette.current
    TermBox(Modifier.fillMaxWidth().padding(vertical = 4.dp), title = termWeekTitle(weekStart), lineColor = pal.dim) {
        Column {
            Row(Modifier.fillMaxWidth().height(TERM_LINE), verticalAlignment = Alignment.CenterVertically) {
                TermText("WEEK", color = pal.bright, modifier = Modifier.width(56.dp))
                TermBar((total / 40.0).toFloat(), 20, Modifier.weight(1f).height(TERM_LINE), color = if (total >= 40.0) pal.total else pal.fg)
                TermText(" " + termWeekLine(total), color = if (total >= 40.0) pal.total else pal.bright)
            }
            Spacer(Modifier.height(6.dp))
            days.forEach { d ->
                Row(
                    Modifier.fillMaxWidth().height(TERM_LINE + 8.dp)
                        .then(if (d.isToday) Modifier.background(pal.faint.copy(alpha = 0.35f)) else Modifier),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TermText((if (d.isToday) ">" else " ") + d.label, color = if (d.isToday) pal.bright else pal.fg, modifier = Modifier.width(56.dp))
                    if (d.target > 0) TermBar(d.progress, 12, Modifier.weight(1f).height(TERM_LINE), color = dayColor(d))
                    else Spacer(Modifier.weight(1f))
                    TermText(formatHours(d.total).padStart(5), color = dayColor(d), modifier = Modifier.width(64.dp))
                    Box(Modifier.width(150.dp), contentAlignment = Alignment.CenterEnd) {
                        if (d.canFillShop) TermButton("+${formatHours(d.shortBy)} shop", { actions.onFillShop(d.index) }, color = pal.warn)
                        else TermText(termDayStatus(d), color = dayColor(d))
                    }
                }
            }
            if (onSnowball != null) {
                Spacer(Modifier.height(6.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) { TermButton("throw snowball", onSnowball) }
            }
        }
    }
}

@Composable
private fun dayColor(d: DaySummary) = LocalTermPalette.current.let { pal ->
    when (d.state) {
        DayState.Met -> pal.total
        DayState.Partial -> pal.fg
        DayState.NotStarted -> pal.dim
        DayState.NoTarget -> if (d.total > 0) pal.fg else pal.dim
    }
}

/** The boxed grid: JOB · Mon–Sat · TOT, then DAY TOTAL and LUNCH, then the row buttons. */
@Composable
private fun EditGrid(
    uiState: TimesheetUiState,
    days: List<DaySummary>,
    activeJobs: List<ActiveJob>,
    canUndo: Boolean,
    canRedo: Boolean,
    actions: GridActions,
    addRowRequest: Int
) {
    val pal = LocalTermPalette.current
    val focusManager = LocalFocusManager.current
    var pendingRow by remember { mutableStateOf<Int?>(null) }
    var lookupRow by remember { mutableStateOf<Int?>(null) }
    var flashRow by remember { mutableStateOf<Int?>(null) }
    var focusedRow by remember { mutableIntStateOf(-1) }
    var focusedDay by remember { mutableIntStateOf(-1) }
    LaunchedEffect(flashRow) { if (flashRow != null) { kotlinx.coroutines.delay(1400); flashRow = null } }
    val rows = visibleRowIndices(uiState.jobs, uiState.hours, uiState.numRows, pendingRow)
    val addRow: () -> Unit = {
        focusManager.clearFocus()
        val target = firstEmptyRow(uiState.jobs, uiState.hours, uiState.numRows) ?: actions.onAddRow()
        pendingRow = target
        lookupRow = target
    }
    var handledAddRow by remember { mutableIntStateOf(addRowRequest) }
    LaunchedEffect(addRowRequest) { if (addRowRequest != handledAddRow) { handledAddRow = addRowRequest; addRow() } }
    val closeLookup: () -> Unit = {
        val r = lookupRow
        lookupRow = null
        if (r != null && r == pendingRow && uiState.jobs.getOrElse(r) { "" }.isBlank()) pendingRow = null
    }

    TermBox(Modifier.fillMaxWidth().padding(vertical = 4.dp), title = "timecard", lineColor = pal.dim) {
        Column {
            GridLine {
                TermText("JOB", color = pal.bright, modifier = Modifier.width(JOB_COL_DP.dp))
                days.forEach { d ->
                    Box(Modifier.weight(1f).then(if (d.isToday) Modifier.background(pal.fg) else Modifier), contentAlignment = Alignment.Center) {
                        TermText(d.label, color = if (d.isToday) pal.onInverse else pal.bright)
                    }
                }
                TermText("TOT", color = pal.bright, modifier = Modifier.width(TOTAL_COL_DP.dp).padding(start = 8.dp))
            }
            TermRule(Modifier.fillMaxWidth().height(10.dp))
            if (rows.isEmpty()) TermText("  (no jobs yet: tap [ add row ])", color = pal.dim)
            rows.forEach { row ->
                val job = uiState.jobs.getOrElse(row) { "" }
                GridLine(44.dp) {
                    JobCell(
                        job = job,
                        name = ActiveJobs.find(job, activeJobs)?.name,
                        highlight = flashRow == row || lookupRow == row,
                        onOpen = { focusManager.clearFocus(); lookupRow = row },
                        lookup = { anchorPx ->
                            if (lookupRow == row) TerminalJobLookup(
                                currentJob = job,
                                activeJobs = activeJobs,
                                jobsOnCard = buildMap { uiState.jobs.forEachIndexed { i, j -> if (i != row && j.isNotBlank()) put(j.uppercase(), i) } },
                                anchorHeightPx = anchorPx,
                                onPick = { pick ->
                                    when (pick) {
                                        is JobPick.Entry -> { actions.onJobChange(row, pick.job); lookupRow = null; pendingRow = null }
                                        is JobPick.ExistingRow -> {
                                            lookupRow = null
                                            if (row == pendingRow && job.isBlank()) pendingRow = null
                                            flashRow = pick.rowIndex
                                        }
                                    }
                                },
                                onDismiss = closeLookup
                            )
                        }
                    )
                    days.forEachIndexed { d, summary ->
                        HourCell(
                            value = uiState.hours.getOrNull(row)?.getOrNull(d) ?: "",
                            today = summary.isToday,
                            description = "${summary.label} hours, row ${row + 1}",
                            onChange = { actions.onHoursChange(row, d, it) },
                            onFocus = { focused ->
                                if (focused) { focusedRow = row; focusedDay = d } else {
                                    actions.onSnapHours(row, d)
                                    if (focusedRow == row && focusedDay == d) { focusedRow = -1; focusedDay = -1 }
                                }
                            }
                        )
                    }
                    val total = uiState.getRowTotal(row)
                    TermText(formatHours(total), color = if (total > 0) pal.bright else pal.dim, modifier = Modifier.width(TOTAL_COL_DP.dp).padding(start = 8.dp))
                }
                if (focusedRow == row && focusedDay >= 0) {
                    val d = focusedDay
                    val current = uiState.hours.getOrNull(row)?.getOrNull(d)?.toDoubleOrNull() ?: 0.0
                    QuickSteps(days.getOrNull(d)?.label ?: "", current, onSet = { actions.onHoursChange(row, d, it) }, onDone = { focusManager.clearFocus() })
                }
            }
            TermRule(Modifier.fillMaxWidth().height(10.dp))
            GridLine {
                TermText("DAY TOTAL", color = pal.bright, modifier = Modifier.width(JOB_COL_DP.dp))
                days.forEach { d ->
                    Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                        TermText(if (d.state == DayState.NoTarget && d.total == 0.0) "-" else formatHours(d.total), color = dayColor(d))
                    }
                }
                TermText(formatHours(uiState.getGrandTotal()), color = pal.total, modifier = Modifier.width(TOTAL_COL_DP.dp).padding(start = 8.dp))
            }
            GridLine(40.dp) {
                TermText("LUNCH", color = pal.bright, modifier = Modifier.width(JOB_COL_DP.dp))
                days.forEach { d ->
                    val taken = d.index !in uiState.noLunchDays
                    Box(
                        Modifier.weight(1f).fillMaxHeight()
                            .clickable(role = Role.Switch, onClickLabel = "Toggle lunch for ${d.label}") { actions.onToggleNoLunch(d.index) },
                        contentAlignment = Alignment.Center
                    ) { TermText(if (taken) "[x]" else "[ ]", color = if (taken) pal.fg else pal.dim) }
                }
                Spacer(Modifier.width(TOTAL_COL_DP.dp))
            }
            Spacer(Modifier.height(8.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                TermButton("add row", addRow, inverse = true)
                Spacer(Modifier.weight(1f))
                TermButton("undo", actions.onUndo, enabled = canUndo)
                TermButton("redo", actions.onRedo, enabled = canRedo)
            }
        }
    }
}

@Composable
private fun GridLine(height: Dp = TERM_LINE + 4.dp, content: @Composable RowScope.() -> Unit) {
    Row(Modifier.fillMaxWidth().height(height), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp), content = content)
}

/** `4123-26  ` with the job's name under it; tap opens the lookup. A delivery job shows `-> dlv`. */
@Composable
private fun JobCell(job: String, name: String?, highlight: Boolean, onOpen: () -> Unit, lookup: @Composable (Int) -> Unit) {
    val pal = LocalTermPalette.current
    var heightPx by remember { mutableIntStateOf(0) }
    val delivery = JobValidator.isDeliveryJob(job)
    val invalid = job.isNotBlank() && !JobValidator.isValidJobEntry(job)
    Box(Modifier.width(JOB_COL_DP.dp).fillMaxHeight()) {
        Column(
            Modifier.fillMaxSize()
                .onSizeChanged { heightPx = it.height }
                .then(if (highlight) Modifier.background(pal.fg) else Modifier)
                .clickable(role = Role.Button, onClickLabel = "Pick job", onClick = onOpen)
                .padding(horizontal = 2.dp),
            verticalArrangement = Arrangement.Center
        ) {
            val ink = when {
                highlight -> pal.onInverse
                job.isBlank() -> pal.dim
                invalid -> pal.warn
                else -> pal.bright
            }
            if (job.isBlank()) TermText("pick job_", color = ink)
            else {
                TermText((if (delivery) job.dropLast(1) else job).lowercase(Locale.US), color = ink)
                val sub = listOfNotNull(name, if (delivery) "delivery" else null).joinToString(" · ")
                if (sub.isNotEmpty()) TermText(sub.lowercase(Locale.US), color = if (highlight) pal.onInverse else pal.dim, size = 16.sp)
            }
        }
        lookup(heightPx)
    }
}

@Composable
private fun RowScope.HourCell(value: String, today: Boolean, description: String, onChange: (String) -> Unit, onFocus: (Boolean) -> Unit) {
    val pal = LocalTermPalette.current
    val focusManager = LocalFocusManager.current
    var focused by remember { mutableStateOf(false) }
    Box(
        Modifier.weight(1f).fillMaxHeight()
            .then(if (focused) Modifier.background(pal.faint) else if (today) Modifier.background(pal.faint.copy(alpha = 0.3f)) else Modifier)
            .drawBehind { if (focused) termFocusOutline(pal.bright) },
        contentAlignment = Alignment.Center
    ) {
        if (value.isEmpty() && !focused) TermText(".", color = pal.dim)
        BasicTextField(
            value = value,
            onValueChange = onChange,
            singleLine = true,
            textStyle = termStyle(pal.bright, TERM_SP, pal.glow).copy(textAlign = TextAlign.Center),
            cursorBrush = SolidColor(pal.bright),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Next),
            keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Next) }),
            decorationBox = { inner -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { inner() } },
            modifier = Modifier.fillMaxSize().semantics { contentDescription = description }
                .onFocusChanged { if (it.isFocused != focused) { focused = it.isFocused; onFocus(it.isFocused) } }
        )
    }
}

/** `tue 6.50  [ -.25 ] [ +.25 ] [ +.5 ] [ +1 ] [ +1.5 ] [ done ]` for the focused cell. */
@Composable
private fun QuickSteps(dayLabel: String, current: Double, onSet: (String) -> Unit, onDone: () -> Unit) {
    val pal = LocalTermPalette.current
    fun fmt(v: Double): String { val r = Math.round(v.coerceAtLeast(0.0) * 4.0) / 4.0; return if (r > 0) String.format(Locale.US, "%.2f", r) else "" }
    Row(Modifier.fillMaxWidth().height(40.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        TermText("${dayLabel.lowercase(Locale.US)} ${String.format(Locale.US, "%.2f", current)}", color = pal.bright, modifier = Modifier.width(JOB_COL_DP.dp))
        TermButton("-.25", { onSet(fmt(current - 0.25)) }, color = pal.warn)
        listOf(0.25 to "+.25", 0.5 to "+.5", 1.0 to "+1", 1.5 to "+1.5").forEach { (step, label) ->
            TermButton(label, { onSet(fmt(current + step)) })
        }
        TermButton("done", onDone, inverse = true)
    }
}

/** `tail -n N hours.log`, then a fresh prompt with the cursor. */
@Composable
private fun LogTail(log: TerminalLog, user: String, max: Int) {
    val pal = LocalTermPalette.current
    TermPromptLine(user, "tail -n $max hours.log")
    val lines = log.lines.termTail(max)
    if (lines.isEmpty()) TermText("(nothing logged yet)", color = pal.dim)
    lines.forEach { TermLogRow(it) }
    TermPromptLine(user, "", cursor = true)
    Spacer(Modifier.height(12.dp))
}
