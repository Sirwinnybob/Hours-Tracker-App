package com.example.timecard.ui.timesheet.terminal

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
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.timecard.ui.snowball.ThemedSnowballIcon
import com.example.timecard.ui.theme.rememberRetroMotion
import kotlinx.coroutines.delay
import java.time.LocalDateTime

/** Height of the tmux status line and the F-key bar (finger-sized, two text lines tall). */
val TERM_BAR_H = 44.dp

/**
 * How much of the opening command is typed (characters). Long.MAX when the screen has settled.
 * TermPromptLine reads it so the first `hours --week 50` types itself on open.
 */
val LocalTermTyped = staticCompositionLocalOf<State<Int>> { mutableStateOf(Int.MAX_VALUE) }

/**
 * The Terminal theme's own screen (2026-12-15 mockups): a tmux-style status line with one window
 * per screen, the window's content, a Midnight-Commander F-key bar, and KKC's destinations as a
 * second status line (portrait) or a side pane (landscape). The CRT glass (scanlines, glow, a slow
 * rolling band, blinking cursor) lies over it. It prints itself line by line the first time it shows
 * unless animations are off.
 */
@Composable
fun TerminalFrame(
    pal: TermPalette,
    tabs: List<TermTab>,
    activeTab: TermTab,
    onTab: (TermTab) -> Unit,
    keys: List<TermKey>,
    onKey: (TermKey) -> Unit,
    animate: Boolean,
    kkcAnimDisabled: Boolean,
    modifier: Modifier = Modifier,
    /** Left end of the status line: `[kkc]` (back to KKC) when KKC launched us, else `[hrs]`. */
    onKkcBack: (() -> Unit)? = null,
    /** The slot the collapsed NameCard flies into (measured by the caller). */
    nameSlot: @Composable RowScope.() -> Unit = {},
    /** Portrait KKC destinations: a second status line under the F-keys. */
    kkcBar: (@Composable () -> Unit)? = null,
    /** Landscape KKC destinations: a pane on the right. */
    kkcPane: (@Composable () -> Unit)? = null,
    helpLines: List<String> = emptyList(),
    showHelp: Boolean = false,
    onCloseHelp: () -> Unit = {},
    content: @Composable () -> Unit
) {
    val motion = remember { TerminalMotion() }
    val clock = rememberTerminalClock(motion, kkcAnimDisabled)
    val systemMotion = rememberRetroMotion()
    val playBoot = animate && systemMotion && !kkcAnimDisabled

    // Opening: type the first command (~40 ms a key), then print the rest a line every 28 ms.
    val typed = remember { mutableStateOf(if (playBoot) 0 else Int.MAX_VALUE) }
    val reveal = remember { Animatable(if (playBoot) 1f else 10_000f) }
    LaunchedEffect(Unit) {
        if (!playBoot) return@LaunchedEffect
        delay(150)
        for (i in 1..30) { typed.value = i; delay(38) }
        typed.value = Int.MAX_VALUE
        delay(120)
        reveal.animateTo(60f, tween(60 * 28, easing = LinearEasing))
        reveal.snapTo(10_000f)
    }
    val revealLines = remember { derivedStateOf { reveal.value } }

    CompositionLocalProvider(
        LocalTermPalette provides pal,
        LocalTerminalMotion provides motion,
        LocalTerminalClock provides clock,
        LocalTermTyped provides typed
    ) {
        Box(modifier.fillMaxSize().background(pal.bg).terminalTouch(motion).terminalCrt(pal, clock)) {
            Row(Modifier.fillMaxSize()) {
                Column(Modifier.weight(1f).fillMaxHeight()) {
                    StatusLine(pal, tabs, activeTab, onTab, onKkcBack, nameSlot)
                    Box(Modifier.weight(1f).fillMaxWidth().terminalReveal(revealLines)) { content() }
                    FKeyBar(pal, keys, onKey, bottomInset = kkcBar == null)
                    if (kkcBar != null) kkcBar()
                }
                if (kkcPane != null) kkcPane()
            }
            if (showHelp) HelpOverlay(pal, helpLines, onCloseHelp)
        }
    }
}

@Composable
private fun StatusLine(
    pal: TermPalette,
    tabs: List<TermTab>,
    active: TermTab,
    onTab: (TermTab) -> Unit,
    onKkcBack: (() -> Unit)?,
    nameSlot: @Composable RowScope.() -> Unit
) {
    var now by remember { mutableStateOf(LocalDateTime.now()) }
    LaunchedEffect(Unit) { while (true) { delay(15_000); now = LocalDateTime.now() } }
    Row(
        Modifier.fillMaxWidth().height(TERM_BAR_H).background(pal.faint.copy(alpha = if (pal.isLight) 0.5f else 0.55f)).padding(horizontal = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier.fillMaxHeight()
                .then(if (onKkcBack != null) Modifier.clickable(role = Role.Button, onClickLabel = "Back to KKC", onClick = onKkcBack) else Modifier)
                .padding(end = 10.dp),
            contentAlignment = Alignment.Center
        ) { TermText(if (onKkcBack != null) "[kkc]" else "[hrs]", color = pal.bright) }
        tabs.forEachIndexed { i, tab ->
            val sel = tab == active
            Box(
                Modifier.fillMaxHeight()
                    .then(if (sel) Modifier.background(pal.fg) else Modifier)
                    .clickable(role = Role.Tab, onClickLabel = tab.label) { onTab(tab) }
                    .semantics { selected = sel }
                    .padding(horizontal = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                androidx.compose.material3.Text(
                    "$i:${tab.label}${if (sel) "*" else ""}",
                    style = termStyle(if (sel) pal.onInverse else pal.fg, TERM_SP, if (sel) 0f else pal.glow),
                    maxLines = 1, softWrap = false
                )
            }
        }
        Spacer(Modifier.weight(1f))
        nameSlot()
        Spacer(Modifier.width(10.dp))
        TermText(termClock(now), color = pal.dim)
    }
}

@Composable
private fun FKeyBar(pal: TermPalette, keys: List<TermKey>, onKey: (TermKey) -> Unit, bottomInset: Boolean) {
    Row(
        Modifier.fillMaxWidth().then(if (bottomInset) Modifier.navigationBarsPadding() else Modifier).height(TERM_BAR_H),
        verticalAlignment = Alignment.CenterVertically
    ) {
        keys.forEach { key ->
            val enabled = key.action.isNotEmpty()
            Row(
                Modifier.weight(1f).fillMaxHeight()
                    .clickable(enabled = enabled, role = Role.Button, onClickLabel = key.label.ifEmpty { "F${key.number}" }) { onKey(key) },
                verticalAlignment = Alignment.CenterVertically
            ) {
                TermText(key.number.toString(), color = pal.fg, modifier = Modifier.padding(horizontal = 3.dp))
                Box(
                    Modifier.weight(1f).fillMaxHeight().padding(vertical = 6.dp, horizontal = 2.dp).background(if (enabled) pal.faint else pal.faint.copy(alpha = 0.35f)),
                    contentAlignment = Alignment.Center
                ) {
                    if (key.snowball) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            ThemedSnowballIcon(Modifier.size(18.dp))
                            Spacer(Modifier.width(3.dp))
                            TermText(key.label, color = pal.bright, size = 20.sp)
                        }
                    } else {
                        TermText(key.label, color = pal.bright, size = 20.sp)
                    }
                }
            }
        }
    }
}

/** F9: what each key and window does, boxed in the middle. Tap anywhere to close. */
@Composable
private fun HelpOverlay(pal: TermPalette, lines: List<String>, onClose: () -> Unit) {
    Box(
        Modifier.fillMaxSize().background(pal.bg.copy(alpha = 0.82f))
            .clickable(remember { MutableInteractionSource() }, null, onClick = onClose),
        contentAlignment = Alignment.Center
    ) {
        TermBox(Modifier.widthIn(max = 640.dp).padding(24.dp).background(pal.bg), title = "help", lineColor = pal.fg) {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                lines.forEach { TermText(it, color = if (it.startsWith("  ")) pal.fg else pal.bright, maxLines = 2) }
                Spacer(Modifier.height(TERM_LINE))
                TermText("tap anywhere to close", color = pal.dim)
            }
        }
    }
}

/**
 * `sam@kkc:~$ hours --week 50` with the cursor after it when [cursor]. With [typeOnOpen] the
 * command types itself while the frame opens.
 */
@Composable
fun TermPromptLine(user: String, command: String, modifier: Modifier = Modifier, cursor: Boolean = false, typeOnOpen: Boolean = false, path: String = "~") {
    val pal = LocalTermPalette.current
    val typed = LocalTermTyped.current.value
    val shown = if (typeOnOpen && typed < command.length) command.take(typed) else command
    val typing = typeOnOpen && typed < command.length
    Row(modifier.height(TERM_LINE), verticalAlignment = Alignment.CenterVertically) {
        TermText(termPrompt(user, path), color = pal.dim)
        TermText(" $shown", color = pal.bright)
        if (cursor || typing) TermCursor()
    }
}

/** `[ OK ] saved 09:03:01` style log line. */
@Composable
fun TermLogRow(line: TermLogLine, modifier: Modifier = Modifier) {
    val pal = LocalTermPalette.current
    Row(modifier.height(TERM_LINE), verticalAlignment = Alignment.CenterVertically) {
        TermText(line.time, color = pal.dim)
        Spacer(Modifier.width(9.6.dp))
        when (line.tag) {
            TermTag.OK -> { TermText("[", color = pal.dim); TermText(" OK ", color = pal.total); TermText("]", color = pal.dim) }
            TermTag.WARN -> { TermText("[", color = pal.dim); TermText("WARN", color = pal.warn); TermText("]", color = pal.dim) }
            TermTag.INFO -> TermText(" ..... ", color = pal.dim)
        }
        Spacer(Modifier.width(9.6.dp))
        TermText(line.text, color = if (line.tag == TermTag.WARN) pal.warn else pal.fg)
    }
}

/** Colour helper for anything that should read as "off". */
internal val TermPalette.off: Color get() = faint
