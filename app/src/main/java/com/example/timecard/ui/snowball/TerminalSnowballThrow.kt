package com.example.timecard.ui.snowball

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.BasicTextField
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
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.timecard.ui.shop.EmployeeRecipient
import com.example.timecard.ui.timesheet.terminal.LocalTermPalette
import com.example.timecard.ui.timesheet.terminal.LocalTerminalClock
import com.example.timecard.ui.timesheet.terminal.TERM_LINE
import com.example.timecard.ui.timesheet.terminal.TERM_SP
import com.example.timecard.ui.timesheet.terminal.TermBar
import com.example.timecard.ui.timesheet.terminal.TermBox
import com.example.timecard.ui.timesheet.terminal.TermButton
import com.example.timecard.ui.timesheet.terminal.TermCursor
import com.example.timecard.ui.timesheet.terminal.TermRule
import com.example.timecard.ui.timesheet.terminal.TermText
import com.example.timecard.ui.timesheet.terminal.TerminalMotion
import com.example.timecard.ui.timesheet.terminal.currentTermPalette
import com.example.timecard.ui.timesheet.terminal.rememberTerminalClock
import com.example.timecard.ui.timesheet.terminal.termMatches
import com.example.timecard.ui.timesheet.terminal.termStyle
import com.example.timecard.ui.timesheet.terminal.terminalCrt
import com.example.timecard.ui.timesheet.terminal.terminalTouch
import java.util.Locale

/**
 * Terminal theme's throw picker (2026-12-15 mockup): `throw snowball --to <name>` with a blinking
 * prompt, the matching coworkers as a list, `[ cancel ]` and `[ throw · N KK ]`. After the throw a
 * short `launching ...` bar fills, then [onLaunched] plays the usual cannon send.
 */
@Composable
internal fun TerminalThrowPanel(
    coworkers: List<EmployeeRecipient>,
    cost: Int,
    available: Boolean,
    canAfford: Boolean,
    motionOn: Boolean,
    onDismiss: () -> Unit,
    onThrow: (EmployeeRecipient) -> Unit,
    onLaunched: (String) -> Unit
) {
    val pal = currentTermPalette()
    val motion = remember { TerminalMotion() }
    val clock = rememberTerminalClock(motion, kkcAnimDisabled = !motionOn)
    var query by remember { mutableStateOf("") }
    var picked by remember { mutableStateOf<EmployeeRecipient?>(null) }
    var launching by remember { mutableStateOf<String?>(null) }
    val bar = remember { Animatable(0f) }
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { runCatching { focus.requestFocus() } }
    LaunchedEffect(launching) {
        val name = launching ?: return@LaunchedEffect
        if (motionOn) bar.animateTo(1f, tween(700, easing = LinearEasing))
        onLaunched(name)
    }
    val shown = termMatches(coworkers, query) { it.displayName ?: it.folderName }
    val target = picked ?: shown.singleOrNull()

    CompositionLocalProvider(LocalTermPalette provides pal, LocalTerminalClock provides clock) {
        Box(
            Modifier.fillMaxSize()
                .background(pal.bg.copy(alpha = 0.7f))
                .clickable(remember { MutableInteractionSource() }, null) { if (launching == null) onDismiss() }
                .safeDrawingPadding()
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            TermBox(
                Modifier.widthIn(max = 560.dp).fillMaxWidth()
                    .clickable(remember { MutableInteractionSource() }, null) {}
                    .background(pal.bg)
                    .terminalTouch(motion)
                    .terminalCrt(pal, clock),
                title = "snowball", lineColor = pal.fg
            ) {
                Column {
                    Row(Modifier.fillMaxWidth().height(44.dp), verticalAlignment = Alignment.CenterVertically) {
                        ThemedSnowballIcon(Modifier.size(22.dp))
                        Spacer(Modifier.width(8.dp))
                        TermText("$ throw snowball --to ", color = pal.dim)
                        Box(Modifier.weight(1f)) {
                            BasicTextField(
                                value = query,
                                onValueChange = { query = it; picked = null },
                                singleLine = true,
                                enabled = launching == null,
                                textStyle = termStyle(pal.bright, TERM_SP, pal.glow),
                                cursorBrush = SolidColor(pal.bright),
                                modifier = Modifier.fillMaxWidth().focusRequester(focus).semantics { contentDescription = "Search coworkers" }
                            )
                            if (query.isEmpty()) Row { TermText("name", color = pal.faint); TermCursor() }
                        }
                    }
                    TermText(
                        when {
                            !available -> "error: snowballs are no longer in the shop"
                            !canAfford -> "error: you need $cost KK to throw one"
                            cost == 0 -> "free to send · lands the next time they open Hours Tracker or KKC"
                            else -> "lands the next time they open Hours Tracker or KKC"
                        },
                        color = if (!available || !canAfford) pal.warn else pal.dim, maxLines = 2
                    )
                    TermRule(Modifier.fillMaxWidth().height(12.dp))
                    TermText("${shown.size} ${if (shown.size == 1) "match" else "matches"}", color = pal.dim)
                    LazyColumn(Modifier.fillMaxWidth().heightIn(max = 300.dp)) {
                        items(shown, key = { it.folderName }) { c ->
                            val sel = target?.folderName == c.folderName
                            Row(
                                Modifier.fillMaxWidth().height(44.dp)
                                    .then(if (sel) Modifier.background(pal.fg) else Modifier)
                                    .clickable(enabled = launching == null) { picked = c }
                                    .padding(horizontal = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                TermText(if (sel) "> " else "  ", color = if (sel) pal.onInverse else pal.dim)
                                TermText((c.displayName ?: c.folderName).lowercase(Locale.US), color = if (sel) pal.onInverse else pal.fg)
                            }
                        }
                        if (shown.isEmpty()) item {
                            TermText(if (coworkers.isEmpty()) "no coworkers found" else "no one matches that", color = pal.dim, modifier = Modifier.padding(6.dp))
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    val going = launching
                    if (going != null) {
                        Row(Modifier.fillMaxWidth().height(TERM_LINE), verticalAlignment = Alignment.CenterVertically) {
                            TermText("launching ", color = pal.bright)
                            TermBar(bar.value, 16, Modifier.weight(1f).height(TERM_LINE), color = pal.total)
                        }
                    } else {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.End)) {
                            TermButton("cancel", onDismiss, color = pal.warn)
                            TermButton(if (cost == 0) "throw · free" else "throw · $cost KK", {
                                val t = target ?: return@TermButton
                                onThrow(t)
                                launching = t.displayName ?: t.folderName
                            }, enabled = target != null && available && canAfford, inverse = true)
                        }
                    }
                }
            }
        }
    }
}
