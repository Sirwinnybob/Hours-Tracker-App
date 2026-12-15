package com.example.timecard.ui.snowball

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.timecard.ui.shop.EmployeeRecipient
import com.example.timecard.ui.theme.AntonioFontFamily
import com.example.timecard.ui.theme.LcarsAnakiwa
import com.example.timecard.ui.theme.LcarsOrange
import com.example.timecard.ui.theme.LcarsRed
import com.example.timecard.ui.theme.LcarsTan
import com.example.timecard.ui.theme.LocalTimecardColors
import com.example.timecard.ui.theme.rememberRetroMotion
import com.example.timecard.ui.theme.timecardShape

/**
 * Pick a coworker and throw a snowball at the shop price. An elf fires it out of a cannon (see
 * [SnowballCannonSend]); [onThrow] writes the snowball as it's thrown.
 */
@Composable
fun ThrowSnowballDialog(
    coworkers: List<EmployeeRecipient>,
    cost: Int,
    available: Boolean,
    canAfford: Boolean,
    onDismiss: () -> Unit,
    onThrow: (EmployeeRecipient) -> Unit
) {
    val colors = LocalTimecardColors.current
    val lcars = colors.isLcars
    val motion = rememberRetroMotion()
    var query by remember { mutableStateOf("") }
    var picked by remember { mutableStateOf<EmployeeRecipient?>(null) }
    var thrown by remember { mutableStateOf(false) }
    fun up(s: String) = if (lcars) s.uppercase() else s
    val font = if (lcars) AntonioFontFamily else null

    var sentTo by remember { mutableStateOf("") }
    // With animations off, the throw closes straight away, as before.
    LaunchedEffect(thrown) {
        if (thrown && !motion) onDismiss()
    }

    Dialog(onDismissRequest = { if (!thrown) onDismiss() }, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        if (colors.isTerminal && !thrown) {
            // Terminal theme: a shell prompt picker, then the same cannon send (TerminalSnowballThrow.kt).
            TerminalThrowPanel(
                coworkers = coworkers, cost = cost, available = available, canAfford = canAfford, motionOn = motion,
                onDismiss = onDismiss, onThrow = onThrow,
                onLaunched = { name -> sentTo = name; thrown = true }
            )
            return@Dialog
        }
        if (thrown) {
            // The send: an elf loads the cannon, hides behind a present and fires it off the top of the screen.
            if (motion) SnowballCannonSend(targetName = sentTo, upperCase = lcars, onFinished = onDismiss)
            return@Dialog
        }
        Box(
            Modifier
                .fillMaxSize()
                .clickable(remember { MutableInteractionSource() }, null) { onDismiss() }
                .safeDrawingPadding()
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(
                Modifier
                    .widthIn(max = 520.dp)
                    .fillMaxWidth()
                    .clickable(remember { MutableInteractionSource() }, null) {}
                    .background(if (lcars) Color.Black else colors.surface, if (lcars) RectangleShape else timecardShape(RoundedCornerShape(16.dp)))
                    .then(if (lcars) Modifier.border(2.dp, LcarsOrange, RectangleShape) else Modifier)
                    .padding(24.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    ThemedSnowballIcon(Modifier.size(34.dp))
                    Spacer(Modifier.size(12.dp))
                    Text(up("Throw it at…"), fontSize = 20.sp, fontFamily = font, fontWeight = FontWeight.Bold, color = colors.textPrimary)
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    up(when {
                        !available -> "Snowballs are no longer in the shop."
                        !canAfford -> "You need $cost KK to throw one."
                        cost == 0 -> "Free to send. It lands the next time they interact with Hours Tracker or KKC."
                        else -> "It lands the next time they interact with Hours Tracker or KKC."
                    }),
                    fontSize = 13.sp, fontFamily = font, color = colors.textSecondary
                )
                Spacer(Modifier.height(12.dp))
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    singleLine = true,
                    placeholder = { Text(up("Search coworkers"), fontFamily = font) },
                    textStyle = TextStyle(fontFamily = font, fontSize = 15.sp, color = colors.textPrimary),
                    colors = TextFieldDefaults.colors(
                        focusedContainerColor = if (lcars) Color.Black else colors.input,
                        unfocusedContainerColor = if (lcars) Color.Black else colors.input,
                        focusedIndicatorColor = if (lcars) LcarsTan else colors.border,
                        unfocusedIndicatorColor = if (lcars) LcarsTan else colors.border
                    ),
                    shape = if (lcars) RectangleShape else timecardShape(RoundedCornerShape(10.dp)),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                val shown = coworkers.filter { c ->
                    query.isBlank() || (c.displayName ?: c.folderName).contains(query.trim(), ignoreCase = true)
                }
                LazyColumn(Modifier.fillMaxWidth().heightIn(max = 340.dp)) {
                    items(shown, key = { it.folderName }) { c ->
                        val sel = picked?.folderName == c.folderName
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .padding(vertical = 2.dp)
                                .background(
                                    if (sel) (if (lcars) LcarsAnakiwa.copy(alpha = 0.25f) else colors.accent.copy(alpha = 0.14f)) else Color.Transparent,
                                    if (lcars) RectangleShape else RoundedCornerShape(12.dp)
                                )
                                .clickable { picked = c }
                                .padding(horizontal = 10.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            val name = c.displayName ?: c.folderName
                            Box(
                                Modifier.size(34.dp).background(if (lcars) LcarsTan else colors.hover, if (lcars) RectangleShape else CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(name.take(1).uppercase(), fontFamily = font, fontWeight = FontWeight.Bold, color = if (lcars) Color.Black else colors.textPrimary)
                            }
                            Spacer(Modifier.size(12.dp))
                            Text(
                                up(name), fontFamily = font, fontSize = 16.sp,
                                fontWeight = if (sel) FontWeight.Bold else FontWeight.Normal,
                                color = colors.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    if (shown.isEmpty()) {
                        item {
                            Text(up(if (coworkers.isEmpty()) "No coworkers found." else "No one matches that."), fontFamily = font, color = colors.textSecondary, modifier = Modifier.padding(12.dp))
                        }
                    }
                }
                Spacer(Modifier.height(16.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(
                        onClick = onDismiss,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (lcars) LcarsRed else colors.hover,
                            contentColor = if (lcars) Color.White else colors.textPrimary
                        ),
                        shape = if (lcars) RoundedCornerShape(50) else timecardShape(RoundedCornerShape(8.dp)),
                        modifier = Modifier.weight(1f)
                    ) { Text(up("Cancel"), fontFamily = font, fontWeight = FontWeight.Bold) }
                    val target = picked
                    Button(
                        onClick = { if (target != null) { sentTo = target.displayName ?: target.folderName; onThrow(target); thrown = true } },
                        enabled = target != null && available && canAfford,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (lcars) LcarsAnakiwa else colors.accent,
                            contentColor = if (lcars) Color.Black else Color.White
                        ),
                        shape = if (lcars) RoundedCornerShape(50) else timecardShape(RoundedCornerShape(8.dp)),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(up(if (cost == 0) "Throw · Free" else "Throw · $cost KK"), fontFamily = font, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                    }
                }
            }
        }
    }
}
