package com.euthopiar.ui.util

import coil3.size.Size
import coil3.transform.Transformation
import org.jetbrains.skia.Bitmap
import org.jetbrains.skia.Canvas
import org.jetbrains.skia.ColorAlphaType
import org.jetbrains.skia.ImageInfo
import org.jetbrains.skia.Rect

/**
 * Desktop build of the clear-logo trim: crops fully transparent margins so logos align flush,
 * operating on Coil's Skia bitmaps.
 */
class TrimTransparentTransformation : Transformation() {
    companion object {
        val Default = TrimTransparentTransformation()
    }

    override val cacheKey: String = "TrimTransparentTransformation"

    override suspend fun transform(input: Bitmap, size: Size): Bitmap {
        val width = input.width
        val height = input.height
        if (width <= 0 || height <= 0) return input
        val info = ImageInfo.makeN32(width, height, ColorAlphaType.UNPREMUL)
        val bytes = input.readPixels(info, width * 4, 0, 0) ?: return input
        fun alpha(x: Int, y: Int) = bytes[(y * width + x) * 4 + 3].toInt() and 0xFF

        var minX = width; var maxX = -1; var minY = -1; var maxY = -1
        for (y in 0 until height) {
            var any = false
            for (x in 0 until width) if (alpha(x, y) > 15) {
                any = true
                if (x < minX) minX = x
                if (x > maxX) maxX = x
            }
            if (any) { if (minY == -1) minY = y; maxY = y }
        }
        if (minY == -1) return input
        if (minX == 0 && minY == 0 && maxX == width - 1 && maxY == height - 1) return input

        val w = maxX - minX + 1
        val h = maxY - minY + 1
        val out = Bitmap()
        out.allocPixels(ImageInfo.makeN32Premul(w, h))
        Canvas(out).use { c ->
            c.drawImageRect(
                org.jetbrains.skia.Image.makeFromBitmap(input),
                Rect.makeXYWH(minX.toFloat(), minY.toFloat(), w.toFloat(), h.toFloat()),
                Rect.makeWH(w.toFloat(), h.toFloat()),
            )
        }
        out.setImmutable()
        return out
    }
}
