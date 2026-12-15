package com.example.timecard.ui.profile

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import com.example.timecard.ui.theme.ThemeMode
import com.example.timecard.ui.theme.ThemeState
import com.example.timecard.ui.timesheet.standard.formatHours
import com.example.timecard.ui.timesheet.terminal.LocalTermPalette
import com.example.timecard.ui.timesheet.terminal.TERM_LINE
import com.example.timecard.ui.timesheet.terminal.TermButton
import com.example.timecard.ui.timesheet.terminal.TermField
import com.example.timecard.ui.timesheet.terminal.TermKv
import com.example.timecard.ui.timesheet.terminal.TermPixelMedal
import com.example.timecard.ui.timesheet.terminal.TermPopup
import com.example.timecard.ui.timesheet.terminal.TermSection
import com.example.timecard.ui.timesheet.terminal.TermText
import com.example.timecard.ui.timesheet.terminal.termBadgeHeadline
import com.example.timecard.ui.timesheet.terminal.termBadgeLine
import com.example.timecard.ui.timesheet.terminal.termBadgeTimes
import java.util.Locale

/**
 * Profile and settings as `whoami --long` (2026-12-15 mockup): photo and figures, display name,
 * theme radio list and light / dark / OLED, every badge (earned in bright, the rest faint; tap for
 * details), then past alerts and the shop. Same actions as StandardSettingsModal.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun TerminalProfile(
    profileViewModel: ProfileViewModel,
    actualName: String,
    user: String,
    themeState: ThemeState?,
    onOpenMail: () -> Unit,
    onOpenShop: () -> Unit,
    modifier: Modifier = Modifier
) {
    val pal = LocalTermPalette.current
    val profile = profileViewModel.profile
    val name = profile.displayName ?: actualName
    var nameInput by remember(profile.displayName) { mutableStateOf(profile.displayName ?: "") }
    var openBadge by remember { mutableStateOf<BadgeDefinition?>(null) }
    val avatar = rememberAvatarBitmap(profileViewModel)
    val pickPhoto = rememberAvatarPicker(profileViewModel)

    Column(modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 12.dp, vertical = 6.dp)) {
        TermText("$ whoami --long", color = pal.dim)
        if (profileViewModel.isLockedByAnotherUser) {
            TermText("error: profile locked", color = pal.warn)
            TermText("Your profile is open on another tablet. Close it there, then try again.", color = pal.fg, maxLines = 3)
            return@Column
        }
        if (profileViewModel.isBackfilling) TermText("loading your history ... Kustom Kash is being calculated", color = pal.dim, maxLines = 2)

        // Photo and figures, like `finger`.
        Row(Modifier.fillMaxWidth().padding(top = 8.dp)) {
            Box(Modifier.size(96.dp).border(1.5.dp, pal.dim), contentAlignment = Alignment.Center) {
                if (avatar != null) Image(avatar, "Profile photo", Modifier.fillMaxSize().padding(3.dp), contentScale = ContentScale.Crop)
                else TermText(name.trim().take(1).uppercase(Locale.US), color = pal.dim)
            }
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Row(Modifier.fillMaxWidth().height(TERM_LINE), verticalAlignment = Alignment.CenterVertically) {
                    TermText(name, color = pal.bright)
                    TermText("  ($user@kkc)", color = pal.dim)
                }
                TermKv("coins", "${profile.coins} KK", pal.total)
                TermKv("daily streak", "${profile.streaks.currentDaily} days · best ${profile.streaks.bestDaily}")
                TermKv("weekly streak", "${profile.streaks.currentWeekly} weeks · best ${profile.streaks.bestWeekly}")
                TermKv("best week", "${formatHours(profile.records.bestWeekHours)} h")
                TermKv("best day", "${formatHours(profile.records.busiestDay)} h")
                if (profile.records.favoriteJob.isNotBlank()) TermKv("favorite job", profile.records.favoriteJob)
            }
        }
        val hasPhoto = profile.inventory.contains("feature_custom_avatar")
        FlowRow(Modifier.fillMaxWidth().padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (hasPhoto) {
                TermButton("change photo", pickPhoto)
                if (profile.avatar == "custom") TermButton("remove", { profileViewModel.clearCustomAvatar() }, color = pal.dim)
            } else {
                TermText("photo: unlock Custom Avatar in the shop ", color = pal.dim)
                TermButton("shop", onOpenShop)
            }
        }

        TermSection("display name")
        if (profile.inventory.contains("feature_display_name")) {
            Row(Modifier.fillMaxWidth().height(44.dp), verticalAlignment = Alignment.CenterVertically) {
                TermText("name: ", color = pal.dim)
                TermField(nameInput, { nameInput = it.take(40) }, Modifier.weight(1f), placeholder = actualName, label = "Display name",
                    onDone = { if (nameInput.trim() != (profile.displayName ?: "").trim()) profileViewModel.setDisplayName(nameInput) })
                TermButton("save", { profileViewModel.setDisplayName(nameInput) }, enabled = nameInput.trim() != (profile.displayName ?: "").trim())
            }
            TermText("shown in the app instead of \"$actualName\"; your login never changes", color = pal.dim, maxLines = 2)
        } else {
            TermText("Unlock Display Name in the Shop to pick the name the app shows.", color = pal.dim, maxLines = 2)
        }

        TermSection("theme  (bought in the shop)")
        val choices = themeChoices(profile.inventory)
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            val cols = if (maxWidth >= 520.dp) 2 else 1
            Column {
                choices.chunked(cols).forEach { row ->
                    Row(Modifier.fillMaxWidth()) {
                        row.forEach { choice ->
                            val sel = profile.accentColor == choice.key
                            Row(
                                Modifier.weight(1f).height(40.dp)
                                    .clickable(role = Role.RadioButton, onClickLabel = "Use ${choice.name}") { profileViewModel.setAccentColor(choice.key) },
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                TermText(if (sel) "(*) " else "( ) ", color = if (sel) pal.bright else pal.fg)
                                TermText(choice.name, color = if (sel) pal.bright else pal.fg)
                            }
                        }
                        if (row.size < cols) Spacer(Modifier.weight(1f))
                    }
                }
            }
        }
        if (themeState != null) {
            Row(Modifier.fillMaxWidth().padding(top = 4.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                TermText("mode: ", color = pal.dim)
                listOf(ThemeMode.Light to "light", ThemeMode.Dark to "dark", ThemeMode.Oled to "oled").forEach { (mode, label) ->
                    TermButton(label, { setMode(themeState, mode) }, inverse = themeState.mode == mode)
                }
            }
        }

        val earned = BadgeEngine.ALL_BADGES.count { (profile.badges[it.id] ?: 0) > 0 }
        TermSection("badges  " + termBadgeHeadline(earned, BadgeEngine.ALL_BADGES.size))
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            val cols = when {
                maxWidth >= 760.dp -> 3
                maxWidth >= 480.dp -> 2
                else -> 1
            }
            Column {
                BadgeEngine.ALL_BADGES.chunked(cols).forEach { row ->
                    Row(Modifier.fillMaxWidth()) {
                        row.forEach { def ->
                            val n = profile.badges[def.id] ?: 0
                            Box(
                                Modifier.weight(1f).height(40.dp)
                                    .clickable(role = Role.Button, onClickLabel = "Badge details") { openBadge = def },
                                contentAlignment = Alignment.CenterStart
                            ) { TermText(termBadgeLine(def.name, n), color = if (n > 0) pal.bright else pal.faint) }
                        }
                        repeat(cols - row.size) { Spacer(Modifier.weight(1f)) }
                    }
                }
            }
        }

        TermSection("more")
        FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TermButton("past alerts", onOpenMail)
            TermButton("visit shop", onOpenShop)
        }
        Spacer(Modifier.height(16.dp))
    }

    openBadge?.let { def -> TerminalBadgeDetail(def, profile.badges[def.id] ?: 0, profileViewModel.badgeImages[def.id]) { openBadge = null } }
}

/** Badge details: art (the uploaded picture, else a pixel medal), name, times earned, description, flavor and reward. */
@Composable
internal fun TerminalBadgeDetail(def: BadgeDefinition, count: Int, image: ByteArray?, onClose: () -> Unit) {
    TermPopup("badge", onDismiss = onClose, maxWidth = 560.dp) {
        val pal = LocalTermPalette.current
        Column {
            Row(Modifier.fillMaxWidth()) {
                TermBadgeArt(image, def.name, Modifier.size(88.dp), color = if (count > 0) pal.fg else pal.faint)
                Spacer(Modifier.width(16.dp))
                Column(Modifier.weight(1f)) {
                    TermText(def.name, color = pal.bright, maxLines = 2)
                    TermText(if (count > 0) termBadgeTimes(count) else "not earned yet", color = pal.dim)
                }
            }
            Spacer(Modifier.height(8.dp))
            TermText(def.description, color = pal.fg, maxLines = 4)
            if (def.flavorText.isNotBlank()) TermText("\"${def.flavorText}\"", color = pal.dim, maxLines = 3)
            Spacer(Modifier.height(6.dp))
            TermText("+${def.coinReward} KK${if (def.repeatable) " each time" else ""}", color = pal.total)
            Spacer(Modifier.height(8.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) { TermButton("close", onClose, inverse = true) }
        }
    }
}

/** The badge's uploaded picture if it has one, else the pixel medal. */
@Composable
internal fun TermBadgeArt(image: ByteArray?, name: String, modifier: Modifier, color: androidx.compose.ui.graphics.Color = LocalTermPalette.current.fg) {
    val bitmap = rememberTermImage(image)
    if (bitmap != null) Image(bitmap, name, modifier, contentScale = ContentScale.Fit)
    else TermPixelMedal(modifier, color)
}
