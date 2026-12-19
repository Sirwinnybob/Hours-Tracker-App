package com.example.timecard.ui.shop

import com.example.timecard.data.repository.CatalogStamp
import org.junit.Assert.*
import org.junit.Test

class CatalogRefreshTest {
    @Test fun unchangedChecksAreCheapButUnknownChangedAndStaleMetadataAreRechecked() {
        val refresh = CatalogRefresh()
        val stamp = CatalogStamp(100, 300)
        assertTrue(refresh.needsRead(stamp))
        refresh.loaded(stamp)
        repeat(11) { assertFalse(refresh.needsRead(stamp)) }
        assertTrue(refresh.needsRead(stamp))
        refresh.loaded(stamp)
        assertTrue(refresh.needsRead(stamp.copy(bytes = 301)))
        assertTrue(refresh.needsRead(stamp.copy(modified = 200)))
        assertTrue(refresh.needsRead(null))
        refresh.loaded(null)
        assertTrue(refresh.needsRead(stamp))
    }
}
