package com.example.timecard.ui.timesheet.standard

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.material3.LocalTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.timecard.ui.theme.ChristmasSkin
import com.example.timecard.ui.theme.christmasSnowSurface
import com.example.timecard.ui.theme.wakeChristmasSnow
import com.example.timecard.ui.theme.RainDialogScope
import com.example.timecard.ui.theme.RainFrontWater
import com.example.timecard.ui.theme.rainEave
import com.example.timecard.ui.theme.rainLedge
import com.example.timecard.ui.theme.wakeRain

/**
 * KKC-style popup for the standard theme: 20dp sheet on the tinted canvas color, white title bar
 * (leading slot, title + subtitle, trailing slot, close), scrolling body of cards, optional footer row.
 * [fullHeight] for big screens (Settings, Shop); otherwise it hugs its content.
 */
@Composable
fun StandardDialog(
    title: String,
    onDismiss: () -> Unit,
    subtitle: String? = null,
    fullHeight: Boolean = false,
    maxWidth: Dp = 880.dp,
    leading: (@Composable () -> Unit)? = null,
    trailing: (@Composable RowScope.() -> Unit)? = null,
    footer: (@Composable RowScope.() -> Unit)? = null,
    scrollable: Boolean = true,
    content: @Composable ColumnScope.(StandardLook) -> Unit
) {
    val look = currentStandardLook()
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        RainDialogScope {
        StandardText(look) {
            Box(
                modifier = Modifier.fillMaxSize().wakeChristmasSnow().wakeRain().safeDrawingPadding().padding(horizontal = 24.dp, vertical = 28.dp),
                contentAlignment = Alignment.Center
            ) {
                val shape = RoundedCornerShape(20.dp)
                val christmas = look.christmas
                Box(
                    modifier = Modifier
                        .widthIn(max = maxWidth)
                        .fillMaxWidth()
                        .then(if (fullHeight) Modifier.fillMaxSize() else Modifier)
                        .christmasSnowSurface(christmas, shape)
                        .shadow(16.dp, shape)
                        .clip(shape)
                        .then(if (christmas == null && look.rain == null && look.galaxy == null) Modifier.background(look.head) else Modifier)
                ) {
                if (christmas != null) ChristmasDialogBackdrop(christmas, Modifier.matchParentSize())
                if (look.rain != null) OregonRainDialogBackdrop(Modifier.matchParentSize())
                if (look.galaxy != null) GalaxyDialogBackdrop(Modifier.matchParentSize())
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .then(if (fullHeight) Modifier.fillMaxSize() else Modifier)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(look.surface)
                            .padding(start = 20.dp, end = 14.dp, top = 14.dp, bottom = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        if (leading != null) leading()
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            if (look.rain != null) {
                                Text(
                                    title.uppercase(), color = look.title ?: look.text, fontFamily = look.titleFont,
                                    fontSize = 18.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 2.2.sp,
                                    maxLines = 1, overflow = TextOverflow.Ellipsis
                                )
                            } else if (look.galaxy != null) {
                                Text(
                                    title.uppercase(), color = look.title ?: look.text, fontFamily = look.titleFont,
                                    fontSize = 16.sp, fontWeight = FontWeight.Black, letterSpacing = 2.4.sp,
                                    maxLines = 1, overflow = TextOverflow.Ellipsis,
                                    style = LocalTextStyle.current.merge(TextStyle(shadow = GalaxyTitleGlow))
                                )
                            } else if (christmas != null) {
                                Text(
                                    title.uppercase(), color = look.title ?: look.text, fontFamily = look.titleFont,
                                    fontSize = 20.sp, fontWeight = FontWeight.Bold,
                                    letterSpacing = if (christmas == ChristmasSkin.SilentNight) 2.sp else 0.5.sp,
                                    maxLines = 1, overflow = TextOverflow.Ellipsis
                                )
                            } else {
                                Text(title, color = look.text, fontSize = 22.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            if (subtitle != null) Text(subtitle, color = look.text2, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        if (trailing != null) trailing()
                        IconAction(HoursIcons.Close, "Close", look, onDismiss, tonal = true, size = 48.dp)
                    }
                    if (christmas != null) ChristmasDialogTrim(christmas)
                    else if (look.galaxy != null) GalaxyHeaderTrim()
                    else Box(Modifier.fillMaxWidth().heightIn(min = 1.dp).then(if (look.rain != null) Modifier.rainEave() else Modifier).background(look.line))
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .then(if (fullHeight) Modifier.weight(1f) else Modifier.weight(1f, fill = false))
                            .then(if (scrollable) Modifier.verticalScroll(rememberScrollState()) else Modifier)
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) { content(look) }
                    if (footer != null) {
                        Box(Modifier.fillMaxWidth().heightIn(min = 1.dp).background(look.line))
                        Row(
                            modifier = Modifier.fillMaxWidth().rainLedge(0.dp).background(look.surface).padding(horizontal = 16.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            content = footer
                        )
                    }
                }
                // The popup's water, over its cards and below its title bar.
                if (look.rain != null) RainFrontWater(Modifier.matchParentSize())
                }
            }
        }
        }
    }
}

/** True when the standard (KKC-look) layout applies — not LCARS, not Retro. */
@Composable
fun isStandardLook(): Boolean {
    val c = com.example.timecard.ui.theme.LocalTimecardColors.current
    return !c.isLcars && !c.isRetro
}
