package com.example.timecard.ui.theme

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import com.example.timecard.ui.timesheet.standard.ChristmasMotion
import com.example.timecard.ui.timesheet.standard.rememberChristmasClock
import dev.chrisbanes.haze.HazeState

// ─────────────────────────────────────────────────────────────────────────────────────────────────
// Oregon Rain's water on screen. One [RainWater] for each window: cards, tiles and the navbar report
// where they are ([rainLedge]), the header's bottom line reports the eave ([rainEave]), and
// [RainFrontWater] moves the water and draws it over everything, below the header. A popup is its own
// window, so it gets its own water ([RainDialogScope]) on the same clock.
//
// It runs on the Christmas clock (ChristmasChrome.kt): never faster than 60 fps, asleep 45 s after
// the last touch, still when the system animator scale is 0 or KKC sent "animations off".
// ─────────────────────────────────────────────────────────────────────────────────────────────────

@androidx.compose.runtime.Stable
internal class RainField(val skin: RainSkin, val motion: ChristmasMotion, val seconds: State<Float>, seed: Int = 7) {
    val water = RainWater(seed = seed)
    /** Bumped when a ledge moves, so the water redraws with its card even while the clock sleeps. */
    val moved = mutableIntStateOf(0)
    /** The misty scene behind the cards; glass cards blur it (Haze). */
    val glass = HazeState()
    var lastSeconds = -1f
}

internal val LocalRainField = staticCompositionLocalOf<RainField?> { null }

@Composable
internal fun RainScope(skin: RainSkin?, kkcAnimDisabled: Boolean, content: @Composable () -> Unit) {
    val motion = remember(skin) { ChristmasMotion() }
    val seconds = rememberChristmasClock(motion, kkcAnimDisabled, enabled = skin != null)
    val field = remember(skin, seconds) { skin?.let { RainField(it, motion, seconds) } }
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
    CompositionLocalProvider(LocalRainField provides field, content = content)
}

/** Observe touches without consuming them, so the water wakes with the screen. */
@Composable
internal fun Modifier.wakeRain(): Modifier {
    val motion = LocalRainField.current?.motion ?: return this
    return pointerInput(motion) {
        awaitPointerEventScope {
            while (true) {
                if (awaitPointerEvent(PointerEventPass.Initial).changes.any { it.pressed }) motion.touch()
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
        field.water.setLedge(key, left, top, right, bottom, radius, eave)
        field.moved.intValue++
    }
}

/** The header's bottom edge: water gathers under it. Nothing is drawn above it. */
@Composable
internal fun Modifier.rainEave(): Modifier = rainLedge(Dp(0f), eave = true)

/** Moves the water and draws it over the window, below the eave. Touches pass straight through. */
@Composable
internal fun RainFrontWater(modifier: Modifier = Modifier) {
    val field = LocalRainField.current ?: return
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
    field.seconds.value
    val d = density
    val eave = field.water.ledges.firstOrNull { it.eave }
    clipRect(top = ((eave?.bottom ?: 0f) - originY / d) * d) {
        scale(d, d, pivot = Offset.Zero) {
            translate(-originX / d, -originY / d) { drawRainStreaks(field.water, RainStyleDark, front = false) }
        }
    }
}
