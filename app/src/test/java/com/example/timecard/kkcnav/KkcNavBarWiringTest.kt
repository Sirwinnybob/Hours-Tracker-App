package com.example.timecard.kkcnav

import java.io.File
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class KkcNavBarWiringTest {

    private fun read(relative: String): String {
        var dir = File(System.getProperty("user.dir") ?: ".").absoluteFile
        repeat(6) {
            val candidate = File(dir, "app/src/main/$relative")
            if (candidate.exists()) return candidate.readText()
            val direct = File(dir, "src/main/$relative")
            if (direct.exists()) return direct.readText()
            dir = dir.parentFile ?: return@repeat
        }
        error("Unable to locate $relative")
    }

    @Test
    fun mainActivityParsesThePayloadOnlyWhenLaunchedByKkc() {
        val src = read("java/com/example/timecard/MainActivity.kt")
        assertTrue(src.contains("if (launchedByKkc) KkcNavBarPayload.parse"))
        assertTrue(src.contains("kkcNavBar = kkcNavBar"))
    }

    @Test
    fun timecardAppIsTheHazeSourceAndDrawsTheBarOverlay() {
        val src = read("java/com/example/timecard/TimecardApp.kt")
        assertTrue(src.contains("hazeSource(kkcHazeState)"))
        assertTrue(src.contains("KkcNavBar("))
        assertTrue(src.contains("KkcReturnNavigation.navigate("))
        // Theme source: standard HT theme → KKC colors; equipped HT theme → HT colors; LCARS → band.
        assertTrue(src.contains("kkcNavBarSource(accentKey)"))
        // Light/dark is HT's EFFECTIVE mode (immersive themes can force it), not just the toggle.
        assertTrue(src.contains("darkTheme = colors.isDark"))
        // The call site (not the import): "KkcNavBar(" followed by a line break (LF or CRLF).
        val callStart = Regex("KkcNavBar\\(\\s*\\r?\\n").find(src)?.range?.first ?: -1
        assertTrue("KkcNavBar call site not found", callStart >= 0)
        assertTrue(src.substring(callStart).substringBefore("onNavigate").contains("style = "))
    }

    @Test
    fun bothMirroredNavLayoutsPutSnowAboveTheActualRoundedGlass() {
        val app = read("java/com/example/timecard/TimecardApp.kt")
        for (composable in listOf("KkcNavBar", "KkcNavRail")) {
            val call = Regex("$composable\\(\\s*\\r?\\n([\\s\\S]*?)\\)").find(app)?.groups?.get(1)?.value.orEmpty()
            assertTrue("$composable must receive the equipped Christmas skin", call.contains("christmasSkin = colors.christmas"))
        }

        val bar = read("java/com/example/timecard/kkcnav/KkcNavBar.kt")
        val rail = read("java/com/example/timecard/kkcnav/KkcNavRail.kt")
        for ((source, snow, clip) in listOf(
            Triple(bar, ".christmasSnowSurface(christmasSkin, barShape)", ".clip(barShape)"),
            Triple(rail, ".christmasSnowSurface(christmasSkin, shape)", ".kkcRailGlass(")
        )) {
            assertTrue("the glass must not clip snow above its rounded top", source.indexOf(snow) in 0 until source.indexOf(clip))
        }
    }

    @Test
    fun animatedSnowIsSharedAcrossChristmasSurfaces() {
        val base = "java/com/example/timecard"
        val app = read("$base/TimecardApp.kt")
        assertTrue(app.contains("ChristmasSnowScope(colors.christmas, kkcNavBar?.animDisabled == true)"))
        for (surface in listOf(
            "ui/timesheet/standard/ChristmasChrome.kt",
            "ui/timesheet/standard/StandardWidgets.kt",
            "ui/timesheet/standard/StandardDialog.kt",
            "ui/theme/ChristmasDrawing.kt"
        )) {
            assertTrue("$surface should use the shared accumulating snow", read("$base/$surface").contains(".christmasSnowSurface("))
        }
    }

    @Test
    fun foregroundSnowFallsAcrossTheWindowBeforeTheFloatingNavIsDrawn() {
        val base = "java/com/example/timecard"
        val app = read("$base/TimecardApp.kt")
        val snowfall = app.indexOf("ChristmasFrontSnow(")
        val navbar = app.indexOf("KkcNavBar(")
        assertTrue("the foreground snowfall belongs to the app window behind the floating navbar", snowfall in 0 until navbar)
        assertFalse(read("$base/ui/timesheet/TimesheetScreen.kt").contains("ChristmasFrontSnow("))
    }

    @Test
    fun lcarsUsesTheFrameBandOnTheTimesheetAndAStandaloneBandOnLogin() {
        val app = read("java/com/example/timecard/TimecardApp.kt")
        assertTrue(app.contains("KkcLcarsNavBand("))
        assertTrue(app.contains("kkcNavBar = if (kkcNavSource == KkcNavBarSource.Lcars && kkcShownLcars) kkcNavBar else null"))
        // Theme is chosen in the Settings dialog (its own window): the navbar transition waits for focus
        // so it isn't played hidden behind the dialog.
        assertTrue(app.contains("LocalWindowInfo.current.isWindowFocused"))
        val timesheet = read("java/com/example/timecard/ui/timesheet/TimesheetScreen.kt")
        assertTrue(timesheet.contains("KkcLcarsNavButtons("))
        // LCARS Classic frame: KKC destinations ride the bottom elbow's band in portrait.
        assertTrue(timesheet.contains("bottomBand = if (kkcNavBar != null && !kkcLandscapeNav)"))
    }

    @Test
    fun retroUsesATaskbarInTheFrameOnTheTimesheetAndStandaloneOnLogin() {
        val app = read("java/com/example/timecard/TimecardApp.kt")
        assertTrue(app.contains("kkcRetroNavBar = if (kkcIsRetro) kkcNavBar else null"))
        assertTrue(app.contains("KkcRetroNavBar("))
        // The glass bar must not draw under the Retro taskbar.
        assertTrue(app.contains("visible = !kkcShownLcars && !kkcRetractingNow && !kkcIsRetro"))
        val timesheet = read("java/com/example/timecard/ui/timesheet/TimesheetScreen.kt")
        assertTrue(timesheet.contains("bottomBar = kkcRetroNavBar?.takeIf { !kkcLandscapeNav }?.let"))
        assertTrue(timesheet.contains("KkcRetroNavBar(payload = payload, onNavigate = onKkcNavigate)"))
        val retro = read("java/com/example/timecard/kkcnav/KkcRetroNav.kt")
        assertTrue(retro.contains("RetroIcon.forKkcRoute(route)"))
        assertTrue(retro.contains("kkcBadgeCount(route, payload)"))
    }

    @Test
    fun lcarsBlocksShowTheKkcNavIcons() {
        val lcars = read("java/com/example/timecard/kkcnav/KkcLcarsNav.kt")
        assertTrue(lcars.contains("kkcNavIcon(route, selected)"))
    }

    @Test
    fun barFloatsOverFullHeightContentWithNoBottomInset() {
        val src = read("java/com/example/timecard/TimecardApp.kt")
        assertFalse(src.contains("padding(bottom = kkcNavBarInset)"))
        assertFalse(src.contains("kkcNavBarInset"))
        assertFalse(src.contains("kkcNavBarHeightPx"))
        assertFalse(src.contains("onSizeChanged"))
    }

    @Test
    fun manifestCanSeeKkcPackage() {
        val manifest = read("AndroidManifest.xml")
        assertTrue(manifest.contains("<package android:name=\"com.kkc.sheettracker\" />"))
    }

    @Test
    fun doubleTapGuard() {
        val src = read("java/com/example/timecard/kkcnav/KkcReturnNavigation.kt")
        assertTrue(src.contains("if (activity.isFinishing) return"))
    }

    @Test
    fun kkcFallbackButtonsStillFinish() {
        val timesheet = read("java/com/example/timecard/ui/timesheet/TimesheetScreen.kt")
        // LCARS: a coded side panel back to KKC; the standard layout keeps an icon back button (no emoji).
        assertTrue(timesheet.contains("if (launchedByKkc) LcarsPanel(\"08-KKC\", LcarsClassic.Lilac) { activity?.finish() }"))
        assertTrue(timesheet.contains("showKkcBack = launchedByKkc"))
        assertTrue(timesheet.contains("onKkcBack = { activity?.finish() }"))
        assertTrue(read("java/com/example/timecard/ui/timesheet/standard/StandardHeader.kt").contains("if (showKkcBack)"))
        assertTrue(read("java/com/example/timecard/ui/login/NameCard.kt").contains("onClick = { activity?.finish() }"))
    }
}
