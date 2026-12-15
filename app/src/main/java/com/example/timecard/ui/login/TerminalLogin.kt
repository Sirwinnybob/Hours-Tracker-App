package com.example.timecard.ui.login

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.example.timecard.ui.timesheet.terminal.LocalTermPalette
import com.example.timecard.ui.timesheet.terminal.TermButton
import com.example.timecard.ui.timesheet.terminal.TermField
import com.example.timecard.ui.timesheet.terminal.TermText
import com.example.timecard.ui.timesheet.terminal.currentTermPalette
import com.example.timecard.ui.timesheet.terminal.termLoginBanner
import com.example.timecard.ui.timesheet.terminal.termWelcome

// The Terminal theme's login (2026-12-15 animation mockup): a `login:` prompt on tty1 with the
// matching names listed under it. NameCard keeps its own expand / collapse animation around these.

/** The two banner lines where the other themes show "Digital Timesheet". */
@Composable
internal fun TerminalLoginBanner(version: String?, modifier: Modifier = Modifier) {
    val pal = currentTermPalette()
    CompositionLocalProvider(LocalTermPalette provides pal) {
        Column(modifier.padding(horizontal = 24.dp)) {
            TermText(termLoginBanner(version), color = pal.bright, maxLines = 2)
            TermText("kkc login on tty1", color = pal.dim)
        }
    }
}

/**
 * `login: ` with what's typed and a cursor, the hint, then up to five matching names. Tapping a name
 * fills it in; the row that matches what's typed is shown inverse.
 */
@Composable
internal fun TerminalLoginField(
    value: String,
    onValueChange: (String) -> Unit,
    suggestions: List<String>,
    onPick: (String) -> Unit,
    onSubmit: () -> Unit,
    focusRequester: FocusRequester,
    message: String?,
    modifier: Modifier = Modifier
) {
    val pal = currentTermPalette()
    CompositionLocalProvider(LocalTermPalette provides pal) {
        Column(modifier.fillMaxWidth()) {
            Row(Modifier.fillMaxWidth().height(44.dp), verticalAlignment = Alignment.CenterVertically) {
                TermText("login: ", color = pal.fg)
                TermField(
                    value, onValueChange, Modifier.weight(1f),
                    label = "Name or PIN", imeAction = ImeAction.Go, onDone = onSubmit,
                    fieldModifier = Modifier.focusRequester(focusRequester)
                )
            }
            TermText(message ?: "type your name or PIN", color = if (message != null) pal.warn else pal.dim, maxLines = 2)
            val shown = suggestions.take(5)
            shown.forEach { name ->
                val sel = name.equals(value.trim(), ignoreCase = true)
                Row(
                    Modifier.fillMaxWidth().height(42.dp)
                        .then(if (sel) Modifier.background(pal.fg) else Modifier)
                        .clickable(role = Role.Button, onClickLabel = "Use $name") { onPick(name) }
                        .padding(horizontal = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) { TermText((if (sel) "> " else "  ") + name, color = if (sel) pal.onInverse else pal.fg) }
            }
        }
    }
}

/** `[ enter ]` in place of the ENTER button. */
@Composable
internal fun TerminalLoginEnter(onSubmit: () -> Unit, modifier: Modifier = Modifier) {
    val pal = currentTermPalette()
    CompositionLocalProvider(LocalTermPalette provides pal) {
        Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            TermButton("enter", onSubmit, inverse = true)
        }
    }
}

/** "Welcome back, Sam." while the card folds into the status line. */
@Composable
internal fun TerminalWelcome(name: String, modifier: Modifier = Modifier) {
    val pal = currentTermPalette()
    CompositionLocalProvider(LocalTermPalette provides pal) {
        TermText(termWelcome(name), color = pal.fg, modifier = modifier)
    }
}
