package com.example.timecard.ui.profile

import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.example.timecard.domain.BadgeDefinition
import com.example.timecard.domain.BadgeEngine
import com.example.timecard.ui.timesheet.standard.formatHours
import com.example.timecard.ui.timesheet.terminal.LocalTermPalette
import com.example.timecard.ui.timesheet.terminal.TERM_LINE
import com.example.timecard.ui.timesheet.terminal.TermButton
import com.example.timecard.ui.timesheet.terminal.TermKv
import com.example.timecard.ui.timesheet.terminal.TermPopup
import com.example.timecard.ui.timesheet.terminal.TermSection
import com.example.timecard.ui.timesheet.terminal.TermText
import com.example.timecard.ui.timesheet.terminal.termBadgeLine
import java.util.Locale

/**
 * A coworker's profile as `finger <name>` (2026-12-15 mockup): name, their figures, what they bought
 * and the badges they've earned (tap one for details). Same facts as UserProfileSheet.
 */
@Composable
internal fun TerminalPersonSheet(entry: LeaderboardEntry, badgeImages: Map<String, ByteArray>, onDismiss: () -> Unit) {
    val shown = entry.displayName ?: entry.name
    var openBadge by remember { mutableStateOf<BadgeDefinition?>(null) }
    TermPopup("finger", onDismiss = onDismiss, maxWidth = 640.dp) {
        val pal = LocalTermPalette.current
        val photo = rememberTermImage(entry.avatarBytes)
        Column(Modifier.heightIn(max = 640.dp).verticalScroll(rememberScrollState())) {
            TermText("$ finger ${shown.lowercase(Locale.US).substringBefore(' ')}", color = pal.dim)
            Spacer(Modifier.height(6.dp))
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                if (photo != null) {
                    Box(Modifier.size(64.dp).border(1.5.dp, pal.dim)) { Image(photo, "Photo of $shown", Modifier.fillMaxSize().padding(3.dp), contentScale = ContentScale.Crop) }
                    Spacer(Modifier.width(12.dp))
                }
                Column {
                    Row(Modifier.height(TERM_LINE), verticalAlignment = Alignment.CenterVertically) {
                        TermText("Name: ", color = pal.dim)
                        TermText(shown, color = pal.bright)
                    }
                    if (entry.displayName != null && entry.displayName != entry.name) TermText("real name: ${entry.name}", color = pal.dim)
                }
            }
            TermSection("stats")
            TermKv("kustom kash", "${entry.coins} KK", pal.total)
            TermKv("daily streak", "${entry.currentStreak} days · best ${entry.bestDailyStreak}")
            TermKv("weekly streak", "${entry.currentWeeklyStreak} weeks · best ${entry.bestWeeklyStreak}")
            TermKv("best week", "${formatHours(entry.bestWeekHours)} h")
            TermKv("best day", "${formatHours(entry.bestDayHours)} h")
            if (entry.purchaseHistory.isNotEmpty()) {
                TermSection("purchases")
                entry.purchaseHistory.forEach { p ->
                    Row(Modifier.fillMaxWidth().height(TERM_LINE), verticalAlignment = Alignment.CenterVertically) {
                        TermText(p.itemTitle, color = pal.fg, modifier = Modifier.weight(1f))
                        TermText("${p.price} KK", color = pal.dim)
                    }
                }
            }
            val earned = BadgeEngine.ALL_BADGES.filter { (entry.badges[it.id] ?: 0) > 0 }
            TermSection("badges")
            if (earned.isEmpty()) TermText("no badges yet", color = pal.dim)
            earned.forEach { def ->
                Box(
                    Modifier.fillMaxWidth().height(38.dp).clickable(role = Role.Button, onClickLabel = "Badge details") { openBadge = def },
                    contentAlignment = Alignment.CenterStart
                ) { TermText(termBadgeLine(def.name, entry.badges[def.id] ?: 0), color = pal.bright) }
            }
            Spacer(Modifier.height(10.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) { TermButton("close", onDismiss, inverse = true) }
        }
    }
    openBadge?.let { def -> TerminalBadgeDetail(def, entry.badges[def.id] ?: 0, badgeImages[def.id]) { openBadge = null } }
}
