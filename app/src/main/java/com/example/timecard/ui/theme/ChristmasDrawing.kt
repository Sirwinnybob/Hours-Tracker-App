package com.example.timecard.ui.theme

import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.ImageShader
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.PaintingStyle
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

// Shared Christmas drawing: snow caps, knitted texture, stars, and the decoration that the older
// popups (stats, leaderboard, challenges, alerts, profile) put on their sheet. The standard layout's
// cards, scene, snow and header trim are in ui/timesheet/standard/ChristmasChrome.kt.

/** Lumpy snow lying along the top edge of a card. */
internal fun snowCapPath(width: Float, depth: Float): Path {
    val p = Path()
    val bumps = (width / (depth * 3.2f)).toInt().coerceAtLeast(3)
    val step = width / bumps
    p.moveTo(0f, 0f)
    p.lineTo(width, 0f)
    p.lineTo(width, depth * 0.5f)
    for (i in bumps downTo 1) {
        val x0 = i * step
        val x1 = (i - 1) * step
        val sag = depth * (0.85f + 0.35f * ((i * 37) % 7) / 6f)
        p.quadraticTo((x0 + x1) / 2f, sag, x1, depth * (0.4f + 0.2f * ((i * 13) % 5) / 4f))
    }
    p.close()
    return p
}

/**
 * Knitted texture: one stitch (two slanted loops) baked into a small tile and repeated by the GPU,
 * so even a big card costs one rect to draw.
 */
internal fun knitBrush(density: Density, base: Color, shade: Color, stitch: Dp): ShaderBrush {
    val s = with(density) { stitch.toPx() }.coerceAtLeast(4f)
    val w = s.roundToInt()
    val h = (s * 1.15f).roundToInt()
    val tile = ImageBitmap(w, h)
    val canvas = androidx.compose.ui.graphics.Canvas(tile)
    val fill = Paint().apply { color = base; isAntiAlias = true }
    canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), fill)
    val loop = Paint().apply {
        color = Color(
            red = base.red * 0.94f, green = base.green * 0.94f, blue = base.blue * 0.94f, alpha = 1f
        )
        isAntiAlias = true
    }
    val edge = Paint().apply {
        color = shade; style = PaintingStyle.Stroke; strokeWidth = (s * 0.1f).coerceAtLeast(0.7f); isAntiAlias = true
    }
    for (sgn in intArrayOf(-1, 1)) {
        canvas.save()
        canvas.translate(w / 2f + sgn * w * 0.22f, h / 2f)
        canvas.rotate(sgn * -28f)
        canvas.drawOval(-w * 0.27f, -h * 0.55f, w * 0.27f, h * 0.55f, loop)
        canvas.drawOval(-w * 0.27f, -h * 0.55f, w * 0.27f, h * 0.55f, edge)
        canvas.restore()
    }
    return ShaderBrush(ImageShader(tile, TileMode.Repeated, TileMode.Repeated))
}

/** An n-point star around [c]. */
internal fun starPath(c: Offset, outer: Float, inner: Float, points: Int): Path {
    val p = Path()
    for (i in 0 until points * 2) {
        val r = if (i % 2 == 0) outer else inner
        val a = -PI / 2 + i * PI / points
        val x = c.x + (r * cos(a)).toFloat()
        val y = c.y + (r * sin(a)).toFloat()
        if (i == 0) p.moveTo(x, y) else p.lineTo(x, y)
    }
    p.close()
    return p
}


/**
 * Christmas decoration for a popup sheet that already has its background: Silent Night gets a few
 * stars, a gold edge and snow on the top edge; the Sweater gets the knit and a stitched green border.
 * Any other theme: unchanged. Nothing here moves, so popups cost no battery.
 */
fun Modifier.christmasSheet(colors: TimecardColors, shape: Shape): Modifier {
    val skin = colors.christmas ?: return this
    return this
        .clip(shape)
        .drawWithCache {
            when (skin) {
                ChristmasSkin.SilentNight -> {
                    val depth = 10.dp.toPx()
                    val cap = snowCapPath(size.width, depth)
                    val capBrush = Brush.verticalGradient(listOf(Color.White, Color(0xFFDCEBFF)), 0f, depth)
                    val r = Random(7)
                    val stars = List(28) { Offset(r.nextFloat() * size.width, r.nextFloat() * size.height) to (0.6f + r.nextFloat()).dp.toPx() }
                    val glow = Brush.verticalGradient(listOf(Color(0x332B3F80), Color.Transparent))
                    onDrawWithContent {
                        drawRect(glow)
                        stars.forEach { (o, rad) -> drawCircle(Color.White.copy(alpha = 0.35f), rad, o) }
                        drawContent()
                        drawPath(cap, capBrush)
                    }
                }
                ChristmasSkin.Sweater -> {
                    val knit = knitBrush(this, colors.surface, Color(0x14000000), 6.dp)
                    val inset = 7.dp.toPx()
                    val stroke = Stroke(
                        width = 2.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 4.dp.toPx()), 0f)
                    )
                    onDrawWithContent {
                        drawRect(knit)
                        drawRoundRect(
                            color = SweaterGreen,
                            topLeft = Offset(inset, inset),
                            size = Size(size.width - inset * 2, size.height - inset * 2),
                            cornerRadius = CornerRadius(6.dp.toPx()),
                            style = stroke
                        )
                        drawContent()
                    }
                }
            }
        }
}
