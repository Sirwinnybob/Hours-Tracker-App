package com.example.timecard.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.ui.graphics.Color

// ─────────────────────────────────────────────────────────────────────────────
// Galaxy (Dec 2026 redesign, from the mockups Winston approved on Dec 18): an original space-opera
// look. Deep space with a nebula, drifting stars and a ringed planet behind see-through navy panels
// with cut corners, gold corner brackets and gold titles in a wide black font. The week's hours
// charge a "Jump to the weekend" card, and a day reaching its target makes a jump to light speed.
// The snowball is the armored battle ball (ui/snowball/SnowballStation.kt).
//
// Like Oregon Rain it uses the standard KKC-look timesheet and only changes the look. The drawing
// is in ui/timesheet/standard/GalaxyChrome.kt and the colors for that layout in GalaxyLook.kt.
// The theme key stays "starwars" so the Shop item and saved profiles keep working.
// ─────────────────────────────────────────────────────────────────────────────

/** Which space look is equipped. Null on TimecardColors for every other theme. */
enum class GalaxySkin(
    /** Theme key stored in profile.json (accentColor) and used by accentColorFor / ACCENT_UNLOCKS. */
    val key: String,
    val navGlass: Color,
    val navAccent: Color,
    val navPill: Color,
    val navInk: Color
) {
    Galaxy(
        key = "starwars",
        navGlass = Color(0xFF0C1222),
        navAccent = Color(0xFFFFC64A),
        navPill = Color(0xFF1B2440),
        navInk = Color(0xFF8E9AB6)
    );

    companion object {
        fun forKey(key: String?): GalaxySkin? = entries.firstOrNull { it.key == key }
    }
}

val GalaxySpace = Color(0xFF01020A)
val GalaxySpaceTo = Color(0xFF050A1C)
val GalaxyPanel = Color(0xFF0A0F1E)
val GalaxyPanelTop = Color(0xFF111A30)
val GalaxyHead = Color(0xFF111A31)
val GalaxyLine = Color(0xFF22304D)
val GalaxySteel = Color(0xFF3A4A6E)
val GalaxyGold = Color(0xFFFFC64A)
val GalaxyGoldHi = Color(0xFFFFE7A3)
val GalaxyGoldDeep = Color(0xFFB9851B)
val GalaxyOnGold = Color(0xFF1A1205)
val GalaxyInk = Color(0xFFE9EEF8)
val GalaxyDim = Color(0xFF8E9AB6)
val GalaxyFaint = Color(0xFF4A5778)
val GalaxyGreen = Color(0xFF4DFF88)
val GalaxyGreenText = Color(0xFF7DFFA6)
val GalaxyAmber = Color(0xFFFFB13B)
val GalaxyAmberText = Color(0xFFFFC870)
val GalaxyBlue = Color(0xFF46B6FF)
val GalaxyRed = Color(0xFFFF4A4A)
val GalaxyViolet = Color(0xFF8A5CFF)

val GalaxyTimecardColors = TimecardColors(
    backgroundFrom = GalaxySpace, backgroundTo = GalaxySpaceTo,
    surface = GalaxyPanel, input = Color(0xFF0E1528), hover = Color(0xFF1B2440),
    textPrimary = GalaxyInk, textHeading = GalaxyGoldHi,
    textSecondary = GalaxyDim, textTotal = GalaxyGold,
    textGreen = GalaxyGreenText, textOrange = GalaxyAmberText,
    border = GalaxyLine,
    landingGradientStart = GalaxySpace,
    landingGradientMid = Color(0xFF0A1230),
    landingGradientEnd = GalaxySpaceTo,
    tableHeader = GalaxyHead,
    chartColors = listOf(GalaxyGold, GalaxyBlue, GalaxyViolet, GalaxyGreen, GalaxyAmber, Color(0xFFFF7AA8), Color(0xFF9EDCFF)),
    accent = GalaxyGold, isRed = false, isDark = true, isOled = false, isTerminal = false,
    galaxy = GalaxySkin.Galaxy
)

internal val GalaxyMaterialColors = darkColorScheme(
    background = GalaxySpace,
    surface = GalaxyPanel,
    onBackground = GalaxyInk,
    onSurface = GalaxyInk,
    primary = GalaxyGold,
    onPrimary = GalaxyOnGold,
    secondary = GalaxyBlue,
    onSecondary = Color(0xFF04121F)
)

/** Saira wide black for display and headline text, Rajdhani for the rest. */
fun galaxyTypography(): Typography {
    val t = TimecardTypography
    val title = SairaWideFontFamily
    val f = RajdhaniFontFamily
    return Typography(
        displayLarge = t.displayLarge.copy(fontFamily = title),
        displayMedium = t.displayMedium.copy(fontFamily = title),
        displaySmall = t.displaySmall.copy(fontFamily = title),
        headlineLarge = t.headlineLarge.copy(fontFamily = title),
        headlineMedium = t.headlineMedium.copy(fontFamily = title),
        headlineSmall = t.headlineSmall.copy(fontFamily = title),
        titleLarge = t.titleLarge.copy(fontFamily = f),
        titleMedium = t.titleMedium.copy(fontFamily = f),
        titleSmall = t.titleSmall.copy(fontFamily = f),
        bodyLarge = t.bodyLarge.copy(fontFamily = f),
        bodyMedium = t.bodyMedium.copy(fontFamily = f),
        bodySmall = t.bodySmall.copy(fontFamily = f),
        labelLarge = t.labelLarge.copy(fontFamily = f),
        labelMedium = t.labelMedium.copy(fontFamily = f),
        labelSmall = t.labelSmall.copy(fontFamily = f)
    )
}
