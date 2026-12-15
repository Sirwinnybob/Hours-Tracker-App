package com.example.timecard.ui.timesheet.terminal

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import com.example.timecard.domain.ActiveJob
import com.example.timecard.domain.ActiveJobs
import com.example.timecard.domain.JobValidator
import com.example.timecard.ui.timesheet.JobYearShortcutButtons
import com.example.timecard.ui.timesheet.standard.JobPick
import com.example.timecard.ui.timesheet.standard.resolveJobPick
import java.util.Locale

/**
 * `grep jobs` under a job cell: same rules as the other lookups (number first, then names; anything
 * typed can be used "not on the floor"; delivery set first or toggled on the current job), drawn as
 * a boxed terminal window with a prompt and a list of matches.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun TerminalJobLookup(
    currentJob: String,
    activeJobs: List<ActiveJob>,
    jobsOnCard: Map<String, Int>,
    @Suppress("UNUSED_PARAMETER") anchorHeightPx: Int,
    onPick: (JobPick) -> Unit,
    onDismiss: () -> Unit
) {
    val pal = LocalTermPalette.current
    val motion = LocalTerminalMotion.current
    val clock = LocalTerminalClock.current
    val currentIsDelivery = JobValidator.isDeliveryJob(currentJob)
    val bare = if (currentIsDelivery) currentJob.trim().dropLast(1) else currentJob.trim()
    var query by remember { mutableStateOf(bare) }
    var delivery by remember { mutableStateOf(currentIsDelivery) }
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { runCatching { focus.requestFocus() } }

    val trimmed = query.trim()
    val matches = ActiveJobs.search(trimmed, activeJobs)
    val showTyped = trimmed.isNotEmpty() && !ActiveJobs.isExactNumber(trimmed, activeJobs)
    val choose: (String) -> Unit = { onPick(resolveJobPick(it, delivery, jobsOnCard)) }
    val numbered = JobValidator.isJobNumber(bare)

    Popup(popupPositionProvider = com.example.timecard.ui.common.rememberImeAwarePopupPosition(), onDismissRequest = onDismiss, properties = PopupProperties(focusable = true)) {
        // A Popup is its own window: hand the palette, clock and touch tracker on.
        CompositionLocalProvider(LocalTermPalette provides pal, LocalTerminalMotion provides motion, LocalTerminalClock provides clock) {
            TermBox(
                Modifier.width(500.dp).padding(top = 4.dp).background(pal.bg).then(if (motion != null) Modifier.terminalTouch(motion) else Modifier),
                title = "grep jobs", lineColor = pal.fg
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(Modifier.fillMaxWidth().height(48.dp), verticalAlignment = Alignment.CenterVertically) {
                        TermText("job> ", color = pal.dim)
                        Box(Modifier.weight(1f)) {
                            BasicTextField(
                                value = query,
                                onValueChange = { query = it },
                                singleLine = true,
                                textStyle = termStyle(pal.bright, TERM_SP, pal.glow),
                                cursorBrush = SolidColor(pal.bright),
                                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters, imeAction = ImeAction.Done),
                                keyboardActions = KeyboardActions(onDone = {
                                    when {
                                        ActiveJobs.isExactNumber(trimmed, activeJobs) -> choose(trimmed)
                                        matches.size == 1 -> choose(matches.first().number)
                                        trimmed.isNotEmpty() -> choose(trimmed)
                                        else -> onDismiss()
                                    }
                                }),
                                modifier = Modifier.fillMaxWidth().focusRequester(focus).semantics { contentDescription = "Job number or name" }
                            )
                        }
                        JobYearShortcutButtons(query, { query = it }) { suffix, enabled, applySuffix ->
                            TermButton(suffix, applySuffix, enabled = enabled)
                        }
                        TermButton("x", onDismiss, color = pal.warn)
                    }
                    TermRule(Modifier.fillMaxWidth().height(8.dp))
                    if (matches.isEmpty() && trimmed.isNotEmpty()) TermText("0 matches", color = pal.dim)
                    matches.forEachIndexed { i, job ->
                        val onCard = resolveJobPick(job.number, delivery, jobsOnCard) is JobPick.ExistingRow
                        Row(
                            Modifier.fillMaxWidth().height(44.dp)
                                .then(if (i == 0 && trimmed.isNotEmpty()) Modifier.background(pal.faint) else Modifier)
                                .clickable(role = Role.Button) { choose(job.number) }
                                .padding(horizontal = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            TermText(job.number.lowercase(Locale.US).padEnd(10), color = pal.bright)
                            TermText(job.name.lowercase(Locale.US), color = pal.fg, modifier = Modifier.weight(1f))
                            if (onCard) TermText(" on card", color = pal.dim)
                        }
                    }
                    if (showTyped) {
                        TermButton("use ${trimmed.lowercase(Locale.US)} (not on floor)", { choose(trimmed) }, color = pal.warn)
                    }
                    Spacer(Modifier.height(4.dp))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        TermButton("shop", { choose("SHOP") }, inverse = currentJob.equals("SHOP", true))
                        TermButton("delivery", {
                            if (trimmed == bare && numbered) onPick(resolveJobPick(bare, !delivery, jobsOnCard)) else delivery = !delivery
                        }, inverse = delivery)
                        TermButton("pto", { choose("PTO") }, inverse = currentJob.equals("PTO", true))
                        TermButton("sick", { choose("SICK") }, inverse = currentJob.equals("SICK", true))
                        TermButton("holiday", { choose("HOLIDAY") }, inverse = currentJob.equals("HOLIDAY", true))
                        if (currentJob.isNotBlank()) TermButton("clear", { onPick(JobPick.Entry("")) }, color = pal.warn)
                    }
                }
            }
        }
    }
}
