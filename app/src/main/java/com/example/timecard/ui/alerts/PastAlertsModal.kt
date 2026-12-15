package com.example.timecard.ui.alerts

import com.example.timecard.ui.theme.christmasSheet
import com.example.timecard.ui.theme.doubleBeveledBorder
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.timecard.ui.theme.AntonioFontFamily
import com.example.timecard.ui.theme.LcarsOrange
import com.example.timecard.ui.theme.LcarsRed
import com.example.timecard.ui.theme.LcarsTan
import com.example.timecard.ui.theme.LcarsAnakiwa
import com.example.timecard.ui.theme.LocalTimecardColors
import androidx.compose.foundation.clickable
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.RectangleShape
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import com.example.timecard.ui.theme.RainDialogScope
import com.example.timecard.ui.theme.RainFrontWater
import com.example.timecard.ui.theme.rainEave
import com.example.timecard.ui.theme.rainLedge
import com.example.timecard.ui.theme.wakeRain

@Composable
fun PastAlertsModal(
    viewModel: AlertsViewModel,
    onDismiss: () -> Unit
) {
    if (LocalTimecardColors.current.isTerminal) {
        // Terminal: `mail` window (TerminalAlerts.kt). The tab bar shows it inline; this is for other ways in.
        com.example.timecard.ui.timesheet.terminal.TermFullWindow("mail", onDismiss) { TerminalMail(viewModel, user = "you") }
        return
    }
    if (LocalTimecardColors.current.isRetro) {
        // Retro: "KKC Mail" (RetroMail.kt, 2026-11-20 mockup).
        RetroMail(viewModel, onDismiss)
        return
    }
    val colors = LocalTimecardColors.current

    LaunchedEffect(Unit) {
        viewModel.loadPastAlerts()
    }

    val modalContent = @Composable {
        Box(
            modifier = if (colors.isLcars) {
                Modifier.fillMaxSize().background(Color.Black)
            } else {
                Modifier
                    .fillMaxSize()
                    .background(com.example.timecard.ui.theme.retroAwareScrim(colors))
                    .wakeRain()
                    .padding(bottom = 48.dp)
                    .safeDrawingPadding()
            },
            contentAlignment = if (colors.isLcars) Alignment.TopCenter else Alignment.Center
        ) {
            Box {
                Column(
                    modifier = Modifier
                        .fillMaxWidth(if (colors.isLcars) 1f else 0.92f)
                        .padding(vertical = if (colors.isLcars) 0.dp else 32.dp)
                        .background(
                            if (colors.isLcars) Color.Black else colors.surface,
                            if (colors.isLcars) RectangleShape else com.example.timecard.ui.theme.timecardShape(RoundedCornerShape(16.dp))
                        )
                        .then(if (colors.isRetro) Modifier.doubleBeveledBorder() else Modifier)
                        .christmasSheet(colors, RoundedCornerShape(16.dp))
                ) {
                    if (colors.isRetro) {
                        com.example.timecard.ui.theme.RetroTitleBar(title = "PAST ALERTS", onClose = onDismiss)
                    }
                    if (colors.isLcars) {
                        com.example.timecard.ui.timesheet.lcars.LcarsScreenHeader("PAST ALERTS", onClose = { onDismiss() })
                        Spacer(Modifier.height(10.dp))
                    }

                    Column(modifier = Modifier.padding(if (colors.isLcars) 16.dp else 20.dp)) {
                        if (!colors.isLcars) {
                        // Header
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth().rainEave()
                        ) {
                            Text(
                                text = if (colors.isRetro) "\uD83D\uDCCB Past Alerts" else "Past alerts",
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Bold,
                                color = colors.textHeading,
                                modifier = Modifier.weight(1f)
                            )
                            TextButton(onClick = onDismiss) {
                                Text("\u2715 Close", color = colors.textSecondary)
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))
                        }

                        if (viewModel.allAlerts.isEmpty()) {
                            Text(
                                text = if (colors.isLcars) "NO ALERTS RECORDED" else "No alerts yet",
                                fontFamily = if (colors.isLcars) AntonioFontFamily else null,
                                color = colors.textSecondary,
                                fontSize = 14.sp,
                                textAlign = TextAlign.Center,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 32.dp)
                            )
                        } else {
                            LazyColumn(
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                items(viewModel.allAlerts, key = { it.id }) { alert ->
                                    PastAlertItem(alert = alert)
                                }
                            }
                        }
                    }

                    if (colors.isLcars) {
                        Spacer(Modifier.height(4.dp))
                        // Classic frame already closes the screen below; no extra tan strip.
                    }
                }
                // Rain theme: the popup's water, drawn over its sheet.
                RainFrontWater(Modifier.matchParentSize())
            }
        }
    }

    if (colors.isLcars) {
        modalContent()
    } else {
        Dialog(
            onDismissRequest = onDismiss,
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            RainDialogScope { modalContent() }
        }
    }
}

@Composable
private fun PastAlertItem(alert: AlertsViewModel.MergedAlert) {
    val colors = LocalTimecardColors.current
    val isLcars = colors.isLcars

    if (isLcars) {
        val spineColor = if (alert.acknowledged) LcarsTan else LcarsOrange
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color.Black)
                .height(IntrinsicSize.Min)
        ) {
            // Left indicator spine
            Box(
                modifier = Modifier
                    .width(8.dp)
                    .fillMaxHeight()
                    .background(spineColor)
            )
            Spacer(modifier = Modifier.width(6.dp))
            // Content Box
            Column(
                modifier = Modifier
                    .weight(1f)
                    .background(Color(0xFF111111))
                    .padding(12.dp)
            ) {
                Text(
                    text = formatAlertMessage(alert.message).text.uppercase(),
                    fontFamily = AntonioFontFamily,
                    fontSize = 14.sp,
                    color = colors.textPrimary
                )
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    val dateStr = try {
                        val instant = java.time.Instant.parse(alert.sentAt)
                        val formatter = java.time.format.DateTimeFormatter.ofPattern("MM/dd/yyyy h:mm a")
                            .withZone(java.time.ZoneId.systemDefault())
                        formatter.format(instant)
                    } catch (e: Exception) {
                        alert.sentAt
                    }
                    Text(
                           text = "FROM ${alert.sentBy?.uppercase() ?: "ADMIN"} // $dateStr",
                           fontFamily = AntonioFontFamily,
                           fontSize = 11.sp,
                           color = colors.textSecondary,
                           modifier = Modifier.weight(1f)
                    )
                    val badgeColor = if (alert.acknowledged) LcarsTan else LcarsOrange
                    val badgeText = if (alert.acknowledged) "ACKNOWLEDGED" else "PENDING"
                    Text(
                        text = badgeText,
                        fontFamily = AntonioFontFamily,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = badgeColor
                    )
                }
                if (!alert.response.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "REPLY: \"${alert.response.uppercase()}\"",
                        fontFamily = AntonioFontFamily,
                        fontSize = 12.sp,
                        color = LcarsAnakiwa
                    )
                }
            }
        }
    } else {
        Card(
            shape = com.example.timecard.ui.theme.timecardShape(RoundedCornerShape(10.dp)),
            colors = CardDefaults.cardColors(
                containerColor = if (alert.acknowledged) {
                    colors.surface
                } else {
                    Color(0xFFFFF3CD).copy(alpha = 0.15f)
                }
            ),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
            modifier = Modifier.fillMaxWidth().rainLedge(10.dp)
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                // Message
                Text(
                    text = formatAlertMessage(alert.message),
                    fontSize = 14.sp,
                    color = colors.textPrimary
                )

                Spacer(modifier = Modifier.height(6.dp))

                // Meta row
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    val dateStr = try {
                        val instant = java.time.Instant.parse(alert.sentAt)
                        val formatter = java.time.format.DateTimeFormatter.ofPattern("MM/dd/yyyy h:mm a")
                            .withZone(java.time.ZoneId.systemDefault())
                        formatter.format(instant)
                    } catch (e: Exception) {
                        alert.sentAt
                    }

                    Text(
                        text = "From ${alert.sentBy ?: "Admin"} \u2022 $dateStr",
                        fontSize = 11.sp,
                        color = colors.textSecondary,
                        modifier = Modifier.weight(1f)
                    )

                    Spacer(modifier = Modifier.width(8.dp))

                    // Badge
                    val badgeColor = if (alert.acknowledged) Color(0xFF48BB78) else Color(0xFFECC94B)
                    val badgeText = if (alert.acknowledged) "\u2713 Acknowledged" else "Pending"
                    Text(
                        text = badgeText,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = badgeColor
                    )
                }

                // Response if present
                if (!alert.response.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Reply: \"${alert.response}\"",
                        fontSize = 12.sp,
                        fontStyle = FontStyle.Italic,
                        color = colors.accent
                    )
                }
            }
        }
    }
}
