package com.example.timecard.ui.timesheet.terminal

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.timecard.ui.theme.rememberRetroMotion
import kotlin.math.hypot

// Shared pieces for the Terminal windows and popups added in the second build: a boxed popup
// window over a dim screen, a `-- section --` line, a one-line input and a pixel medal.

/**
 * A terminal popup: dims the screen, draws a [TermBox] with the CRT glass in the middle. Tapping the
 * dim area calls [onDismiss]; null makes the popup stay until a button inside closes it.
 */
@Composable
fun TermPopup(
    title: String,
    onDismiss: (() -> Unit)?,
    maxWidth: Dp = 600.dp,
    content: @Composable () -> Unit
) {
    Dialog(
        onDismissRequest = { onDismiss?.invoke() },
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnBackPress = onDismiss != null,
            dismissOnClickOutside = false
        )
    ) {
        TermPopupBody(title, onDismiss, maxWidth, content)
    }
}

/** The popup's body without the dialog window, for overlays that already cover the screen. */
@Composable
fun TermPopupBody(
    title: String,
    onDismiss: (() -> Unit)?,
    maxWidth: Dp = 600.dp,
    content: @Composable () -> Unit
) {
    val pal = currentTermPalette()
    val motion = remember { TerminalMotion() }
    val clock = rememberTerminalClock(motion, kkcAnimDisabled = !rememberRetroMotion())
    CompositionLocalProvider(LocalTermPalette provides pal, LocalTerminalClock provides clock) {
        Box(
            Modifier.fillMaxSize()
                .background(pal.bg.copy(alpha = 0.7f))
                .clickable(remember { MutableInteractionSource() }, null) { onDismiss?.invoke() }
                .safeDrawingPadding()
                .padding(16.dp),
            contentAlignment = Alignment.Center
        ) {
            TermBox(
                Modifier.widthIn(max = maxWidth).fillMaxWidth()
                    .clickable(remember { MutableInteractionSource() }, null) {}
                    .background(pal.bg)
                    .terminalTouch(motion)
                    .terminalCrt(pal, clock),
                title = title, lineColor = pal.fg
            ) { content() }
        }
    }
}

/** `-- title --` with a rule after it, like the section lines in the mockups. */
@Composable
fun TermSection(title: String, modifier: Modifier = Modifier) {
    val pal = LocalTermPalette.current
    Row(modifier.fillMaxWidth().padding(top = 10.dp).height(TERM_LINE), verticalAlignment = Alignment.CenterVertically) {
        TermText("-- $title ", color = pal.bright)
        TermRule(Modifier.weight(1f).height(TERM_LINE))
    }
}

/** `key           value` line. */
@Composable
fun TermKv(key: String, value: String, valueColor: Color = LocalTermPalette.current.fg, keyWidth: Dp = 160.dp) {
    val pal = LocalTermPalette.current
    Row(Modifier.fillMaxWidth().height(TERM_LINE), verticalAlignment = Alignment.CenterVertically) {
        TermText(key, color = pal.dim, modifier = Modifier.widthIn(min = keyWidth, max = keyWidth))
        TermText(value, color = valueColor, modifier = Modifier.weight(1f))
    }
}

/**
 * A one-line input in the phosphor style: typed text in bright, a blinking block when empty, the
 * [placeholder] in faint. [onDone] runs on the keyboard's action key.
 */
@Composable
fun TermField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String = "",
    label: String = placeholder,
    imeAction: ImeAction = ImeAction.Done,
    enabled: Boolean = true,
    singleLine: Boolean = true,
    onDone: () -> Unit = {},
    fieldModifier: Modifier = Modifier
) {
    val pal = LocalTermPalette.current
    Box(modifier, contentAlignment = Alignment.CenterStart) {
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = singleLine,
            enabled = enabled,
            textStyle = termStyle(pal.bright, TERM_SP, pal.glow),
            cursorBrush = SolidColor(pal.bright),
            keyboardOptions = KeyboardOptions(imeAction = imeAction),
            keyboardActions = KeyboardActions(onDone = { onDone() }, onSearch = { onDone() }, onSend = { onDone() }, onGo = { onDone() }),
            modifier = fieldModifier.fillMaxWidth().semantics { contentDescription = label }
        )
        if (value.isEmpty()) Row(verticalAlignment = Alignment.CenterVertically) {
            TermCursor()
            if (placeholder.isNotEmpty()) TermText(" $placeholder", color = pal.faint)
        }
    }
}

/** A round pixel medal, drawn when a badge has no uploaded picture. */
@Composable
fun TermPixelMedal(modifier: Modifier, color: Color = LocalTermPalette.current.fg) {
    val pal = LocalTermPalette.current
    Canvas(modifier) {
        val cells = 9
        val cw = size.width / cells
        val rows = 9
        val ch = size.height / rows
        for (i in 0 until cells) for (j in 0 until rows) {
            val d = hypot((i - 4).toFloat(), (j - 4).toFloat())
            if (d < 4.3f) {
                val a = if (d < 3f) 1f else 0.5f
                drawRect(color.copy(alpha = a), Offset(i * cw + 1f, j * ch + 1f), Size(cw - 2f, ch - 2f))
            }
        }
        if (pal.glow > 0f) drawCircle(color.copy(alpha = 0.12f * pal.glow), radius = size.minDimension * 0.55f)
    }
}

/**
 * A whole-screen terminal window with a title line and `[ close ]`, for when one of the terminal
 * windows (stats, goals, profile, mail) opens from somewhere other than the tab bar.
 */
@Composable
fun TermFullWindow(title: String, onDismiss: () -> Unit, content: @Composable () -> Unit) {
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        val pal = currentTermPalette()
        val motion = remember { TerminalMotion() }
        val clock = rememberTerminalClock(motion, kkcAnimDisabled = !rememberRetroMotion())
        CompositionLocalProvider(LocalTermPalette provides pal, LocalTerminalClock provides clock) {
            androidx.compose.foundation.layout.Column(
                Modifier.fillMaxSize().background(pal.bg).terminalTouch(motion).terminalCrt(pal, clock).safeDrawingPadding()
            ) {
                Row(Modifier.fillMaxWidth().height(44.dp).padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    TermText(title, color = pal.bright, modifier = Modifier.weight(1f))
                    TermButton("close", onDismiss)
                }
                TermRule(Modifier.fillMaxWidth().height(8.dp), color = pal.dim)
                Box(Modifier.fillMaxSize()) { content() }
            }
        }
    }
}
