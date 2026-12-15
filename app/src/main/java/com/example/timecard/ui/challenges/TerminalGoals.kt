package com.example.timecard.ui.challenges

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.timecard.ui.timesheet.terminal.LocalTermPalette
import com.example.timecard.ui.timesheet.terminal.TERM_LINE
import com.example.timecard.ui.timesheet.terminal.TermBar
import com.example.timecard.ui.timesheet.terminal.TermRule
import com.example.timecard.ui.timesheet.terminal.TermText
import com.example.timecard.ui.timesheet.terminal.termGoalPercent
import com.example.timecard.ui.timesheet.terminal.termGoalsHeadline

/**
 * Weekly challenges as a checklist (2026-12-15 mockup): `goals --week N`, "X of Y done", then each
 * goal as `[x]` / `[ ]`, its reward, description and a block bar with the percent or DONE.
 * Loads once when shown, like ChallengesModal.
 */
@Composable
internal fun TerminalGoals(
    viewModel: ChallengesViewModel,
    weekNumber: String,
    onLoad: () -> Unit,
    modifier: Modifier = Modifier
) {
    val pal = LocalTermPalette.current
    LaunchedEffect(Unit) { onLoad() }
    val goals = viewModel.challengeProgress
    Column(modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 12.dp, vertical = 6.dp)) {
        TermText("$ goals" + if (weekNumber.isNotBlank()) " --week $weekNumber" else "", color = pal.dim)
        when {
            viewModel.isLoading && goals.isEmpty() -> TermText("loading ...", color = pal.dim)
            goals.isEmpty() -> TermText("no challenges this week", color = pal.dim)
            else -> {
                val done = goals.count { it.isComplete }
                Row(Modifier.fillMaxWidth().height(TERM_LINE), verticalAlignment = Alignment.CenterVertically) {
                    TermText(termGoalsHeadline(done, goals.size), color = pal.bright)
                    TermText("   up to ${goals.sumOf { it.challenge.reward }} KK this week", color = pal.dim)
                }
                Spacer(Modifier.height(8.dp))
                goals.forEach { g ->
                    val ok = g.isComplete
                    Column(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                        Row(Modifier.fillMaxWidth().height(TERM_LINE), verticalAlignment = Alignment.CenterVertically) {
                            TermText(if (ok) "[x]" else "[ ]", color = if (ok) pal.bright else pal.fg, modifier = Modifier.width(44.dp))
                            TermText(g.challenge.title, color = if (ok) pal.bright else pal.fg, modifier = Modifier.weight(1f))
                            TermText("+${g.challenge.reward} KK", color = if (ok) pal.total else pal.dim)
                        }
                        TermText(g.challenge.description, color = pal.dim, maxLines = 2, modifier = Modifier.padding(start = 44.dp))
                        Row(Modifier.fillMaxWidth().padding(start = 44.dp).height(TERM_LINE), verticalAlignment = Alignment.CenterVertically) {
                            TermText("[", color = pal.dim)
                            TermBar(g.progress.toFloat(), 24, Modifier.weight(1f).height(TERM_LINE), color = if (ok) pal.bright else pal.fg)
                            TermText("] ", color = pal.dim)
                            if (ok) Box(Modifier.background(pal.fg).padding(horizontal = 4.dp)) { TermText("DONE", color = pal.onInverse) }
                            else TermText(termGoalPercent(g.progress), color = pal.fg)
                        }
                        TermRule(Modifier.fillMaxWidth().height(10.dp))
                    }
                }
                TermText("Complete challenges to earn bonus KK Coins!", color = pal.dim, maxLines = 2)
            }
        }
        Spacer(Modifier.height(16.dp))
    }
}
