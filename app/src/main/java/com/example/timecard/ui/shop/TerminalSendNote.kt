package com.example.timecard.ui.shop

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.example.timecard.ui.timesheet.terminal.LocalTermPalette
import com.example.timecard.ui.timesheet.terminal.TERM_LINE
import com.example.timecard.ui.timesheet.terminal.TERM_NOTE_MAX
import com.example.timecard.ui.timesheet.terminal.TermButton
import com.example.timecard.ui.timesheet.terminal.TermField
import com.example.timecard.ui.timesheet.terminal.TermPopup
import com.example.timecard.ui.timesheet.terminal.TermText
import com.example.timecard.ui.timesheet.terminal.termMatches
import com.example.timecard.ui.timesheet.terminal.termNoteCounter
import com.example.timecard.ui.timesheet.terminal.termRecipientLabel

/**
 * The note writer as `write <name>` (2026-12-15 mockup): pick one coworker (type to narrow), write up
 * to 140 characters, see the cost, then [ send ]. Same rules and callbacks as SendNoteDialog.
 */
@Composable
internal fun TerminalSendNote(
    recipients: List<EmployeeRecipient>,
    cost: Int,
    isAnonymousMode: Boolean,
    onDismiss: () -> Unit,
    onSend: (String, String) -> Unit
) {
    var query by remember { mutableStateOf("") }
    var picked by remember { mutableStateOf<EmployeeRecipient?>(null) }
    var message by remember { mutableStateOf("") }
    val shown = termMatches(recipients, query) { termRecipientLabel(it.displayName, it.folderName) }
    val canSend = picked != null && message.isNotBlank()

    TermPopup("write", onDismiss = onDismiss, maxWidth = 640.dp) {
        val pal = LocalTermPalette.current
        Column {
            TermText("$ write " + (picked?.folderName ?: ""), color = pal.dim)
            TermText(
                if (isAnonymousMode) "Send an anonymous message to a coworker. They won't know who sent it, but they can reply."
                else "Pick a coworker and write them a message. It shows up as an alert when they log in.",
                color = pal.dim, maxLines = 3
            )
            Spacer(Modifier.height(8.dp))
            Row(Modifier.fillMaxWidth().height(44.dp), verticalAlignment = Alignment.CenterVertically) {
                TermText("to: ", color = pal.dim)
                TermField(query, { query = it; picked = null }, Modifier.weight(1f), placeholder = "type to narrow", label = "Search coworkers", imeAction = ImeAction.Next)
            }
            LazyColumn(Modifier.fillMaxWidth().heightIn(max = 220.dp)) {
                items(shown, key = { it.folderName }) { r ->
                    val sel = picked?.folderName == r.folderName
                    Row(
                        Modifier.fillMaxWidth().height(42.dp)
                            .then(if (sel) Modifier.background(pal.fg) else Modifier)
                            .clickable { picked = r }
                            .padding(horizontal = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TermText((if (sel) "> " else "  ") + termRecipientLabel(r.displayName, r.folderName), color = if (sel) pal.onInverse else pal.fg)
                    }
                }
            }
            if (shown.isEmpty()) TermText("no one matches", color = pal.dim)
            Spacer(Modifier.height(8.dp))
            TermText("message:", color = pal.dim)
            Box(Modifier.fillMaxWidth().border(1.2.dp, pal.dim).padding(horizontal = 10.dp, vertical = 6.dp)) {
                TermField(
                    message, { message = it.take(TERM_NOTE_MAX) },
                    Modifier.fillMaxWidth().heightIn(min = TERM_LINE * 2),
                    label = "Message", imeAction = ImeAction.Default, singleLine = false
                )
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) { TermText(termNoteCounter(message.length), color = pal.dim) }
            TermText("cost: $cost KK", color = pal.fg)
            Spacer(Modifier.height(10.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                TermButton("cancel", onDismiss, color = pal.dim)
                TermButton(
                    if (isAnonymousMode) "send anonymously · $cost KK" else "send · $cost KK",
                    { picked?.let { onSend(it.folderName, message) } },
                    enabled = canSend, inverse = true
                )
            }
        }
    }
}
