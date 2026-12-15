package com.example.timecard.ui.shop

import com.example.timecard.data.model.ShopItem
import com.example.timecard.domain.snowball.SnowballRules
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SnowballShortcutTest {
    @Test fun shortcutFollowsShopAvailabilityAndCurrentPrice() {
        val snowball = ShopItem(id = SnowballRules.ITEM_ID, price = 23, inShop = true)
        assertEquals(snowball, availableSnowball(listOf(snowball)))
        assertNull(availableSnowball(listOf(snowball.copy(inShop = false))))
        assertNull(availableSnowball(emptyList()))
    }
}
