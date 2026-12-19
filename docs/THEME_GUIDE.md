# Hours Tracker Themes

Unlike KKCSheetTracker, Hours Tracker themes are **not** JSON files. They are Kotlin color sets
compiled into the app, unlocked as shop items, and equipped per profile. Adding a theme means
editing code.

Everything lives in `app/src/main/java/com/example/timecard/ui/theme/`:

- `Color.kt` - the raw color constants for each theme (`<Name>Background`, `<Name>Surface`, ...).
- `Theme.kt` - `TimecardColors`, the per-theme color sets, the accent-key registry
  (`accentColorFor`, `ACCENT_UNLOCKS`), and `TimecardTheme()`, which picks the final colors.
- `KkcThemeFollow.kt` - the "no theme equipped, follow KKCSheetTracker" re-tint.
- `Lcars*.kt`, `Retro*.kt` - chrome for the two full-chrome themes (LCARS, Retro). The terminal (`hacker`)
  layout lives in `ui/timesheet/terminal/` (`TerminalFrame`, `TerminalTimesheet`, `TerminalDialogs` for the
  boxed popups, `TerminalScreensModel` for the plain text rules) plus `TerminalShop.kt`, `TerminalBoard.kt`,
  `TerminalStats.kt`, `TerminalGoals.kt`, `TerminalProfile.kt`, `TerminalAlerts.kt` (mail and the alert popup),
  `TerminalPersonSheet.kt`, `TerminalSendNote.kt`, `TerminalCelebrations.kt` (confetti, badge, coins, record),
  `TerminalLogin.kt`, `TerminalSnowballThrow.kt` and `kkcnav/KkcTerminalNav.kt`. Every window is drawn inline
  in the frame; each shared screen (StatsModal, AlertModal, BadgePopup, ...) starts with an `isTerminal` early
  return to its terminal version, so other ways in get the same look.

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
  LCARS, Retro and Terminal replace the bar entirely. See "KKC navbar mirror" in `AGENTS.md`.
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

## Christmas themes (Silent Night and Christmas Sweater)

Two full themes share one layout and differ only in look: `silentnight` (navy night sky, gold
star, village, falling snow) and `sweater` (knit red and green, Fair Isle band, pixel snow).

- **Code**: `ui/theme/ChristmasTheme.kt` (colors, fonts, typography), `ui/theme/ChristmasDrawing.kt`
  (`Modifier.christmasSheet` for the older popups), `ui/timesheet/standard/ChristmasLook.kt`
  (standard-layout colors, countdown words, snow timing) and `ChristmasChrome.kt` (backdrop,
  header trim, cards, countdown, shop card, dialog trim). `TimecardColors.christmas` says which
  one is active; everything else checks that field.
- **Screens**: timesheet (backdrop, header trim, countdown and shop cards), every
  `StandardDialog` (settings, shop and the other standard popups get the backdrop and trim), and
  the older Stats, Leaderboard, Challenges, Past Alerts and profile sheets through
  `christmasSheet`. Alert popups keep their alert colors on purpose. The navbar keeps KKC's
  layout and icons and takes the theme's colors.
- **Extras** (`ChristmasExtras.kt`): Santa's sleigh crosses the header about every 40 seconds
  while the snow is awake; a "12 sleeps till Christmas" tag in the header turns into "Merry
  Christmas!" on the 25th; a snow burst plays when a day's hours reach the target; tapping the tree
  on the countdown card jingles (quiet when the phone is on silent or vibrate) and twinkles its
  lights; shaking the device makes a short flurry. The shake sensor only listens while the timesheet
  is open and a Christmas theme is on. Sound: `res/raw/christmas_jingle.wav` (made for this app).
- **Wording**: Christmas only. The countdown never says "holiday".
- **Battery**: snow runs at most 60 fps, stops 45 seconds after the last touch (any touch starts
  it again), and does not run when the system animator scale is 0 or KKC sends animations off.
  The burst, flurry and tree twinkle play for one to three seconds, also capped at 60 fps, and are
  skipped when animations are off. Popups have no moving snow.
- **Fonts**: Cinzel, Great Vibes, Silkscreen and Pixelify Sans in `res/font` (static cuts so they
  work below API 26). Licenses (OFL) are in `docs/font-licenses/`.
- **Shop catalog**: `shop_catalog.json` lives on the file server, so add these two items there
  (the prices are placeholders, set your own):

```json
{ "id": "accent_silentnight", "title": "Silent Night", "description": "A calm, starry Christmas night with falling snow.", "price": 500, "category": "theme", "icon": "⭐", "inShop": true, "isSpecial": true }
{ "id": "accent_sweater", "title": "Christmas Sweater", "description": "A knit Christmas sweater with pixel snow.", "price": 500, "category": "theme", "icon": "🎄", "inShop": true, "isSpecial": true }
```

## Oregon Rain

A calm grey rain theme (`oregonrain`). Same standard layout; misty fir ridges behind wet-glass
cards, and slow water that gathers under the header, drips onto the cards, creeps to their edges,
runs down their sides and drips on down the screen. KKCSheetTracker has the same theme with the
same water: `ui/theme/RainWater.kt` and `RainWaterDrawing.kt` are the same files in both apps
(only the package line differs), so change them in both together.

- **Code**: `ui/theme/OregonRainTheme.kt` (colors, `RainSkin`, typography),
  `ui/theme/RainWater.kt` (the water, plain Kotlin), `ui/theme/RainWaterDrawing.kt` (drawing it),
  `ui/theme/OregonRainWater.kt` (`RainScope`, `Modifier.rainLedge`, `Modifier.rainEave`,
  `RainFrontWater`), `ui/timesheet/standard/OregonRainLook.kt` (standard-layout colors, rain gauge
  words) and `OregonRainChrome.kt` (backdrop, glass cards, header line, rain gauge card, day mark,
  dialog backdrop). `TimecardColors.rain` / `StandardLook.rain` say when it is on.
- **Glass**: cards blur the fir scene through Haze, the same library as the KKC navbar's frosted
  glass. Below Android 12 Haze shows the slate tint without the blur.
- **Water**: one simulation for each window. Every `SectionCard`, the tiles inside cards (day
  tiles, the timesheet grid, Shop items, Settings tiles) and the KKC navbar or rail report their
  bounds (`rainLedge`); the thin line under the header is the eave (`rainEave`). Water lands on top
  edges at every level, so a near raindrop can stop on a day tile inside the week card. Water on a
  card is kept relative to that card, so it scrolls with it, and leaves with it. Nothing is drawn
  above the header line. Popups are their own window: `StandardDialog` gives each one its own water
  (`RainDialogScope`) on the same clock, with the line under its title bar as the eave and its
  footer as a ledge. The Stats, Challenges and Past Alerts popups do the same by hand: their
  header row is the eave, their cards are ledges, and `RainFrontWater` draws over the sheet.
- **Physics**: drops fall with air drag (small ones slower), lean with the wind and ring as they
  fall; a heavy drop throws a droplet or two when it lands; a drop that lets go leaves a tiny one
  behind and what stays bounces; corner drops slide a little in under the card; rivulets run faster
  when heavier and leave small drops clinging on the side, which the next run picks up. Round a
  bottom corner a run slows and its drop stays pressed to the curve, then on the last part sags,
  as one outline, into the drop that hangs under the card (`drawSaggingDrop`).
- **Rain gauge card**: the week's hours as water in a gauge, "2 hours to a full week".
- **Battery**: runs on the Christmas clock: at most 60 fps, asleep 45 seconds after the last touch,
  still when the system animator scale is 0 or KKC sends animations off. The fir scene is drawn
  once and cached; the far rain is its own layer, so raindrops never make the glass re-blur.
- **Shop catalog**: add to `shop_catalog.json` on the file server (the price is a placeholder):

```json
{ "id": "accent_oregonrain", "title": "Oregon Rain", "description": "A calm grey rain that gathers and drips down the screen.", "price": 500, "category": "theme", "icon": "🌧️", "inShop": true, "isSpecial": true }
```

## Galaxy

An original space-opera theme. The key is still `starwars` (Shop item `accent_starwars`), so
people who own it keep it; the name shown everywhere is Galaxy. Same standard layout; deep space
behind see-through navy panels with two cut corners, gold brackets and gold titles.

- **Code**: `ui/theme/GalaxyTheme.kt` (colors, `GalaxySkin`, typography),
  `ui/timesheet/standard/GalaxyLook.kt` (standard-layout colors, "Jump to the weekend" words) and
  `GalaxyChrome.kt` (space backdrop, panels, header line, jump card, day mark, dialog backdrop,
  the light-speed jump). `TimecardColors.galaxy` / `StandardLook.galaxy` say when it is on.
- **Space**: a nebula and a ringed planet with a moon, drawn once and cached; stars at three depths
  drift slowly left and twinkle on their own layer.
- **Jump to the weekend card**: the week's hours charge the jump, "8.25 hours to go", "79% charged",
  ten gold cells. A full week is 40 hours.
- **Light speed**: when a day's hours reach the target the stars stretch into lines that rush out
  from the middle (same trigger as the Christmas snow burst).
- **Snowball**: the armored battle ball (`ui/snowball/SnowballStation.kt`, the same file in
  KKCSheetTracker). It drifts in, charges one glowing port, fires a fast icy ball that grows toward
  the screen and bursts with rays and ice shards. The throw takes 3.8 s instead of the usual time.
- **Fonts**: Saira (a static wide black cut, renamed "Saira Wide Black") for titles, Rajdhani for
  text and Share Tech Mono for hours. Licenses (OFL) are in `docs/font-licenses/`.
- **Battery**: runs on the Christmas clock, like Oregon Rain.
- **Keep it original**: no names, logos, characters, ships, lettering or opening text from any film.
