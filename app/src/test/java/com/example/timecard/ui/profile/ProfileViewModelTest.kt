package com.example.timecard.ui.profile

import android.app.Application
import androidx.lifecycle.viewModelScope
import com.example.timecard.data.repository.FileRepository
import java.lang.reflect.Proxy
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancel
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.job
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test

/**
 * Regression coverage for ProfileViewModel.initialize()'s identity guard.
 *
 * The guard `if (employeeName == id && repo == repository) return` exists so that
 * re-calling initialize() with the SAME employee/repo doesn't re-launch the
 * coroutine that reloads the profile and badge config from disk. But the guard
 * used to also silently drop a NEW displayName when id/repo were unchanged
 * (e.g. same login session, employee list refreshed with an admin-edited name).
 * employeeDisplayName feeds gamification records and activity-event badges, so a
 * stale name could get baked into saved records for the rest of the session.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class ProfileViewModelTest {
    private val viewModels = mutableListOf<ProfileViewModel>()

    private fun createViewModel() = ProfileViewModel(Application()).also { viewModels += it }

    @Before
    fun setUp() {
        // viewModelScope dispatches on Dispatchers.Main by default; on a plain JVM
        // unit test (no Robolectric/Android Main looper) that dispatcher is missing
        // and throws synchronously. Swap in a test dispatcher that runs coroutines
        // eagerly so initialize()'s internal viewModelScope.launch{} doesn't crash.
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @After
    fun tearDown() {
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

    @Test
    fun `initialize updates displayName even when identity guard early-returns`() {
        val viewModel = createViewModel()

        // Same id, same repo instance (null == null) on both calls -> the identity
        // guard fires on the second call. Only the displayName differs, simulating
        // the employee list refreshing an admin-edited display name mid-session.
        viewModel.initialize(id = "389", displayName = "Old Name", repo = null)
        viewModel.initialize(id = "389", displayName = "New Name", repo = null)

        assertEquals("New Name", viewModel.employeeDisplayName)
    }

    @Test
    fun `initialize still updates displayName on first call (identity changes)`() {
        val viewModel = createViewModel()

        viewModel.initialize(id = "389", displayName = "First Name", repo = null)

        assertEquals("First Name", viewModel.employeeDisplayName)
        assertEquals("389", viewModel.employeeName)
    }

    private data class LockCall(val operation: String, val args: List<Any?>)

    private class RecordingRepository {
        private val lockCalls = Channel<LockCall>(Channel.UNLIMITED)

        val repository = Proxy.newProxyInstance(
            FileRepository::class.java.classLoader,
            arrayOf(FileRepository::class.java)
        ) { _, method, args ->
            when (method.name) {
                "acquireLock" -> {
                    lockCalls.trySend(LockCall(method.name, args.toList())).getOrThrow()
                    true
                }
                "releaseLock" -> {
                    lockCalls.trySend(LockCall(method.name, args.toList())).getOrThrow()
                    null
                }
                "employeeFileExists" -> false
                else -> if (method.returnType == java.lang.Boolean.TYPE) false else null
            }
        } as FileRepository

        suspend fun expectLockCall(operation: String, deviceId: String) {
            val call = withTimeout(5_000) { lockCalls.receive() }
            assertEquals(LockCall(operation, listOf("389", "profile", deviceId)), call)
        }

        fun assertNoMoreLockCalls() {
            assertNull(lockCalls.tryReceive().getOrNull())
        }
    }

    private suspend fun ProfileViewModel.signInWith(repo: RecordingRepository) {
        initialize(id = "389", displayName = "Name", repo = repo.repository)
        repo.expectLockCall("releaseLock", deviceId)
        repo.expectLockCall("acquireLock", deviceId)
    }

    @Test
    fun `closing while logged in releases the profile lock`() = runBlocking<Unit> {
        val repo = RecordingRepository()
        val viewModel = createViewModel()
        viewModel.signInWith(repo)

        // The lifecycle cancels viewModelScope before calling onCleared().
        viewModel.viewModelScope.cancel()
        val release = requireNotNull(viewModel.releaseLockOnExit())
        withTimeout(5_000) { release.join() }

        repo.expectLockCall("releaseLock", viewModel.deviceId)
        repo.assertNoMoreLockCalls()
    }

    @Test
    fun `closing after logout does not release a lock again`() = runBlocking<Unit> {
        val repo = RecordingRepository()
        val viewModel = createViewModel()
        viewModel.signInWith(repo)
        viewModel.logout()
        repo.expectLockCall("releaseLock", viewModel.deviceId)

        assertNull(viewModel.releaseLockOnExit())
        repo.assertNoMoreLockCalls()
    }

    @Test
    fun `return snowball receipts deduct 5 coins idempotently and do not count toward daily limit`() {
        val initial = com.example.timecard.data.model.PlayerProfile(coins = 14)
        val c1 = com.example.timecard.domain.snowball.SnowballReturnCharge("ret-1", 5, "2026-12-14T18:00:00Z", "Tye")
        val c2 = com.example.timecard.domain.snowball.SnowballReturnCharge("ret-2", 5, "2026-12-14T18:02:00Z", "Kevin")

        val folded = requireNotNull(foldSnowballCharges(initial, listOf(c1, c2)))
        assertEquals(4, folded.coins)
        assertEquals(listOf("ret-1", "ret-2"), folded.appliedSnowballCharges)
        assertEquals(2, folded.purchaseHistory.size)
        // Daily 3-snowball limit only counts regular shop throws (ITEM_ID), not return throws (RETURN_ITEM_ID).
        val shopThrowTimes = folded.purchaseHistory
            .filter { it.itemId == com.example.timecard.domain.snowball.SnowballRules.ITEM_ID }
            .map { it.purchasedAt }
        assertEquals(
            com.example.timecard.domain.snowball.SnowballRules.DAILY_LIMIT,
            com.example.timecard.domain.snowball.SnowballRules.throwsLeftToday(
                shopThrowTimes,
                java.time.Instant.parse("2026-12-14T20:00:00Z").toEpochMilli(),
                java.time.ZoneId.of("America/Los_Angeles")
            )
        )
        // Re-applying the same charge files is a no-op.
        assertNull(foldSnowballCharges(folded, listOf(c1, c2)))
    }
}
