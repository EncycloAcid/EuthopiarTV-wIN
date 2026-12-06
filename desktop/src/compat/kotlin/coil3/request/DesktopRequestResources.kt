package coil3.request

import coil3.asImage
import com.euthopiar.desktop.compat.GeneratedResourceTable

private fun resImage(resId: Int): coil3.Image? = runCatching {
    val path = GeneratedResourceTable.entries[resId]?.takeIf { !it.startsWith("string:") && !it.endsWith(".xml") } ?: return null
    val bytes = Thread.currentThread().contextClassLoader.getResourceAsStream(path)?.use { it.readBytes() } ?: return null
    org.jetbrains.skia.Bitmap.makeFromImage(org.jetbrains.skia.Image.makeFromEncoded(bytes)).asImage()
}.getOrNull()

fun ImageRequest.Builder.error(resId: Int): ImageRequest.Builder = error(resImage(resId))
fun ImageRequest.Builder.fallback(resId: Int): ImageRequest.Builder = fallback(resImage(resId))
fun ImageRequest.Builder.placeholder(resId: Int): ImageRequest.Builder = placeholder(resImage(resId))
