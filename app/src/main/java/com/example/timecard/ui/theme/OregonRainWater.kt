package com.example.timecard.ui.theme

import android.os.SystemClock
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerId
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import com.example.timecard.ui.timesheet.standard.ChristmasMotion
import com.example.timecard.ui.timesheet.standard.rememberChristmasClock
import dev.chrisbanes.haze.HazeState
import kotlin.math.abs
import kotlinx.coroutines.delay

// ─────────────────────────────────────────────────────────────────────────────────────────────────
// Oregon Rain's water on screen. One [RainWater] for each window: cards, tiles and the navbar report
// where they are ([rainLedge]), the header's bottom line reports the eave ([rainEave]), and
// [RainFrontWater] moves the water and draws it over everything, below the header. A popup is its own
// window, so it gets its own water ([RainDialogScope]) on the same clock.
//
// It runs on the Christmas clock (ChristmasChrome.kt): never faster than 60 fps, asleep 45 s after
// the last touch, paused and hidden while scrolling/flinging, and still when the system animator
// scale is 0 or KKC sent "animations off".
// ─────────────────────────────────────────────────────────────────────────────────────────────────

@androidx.compose.runtime.Stable
internal class RainField(val skin: RainSkin, val motion: ChristmasMotion, val seconds: State<Float>, seed: Int = 7) {
    val water = RainWater(seed = seed)
    /** Bumped when a ledge moves while not scrolling, so the water redraws even while the clock sleeps. */
    val moved = mutableIntStateOf(0)
    /** The misty scene behind the cards; glass cards blur it (Haze). */
    val glass = HazeState()
    var lastSeconds = -1f

    private val scrollGuard = RainScrollGuard()
    var scrolling by mutableStateOf(false)
        private set
    var childScrollingCount by mutableIntStateOf(0)
        internal set

    fun setPointerDragging(dragging: Boolean, nowMs: Long = SystemClock.uptimeMillis()) {
        val next = scrollGuard.setDragging(dragging, nowMs)
        if (scrolling != next) {
            scrolling = next
            if (next) lastSeconds = -1f
        }
    }

    fun noteLedgeMoved(
        oldLeft: Float,
        oldTop: Float,
        oldWidth: Float,
        oldHeight: Float,
        newLeft: Float,
        newTop: Float,
        newWidth: Float,
        newHeight: Float,
        nowMs: Long = SystemClock.uptimeMillis()
    ) {
        val next = scrollGuard.onLedgeMoved(
            oldLeft = oldLeft,
            oldTop = oldTop,
            oldWidth = oldWidth,
            oldHeight = oldHeight,
            newLeft = newLeft,
            newTop = newTop,
            newWidth = newWidth,
            newHeight = newHeight,
            minShift = 1f,
            sizeTolerance = 1f,
            nowMs = nowMs
        )
        if (scrolling != next) {
            scrolling = next
            if (next) lastSeconds = -1f
        }
    }

    fun pollScrollSettle(nowMs: Long = SystemClock.uptimeMillis()): Long {
        val rem = scrollGuard.remainingSettleMs(nowMs)
        val next = scrollGuard.isScrolling
        if (scrolling != next) {
            scrolling = next
            lastSeconds = -1f
        }
        return rem
    }
}

internal val LocalRainField = staticCompositionLocalOf<RainField?> { null }

@Composable
private fun ObserveRainScrollSettle(field: RainField?) {
    val isScrolling = field?.scrolling == true
    LaunchedEffect(field, isScrolling) {
        val activeField = field ?: return@LaunchedEffect
        if (!isScrolling) return@LaunchedEffect
        while (true) {
            val waitMs = activeField.pollScrollSettle()
            if (waitMs <= 0L) break
            delay(waitMs)
        }
    }
}

@Composable
internal fun RainScope(skin: RainSkin?, kkcAnimDisabled: Boolean, content: @Composable () -> Unit) {
    val motion = remember(skin) { ChristmasMotion() }
    var scrollPaused by remember(skin) { mutableStateOf(false) }
    val seconds = rememberChristmasClock(motion, kkcAnimDisabled, enabled = skin != null && !scrollPaused)
    val field = remember(skin, seconds) { skin?.let { RainField(it, motion, seconds) } }
    val currentScrolling = field != null && (field.scrolling || field.childScrollingCount > 0)
    if (scrollPaused != currentScrolling) scrollPaused = currentScrolling
    ObserveRainScrollSettle(field)
    CompositionLocalProvider(LocalRainField provides field, content = content)
}

/**
 * Inside a popup (its own window): fresh water for it, on the screen's clock, and its own blurred
 * scene for the glass cards. Outside the rain theme it changes nothing.
 */
@Composable
internal fun RainDialogScope(content: @Composable () -> Unit) {
    val parent = LocalRainField.current
    val field = remember(parent) { parent?.let { RainField(it.skin, it.motion, it.seconds, seed = 19) } }
    val dialogScrolling = field?.scrolling == true
    DisposableEffect(parent, dialogScrolling) {
        if (dialogScrolling && parent != null) parent.childScrollingCount++
        onDispose {
            if (dialogScrolling && parent != null) {
                parent.childScrollingCount = (parent.childScrollingCount - 1).coerceAtLeast(0)
            }
        }
    }
    ObserveRainScrollSettle(field)
    CompositionLocalProvider(LocalRainField provides field, content = content)
}

/** Observe touches and drags without consuming them: wakes the clock on tap, pauses and hides rain while scrolling. */
@Composable
internal fun Modifier.wakeRain(): Modifier {
    val field = LocalRainField.current ?: return this
    val motion = field.motion
    return pointerInput(field) {
        val slop = viewConfiguration.touchSlop
        awaitPointerEventScope {
            var downId: PointerId? = null
            var downPos = Offset.Zero
            var gestureDragging = false
            while (true) {
                val event = awaitPointerEvent(PointerEventPass.Initial)
                val pressed = event.changes.filter { it.pressed }
                if (pressed.isEmpty()) {
                    downId = null
                    gestureDragging = false
                    field.setPointerDragging(false)
                    continue
                }
                motion.touch()
                val tracked = pressed.firstOrNull { it.id == downId } ?: pressed.first().also {
                    downId = it.id
                    downPos = it.position
                    gestureDragging = false
                }
                if (!gestureDragging && (tracked.position - downPos).getDistance() > slop) {
                    gestureDragging = true
                }
                if (gestureDragging) {
                    field.setPointerDragging(true)
                }
            }
        }
    }
}

/**
 * This surface is a ledge for the water: drops land on its top edge, run down its sides and drip
 * from its bottom corners. Put it before the surface's clip. [cornerRadius] is the surface's corner.
 */
@Composable
internal fun Modifier.rainLedge(cornerRadius: Dp, eave: Boolean = false): Modifier {
    val field = LocalRainField.current ?: return this
    val key = remember { Any() }
    val last = remember { FloatArray(4) { Float.NaN } }
    val density = LocalDensity.current.density
    val radius = cornerRadius.value
    DisposableEffect(field, key) { onDispose { field.water.removeLedge(key) } }
    return onGloballyPositioned { c ->
        if (!c.isAttached) return@onGloballyPositioned
        val p = c.positionInWindow()
        val left = p.x / density
        val top = p.y / density
        val right = left + c.size.width / density
        val bottom = top + c.size.height / density
        if (abs(left - last[0]) < 0.25f && abs(top - last[1]) < 0.25f &&
            abs(right - last[2]) < 0.25f && abs(bottom - last[3]) < 0.25f
        ) {
            return@onGloballyPositioned
        }
        if (!eave && !last[0].isNaN()) {
            field.noteLedgeMoved(
                oldLeft = last[0],
                oldTop = last[1],
                oldWidth = last[2] - last[0],
                oldHeight = last[3] - last[1],
                newLeft = left,
                newTop = top,
                newWidth = right - left,
                newHeight = bottom - top
            )
        }
        last[0] = left; last[1] = top; last[2] = right; last[3] = bottom
        field.water.setLedge(key, left, top, right, bottom, radius, eave)
        if (!field.scrolling) field.moved.intValue++
    }
}

/** The header's bottom edge: water gathers under it. Nothing is drawn above it. */
@Composable
internal fun Modifier.rainEave(): Modifier = rainLedge(Dp(0f), eave = true)

/** Moves the water and draws it over the window, below the eave. Hidden and paused while scrolling. */
@Composable
internal fun RainFrontWater(modifier: Modifier = Modifier) {
    val field = LocalRainField.current ?: return
    if (field.scrolling) {
        field.lastSeconds = -1f
        return
    }
    val origin = remember { FloatArray(2) }
    val path = remember { androidx.compose.ui.graphics.Path() }
    Canvas(
        modifier
            .fillMaxSize()
            .graphicsLayer {}
            .onGloballyPositioned { val p = it.positionInWindow(); origin[0] = p.x; origin[1] = p.y }
    ) {
        val seconds = field.seconds.value
        field.moved.intValue // redraw when a card moves
        val d = density
        val water = field.water
        val eave = water.ledges.firstOrNull { it.eave } ?: return@Canvas
        val ox = origin[0] / d
        val oy = origin[1] / d
        water.setSize(ox + size.width / d, oy + size.height / d, skyTop = eave.bottom)
        if (field.lastSeconds >= 0f) water.step(seconds - field.lastSeconds)
        field.lastSeconds = seconds
        clipRect(top = (eave.bottom - oy) * d) {
            scale(d, d, pivot = Offset.Zero) {
                translate(-ox, -oy) {
                    drawRainStreaks(water, RainStyleDark, front = true)
                    drawRainWater(water, RainStyleDark, path)
                }
            }
        }
    }
}

/** The far rain, drawn behind the cards (call inside the backdrop's draw, in pixels). */
internal fun androidx.compose.ui.graphics.drawscope.DrawScope.drawBackRain(field: RainField, originX: Float, originY: Float) {
    if (field.scrolling) return
    field.seconds.value
    val d = density
    val eave = field.water.ledges.firstOrNull { it.eave }
    clipRect(top = ((eave?.bottom ?: 0f) - originY / d) * d) {
        scale(d, d, pivot = Offset.Zero) {
            translate(-originX / d, -originY / d) { drawRainStreaks(field.water, RainStyleDark, front = false) }
        }
    }
}
