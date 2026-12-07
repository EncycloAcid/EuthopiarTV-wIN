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
        val rowStride = width * 4
        val info = ImageInfo.makeN32(width, height, ColorAlphaType.UNPREMUL)
        val bytes = input.readPixels(info, rowStride, 0, 0) ?: return input

        // Find top edge (minY)
        var minY = -1
        topScan@ for (y in 0 until height) {
            var idx = y * rowStride + 3
            val end = idx + rowStride
            while (idx < end) {
                if ((bytes[idx].toInt() and 0xFF) > 15) {
                    minY = y
                    break@topScan
                }
                idx += 4
            }
        }
        if (minY == -1) return input

        // Find bottom edge (maxY)
        var maxY = minY
        bottomScan@ for (y in height - 1 downTo minY) {
            var idx = y * rowStride + 3
            val end = idx + rowStride
            while (idx < end) {
                if ((bytes[idx].toInt() and 0xFF) > 15) {
                    maxY = y
                    break@bottomScan
                }
                idx += 4
            }
        }

        // Find left (minX) and right (maxX) edges only within [minY..maxY], narrowing bounds each row
        var minX = width - 1
        var maxX = 0
        for (y in minY..maxY) {
            val rowBase = y * rowStride
            var x = 0
            while (x < minX) {
                if ((bytes[rowBase + x * 4 + 3].toInt() and 0xFF) > 15) {
                    minX = x
                    break
                }
                x++
            }
            x = width - 1
            while (x > maxX) {
                if ((bytes[rowBase + x * 4 + 3].toInt() and 0xFF) > 15) {
                    maxX = x
                    break
                }
                x--
            }
            if (minX == 0 && maxX == width - 1) break
        }
        if (minX > maxX) return input
        if (minX == 0 && minY == 0 && maxX == width - 1 && maxY == height - 1) return input

        val w = maxX - minX + 1
        val h = maxY - minY + 1
        val out = Bitmap()
        out.allocPixels(ImageInfo.makeN32Premul(w, h))
        org.jetbrains.skia.Image.makeFromBitmap(input).use { srcImage ->
            Canvas(out).use { c ->
                c.drawImageRect(
                    srcImage,
                    Rect.makeXYWH(minX.toFloat(), minY.toFloat(), w.toFloat(), h.toFloat()),
                    Rect.makeWH(w.toFloat(), h.toFloat()),
                )
            }
        }
        out.setImmutable()
        return out
    }
}
