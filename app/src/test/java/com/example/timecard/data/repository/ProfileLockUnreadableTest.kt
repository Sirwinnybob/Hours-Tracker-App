package com.example.timecard.data.repository

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.nio.file.Files

/**
 * Regression: a profile.json.lock that cannot be opened (EACCES on the tablet when all-files
 * access is missing) used to crash the app from ProfileViewModel.loadProfile. A directory at the
 * lock path makes FileInputStream throw FileNotFoundException on every platform, like EACCES.
 */
class ProfileLockUnreadableTest {
    private fun withUnreadableLock(block: (DirectFileRepository, java.io.File) -> Unit) {
        val root = Files.createTempDirectory("profile-lock-unreadable").toFile()
        try {
            val lock = root.resolve("389").resolve("profile.json.lock").apply { mkdirs() }
            block(DirectFileRepository(root), lock)
        } finally { root.deleteRecursively() }
    }

    @Test fun releaseLockDoesNotThrowWhenLockUnreadable() = withUnreadableLock { repo, lock ->
        repo.releaseLock("389", "profile", "this-device")
        assertTrue(lock.exists())
    }

    @Test fun acquireLockDoesNotThrowWhenLockUnreadable() = withUnreadableLock { repo, _ ->
        // Cannot confirm ownership of an unreadable lock, so it must not report success.
        assertFalse(repo.acquireLock("389", "profile", "this-device"))
    }
}
