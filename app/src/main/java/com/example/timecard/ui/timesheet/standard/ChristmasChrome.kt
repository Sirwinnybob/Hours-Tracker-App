package com.example.timecard.ui.timesheet.standard

import android.os.SystemClock
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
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
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.ImageShader
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.PaintingStyle
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.timecard.ui.theme.ChristmasSkin
import com.example.timecard.ui.theme.CinzelFontFamily
import com.example.timecard.ui.theme.GreatVibesFontFamily
import com.example.timecard.ui.theme.PixelifySansFontFamily
import com.example.timecard.ui.theme.SilentNightCream
import com.example.timecard.ui.theme.SilentNightGold
import com.example.timecard.ui.theme.SilentNightIce
import com.example.timecard.ui.theme.SilkscreenFontFamily
import com.example.timecard.ui.theme.SweaterCream
import com.example.timecard.ui.theme.SweaterGold
import com.example.timecard.ui.theme.SweaterGreen
import com.example.timecard.ui.theme.SweaterGreenDark
import com.example.timecard.ui.theme.SweaterInk
import com.example.timecard.ui.theme.SweaterRed
import com.example.timecard.ui.theme.SweaterRedDark
import com.example.timecard.ui.theme.rememberRetroMotion
import com.example.timecard.ui.theme.knitBrush
import com.example.timecard.ui.theme.snowCapPath
import com.example.timecard.ui.theme.starPath
import java.time.LocalDate
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random
import kotlinx.coroutines.launch

// Drawing for the two Christmas themes on the standard layout (look and logic: ChristmasLook.kt).
//
// Battery: everything that moves (snow, twinkling stars, the sweater band) reads one clock,
// [rememberChristmasClock]. It only ticks while someone has touched the screen in the last 45 s,
// never faster than 60 fps, and never when animations are off (system animator scale 0 or KKC's
// "animations off"). When it stops, the scene holds a still frame and costs nothing. The movers
// draw in their own layers, so the cards are not redrawn for each snow frame.

// ── The clock ───────────────────────────────────────────────────────────────────────────────────

/** Wakes the Christmas clock on a touch. The last-touch time is a plain field so touches never recompose. */
@Stable
internal class ChristmasMotion {
    var lastTouchMs: Long = SystemClock.uptimeMillis()
        private set
    /** True while the clock should tick; flips only when it falls asleep or is woken. */
    var awake by mutableStateOf(true)

    fun touch() {
        lastTouchMs = SystemClock.uptimeMillis()
        if (!awake) awake = true
    }
}

/**
 * Seconds of Christmas motion so far. Read it only in draw code (Canvas, drawWithCache) so that a
 * tick redraws without recomposing. Holds still when idle or when animations are off.
 */
@Composable
internal fun rememberChristmasClock(motion: ChristmasMotion, kkcAnimDisabled: Boolean, enabled: Boolean = true): State<Float> {
    val systemMotion = rememberRetroMotion()
    val seconds = remember { mutableFloatStateOf(0f) }
    val awake = motion.awake
    LaunchedEffect(awake, systemMotion, kkcAnimDisabled, enabled) {
        if (!awake || !enabled) return@LaunchedEffect
        var lastDrawn = 0L
        while (snowShouldRun(SystemClock.uptimeMillis(), motion.lastTouchMs, systemMotion, kkcAnimDisabled)) {
            withFrameNanos { now ->
                if (snowFrameDue(now, lastDrawn)) {
                    if (lastDrawn != 0L) seconds.floatValue += (now - lastDrawn) / 1_000_000_000f
                    lastDrawn = now
                }
            }
        }
        motion.awake = false
    }
    return seconds
}

// ── Cards ───────────────────────────────────────────────────────────────────────────────────────

private val SweaterCardShape = RoundedCornerShape(6.dp)

/** Card background and decoration for a Christmas look (replaces SectionCard's plain white card). */
internal fun Modifier.christmasCard(look: StandardLook, skin: ChristmasSkin): Modifier = when (skin) {
    ChristmasSkin.SilentNight -> this
        .shadow(3.dp, CardShape, ambientColor = look.shadow, spotColor = look.shadow)
        .clip(CardShape)
        .background(look.surface)
        .border(1.dp, look.border, CardShape)
        .drawWithCache {
            val depth = 10.dp.toPx()
            val cap = snowCapPath(size.width, depth)
            val brush = Brush.verticalGradient(listOf(Color.White, Color(0xFFDCEBFF)), 0f, depth)
            onDrawWithContent {
                drawContent()
                drawPath(cap, brush)
            }
        }
    ChristmasSkin.Sweater -> this
        .shadow(3.dp, SweaterCardShape, ambientColor = look.shadow, spotColor = look.shadow)
        .clip(SweaterCardShape)
        .drawWithCache {
            val knit = knitBrush(this, look.surface, Color(0x14000000), 6.dp)
            val inset = 6.dp.toPx()
            val stroke = Stroke(
                width = 2.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 4.dp.toPx()), 0f)
            )
            onDrawBehind {
                drawRect(knit)
                drawRoundRect(
                    color = look.border,
                    topLeft = Offset(inset, inset),
                    size = Size(size.width - inset * 2, size.height - inset * 2),
                    cornerRadius = CornerRadius(3.dp.toPx()),
                    style = stroke
                )
            }
        }
}

/** Extra top padding so the snow cap / stitching doesn't sit on the title. */
internal fun christmasCardTopPadding(skin: ChristmasSkin) = when (skin) {
    ChristmasSkin.SilentNight -> 22.dp
    ChristmasSkin.Sweater -> 20.dp
}

/** A small mark on a day tile whose target is met: gold star (Silent Night) or green check box (Sweater). */
@Composable
internal fun ChristmasDayMark(skin: ChristmasSkin) {
    Canvas(Modifier.size(18.dp)) {
        when (skin) {
            ChristmasSkin.SilentNight -> drawPath(starPath(center, size.minDimension * 0.5f, size.minDimension * 0.2f, 5), SilentNightGold)
            ChristmasSkin.Sweater -> {
                drawRect(SweaterGreen)
                val u = size.minDimension / 9f
                // pixel check mark
                listOf(2 to 4, 3 to 5, 4 to 6, 5 to 5, 6 to 4, 7 to 3).forEach { (cx, cy) ->
                    drawRect(SweaterCream, Offset(cx * u - u * 0.5f, cy * u - u * 0.5f), Size(u * 1.4f, u * 1.4f))
                }
            }
        }
    }
}

// ── The scene behind the cards ──────────────────────────────────────────────────────────────────

private class Star(val x: Float, val y: Float, val r: Float, val phase: Float)

/** Full-screen scene drawn behind the header and cards, with the far snow. */
@Composable
internal fun ChristmasBackdrop(skin: ChristmasSkin, clock: State<Float>, modifier: Modifier = Modifier) {
    val back = remember(skin) { SnowField(if (skin == ChristmasSkin.SilentNight) 70 else 60, seed = 8) }
    val lastT = remember { FloatArray(1) }
    val stars = remember {
        val r = Random(3)
        List(70) { Star(r.nextFloat(), r.nextFloat() * 0.75f, 0.6f + r.nextFloat() * 1.4f, r.nextFloat() * 6.28f) }
    }
    Spacer(
        modifier
            .fillMaxSize()
            .graphicsLayer {}
            .drawWithCache {
                val ground = groundPath(size)
                val houses = if (skin == ChristmasSkin.SilentNight) villagePaths(this, size) else null
                val knit = if (skin == ChristmasSkin.Sweater) knitBrush(this, SweaterRed, Color(0x29000000), 7.dp) else null
                val sky = Brush.verticalGradient(listOf(Color(0xFF070D26), Color(0xFF14214F), Color(0xFF233670)))
                onDrawBehind {
                    val t = clock.value
                    back.step(t - lastT[0])
                    lastT[0] = t
                    when (skin) {
                        ChristmasSkin.SilentNight -> {
                            drawRect(sky)
                            stars.forEach { s ->
                                val tw = 0.55f + 0.45f * sin(t * 1.6f + s.phase)
                                drawCircle(Color.White.copy(alpha = 0.25f + 0.6f * tw), s.r.dp.toPx(), Offset(s.x * size.width, s.y * size.height))
                            }
                            drawSnow(back, pixel = false, color = Color.White)
                            drawPath(ground, Brush.verticalGradient(listOf(Color(0xFFE6F0FF), Color(0xFFB9CBEA)), size.height * 0.88f, size.height))
                            houses?.let { (walls, roofsSnow, windows) ->
                                drawPath(walls, Color(0xFF0B1330))
                                drawPath(roofsSnow, Color(0xFFF2F7FF))
                                drawPath(windows, Color(0xFFFFD77A))
                            }
                        }
                        ChristmasSkin.Sweater -> {
                            knit?.let { drawRect(it) }
                            drawSnow(back, pixel = true, color = SweaterCream)
                        }
                    }
                }
            }
    )
}

/** A few near flakes drawn over the cards. */
@Composable
internal fun ChristmasFrontSnow(skin: ChristmasSkin, clock: State<Float>, modifier: Modifier = Modifier) {
    val front = remember(skin) { SnowField(12, seed = 31) }
    val lastT = remember { FloatArray(1) }
    Canvas(modifier.fillMaxSize().graphicsLayer {}) {
        val t = clock.value
        front.step(t - lastT[0])
        lastT[0] = t
        drawSnow(front, pixel = skin == ChristmasSkin.Sweater, color = if (skin == ChristmasSkin.Sweater) SweaterCream else Color.White)
    }
}

private fun DrawScope.drawSnow(field: SnowField, pixel: Boolean, color: Color) {
    val w = size.width
    val h = size.height
    for (i in 0 until field.count) {
        val r = field.radius[i].dp.toPx()
        val c = Offset(field.x[i] * w, field.y[i] * h)
        val col = color.copy(alpha = field.alpha[i])
        if (pixel) {
            val s = (r * 1.6f).roundToInt().toFloat().coerceAtLeast(2f)
            drawRect(col, Offset((c.x / s).roundToInt() * s, (c.y / s).roundToInt() * s), Size(s, s))
        } else {
            drawCircle(col, r, c)
        }
    }
}

/** Rolling snowy hills along the bottom of the screen. */
private fun groundPath(size: Size): Path {
    val w = size.width
    val h = size.height
    val top = h * 0.9f
    return Path().apply {
        moveTo(0f, h)
        lineTo(0f, top + h * 0.02f)
        quadraticTo(w * 0.18f, top - h * 0.03f, w * 0.38f, top + h * 0.01f)
        quadraticTo(w * 0.6f, top + h * 0.05f, w * 0.78f, top - h * 0.01f)
        quadraticTo(w * 0.9f, top - h * 0.04f, w, top + h * 0.015f)
        lineTo(w, h)
        close()
    }
}

/** Little Bethlehem: houses with snow on the roofs and lit windows, sitting on the hills. */
private fun villagePaths(density: Density, size: Size): Triple<Path, Path, Path> {
    val walls = Path()
    val snow = Path()
    val windows = Path()
    val u = with(density) { 1.dp.toPx() }
    val baseY = size.height * 0.915f
    val spots = floatArrayOf(0.08f, 0.15f, 0.27f, 0.55f, 0.66f, 0.84f, 0.92f)
    val r = Random(11)
    spots.forEach { fx ->
        val hw = (14 + r.nextInt(10)) * u
        val hh = (16 + r.nextInt(14)) * u
        val x = fx * size.width
        val y = baseY + r.nextInt(-6, 6) * u
        walls.addRect(androidx.compose.ui.geometry.Rect(x - hw, y - hh, x + hw, y + 4 * u))
        walls.moveTo(x - hw - 4 * u, y - hh)
        walls.lineTo(x, y - hh - hw * 0.8f)
        walls.lineTo(x + hw + 4 * u, y - hh)
        walls.close()
        snow.moveTo(x - hw - 4 * u, y - hh)
        snow.lineTo(x, y - hh - hw * 0.8f)
        snow.lineTo(x + hw + 4 * u, y - hh)
        snow.lineTo(x + hw + 1 * u, y - hh + 2 * u)
        snow.lineTo(x, y - hh - hw * 0.8f + 4 * u)
        snow.lineTo(x - hw - 1 * u, y - hh + 2 * u)
        snow.close()
        val ws = 5 * u
        windows.addRect(androidx.compose.ui.geometry.Rect(x - hw * 0.55f, y - hh * 0.6f, x - hw * 0.55f + ws, y - hh * 0.6f + ws))
        windows.addRect(androidx.compose.ui.geometry.Rect(x + hw * 0.55f - ws, y - hh * 0.6f, x + hw * 0.55f, y - hh * 0.6f + ws))
    }
    return Triple(walls, snow, windows)
}

// ── Header trim ─────────────────────────────────────────────────────────────────────────────────

/**
 * The band under the header. Silent Night: "Silent Night" in script with the guiding star, and
 * icicles. Sweater: "MERRY CHRISTMAS" in pixel letters over a knitted band of reindeer, trees and
 * snowflakes that slides along while the snow falls.
 */
@Composable
internal fun ChristmasHeaderTrim(look: StandardLook, skin: ChristmasSkin, clock: State<Float>) {
    // On a narrow phone the title shrinks a little to leave room for the countdown tag.
    val narrow = androidx.compose.ui.platform.LocalConfiguration.current.screenWidthDp < 480
    when (skin) {
        ChristmasSkin.SilentNight -> Box(
            Modifier
                .fillMaxWidth()
                .height(62.dp)
                .background(look.header)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(start = 18.dp, end = 14.dp, top = 2.dp, bottom = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "Silent Night",
                        color = SilentNightGold,
                        fontFamily = GreatVibesFontFamily,
                        fontSize = if (narrow) 33.sp else 38.sp,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    Canvas(Modifier.size(30.dp).graphicsLayer {}) {
                        val glow = 0.75f + 0.25f * sin(clock.value * 1.3f)
                        drawCircle(Brush.radialGradient(listOf(Color(0x66FFE7A0), Color.Transparent), center, size.minDimension * 0.5f * glow))
                        drawPath(starPath(center, size.minDimension * 0.46f, size.minDimension * 0.08f, 4), Color(0xFFFFF4D2))
                    }
                }
                ChristmasCountdownTag(skin, Modifier.padding(start = 8.dp))
            }
            Canvas(Modifier.fillMaxWidth().height(16.dp).align(Alignment.BottomCenter)) {
                drawIcicles(this)
            }
            SleighFlyover(skin, clock, Modifier.matchParentSize())
        }
        ChristmasSkin.Sweater -> Column(Modifier.fillMaxWidth()) {
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(44.dp)
                    .background(look.header)
            ) {
                Row(
                    Modifier.fillMaxSize().padding(start = 18.dp, end = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "MERRY CHRISTMAS",
                        color = SweaterRed,
                        fontFamily = SilkscreenFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = if (narrow) 19.sp else 24.sp,
                        letterSpacing = 1.sp,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.weight(1f)
                    )
                    ChristmasCountdownTag(skin, Modifier.padding(start = 8.dp))
                }
                SleighFlyover(skin, clock, Modifier.matchParentSize())
            }
            FairIsleBand(clock, 40.dp)
        }
    }
}

/** Still trim under a popup's title bar: icicles (Silent Night) or a knitted band (Sweater). */
@Composable
internal fun ChristmasDialogTrim(skin: ChristmasSkin) {
    when (skin) {
        ChristmasSkin.SilentNight -> Canvas(Modifier.fillMaxWidth().height(14.dp)) { drawIcicles(this) }
        ChristmasSkin.Sweater -> {
            val still = remember { mutableFloatStateOf(0f) }
            FairIsleBand(still, 30.dp)
        }
    }
}

/** The popup sheet's scene: the same sky or knit as the timesheet, standing still. */
@Composable
internal fun ChristmasDialogBackdrop(skin: ChristmasSkin, modifier: Modifier) {
    val still = remember { mutableFloatStateOf(0f) }
    ChristmasBackdrop(skin, still, modifier)
}

private fun drawIcicles(scope: DrawScope) = with(scope) {
    val w = size.width
    val h = size.height
    drawRect(Color(0xFFF2F7FF), size = Size(w, 3.dp.toPx()))
    val step = 14.dp.toPx()
    var x = step * 0.3f
    var i = 0
    val p = Path()
    while (x < w) {
        val len = h * (0.35f + 0.65f * (((i * 53) % 11) / 10f))
        val half = 3.dp.toPx()
        p.moveTo(x - half, 2.dp.toPx())
        p.lineTo(x, 2.dp.toPx() + len)
        p.lineTo(x + half, 2.dp.toPx())
        p.close()
        x += step * (0.7f + 0.6f * (((i * 29) % 7) / 6f))
        i++
    }
    drawPath(p, Brush.verticalGradient(listOf(Color(0xFFF2F7FF), SilentNightIce.copy(alpha = 0.7f)), 0f, h))
}

// Pixel motifs knitted into the band (X = cream stitch).
private val MOTIF_TREE = listOf("...X...", "..XXX..", ".XXXXX.", "..XXX..", ".XXXXX.", "XXXXXXX", "...X...")
private val MOTIF_FLAKE = listOf("X..X..X", ".X.X.X.", "..XXX..", "XXXXXXX", "..XXX..", ".X.X.X.", "X..X..X")
private val MOTIF_DEER = listOf(
    "X.X.......", ".X........", ".XX.......", "XXX.......", "..XXXXXXX.", "..XXXXXXXX", "..X.....X.", "..X.....X.", "..X.....X."
)
private const val BAND_ROWS = 10

/** Column-by-column cream/green map of the repeating motif strip. */
private val BAND_STRIP: List<BooleanArray> by lazy {
    val seq = listOf(MOTIF_DEER, null, MOTIF_TREE, null, MOTIF_FLAKE, null, MOTIF_DEER, null, MOTIF_TREE, null)
    val cols = mutableListOf<BooleanArray>()
    seq.forEach { m ->
        if (m == null) {
            repeat(3) { cols += BooleanArray(BAND_ROWS) }
        } else {
            val top = (BAND_ROWS - m.size) / 2
            for (k in m[0].indices) {
                val col = BooleanArray(BAND_ROWS)
                for (r in m.indices) if (m[r][k] == 'X') col[top + r] = true
                cols += col
            }
        }
    }
    cols
}

@Composable
private fun FairIsleBand(clock: State<Float>, height: androidx.compose.ui.unit.Dp) {
    Spacer(
        Modifier
            .fillMaxWidth()
            .height(height)
            .graphicsLayer {}
            .drawWithCache {
                // One period of the strip baked into a bitmap, repeated sideways by the GPU.
                val s = (size.height / BAND_ROWS).coerceAtLeast(2f)
                val cols = BAND_STRIP
                val tileW = (cols.size * s).roundToInt().coerceAtLeast(1)
                val tileH = size.height.roundToInt().coerceAtLeast(1)
                val tile = ImageBitmap(tileW, tileH)
                val canvas = androidx.compose.ui.graphics.Canvas(tile)
                canvas.drawRect(0f, 0f, tileW.toFloat(), tileH.toFloat(), Paint().apply { color = SweaterGreen })
                val green = Paint().apply { color = SweaterGreenDark; isAntiAlias = true }
                val cream = Paint().apply { color = SweaterCream; isAntiAlias = true }
                cols.forEachIndexed { k, col ->
                    for (r in 0 until BAND_ROWS) {
                        val paint = if (col[r]) cream else green
                        val cx = k * s + s / 2f
                        val cy = r * s + s / 2f
                        for (sgn in intArrayOf(-1, 1)) {
                            canvas.save()
                            canvas.translate(cx + sgn * s * 0.2f, cy)
                            canvas.rotate(sgn * -28f)
                            canvas.drawOval(-s * 0.24f, -s * 0.5f, s * 0.24f, s * 0.5f, paint)
                            canvas.restore()
                        }
                    }
                }
                val brush = ShaderBrush(ImageShader(tile, TileMode.Repeated, TileMode.Clamp))
                val edge = 3.dp.toPx()
                onDrawBehind {
                    // Slides one stitch every ~0.4 s while the clock runs.
                    val shift = (clock.value * s * 2.5f) % tileW
                    translate(left = -shift) {
                        drawRect(brush, topLeft = Offset(shift, 0f), size = Size(size.width, size.height))
                    }
                    drawRect(SweaterRedDark, size = Size(size.width, edge))
                    drawRect(SweaterRedDark, topLeft = Offset(0f, size.height - edge), size = Size(size.width, edge))
                }
            }
    )
}

// ── Extra cards ─────────────────────────────────────────────────────────────────────────────────

/** Countdown to Christmas Day, with a small picture: the stable under the star, or a knitted tree. */
@Composable
internal fun ChristmasCountdownCard(
    look: StandardLook,
    skin: ChristmasSkin,
    firstName: String?,
    modifier: Modifier = Modifier,
    /** Word under the number instead of beside it (narrow side column). */
    stacked: Boolean = false
) {
    val days = remember { daysUntilChristmas(LocalDate.now()) }
    val words = countdownWords(skin, days, firstName)
    SectionCard(look, modifier) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            CountdownArt(skin, Modifier.size(width = if (stacked) 76.dp else 92.dp, height = if (stacked) 96.dp else 104.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    words.label,
                    color = look.text2,
                    fontFamily = look.titleFont,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 12.sp,
                    letterSpacing = if (skin == ChristmasSkin.SilentNight) 1.5.sp else 0.5.sp,
                    maxLines = 1
                )
                val numberAndWord: @Composable () -> Unit = {
                    if (days > 0) {
                        Text(
                            days.toString(),
                            color = look.primary,
                            fontFamily = if (skin == ChristmasSkin.SilentNight) CinzelFontFamily else PixelifySansFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 50.sp,
                            maxLines = 1
                        )
                    }
                    Text(
                        words.word,
                        color = look.text,
                        fontFamily = if (skin == ChristmasSkin.SilentNight) GreatVibesFontFamily else SilkscreenFontFamily,
                        fontWeight = if (skin == ChristmasSkin.SilentNight) FontWeight.Normal else FontWeight.Bold,
                        fontSize = if (skin == ChristmasSkin.SilentNight) 34.sp else 20.sp,
                        maxLines = 1,
                        modifier = Modifier.padding(bottom = if (stacked) 0.dp else if (skin == ChristmasSkin.SilentNight) 4.dp else 10.dp)
                    )
                }
                if (stacked) {
                    Column { numberAndWord() }
                } else {
                    Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(8.dp)) { numberAndWord() }
                }
                Text(words.line, color = look.text2, fontSize = 13.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

@Composable
private fun CountdownArt(skin: ChristmasSkin, modifier: Modifier) {
    val shape = if (skin == ChristmasSkin.SilentNight) RoundedCornerShape(12.dp) else RoundedCornerShape(4.dp)
    // Tap the tree: it jingles and its lights twinkle (about a second, capped at 60 fps).
    val fx = LocalChristmasEffects.current
    val context = androidx.compose.ui.platform.LocalContext.current
    val haptics = androidx.compose.ui.platform.LocalHapticFeedback.current
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    val twinkle = remember { mutableFloatStateOf(1f) }
    Canvas(
        modifier
            .clip(shape)
            .background(if (skin == ChristmasSkin.SilentNight) Color(0xFF0B1433) else Color(0xFF14306B))
            .border(if (skin == ChristmasSkin.SilentNight) 1.dp else 3.dp, if (skin == ChristmasSkin.SilentNight) Color(0x59BFE3FF) else SweaterGreenDark, shape)
            .clickable(
                interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                indication = null,
                onClickLabel = "Ring the Christmas bells"
            ) {
                if (twinkle.floatValue < 1f) return@clickable
                haptics.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.LongPress)
                playChristmasJingle(context)
                fx?.motion?.touch()
                if (fx == null || fx.allowed) scope.launch { playCapped(twinkle, 1_200L) }
            }
    ) {
        val w = size.width
        val h = size.height
        val tw = twinkle.floatValue
        val ringing = tw < 1f
        // 0..1 flicker while ringing
        val flick = if (ringing) 0.5f + 0.5f * sin(tw * 40f) else 0f
        when (skin) {
            ChristmasSkin.SilentNight -> {
                // star and its beam
                val star = Offset(w * 0.44f, h * 0.2f)
                drawPath(
                    Path().apply { moveTo(star.x, star.y); lineTo(w * 0.24f, h * 0.78f); lineTo(w * 0.64f, h * 0.78f); close() },
                    Brush.verticalGradient(listOf(Color(0x55FFE7A0), Color.Transparent), star.y, h * 0.8f)
                )
                if (ringing) {
                    val flare = w * (0.18f + 0.12f * (1f - tw))
                    drawCircle(Brush.radialGradient(listOf(Color(0x99FFE7A0), Color.Transparent), star, flare), flare, star)
                }
                drawPath(starPath(star, w * (0.12f + if (ringing) 0.04f * flick else 0f), w * 0.025f, 4), Color(0xFFFFF4D2))
                // snowy ground
                drawRect(Color(0xFFE6F0FF), Offset(0f, h * 0.8f), Size(w, h * 0.2f))
                // a little lit pine beside the stable
                val tx = w * 0.88f
                drawPath(
                    Path().apply { moveTo(tx, h * 0.5f); lineTo(tx + w * 0.1f, h * 0.81f); lineTo(tx - w * 0.1f, h * 0.81f); close() },
                    Color(0xFF1F4A3A)
                )
                val lights = listOf(0.6f to -0.02f, 0.67f to 0.04f, 0.73f to -0.05f, 0.77f to 0.06f)
                lights.forEachIndexed { i, (fy, fx2) ->
                    val on = !ringing || ((tw * 12f).toInt() + i) % 2 == 0
                    val col = if (i % 2 == 0) Color(0xFFFFD77A) else Color(0xFFBFE3FF)
                    drawCircle(col.copy(alpha = if (on) 1f else 0.3f), w * (if (ringing && on) 0.028f else 0.02f), Offset(tx + w * fx2, h * fy))
                }
                // stable: roof and walls with a warm door
                val roof = Path().apply {
                    moveTo(w * 0.12f, h * 0.58f); lineTo(w * 0.44f, h * 0.4f); lineTo(w * 0.76f, h * 0.58f); close()
                }
                drawRect(Color(0xFF2A1E14), Offset(w * 0.18f, h * 0.56f), Size(w * 0.52f, h * 0.25f))
                drawPath(roof, Color(0xFF3B2A1C))
                drawPath(
                    Path().apply { moveTo(w * 0.12f, h * 0.58f); lineTo(w * 0.44f, h * 0.4f); lineTo(w * 0.76f, h * 0.58f); lineTo(w * 0.44f, h * 0.45f); close() },
                    Color(0xFFF2F7FF)
                )
                drawRect(Color(0xFFFFC35A), Offset(w * 0.37f, h * 0.64f), Size(w * 0.14f, h * 0.17f))
                // sparkles falling from the star while it rings
                if (ringing) {
                    for (k in 0 until 8) {
                        val a = k * 0.785f
                        val d = w * 0.1f + w * 0.3f * (1f - tw) * (0.6f + 0.4f * ((k * 37) % 10) / 10f)
                        val pos = Offset(star.x + cos(a) * d, star.y + sin(a) * d * 0.8f + h * 0.15f * (1f - tw))
                        drawPath(starPath(pos, w * 0.035f, w * 0.008f, 4), Color(0xFFFFF4D2).copy(alpha = tw.coerceIn(0f, 1f)))
                    }
                }
            }
            ChristmasSkin.Sweater -> {
                val u = w / 13f
                fun px(cx: Int, cy: Int, c: Color) = drawRect(c, Offset(cx * u, cy * u), Size(u + 0.5f, u + 0.5f))
                // tree rows (center column 6)
                val rows = listOf(2 to 1, 3 to 2, 4 to 2, 5 to 3, 6 to 4, 7 to 3, 8 to 4, 9 to 5, 10 to 5)
                rows.forEach { (y, half) -> for (x in 6 - half..6 + half) px(x, y, SweaterGreen) }
                px(6, 11, Color(0xFF7A5A3A)); px(6, 12, Color(0xFF7A5A3A))
                val starColor = if (ringing && flick > 0.5f) SweaterCream else SweaterGold
                px(6, 1, starColor); px(5, 1, starColor); px(7, 1, starColor); px(6, 0, starColor)
                val step = (tw * 10f).toInt()
                listOf(5 to 4, 7 to 6, 4 to 8, 8 to 8, 6 to 9, 3 to 10).forEachIndexed { i, (x, y) ->
                    val c = when {
                        !ringing -> if (i % 2 == 0) SweaterRed else SweaterGold
                        (i + step) % 3 == 0 -> SweaterCream
                        (i + step) % 3 == 1 -> SweaterRed
                        else -> SweaterGold
                    }
                    px(x, y, c)
                }
                // pixel sparkles around the tree while it rings
                if (ringing) {
                    listOf(1 to 2, 11 to 3, 2 to 6, 10 to 7, 1 to 9, 11 to 10).forEachIndexed { i, (x, y) ->
                        if ((i + step) % 2 == 0) px(x, y, SweaterCream)
                    }
                }
                drawRect(SweaterCream, Offset(0f, h - u * 1.2f), Size(w, u * 1.2f))
            }
        }
    }
}

/** The Shop as a card (Kustom Kash balance and a button), named for the season. */
@Composable
internal fun ChristmasShopCard(look: StandardLook, skin: ChristmasSkin, coins: Int, onShop: () -> Unit, modifier: Modifier = Modifier) {
    SectionCard(look, modifier) {
        SectionTitle(look, if (skin == ChristmasSkin.SilentNight) "The Gift Shop" else "Stocking Stuffers")
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Box(
                Modifier.size(30.dp).clip(CircleShape).background(if (skin == ChristmasSkin.SilentNight) SilentNightGold else SweaterGold),
                contentAlignment = Alignment.Center
            ) {
                Text("K", color = if (skin == ChristmasSkin.SilentNight) Color(0xFF1B1405) else SweaterInk, fontWeight = FontWeight.Bold, fontSize = 16.sp)
            }
            Text(
                "%,d".format(coins),
                color = if (skin == ChristmasSkin.SilentNight) SilentNightGold else SweaterInk,
                fontFamily = if (skin == ChristmasSkin.SilentNight) CinzelFontFamily else PixelifySansFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 26.sp,
                maxLines = 1
            )
            Text("Kustom Kash", color = look.text2, fontSize = 14.sp, maxLines = 1)
        }
        PillButton("Open the shop", look, onShop, modifier = Modifier.fillMaxWidth(), kind = PillKind.Filled, icon = HoursIcons.Shop, height = 44.dp, fontSize = 15)
    }
}

/** Header text color helper: cream on Silent Night's sky, ink on the sweater's cream. */
internal val ChristmasSkin.brandInk: Color
    get() = if (this == ChristmasSkin.SilentNight) SilentNightCream else SweaterInk
