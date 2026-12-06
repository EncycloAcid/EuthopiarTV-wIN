package coil3.request

import coil3.ImageLoader

/*
 * Android-only Coil options used by the shared code. On desktop Skia decodes into GPU-friendly
 * ARGB bitmaps already, so these are accepted and ignored.
 */
fun ImageRequest.Builder.bitmapConfig(config: android.graphics.Bitmap.Config): ImageRequest.Builder = this
fun ImageLoader.Builder.bitmapConfig(config: android.graphics.Bitmap.Config): ImageLoader.Builder = this
fun ImageRequest.Builder.allowHardware(enable: Boolean): ImageRequest.Builder = this
fun ImageLoader.Builder.allowHardware(enable: Boolean): ImageLoader.Builder = this
fun ImageRequest.Builder.allowRgb565(enable: Boolean): ImageRequest.Builder = this
