package com.example.timecard.ui.timesheet.standard

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import com.example.timecard.ui.theme.ChristmasSkin
import com.example.timecard.ui.theme.JetBrainsMonoFontFamily
import com.example.timecard.ui.theme.SilentNightCream
import com.example.timecard.ui.theme.SilentNightDim
import com.example.timecard.ui.theme.SilentNightGold
import com.example.timecard.ui.theme.SilentNightGreen
import com.example.timecard.ui.theme.SilentNightIce
import com.example.timecard.ui.theme.SilentNightSky
import com.example.timecard.ui.theme.SilentNightSkyTo
import com.example.timecard.ui.theme.SweaterBrown
import com.example.timecard.ui.theme.SweaterCream
import com.example.timecard.ui.theme.SweaterGreen
import com.example.timecard.ui.theme.SweaterGreenDark
import com.example.timecard.ui.theme.SweaterInk
import com.example.timecard.ui.theme.SweaterRed
import com.example.timecard.ui.theme.SweaterRedDark
import com.example.timecard.ui.theme.VT323FontFamily
import com.example.timecard.ui.theme.christmasBodyFont
import com.example.timecard.ui.theme.christmasTitleFont
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import kotlin.math.PI
import kotlin.math.sin
import kotlin.random.Random

// The two Christmas looks for the standard layout, plus the plain logic behind the countdown and
// the snow (kept free of Compose so the unit tests can run it). Drawing is in ChristmasChrome.kt.

/** Standard-layout colors and fonts for a Christmas theme. Cards are see-through on Silent Night so the sky shows. */
internal fun christmasStandardLook(skin: ChristmasSkin): StandardLook = when (skin) {
    ChristmasSkin.SilentNight -> StandardLook(
        isDark = true,
        background = Brush.verticalGradient(listOf(SilentNightSky, SilentNightSkyTo)),
        header = Color(0xCC0A1230),
        surface = Color(0xD916234D),
        head = Color(0xD91D2C5C),
        line = Color(0x33BFE3FF),
        border = Color(0x59BFE3FF),
        text = SilentNightCream,
        text2 = SilentNightDim,
        empty = Color(0xFF5D6F99),
        primary = SilentNightGold,
        onPrimary = Color(0xFF1B1405),
        segSelected = SilentNightGold,
        onSegSelected = Color(0xFF1B1405),
        soft = Color(0xFF2A3B73),
        softText = SilentNightIce,
        today = Color(0xE61D2C5C),
        todayHead = Color(0x26E8C873),
        weekBar = Brush.horizontalGradient(listOf(Color(0xFFC9A24A), SilentNightGold, Color(0xFFFFF1C4))),
        done = SilentNightGreen,
        doneText = SilentNightGreen,
        doneSoft = Color(0x2E9BE7B8),
        progress = SilentNightGold,
        progressText = SilentNightGold,
        warn = Color(0xFFFFC4BA),
        shadow = Color(0x66000000),
        christmas = skin,
        title = SilentNightCream,
        segTrack = Color(0xD91D2C5C),
        onSegTrack = SilentNightIce,
        bodyFont = christmasBodyFont(skin),
        titleFont = christmasTitleFont(skin),
        numberFont = JetBrainsMonoFontFamily,
        numberScale = 1f
    )
    ChristmasSkin.Sweater -> StandardLook(
        isDark = false,
        background = Brush.verticalGradient(listOf(SweaterRed, SweaterRedDark)),
        header = SweaterCream,
        surface = SweaterCream,
        head = Color(0xFFEFE2CC),
        line = Color(0xFFE0CFAF),
        border = SweaterGreen,
        text = SweaterInk,
        text2 = SweaterBrown,
        empty = Color(0xFFB59D74),
        primary = SweaterRed,
        onPrimary = SweaterCream,
        segSelected = SweaterRed,
        onSegSelected = SweaterCream,
        soft = Color(0xFFDCEBDD),
        softText = SweaterGreenDark,
        today = Color(0xFFFBE3E0),
        todayHead = Color(0x26C62828),
        weekBar = Brush.horizontalGradient(listOf(SweaterRed, SweaterRedDark)),
        done = SweaterGreen,
        doneText = SweaterGreenDark,
        doneSoft = Color(0xFFDCEBDD),
        progress = SweaterRed,
        progressText = SweaterRedDark,
        warn = SweaterRedDark,
        shadow = Color(0x40000000),
        christmas = skin,
        title = SweaterRed,
        segTrack = SweaterGreen,
        onSegTrack = SweaterCream,
        bodyFont = christmasBodyFont(skin),
        titleFont = christmasTitleFont(skin),
        numberFont = VT323FontFamily,
        numberScale = 1.45f
    )
}

// ── Countdown ───────────────────────────────────────────────────────────────────────────────────

/** Whole days from [today] to the next Dec 25 (0 on Christmas Day, then counts to next year's). */
internal fun daysUntilChristmas(today: LocalDate): Int {
    val thisYear = LocalDate.of(today.year, 12, 25)
    val target = if (today.isAfter(thisYear)) LocalDate.of(today.year + 1, 12, 25) else thisYear
    return ChronoUnit.DAYS.between(today, target).toInt()
}

/** The countdown card's words: small label over the number, the big word beside it, and the line under it. */
internal data class CountdownWords(val label: String, val word: String, val line: String)

internal fun countdownWords(skin: ChristmasSkin, days: Int, firstName: String?): CountdownWords {
    val name = firstName?.trim()?.takeIf { it.isNotEmpty() }
    return when (skin) {
        ChristmasSkin.SilentNight -> when (days) {
            0 -> CountdownWords("TODAY IS", "Christmas", "“Christ the Savior is born”")
            1 -> CountdownWords("ONE NIGHT UNTIL", "Christmas", "“Christ the Savior is born”")
            else -> CountdownWords("NIGHTS UNTIL", "Christmas", "“Christ the Savior is born”")
        }
        ChristmasSkin.Sweater -> {
            val line = if (name != null) "Merry Christmas, $name!" else "Merry Christmas!"
            when (days) {
                0 -> CountdownWords("IT'S", "CHRISTMAS", line)
                1 -> CountdownWords("DAY TO", "CHRISTMAS", line)
                else -> CountdownWords("DAYS TO", "CHRISTMAS", line)
            }
        }
    }
}

// ── Snow: when it runs and how it moves ─────────────────────────────────────────────────────────

/** Snow stops after this long without a touch, to save battery. Any touch starts it again. */
internal const val SNOW_IDLE_MS = 45_000L

/** Snow never draws faster than 60 fps. A 60 Hz screen draws every frame; a 120 Hz screen every other one. */
internal const val SNOW_MIN_FRAME_NANOS = 15_500_000L

/**
 * Whether snow should be falling. Off when the system animator scale is 0 (Developer options / battery
 * saver), when KKC sent "animations off", or once nobody has touched the screen for [SNOW_IDLE_MS].
 */
internal fun snowShouldRun(nowMs: Long, lastTouchMs: Long, motionAllowed: Boolean, kkcAnimDisabled: Boolean): Boolean =
    motionAllowed && !kkcAnimDisabled && nowMs - lastTouchMs < SNOW_IDLE_MS

/** True when enough time has passed since the last drawn frame to draw another (60 fps cap). */
internal fun snowFrameDue(frameNanos: Long, lastDrawnNanos: Long): Boolean =
    lastDrawnNanos == 0L || frameNanos - lastDrawnNanos >= SNOW_MIN_FRAME_NANOS

/**
 * A fixed set of flakes in unit space (x and y from 0 to 1, so rotation keeps them). [step] moves them;
 * a flake that falls off the bottom comes back at the top. No allocation per frame.
 */
internal class SnowField(val count: Int, seed: Int = 25) {
    val x = FloatArray(count)
    val y = FloatArray(count)
    /** Radius in dp. */
    val radius = FloatArray(count)
    /** Fall speed in screen heights per second. */
    private val speed = FloatArray(count)
    private val sway = FloatArray(count)
    private val phase = FloatArray(count)
    val alpha = FloatArray(count)
    private var time = 0f

    init {
        val r = Random(seed)
        for (i in 0 until count) {
            val depth = r.nextFloat() // 0 far, 1 near
            x[i] = r.nextFloat()
            y[i] = r.nextFloat()
            radius[i] = 1.2f + depth * 2.6f
            speed[i] = 0.025f + depth * 0.05f
            sway[i] = 0.004f + r.nextFloat() * 0.01f
            phase[i] = r.nextFloat() * (2f * PI.toFloat())
            alpha[i] = 0.45f + depth * 0.5f
        }
    }

    /** Advance by [dtSeconds] (clamped, so a long pause doesn't make the flakes jump). */
    fun step(dtSeconds: Float) {
        val dt = dtSeconds.coerceIn(0f, 0.1f)
        time += dt
        for (i in 0 until count) {
            y[i] += speed[i] * dt
            x[i] += sway[i] * sin(time * 0.8f + phase[i]) * dt
            if (y[i] > 1.02f) {
                y[i] -= 1.04f
            }
            if (x[i] < -0.02f) x[i] += 1.04f else if (x[i] > 1.02f) x[i] -= 1.04f
        }
    }
}

// ── Extras: countdown tag, sleigh, snow burst, shake ────────────────────────────────────────────

/** The small tag in the header: "12 sleeps till Christmas" ("12 sleeps" on a narrow phone), then "Merry Christmas!" on the day. */
internal fun sleepsTag(skin: ChristmasSkin, days: Int, compact: Boolean = false): String {
    val text = when {
        days == 0 -> "Merry Christmas!"
        compact -> if (days == 1) "1 sleep" else "$days sleeps"
        days == 1 -> "1 sleep till Christmas"
        else -> "$days sleeps till Christmas"
    }
    return if (skin == ChristmasSkin.Sweater) text.uppercase() else text
}

/** Santa's sleigh crosses the header once every [SLEIGH_PERIOD_S] seconds of snow time. */
internal const val SLEIGH_PERIOD_S = 40f
internal const val SLEIGH_FLIGHT_S = 7f
private const val SLEIGH_FIRST_S = 6f

/**
 * How far across the header the sleigh is (0 at the right edge, 1 off the left), or null when it isn't
 * flying. Driven by the Christmas clock, so it only flies while the snow is awake.
 */
internal fun sleighProgress(seconds: Float): Float? {
    if (seconds < SLEIGH_FIRST_S) return null
    val phase = (seconds - SLEIGH_FIRST_S) % SLEIGH_PERIOD_S
    return if (phase < SLEIGH_FLIGHT_S) phase / SLEIGH_FLIGHT_S else null
}

/**
 * True when a day that wasn't met before is met now (its hours reached the target), which sets off the
 * snow burst. [before] is null on the first look at a week, so opening the app never bursts.
 */
internal fun dayJustMet(before: List<Boolean>?, after: List<Boolean>): Boolean =
    before != null && before.size == after.size && after.indices.any { after[it] && !before[it] }

/**
 * Spots a shake from accelerometer readings: two hard jolts (over [SHAKE_G] g) within [SHAKE_WINDOW_MS],
 * then a rest of [SHAKE_COOLDOWN_MS] so one shake makes one flurry.
 */
internal class ShakeDetector {
    private var firstJoltMs = -1L
    private var lastShakeMs = -SHAKE_COOLDOWN_MS

    /** Feed one reading in m/s². Returns true when it completes a shake. */
    fun onReading(x: Float, y: Float, z: Float, nowMs: Long): Boolean {
        val g = kotlin.math.sqrt(x * x + y * y + z * z) / 9.81f
        if (g < SHAKE_G || nowMs - lastShakeMs < SHAKE_COOLDOWN_MS) return false
        if (firstJoltMs < 0 || nowMs - firstJoltMs > SHAKE_WINDOW_MS) {
            firstJoltMs = nowMs
            return false
        }
        if (nowMs - firstJoltMs < SHAKE_MIN_GAP_MS) return false
        firstJoltMs = -1L
        lastShakeMs = nowMs
        return true
    }

    companion object {
        const val SHAKE_G = 2.2f
        const val SHAKE_WINDOW_MS = 700L
        const val SHAKE_MIN_GAP_MS = 80L
        const val SHAKE_COOLDOWN_MS = 2_500L
    }
}
