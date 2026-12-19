package com.example.timecard.ui.common

import android.graphics.BitmapFactory
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.runtime.produceState
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Power-of-two subsampling preserves enough pixels for a cropped square avatar. */
internal fun imageSampleSize(width: Int, height: Int, target: Int): Int {
    if (target <= 0) return 1
    var sample = 1
    while (minOf(width, height) / sample / 2 >= target) sample *= 2
    return sample
}

@Composable
internal fun rememberUploadedImage(bytes: ByteArray?, sizeDp: Int = 160): ImageBitmap? {
    if (bytes == null || bytes.isEmpty()) return null
    val target = with(LocalDensity.current) { sizeDp.dp.roundToPx() }
    // A changed owner or upload must never show the previous person's photo while decoding.
    return key(bytes, target) {
        produceState<ImageBitmap?>(null, bytes, target) {
            value = withContext(Dispatchers.Default) {
                val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeByteArray(bytes, 0, bytes.size, options)
                if (options.outWidth <= 0 || options.outHeight <= 0) return@withContext null
                options.inJustDecodeBounds = false
                options.inSampleSize = imageSampleSize(options.outWidth, options.outHeight, target)
                BitmapFactory.decodeByteArray(bytes, 0, bytes.size, options)?.asImageBitmap()
            }
        }.value
    }
}
