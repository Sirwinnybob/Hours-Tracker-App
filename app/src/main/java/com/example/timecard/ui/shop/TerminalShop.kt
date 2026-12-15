package com.example.timecard.ui.shop

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.timecard.data.model.ShopItem
import com.example.timecard.domain.snowball.SnowballRules
import com.example.timecard.ui.profile.ProfileViewModel
import com.example.timecard.ui.snowball.ThemedSnowballIcon
import com.example.timecard.ui.timesheet.terminal.LocalTermPalette
import com.example.timecard.ui.timesheet.terminal.TERM_LINE
import com.example.timecard.ui.timesheet.terminal.TermBox
import com.example.timecard.ui.timesheet.terminal.TermButton
import com.example.timecard.ui.timesheet.terminal.TermRule
import com.example.timecard.ui.timesheet.terminal.TermText
import com.example.timecard.ui.timesheet.terminal.termShopAction
import java.util.Locale

/** Words for an item's action in the terminal shop ("buy", "use", "need 40"). */
internal fun terminalShopActionLabel(state: ShopItemState, isTheme: Boolean, isCurrentTheme: Boolean, limited: Boolean): String =
    termShopAction(
        owned = state == ShopItemState.Owned,
        isTheme = isTheme,
        isCurrentTheme = isCurrentTheme,
        comingSoon = state == ShopItemState.ComingSoon,
        soldOut = state == ShopItemState.SoldOut,
        pending = state == ShopItemState.PendingApproval,
        need = (state as? ShopItemState.Short)?.need,
        limited = limited
    )

/**
 * Shop in the Terminal look (2026-12-15 mockup): `kkc-shop` like a package manager. A wallet line,
 * category switches, then one line per item (`name  price  [ buy ]`) under each category heading.
 * Buying confirms in a boxed prompt over the list. Behavior is shared through ShopActions.kt.
 * Inline: the Terminal frame draws it in its shop window (no dialog).
 */
@Composable
internal fun TerminalShopModal(onDismiss: () -> Unit, shopViewModel: ShopViewModel, profileViewModel: ProfileViewModel) {
    val pal = LocalTermPalette.current
    val items = shopViewModel.items
    val coins = shopViewModel.userCoins
    val profile = profileViewModel.profile
    val fullCatalog = isFullCatalog(profileViewModel)
    val claimResult = shopViewModel.limitedClaimResult
    var tab by remember { mutableStateOf<ShopCategory?>(null) }
    var pendingPurchase by remember { mutableStateOf<ShopItem?>(null) }
    var sendNote by remember { mutableStateOf<Boolean?>(null) }
    var throwSnowball by remember { mutableStateOf(false) }

    ShopOpenEffects(shopViewModel)
    val previewSecondsLeft = rememberPreviewSecondsLeft(shopViewModel)

    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 12.dp, vertical = 6.dp)) {
            Row(Modifier.fillMaxWidth().height(TERM_LINE), verticalAlignment = Alignment.CenterVertically) {
                TermText("$ kkc-shop list${tab?.let { " --" + it.title.lowercase(Locale.US) } ?: ""}", color = pal.dim, modifier = Modifier.weight(1f))
                TermButton("back", onDismiss)
            }
            Row(Modifier.fillMaxWidth().height(TERM_LINE + 8.dp), verticalAlignment = Alignment.CenterVertically) {
                TermText("wallet: ", color = pal.dim)
                TermText("$coins KK", color = pal.total)
            }
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).height(44.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                (listOf<ShopCategory?>(null) + ShopCategory.entries).forEach { cat ->
                    TermButton((cat?.title ?: "all").lowercase(Locale.US), { tab = cat }, inverse = cat == tab)
                }
            }
            if (claimResult != null) {
                val (message, ok) = claimResultParts(claimResult)
                TermText((if (ok) "[ OK ] " else "[WARN] ") + message, color = if (ok) pal.total else pal.warn, maxLines = 3)
            }
            val section: @Composable (String, List<ShopItem>) -> Unit = { title, sectionItems ->
                Spacer(Modifier.height(8.dp))
                TermText("== $title (${sectionItems.size}) ==", color = pal.bright)
                TermRule(Modifier.fillMaxWidth().height(8.dp))
                sectionItems.forEach { item ->
                    key(tab, item.id) {
                        val state = shopItemState(item, profile.inventory, coins, shopViewModel.pendingLimitedClaims.containsKey(item.id), fullCatalog)
                        val themeKey = shopThemeKey(item)
                        val isCurrentTheme = themeKey != null && profile.accentColor == themeKey
                        val previewActive = shopViewModel.previewItemId == item.id
                        val canTry = canTryTheme(item, themeKey, state, profile.triedThemes, fullCatalog)
                        ItemLine(
                            item = item,
                            state = state,
                            label = terminalShopActionLabel(state, themeKey != null, isCurrentTheme, item.quantity != null),
                            isCurrentTheme = isCurrentTheme,
                            tryLabel = when { previewActive -> "trying ${previewSecondsLeft}s"; canTry -> "try 30s"; else -> null },
                            onTry = { if (themeKey != null && !previewActive) shopViewModel.tryTheme(item.id, themeKey) },
                            onAction = {
                                when {
                                    state == ShopItemState.Owned && themeKey != null -> profileViewModel.setAccentColor(themeKey)
                                    state == ShopItemState.CanBuy && (item.inShop || fullCatalog) -> pendingPurchase = item
                                }
                            }
                        )
                    }
                }
            }
            val featured = items.filter { it.isSpecial }
            if (featured.isNotEmpty() && tab == null) section("featured", featured)
            ShopCategory.entries.filter { tab == null || tab == it }.forEach { cat ->
                val catItems = items.filter { !it.isSpecial && shopCategoryOf(it) == cat }
                if (catItems.isNotEmpty()) section(cat.title.lowercase(Locale.US), catItems)
            }
            if (items.isEmpty()) TermText("loading catalog ...", color = pal.dim)
            Spacer(Modifier.height(16.dp))
        }

        pendingPurchase?.let { item ->
            Box(
                Modifier.fillMaxSize().background(pal.bg.copy(alpha = 0.8f))
                    .clickable(remember { MutableInteractionSource() }, null) { pendingPurchase = null },
                contentAlignment = Alignment.Center
            ) {
                ConfirmBox(
                    item = item,
                    coins = coins,
                    onCancel = { pendingPurchase = null },
                    onConfirm = {
                        pendingPurchase = null
                        completePurchase(item, shopViewModel, profileViewModel, onThrowSnowball = { throwSnowball = true }) { sendNote = it }
                    }
                )
            }
        }
    }

    sendNote?.let { anonymous -> ShopSendNote(shopViewModel, anonymous) { sendNote = null } }
    if (throwSnowball) ShopThrowSnowball(shopViewModel) { throwSnowball = false }
}

@Composable
private fun ItemLine(
    item: ShopItem,
    state: ShopItemState,
    label: String,
    isCurrentTheme: Boolean,
    tryLabel: String?,
    onTry: () -> Unit,
    onAction: () -> Unit
) {
    val pal = LocalTermPalette.current
    val quiet = state == ShopItemState.Owned || state == ShopItemState.ComingSoon || state == ShopItemState.SoldOut
    val actionable = state == ShopItemState.CanBuy || (state == ShopItemState.Owned && label == "use")
    Row(Modifier.fillMaxWidth().height(52.dp), verticalAlignment = Alignment.CenterVertically) {
        if (item.id == SnowballRules.ITEM_ID) ThemedSnowballIcon(Modifier.size(20.dp).padding(end = 2.dp)) else TermText(if (quiet) " " else "*", color = pal.dim)
        Spacer(Modifier.width(6.dp))
        Column(Modifier.weight(1f)) {
            TermText(item.title.lowercase(Locale.US), color = if (quiet) pal.dim else pal.bright)
            val sub = listOfNotNull(item.quantity?.takeIf { it > 0 }?.let { "$it left" }, item.description.takeIf { it.isNotBlank() }).joinToString(" · ")
            if (sub.isNotEmpty()) TermText(sub, color = pal.dim, size = 16.sp)
        }
        if (tryLabel != null) TermButton(tryLabel, onTry, enabled = tryLabel == "try 30s")
        TermText("${item.price} KK".padStart(8), color = if (state is ShopItemState.Short) pal.dim else pal.fg, modifier = Modifier.widthIn(min = 90.dp))
        Box(Modifier.widthIn(min = 120.dp), contentAlignment = Alignment.CenterEnd) {
            if (actionable) TermButton(label, onAction, inverse = state == ShopItemState.CanBuy)
            else TermText(label, color = when {
                isCurrentTheme -> pal.total
                state == ShopItemState.SoldOut -> pal.warn
                else -> pal.dim
            }, modifier = Modifier.padding(end = 8.dp))
        }
    }
}

/** `install <item>? cost 40 KK, after 120 KK  [ cancel ] [ confirm ]` */
@Composable
private fun ConfirmBox(item: ShopItem, coins: Int, onCancel: () -> Unit, onConfirm: () -> Unit) {
    val pal = LocalTermPalette.current
    val limited = item.quantity != null
    TermBox(
        Modifier.widthIn(max = 560.dp).fillMaxWidth().padding(24.dp).background(pal.bg)
            .clickable(remember { MutableInteractionSource() }, null) {},
        title = if (limited) "claim" else "confirm", lineColor = pal.fg
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            TermText("$ kkc-shop ${if (limited) "claim" else "install"} ${item.id.lowercase(Locale.US)}", color = pal.dim, maxLines = 2)
            TermText(item.title.lowercase(Locale.US), color = pal.bright, maxLines = 2)
            TermText("cost      ${item.price} KK", color = pal.fg)
            TermText("after     ${coins - item.price} KK", color = if (coins >= item.price) pal.fg else pal.warn)
            if (limited) TermText("limited: KK is taken only after an admin approves", color = pal.warn, maxLines = 2)
            if (item.id.startsWith("consumable_send")) TermText("next: pick who gets the note and write it", color = pal.dim, maxLines = 2)
            if (item.id == SnowballRules.ITEM_ID) TermText("next: pick who to throw it at", color = pal.dim, maxLines = 2)
            Spacer(Modifier.height(10.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.End)) {
                TermButton("cancel", onCancel, color = pal.warn)
                TermButton(if (limited) "submit claim" else "confirm", onConfirm, inverse = true)
            }
        }
    }
}
