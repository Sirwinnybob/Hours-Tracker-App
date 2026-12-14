package com.example.timecard.ui.snowball

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.rotateRad
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.timecard.domain.snowball.CannonScript
import com.example.timecard.domain.snowball.CannonScript.DIR
import com.example.timecard.domain.snowball.CannonScript.Eyes
import com.example.timecard.domain.snowball.CannonScript.G
import com.example.timecard.domain.snowball.CannonScript.L_BREECH
import com.example.timecard.domain.snowball.CannonScript.L_MUZZLE
import com.example.timecard.domain.snowball.CannonScript.MUZZLE
import com.example.timecard.domain.snowball.CannonScript.NRM
import com.example.timecard.domain.snowball.CannonScript.PIVOT
import com.example.timecard.domain.snowball.CannonScript.V2
import com.example.timecard.ui.theme.OutfitFontFamily
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

/**
 * The snowball send: an elf loads the snowball into a Christmas cannon, the fuse catches, it runs and hides
 * behind a present with its ears plugged, BOOM, the snowball flies off the top of the screen, and the elf
 * hops onto the present to cheer. About six seconds at the shop tablets' 0.5x animation scale;
 * a tap anywhere skips to the end. [onFinished] runs once.
 *
 * The throw itself (writing the snowball, taking the KK) has already happened when this starts.
 */
@Composable
fun SnowballCannonSend(
    targetName: String,
    upperCase: Boolean,
    onFinished: () -> Unit,
    modifier: Modifier = Modifier,
    fontFamily: FontFamily? = OutfitFontFamily
) {
    val finish by rememberUpdatedState(onFinished)
    var done by remember { mutableStateOf(false) }
    fun end() {
        if (!done) {
            done = true
            finish()
        }
    }
    val clock = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        clock.animateTo(CannonScript.DURATION, tween(CannonScript.PLAYBACK_DURATION_MS, easing = LinearEasing))
        end()
    }
    val texts = rememberCannonTexts(targetName, fontFamily)
    val flakes = remember { snowFlakes() }
    val f = CannonScript.frame(clock.value)
    val vis = f.sceneIn * (1 - f.sceneOut)
    fun up(s: String) = if (upperCase) s.uppercase() else s

    Box(
        modifier
            .fillMaxSize()
            .clickable(remember { MutableInteractionSource() }, null) { end() }
    ) {
        Canvas(Modifier.fillMaxSize()) { drawCannonScene(f, texts, flakes) }
        val name = shortName(targetName)
        Box(
            Modifier
                .align(Alignment.TopCenter)
                .safeDrawingPadding()
                .padding(top = 32.dp)
                .alpha(vis)
        ) {
            CannonLabel(up("Loading a snowball for $name"), fontFamily, Modifier.alpha(1 - CannonScript.seg(f.sent, 0f, 0.01f)))
            if (f.sent > 0f) CannonLabel(up("Snowball sent to $name!"), fontFamily, Modifier.alpha(f.sent).padding(top = (10 * (1 - f.sent)).dp))
        }
    }
}

@Composable
private fun CannonLabel(text: String, fontFamily: FontFamily?, modifier: Modifier) {
    Row(
        modifier
            .background(Color(0xFF13202B).copy(alpha = 0.9f), RoundedCornerShape(50))
            .padding(horizontal = 18.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Canvas(Modifier.size(22.dp)) { drawSnowballIcon(center, size.minDimension / 2f) }
        Spacer(Modifier.size(10.dp))
        Text(text, color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.SemiBold, fontFamily = fontFamily)
    }
}

private fun shortName(name: String): String = name.trim().split(' ').firstOrNull()?.ifBlank { null } ?: name

// ---------------------------------------------------------------- text, measured once at design size

private class CannonTexts(
    val boom: TextLayoutResult,
    val bang: TextLayoutResult,
    val fizz: List<TextLayoutResult>,
    val tag: TextLayoutResult
)

@Composable
private fun rememberCannonTexts(targetName: String, fontFamily: FontFamily?): CannonTexts {
    val measurer = rememberTextMeasurer()
    val density = LocalDensity.current
    return remember(targetName, density, fontFamily) { measureCannonTexts(measurer, density, targetName, fontFamily) }
}

/** Font sizes are in design units: the canvas is scaled, so measure at 1 px per unit. */
private fun measureCannonTexts(m: TextMeasurer, d: Density, targetName: String, fontFamily: FontFamily?): CannonTexts {
    fun style(px: Float, weight: FontWeight, color: Color) =
        TextStyle(fontSize = with(d) { px.toSp() }, fontWeight = weight, color = color, fontFamily = fontFamily)
    val tagName = shortName(targetName).uppercase().take(7)
    return CannonTexts(
        boom = m.measure("BOOM!", style(74f, FontWeight.Black, Color(0xFFFFD54A))),
        bang = m.measure("!", style(36f, FontWeight.Black, Color(0xFFC62828))),
        fizz = (0 until 3).map { m.measure("tsss", style(16f + 4f * it, FontWeight.Bold, Color(0xFFFFE082))) },
        tag = m.measure(tagName, style(15f, FontWeight.ExtraBold, Color(0xFFC62828)))
    )
}

// ---------------------------------------------------------------- the scene

private class Flake(val x: Float, val y: Float, val r: Float, val v: Float)

private fun snowFlakes(): List<Flake> = List(70) { i ->
    Flake(Random(i).nextFloat(), Random(i + 999).nextFloat(), 1.5f + (i % 4), 18f + (i * 7) % 30)
}

private val INK = Color(0xFF1B1F24)
private val ELF_GREEN = Color(0xFF2E7D32)
private val GOLD = Color(0xFFE8C873)
private val RED = Color(0xFFC62828)

private fun o(v: V2) = Offset(v.x, v.y)

private fun DrawScope.drawCannonScene(f: CannonScript.Frame, texts: CannonTexts, flakes: List<Flake>) {
    val vis = f.sceneIn * (1 - f.sceneOut)
    if (vis <= 0f) return
    val w = size.width
    val h = size.height
    // design units -> px: fit an 800 x 900 area, keep the ground near the bottom
    val s = min(w / 800f, h / 900f)

    drawRect(Brush.verticalGradient(listOf(Color(0xFF08122A).copy(alpha = 0.55f * vis), Color(0xFF0E2245).copy(alpha = 0.80f * vis))))
    for ((i, fl) in flakes.withIndex()) {
        val yy = ((fl.y * h + f.t * fl.v * 2.2f * s) % (h + 20f)) - 10f
        val xx = fl.x * w + sin(f.t * 1.3f + i) * 10f * s
        drawCircle(Color.White.copy(alpha = 0.75f * vis), fl.r * s, Offset(xx, yy))
    }

    val slide = (1 - f.sceneIn) * 360f * s + f.sceneOut * 380f * s
    withTransform({
        translate(
            left = w / 2f + (CannonScript.SCALE_X - 400f) * s + f.shake.x * s,
            top = h - 230f * s + slide + f.shake.y * s
        )
        scale(CannonScript.SCALE * s, CannonScript.SCALE * s, pivot = Offset.Zero)
        translate(-CannonScript.SCALE_X, -G)
    }) {
        drawGround()
        drawPine(92f, G - 18f, 150f)
        drawPine(175f, G - 8f, 96f)

        val ball = f.ball
        if (ball != null && f.ballBehindBarrel) drawSnowballIcon(o(ball), 18f)
        drawCannon(f)
        f.sinceDrop?.let { sd ->
            if (sd < 0.47f) drawPuffs(CannonScript.puffs(sd, MUZZLE, DIR, 7, 7, 0.45f, 160f, 14f), Color.White, 0.8f)
        }
        f.sinceBoom?.let { ft ->
            if (ft < 0.22f) {
                val k = ft / 0.22f
                drawCircle(
                    Brush.radialGradient(
                        listOf(Color.White.copy(alpha = 1 - k), Color(0xFFFFE9A8).copy(alpha = 0.8f * (1 - k)), Color(0x00FFB300)),
                        center = o(MUZZLE), radius = 170f * (0.6f + 0.6f * k)
                    ),
                    radius = 200f, center = o(MUZZLE)
                )
            }
            drawPuffs(CannonScript.puffs(ft, MUZZLE, DIR, 22, 11, 1.25f, 620f, 52f), Color.White, 0.9f)
            drawPuffs(CannonScript.puffs(ft, MUZZLE, V2(DIR.x * -0.2f, -1f), 10, 12, 1.4f, 260f, 40f), Color(0xFFE8EEF3), 0.8f)
            drawPuffs(CannonScript.puffs(ft, V2(PIVOT.x - 40f, G - 6f), V2(-1f, -0.3f), 8, 13, 0.8f, 300f, 22f), Color.White, 0.8f)
        }
        if (ball != null && !f.ballBehindBarrel) drawSnowballIcon(o(ball), 18f)

        if (f.onTop) {
            drawPresent(texts.tag)
            drawElf(f)
        } else {
            drawElf(f)
            drawPresent(texts.tag)
        }

        if (f.surpriseAlpha > 0f) {
            val k = CannonScript.easeOut(f.surprise)
            val a = f.surpriseAlpha
            translate(CannonScript.X_LOAD - 34f, G - 248f) {
                scale(0.5f + 0.5f * k, 0.5f + 0.5f * k, pivot = Offset.Zero) {
                    drawCircle(Color.White.copy(alpha = a), 24f, Offset.Zero)
                    drawCircle(RED.copy(alpha = a), 24f, Offset.Zero, style = Stroke(4f))
                    val b = texts.bang
                    drawText(b, topLeft = Offset(-b.size.width / 2f, 13f - b.firstBaseline), alpha = a)
                }
            }
        }
        if (f.t > CannonScript.BOOM - 0.85f && f.t < CannonScript.BOOM) {
            for (i in 0 until 3) {
                val k = ((f.t * 2.2f) + i / 3f) % 1f
                val l = texts.fizz[i]
                drawText(l, topLeft = Offset(250f + i * 18f - l.size.width / 2f, G - 130f - k * 50f - l.firstBaseline), alpha = 0.8f * (1 - k))
            }
        }

        f.sinceBoom?.let { ft ->
            drawShot(ft)
            drawBoom(texts.boom, ft, 1 - CannonScript.seg(ft, 0.75f, 1f))
        }
    }
    f.sinceBoom?.let { ft ->
        if (ft < 0.12f) drawRect(Color.White.copy(alpha = 0.35f * (1 - ft / 0.12f)))
    }
}

private fun DrawScope.drawPuffs(puffs: List<CannonScript.Puff>, color: Color, alpha: Float) {
    for (p in puffs) {
        drawCircle(Color(0xFF9FB6C9).copy(alpha = (alpha * 0.35f * p.alpha).coerceIn(0f, 1f)), p.radius, Offset(p.pos.x + 3f, p.pos.y + 5f))
        drawCircle(color.copy(alpha = (alpha * p.alpha).coerceIn(0f, 1f)), p.radius, o(p.pos))
    }
}

private fun DrawScope.drawGround() {
    val c = CannonScript.GROUND_CURVES
    fun path(dy: Float) = Path().apply {
        moveTo(-3000f, c[0][0].y + dy)
        lineTo(c[0][0].x, c[0][0].y + dy)
        for (b in c) cubicTo(b[1].x, b[1].y + dy, b[2].x, b[2].y + dy, b[3].x, b[3].y + dy)
        lineTo(CannonScript.W + 3000f, c[1][3].y + dy)
        lineTo(CannonScript.W + 3000f, G + 3000f)
        lineTo(-3000f, G + 3000f)
        close()
    }
    drawPath(path(0f), Color(0xFFEAF2F8))
    drawPath(path(18f), Color(0xFFD3E2EE))
    drawPath(path(78f), Color(0xFFC5D6E4).copy(alpha = 0.7f))
}

private fun DrawScope.drawPine(x: Float, base: Float, hgt: Float) {
    for (i in 0 until 3) {
        val w = hgt * (0.45f - i * 0.1f)
        val top = base - hgt * (0.45f + i * 0.27f)
        drawPath(Path().apply {
            moveTo(x, top - hgt * 0.2f)
            lineTo(x + w, base - hgt * (0.08f + i * 0.27f))
            lineTo(x - w, base - hgt * (0.08f + i * 0.27f))
            close()
        }, Color(0xFF2E6B47))
        drawPath(Path().apply {
            moveTo(x, top - hgt * 0.2f)
            lineTo(x + w * 0.35f, top - hgt * 0.06f)
            lineTo(x - w * 0.35f, top - hgt * 0.06f)
            close()
        }, Color.White.copy(alpha = 0.95f))
    }
    drawRect(Color(0xFF5D4037), Offset(x - 6f, base - hgt * 0.08f), Size(12f, hgt * 0.08f + 4f))
    drawCircle(GOLD, 7f, Offset(x, base - hgt * 1.12f))
}

private fun DrawScope.drawPresent(tag: TextLayoutResult) {
    val l = CannonScript.PRESENT_LEFT
    val r = CannonScript.PRESENT_RIGHT
    val top = G - CannonScript.PRESENT_HEIGHT
    val cx = (l + r) / 2f
    drawRect(Color(0xFF0A1A2A).copy(alpha = 0.25f), Offset(l + 5f, top + 6f), Size(r - l, G + 2f - top))
    drawRect(RED, Offset(l, top), Size(r - l, G + 2f - top))
    drawRect(Color(0xFFA31F1F), Offset(l, top), Size(r - l, 16f))
    drawRect(GOLD, Offset(cx - 8f, top), Size(16f, G + 2f - top))
    drawRect(GOLD, Offset(l, G - 66f), Size(r - l, 14f))
    for (sgn in intArrayOf(-1, 1)) {
        val loop = Path().apply {
            moveTo(cx, top)
            cubicTo(cx + 46f * sgn, top - 44f, cx + 52f * sgn, top + 6f, cx, top)
        }
        drawPath(loop, GOLD)
        drawPath(loop, Color(0xFFB8952F), style = Stroke(2f))
    }
    drawCircle(Color(0xFFD4AF37), 9f, Offset(cx, top - 1f))
    // name tag
    val tw = max(44f, tag.size.width + 12f)
    drawRoundRect(Color.White, Offset(l + 10f, G - 40f), Size(tw, 26f), CornerRadius(4f))
    drawText(tag, topLeft = Offset(l + 10f + (tw - tag.size.width) / 2f, G - 21f - tag.firstBaseline))
}

private fun DrawScope.drawWheel(x: Float, y: Float, r: Float, dark: Boolean, spin: Float) {
    val rim = if (dark) Color(0xFF8E1E24) else RED
    drawCircle(Color(0xFF0A1A2A).copy(alpha = 0.18f), r + 3f, Offset(x + 3f, y + 5f))
    drawCircle(rim, r, Offset(x, y), style = Stroke(9f))
    drawCircle((if (dark) Color(0xFFB8B2A4) else Color(0xFFF4F1E8)).copy(alpha = 0.9f), r - 6f, Offset(x, y), style = Stroke(2f))
    val spoke = if (dark) Color(0xFF4A2B15) else Color(0xFF6B3E1F)
    for (i in 0 until 8) {
        val a = spin + i * PI.toFloat() / 4f
        drawLine(spoke, Offset(x, y), Offset(x + cos(a) * (r - 5f), y + sin(a) * (r - 5f)), 5f, StrokeCap.Round)
    }
    drawCircle(if (dark) Color(0xFFB09650) else GOLD, 9f, Offset(x, y))
    drawCircle(Color(0xFF7A5A12), 4f, Offset(x, y))
}

private fun DrawScope.drawCannon(f: CannonScript.Frame) {
    val wx = PIVOT.x - f.recoil * 0.55f
    drawWheel(wx - 18f, G - 44f, 44f, dark = true, spin = -f.recoil * 0.04f)
    val trail = Path().apply {
        moveTo(wx + 26f, G - 60f)
        lineTo(wx - 120f, G - 6f)
        lineTo(wx - 126f, G + 2f)
        lineTo(wx - 100f, G + 2f)
        lineTo(wx + 34f, G - 40f)
        close()
    }
    drawPath(trail, Color(0xFF6B3E1F))
    drawPath(trail, Color(0xFF4A2B15), style = Stroke(3f, join = StrokeJoin.Round))

    withTransform({
        translate(PIVOT.x - f.recoil * DIR.x, PIVOT.y - f.recoil * DIR.y)
        rotateRad(-(CannonScript.ANGLE + f.wobble), pivot = Offset.Zero)
        scale(1f, 1f + 0.06f * f.swell, pivot = Offset.Zero)
    }) {
        val iron = Brush.verticalGradient(
            0f to Color(0xFF56606B), 0.45f to Color(0xFF2C333B), 1f to Color(0xFF171B20),
            startY = -36f, endY = 36f
        )
        drawCircle(iron, 36f, Offset(L_BREECH, 0f))
        drawCircle(Color(0xFF2C333B), 11f, Offset(L_BREECH - 38f, 0f))
        drawPath(Path().apply {
            moveTo(L_BREECH, -36f)
            lineTo(L_MUZZLE - 12f, -27f)
            lineTo(L_MUZZLE - 12f, 27f)
            lineTo(L_BREECH, 36f)
            close()
        }, iron)
        drawRoundRect(iron, Offset(L_MUZZLE - 16f, -33f), Size(16f, 66f), CornerRadius(6f))
        drawRect(Color(0xFF0B0D10), Offset(L_MUZZLE - 3f, -24f), Size(4f, 48f))
        drawLine(Color(0xFF9AA6B2).copy(alpha = 0.45f), Offset(L_BREECH + 6f, -24f), Offset(L_MUZZLE - 20f, -18f), 4f, StrokeCap.Round)
        for (bx in floatArrayOf(L_BREECH + 22f, 96f)) {
            val hh = 36f - (bx - L_BREECH) * 9f / (L_MUZZLE - 12f - L_BREECH) + 1f
            drawRect(GOLD, Offset(bx - 6f, -hh), Size(12f, 2 * hh))
            drawRect(Color(0xFFFFF1C2).copy(alpha = 0.7f), Offset(bx - 6f, -hh), Size(4f, 2 * hh))
        }
        // holly on the front band
        val hx = 96f
        for (sgn in intArrayOf(-1, 1)) {
            val leaf = Path().apply {
                moveTo(hx, -33f)
                quadraticTo(hx + 18f * sgn, -54f, hx + 34f * sgn, -42f)
                quadraticTo(hx + 16f * sgn, -30f, hx, -33f)
            }
            drawPath(leaf, ELF_GREEN)
            drawPath(leaf, Color(0xFF1B5E20), style = Stroke(2f))
        }
        for ((bx, by) in listOf(hx - 5f to -36f, hx + 5f to -37f, hx to -43f)) {
            drawCircle(Color(0xFFD32F2F), 5.5f, Offset(bx, by))
            drawCircle(Color.White.copy(alpha = 0.7f), 1.8f, Offset(bx - 1.5f, by - 1.5f))
        }
        // red bow on the back band
        val bx = L_BREECH + 22f
        for (sgn in intArrayOf(-1, 1)) {
            drawPath(Path().apply {
                moveTo(bx, 34f)
                cubicTo(bx + 30f * sgn, 52f, bx + 30f * sgn, 22f, bx, 34f)
            }, Color(0xFFD32F2F))
        }
        drawLine(Color(0xFFD32F2F), Offset(bx, 36f), Offset(bx - 10f, 62f), 6f, StrokeCap.Round)
        drawLine(Color(0xFFD32F2F), Offset(bx, 36f), Offset(bx + 10f, 60f), 6f, StrokeCap.Round)
        drawCircle(Color(0xFFB71C1C), 6f, Offset(bx, 35f))
        // fuse
        f.fuseBurn?.let { burn -> drawFuse(burn, f.t) }
    }
    drawWheel(wx, G - 40f, 44f, dark = false, spin = -f.recoil * 0.04f)
}

private fun DrawScope.drawFuse(burn: Float, t: Float) {
    val pts = CannonScript.fusePoints(burn)
    drawPath(Path().apply {
        moveTo(pts[0].x, pts[0].y)
        for (q in pts.drop(1)) lineTo(q.x, q.y)
    }, Color(0xFF5D4037), style = Stroke(4f, cap = StrokeCap.Round, join = StrokeJoin.Round))
    if (burn <= 0f || burn >= 1f) return
    val e = o(pts.last())
    val flick = 0.7f + 0.3f * sin(t * 61f) * sin(t * 23f)
    drawCircle(Brush.radialGradient(listOf(Color(0x99FFB300), Color(0x00FFB300)), center = e, radius = 18f * flick), 18f * flick, e)
    drawCircle(Color(0xFFFFE082), 7f * flick, e)
    drawCircle(Color.White, 3.5f, e)
    val rnd = Random((t * 30).toInt())
    repeat(7) {
        val a = rnd.nextFloat() * 2f * PI.toFloat()
        val d = 6f + rnd.nextFloat() * 18f
        drawLine(
            Color(0xFFFFD54F).copy(alpha = 0.9f),
            Offset(e.x + cos(a) * d * 0.4f, e.y + sin(a) * d * 0.4f), Offset(e.x + cos(a) * d, e.y + sin(a) * d),
            2f, StrokeCap.Round
        )
    }
}

private fun DrawScope.drawShot(ft: Float) {
    for (j in 12 downTo 0) {
        val tt = ft - j * 0.012f
        if (tt < 0f) continue
        val p = CannonScript.shotBall(tt) ?: continue
        if (j == 0) {
            val r = 22f - 6f * (tt / 0.45f).coerceIn(0f, 1f)
            for (sx in -1..1) {
                val ox = NRM.x * sx * 10f
                val oy = NRM.y * sx * 10f
                drawLine(
                    Color.White.copy(alpha = 0.7f),
                    Offset(p.x - DIR.x * 30f + ox, p.y - DIR.y * 30f + oy), Offset(p.x - DIR.x * 110f + ox, p.y - DIR.y * 110f + oy),
                    3f, StrokeCap.Round
                )
            }
            drawSnowballIcon(o(p), r)
        } else {
            val k = 1 - j / 13f
            drawCircle(Color.White.copy(alpha = 0.75f * k), 10f * k + 2f, o(p))
            drawCircle(Color(0xFF9EC3E0).copy(alpha = 0.3f * k), 14f * k + 2f, o(p))
        }
    }
}

private fun DrawScope.drawBoom(boom: TextLayoutResult, ft: Float, a: Float) {
    if (a <= 0f) return
    val sc = 0.4f + 0.85f * CannonScript.easeOut(ft / 0.5f) - 0.25f * CannonScript.ease(CannonScript.seg(ft, 0.5f, 1f))
    withTransform({
        translate(MUZZLE.x - 120f, MUZZLE.y - 120f)
        rotate(-10f, pivot = Offset.Zero)
        scale(sc, sc, pivot = Offset.Zero)
    }) {
        val burst = Path().apply {
            for (i in 0 until 24) {
                val r = if (i % 2 == 0) 120f else 78f
                val ang = i * PI.toFloat() / 12f
                val x = cos(ang) * r * 1.25f
                val y = sin(ang) * r * 0.8f
                if (i == 0) moveTo(x, y) else lineTo(x, y)
            }
            close()
        }
        drawPath(burst, Color(0xFFFFF3B0).copy(alpha = 0.9f * a))
        drawPath(burst, Color(0xFFE8A317).copy(alpha = 0.9f * a), style = Stroke(4f, join = StrokeJoin.Round))
        val tl = Offset(-boom.size.width / 2f, 26f - boom.firstBaseline)
        drawText(boom, color = Color(0xFFB71C1C), topLeft = tl + Offset(4f, 4f), alpha = a)
        drawText(boom, color = Color(0xFF3B1F0E), topLeft = tl, alpha = a, drawStyle = Stroke(12f, join = StrokeJoin.Round))
        drawText(boom, topLeft = tl, alpha = a)
    }
}

// ---------------------------------------------------------------- the elf

private fun DrawScope.drawElf(f: CannonScript.Frame) {
    val j = f.joints
    val fc = f.facing.toFloat()
    val back = -fc
    fun line(a: V2, b: V2) = drawLine(INK, o(a), o(b), 7f, StrokeCap.Round)

    // legs and curly-toed boots
    for ((k, ft) in listOf(j.lKnee to j.lFoot, j.rKnee to j.rFoot)) {
        line(j.hip, k)
        line(k, ft)
        val bx = ft.x
        val by = ft.y
        val left = if (f.facing > 0) bx - 9f else bx - 15f
        drawRoundRect(ELF_GREEN, Offset(left, by - 13f), Size(24f, 15f), CornerRadius(6f))
        val tip = bx + fc * 15f
        drawLine(ELF_GREEN, Offset(tip, by - 4f), Offset(tip + fc * 9f, by - 13f), 5f, StrokeCap.Round)
        drawCircle(GOLD, 3.5f, Offset(tip + fc * 10f, by - 15f))
    }
    // body and vest with a belt
    line(j.hip, j.neck)
    val n = j.neck
    val hp = j.hip
    drawPath(Path().apply {
        moveTo(n.x - 13f, n.y + 8f)
        lineTo(n.x + 13f, n.y + 8f)
        lineTo(hp.x + 15f, hp.y + 4f)
        lineTo(hp.x - 15f, hp.y + 4f)
        close()
    }, ELF_GREEN)
    val mx = CannonScript.lerp(n.x, hp.x, 0.72f)
    val my = CannonScript.lerp(n.y, hp.y, 0.72f)
    drawRect(INK, Offset(mx - 15f, my - 4f), Size(30f, 8f))
    drawRect(GOLD, Offset(mx - 5f, my - 5f), Size(10f, 10f))
    // striped scarf: two tails blowing behind and the wrap
    val scarf = Color.White
    for ((ln, ph) in listOf(44f to 0f, 36f to 1.3f)) {
        val pts = (1..8).map { i ->
            val k = i / 8f
            val wave = sin(f.t * 14f + k * 5f + ph) * 7f * f.scarfWind * k
            Offset(n.x + back * ln * k * (0.35f + 0.65f * f.scarfWind), n.y + 4f + ln * k * (1 - f.scarfWind * 0.85f) + wave)
        }
        drawPath(Path().apply {
            moveTo(n.x + back * 4f, n.y + 4f)
            for (q in pts) lineTo(q.x, q.y)
        }, scarf, style = Stroke(9f, cap = StrokeCap.Round, join = StrokeJoin.Round))
        for (i in intArrayOf(2, 4, 6)) drawCircle(RED, 3f, pts[i])
    }
    drawRoundRect(scarf, Offset(n.x - 15f, n.y - 5f), Size(30f, 12f), CornerRadius(6f))
    for (sx in floatArrayOf(-8f, 0f, 8f)) drawRect(RED.copy(alpha = 0.9f), Offset(n.x + sx - 2f, n.y - 5f), Size(4f, 12f))
    // arms
    line(j.shoulder, j.lElbow); line(j.lElbow, j.lHand)
    line(j.shoulder, j.rElbow); line(j.rElbow, j.rHand)
    // head and face
    val hc = o(j.head)
    drawCircle(Color.White, 21f, hc)
    drawCircle(INK, 21f, hc, style = Stroke(5f))
    val ex = hc.x + fc * 7f
    val hy = hc.y
    val thin = { wd: Float -> Stroke(wd, cap = StrokeCap.Round, join = StrokeJoin.Round) }
    when (f.eyes) {
        Eyes.Open -> {
            drawCircle(INK, 3.2f, Offset(ex - 6f, hy - 2f))
            drawCircle(INK, 3.2f, Offset(ex + 6f, hy - 2f))
            drawPath(Path().apply { moveTo(ex - 7f, hy + 7f); quadraticTo(ex, hy + 13f, ex + 7f, hy + 7f) }, INK, style = thin(2.6f))
        }
        Eyes.Wide -> {
            for (sx in floatArrayOf(-6f, 6f)) {
                drawCircle(INK, 4.6f, Offset(ex + sx, hy - 3f), style = Stroke(2.2f))
                drawCircle(INK, 1.8f, Offset(ex + sx, hy - 3f))
            }
            drawCircle(INK, 4f, Offset(ex, hy + 10f), style = Stroke(2.4f))
        }
        Eyes.Squeeze -> {
            drawPath(Path().apply { moveTo(ex - 10f, hy - 6f); lineTo(ex - 4f, hy - 2f); lineTo(ex - 10f, hy + 1f) }, INK, style = thin(2.4f))
            drawPath(Path().apply { moveTo(ex + 10f, hy - 6f); lineTo(ex + 4f, hy - 2f); lineTo(ex + 10f, hy + 1f) }, INK, style = thin(2.4f))
            drawLine(INK, Offset(ex - 7f, hy + 9f), Offset(ex + 7f, hy + 9f), 2.6f, StrokeCap.Round)
        }
        Eyes.Happy -> {
            for (sx in floatArrayOf(-6f, 6f)) {
                drawPath(Path().apply { moveTo(ex + sx - 4f, hy - 1f); quadraticTo(ex + sx, hy - 7f, ex + sx + 4f, hy - 1f) }, INK, style = thin(2.6f))
            }
            drawPath(Path().apply { moveTo(ex - 8f, hy + 5f); quadraticTo(ex, hy + 16f, ex + 8f, hy + 5f); close() }, INK)
        }
    }
    drawCircle(Color(0xFFF48FB1).copy(alpha = 0.6f), 4f, Offset(ex + fc * 9f, hy + 5f))
    // elf hat with a bell, and a red zigzag brim
    val flop = sin(f.t * 9f) * 3f * f.scarfWind
    withTransform({
        translate(hc.x, hy - f.hatPop * 26f)
        rotateRad(-fc * f.hatPop * 0.4f, pivot = Offset.Zero)
    }) {
        drawPath(Path().apply {
            moveTo(-21f, -10f)
            cubicTo(-10f, -50f, back * 22f, -66f, back * 46f + flop, -52f)
            lineTo(back * 42f + flop, -46f)
            cubicTo(back * 16f, -46f, 12f, -32f, 21f, -10f)
            close()
        }, ELF_GREEN)
        drawPath(Path().apply {
            moveTo(-25f, -6f)
            for (i in 0..10) lineTo(-25f + i * 5f, if (i % 2 == 1) -16f else -6f)
            lineTo(25f, -6f)
            close()
        }, RED)
        drawCircle(GOLD, 7f, Offset(back * 47f + flop, -48f))
        drawCircle(Color(0xFF7A5A12), 2f, Offset(back * 47f + flop, -46f))
    }
    // mittens
    for (hd in listOf(j.lHand, j.rHand)) {
        drawCircle(ELF_GREEN, 9f, o(hd))
        drawCircle(ELF_GREEN, 4f, Offset(hd.x - fc * 6f, hd.y - 6f))
    }
}
