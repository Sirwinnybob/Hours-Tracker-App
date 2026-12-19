package com.example.timecard.ui.shop

import android.app.Application
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.timecard.data.model.PlayerProfile
import com.example.timecard.data.model.RunningStats
import com.example.timecard.data.model.ShopItem
import com.example.timecard.data.repository.FileRepository
import com.example.timecard.domain.snowball.Snowball
import com.example.timecard.domain.snowball.SnowballRules
import com.example.timecard.ui.profile.ProfileViewModel
import com.google.gson.Gson
import java.lang.reflect.Proxy
import java.util.concurrent.ConcurrentLinkedQueue
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicReference
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.delay
import kotlinx.coroutines.job
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SnowballSendingTest {
    private val viewModels = mutableListOf<ViewModel>()

    @Before fun setUp() { Dispatchers.setMain(UnconfinedTestDispatcher()) }

    @After fun tearDown() {
        try {
            runBlocking {
                withTimeout(5_000) {
                    viewModels.forEach { it.viewModelScope.coroutineContext.job.cancelAndJoin() }
                }
            }
        } finally {
            Dispatchers.resetMain()
        }
    }

    @Test fun loginLoadsTheShortcutButDefersArtworkAndNoteRecipientsUntilOpen() = runBlocking {
        val imageReads = AtomicInteger()
        val folderScans = AtomicInteger()
        val catalogReads = AtomicInteger()
        val item = ShopItem(id = SnowballRules.ITEM_ID, imageFile = "test.png")
        val repo = Proxy.newProxyInstance(FileRepository::class.java.classLoader, arrayOf(FileRepository::class.java)) {
                _, method, _ ->
            when (method.name) {
                "loadShopCatalog", "loadFullShopCatalog" -> {
                    catalogReads.incrementAndGet()
                    listOf(item)
                }
                "shopCatalogStamp" -> com.example.timecard.data.repository.CatalogStamp(1, 100)
                "loadGlobalBinaryFile" -> {
                    imageReads.incrementAndGet()
                    byteArrayOf(1)
                }
                "listEmployeeFolders" -> {
                    folderScans.incrementAndGet()
                    emptyList<String>()
                }
                else -> null
            }
        } as FileRepository
        val profile = ProfileViewModel(Application()).also { viewModels += it }
        val shop = ShopViewModel().also { viewModels += it }
        shop.initialize(repo, profile)
        withTimeout(5_000) { while (shop.snowballShortcut == null) delay(5) }
        repeat(3) { shop.refreshSnowballShortcut(force = false) }
        assertEquals(1, catalogReads.get())
        assertEquals(0, imageReads.get())
        assertEquals(0, folderScans.get())
        shop.reloadAndMarkSeen()
        withTimeout(5_000) { while (folderScans.get() == 0) delay(5) }
        assertEquals(1, imageReads.get())
        assertEquals(2, catalogReads.get())
        shop.refreshSnowballShortcut()
        assertEquals(3, catalogReads.get())
    }

    @Test fun aFreeListingAllowsSendingWithZeroCoins() = runBlocking {
        checkThrow(coins = 0, delivered = true)
    }

    @Test fun sendingLeavesAnExistingBalanceAndPurchaseHistoryUntouched() = runBlocking {
        checkThrow(coins = 50, delivered = true)
    }

    @Test fun failedDeliveryLeavesTheProfileUntouchedAndReportsFailure() = runBlocking {
        checkThrow(coins = 0, delivered = false)
    }

    @Test fun aPaidListingChargesExactlyItsCurrentPrice() = runBlocking {
        checkThrow(coins = 50, price = 7, delivered = true)
    }

    @Test fun anUnaffordableListingDoesNotDeliverOrCharge() = runBlocking {
        checkThrow(coins = 6, price = 7, delivered = false, blocked = true)
    }

    @Test fun hidingOrDeletingTheListingHidesTheButtonAndBlocksAnOpenDialog() = runBlocking {
        for (delete in listOf(false, true)) {
            checkThrow(coins = 50, delivered = false, blocked = true, afterOpen = {
                if (delete) emptyList() else it.map { item -> item.copy(inShop = false) }
            })
        }
    }

    @Test fun aChangedPriceMustBeConfirmedBeforeDelivery() = runBlocking {
        checkThrow(coins = 50, delivered = false, blocked = true, afterOpen = {
            it.map { item -> item.copy(price = 9) }
        })
    }

    private suspend fun checkThrow(
        coins: Int, delivered: Boolean, price: Int = 0, blocked: Boolean = false,
        afterOpen: ((List<ShopItem>) -> List<ShopItem>)? = null
    ) {
        val gson = Gson()
        val initial = PlayerProfile(coins = coins, runningStats = RunningStats(backfillComplete = true))
        val profileWrites = AtomicInteger()
        val inboxWrites = ConcurrentLinkedQueue<List<String>>()
        val catalog = AtomicReference(listOf(ShopItem(id = SnowballRules.ITEM_ID, price = price)))
        val repo = Proxy.newProxyInstance(FileRepository::class.java.classLoader, arrayOf(FileRepository::class.java)) {
                _, method, args ->
            when (method.name) {
                "loadShopCatalog", "loadFullShopCatalog" -> catalog.get()
                "loadGlobalFile" -> if (args[0] == "shop_catalog.json") gson.toJson(mapOf("items" to catalog.get())) else null
                "loadGenericJSON" -> if (args[1] == "profile.json") gson.toJson(initial) else null
                "acquireLock" -> true
                "saveGenericJSON" -> { profileWrites.incrementAndGet(); "SUCCESS" }
                "saveInDir" -> {
                    inboxWrites.add(args.map { it as String })
                    if (delivered) "SUCCESS" else "ERROR"
                }
                else -> when {
                    List::class.java.isAssignableFrom(method.returnType) -> emptyList<Any>()
                    method.returnType == java.lang.Boolean.TYPE -> false
                    else -> null
                }
            }
        } as FileRepository
        val profile = ProfileViewModel(Application()).also { viewModels += it }
        profile.initialize("389", "Winston", repo)
        val shop = ShopViewModel().also { viewModels += it }
        shop.initialize(repo, profile)
        withTimeout(5_000) {
            while (profile.loadedProfileFor != "389" || shop.items.isEmpty()) delay(5)
        }
        assertEquals(price, shop.items.single().price)
        afterOpen?.let { catalog.set(it(catalog.get())) }

        shop.throwSnowball(EmployeeRecipient("623", "Tye"), expectedPrice = price)
        withTimeout(5_000) {
            while (shop.limitedClaimResult == null) delay(5)
        }

        if (blocked) {
            assertTrue(inboxWrites.isEmpty())
        } else {
            val write = inboxWrites.single()
            assertEquals(listOf("623", SnowballRules.INBOX_DIR), write.take(2))
            val snowball = gson.fromJson(write[3], Snowball::class.java)
            assertEquals("389", snowball.fromPin)
            assertEquals(SnowballRules.inboxFileName(snowball.id), write[2])
        }
        if (delivered && price > 0) {
            withTimeout(5_000) { while (profileWrites.get() == 0) delay(5) }
            assertEquals(coins - price, profile.profile.coins)
            assertEquals(price, profile.profile.purchaseHistory.single().price)
        } else {
            assertEquals(initial, profile.profile)
            assertEquals(0, profileWrites.get())
        }
        if (!blocked) assertTrue(shop.limitedClaimResult!!.contains(if (delivered) "on its way" else "Couldn't throw"))
        if (afterOpen != null && availableSnowball(catalog.get()) == null) {
            shop.refreshSnowballShortcut()
            assertEquals(null, shop.snowballShortcut)
            assertTrue(shop.items.none { it.id == SnowballRules.ITEM_ID })
        }
    }
}
