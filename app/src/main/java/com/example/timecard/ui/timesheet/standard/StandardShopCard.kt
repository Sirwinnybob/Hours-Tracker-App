package com.example.timecard.ui.timesheet.standard

import com.example.timecard.ui.snowball.ThemedSnowballIcon
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** A persistent shop shortcut and current balance for the standard timesheet themes. */
@Composable
internal fun StandardShopCard(look: StandardLook, coins: Int, onShop: () -> Unit, onSnowball: (() -> Unit)?) {
    SectionCard(look) {
        SectionTitle(look, "Shop")
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Box(Modifier.size(30.dp).clip(CircleShape).background(look.soft), contentAlignment = Alignment.Center) {
                Text("K", color = look.softText, fontWeight = FontWeight.Bold, fontSize = 16.sp)
            }
            Text("%,d".format(coins), color = look.text, fontWeight = FontWeight.Bold, fontSize = 26.sp, maxLines = 1)
            Text("Kustom Kash", color = look.text2, fontSize = 14.sp, maxLines = 1)
        }
        PillButton("Open the shop", look, onShop, modifier = Modifier.fillMaxWidth(), kind = PillKind.Filled, icon = HoursIcons.Shop, height = 44.dp, fontSize = 15)
        if (onSnowball != null) {
            PillButton(
                "Throw Snowball", look, onSnowball, modifier = Modifier.fillMaxWidth(), height = 44.dp, fontSize = 15,
                leading = { ThemedSnowballIcon(Modifier.size(30.dp)) }
            )
        }
    }
}
