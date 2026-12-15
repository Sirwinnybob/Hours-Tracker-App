package com.example.timecard.domain.snowball

import java.io.File
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SnowballInteractionWiringTest {
    @Test fun snowballsStartOnTouchAndAreRecordedOnlyAfterClearing() {
        val base = File("src/main/java/com/example/timecard/ui/snowball")
        val host = File(base, "SnowballHost.kt").readText()
        val overlay = File(base, "SnowballOverlay.kt").readText()
        val touch = host.indexOf("awaitFirstDown(")
        val land = host.indexOf("land(decision.volley)")
        val clear = host.indexOf("onCleared = { cleared")
        val receipt = host.indexOf("box.markLanded(")
        assertTrue(touch >= 0 && land > touch && clear > land && receipt > clear)
        assertFalse(host.contains("justOpened"))
        assertFalse(overlay.contains("AUTO_MELT_MS"))
    }
    @Test fun throwingChecksTheCatalogAndConfirmedPriceWithoutADailyLimit() {
        val shop = File("src/main/java/com/example/timecard/ui/shop/ShopViewModel.kt").readText()
        val dialog = File("src/main/java/com/example/timecard/ui/snowball/SnowballThrow.kt").readText()
        val throwAction = shop.substringAfter("fun throwSnowball(target:").substringBefore("\n    }\n}")
        assertTrue(throwAction.contains("repo.loadSnowballOffer()"))
        assertTrue(throwAction.contains("offer.price != expectedPrice"))
        assertTrue(throwAction.contains("if (offer.price > 0)"))
        assertFalse(throwAction.contains("purchaseHistory"))
        assertFalse(throwAction.contains("snowballsLeftToday"))
        assertTrue(dialog.contains("enabled = target != null && available && canAfford"))
        assertFalse(dialog.contains("throwsLeftToday"))
    }

    @Test fun returnsRefreshTheShopAndHideWhenTheListingDisappears() {
        val host = File("src/main/java/com/example/timecard/ui/snowball/SnowballHost.kt").readText()
        assertTrue(host.contains("repo?.loadSnowballOffer()"))
        assertTrue(host.contains("offer.price != prompt.price"))
        assertTrue(host.contains("returnPrompt = null"))
        assertTrue(host.contains("LaunchedEffect(pin, repo, returnPrompt?.key)"))
        assertTrue(host.contains("status = if (ok) SnowballReturnStatus.Sent else SnowballReturnStatus.Failed"))
    }
}
