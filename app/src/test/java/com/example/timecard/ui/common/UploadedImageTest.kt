package com.example.timecard.ui.common

import org.junit.Assert.assertEquals
import org.junit.Test

class UploadedImageTest {
    @Test fun decodingKeepsEnoughPixelsForBothAxes() {
        assertEquals(1, imageSampleSize(100, 100, 200))
        assertEquals(4, imageSampleSize(3000, 1200, 300))
        assertEquals(2, imageSampleSize(1199, 3000, 300))
        assertEquals(1, imageSampleSize(-1, -1, 0))
    }
}
