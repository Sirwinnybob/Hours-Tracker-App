package com.example.timecard.ui.shop

import com.example.timecard.data.repository.CatalogStamp

/** Skip unchanged shortcut reads. Recheck periodically even with coarse or preserved mtimes.
 * Action-time price and availability checks always bypass this optimization. */
internal class CatalogRefresh {
    private var last: CatalogStamp? = null
    private var skipped = 0

    fun needsRead(stamp: CatalogStamp?): Boolean {
        if (stamp == null || last != stamp || skipped >= 11) return true
        skipped++
        return false
    }

    fun loaded(stamp: CatalogStamp?) {
        last = stamp
        skipped = 0
    }
}
