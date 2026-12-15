package com.example.timecard.ui.profile

import android.graphics.BitmapFactory
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap

/** Decodes an uploaded picture (badge art, a coworker's photo) once per byte array; null when there is none or it won't decode. */
@Composable
internal fun rememberTermImage(bytes: ByteArray?): ImageBitmap? =
    remember(bytes) { bytes?.let { runCatching { BitmapFactory.decodeByteArray(it, 0, it.size)?.asImageBitmap() }.getOrNull() } }
