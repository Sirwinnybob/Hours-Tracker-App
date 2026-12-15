package com.example.timecard.ui.stats

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.example.timecard.domain.DateUtils
import com.example.timecard.domain.StatsPeriod
import com.example.timecard.ui.timesheet.standard.formatHours
import com.example.timecard.ui.timesheet.terminal.LocalTermPalette
import com.example.timecard.ui.timesheet.terminal.TERM_LINE
import com.example.timecard.ui.timesheet.terminal.TERM_STATS_PERIODS
import com.example.timecard.ui.timesheet.terminal.TermBar
import com.example.timecard.ui.timesheet.terminal.TermButton
import com.example.timecard.ui.timesheet.terminal.TermField
import com.example.timecard.ui.timesheet.terminal.TermPopup
import com.example.timecard.ui.timesheet.terminal.TermRule
import com.example.timecard.ui.timesheet.terminal.TermSection
import com.example.timecard.ui.timesheet.terminal.TermText
import com.example.timecard.ui.timesheet.terminal.termDayBreakdown
import com.example.timecard.ui.timesheet.terminal.termDayLines
import com.example.timecard.ui.timesheet.terminal.termJobLines
import com.example.timecard.ui.timesheet.terminal.termPeriodLabel
import com.example.timecard.ui.timesheet.terminal.termRangeValid
import com.example.timecard.ui.timesheet.terminal.termShare
import com.example.timecard.ui.timesheet.terminal.termStatsCommand
import com.example.timecard.ui.timesheet.terminal.termStatsSummary
import java.time.LocalDate

/**
 * Statistics as a terminal window (2026-12-15 mockup): `stats --this-week`, the period buttons, the
 * four totals in a `df`-style row, the job breakdown and hours by weekday as block bars, then
 * `grep jobs` for the job search. Same numbers as StatsModal. [rangeOpen] shows the date range
 * popup (F6); [grepRequest] going up moves focus to the grep prompt (F7).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun TerminalStats(
    viewModel: StatsViewModel,
    rangeOpen: Boolean,
    onRangeOpen: () -> Unit,
    onRangeClose: () -> Unit,
    grepRequest: Int,
    modifier: Modifier = Modifier
) {
    val pal = LocalTermPalette.current
    val stats = viewModel.stats
    val period = viewModel.selectedPeriod
    val scroll = rememberScrollState()
    val grepFocus = remember { FocusRequester() }
    var searched by remember { mutableStateOf<String?>(null) }
    val runSearch = { searched = viewModel.searchQuery.trim(); viewModel.searchJob() }
    LaunchedEffect(grepRequest) {
        if (grepRequest > 0) {
            scroll.animateScrollTo(scroll.maxValue)
            runCatching { grepFocus.requestFocus() }
        }
    }

    Column(modifier.fillMaxSize().verticalScroll(scroll).padding(horizontal = 12.dp, vertical = 6.dp)) {
        TermText("$ ${termStatsCommand(period)}", color = pal.dim)
        FlowRow(Modifier.fillMaxWidth().padding(vertical = 4.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            TERM_STATS_PERIODS.forEach { p ->
                TermButton(termPeriodLabel(p), { viewModel.loadStats(p) }, inverse = p == period)
            }
            TermButton(termPeriodLabel(StatsPeriod.Custom("", "")), onRangeOpen, inverse = period is StatsPeriod.Custom)
        }
        if (period is StatsPeriod.Custom) TermText("${period.startDate} to ${period.endDate}", color = pal.dim)

        if (stats == null || stats.weekCount == 0) {
            Spacer(Modifier.height(12.dp))
            TermText(if (stats == null) "loading ..." else "No data available for this period.", color = pal.dim)
        } else {
            val sum = termStatsSummary(stats.totalHours, stats.shopHours, stats.jobMap.count { it.value > 0 }, stats.weekCount)
            TermText("${stats.weekCount} ${if (stats.weekCount == 1) "week" else "weeks"} of timecards", color = pal.dim)
            // Four figures, like `df` columns.
            TermRule(Modifier.fillMaxWidth().height(10.dp), color = pal.dim)
            Row(Modifier.fillMaxWidth()) {
                listOf(
                    Triple("TOTAL", "${formatHours(sum.total)} h", pal.total),
                    Triple("SHOP", "${formatHours(sum.shop)} h  ${sum.shopPercent}%", pal.fg),
                    Triple("JOBS", sum.jobs.toString(), pal.fg),
                    Triple("AVG/DAY", "${formatHours(sum.avgPerDay)} h", pal.fg)
                ).forEach { (h, v, c) ->
                    Column(Modifier.weight(1f).padding(start = 6.dp)) {
                        TermText(h, color = pal.dim)
                        TermText(v, color = c)
                    }
                }
            }
            TermRule(Modifier.fillMaxWidth().height(10.dp), color = pal.dim)

            TermSection("job breakdown")
            val jobs = termJobLines(stats.jobMap, stats.totalHours)
            val topJob = jobs.firstOrNull()?.hours ?: 0.0
            jobs.forEach { j ->
                Row(Modifier.fillMaxWidth().height(TERM_LINE + 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    TermText(j.job, color = if (j.job.equals("SHOP", true)) pal.fg else pal.bright, modifier = Modifier.width(120.dp))
                    TermText("[", color = pal.dim)
                    TermBar(termShare(j.hours, topJob), 20, Modifier.weight(1f).height(TERM_LINE))
                    TermText("]", color = pal.dim)
                    TermText("${formatHours(j.hours)} h".padStart(8), color = pal.fg)
                    TermText("${j.percent}%".padStart(5), color = pal.dim)
                }
            }

            TermSection(if (stats.weekCount > 1) "hours by day (average)" else "hours by day")
            termDayLines(stats.dailyTotals, stats.weekCount).forEach { d ->
                Row(Modifier.fillMaxWidth().height(TERM_LINE + 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    TermText(d.label, color = pal.fg, modifier = Modifier.width(48.dp))
                    TermText("[", color = pal.dim)
                    TermBar((d.hours / 10.0).toFloat().coerceIn(0f, 1f), 20, Modifier.weight(1f).height(TERM_LINE), color = if (d.met) pal.bright else pal.fg)
                    TermText("]", color = pal.dim)
                    TermText("${formatHours(d.hours)} h".padStart(8), color = pal.fg)
                    TermText(
                        when {
                            d.target <= 0 -> "".padStart(8)
                            d.met -> "  [ OK ]"
                            else -> "-${formatHours(d.target - d.hours)} h".padStart(8)
                        },
                        color = if (d.met) pal.bright else pal.dim
                    )
                }
            }
            TermText("target line: 9 h Mon-Thu, 4 h Fri", color = pal.dim)
        }

        // Job search: the same search as the other themes (StatsViewModel.searchJob).
        TermSection("grep jobs")
        Row(Modifier.fillMaxWidth().height(44.dp), verticalAlignment = Alignment.CenterVertically) {
            TermText("$ grep -j ", color = pal.dim)
            TermField(
                viewModel.searchQuery, { viewModel.searchQuery = it },
                Modifier.weight(1f),
                placeholder = "job number or name",
                label = "Job to search for",
                imeAction = ImeAction.Search,
                onDone = runSearch,
                fieldModifier = Modifier.focusRequester(grepFocus)
            )
            TermButton("find", runSearch, enabled = viewModel.searchQuery.isNotBlank())
        }
        val results = viewModel.searchResults
        if (results.isNotEmpty()) {
            val most = results.maxOf { it.hours }
            TermText("${results.size} ${if (results.size == 1) "week" else "weeks"} · ${formatHours(viewModel.searchTotalHours)} h total", color = pal.dim)
            results.forEach { r ->
                Column(Modifier.fillMaxWidth().padding(vertical = 2.dp)) {
                    Row(Modifier.fillMaxWidth().height(TERM_LINE), verticalAlignment = Alignment.CenterVertically) {
                        TermText(runCatching { DateUtils.formatWeekLabel(r.date) }.getOrDefault(r.date), color = pal.fg, modifier = Modifier.width(150.dp))
                        TermBar(termShare(r.hours, most), 12, Modifier.weight(1f).height(TERM_LINE))
                        TermText("${formatHours(r.hours)} h".padStart(8), color = pal.bright)
                    }
                    val days = termDayBreakdown(r.dailyBreakdown)
                    if (days.isNotEmpty()) TermText("  $days", color = pal.dim)
                }
            }
        } else if (searched != null && searched == viewModel.searchQuery.trim()) {
            TermText("grep: no weeks found", color = pal.dim)
        }
        Spacer(Modifier.height(16.dp))
    }

    if (rangeOpen) TerminalRangePopup(onCancel = onRangeClose, onOk = { s, e -> onRangeClose(); viewModel.loadStats(StatsPeriod.Custom(s, e)) })
}

/** `stats --range`: two date prompts as YYYY-MM-DD (the Retro range box's rules). */
@Composable
private fun TerminalRangePopup(onCancel: () -> Unit, onOk: (String, String) -> Unit) {
    var start by remember { mutableStateOf(LocalDate.now().minusDays(30).toString()) }
    var end by remember { mutableStateOf(LocalDate.now().toString()) }
    val ok = termRangeValid(start, end)
    TermPopup("range", onDismiss = onCancel, maxWidth = 520.dp) {
        val pal = LocalTermPalette.current
        Column {
            TermText("enter dates as YYYY-MM-DD", color = pal.dim)
            Row(Modifier.fillMaxWidth().height(44.dp), verticalAlignment = Alignment.CenterVertically) {
                TermText("from: ", color = pal.dim, modifier = Modifier.width(72.dp))
                TermField(start, { start = it.take(10) }, Modifier.weight(1f), label = "Start date", imeAction = ImeAction.Next)
            }
            Row(Modifier.fillMaxWidth().height(44.dp), verticalAlignment = Alignment.CenterVertically) {
                TermText("to: ", color = pal.dim, modifier = Modifier.width(72.dp))
                TermField(end, { end = it.take(10) }, Modifier.weight(1f), label = "End date", onDone = { if (ok) onOk(start.trim(), end.trim()) })
            }
            if (!ok) TermText("error: check the dates", color = pal.warn)
            Spacer(Modifier.height(8.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                TermButton("cancel", onCancel)
                Box { TermButton("ok", { onOk(start.trim(), end.trim()) }, enabled = ok, inverse = true) }
            }
        }
    }
}
