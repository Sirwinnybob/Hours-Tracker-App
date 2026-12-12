package com.example.timecard.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import com.example.timecard.R

// ─────────────────────────────────────────────────────────────────────────────
// Christmas themes (Dec 2026): "Silent Night" and "Christmas Sweater".
//
// Both share one layout (the standard KKC-look timesheet) and differ only in look:
// colors, fonts, card decoration, the scene behind the cards and the header trim.
// The decoration and the snow live in ui/timesheet/standard/ChristmasChrome.kt;
// this file holds the colors, fonts and the [ChristmasSkin] marker that
// TimecardColors carries (TimecardColors.christmas).
//
// Wording rule from Winston: Christmas, never "Happy Holidays".
// Fonts are OFL (docs/font-licenses). Cinzel and Pixelify Sans are static
// instances cut from the variable fonts so they work on API 24–25.
// ─────────────────────────────────────────────────────────────────────────────

/** Which Christmas look is equipped. Null on TimecardColors for every other theme. */
enum class ChristmasSkin(
    /** Theme key stored in profile.json (accentColor) and used by accentColorFor / ACCENT_UNLOCKS. */
    val key: String,
    /** Navbar glass, selected color, pill and label color (kkcnav/KkcNavBarStyle via TimecardApp). */
    val navGlass: Color,
    val navAccent: Color,
    val navPill: Color,
    val navInk: Color
) {
    SilentNight(
        key = "silentnight",
        navGlass = Color(0xFF16234D),
        navAccent = Color(0xFFE8C873),
        navPill = Color(0xFF2A3B73),
        navInk = Color(0xFFC9D7F0)
    ),
    Sweater(
        key = "sweater",
        navGlass = Color(0xFF1E6B3A),
        navAccent = Color(0xFFC62828),
        navPill = Color(0xFF134D29),
        navInk = Color(0xFFD5EBDB)
    );

    companion object {
        fun forKey(key: String?): ChristmasSkin? = entries.firstOrNull { it.key == key }
    }
}

// --- Silent Night: starry night, guiding star, frosted navy glass with snow caps ---
val SilentNightGold = Color(0xFFE8C873)
val SilentNightIce = Color(0xFFBFE3FF)
val SilentNightCream = Color(0xFFF4F1E8)
val SilentNightDim = Color(0xFF9FB3D9)
val SilentNightSky = Color(0xFF0A1230)
val SilentNightSkyTo = Color(0xFF1E2E63)
val SilentNightCard = Color(0xFF16234D)
val SilentNightGreen = Color(0xFF9BE7B8)

// --- Christmas Sweater: red knit, cream panels, green stitching, pixel lettering ---
val SweaterRed = Color(0xFFC62828)
val SweaterRedDark = Color(0xFF9E1B1B)
val SweaterGreen = Color(0xFF1E6B3A)
val SweaterGreenDark = Color(0xFF134D29)
val SweaterCream = Color(0xFFF5EBDA)
val SweaterCreamDark = Color(0xFFE6D6BC)
val SweaterInk = Color(0xFF2A1A12)
val SweaterBrown = Color(0xFF7A5A3A)
val SweaterGold = Color(0xFFE0A800)

val SilentNightTimecardColors = TimecardColors(
    backgroundFrom = SilentNightSky, backgroundTo = SilentNightSkyTo,
    surface = SilentNightCard, input = Color(0xFF1D2C5C), hover = Color(0xFF2A3B73),
    textPrimary = SilentNightCream, textHeading = SilentNightCream,
    textSecondary = SilentNightDim, textTotal = SilentNightGold,
    textGreen = SilentNightGreen, textOrange = Color(0xFFFFB74D),
    border = Color(0xFF3A4C85),
    landingGradientStart = Color(0xFF0A1230),
    landingGradientMid = Color(0xFF1E2E63),
    landingGradientEnd = Color(0xFF2B3F80),
    tableHeader = Color(0xFF1D2C5C),
    chartColors = listOf(SilentNightGold, SilentNightIce, SilentNightGreen, Color(0xFFFFC4BA), Color(0xFFC9A7FF)),
    accent = SilentNightGold, isRed = false, isDark = true, isOled = false, isTerminal = false,
    christmas = ChristmasSkin.SilentNight
)

val SweaterTimecardColors = TimecardColors(
    backgroundFrom = SweaterRed, backgroundTo = SweaterRedDark,
    surface = SweaterCream, input = Color(0xFFFFF8EC), hover = SweaterCreamDark,
    textPrimary = SweaterInk, textHeading = SweaterGreenDark,
    textSecondary = SweaterBrown, textTotal = SweaterRed,
    textGreen = SweaterGreen, textOrange = Color(0xFFB35900),
    border = SweaterGreen,
    landingGradientStart = SweaterRed,
    landingGradientMid = SweaterRedDark,
    landingGradientEnd = SweaterGreenDark,
    tableHeader = SweaterGreen,
    chartColors = listOf(SweaterRed, SweaterGreen, SweaterGold, SweaterBrown, SweaterGreenDark),
    accent = SweaterRed, isRed = false, isDark = false, isOled = false, isTerminal = false,
    christmas = ChristmasSkin.Sweater
)

internal val SilentNightMaterialColors = darkColorScheme(
    background = SilentNightSky,
    surface = SilentNightCard,
    onBackground = SilentNightCream,
    onSurface = SilentNightCream,
    primary = SilentNightGold,
    onPrimary = Color(0xFF1B1405),
    secondary = SilentNightIce,
    onSecondary = SilentNightSky
)

internal val SweaterMaterialColors = lightColorScheme(
    background = SweaterCream,
    surface = SweaterCream,
    onBackground = SweaterInk,
    onSurface = SweaterInk,
    primary = SweaterRed,
    onPrimary = SweaterCream,
    secondary = SweaterGreen,
    onSecondary = SweaterCream
)

// --- Fonts ---
val CinzelFontFamily = FontFamily(
    Font(R.font.cinzel_semibold, FontWeight.SemiBold),
    Font(R.font.cinzel_bold, FontWeight.Bold)
)

val GreatVibesFontFamily = FontFamily(
    Font(R.font.great_vibes, FontWeight.Normal)
)

val SilkscreenFontFamily = FontFamily(
    Font(R.font.silkscreen, FontWeight.Normal),
    Font(R.font.silkscreen_bold, FontWeight.Bold)
)

val PixelifySansFontFamily = FontFamily(
    Font(R.font.pixelify_sans_regular, FontWeight.Normal),
    Font(R.font.pixelify_sans_bold, FontWeight.Bold)
)

/** Body font of each look (cards, dialogs, settings). Titles use [christmasTitleFont]. */
fun christmasBodyFont(skin: ChristmasSkin): FontFamily = when (skin) {
    ChristmasSkin.SilentNight -> OutfitFontFamily
    ChristmasSkin.Sweater -> PixelifySansFontFamily
}

/** Card titles and the brand line. */
fun christmasTitleFont(skin: ChristmasSkin): FontFamily = when (skin) {
    ChristmasSkin.SilentNight -> CinzelFontFamily
    ChristmasSkin.Sweater -> SilkscreenFontFamily
}

/** Hour figures: JetBrains Mono for Silent Night, VT323 (pixel terminal) for the Sweater. */
fun christmasNumberFont(skin: ChristmasSkin): FontFamily = when (skin) {
    ChristmasSkin.SilentNight -> JetBrainsMonoFontFamily
    ChristmasSkin.Sweater -> VT323FontFamily
}

/** Material typography for dialogs and stock controls: the standard sizes in the look's body font. */
fun christmasTypography(skin: ChristmasSkin): Typography {
    val t = TimecardTypography
    val f = christmasBodyFont(skin)
    return Typography(
        displayLarge = t.displayLarge.copy(fontFamily = f),
        displayMedium = t.displayMedium.copy(fontFamily = f),
        displaySmall = t.displaySmall.copy(fontFamily = f),
        headlineLarge = t.headlineLarge.copy(fontFamily = christmasTitleFont(skin)),
        headlineMedium = t.headlineMedium.copy(fontFamily = christmasTitleFont(skin)),
        headlineSmall = t.headlineSmall.copy(fontFamily = christmasTitleFont(skin)),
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
