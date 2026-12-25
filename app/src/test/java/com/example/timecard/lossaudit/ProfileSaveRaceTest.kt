package com.example.timecard.lossaudit

import android.app.Application
import com.example.timecard.data.model.PlayerProfile
import com.example.timecard.data.model.TimecardData
import com.example.timecard.data.model.TimecardRow
import com.example.timecard.data.repository.FileRepository
import com.example.timecard.domain.DateUtils
import com.example.timecard.ui.profile.ProfileViewModel
import com.google.gson.Gson
import java.lang.reflect.Proxy
import java.util.Collections
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/** Coins and purchases must survive overlapping profile work (2026-12-24 audit). */
@OptIn(ExperimentalCoroutinesApi::class)
class ProfileSaveRaceTest {
    private val gson = Gson()
    private val profiles: MutableList<String> = Collections.synchronizedList(mutableListOf())
    @Volatile private var beforeProfileSave: () -> Unit = {}
    @Volatile private var beforeWeekLoad: () -> Unit = {}
    private val start = """{"coins":500,"runningStats":{"backfillComplete":true}}"""

    private val repository = Proxy.newProxyInstance(
        FileRepository::class.java.classLoader, arrayOf(FileRepository::class.java)
    ) { _, method, args ->
        when (method.name) {
            "loadGenericJSON" -> if (args!![1] == "profile.json") start else null
            "saveGenericJSON" -> { beforeProfileSave(); profiles.add(args!![2] as String); "SUCCESS" }
            "loadFile" -> { beforeWeekLoad(); null }
            "acquireLock" -> true
            "employeeFileExists" -> true
            "loadChallenges", "loadEmployeeActivityEvents", "listFilesInDir" -> emptyList<Any>()
            else -> null
        }
    } as FileRepository

    @Before fun setUp() = Dispatchers.setMain(Dispatchers.Unconfined)
    @After fun tearDown() = Dispatchers.resetMain()

    private fun loadedModel() = ProfileViewModel(Application()).also { model ->
        model.initialize("101", "Test", repository)
        waitUntil(what = "profile load") { model.loadedProfileFor == "101" }
    }

    private fun lastSaved(): PlayerProfile = gson.fromJson(profiles.last(), PlayerProfile::class.java)

    @Test fun `the newest profile is the one left on disk`() {
        val entered = CountDownLatch(1)
        val release = CountDownLatch(1)
        val model = loadedModel()
        beforeProfileSave = { entered.countDown(); release.await(10, TimeUnit.SECONDS) }
        assertTrue(model.processPurchase("theme_a", "A", 100))
        assertTrue(entered.await(5, TimeUnit.SECONDS))
        beforeProfileSave = {}
        assertTrue(model.processPurchase("theme_b", "B", 100))
        Thread.sleep(200) // the second write must wait for the stalled first one
        assertEquals(0, profiles.size)
        release.countDown()
        waitUntil(what = "both saves") { profiles.size == 2 }
        assertEquals(300, lastSaved().coins)
        assertEquals(listOf("theme_a", "theme_b"), lastSaved().inventory)
    }

    @Test fun `a purchase made while a timecard save is being rewarded is kept`() {
        val entered = CountDownLatch(1)
        val release = CountDownLatch(1)
        val model = loadedModel()
        waitUntil(what = "ready for rewards") { runCatching { model.syncExternalSnowballCharges() }.isSuccess }
        val week = DateUtils.getWeekStartingMonday()
        val older = DateUtils.getPreviousMonday(week)
        beforeWeekLoad = { entered.countDown(); release.await(10, TimeUnit.SECONDS) }
        val card = TimecardData(employeeName = "101", weekStarting = week, updatedAt = "", rows = listOf(TimecardRow(job = "SHOP")))
        model.onTimecardSaved(card, listOf(week, older))
        assertTrue(entered.await(5, TimeUnit.SECONDS))
        assertTrue(model.processPurchase("theme_a", "A", 100))
        val savesBefore = 1
        release.countDown()
        waitUntil(what = "reward save") { profiles.size > savesBefore }
        assertTrue("purchase undone by the reward", lastSaved().inventory.contains("theme_a"))
        assertTrue(lastSaved().purchaseHistory.any { it.itemId == "theme_a" })
    }
}
