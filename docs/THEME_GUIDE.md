# Hours Tracker Themes

Unlike KKCSheetTracker, Hours Tracker themes are **not** JSON files. They are Kotlin color sets
compiled into the app, unlocked as shop items, and equipped per profile. Adding a theme means
editing code.

Everything lives in `app/src/main/java/com/example/timecard/ui/theme/`:

- `Color.kt` - the raw color constants for each theme (`<Name>Background`, `<Name>Surface`, ...).
- `Theme.kt` - `TimecardColors`, the per-theme color sets, the accent-key registry
  (`accentColorFor`, `ACCENT_UNLOCKS`), and `TimecardTheme()`, which picks the final colors.
- `KkcThemeFollow.kt` - the "no theme equipped, follow KKCSheetTracker" re-tint.
- `Lcars*.kt`, `Retro*.kt` - chrome for the two full-chrome themes (LCARS, Retro).

## How a theme is chosen

1. The base mode is `ThemeMode` Light, Dark or Oled (the moon toggle).
2. If the profile has an immersive theme equipped, its **accent key** (stored in `profile.json`
   as the accent color) overrides the base in `TimecardTheme()`'s `when (accentKey)` block.
   Some themes pick a variant from the base mode (Midnight/Twilight, Ocean/Isle, Red/Light Red,
   Hacker); others force light or dark (Sunrise is always light, Sunset is always dark).
3. If no theme is equipped and KKC launched the app, the standard palette is re-tinted with
   KKC's colors (`followingKkc`). An equipped theme is never touched by this.

Current accent keys: `orange` (Sunrise), `purple`/`midnight` (Twilight/Midnight), `teal`/`ocean`
(Isle/Ocean), `gold` (Daybreak), `red`, `hacker`, `sunset`, `lcars`, `starwars`, `retro`.

## Adding a theme

1. **Colors** - in `Color.kt`, add the constants for the theme: `Background`, `BackgroundTo`,
   `Surface`, `Input`, `Border`, `TextPrimary`, `TextHeading`, `TextSecondary`, `TextTotal`,
   `Accent`, plus landing-gradient stops and chart colors if the theme needs its own. Add `Oled*`
   constants if the theme has an OLED variant.
2. **Color set** - in `Theme.kt`, add a `val <Name>TimecardColors = TimecardColors(...)`
   (and `<Name>OledTimecardColors` if needed). Set `isDark` / `isOled` / `isRed` / `isTerminal`
   correctly: other code branches on these flags. `isLcars` and `isRetro` also change typography
   and shapes, so most themes should leave them `false`.
3. **Material scheme** - add a matching `lightColorScheme` / `darkColorScheme`
   (`<Name>MaterialColors`) so stock Material controls match. Use `onPrimary = Color.Black` when
   the accent is bright.
4. **Wire it up** - add a case to the `when (accentKey)` block in `TimecardTheme()`.
5. **Register the key** - add the key to `accentColorFor()` (returns the accent color; this is
   also how the app decides that a theme is equipped) and a `Triple(key, color, "accent_<name>")`
   to `ACCENT_UNLOCKS`. The third value is the inventory/shop item id that unlocks the theme.
6. **Labels and previews** - the display-name maps in `ui/profile/SettingsModal.kt`,
   `RetroProfile.kt` and `StandardSettings.kt`, and the preview background map in
   `ui/shop/StandardShop.kt`, list themes by key. Add the new key to each.
7. **Shop item** - the item with id `accent_<name>` and category `theme` must exist in the shop
   catalog for people to buy it. This guide does not cover where the catalog is defined; check
   how the existing `accent_*` items are created.
8. **Tests** - add the key to the list in `KkcNavBarStyleTest` (it checks every theme key maps to
   the Hours Tracker nav-bar source) and run the unit tests.

## Things that depend on the theme

- **KKC navbar mirror** - an equipped theme colors the mirrored KKC navbar from its own colors
  (`kkcNavColorsFromHt`: accent, `textSecondary`, hover pill, surface, error), never bold mode.
  LCARS and Retro replace the bar entirely. See "KKC navbar mirror" in `AGENTS.md`.
- **Launch accent cache** - `LaunchAccentCache` remembers the equipped theme so the next launch
  from KKC opens with the right look before the profile loads.
- **Typography and shape** - LCARS, Retro and terminal (Hacker) themes swap typography and use
  square or pill shapes (`timecardShape`). A plain color theme keeps Inter and the standard shapes.

## Checks

- Text contrast: `textPrimary` / `textHeading` against `surface` and `backgroundTo`, in both the
  normal and OLED variants.
- `textGreen` and `textOrange` are reused for status text; keep them readable on the theme's
  surface (the standard themes reuse `LightTextGreen` / `DarkTextGreen`).
- Switch the moon toggle (Light, Dark, OLED) with the theme equipped and confirm the variant you
  intended appears.
