package com.euthopiar.desktop.compat

import androidx.compose.ui.graphics.asComposeImageBitmap
import androidx.compose.ui.graphics.toAwtImage

/** Coil's JVM images are Skia bitmaps; shared code expects android.graphics.Bitmap. */
fun coil3.Image.toBitmap(): android.graphics.Bitmap {
    val skia = (this as? coil3.BitmapImage)?.bitmap ?: org.jetbrains.skia.Bitmap().also { b ->
        b.allocN32Pixels(width.coerceAtLeast(1), height.coerceAtLeast(1))
        val canvas = org.jetbrains.skia.Canvas(b)
        draw(canvas)
    }
    return android.graphics.Bitmap(skia.asComposeImageBitmap().toAwtImage())
}
