package androidx.compose.ui.graphics

import android.graphics.Bitmap

/** Bridges the desktop android.graphics.Bitmap to Compose ImageBitmap (same names as on Android). */
fun Bitmap.asImageBitmap(): ImageBitmap = image.toComposeImageBitmap()
fun ImageBitmap.asAndroidBitmap(): Bitmap = Bitmap.wrap(toAwtImage())
