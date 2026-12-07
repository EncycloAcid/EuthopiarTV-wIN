package coil3.request

import coil3.asImage
import com.euthopiar.desktop.compat.GeneratedResourceTable

private val resImageCache = java.util.concurrent.ConcurrentHashMap<Int, coil3.Image>()

private fun resImage(resId: Int): coil3.Image? = resImageCache[resId] ?: runCatching {
    val path = GeneratedResourceTable.entries[resId]?.takeIf { !it.startsWith("string:") && !it.endsWith(".xml") } ?: return null
    val bytes = Thread.currentThread().contextClassLoader.getResourceAsStream(path)?.use { it.readBytes() } ?: return null
    val bmp = org.jetbrains.skia.Image.makeFromEncoded(bytes).use { org.jetbrains.skia.Bitmap.makeFromImage(it) }
    bmp.asImage().also { resImageCache[resId] = it }
}.getOrNull()

fun ImageRequest.Builder.error(resId: Int): ImageRequest.Builder = error(resImage(resId))
fun ImageRequest.Builder.fallback(resId: Int): ImageRequest.Builder = fallback(resImage(resId))
fun ImageRequest.Builder.placeholder(resId: Int): ImageRequest.Builder = placeholder(resImage(resId))
