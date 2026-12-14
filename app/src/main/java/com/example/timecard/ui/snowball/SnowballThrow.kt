package com.example.timecard.ui.snowball

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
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
import androidx.compose.ui.geometry.Offset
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
import com.example.timecard.domain.snowball.SnowballRules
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
 * After buying a snowball: pick a coworker and throw it. The ball winds up and flies off the top of
 * the screen; [onThrow] runs as it's thrown (that's where it is written and the KK taken).
 */
@Composable
fun ThrowSnowballDialog(
    coworkers: List<EmployeeRecipient>,
    throwsLeftToday: Int,
    cost: Int,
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

    val flight = remember { Animatable(0f) }
    LaunchedEffect(thrown) {
        if (!thrown) return@LaunchedEffect
        if (motion) flight.animateTo(1f, tween(1000, easing = LinearEasing))
        onDismiss()
    }

    Dialog(onDismissRequest = { if (!thrown) onDismiss() }, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Box(
            Modifier
                .fillMaxSize()
                .clickable(remember { MutableInteractionSource() }, null) { if (!thrown) onDismiss() }
                .safeDrawingPadding()
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            if (thrown) {
                // The throw: a short wind-up, then an arc up and off the top right, shrinking, with a trail.
                Canvas(Modifier.fillMaxSize()) {
                    val u = flight.value
                    val sx = size.width / 2f
                    val sy = size.height * 0.72f
                    fun at(k: Float) = Offset(sx + size.width * 0.42f * k, sy + 40f * density - (sy + 260f * density) * k + 260f * density * k * k * 0.3f)
                    if (u < 0.18f) {
                        val k = ease(u / 0.18f)
                        drawSnowballIcon(Offset(sx, sy + 40f * density * k), (46f + 4f * k) * density)
                    } else {
                        val k = easeOut((u - 0.18f) / 0.82f)
                        for (j in 1 until 10) {
                            val kk = ((u - 0.18f) / 0.82f - j * 0.035f)
                            if (kk <= 0f) continue
                            val p = at(easeOut(kk))
                            drawCircle(Color.White.copy(alpha = 0.8f * (1 - j / 10f)), (6f * (1 - j / 10f) + 2f) * density, p)
                            drawCircle(Color(0xFF9EC3E0).copy(alpha = 0.35f * (1 - j / 10f)), (9f * (1 - j / 10f) + 2f) * density, p)
                        }
                        if (u < 1f) drawSnowballIcon(at(k), 50f * (1f - 0.85f * k) * density)
                    }
                }
                return@Box
            }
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
                    Canvas(Modifier.size(30.dp)) { drawSnowballIcon(center, size.minDimension / 2f) }
                    Spacer(Modifier.size(12.dp))
                    Text(up("Throw it at…"), fontSize = 20.sp, fontFamily = font, fontWeight = FontWeight.Bold, color = colors.textPrimary)
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    up(
                        when {
                            throwsLeftToday <= 0 -> "You've thrown all ${SnowballRules.DAILY_LIMIT} for today. More tomorrow."
                            !canAfford -> "You need $cost KK to throw one."
                            else -> "$throwsLeftToday of ${SnowballRules.DAILY_LIMIT} left today. It lands next time they open Hours Tracker or KKC."
                        }
                    ),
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
                        onClick = { if (target != null) { onThrow(target); thrown = true } },
                        enabled = target != null && throwsLeftToday > 0 && canAfford,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (lcars) LcarsAnakiwa else colors.accent,
                            contentColor = if (lcars) Color.Black else Color.White
                        ),
                        shape = if (lcars) RoundedCornerShape(50) else timecardShape(RoundedCornerShape(8.dp)),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(up("Throw · $cost KK"), fontFamily = font, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                    }
                }
            }
        }
    }
}
