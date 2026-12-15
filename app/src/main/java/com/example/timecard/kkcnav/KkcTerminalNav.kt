package com.example.timecard.kkcnav

// Hours Tracker–only Terminal version of the mirrored KKC navbar (no KKC counterpart; nothing here
// needs to stay in sync with KKC). With the Terminal ("hacker") theme equipped there is no floating
// glass bar: the KKC destinations become a second tmux status line under the F-keys (portrait), or
// a narrow tmux pane on the right (landscape, KKC's right rail). Hours is the current window (*).
// A badge shows as "(3)". TimesheetScreen puts them in TerminalFrame; the login screen (no frame)
// gets them standalone from TimecardApp. Destinations, Calc-before-Hours order, badges and tap
// behavior still follow the KKC contract (kkcNavSlots / kkcLandscapeSlots / kkcBadgeCount).

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.timecard.ui.timesheet.terminal.LocalTermPalette
import com.example.timecard.ui.timesheet.terminal.TERM_BAR_H
import com.example.timecard.ui.timesheet.terminal.TermText
import com.example.timecard.ui.timesheet.terminal.currentTermPalette
import com.example.timecard.ui.timesheet.terminal.termKkcLabel

/** Width of the landscape side pane. */
val KKC_TERMINAL_PANE_WIDTH: Dp = 132.dp

/** `dash`, `supply(3)`: a destination's label with its badge count when it has one. */
internal fun kkcTerminalLabel(route: String, payload: KkcNavBarPayload): String {
    val count = kkcBadgeCount(route, payload)
    val base = termKkcLabel(route)
    return if (count > 0) "$base(${if (count > 99) "99+" else count})" else base
}

/** Portrait: `kkc  dash jobs search calc [hours*] clock supply(3)` as a status line. */
@Composable
internal fun KkcTerminalNavBar(payload: KkcNavBarPayload, onNavigate: (String) -> Unit, modifier: Modifier = Modifier) {
    val pal = LocalTermPalette.current
    Row(
        modifier.fillMaxWidth().background(pal.faint.copy(alpha = 0.55f)).navigationBarsPadding().height(TERM_BAR_H)
            .horizontalScroll(rememberScrollState()).padding(horizontal = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        TermText("kkc", color = pal.dim, modifier = Modifier.padding(end = 10.dp))
        kkcNavSlots(payload.destinations).forEach { route ->
            TerminalNavItem(route, payload, onNavigate, Modifier.fillMaxHeight())
        }
    }
}

/** Landscape: a tmux pane on the right, one destination per line, Settings last. */
@Composable
internal fun KkcTerminalNavPane(payload: KkcNavBarPayload, onNavigate: (String) -> Unit, modifier: Modifier = Modifier) {
    val pal = LocalTermPalette.current
    Row(modifier.width(KKC_TERMINAL_PANE_WIDTH).fillMaxHeight().navigationBarsPadding()) {
        Box(Modifier.width(1.5.dp).fillMaxHeight().background(pal.dim))
        Column(Modifier.fillMaxHeight().padding(top = 8.dp)) {
            TermText(" kkc", color = pal.dim, modifier = Modifier.padding(bottom = 6.dp))
            kkcLandscapeSlots(payload.destinations).forEach { route ->
                TerminalNavItem(route, payload, onNavigate, Modifier.fillMaxWidth().height(52.dp))
            }
        }
    }
}

/** Login screen (no frame): the same bar or pane on the theme's own background. */
@Composable
internal fun KkcTerminalNavStandalone(payload: KkcNavBarPayload, onNavigate: (String) -> Unit, landscape: Boolean, modifier: Modifier = Modifier) {
    val pal = currentTermPalette()
    CompositionLocalProvider(LocalTermPalette provides pal) {
        if (landscape) KkcTerminalNavPane(payload, onNavigate, modifier.background(pal.bg))
        else KkcTerminalNavBar(payload, onNavigate, modifier.background(pal.bg))
    }
}

@Composable
private fun TerminalNavItem(route: String, payload: KkcNavBarPayload, onNavigate: (String) -> Unit, modifier: Modifier) {
    val pal = LocalTermPalette.current
    val selected = route == KkcNavBarContract.DEST_HOURS
    val label = kkcTerminalLabel(route, payload)
    Box(
        modifier
            .then(if (selected) Modifier.background(pal.fg) else Modifier)
            .clickable(role = Role.Button) { onNavigate(route) }
            .semantics { contentDescription = kkcNavLabel(route) }
            .padding(horizontal = 8.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            TermText(label + if (selected) "*" else "", color = when {
                selected -> pal.onInverse
                kkcBadgeCount(route, payload) > 0 -> pal.warn
                else -> pal.fg
            })
            Spacer(Modifier.width(2.dp))
        }
    }
}
