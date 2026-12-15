package com.example.timecard.ui.timesheet.terminal

import android.os.SystemClock
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.timecard.ui.theme.VT323FontFamily
import com.example.timecard.ui.theme.rememberRetroMotion

// Terminal layout drawing pieces: text style, boxes, block bars, buttons, the cursor and the CRT
// glass. VT323 has no box-drawing or block glyphs, so lines and blocks are drawn as shapes.

/** Body text size: VT323 at 24 sp is 9.6 dp per column, 26 dp per line. */
val TERM_SP: TextUnit = 24.sp
val TERM_LINE: Dp = 26.dp

val LocalTermPalette = staticCompositionLocalOf { TermDark }

/** Phosphor text: VT323 with a soft glow in the dark variants. */
fun termStyle(color: Color, size: TextUnit = TERM_SP, glow: Float = 0.55f): TextStyle = TextStyle(
    fontFamily = VT323FontFamily,
    fontSize = size,
    lineHeight = size * 1.08f,
    color = color,
    shadow = if (glow > 0f) Shadow(color.copy(alpha = 0.6f * glow), Offset.Zero, blurRadius = 10f * glow) else null
)

@Composable
fun TermText(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = LocalTermPalette.current.fg,
    size: TextUnit = TERM_SP,
    maxLines: Int = 1
) {
    val pal = LocalTermPalette.current
    Text(text, modifier = modifier, style = termStyle(color, size, pal.glow), maxLines = maxLines, overflow = TextOverflow.Clip, softWrap = maxLines > 1)
}

/** A thin line with the palette's glow under it. */
fun DrawScope.termLine(color: Color, glow: Float, start: Offset, end: Offset, width: Float) {
    if (glow > 0f) drawLine(color.copy(alpha = 0.22f * glow), start, end, strokeWidth = width * 4f)
    drawLine(color, start, end, strokeWidth = width)
}

/**
 * A single-line box like `┌─ title ─┐`: lines drawn half a line in from the edges, the title cut
 * into the top line. Content gets padding so it sits inside the lines.
 */
@Composable
fun TermBox(
    modifier: Modifier = Modifier,
    title: String? = null,
    lineColor: Color = LocalTermPalette.current.dim,
    content: @Composable BoxScope.() -> Unit
) {
    val pal = LocalTermPalette.current
    Box(
        modifier.drawBehind {
            val inset = 6.dp.toPx()
            val w = 1.4.dp.toPx()
            val top = TERM_LINE.toPx() / 2f
            val l = inset; val r = size.width - inset; val b = size.height - inset
            termLine(lineColor, pal.glow, Offset(l, top), Offset(l, b), w)
            termLine(lineColor, pal.glow, Offset(r, top), Offset(r, b), w)
            termLine(lineColor, pal.glow, Offset(l, b), Offset(r, b), w)
            if (title == null) termLine(lineColor, pal.glow, Offset(l, top), Offset(r, top), w)
            else {
                // Title from 2 columns in: line, gap, title, gap, line.
                val col = 9.6.dp.toPx()
                val titleStart = l + col * 1.5f
                val titleEnd = titleStart + col * (title.length + 2)
                termLine(lineColor, pal.glow, Offset(l, top), Offset(titleStart, top), w)
                termLine(lineColor, pal.glow, Offset(titleEnd.coerceAtMost(r), top), Offset(r, top), w)
            }
        }
    ) {
        if (title != null) TermText(" $title ", Modifier.padding(start = 14.4.dp), color = pal.bright)
        Box(Modifier.padding(start = 16.dp, end = 16.dp, top = TERM_LINE, bottom = 12.dp), content = content)
    }
}

/** A row-wide horizontal rule (`────`) through the middle of its line. */
@Composable
fun TermRule(modifier: Modifier = Modifier, color: Color = LocalTermPalette.current.faint) {
    val pal = LocalTermPalette.current
    Canvas(modifier) {
        val y = size.height / 2f
        termLine(color, pal.glow, Offset(0f, y), Offset(size.width, y), 1.2.dp.toPx())
    }
}

/**
 * A block bar `█████▌░░░░`: [cells] character cells, whole blocks, one partial block, then the dotted
 * shade for the rest. Height is one text line; the blocks fill most of it.
 */
@Composable
fun TermBar(progress: Float, cells: Int, modifier: Modifier = Modifier, color: Color = LocalTermPalette.current.fg) {
    val pal = LocalTermPalette.current
    val fill = barFill(progress, cells)
    Canvas(modifier) {
        if (cells <= 0) return@Canvas
        val cw = size.width / cells
        val top = size.height * 0.18f
        val h = size.height * 0.64f
        if (fill.full > 0) {
            if (pal.glow > 0f) drawRect(color.copy(alpha = 0.18f * pal.glow), Offset(0f, top - 3f), Size(cw * fill.full, h + 6f))
            drawRect(color, Offset(0f, top), Size(cw * fill.full, h))
        }
        if (fill.partial > 0f) drawRect(color, Offset(cw * fill.full, top), Size(cw * fill.partial, h))
        // ░ shade: a sparse dot grid in each empty cell.
        val firstEmpty = fill.full + if (fill.partial > 0f) 1 else 0
        val dot = 1.4.dp.toPx()
        for (c in firstEmpty until cells) {
            val x0 = c * cw
            var y = top + dot
            var row = 0
            while (y < top + h) {
                var x = x0 + dot + (if (row % 2 == 0) 0f else cw / 4f)
                while (x < x0 + cw - dot) {
                    drawRect(pal.faint, Offset(x, y), Size(dot, dot))
                    x += cw / 2f
                }
                y += h / 4f
                row++
            }
        }
    }
}

/** `[ label ]` button. [inverse] draws it as a selected (inverse video) cell. */
@Composable
fun TermButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    inverse: Boolean = false,
    color: Color = LocalTermPalette.current.fg
) {
    val pal = LocalTermPalette.current
    val ink = if (!enabled) pal.faint else if (inverse) pal.onInverse else color
    Box(
        modifier
            .then(if (inverse && enabled) Modifier.background(color) else Modifier)
            .clickable(enabled = enabled, role = Role.Button, onClickLabel = label, onClick = onClick)
            .padding(horizontal = 2.dp)
    ) {
        Text("[ $label ]", style = termStyle(ink, TERM_SP, if (inverse) 0f else pal.glow), maxLines = 1, softWrap = false)
    }
}

/** Battery rules shared by every terminal mover: last touch and whether the clock is awake. */
class TerminalMotion {
    var lastTouchMs: Long = SystemClock.uptimeMillis()
        private set
    var awake by mutableStateOf(true)

    fun touch() {
        lastTouchMs = SystemClock.uptimeMillis()
        if (!awake) awake = true
    }
}

val LocalTerminalMotion = staticCompositionLocalOf<TerminalMotion?> { null }

/** Same idle time as the Christmas snow: the screen goes still 45 s after the last touch. */
const val TERM_IDLE_MS = 45_000L

/** The CRT never draws faster than 30 fps (the band and the cursor are slow). */
const val TERM_MIN_FRAME_NANOS = 32_000_000L

fun termShouldRun(nowMs: Long, lastTouchMs: Long, motionAllowed: Boolean, kkcAnimDisabled: Boolean): Boolean =
    motionAllowed && !kkcAnimDisabled && nowMs - lastTouchMs < TERM_IDLE_MS

fun Modifier.terminalTouch(motion: TerminalMotion): Modifier = pointerInput(motion) {
    awaitPointerEventScope {
        while (true) {
            val e = awaitPointerEvent(PointerEventPass.Initial)
            if (e.changes.any { it.pressed }) motion.touch()
        }
    }
}

/**
 * Seconds of terminal motion so far, ticking at most 30 times a second while someone is using the
 * screen. Read it only in draw code. Holds still when idle, when the system animator scale is 0 or
 * when KKC sent "animations off".
 */
@Composable
fun rememberTerminalClock(motion: TerminalMotion, kkcAnimDisabled: Boolean): State<Float> {
    val systemMotion = rememberRetroMotion()
    val seconds = remember { mutableFloatStateOf(0f) }
    val awake = motion.awake
    LaunchedEffect(awake, systemMotion, kkcAnimDisabled) {
        if (!awake) return@LaunchedEffect
        var last = 0L
        while (termShouldRun(SystemClock.uptimeMillis(), motion.lastTouchMs, systemMotion, kkcAnimDisabled)) {
            withFrameNanos { now ->
                if (last == 0L || now - last >= TERM_MIN_FRAME_NANOS) {
                    if (last != 0L) seconds.floatValue += (now - last) / 1_000_000_000f
                    last = now
                }
            }
        }
        motion.awake = false
    }
    return seconds
}

val LocalTerminalClock = staticCompositionLocalOf<State<Float>> { mutableFloatStateOf(0f) }

/** True while the cursor is lit: on for 0.55 s, off for 0.5 s; always lit when the clock is still. */
fun termCursorOn(seconds: Float): Boolean = seconds == 0f || (seconds % 1.05f) < 0.55f

/** A block cursor one column wide, blinking off the terminal clock (draw phase only). */
@Composable
fun TermCursor(modifier: Modifier = Modifier, underline: Boolean = false) {
    val pal = LocalTermPalette.current
    val clock = LocalTerminalClock.current
    Canvas(modifier.size(9.6.dp, TERM_LINE)) {
        if (!termCursorOn(clock.value)) return@Canvas
        if (underline) drawRect(pal.bright, Offset(0f, size.height * 0.78f), Size(size.width, size.height * 0.1f))
        else {
            if (pal.glow > 0f) drawRect(pal.bright.copy(alpha = 0.25f * pal.glow), Offset(-2f, size.height * 0.12f - 2f), Size(size.width + 4f, size.height * 0.72f + 4f))
            drawRect(pal.bright, Offset(0f, size.height * 0.12f), Size(size.width, size.height * 0.72f))
        }
    }
}

/**
 * The CRT glass over everything: scanlines every 3 dp, dark corners, and a soft bright band that
 * rolls down the screen every 8 s with a faint flicker. Draws nothing in light mode.
 */
fun Modifier.terminalCrt(pal: TermPalette, clock: State<Float>): Modifier =
    if (pal.scan <= 0f && pal.vignette <= 0f && pal.band <= 0f) this
    else drawWithCache {
        val step = 3.dp.toPx()
        val lines = Path().apply {
            var y = 0f
            while (y < size.height) { addRect(androidx.compose.ui.geometry.Rect(0f, y, size.width, y + step * 0.45f)); y += step }
        }
        val vignette = Brush.radialGradient(
            0.55f to Color.Transparent, 1f to Color.Black.copy(alpha = pal.vignette),
            center = Offset(size.width / 2f, size.height / 2f), radius = maxOf(size.width, size.height) * 0.75f
        )
        val bandH = size.height * 0.18f
        onDrawWithContent {
            drawContent()
            if (pal.scan > 0f) drawPath(lines, Color.Black.copy(alpha = pal.scan))
            if (pal.band > 0f) {
                val t = clock.value
                val y = ((t / 8f) % 1f) * (size.height + bandH) - bandH
                val flicker = 1f + 0.25f * kotlin.math.sin(t * 23f)
                drawRect(
                    Brush.verticalGradient(listOf(Color.Transparent, pal.fg.copy(alpha = pal.band * flicker), Color.Transparent), startY = y, endY = y + bandH),
                    Offset(0f, y), Size(size.width, bandH), blendMode = BlendMode.Plus
                )
            }
            if (pal.vignette > 0f) drawRect(vignette)
        }
    }

/** Print-out reveal: shows content down to [lines] text lines (whole lines, like a terminal printing). */
fun Modifier.terminalReveal(lines: State<Float>, lineHeight: Dp = TERM_LINE): Modifier = drawWithContent {
    val shown = lines.value
    if (shown >= 1000f) drawContent()
    else clipRect(bottom = kotlin.math.floor(shown) * lineHeight.toPx()) { this@drawWithContent.drawContent() }
}

/** Small dotted outline used for focus on a cell (`▒` border look). */
fun DrawScope.termFocusOutline(color: Color) {
    drawRect(color, style = Stroke(width = 1.5.dp.toPx(), pathEffect = androidx.compose.ui.graphics.PathEffect.dashPathEffect(floatArrayOf(4.dp.toPx(), 3.dp.toPx()))))
}

/** The terminal palette for the equipped theme's mode (dark, OLED or light). */
@Composable
fun currentTermPalette(): TermPalette {
    val c = com.example.timecard.ui.theme.LocalTimecardColors.current
    return terminalPalette(c.isDark, c.isOled)
}
