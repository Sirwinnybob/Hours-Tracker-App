package com.example.timecard.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.ui.graphics.Color

// ─────────────────────────────────────────────────────────────────────────────
// Oregon Rain (Dec 2026): a calm grey rain theme. Misty fir ridges behind wet-glass cards, slow
// water that gathers under the header, drips onto the cards, creeps to their edges and runs down
// their sides. KKCSheetTracker has the same theme with the same water (RainWater.kt in both apps).
//
// Like the Christmas themes it uses the standard KKC-look timesheet and only changes the look:
// colors, Outfit lettering, glass cards, the scene and the water. The drawing is in
// ui/timesheet/standard/OregonRainChrome.kt and the water in OregonRainWater.kt (this package).
// ─────────────────────────────────────────────────────────────────────────────

/** Which rain look is equipped. Null on TimecardColors for every other theme. */
enum class RainSkin(
    /** Theme key stored in profile.json (accentColor) and used by accentColorFor / ACCENT_UNLOCKS. */
    val key: String,
    val navGlass: Color,
    val navAccent: Color,
    val navPill: Color,
    val navInk: Color
) {
    OregonRain(
        key = "oregonrain",
        navGlass = Color(0xFF232C31),
        navAccent = Color(0xFFA9C9A4),
        navPill = Color(0xFF34413A),
        navInk = Color(0xFFC3CFD6)
    );

    companion object {
        fun forKey(key: String?): RainSkin? = entries.firstOrNull { it.key == key }
    }
}

// Moss, rain and lichen on wet slate.
val OregonMoss = Color(0xFFA9C9A4)
val OregonRainBlue = Color(0xFFA8C4D4)
val OregonLichen = Color(0xFFCFC9A6)
val OregonInk = Color(0xFFE7EDF0)
val OregonDim = Color(0xFF9FB0B9)
val OregonFaint = Color(0xFF66757E)
val OregonGood = Color(0xFFA6D8B4)
val OregonOnMoss = Color(0xFF132017)
val OregonSlate = Color(0xFF2E363C)
val OregonSlateTo = Color(0xFF6B777E)
val OregonGlass = Color(0xFF242D32)
val OregonCoin = Color(0xFFE4CF8A)

val OregonRainTimecardColors = TimecardColors(
    backgroundFrom = OregonSlate, backgroundTo = Color(0xFF55616A),
    surface = OregonGlass, input = Color(0xFF2C363C), hover = Color(0xFF34413A),
    textPrimary = OregonInk, textHeading = OregonInk,
    textSecondary = OregonDim, textTotal = OregonMoss,
    textGreen = OregonGood, textOrange = OregonLichen,
    border = Color(0xFF4A575E),
    landingGradientStart = OregonSlate,
    landingGradientMid = Color(0xFF3C464D),
    landingGradientEnd = Color(0xFF55616A),
    tableHeader = Color(0xFF2C363C),
    chartColors = listOf(OregonMoss, OregonRainBlue, OregonLichen, Color(0xFFD3B8A8), Color(0xFFB7A9C9)),
    accent = OregonMoss, isRed = false, isDark = true, isOled = false, isTerminal = false,
    rain = RainSkin.OregonRain
)

internal val OregonRainMaterialColors = darkColorScheme(
    background = OregonSlate,
    surface = OregonGlass,
    onBackground = OregonInk,
    onSurface = OregonInk,
    primary = OregonMoss,
    onPrimary = OregonOnMoss,
    secondary = OregonRainBlue,
    onSecondary = Color(0xFF14212A)
)

/** Outfit everywhere (titles SemiBold), JetBrains Mono stays on the hour figures. */
fun oregonRainTypography(): Typography {
    val t = TimecardTypography
    val f = OutfitFontFamily
    return Typography(
        displayLarge = t.displayLarge.copy(fontFamily = f),
        displayMedium = t.displayMedium.copy(fontFamily = f),
        displaySmall = t.displaySmall.copy(fontFamily = f),
        headlineLarge = t.headlineLarge.copy(fontFamily = f),
        headlineMedium = t.headlineMedium.copy(fontFamily = f),
        headlineSmall = t.headlineSmall.copy(fontFamily = f),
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
