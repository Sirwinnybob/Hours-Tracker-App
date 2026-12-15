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
        assertEquals(ShopItemState.CanBuy, shopItemState(
            requireNotNull(availableSnowball(listOf(snowball.copy(price = 0)))), emptyList(), 0, false, false
        ))
        assertNull(availableSnowball(listOf(snowball.copy(inShop = false))))
        assertNull(availableSnowball(emptyList()))
    }

    @Test fun aSoldOutInvalidOrDuplicateListingHidesTheShortcut() {
        val snowball = ShopItem(id = SnowballRules.ITEM_ID, price = 0)
        assertNull(availableSnowball(listOf(snowball.copy(quantity = 0))))
        assertNull(availableSnowball(listOf(snowball.copy(price = -1))))
        assertNull(availableSnowball(listOf(snowball, snowball)))
    }
}
