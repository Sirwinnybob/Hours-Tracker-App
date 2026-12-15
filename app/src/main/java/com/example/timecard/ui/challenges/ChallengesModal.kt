package com.example.timecard.ui.challenges

import com.example.timecard.ui.theme.christmasSheet
import com.example.timecard.ui.theme.doubleBeveledBorder
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.timecard.ui.common.CoinIcon
import com.example.timecard.ui.theme.CoinAmber
import com.example.timecard.ui.theme.AntonioFontFamily
import com.example.timecard.ui.theme.LcarsOrange
import com.example.timecard.ui.theme.LcarsRed
import com.example.timecard.ui.theme.LcarsTan
import com.example.timecard.ui.theme.LcarsPurple
import com.example.timecard.ui.theme.LcarsBlueBell
import com.example.timecard.ui.theme.LocalTimecardColors
import androidx.compose.foundation.clickable
import androidx.compose.ui.graphics.RectangleShape
import com.example.timecard.ui.theme.RainDialogScope
import com.example.timecard.ui.theme.RainFrontWater
import com.example.timecard.ui.theme.rainEave
import com.example.timecard.ui.theme.rainLedge
import com.example.timecard.ui.theme.wakeRain

@Composable
fun ChallengesModal(
    viewModel: ChallengesViewModel,
    onLoad: () -> Unit,
    onDismiss: () -> Unit
) {
    if (LocalTimecardColors.current.isTerminal) {
        // Terminal: `goals` checklist (TerminalGoals.kt). The tab bar shows it inline; this is for other ways in.
        com.example.timecard.ui.timesheet.terminal.TermFullWindow("goals", onDismiss) { TerminalGoals(viewModel, weekNumber = "", onLoad = onLoad) }
        return
    }
    if (LocalTimecardColors.current.isRetro) {
        // Retro: "Weekly Challenges Setup" wizard (RetroChallengesSetup.kt, 2026-11-20 mockup).
        RetroChallengesSetup(viewModel, onLoad, onDismiss)
        return
    }
    val colors = LocalTimecardColors.current

    LaunchedEffect(Unit) { onLoad() }

    val modalContent = @Composable {
        Box(
            modifier = if (colors.isLcars) {
                Modifier.fillMaxSize().background(Color.Black)
            } else {
                Modifier
                    .fillMaxSize()
                    .background(com.example.timecard.ui.theme.retroAwareScrim(colors))
                    .wakeRain()
                    .padding(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 48.dp)
                    .safeDrawingPadding()
            },
            contentAlignment = if (colors.isLcars) Alignment.TopCenter else Alignment.Center
        ) {
            Box {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            if (colors.isLcars) Color.Black else colors.surface,
                            if (colors.isLcars) RectangleShape else com.example.timecard.ui.theme.timecardShape(RoundedCornerShape(20.dp))
                        )
                        .then(if (colors.isRetro) Modifier.doubleBeveledBorder() else Modifier)
                        .christmasSheet(colors, RoundedCornerShape(20.dp))
                ) {
                    if (colors.isRetro) {
                        com.example.timecard.ui.theme.RetroTitleBar(title = "WEEKLY CHALLENGES", onClose = onDismiss)
                    }
                    if (colors.isLcars) {
                        com.example.timecard.ui.timesheet.lcars.LcarsScreenHeader("WEEKLY CHALLENGES", onClose = { onDismiss() })
                        Spacer(Modifier.height(10.dp))
                    }

                    Column(
                        modifier = Modifier.fillMaxWidth()
                            .padding(if (colors.isLcars) 16.dp else 24.dp)
                    ) {
                        if (!colors.isLcars && !colors.isRetro) {
                            Text(
                                if (colors.isRetro) "🎯 Weekly Challenges" else "Weekly Challenges",
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Bold,
                                color = colors.textPrimary,
                                modifier = Modifier.fillMaxWidth().rainEave()
                            )
                            Spacer(Modifier.height(4.dp))
                        }

                        Text(
                            text = if (colors.isLcars) "COMPLETE CHALLENGES TO EARN BONUS KK COINS!" else "Complete challenges to earn bonus KK Coins!",
                            fontFamily = if (colors.isLcars) AntonioFontFamily else null,
                            fontSize = 13.sp,
                            color = colors.textSecondary
                        )

                        Spacer(Modifier.height(16.dp))

                        if (viewModel.isLoading) {
                            Box(
                                modifier = Modifier.fillMaxWidth().height(200.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                CircularProgressIndicator(color = colors.accent, modifier = Modifier.size(40.dp))
                            }
                        } else if (viewModel.challengeProgress.isEmpty()) {
                            Box(
                                modifier = Modifier.fillMaxWidth().height(120.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = if (colors.isLcars) "NO ACTIVE CHALLENGES THIS WEEK" else "No challenges this week",
                                    fontFamily = if (colors.isLcars) AntonioFontFamily else null,
                                    color = colors.textSecondary,
                                    fontSize = 14.sp
                                )
                            }
                        } else {
                            LazyColumn(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(max = 400.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                items(viewModel.challengeProgress) { cp ->
                                    ChallengeCard(cp = cp)
                                }
                            }
                        }

                        if (!colors.isLcars) {
                            Spacer(Modifier.height(16.dp))
                            Button(
                                onClick = onDismiss,
                                colors = ButtonDefaults.buttonColors(containerColor = colors.hover),
                                shape = com.example.timecard.ui.theme.timecardShape(RoundedCornerShape(8.dp)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Close", color = colors.textPrimary, fontWeight = FontWeight.Bold)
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
private fun ChallengeCard(cp: ChallengeProgress) {
    val colors = LocalTimecardColors.current
    val isLcars = colors.isLcars

    if (isLcars) {
        val spineColor = if (cp.isComplete) LcarsTan else LcarsBlueBell
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color.Black)
                .height(IntrinsicSize.Min)
        ) {
            // Left colored spine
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
                Row(verticalAlignment = Alignment.CenterVertically) {
                    com.example.timecard.ui.common.FunEmojiOr(cp.challenge.icon) { com.example.timecard.ui.common.FunIconTile(com.example.timecard.ui.common.FunIcons.Challenge, size = 40.dp, iconSize = 26.dp, dark = LocalTimecardColors.current.isDark) }
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = cp.challenge.title.uppercase(),
                            fontFamily = AntonioFontFamily,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (cp.isComplete) LcarsTan else colors.textPrimary
                        )
                        Text(
                            text = cp.challenge.description.uppercase(),
                            fontFamily = AntonioFontFamily,
                            fontSize = 12.sp,
                            color = colors.textSecondary
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    if (cp.isComplete) {
                        Text("COMPLETE", fontFamily = AntonioFontFamily, fontWeight = FontWeight.Bold, fontSize = 12.sp, color = LcarsTan)
                    } else {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            CoinIcon(size = 14.dp)
                            Spacer(Modifier.width(3.dp))
                            Text(
                                text = "+${cp.challenge.reward}",
                                fontFamily = AntonioFontFamily,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = CoinAmber
                            )
                        }
                    }
                }

                if (!cp.isComplete) {
                    Spacer(Modifier.height(8.dp))
                    LinearProgressIndicator(
                        progress = { cp.progress.toFloat().coerceIn(0f, 1f) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RectangleShape),
                        color = LcarsOrange,
                        trackColor = Color(0xFF222222)
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = "${(cp.progress * 100).toInt()}% COMPLETE",
                        fontFamily = AntonioFontFamily,
                        fontSize = 11.sp,
                        color = colors.textSecondary
                    )
                } else {
                    Spacer(Modifier.height(4.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        CoinIcon(size = 12.dp)
                        Spacer(Modifier.width(3.dp))
                        Text(
                            text = "+${cp.challenge.reward} KK COINS EARNED!",
                            fontFamily = AntonioFontFamily,
                            fontSize = 11.sp,
                            color = LcarsTan,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    } else {
        val bgColor = when {
            cp.isComplete -> colors.accent.copy(alpha = 0.12f)
            else          -> colors.hover
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .rainLedge(12.dp)
                .background(bgColor, com.example.timecard.ui.theme.timecardShape(RoundedCornerShape(12.dp)))
                .padding(horizontal = 14.dp, vertical = 12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                com.example.timecard.ui.common.FunEmojiOr(cp.challenge.icon) { com.example.timecard.ui.common.FunIconTile(com.example.timecard.ui.common.FunIcons.Challenge, size = 40.dp, iconSize = 26.dp, dark = LocalTimecardColors.current.isDark) }
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        cp.challenge.title,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (cp.isComplete) colors.accent else colors.textPrimary
                    )
                    Text(
                        cp.challenge.description,
                        fontSize = 12.sp,
                        color = colors.textSecondary
                    )
                }
                Spacer(Modifier.width(8.dp))
                if (cp.isComplete) {
                    if (colors.isRetro) Text("✅", fontSize = 20.sp) else androidx.compose.material3.Icon(com.example.timecard.ui.timesheet.standard.HoursIcons.Check, contentDescription = "Done", tint = colors.textGreen, modifier = Modifier.size(22.dp))
                } else {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        CoinIcon(size = 14.dp)
                        Spacer(Modifier.width(3.dp))
                        Text(
                            "+${cp.challenge.reward}",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = CoinAmber
                        )
                    }
                }
            }

            if (!cp.isComplete) {
                Spacer(Modifier.height(8.dp))
                LinearProgressIndicator(
                    progress = { cp.progress.toFloat().coerceIn(0f, 1f) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(3.dp)),
                    color = colors.accent,
                    trackColor = colors.surface
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    "${(cp.progress * 100).toInt()}%",
                    fontSize = 11.sp,
                    color = colors.textSecondary
                )
            } else {
                Spacer(Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    CoinIcon(size = 12.dp)
                    Spacer(Modifier.width(3.dp))
                    Text(
                        "+${cp.challenge.reward} KK Coins earned!",
                        fontSize = 11.sp,
                        color = colors.accent,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }
    }
}
