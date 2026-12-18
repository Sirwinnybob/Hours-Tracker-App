package com.example.timecard.ui.timesheet.standard

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.timecard.ui.theme.GalaxyBlue
import com.example.timecard.ui.theme.GalaxyGold
import com.example.timecard.ui.theme.GalaxyGoldHi
import com.example.timecard.ui.theme.GalaxyGreen
import com.example.timecard.ui.theme.GalaxyPanel
import com.example.timecard.ui.theme.GalaxyPanelTop
import com.example.timecard.ui.theme.GalaxySpace
import com.example.timecard.ui.theme.GalaxySpaceTo
import com.example.timecard.ui.theme.GalaxyViolet
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

// ─────────────────────────────────────────────────────────────────────────────────────────────────
// Galaxy's chrome for the standard layout: deep space behind everything (a nebula, drifting stars,
// a ringed planet with a small moon), see-through navy panels with two cut corners, gold corner
// brackets and gold edges on the cuts, a gold line under the header, the "Jump to the weekend"
// card, the day mark and the jump to light speed when a day's hours are met. Colors are in
// GalaxyLook.kt; the snowball's armored ball is in ui/snowball/SnowballStation.kt.
//
// Everything that moves reads the shared Christmas clock (ChristmasChrome.kt) in draw code, so it
// redraws without recomposing and falls asleep 45 s after the last touch like the snow does.
// ─────────────────────────────────────────────────────────────────────────────────────────────────

private val PanelCut = 14.dp
private val GalaxyPanelShape = CutCornerShape(topStart = PanelCut, bottomEnd = PanelCut)

/** Soft gold glow behind the card titles. */
internal val GalaxyTitleGlow = Shadow(color = Color(0x8CFFC64A), offset = Offset.Zero, blurRadius = 12f)

/**
 * A Galaxy panel in place of SectionCard's white card: navy glass, a faint sheen at the top, a thin
 * steel outline, gold on the two cut corners and gold brackets on the other two.
 */
internal fun Modifier.galaxyPanel(look: StandardLook): Modifier = this
    .clip(GalaxyPanelShape)
    .drawWithCache {
        val cut = PanelCut.toPx()
        val w = size.width
        val h = size.height
        val stroke = 1.dp.toPx()
        val half = stroke / 2f
        val outline = Path().apply {
            moveTo(cut, half)
            lineTo(w - half, half)
            lineTo(w - half, h - cut)
            lineTo(w - cut, h - half)
            lineTo(half, h - half)
            lineTo(half, cut)
            close()
        }
        val fill = Brush.verticalGradient(listOf(GalaxyPanelTop.copy(alpha = 0.78f), GalaxyPanel.copy(alpha = 0.74f)))
        val sheen = Brush.verticalGradient(listOf(Color(0x128FB4FF), Color.Transparent), 0f, 36.dp.toPx())
        val arm = 14.dp.toPx()
        val gold = GalaxyGold.copy(alpha = 0.9f)
        val goldDim = GalaxyGold.copy(alpha = 0.55f)
        val bracket = 2.dp.toPx()
        onDrawWithContent {
            drawRect(fill)
            drawRect(sheen)
            drawContent()
            drawPath(outline, look.line.copy(alpha = 0.9f), style = Stroke(stroke))
            // Lit edges on the two cuts.
            drawLine(gold, Offset(half, cut), Offset(cut, half), strokeWidth = stroke * 1.6f, cap = StrokeCap.Round)
            drawLine(gold, Offset(w - half, h - cut), Offset(w - cut, h - half), strokeWidth = stroke * 1.6f, cap = StrokeCap.Round)
            // Brackets on the square corners.
            val b = bracket / 2f
            drawLine(goldDim, Offset(w - arm, b), Offset(w - b, b), strokeWidth = bracket)
            drawLine(goldDim, Offset(w - b, b), Offset(w - b, arm), strokeWidth = bracket)
            drawLine(goldDim, Offset(b, h - arm), Offset(b, h - b), strokeWidth = bracket)
            drawLine(goldDim, Offset(b, h - b), Offset(arm, h - b), strokeWidth = bracket)
        }
    }

// ── Space ───────────────────────────────────────────────────────────────────────────────────────

/** A fixed set of stars in unit space. Three depths drift left at different speeds and wrap. */
private class GalaxyStars(count: Int, seed: Int) {
    val x = FloatArray(count)
    val y = FloatArray(count)
    val depth = IntArray(count)
    val size = FloatArray(count)
    val phase = FloatArray(count)
    val tint = IntArray(count)

    init {
        val r = Random(seed)
        for (i in 0 until count) {
            x[i] = r.nextFloat()
            y[i] = r.nextFloat()
            val d = r.nextFloat()
            depth[i] = if (d < 0.6f) 0 else if (d < 0.88f) 1 else 2
            size[i] = when (depth[i]) { 0 -> 0.5f + r.nextFloat() * 0.5f; 1 -> 0.8f + r.nextFloat() * 0.6f; else -> 1.2f + r.nextFloat() * 0.8f }
            phase[i] = r.nextFloat() * 6.28f
            tint[i] = when { r.nextFloat() < 0.12f -> 1; r.nextFloat() < 0.1f -> 2; else -> 0 }
        }
    }
}

private val StarTints = arrayOf(Color(0xFFF4F7FF), Color(0xFFBFD8FF), Color(0xFFFFE7B8))

/** Unit widths per second, far to near. Slow enough that it reads as a calm drift. */
private val StarDrift = floatArrayOf(0.004f, 0.009f, 0.018f)

private fun DrawScope.drawStars(stars: GalaxyStars, seconds: Float, bright: Int) {
    val dp = 1.dp.toPx()
    for (i in stars.x.indices) {
        val d = stars.depth[i]
        var ux = (stars.x[i] - StarDrift[d] * seconds) % 1f
        if (ux < 0f) ux += 1f
        val twinkle = 0.65f + 0.35f * sin(seconds * (1.3f + d * 0.6f) + stars.phase[i])
        val a = (0.35f + 0.22f * d) * twinkle + 0.1f
        drawCircle(StarTints[stars.tint[i]].copy(alpha = a.coerceIn(0f, 1f)), stars.size[i] * dp, Offset(ux * size.width, stars.y[i] * size.height))
    }
    // A few bright stars with soft cross flares.
    for (i in 0 until bright.coerceAtMost(stars.x.size)) {
        val px = Offset(stars.x[i] * size.width, stars.y[(i * 7) % stars.y.size] * size.height * 0.85f)
        val pulse = 0.7f + 0.3f * sin(seconds * 0.9f + stars.phase[i])
        val len = (5f + 3f * pulse) * dp
        val c = Color.White.copy(alpha = 0.55f * pulse)
        drawCircle(Brush.radialGradient(listOf(Color(0x66BFD8FF), Color.Transparent), px, len * 1.4f), len * 1.4f, px)
        drawLine(c, Offset(px.x - len, px.y), Offset(px.x + len, px.y), strokeWidth = 0.8f * dp)
        drawLine(c, Offset(px.x, px.y - len), Offset(px.x, px.y + len), strokeWidth = 0.8f * dp)
        drawCircle(Color.White.copy(alpha = 0.9f), 1.3f * dp, px)
    }
}

/** Gradient sky, two nebula clouds and the ringed planet with its moon. Still, so it is cached. */
private fun DrawScope.drawSpaceStill(dim: Float = 0f) {
    drawRect(Brush.verticalGradient(listOf(GalaxySpace, GalaxySpaceTo, Color(0xFF070C22))))
    val w = size.width
    val h = size.height
    val big = maxOf(w, h)
    // Nebula: violet high on the left, blue lower right, both very soft.
    drawCircle(Brush.radialGradient(listOf(GalaxyViolet.copy(alpha = 0.20f), Color.Transparent), Offset(w * 0.18f, h * 0.22f), big * 0.45f), big * 0.45f, Offset(w * 0.18f, h * 0.22f))
    drawCircle(Brush.radialGradient(listOf(GalaxyBlue.copy(alpha = 0.13f), Color.Transparent), Offset(w * 0.78f, h * 0.55f), big * 0.42f), big * 0.42f, Offset(w * 0.78f, h * 0.55f))
    drawCircle(Brush.radialGradient(listOf(Color(0x1FFF7AA8), Color.Transparent), Offset(w * 0.45f, h * 0.40f), big * 0.22f), big * 0.22f, Offset(w * 0.45f, h * 0.40f))
    drawPlanet(Offset(w * 0.86f, h * 0.88f), minOf(w, h) * 0.20f)
    if (dim > 0f) drawRect(Color.Black.copy(alpha = dim))
}

private val PlanetRingTilt = -14f

private fun DrawScope.drawPlanet(c: Offset, r: Float) {
    val ringW = r * 3.1f
    val ringH = r * 0.72f
    val ringTopLeft = Offset(c.x - ringW / 2f, c.y - ringH / 2f)
    val ringSize = Size(ringW, ringH)
    val ringBrush = Brush.horizontalGradient(
        listOf(Color(0x00C9B48A), Color(0x99C9B48A), Color(0xCCE8D6A8), Color(0x99C9B48A), Color(0x00C9B48A)),
        ringTopLeft.x, ringTopLeft.x + ringW
    )
    // Back half of the ring, behind the planet.
    rotate(PlanetRingTilt, c) {
        drawArc(ringBrush, 180f, 180f, false, ringTopLeft, ringSize, style = Stroke(r * 0.09f))
        drawArc(ringBrush, 180f, 180f, false, ringTopLeft + Offset(r * 0.12f, r * 0.03f), Size(ringW - r * 0.24f, ringH - r * 0.06f), alpha = 0.5f, style = Stroke(r * 0.04f))
    }
    // Body: warm dusk on the lit upper left, deep blue on the night side, a few soft bands.
    drawCircle(Brush.radialGradient(listOf(Color(0xFF6C5A86), Color(0xFF34305A), Color(0xFF131833), Color(0xFF080B1A)), c + Offset(-r * 0.4f, -r * 0.45f), r * 1.6f), r, c)
    for (k in 0 until 4) {
        val y = c.y - r * 0.5f + k * r * 0.32f
        val halfW = kotlin.math.sqrt((r * r - (y - c.y) * (y - c.y)).coerceAtLeast(0f))
        drawLine(Color(0x1AFFFFFF), Offset(c.x - halfW, y), Offset(c.x + halfW, y + r * 0.04f), strokeWidth = r * 0.06f)
    }
    drawCircle(Brush.radialGradient(listOf(Color.Transparent, Color(0x598FB4FF)), c, r), r, c, style = Stroke(r * 0.03f))
    // Front half of the ring.
    rotate(PlanetRingTilt, c) {
        drawArc(ringBrush, 0f, 180f, false, ringTopLeft, ringSize, style = Stroke(r * 0.09f))
        drawArc(ringBrush, 0f, 180f, false, ringTopLeft + Offset(r * 0.12f, r * 0.03f), Size(ringW - r * 0.24f, ringH - r * 0.06f), alpha = 0.5f, style = Stroke(r * 0.04f))
    }
    // Small moon up and to the left.
    val m = c + Offset(-r * 1.9f, -r * 1.35f)
    val mr = r * 0.16f
    drawCircle(Brush.radialGradient(listOf(Color(0xFFB9C2D6), Color(0xFF5B6680), Color(0xFF1A2036)), m + Offset(-mr * 0.4f, -mr * 0.4f), mr * 1.6f), mr, m)
}

/**
 * Full-screen space behind the header and panels. [clock] is the shared motion clock in seconds;
 * the stars drift and twinkle while it runs and hold still when it sleeps.
 */
@Composable
internal fun GalaxyBackdrop(clock: State<Float>, modifier: Modifier = Modifier) {
    val stars = remember { GalaxyStars(170, seed = 41) }
    Box(modifier.fillMaxSize()) {
        Spacer(Modifier.fillMaxSize().drawWithCache { onDrawBehind { drawSpaceStill() } })
        Canvas(Modifier.fillMaxSize().graphicsLayer {}) { drawStars(stars, clock.value, bright = 12) }
    }
}

/** A popup's space: the same scene, darker and still. */
@Composable
internal fun GalaxyDialogBackdrop(modifier: Modifier) {
    val stars = remember { GalaxyStars(110, seed = 43) }
    Spacer(
        modifier.drawWithCache {
            onDrawBehind {
                drawSpaceStill(dim = 0.35f)
                drawStars(stars, 0f, bright = 5)
            }
        }
    )
}

// ── Header, day mark ────────────────────────────────────────────────────────────────────────────

/** A thin gold line under the header that glows in the middle and fades at both ends. */
@Composable
internal fun GalaxyHeaderTrim() {
    Box(
        Modifier.fillMaxWidth().height(2.dp).drawBehind {
            val line = Brush.horizontalGradient(listOf(Color.Transparent, GalaxyGold.copy(alpha = 0.85f), GalaxyGoldHi, GalaxyGold.copy(alpha = 0.85f), Color.Transparent))
            drawRect(Brush.horizontalGradient(listOf(Color.Transparent, GalaxyGold.copy(alpha = 0.22f), Color.Transparent)), Offset(0f, -3.dp.toPx()), Size(size.width, size.height + 6.dp.toPx()))
            drawRect(line, Offset(0f, size.height / 2f - 0.5.dp.toPx()), Size(size.width, 1.dp.toPx()))
        }
    )
}

/** On a day tile whose target is met: a small green four-point star with a glow. */
@Composable
internal fun GalaxyDayMark() {
    Canvas(Modifier.size(16.dp)) {
        val c = center
        val r = size.minDimension / 2f
        drawCircle(Brush.radialGradient(listOf(GalaxyGreen.copy(alpha = 0.45f), Color.Transparent), c, r), r, c)
        drawPath(fourPointStar(c, r * 0.95f, r * 0.28f), GalaxyGreen)
        drawCircle(Color.White.copy(alpha = 0.9f), r * 0.14f, c)
    }
}

private fun fourPointStar(c: Offset, outer: Float, inner: Float): Path = Path().apply {
    for (i in 0 until 8) {
        val a = -PI / 2 + i * PI / 4
        val rr = if (i % 2 == 0) outer else inner
        val p = Offset(c.x + cos(a).toFloat() * rr, c.y + sin(a).toFloat() * rr)
        if (i == 0) moveTo(p.x, p.y) else lineTo(p.x, p.y)
    }
    close()
}

// ── Jump to the weekend ─────────────────────────────────────────────────────────────────────────

/** The week's hours charge the jump: streaks of light, "8.25 hours to go", "79% charged", 10 cells. */
@Composable
internal fun JumpToWeekendCard(look: StandardLook, weekTotal: Double, modifier: Modifier = Modifier) {
    val words = jumpWords(weekTotal)
    SectionCard(look, modifier) {
        SectionTitle(look, "Jump to the weekend")
        JumpArt(words.fill, Modifier.fillMaxWidth().height(64.dp))
        Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(words.line, color = look.text, fontWeight = FontWeight.Bold, fontSize = 18.sp, maxLines = 1, modifier = Modifier.weight(1f))
            Text(words.charged, color = look.title ?: look.primary, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, maxLines = 1)
        }
        ChargeCells(words.fill, look)
    }
}

/** Lines of light rushing out from a point; more and longer as the charge fills. */
@Composable
private fun JumpArt(fill: Float, modifier: Modifier) {
    Canvas(modifier.clip(CutCornerShape(topStart = 8.dp, bottomEnd = 8.dp))) {
        drawRect(Brush.verticalGradient(listOf(Color(0xFF060A18), Color(0xFF0B1330))))
        val c = Offset(size.width * 0.5f, size.height * 0.5f)
        val reach = size.width * 0.75f
        val rnd = Random(7)
        val count = 46
        val dp = 1.dp.toPx()
        for (i in 0 until count) {
            val a = rnd.nextFloat() * 2f * PI.toFloat()
            val start = 0.06f + rnd.nextFloat() * 0.25f
            val len = (0.12f + rnd.nextFloat() * 0.5f) * (0.25f + 0.75f * fill)
            val lit = rnd.nextFloat() < 0.25f + 0.75f * fill
            if (!lit) continue
            val dir = Offset(cos(a), sin(a) * 0.55f)
            val p0 = c + dir * (reach * start)
            val p1 = c + dir * (reach * (start + len))
            val tint = if (rnd.nextFloat() < 0.3f) GalaxyBlue else Color.White
            drawLine(
                Brush.linearGradient(listOf(tint.copy(alpha = 0f), tint.copy(alpha = 0.35f + 0.5f * fill)), p0, p1),
                p0, p1, strokeWidth = (0.7f + rnd.nextFloat() * 1.1f) * dp, cap = StrokeCap.Round
            )
        }
        val glow = 10f * dp + 16f * dp * fill
        drawCircle(Brush.radialGradient(listOf(GalaxyGoldHi.copy(alpha = 0.5f + 0.4f * fill), Color.Transparent), c, glow), glow, c)
        drawCircle(Color.White.copy(alpha = 0.85f), 2.2f * dp, c)
    }
}

/** Ten charge cells; the ones that are charged glow gold. */
@Composable
private fun ChargeCells(fill: Float, look: StandardLook) {
    val lit = (fill * 10f + 0.0001f).toInt().coerceIn(0, 10)
    Row(Modifier.fillMaxWidth().height(10.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        for (i in 0 until 10) {
            val on = i < lit
            Box(
                Modifier.weight(1f).fillMaxSize().clip(CutCornerShape(topStart = 3.dp, bottomEnd = 3.dp)).drawBehind {
                    if (on) drawRect(Brush.verticalGradient(listOf(GalaxyGoldHi, GalaxyGold)))
                    else drawRect(look.line)
                }
            )
        }
    }
}

// ── Jump to light speed ─────────────────────────────────────────────────────────────────────────

private const val LIGHT_SPEED_MS = 1_300L

private class SpeedLines(count: Int, seed: Int) {
    val angle = FloatArray(count)
    val start = FloatArray(count)
    val speed = FloatArray(count)
    val width = FloatArray(count)
    val blue = BooleanArray(count)

    init {
        val r = Random(seed)
        for (i in 0 until count) {
            angle[i] = r.nextFloat() * 2f * PI.toFloat()
            start[i] = 0.02f + r.nextFloat() * 0.3f
            speed[i] = 0.7f + r.nextFloat() * 0.9f
            width[i] = 0.8f + r.nextFloat() * 1.6f
            blue[i] = r.nextFloat() < 0.35f
        }
    }
}

/**
 * When a day's hours reach the target ([ChristmasEffects.burst]): the stars stretch into lines that
 * rush out from the middle, with a soft flash at the start. Draws nothing the rest of the time.
 */
@Composable
internal fun GalaxyEffectsLayer(fx: ChristmasEffects, modifier: Modifier = Modifier) {
    val jump = remember { mutableFloatStateOf(1f) }
    val burstCount = fx.burstCount
    LaunchedEffect(burstCount) { if (burstCount > 0) playCapped(jump, LIGHT_SPEED_MS) }
    val lines = remember { SpeedLines(90, seed = 47) }
    Canvas(modifier.fillMaxSize().graphicsLayer {}) {
        val p = jump.floatValue
        if (p < 1f) drawLightSpeed(lines, p)
    }
}

private fun DrawScope.drawLightSpeed(l: SpeedLines, p: Float) {
    val c = Offset(size.width / 2f, size.height * 0.4f)
    val reach = maxOf(size.width, size.height) * 0.9f
    val dp = 1.dp.toPx()
    // Fade in fast, hold, fade out.
    val alpha = when {
        p < 0.12f -> p / 0.12f
        p > 0.7f -> (1f - p) / 0.3f
        else -> 1f
    }
    // Lines speed up: ease in.
    val t = p * p
    drawRect(Color(0xFF020512).copy(alpha = 0.35f * alpha))
    for (i in l.angle.indices) {
        val dir = Offset(cos(l.angle[i]), sin(l.angle[i]))
        val head = l.start[i] + t * l.speed[i]
        val tail = l.start[i] + (t * l.speed[i]) * 0.25f
        val p0 = c + dir * (reach * tail)
        val p1 = c + dir * (reach * head)
        val tint = if (l.blue[i]) Color(0xFF9EDCFF) else Color.White
        drawLine(
            Brush.linearGradient(listOf(tint.copy(alpha = 0f), tint.copy(alpha = 0.9f * alpha)), p0, p1),
            p0, p1, strokeWidth = l.width[i] * dp, cap = StrokeCap.Round
        )
    }
    // A soft white-blue flash at the start of the jump.
    if (p < 0.3f) {
        val f = (1f - p / 0.3f)
        val r = reach * (0.2f + 0.6f * p)
        drawCircle(Brush.radialGradient(listOf(Color(0xFFDDF0FF).copy(alpha = 0.55f * f), Color.Transparent), c, r), r, c)
    }
}
