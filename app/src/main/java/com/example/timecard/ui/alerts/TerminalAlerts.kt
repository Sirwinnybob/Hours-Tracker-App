package com.example.timecard.ui.alerts

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.timecard.ui.profile.ConfettiBurst
import com.example.timecard.ui.timesheet.terminal.LocalTermPalette
import com.example.timecard.ui.timesheet.terminal.TERM_LINE
import com.example.timecard.ui.timesheet.terminal.TERM_SP
import com.example.timecard.ui.timesheet.terminal.TermButton
import com.example.timecard.ui.timesheet.terminal.TermField
import com.example.timecard.ui.timesheet.terminal.TermPopupBody
import com.example.timecard.ui.timesheet.terminal.TermSection
import com.example.timecard.ui.timesheet.terminal.TermText
import com.example.timecard.ui.timesheet.terminal.termIsPeerNote
import com.example.timecard.ui.timesheet.terminal.termMailDate
import com.example.timecard.ui.timesheet.terminal.termMailHeader
import com.example.timecard.ui.timesheet.terminal.termMailSubject
import com.example.timecard.ui.timesheet.terminal.termStyle

/**
 * Past alerts as `mail` (2026-12-15 mockup): the mailbox line, an inverse header row, one line per
 * alert (from, date, first line, ack / pending), and the tapped one shown in full below with your
 * reply. Read-only, like PastAlertsModal.
 */
@Composable
internal fun TerminalMail(viewModel: AlertsViewModel, user: String, modifier: Modifier = Modifier) {
    val pal = LocalTermPalette.current
    LaunchedEffect(Unit) { viewModel.loadPastAlerts() }
    val alerts = viewModel.allAlerts
    var openId by remember { mutableStateOf<String?>(null) }

    Column(modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 12.dp, vertical = 6.dp)) {
        TermText("$ mail", color = pal.dim)
        if (alerts.isEmpty()) {
            TermText("No alerts yet", color = pal.dim)
            return@Column
        }
        TermText(termMailHeader(user, alerts.size, alerts.count { !it.acknowledged }), color = pal.fg)
        Spacer(Modifier.height(6.dp))
        Row(Modifier.fillMaxWidth().height(32.dp).background(pal.fg).padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            TermText("ST", color = pal.onInverse, modifier = Modifier.width(36.dp))
            TermText("FROM", color = pal.onInverse, modifier = Modifier.width(110.dp))
            TermText("DATE", color = pal.onInverse, modifier = Modifier.width(80.dp))
            TermText("SUBJECT", color = pal.onInverse, modifier = Modifier.weight(1f))
            TermText("STATUS", color = pal.onInverse)
        }
        alerts.forEach { a ->
            val open = a.id == openId
            val ink = if (!a.acknowledged) pal.bright else pal.fg
            Row(
                Modifier.fillMaxWidth().height(40.dp)
                    .then(if (open) Modifier.background(pal.faint) else Modifier)
                    .clickable(role = Role.Button, onClickLabel = "Read alert") { openId = if (open) null else a.id }
                    .padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TermText((if (open) ">" else " ") + (if (!a.acknowledged) "N" else " "), color = ink, modifier = Modifier.width(36.dp))
                TermText((a.sentBy ?: "Admin").take(10), color = ink, modifier = Modifier.width(110.dp))
                TermText(termMailDate(a.sentAt), color = pal.dim, modifier = Modifier.width(80.dp))
                TermText(termMailSubject(a.message), color = ink, modifier = Modifier.weight(1f))
                TermText(if (a.acknowledged) "ack" else "pending", color = pal.dim)
            }
        }
        alerts.indexOfFirst { it.id == openId }.takeIf { it >= 0 }?.let { i ->
            val a = alerts[i]
            TermSection("message ${i + 1}")
            TermText("From: ${a.sentBy ?: "Admin"}", color = pal.dim)
            TermText("Date: ${termMailDate(a.sentAt, full = true)}", color = pal.dim)
            TermText("Status: ${if (a.acknowledged) "acknowledged" else "pending"}", color = pal.dim)
            Spacer(Modifier.height(8.dp))
            Text(formatAlertMessage(a.message, pal.bright), style = termStyle(pal.fg, TERM_SP, pal.glow))
            if (!a.response.isNullOrBlank()) {
                Spacer(Modifier.height(8.dp))
                TermText("Your reply: \"${a.response}\"", color = pal.bright, maxLines = 4)
            }
        }
        Spacer(Modifier.height(8.dp))
        TermText("tap a line to read it · pending ones pop up again on the hours screen", color = pal.dim, maxLines = 2)
        Spacer(Modifier.height(16.dp))
    }
}

/**
 * An alert as a popup over the hours screen (2026-12-15 mockup): "i of n", note or alert heading,
 * the message, who and when, an optional reply when the sender can get one, and [ acknowledge ].
 * It can't be closed any other way, like AlertModal. A note from a coworker rains ASCII confetti.
 */
@Composable
internal fun TerminalAlertPopup(viewModel: AlertsViewModel) {
    val alert = viewModel.currentAlert ?: return
    val peer = termIsPeerNote(alert.sentBy)
    var confetti by remember { mutableStateOf(false) }
    LaunchedEffect(alert.id) { confetti = peer }

    Dialog(
        onDismissRequest = {},
        properties = DialogProperties(usePlatformDefaultWidth = false, dismissOnBackPress = false, dismissOnClickOutside = false)
    ) {
        Box(Modifier.fillMaxSize()) {
            TermPopupBody("alert", onDismiss = null, maxWidth = 640.dp) {
                val pal = LocalTermPalette.current
                Column(Modifier.heightIn(max = 620.dp).verticalScroll(rememberScrollState())) {
                    if (viewModel.alertQueue.size > 1) TermText("${viewModel.alertQueueIndex + 1} of ${viewModel.alertQueue.size}", color = pal.dim)
                    TermText(if (peer) "Note from ${alert.sentBy}" else "Alert", color = pal.bright)
                    Spacer(Modifier.height(8.dp))
                    Text(formatAlertMessage(alert.message, pal.bright), style = termStyle(pal.fg, TERM_SP, pal.glow))
                    Spacer(Modifier.height(8.dp))
                    TermText("From ${alert.sentBy ?: "Admin"} · ${termMailDate(alert.sentAt)}", color = pal.dim)
                    Spacer(Modifier.height(10.dp))
                    if (alert.senderFolder != null) {
                        TermText("reply (optional):", color = pal.dim)
                        Box(Modifier.fillMaxWidth().border(1.2.dp, pal.dim).padding(horizontal = 10.dp, vertical = 6.dp)) {
                            TermField(
                                viewModel.alertResponse, { viewModel.alertResponse = it },
                                Modifier.fillMaxWidth().heightIn(min = TERM_LINE),
                                label = "Optional response",
                                imeAction = ImeAction.Default,
                                singleLine = false
                            )
                        }
                    } else if (peer) {
                        TermText(
                            "Replies are restricted to one response. To continue the conversation, purchase a new note in the shop!",
                            color = pal.dim, maxLines = 4
                        )
                    }
                    viewModel.acknowledgeError?.let { TermText("error: $it", color = pal.warn, maxLines = 3) }
                    Spacer(Modifier.height(10.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                        TermButton(
                            if (viewModel.isAcknowledging) "sending ..." else "acknowledge",
                            { viewModel.acknowledgeCurrentAlert() },
                            enabled = !viewModel.isAcknowledging,
                            inverse = true
                        )
                    }
                }
            }
            ConfettiBurst(trigger = confetti, onDone = { confetti = false })
        }
    }
}
