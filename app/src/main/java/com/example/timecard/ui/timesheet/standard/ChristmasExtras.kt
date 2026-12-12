package com.example.timecard.ui.timesheet.standard

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.media.AudioManager
import android.media.MediaPlayer
import android.os.SystemClock
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableFloatState
import androidx.compose.runtime.Stable
import androidx.compose.runtime.State
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.withFrameNanos
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.timecard.R
import com.example.timecard.ui.theme.ChristmasSkin
import com.example.timecard.ui.theme.CinzelFontFamily
import com.example.timecard.ui.theme.SilentNightCream
import com.example.timecard.ui.theme.SilentNightGold
import com.example.timecard.ui.theme.SilkscreenFontFamily
import com.example.timecard.ui.theme.SweaterCream
import com.example.timecard.ui.theme.SweaterGold
import com.example.timecard.ui.theme.SweaterGreen
import com.example.timecard.ui.theme.SweaterGreenDark
import com.example.timecard.ui.theme.SweaterInk
import com.example.timecard.ui.theme.SweaterRed
import com.example.timecard.ui.theme.rememberRetroMotion
import com.example.timecard.ui.theme.starPath
import java.time.LocalDate
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

// The Christmas extras: Santa's sleigh over the header, the "sleeps till Christmas" tag, a snow burst
// when a day's hours are met, ringing the tree on the countdown card, and shake to snow.
//
// Battery: the sleigh rides the snow clock, so it only flies while the snow is awake. The burst,
// the flurry and the tree's twinkle each run for a second or three after their event, capped at 60 fps,
// and not at all when animations are off. The shake sensor listens only while this screen is open
// and a Christmas theme is on.

// ── Events ──────────────────────────────────────────────────────────────────────────────────────

/** Sets off the one-shot effects. Every event also wakes the snow. */
@Stable
internal class ChristmasEffects(val motion: ChristmasMotion) {
    /** False when the system animator scale is 0 or KKC sent "animations off". */
    var allowed: Boolean = true
    var burstCount by mutableIntStateOf(0)
        private set
    var flurryCount by mutableIntStateOf(0)
        private set

    /** A day's hours just reached the target. */
    fun burst() {
        motion.touch()
        if (allowed) burstCount++
    }

    /** The device was shaken. */
    fun flurry() {
        motion.touch()
        if (allowed) flurryCount++
    }
}

internal val LocalChristmasEffects = staticCompositionLocalOf<ChristmasEffects?> { null }

@Composable
internal fun rememberChristmasEffects(motion: ChristmasMotion, kkcAnimDisabled: Boolean): ChristmasEffects {
    val systemMotion = rememberRetroMotion()
    val fx = remember(motion) { ChristmasEffects(motion) }
    SideEffect { fx.allowed = systemMotion && !kkcAnimDisabled }
    return fx
}

/** Runs [progress] from 0 to 1 over [durationMs], never faster than 60 fps. Ends at 1 (hidden). */
internal suspend fun playCapped(progress: MutableFloatState, durationMs: Long) {
    var start = 0L
    var lastDrawn = 0L
    val total = durationMs * 1_000_000L
    progress.floatValue = 0f
    while (true) {
        val done = withFrameNanos { now ->
            if (start == 0L) start = now
            if (snowFrameDue(now, lastDrawn)) {
                lastDrawn = now
                progress.floatValue = ((now - start).toFloat() / total).coerceIn(0f, 1f)
            }
            now - start >= total
        }
        if (done) break
    }
    progress.floatValue = 1f
}

// ── Burst and flurry layer (over the whole screen) ──────────────────────────────────────────────

private class BurstParticles(count: Int, seed: Int) {
    val angle = FloatArray(count)
    val speed = FloatArray(count)
    val size = FloatArray(count)
    val star = BooleanArray(count)

    init {
        val r = Random(seed)
        for (i in 0 until count) {
            // Mostly up and out, like a puff of snow thrown in the air.
            angle[i] = if (r.nextFloat() < 0.75f) (-PI * (0.08 + 0.84 * r.nextFloat())).toFloat() else r.nextFloat() * 2f * PI.toFloat()
            speed[i] = 140f + r.nextFloat() * 300f
            size[i] = 1.6f + r.nextFloat() * 2.8f
            star[i] = r.nextFloat() < 0.18f
        }
    }
}

private class FlurryFlakes(count: Int, seed: Int) {
    val x = FloatArray(count)
    val y0 = FloatArray(count)
    val speed = FloatArray(count)
    val size = FloatArray(count)
    val phase = FloatArray(count)

    init {
        val r = Random(seed)
        for (i in 0 until count) {
            x[i] = r.nextFloat()
            y0[i] = -0.05f - r.nextFloat() * 0.7f
            speed[i] = 0.45f + r.nextFloat() * 0.5f
            size[i] = 1.5f + r.nextFloat() * 3f
            phase[i] = r.nextFloat() * 6.28f
        }
    }
}

private const val BURST_MS = 1_600L
private const val FLURRY_MS = 3_200L

/** Draws the snow burst and the shake flurry when they play; draws nothing the rest of the time. */
@Composable
internal fun ChristmasEffectsLayer(skin: ChristmasSkin, fx: ChristmasEffects, modifier: Modifier = Modifier) {
    val burst = remember { mutableFloatStateOf(1f) }
    val flurry = remember { mutableFloatStateOf(1f) }
    val burstCount = fx.burstCount
    val flurryCount = fx.flurryCount
    LaunchedEffect(burstCount) { if (burstCount > 0) playCapped(burst, BURST_MS) }
    LaunchedEffect(flurryCount) { if (flurryCount > 0) playCapped(flurry, FLURRY_MS) }
    val parts = remember { BurstParticles(48, seed = 19) }
    val flakes = remember { FlurryFlakes(110, seed = 23) }
    val pixel = skin == ChristmasSkin.Sweater
    val snow = if (pixel) SweaterCream else Color.White
    val spark = if (pixel) SweaterGold else SilentNightGold
    Canvas(modifier.fillMaxSize().graphicsLayer {}) {
        val b = burst.floatValue
        if (b < 1f) drawBurst(parts, b, pixel, snow, spark)
        val f = flurry.floatValue
        if (f < 1f) drawFlurry(flakes, f, pixel, snow)
    }
}

private fun DrawScope.drawBurst(p: BurstParticles, progress: Float, pixel: Boolean, snow: Color, spark: Color) {
    val t = progress * BURST_MS / 1000f
    val origin = Offset(size.width / 2f, size.height * 0.33f)
    val dp = 1.dp.toPx()
    val gravity = 320f * dp
    val fade = (1f - progress).let { it * it }
    for (i in p.angle.indices) {
        val v = p.speed[i] * dp
        val pos = Offset(
            origin.x + cos(p.angle[i]) * v * t,
            origin.y + sin(p.angle[i]) * v * t + 0.5f * gravity * t * t
        )
        val r = p.size[i] * dp
        val c = (if (p.star[i]) spark else snow).copy(alpha = fade)
        when {
            pixel -> {
                val s = (r * 1.6f).roundToInt().toFloat().coerceAtLeast(2f)
                drawRect(c, Offset((pos.x / s).roundToInt() * s, (pos.y / s).roundToInt() * s), Size(s, s))
            }
            p.star[i] -> drawPath(starPath(pos, r * 2.2f, r * 0.5f, 4), c)
            else -> drawCircle(c, r, pos)
        }
    }
}

private fun DrawScope.drawFlurry(f: FlurryFlakes, progress: Float, pixel: Boolean, snow: Color) {
    val t = progress * FLURRY_MS / 1000f
    val alpha = when {
        progress < 0.1f -> progress / 0.1f
        progress > 0.75f -> (1f - progress) / 0.25f
        else -> 1f
    }
    val dp = 1.dp.toPx()
    for (i in f.x.indices) {
        val y = (f.y0[i] + f.speed[i] * t) * size.height
        if (y < -10f || y > size.height + 10f) continue
        val x = (f.x[i] + 0.02f * sin(t * 2.2f + f.phase[i])) * size.width
        val r = f.size[i] * dp
        val c = snow.copy(alpha = 0.85f * alpha)
        if (pixel) {
            val s = (r * 1.6f).roundToInt().toFloat().coerceAtLeast(2f)
            drawRect(c, Offset((x / s).roundToInt() * s, (y / s).roundToInt() * s), Size(s, s))
        } else {
            drawCircle(c, r, Offset(x, y))
        }
    }
}

// ── Shake to snow ───────────────────────────────────────────────────────────────────────────────

/**
 * Listens for a shake while this screen is in front (paused when the app is in the background or
 * the screen is off) and sets off a flurry. Not used when animations are off.
 */
@Composable
internal fun ChristmasShakeToSnow(fx: ChristmasEffects, enabled: Boolean) {
    if (!enabled) return
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, fx) {
        val sensors = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
        val accel = sensors?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        val detector = ShakeDetector()
        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                val v = event.values
                if (v.size >= 3 && detector.onReading(v[0], v[1], v[2], SystemClock.uptimeMillis())) fx.flurry()
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
        }
        var listening = false
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> if (!listening && sensors != null && accel != null) {
                    listening = sensors.registerListener(listener, accel, SensorManager.SENSOR_DELAY_UI)
                }
                Lifecycle.Event.ON_PAUSE -> if (listening) {
                    sensors?.unregisterListener(listener)
                    listening = false
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            if (listening) sensors?.unregisterListener(listener)
            listening = false
        }
    }
}

// ── Ringing the tree ────────────────────────────────────────────────────────────────────────────

/** A short sleigh-bell jingle. Quiet when the phone is on silent or vibrate. */
internal fun playChristmasJingle(context: Context) {
    val audio = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
    if (audio != null && audio.ringerMode != AudioManager.RINGER_MODE_NORMAL) return
    val player = runCatching { MediaPlayer.create(context, R.raw.christmas_jingle) }.getOrNull() ?: return
    player.setOnCompletionListener { it.release() }
    player.setOnErrorListener { mp, _, _ -> mp.release(); true }
    runCatching { player.start() }.onFailure { player.release() }
}

// ── Countdown tag in the header ─────────────────────────────────────────────────────────────────

/** "12 sleeps till Christmas", then "Merry Christmas!" on the 25th. Shorter on a narrow phone. */
@Composable
internal fun ChristmasCountdownTag(skin: ChristmasSkin, modifier: Modifier = Modifier) {
    val days = remember { daysUntilChristmas(LocalDate.now()) }
    val compact = LocalConfiguration.current.screenWidthDp < 480
    val text = sleepsTag(skin, days, compact)
    when (skin) {
        ChristmasSkin.SilentNight -> {
            val shape = RoundedCornerShape(12.dp)
            Text(
                text,
                color = SilentNightGold,
                fontFamily = CinzelFontFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 11.sp,
                lineHeight = 13.sp,
                textAlign = TextAlign.Center,
                maxLines = 2,
                modifier = modifier
                    .widthIn(max = if (compact) 84.dp else 150.dp)
                    .background(Color(0x33000000), shape)
                    .border(1.dp, SilentNightGold.copy(alpha = 0.55f), shape)
                    .padding(horizontal = 9.dp, vertical = 4.dp)
            )
        }
        ChristmasSkin.Sweater -> {
            val shape = RoundedCornerShape(2.dp)
            Text(
                text,
                color = SweaterCream,
                fontFamily = SilkscreenFontFamily,
                fontSize = 9.sp,
                lineHeight = 11.sp,
                textAlign = TextAlign.Center,
                maxLines = 2,
                modifier = modifier
                    .widthIn(max = if (compact) 78.dp else 150.dp)
                    .background(SweaterGreen, shape)
                    .border(2.dp, SweaterGreenDark, shape)
                    .padding(horizontal = 7.dp, vertical = 4.dp)
            )
        }
    }
}

// ── Santa's sleigh over the header ──────────────────────────────────────────────────────────────

/** Santa and two reindeer cross the header from right to left now and then, with a sparkle trail. */
@Composable
internal fun SleighFlyover(skin: ChristmasSkin, clock: State<Float>, modifier: Modifier = Modifier) {
    Canvas(modifier.graphicsLayer {}) {
        val t = clock.value
        val p = sleighProgress(t) ?: return@Canvas
        when (skin) {
            ChristmasSkin.SilentNight -> drawNightSleigh(p, t)
            ChristmasSkin.Sweater -> drawPixelSleigh(p, t)
        }
    }
}

/** Width of the night sleigh drawing in dp (two reindeer, reins, sleigh). */
private const val NIGHT_SLEIGH_W = 92f

private fun DrawScope.drawNightSleigh(progress: Float, t: Float) {
    val u = 1.dp.toPx()
    val spriteW = NIGHT_SLEIGH_W * u
    val left = size.width - progress * (size.width + spriteW + 40 * u)
    val top = 6 * u + sin(t * 5f) * 1.5f * u + progress * 6 * u
    val ink = SilentNightCream.copy(alpha = 0.95f)
    val line = Stroke(width = 1.4f * u, cap = StrokeCap.Round)
    val gallop = sin(t * 16f)

    // Sparkle trail behind the sleigh (to the right).
    for (k in 0 until 9) {
        val tx = left + spriteW + 4 * u + k * 5 * u
        val ty = top + 13 * u + sin(t * 9f + k) * 2 * u
        val a = (1f - k / 9f) * (0.55f + 0.45f * sin(t * 20f + k * 1.7f))
        drawPath(starPath(Offset(tx, ty), (2.6f - k * 0.18f) * u, 0.6f * u, 4), SilentNightGold.copy(alpha = a.coerceIn(0f, 1f)))
    }

    // Two reindeer, the lead one first.
    for ((i, rx) in floatArrayOf(0f, 22f).withIndex()) {
        val bx = left + (rx + 6) * u
        val by = top + 9 * u
        drawOval(ink, Offset(bx, by), Size(13 * u, 5.5f * u))
        // neck and head
        drawLine(ink, Offset(bx + 2 * u, by + 1.5f * u), Offset(bx - 1.5f * u, by - 3.5f * u), strokeWidth = 2.2f * u, cap = StrokeCap.Round)
        drawCircle(ink, 2.1f * u, Offset(bx - 2.5f * u, by - 4.2f * u))
        drawLine(ink, Offset(bx - 4.5f * u, by - 4f * u), Offset(bx - 6.2f * u, by - 3.4f * u), strokeWidth = 1.6f * u, cap = StrokeCap.Round)
        // antlers
        drawLine(ink, Offset(bx - 2f * u, by - 6f * u), Offset(bx - 0.5f * u, by - 9.5f * u), strokeWidth = 1f * u, cap = StrokeCap.Round)
        drawLine(ink, Offset(bx - 1.2f * u, by - 8f * u), Offset(bx + 1.2f * u, by - 8.6f * u), strokeWidth = 1f * u, cap = StrokeCap.Round)
        drawLine(ink, Offset(bx - 3f * u, by - 6f * u), Offset(bx - 4.5f * u, by - 9f * u), strokeWidth = 1f * u, cap = StrokeCap.Round)
        // legs, galloping
        val swing = (if (i == 0) gallop else -gallop) * 2.5f * u
        drawLine(ink, Offset(bx + 2.5f * u, by + 4.5f * u), Offset(bx + 0.5f * u - swing, by + 9.5f * u), strokeWidth = 1.2f * u, cap = StrokeCap.Round)
        drawLine(ink, Offset(bx + 4f * u, by + 4.5f * u), Offset(bx + 3f * u + swing, by + 9.5f * u), strokeWidth = 1.2f * u, cap = StrokeCap.Round)
        drawLine(ink, Offset(bx + 10f * u, by + 4.5f * u), Offset(bx + 12f * u + swing, by + 9.5f * u), strokeWidth = 1.2f * u, cap = StrokeCap.Round)
        drawLine(ink, Offset(bx + 11.5f * u, by + 4.5f * u), Offset(bx + 14f * u - swing, by + 9f * u), strokeWidth = 1.2f * u, cap = StrokeCap.Round)
    }
    // reins
    drawLine(ink.copy(alpha = 0.7f), Offset(left + 8 * u, top + 9 * u), Offset(left + 62 * u, top + 10 * u), strokeWidth = 0.8f * u)

    // The sleigh with Santa and his sack.
    val sx = left + 56 * u
    val sy = top + 6 * u
    val sleigh = Path().apply {
        moveTo(sx + 2 * u, sy + 6 * u)
        lineTo(sx + 30 * u, sy + 3 * u)
        quadraticTo(sx + 34 * u, sy + 3 * u, sx + 33 * u, sy + 10 * u)
        lineTo(sx + 31 * u, sy + 15 * u)
        lineTo(sx + 8 * u, sy + 15 * u)
        quadraticTo(sx + 2 * u, sy + 14 * u, sx + 2 * u, sy + 6 * u)
        close()
    }
    // Santa: body, head, hat
    drawRoundRect(ink, Offset(sx + 13 * u, sy - 3 * u), Size(9 * u, 9 * u), androidx.compose.ui.geometry.CornerRadius(3 * u))
    drawCircle(ink, 3 * u, Offset(sx + 17.5f * u, sy - 5.5f * u))
    drawPath(Path().apply {
        moveTo(sx + 14.5f * u, sy - 7 * u); lineTo(sx + 20.5f * u, sy - 7 * u); lineTo(sx + 23.5f * u, sy - 10 * u); close()
    }, ink)
    // sack
    drawCircle(ink, 5 * u, Offset(sx + 27 * u, sy + 1 * u))
    drawPath(sleigh, ink)
    // runner with a curl at the front
    val runner = Path().apply {
        moveTo(sx + 34 * u, sy + 18 * u)
        lineTo(sx + 4 * u, sy + 18 * u)
        quadraticTo(sx - 2 * u, sy + 18 * u, sx - 1 * u, sy + 13 * u)
    }
    drawPath(runner, ink, style = line)
    drawLine(ink, Offset(sx + 10 * u, sy + 15 * u), Offset(sx + 10 * u, sy + 18 * u), strokeWidth = 1f * u)
    drawLine(ink, Offset(sx + 27 * u, sy + 15 * u), Offset(sx + 27 * u, sy + 18 * u), strokeWidth = 1f * u)
}

// Pixel sleigh for the sweater (facing left). B deer, K reins, R red, W white, G gold.
private val PIXEL_SLEIGH = listOf(
    "B.B..............RR.....",
    ".B..............RRRW....",
    "BBB.............WWW.....",
    ".BBBBBBBKKKKKKKRRRRR..GG",
    "..BBBBBB...RRRRRRRRRRRGG",
    "..B....B..GRRRRRRRRRRRR.",
    "..B....B...RRRRRRRRRRR..",
    "............G.......G...",
    "...........GGGGGGGGGGGG.",
)
private val PIXEL_SLEIGH_W = PIXEL_SLEIGH.maxOf { it.length }

private fun DrawScope.drawPixelSleigh(progress: Float, t: Float) {
    val s = (2.5f * 1.dp.toPx()).roundToInt().toFloat().coerceAtLeast(2f)
    val spriteW = PIXEL_SLEIGH_W * s
    val left = size.width - progress * (size.width + spriteW + 12 * s)
    // Bob a whole pixel at a time, so it stays crisp.
    val top = (4 * s + if (sin(t * 6f) > 0f) 0f else s).let { (it / s).roundToInt() * s }
    val snapLeft = (left / s).roundToInt() * s
    // Pixel sparkle trail behind (to the right).
    for (k in 0 until 6) {
        if (sin(t * 18f + k * 2.1f) < -0.2f) continue
        val tx = snapLeft + spriteW + (1 + k * 2) * s
        val ty = top + (3 + (k % 3)) * s
        drawRect(if (k % 2 == 0) SweaterGold else SweaterCream, Offset(tx, ty), Size(s, s))
    }
    val legFlip = sin(t * 14f) > 0f
    PIXEL_SLEIGH.forEachIndexed { row, line ->
        line.forEachIndexed { col, ch ->
            val color = when (ch) {
                'B' -> Color(0xFF7A5A3A)
                'K' -> SweaterInk
                'R' -> SweaterRed
                'W' -> SweaterCream
                'G' -> SweaterGold
                else -> null
            } ?: return@forEachIndexed
            // Legs (rows 5-6) step back and forth a pixel.
            val dx = if (row >= 5 && ch == 'B' && legFlip) (if (col < 5) 1 else -1) * s else 0f
            drawRect(color, Offset(snapLeft + col * s + dx, top + row * s), Size(s, s))
        }
    }
}
