package com.example.timecard.ui.profile

import com.example.timecard.ui.common.rememberUploadedImage
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.ImageBitmap

/** Decodes an uploaded picture (badge art, a coworker's photo) once per byte array; null when there is none or it won't decode. */
@Composable
internal fun rememberTermImage(bytes: ByteArray?): ImageBitmap? =
    rememberUploadedImage(bytes)
