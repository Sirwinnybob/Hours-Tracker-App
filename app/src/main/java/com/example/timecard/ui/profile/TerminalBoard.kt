package com.example.timecard.ui.profile

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.example.timecard.ui.timesheet.standard.formatHours
import com.example.timecard.ui.timesheet.terminal.LocalTermPalette
import com.example.timecard.ui.timesheet.terminal.TERM_LINE
import com.example.timecard.ui.timesheet.terminal.TermBar
import com.example.timecard.ui.timesheet.terminal.TermBoardSort
import com.example.timecard.ui.timesheet.terminal.TermRule
import com.example.timecard.ui.timesheet.terminal.TermText
import com.example.timecard.ui.timesheet.terminal.termShare
import java.util.Locale

/** Value of [e] for the board's [sort] column. */
internal fun termBoardValue(e: LeaderboardEntry, sort: TermBoardSort): Double = when (sort) {
    TermBoardSort.Week -> e.weekHours
    TermBoardSort.Month -> e.monthHours
    TermBoardSort.Streak -> e.currentStreak.toDouble()
    TermBoardSort.Coins -> e.allTimeCoins.toDouble()
}

/** Ranked by [sort], highest first; ties keep the name order. */
internal fun termBoardRanking(entries: List<LeaderboardEntry>, sort: TermBoardSort): List<LeaderboardEntry> =
    entries.sortedWith(compareByDescending<LeaderboardEntry> { termBoardValue(it, sort) }.thenBy { (it.displayName ?: it.name).lowercase(Locale.US) })

/**
 * The leaderboard as `htop` (2026-12-15 mockup): a meter per person for the sorted column at the
 * top, then a process-style table (RANK USER WEEK MONTH STREAK KK), the sorted column highlighted.
 * Tapping a header sorts; tapping a person opens their profile. [showFeed] swaps the table for the
 * activity feed as a `journalctl` log.
 */
@Composable
internal fun TerminalBoard(
    viewModel: LeaderboardViewModel,
    myId: String,
    badgeImages: Map<String, ByteArray>,
    sort: TermBoardSort,
    onSort: (TermBoardSort) -> Unit,
    showFeed: Boolean,
    onLoadFeed: () -> Unit,
    modifier: Modifier = Modifier
) {
    val pal = LocalTermPalette.current
    var selected by remember { mutableStateOf<LeaderboardEntry?>(null) }
    var feedLoaded by remember { mutableStateOf(false) }
    LaunchedEffect(showFeed) { if (showFeed && !feedLoaded) { feedLoaded = true; onLoadFeed() } }
    selected?.let { UserProfileSheet(entry = it, badgeImages = badgeImages, onDismiss = { selected = null }) }

    val ranked = termBoardRanking(viewModel.entries, sort)
    val top = ranked.firstOrNull()?.let { termBoardValue(it, sort) } ?: 0.0

    Column(modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 12.dp, vertical = 6.dp)) {
        if (showFeed) {
            TermText("$ journalctl -u kkc-board --since \"1 week ago\"", color = pal.dim)
            when {
                viewModel.isFeedLoading -> TermText("loading ...", color = pal.dim)
                viewModel.feedEvents.isEmpty() -> TermText("-- no entries --", color = pal.dim)
            }
            viewModel.feedEvents.forEach { ev ->
                Row(Modifier.fillMaxWidth().height(TERM_LINE + 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    TermText(ev.timestamp.take(16).replace('T', ' ').drop(5), color = pal.dim, modifier = Modifier.width(130.dp))
                    TermText(ev.displayName.ifBlank { ev.employeeName }.lowercase(Locale.US), color = pal.bright, modifier = Modifier.width(140.dp))
                    TermText(activityEventDescription(ev), color = pal.fg, modifier = Modifier.weight(1f))
                }
            }
            return@Column
        }

        TermText("$ htop --sort-key=${sort.label}", color = pal.dim)
        if (viewModel.isLoading && ranked.isEmpty()) TermText("loading ...", color = pal.dim)
        // Meters: top people for the sorted column.
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            val twoCols = maxWidth >= 720.dp
            val meters = ranked.take(if (twoCols) 8 else 5)
            val rows = if (twoCols) meters.chunked(2) else meters.map { listOf(it) }
            Column(Modifier.padding(vertical = 6.dp)) {
                rows.forEach { pair ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                        pair.forEach { e ->
                            val v = termBoardValue(e, sort)
                            Row(Modifier.weight(1f).height(TERM_LINE), verticalAlignment = Alignment.CenterVertically) {
                                TermText((e.displayName ?: e.name).lowercase(Locale.US).take(8).padEnd(9), color = if (e.id == myId) pal.bright else pal.fg)
                                TermText("[", color = pal.dim)
                                TermBar(termShare(v, top), 14, Modifier.weight(1f).height(TERM_LINE), color = if (e.id == myId) pal.total else pal.fg)
                                TermText(boardCell(v, sort).padStart(6) + "]", color = pal.dim)
                            }
                        }
                        if (pair.size == 1 && twoCols) Spacer(Modifier.weight(1f))
                    }
                }
            }
        }
        TermText("people: ${ranked.size}   you: #${ranked.indexOfFirst { it.id == myId }.let { if (it < 0) "-" else (it + 1).toString() }}", color = pal.dim)
        Spacer(Modifier.height(6.dp))
        // Table header (inverse, like htop). Tap a column to sort by it.
        Row(Modifier.fillMaxWidth().height(36.dp).background(pal.fg), verticalAlignment = Alignment.CenterVertically) {
            HeaderCell("RANK", Modifier.width(64.dp), false) {}
            HeaderCell("USER", Modifier.weight(1f), false) {}
            TermBoardSort.entries.forEach { s ->
                HeaderCell(s.label.uppercase(Locale.US).let { if (s == TermBoardSort.Coins) "KK" else it }, Modifier.width(92.dp).fillMaxHeight(), s == sort) { onSort(s) }
            }
        }
        ranked.forEachIndexed { i, e ->
            val me = e.id == myId
            Row(
                Modifier.fillMaxWidth().height(40.dp)
                    .then(if (me) Modifier.background(pal.faint) else Modifier)
                    .clickable(role = Role.Button, onClickLabel = "Open profile") { selected = e },
                verticalAlignment = Alignment.CenterVertically
            ) {
                TermText((i + 1).toString().padStart(3), color = pal.dim, modifier = Modifier.width(64.dp))
                TermText((e.displayName ?: e.name).lowercase(Locale.US), color = if (me) pal.bright else pal.fg, modifier = Modifier.weight(1f))
                TermBoardSort.entries.forEach { s ->
                    TermText(
                        boardCell(termBoardValue(e, s), s).padStart(7),
                        color = if (s == sort) pal.bright else pal.dim,
                        modifier = Modifier.width(92.dp)
                    )
                }
            }
            TermRule(Modifier.fillMaxWidth().height(2.dp))
        }
        Spacer(Modifier.height(16.dp))
    }
}

private fun boardCell(v: Double, sort: TermBoardSort): String = when (sort) {
    TermBoardSort.Week, TermBoardSort.Month -> formatHours(v)
    else -> v.toInt().toString()
}

@Composable
private fun HeaderCell(label: String, modifier: Modifier, selected: Boolean, onClick: () -> Unit) {
    val pal = LocalTermPalette.current
    Row(
        modifier.fillMaxHeight()
            .then(if (selected) Modifier.background(pal.total) else Modifier)
            .clickable(role = Role.Button, onClickLabel = "Sort by $label", onClick = onClick)
            .padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        TermText(label, color = pal.onInverse)
    }
}
