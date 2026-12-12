package com.example.timecard.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.State
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import com.example.timecard.ui.timesheet.standard.ChristmasMotion
import com.example.timecard.ui.timesheet.standard.rememberChristmasClock
import kotlin.math.round

internal class ChristmasSnowClock(val motion: ChristmasMotion, val seconds: State<Float>)

internal val LocalChristmasSnowClock = staticCompositionLocalOf<ChristmasSnowClock?> { null }

@Composable
internal fun ChristmasSnowScope(skin: ChristmasSkin?, kkcAnimDisabled: Boolean, content: @Composable () -> Unit) {
    val motion = remember(skin) { ChristmasMotion() }
    val seconds = rememberChristmasClock(motion, kkcAnimDisabled, enabled = skin != null)
    val clock = remember(motion, seconds) { ChristmasSnowClock(motion, seconds) }
    CompositionLocalProvider(LocalChristmasSnowClock provides clock.takeIf { skin != null }, content = content)
}

/** Observe touches without consuming them, including in separately hosted dialog windows. */
@Composable
internal fun Modifier.wakeChristmasSnow(): Modifier {
    val motion = LocalChristmasSnowClock.current?.motion ?: return this
    return pointerInput(motion) {
        awaitPointerEventScope {
            while (true) {
                if (awaitPointerEvent(PointerEventPass.Initial).changes.any { it.pressed }) motion.touch()
            }
        }
    }
}

private class SurfaceSnowDrawing {
    private var previousTime: Float? = null
    private var scene: SurfaceSnowSimulation? = null

    fun sceneFor(width: Float, corner: Float): SurfaceSnowSimulation {
        val existing = scene
        if (existing != null && existing.width == width && existing.corner == corner) return existing
        previousTime = null
        return SurfaceSnowSimulation(width, corner).also { scene = it }
    }

    fun advance(scene: SurfaceSnowSimulation, seconds: Float) {
        scene.step(seconds - (previousTime ?: seconds))
        previousTime = seconds
    }
}

/** Apply outside the surface's clip so a pile can sit on its top edge and clumps can fall past it. */
@Composable
internal fun Modifier.christmasSnowSurface(skin: ChristmasSkin?, shape: Shape): Modifier {
    val clock = LocalChristmasSnowClock.current ?: return this
    if (skin == null) return this
    val drawing = remember(skin, shape) { SurfaceSnowDrawing() }
    return drawWithCache {
        if (size.isEmpty()) return@drawWithCache onDrawWithContent { drawContent() }

        val outline = shape.createOutline(size, layoutDirection, this)
        val surface = Path().apply {
            when (outline) {
                is Outline.Rectangle -> addRect(outline.rect)
                is Outline.Rounded -> addRoundRect(outline.roundRect)
                is Outline.Generic -> addPath(outline.path)
            }
        }
        val units = density
        val corner = (outline as? Outline.Rounded)?.roundRect?.topLeftCornerRadius?.x ?: 0f
        val scene = drawing.sceneFor(size.width / units, corner / units)
        val pilePath = Path()
        val pixel = skin == ChristmasSkin.Sweater
        val color = if (pixel) SweaterCream else Color(0xFFF6FAFF)
        val snowFill = Brush.verticalGradient(listOf(color, if (pixel) color else Color(0xFFDAE8FC)), -8f, 4f)

        onDrawWithContent {
            drawContent()
            val seconds = clock.seconds.value
            if (seconds <= 0f) return@onDrawWithContent
            drawing.advance(scene, seconds)
            // Airborne flakes are drawn across the window. Keep this layer to the drift and the
            // clumps it sheds, so no airborne flakes appear to start directly above an edge.
            clipPath(surface, ClipOp.Difference) {
                scale(units, units, pivot = Offset.Zero) {
                    drawSnowPile(scene, pilePath, snowFill, pixel)
                    scene.clumps.forEach { chunk -> drawSnowParticle(chunk.x, chunk.y, chunk.radius, color, pixel) }
                }
            }
        }
    }
}

private fun DrawScope.drawSnowParticle(x: Float, y: Float, radius: Float, color: Color, pixel: Boolean) {
    if (pixel) {
        val side = (round(radius) * 2f).coerceAtLeast(2f)
        drawRect(color, Offset(round(x / 2f) * 2f - side / 2f, round(y / 2f) * 2f - side / 2f), Size(side, side))
    } else {
        drawCircle(color, radius, Offset(x, y))
    }
}

private fun DrawScope.drawSnowPile(scene: SurfaceSnowSimulation, path: Path, fill: Brush, pixel: Boolean) {
    if (scene.pile.none { it >= 0.25f }) return
    val depths = scene.pile
    val base = scene.base
    path.rewind()
    if (pixel) {
        for (bin in depths.indices) {
            val depth = round(depths[bin]).coerceAtLeast(0f)
            if (depth == 0f) continue
            val left = bin * scene.binWidth
            path.addRect(androidx.compose.ui.geometry.Rect(left, base[bin] - depth, left + scene.binWidth, base[bin] + 1f))
        }
    } else {
        path.moveTo(0f, scene.corner)
        for (bin in depths.indices) {
            val x = scene.binX(bin)
            val top = base[bin] - depths[bin]
            val next = if (bin == depths.lastIndex) scene.corner else base[bin + 1] - depths[bin + 1]
            path.quadraticTo(x, top, x + scene.binWidth * 0.5f, (top + next) * 0.5f)
        }
        path.lineTo(scene.width, scene.corner + 1f)
        for (bin in depths.indices.reversed()) path.lineTo(scene.binX(bin), base[bin] + 1f)
        path.close()
    }
    drawPath(path, fill)
}
