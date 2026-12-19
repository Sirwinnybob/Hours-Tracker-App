package com.example.timecard.ui.timesheet.standard

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import com.example.timecard.ui.theme.GalaxyAmber
import com.example.timecard.ui.theme.GalaxyAmberText
import com.example.timecard.ui.theme.GalaxyDim
import com.example.timecard.ui.theme.GalaxyFaint
import com.example.timecard.ui.theme.GalaxyGold
import com.example.timecard.ui.theme.GalaxyGoldDeep
import com.example.timecard.ui.theme.GalaxyGoldHi
import com.example.timecard.ui.theme.GalaxyGreen
import com.example.timecard.ui.theme.GalaxyGreenText
import com.example.timecard.ui.theme.GalaxyInk
import com.example.timecard.ui.theme.GalaxyLine
import com.example.timecard.ui.theme.GalaxyOnGold
import com.example.timecard.ui.theme.GalaxySkin
import com.example.timecard.ui.theme.GalaxySpace
import com.example.timecard.ui.theme.GalaxySpaceTo
import com.example.timecard.ui.theme.RajdhaniFontFamily
import com.example.timecard.ui.theme.SairaWideFontFamily
import com.example.timecard.ui.theme.ShareTechMonoFontFamily
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.roundToInt

// Galaxy's colors for the standard layout, plus the plain logic behind the "Jump to the weekend"
// card (kept free of Compose so the unit tests can run it). Drawing is in GalaxyChrome.kt.

/** See-through navy panels over deep space, gold trim and titles, green for met days, amber for the rest. */
internal fun galaxyStandardLook(skin: GalaxySkin): StandardLook = StandardLook(
    isDark = true,
    background = Brush.verticalGradient(listOf(GalaxySpace, GalaxySpaceTo)),
    header = Color(0xD9070B18),
    surface = Color(0xBD0A0F1E),
    head = Color(0xCC111A31),
    line = GalaxyLine,
    border = Color(0xFF2C3B5E),
    text = GalaxyInk,
    text2 = GalaxyDim,
    empty = GalaxyFaint,
    primary = GalaxyGold,
    onPrimary = GalaxyOnGold,
    segSelected = GalaxyGold,
    onSegSelected = GalaxyOnGold,
    soft = Color(0x33FFC64A),
    softText = GalaxyGold,
    today = Color(0x24FFC64A),
    todayHead = Color(0x40FFC64A),
    weekBar = Brush.horizontalGradient(listOf(GalaxyGoldDeep, GalaxyGold, GalaxyGoldHi)),
    done = GalaxyGreen,
    doneText = GalaxyGreenText,
    doneSoft = Color(0x2E4DFF88),
    progress = GalaxyAmber,
    progressText = GalaxyAmberText,
    warn = Color(0xFFFF8A7A),
    shadow = Color(0x80000000),
    galaxy = skin,
    title = GalaxyGold,
    segTrack = Color(0xCC0C1222),
    onSegTrack = GalaxyDim,
    bodyFont = RajdhaniFontFamily,
    titleFont = SairaWideFontFamily,
    numberFont = ShareTechMonoFontFamily,
    numberScale = 1f
)

// ── Jump to the weekend ─────────────────────────────────────────────────────────────────────────

/** What the jump card shows: "8.25 hours to go", "79% charged", how full the charge bar is. */
internal data class JumpWords(val line: String, val charged: String, val fill: Float)

/** A full week ([DayTargets.WEEK_TARGET] hours) charges the jump all the way. */
internal fun jumpWords(weekTotal: Double, target: Double = DayTargets.WEEK_TARGET): JumpWords {
    val total = weekTotal.coerceAtLeast(0.0)
    val left = target - total
    val fill = (total / target).toFloat().coerceIn(0f, 1f)
    val line = when {
        total <= 0.0 -> "Charging starts with your first hours"
        abs(left) < 0.005 -> "Ready to jump"
        left > 0 -> "${jumpHours(left)} to go"
        else -> "Ready, and ${jumpHours(-left)} over"
    }
    // Round down, so it only says 100% when the week is really full.
    val pct = floor(fill * 100f + 0.0001f).toInt().coerceIn(0, 100)
    return JumpWords(line, "$pct% charged", fill)
}

/** "8.25 hours", "1 hour", "2.5 hours" (to the quarter hour people log). */
private fun jumpHours(h: Double): String {
    val hundredths = (h * 100).roundToInt()
    val n = when {
        hundredths % 100 == 0 -> (hundredths / 100).toString()
        hundredths % 10 == 0 -> String.format(java.util.Locale.US, "%.1f", hundredths / 100.0)
        else -> String.format(java.util.Locale.US, "%.2f", hundredths / 100.0)
    }
    return if (n == "1") "1 hour" else "$n hours"
}
