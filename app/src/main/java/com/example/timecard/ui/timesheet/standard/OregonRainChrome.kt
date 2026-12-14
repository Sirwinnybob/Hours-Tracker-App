package com.example.timecard.ui.timesheet.standard

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.timecard.ui.theme.LocalRainField
import com.example.timecard.ui.theme.OregonMoss
import com.example.timecard.ui.theme.OregonOnMoss
import com.example.timecard.ui.theme.OregonRainBlue
import com.example.timecard.ui.theme.OutfitFontFamily
import com.example.timecard.ui.theme.drawBackRain
import com.example.timecard.ui.theme.rainEave
import com.example.timecard.ui.theme.rainLedge
import dev.chrisbanes.haze.HazeDefaults
import dev.chrisbanes.haze.hazeEffect
import dev.chrisbanes.haze.hazeSource
import kotlin.random.Random

// ─────────────────────────────────────────────────────────────────────────────────────────────────
// Oregon Rain's chrome for the standard layout: the misty fir scene behind everything, wet-glass
// cards (a real blur of the scene, through Haze, like the KKC navbar), the header's bottom line that
// the water hangs from, the rain gauge card and the day mark. The water itself is in
// ui/theme/OregonRainWater.kt. Colors are in OregonRainLook.kt.
// ─────────────────────────────────────────────────────────────────────────────────────────────────

private val GlassFallback = Color(0xE6242D32)
private val GlassTint = Color(0xFF242D32)
private val GlassEdge = Color(0xFFC6D3DA)

/**
 * Wet glass in place of SectionCard's white card: the blurred scene, a slate tint, mist along the top,
 * a thin light edge. Also a ledge for the water. Without the rain scope (previews) it is a plain tint.
 */
@Composable
internal fun Modifier.rainGlassCard(look: StandardLook, corner: androidx.compose.ui.unit.Dp = 16.dp): Modifier {
    val field = LocalRainField.current
    val shape = androidx.compose.foundation.shape.RoundedCornerShape(corner)
    val glass = if (field != null) {
        Modifier.hazeEffect(field.glass, style = HazeDefaults.style(backgroundColor = GlassTint, blurRadius = 20.dp))
    } else Modifier.background(GlassFallback)
    return this
        .rainLedge(corner)
        .shadow(3.dp, shape, ambientColor = look.shadow, spotColor = look.shadow)
        .clip(shape)
        .then(glass)
        .rainGlassSheen(corner)
}

/** Mist along the top, a highlight on the top edge and a thin light border, drawn over the glass. */
internal fun Modifier.rainGlassSheen(corner: androidx.compose.ui.unit.Dp): Modifier = drawWithCache {
    val r = CornerRadius(corner.toPx())
    val mist = Brush.verticalGradient(listOf(Color(0x1FDCE6EB), Color.Transparent), 0f, 28.dp.toPx())
    val edge = Stroke(1.dp.toPx())
    val half = edge.width / 2f
    onDrawWithContent {
        drawRoundRect(mist, cornerRadius = r)
        drawContent()
        drawRoundRect(
            GlassEdge.copy(alpha = 0.24f), Offset(half, half), Size(size.width - edge.width, size.height - edge.width),
            r, style = edge
        )
        drawLine(
            Color.White.copy(alpha = 0.18f), Offset(r.x, half + 0.5f), Offset(size.width - r.x, half + 0.5f),
            strokeWidth = 1.dp.toPx()
        )
    }
}

// ── The scene ───────────────────────────────────────────────────────────────────────────────────

/**
 * Full-screen scene behind the header and cards: slate sky, soft cloud bands, three fir ridges in
 * fog. It is still (cached) and is what the glass cards blur. The far rain draws in its own layer
 * above it, so a raindrop never makes the glass re-blur.
 */
@Composable
internal fun OregonRainBackdrop(modifier: Modifier = Modifier) {
    val field = LocalRainField.current
    Box(modifier.fillMaxSize()) {
        Spacer(
            Modifier
                .fillMaxSize()
                .then(if (field != null) Modifier.hazeSource(field.glass) else Modifier)
                .drawWithCache {
                    val sky = Brush.verticalGradient(listOf(Color(0xFF2E363C), Color(0xFF3C464D), Color(0xFF55616A), Color(0xFF6B777E)))
                    val ridges = firRidges(size.width, size.height, 1.dp.toPx())
                    onDrawBehind {
                        drawRect(sky)
                        drawClouds(this)
                        ridges.forEach { it.draw(this) }
                    }
                }
        )
        if (field != null && !field.scrolling) {
            val origin = remember { FloatArray(2) }
            Canvas(
                Modifier
                    .fillMaxSize()
                    .graphicsLayer {}
                    .onGloballyPositioned { val p = it.positionInWindow(); origin[0] = p.x; origin[1] = p.y }
            ) { drawBackRain(field, origin[0], origin[1]) }
        }
    }
}

private fun drawClouds(scope: DrawScope) = with(scope) {
    val bands = listOf(0.08f to 0.20f, 0.22f to 0.14f, 0.36f to 0.18f)
    bands.forEachIndexed { i, (y, a) ->
        val cy = size.height * y
        val w = size.width * (0.9f + 0.25f * i)
        val cx = size.width * (0.3f + 0.25f * i)
        drawOval(
            Brush.radialGradient(
                listOf(Color(0xFF8E9BA3).copy(alpha = a), Color.Transparent),
                center = Offset(cx, cy), radius = w / 2f
            ),
            Offset(cx - w / 2f, cy - w * 0.09f), Size(w, w * 0.18f)
        )
    }
}

private class FirRidge(val path: Path, val color: Color, val fogTop: Float, val fogHeight: Float) {
    fun draw(scope: DrawScope) = with(scope) {
        drawRect(
            Brush.verticalGradient(listOf(Color.Transparent, Color(0x597D8A91), Color.Transparent), fogTop - fogHeight, fogTop + fogHeight),
            Offset(0f, fogTop - fogHeight), Size(size.width, fogHeight * 2f)
        )
        drawPath(path, color)
    }
}

/** Three rows of firs, far to near, each a jagged ridge that fills to the bottom. */
private fun firRidges(width: Float, height: Float, dp: Float): List<FirRidge> {
    val rnd = Random(11)
    val rows = listOf(
        Triple(0.60f, Color(0xFF56636B), 0.55f),
        Triple(0.72f, Color(0xFF45525A), 0.8f),
        Triple(0.86f, Color(0xFF2D383E), 1.05f)
    )
    return rows.map { (base, color, scale) ->
        val baseY = height * base
        val path = Path()
        path.moveTo(0f, height)
        path.lineTo(0f, baseY)
        var x = -10f * dp
        while (x < width + 20f * dp) {
            val w = (14f + rnd.nextFloat() * 12f) * dp * scale
            val h = (36f + rnd.nextFloat() * 50f) * dp * scale
            val foot = baseY + (rnd.nextFloat() - 0.5f) * 10f * dp * scale
            path.lineTo(x, foot)
            // A fir: three short tiers narrowing to the tip.
            path.lineTo(x + w * 0.18f, foot - h * 0.36f)
            path.lineTo(x + w * 0.08f, foot - h * 0.36f)
            path.lineTo(x + w * 0.32f, foot - h * 0.68f)
            path.lineTo(x + w * 0.24f, foot - h * 0.68f)
            path.lineTo(x + w * 0.5f, foot - h)
            path.lineTo(x + w * 0.76f, foot - h * 0.68f)
            path.lineTo(x + w * 0.68f, foot - h * 0.68f)
            path.lineTo(x + w * 0.92f, foot - h * 0.36f)
            path.lineTo(x + w * 0.82f, foot - h * 0.36f)
            path.lineTo(x + w, foot)
            x += w * (0.7f + rnd.nextFloat() * 0.5f)
        }
        path.lineTo(width, height)
        path.close()
        FirRidge(path, color, baseY - 30f * dp * scale, 34f * dp * scale)
    }
}

// ── Header, dialogs, cards ──────────────────────────────────────────────────────────────────────

/** Thin light line under the header. The water gathers under it and drips. */
@Composable
internal fun OregonRainHeaderTrim() {
    Box(Modifier.fillMaxWidth().height(1.dp).rainEave().background(GlassEdge.copy(alpha = 0.38f)))
}

/**
 * A popup's scene: the same sky and firs, a little darker, with its own far rain. Inside
 * [com.example.timecard.ui.theme.RainDialogScope] the popup's glass cards blur it.
 */
@Composable
internal fun OregonRainDialogBackdrop(modifier: Modifier) {
    val field = LocalRainField.current
    Box(modifier) {
        Spacer(
            Modifier
                .fillMaxSize()
                .then(if (field != null) Modifier.hazeSource(field.glass) else Modifier)
                .drawWithCache {
                    val sky = Brush.verticalGradient(listOf(Color(0xFF2E363C), Color(0xFF3C464D), Color(0xFF55616A)))
                    val ridges = firRidges(size.width, size.height, 1.dp.toPx())
                    onDrawBehind {
                        drawRect(sky)
                        drawClouds(this)
                        ridges.forEach { it.draw(this) }
                        drawRect(Color(0x991E262B))
                    }
                }
        )
        if (field != null && !field.scrolling) {
            val origin = remember { FloatArray(2) }
            Canvas(
                Modifier
                    .fillMaxSize()
                    .graphicsLayer {}
                    .onGloballyPositioned { val p = it.positionInWindow(); origin[0] = p.x; origin[1] = p.y }
            ) { drawBackRain(field, origin[0], origin[1]) }
        }
    }
}

/** On a day tile whose target is met: a moss drop with a check. */
@Composable
internal fun RainDayMark() {
    Canvas(Modifier.size(16.dp)) {
        val w = size.width
        val h = size.height
        val drop = Path().apply {
            moveTo(w * 0.5f, 0f)
            cubicTo(w * 0.62f, h * 0.22f, w * 0.95f, h * 0.45f, w * 0.95f, h * 0.66f)
            cubicTo(w * 0.95f, h * 0.9f, w * 0.74f, h, w * 0.5f, h)
            cubicTo(w * 0.26f, h, w * 0.05f, h * 0.9f, w * 0.05f, h * 0.66f)
            cubicTo(w * 0.05f, h * 0.45f, w * 0.38f, h * 0.22f, w * 0.5f, 0f)
            close()
        }
        drawPath(drop, OregonMoss)
        val check = Path().apply {
            moveTo(w * 0.3f, h * 0.68f); lineTo(w * 0.45f, h * 0.82f); lineTo(w * 0.72f, h * 0.52f)
        }
        drawPath(check, OregonOnMoss, style = Stroke(w * 0.12f, cap = StrokeCap.Round))
    }
}

/** Where the week stands, as water in a rain gauge: "38 hours, 2 hours to a full week". */
@Composable
internal fun RainGaugeCard(look: StandardLook, weekTotal: Double, modifier: Modifier = Modifier) {
    val words = rainGaugeWords(weekTotal)
    SectionCard(look, modifier) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            RainGaugeArt(words.fill, Modifier.size(width = 56.dp, height = 96.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("RAIN GAUGE", color = look.text2, fontFamily = OutfitFontFamily, fontWeight = FontWeight.SemiBold, fontSize = 12.sp, letterSpacing = 2.2.sp, maxLines = 1)
                Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(words.number, color = OregonRainBlue, fontFamily = OutfitFontFamily, fontWeight = FontWeight.Light, fontSize = 46.sp, maxLines = 1)
                    Text("hours", color = look.text, fontFamily = OutfitFontFamily, fontSize = 18.sp, maxLines = 1, modifier = Modifier.padding(bottom = 8.dp))
                }
                Text(words.line, color = look.text2, fontSize = 13.sp, maxLines = 1)
            }
        }
    }
}

/** A glass tube with a funnel on top and tick marks, filled to [fill]. */
@Composable
private fun RainGaugeArt(fill: Float, modifier: Modifier) {
    Canvas(modifier) {
        val dp = 1.dp.toPx()
        val tubeW = size.width * 0.46f
        val left = (size.width - tubeW) / 2f
        val top = size.height * 0.22f
        val bottom = size.height - 2f * dp
        val tube = Path().apply {
            addRoundRect(androidx.compose.ui.geometry.RoundRect(left, top, left + tubeW, bottom, CornerRadius(6f * dp)))
        }
        // Water.
        val waterTop = bottom - (bottom - top - 4f * dp) * fill
        clipPath(tube) {
            drawRect(
                Brush.verticalGradient(listOf(OregonRainBlue.copy(alpha = 0.55f), Color(0xFF6F8FA2).copy(alpha = 0.75f)), waterTop, bottom),
                Offset(left, waterTop), Size(tubeW, bottom - waterTop)
            )
            drawLine(Color.White.copy(alpha = 0.5f), Offset(left, waterTop), Offset(left + tubeW, waterTop), strokeWidth = 1f * dp)
        }
        // Glass.
        drawPath(tube, Color(0x1FDCE6EB))
        drawPath(tube, GlassEdge.copy(alpha = 0.55f), style = Stroke(1.2f * dp))
        drawLine(Color.White.copy(alpha = 0.35f), Offset(left + 3f * dp, top + 6f * dp), Offset(left + 3f * dp, bottom - 6f * dp), strokeWidth = 1.5f * dp, cap = StrokeCap.Round)
        // Ticks every 10 hours of 40.
        for (i in 1..3) {
            val y = bottom - (bottom - top - 4f * dp) * (i / 4f)
            drawLine(GlassEdge.copy(alpha = 0.6f), Offset(left + tubeW - 7f * dp, y), Offset(left + tubeW, y), strokeWidth = 1f * dp)
        }
        // Funnel.
        val funnel = Path().apply {
            moveTo(size.width * 0.06f, 2f * dp)
            lineTo(size.width * 0.94f, 2f * dp)
            lineTo(left + tubeW, top)
            lineTo(left, top)
            close()
        }
        drawPath(funnel, Color(0x1FDCE6EB))
        drawPath(funnel, GlassEdge.copy(alpha = 0.55f), style = Stroke(1.2f * dp))
    }
}
