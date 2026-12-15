package com.example.timecard.ui.profile

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.timecard.domain.BadgeEngine
import com.example.timecard.ui.theme.rememberRetroMotion
import com.example.timecard.ui.timesheet.terminal.LocalTermPalette
import com.example.timecard.ui.timesheet.terminal.TERM_BAR_H
import com.example.timecard.ui.timesheet.terminal.TermCursor
import com.example.timecard.ui.timesheet.terminal.TermText
import com.example.timecard.ui.timesheet.terminal.currentTermPalette
import com.example.timecard.ui.timesheet.terminal.termBurstAlpha
import com.example.timecard.ui.timesheet.terminal.termConfettiDrops
import com.example.timecard.ui.timesheet.terminal.termCountUp
import com.example.timecard.ui.timesheet.terminal.termDropY
import com.example.timecard.ui.timesheet.terminal.termLine
import com.example.timecard.ui.timesheet.terminal.termStreakLine
import com.example.timecard.ui.timesheet.terminal.termStyle
import com.example.timecard.ui.timesheet.terminal.termTyped
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

// The four celebrations in the Terminal look (2026-12-15 animation mockup). Same timings and
// callbacks as ConfettiBurst, BadgePopup, CoinBanner and RecordToast; with system animations off
// they show their final state without moving.

/** ASCII confetti: characters fall down the columns in the phosphor colors, then fade. */
@Composable
internal fun TerminalConfetti(onDone: () -> Unit) {
    val pal = currentTermPalette()
    val motionOn = rememberRetroMotion()
    val t = remember { Animatable(0f) }
    val drops = remember { termConfettiDrops(90) }
    val measurer = rememberTextMeasurer()
    LaunchedEffect(Unit) {
        if (motionOn) t.animateTo(1f, tween(3200, easing = LinearEasing)) else delay(1200)
        onDone()
    }
    if (!motionOn) {
        // Still version: one line, no falling characters.
        Box(Modifier.fillMaxSize().zIndex(97f), contentAlignment = Alignment.TopCenter) {
            CompositionLocalProvider(LocalTermPalette provides pal) {
                TermText("*** + * . o * # * ***", color = pal.bright, modifier = Modifier.statusBarsPadding().padding(top = TERM_BAR_H + 8.dp))
            }
        }
        return
    }
    val colors = listOf(pal.bright, pal.fg, pal.total)
    Canvas(Modifier.fillMaxSize().zIndex(97f)) {
        val now = t.value
        val alpha = termBurstAlpha(now)
        drops.forEach { d ->
            val y = termDropY(d, now)
            if (y < 0f || y > 1.05f) return@forEach
            drawText(
                measurer, d.char.toString(),
                topLeft = Offset(d.x * (size.width - 20f), y * size.height),
                style = termStyle(colors[d.colorIndex].copy(alpha = alpha), 26.sp, pal.glow)
            )
        }
    }
}

/** A badge unlocked: a double-lined box with a pixel medal, the title, name and flavor typed out, then it slides up. */
@Composable
internal fun TerminalBadgePopup(badgeId: String?, badgeImages: Map<String, ByteArray>, onDismiss: () -> Unit) {
    val pal = currentTermPalette()
    val motionOn = rememberRetroMotion()
    val typed = remember(badgeId) { Animatable(if (motionOn) 0f else 1f) }
    val lift = remember(badgeId) { Animatable(0f) }
    var shown by remember(badgeId) { mutableStateOf(badgeId != null) }
    LaunchedEffect(badgeId) {
        if (badgeId == null) return@LaunchedEffect
        shown = true
        if (motionOn) launch { typed.animateTo(1f, tween(1400, easing = LinearEasing)) }
        delay(3500)
        if (motionOn) lift.animateTo(1f, tween(400))
        shown = false
        onDismiss()
    }
    val def = badgeId?.let { BadgeEngine.getDefinition(it) } ?: return
    if (!shown) return
    val lines = listOfNotNull("*** Badge Unlocked! ***", def.name, def.flavorText.takeIf { it.isNotBlank() }?.let { "\"$it\"" })
    var left = typed.value * lines.sumOf { it.length }
    CompositionLocalProvider(LocalTermPalette provides pal) {
        Box(Modifier.fillMaxSize().zIndex(100f).padding(24.dp), contentAlignment = Alignment.Center) {
            Row(
                Modifier.widthIn(max = 560.dp).fillMaxWidth()
                    .graphicsLayer { translationY = -lift.value * size.height * 3f; alpha = 1f - lift.value }
                    .background(pal.bg)
                    .drawBehind {
                        // Double line, like ╔══╗.
                        val w = 1.4.dp.toPx(); val gap = 4.dp.toPx()
                        for (k in 0..1) {
                            val o = 2.dp.toPx() + k * gap
                            val l = o; val r = size.width - o; val tp = o; val b = size.height - o
                            termLine(pal.fg, pal.glow, Offset(l, tp), Offset(r, tp), w)
                            termLine(pal.fg, pal.glow, Offset(l, b), Offset(r, b), w)
                            termLine(pal.fg, pal.glow, Offset(l, tp), Offset(l, b), w)
                            termLine(pal.fg, pal.glow, Offset(r, tp), Offset(r, b), w)
                        }
                    }
                    .padding(horizontal = 22.dp, vertical = 18.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TermBadgeArt(badgeImages[def.id], def.name, Modifier.size(64.dp))
                Spacer(Modifier.width(16.dp))
                Column(Modifier.weight(1f)) {
                    lines.forEachIndexed { i, line ->
                        val n = left.coerceIn(0f, line.length.toFloat())
                        left -= line.length
                        val text = termTyped(line, n / line.length)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            TermText(text, color = when (i) { 0 -> pal.bright; 1 -> pal.fg; else -> pal.dim }, maxLines = 2)
                            if (text.isNotEmpty() && text.length < line.length) TermCursor()
                        }
                    }
                }
            }
        }
    }
}

/** Coins earned: a two-line strip drops under the tab bar; the wallet on the right counts up. Tap to close. */
@Composable
internal fun TerminalCoinBanner(coinsEarned: Int?, streakBonus: Int, streakMultiplier: Double, wallet: Int?, onDismiss: () -> Unit) {
    if (coinsEarned == null) return
    val pal = currentTermPalette()
    val motionOn = rememberRetroMotion()
    val drop = remember(coinsEarned) { Animatable(if (motionOn) 0f else 1f) }
    val count = remember(coinsEarned) { Animatable(if (motionOn) 0f else 1f) }
    LaunchedEffect(coinsEarned) {
        if (motionOn) {
            launch { drop.animateTo(1f, tween(350)) }
            launch { delay(300); count.animateTo(1f, tween(1200, easing = LinearEasing)) }
        }
        delay(3000)
        onDismiss()
    }
    CompositionLocalProvider(LocalTermPalette provides pal) {
        Box(Modifier.fillMaxSize().zIndex(50f), contentAlignment = Alignment.TopCenter) {
            Row(
                Modifier.statusBarsPadding().padding(top = TERM_BAR_H).fillMaxWidth()
                    .graphicsLayer { translationY = -(1f - drop.value) * size.height; alpha = drop.value }
                    .background(pal.bg)
                    .drawBehind { termLine(pal.fg, pal.glow, Offset(0f, size.height - 1f), Offset(size.width, size.height - 1f), 1.4.dp.toPx()) }
                    .clickable(remember { MutableInteractionSource() }, null, onClick = onDismiss)
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    TermText("+$coinsEarned KUSTOM KASH", color = pal.total)
                    termStreakLine(streakBonus, streakMultiplier)?.let { TermText(it, color = pal.fg) }
                }
                if (wallet != null) {
                    Column(horizontalAlignment = Alignment.End) {
                        TermText("wallet", color = pal.dim)
                        TermText("${termCountUp((wallet - coinsEarned).coerceAtLeast(0), wallet, count.value)} KK", color = pal.bright)
                    }
                }
            }
        }
    }
}

/** A new record: an inverse line slides in from the right just above the F-key bar. */
@Composable
internal fun TerminalRecordToast(message: String?, onDismiss: () -> Unit) {
    val pal = currentTermPalette()
    val motionOn = rememberRetroMotion()
    val slide = remember(message) { Animatable(if (motionOn) 0f else 1f) }
    var shown by remember(message) { mutableStateOf(message != null) }
    LaunchedEffect(message) {
        if (message == null) return@LaunchedEffect
        shown = true
        if (motionOn) slide.animateTo(1f, tween(350))
        delay(3000)
        if (motionOn) slide.animateTo(0f, tween(300))
        shown = false
        onDismiss()
    }
    if (message == null || !shown) return
    CompositionLocalProvider(LocalTermPalette provides pal) {
        Box(Modifier.fillMaxSize().zIndex(99f), contentAlignment = Alignment.BottomEnd) {
            Box(
                Modifier.navigationBarsPadding().padding(bottom = TERM_BAR_H + 6.dp)
                    .graphicsLayer { translationX = (1f - slide.value) * (size.width + 40f) }
                    .background(pal.fg)
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            ) { TermText("[ NEW RECORD ] $message", color = pal.onInverse, maxLines = 2) }
        }
    }
}
