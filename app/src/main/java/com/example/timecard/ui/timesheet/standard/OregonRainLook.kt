package com.example.timecard.ui.timesheet.standard

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import com.example.timecard.ui.theme.JetBrainsMonoFontFamily
import com.example.timecard.ui.theme.OregonDim
import com.example.timecard.ui.theme.OregonFaint
import com.example.timecard.ui.theme.OregonGood
import com.example.timecard.ui.theme.OregonInk
import com.example.timecard.ui.theme.OregonMoss
import com.example.timecard.ui.theme.OregonOnMoss
import com.example.timecard.ui.theme.OregonRainBlue
import com.example.timecard.ui.theme.OutfitFontFamily
import com.example.timecard.ui.theme.RainSkin
import kotlin.math.abs
import kotlin.math.roundToInt

// Oregon Rain's colors for the standard layout, plus the plain logic behind the rain gauge (kept
// free of Compose so the unit tests can run it). Drawing is in OregonRainChrome.kt.

/** Glass cards: see-through slate, so the blurred firs show. */
internal fun oregonRainStandardLook(skin: RainSkin): StandardLook = StandardLook(
    isDark = true,
    background = Brush.verticalGradient(listOf(Color(0xFF2E363C), Color(0xFF3C464D), Color(0xFF55616A), Color(0xFF6B777E))),
    header = Color(0xB81E262B),
    surface = Color(0xB8242D32),
    head = Color(0x80303B41),
    line = Color(0x33C6D3DA),
    border = Color(0x3DC6D3DA),
    text = OregonInk,
    text2 = OregonDim,
    empty = OregonFaint,
    primary = OregonMoss,
    onPrimary = OregonOnMoss,
    segSelected = OregonMoss,
    onSegSelected = OregonOnMoss,
    soft = Color(0x5C5E7A5B),
    softText = OregonMoss,
    today = Color(0x29A8C4D4),
    todayHead = Color(0x3DA8C4D4),
    weekBar = Brush.horizontalGradient(listOf(Color(0xFF86A882), OregonMoss, OregonRainBlue)),
    done = OregonGood,
    doneText = OregonGood,
    doneSoft = Color(0x2EA6D8B4),
    progress = OregonRainBlue,
    progressText = OregonRainBlue,
    warn = Color(0xFFF0B9AD),
    shadow = Color(0x59000000),
    rain = skin,
    title = OregonInk,
    segTrack = Color(0xB31E262B),
    onSegTrack = OregonDim,
    bodyFont = OutfitFontFamily,
    titleFont = OutfitFontFamily,
    numberFont = JetBrainsMonoFontFamily,
    numberScale = 1f
)

// ── Rain gauge ──────────────────────────────────────────────────────────────────────────────────

/** What the rain gauge card shows for the week's hours. */
internal data class RainGaugeWords(val number: String, val line: String, val fill: Float)

/** "38", "2 hours to a full week", 0.95. A full week is [DayTargets.WEEK_TARGET] hours. */
internal fun rainGaugeWords(weekTotal: Double, target: Double = DayTargets.WEEK_TARGET): RainGaugeWords {
    val total = weekTotal.coerceAtLeast(0.0)
    val left = target - total
    val line = when {
        total <= 0.0 -> "Empty so far this week"
        abs(left) < 0.05 -> "A full week"
        left > 0 -> "${gaugeHours(left)} to a full week"
        else -> "Full, and ${gaugeHours(-left)} over"
    }
    return RainGaugeWords(gaugeNumber(total), line, (total / target).toFloat().coerceIn(0f, 1f))
}

private fun gaugeNumber(h: Double): String {
    val tenths = (h * 10).roundToInt()
    return if (tenths % 10 == 0) (tenths / 10).toString() else String.format(java.util.Locale.US, "%.1f", tenths / 10.0)
}

private fun gaugeHours(h: Double): String {
    val n = gaugeNumber(h)
    return if (n == "1") "1 hour" else "$n hours"
}
