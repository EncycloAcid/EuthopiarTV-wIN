package com.euthopiar.ui.util

import android.graphics.Bitmap
import coil3.size.Size
import coil3.transform.Transformation

/**
 * Custom Coil 3 transformation that crops out all fully transparent border margins
 * from a PNG bitmap, allowing studio Clear Logos to align flush with padding boundaries
 * and scale properly to their visual content.
 */
class TrimTransparentTransformation : Transformation() {
    companion object {
        val Default = TrimTransparentTransformation()
    }

    override val cacheKey: String = "TrimTransparentTransformation"

    override suspend fun transform(input: Bitmap, size: Size): Bitmap {
        if (input.isRecycled) return input

        val width = input.width
        val height = input.height

        if (width <= 0 || height <= 0) return input

        val softwareBitmap = if (input.config != Bitmap.Config.ARGB_8888) {
            try {
                input.copy(Bitmap.Config.ARGB_8888, false)
            } catch (_: Exception) {
                null
            } ?: return input
        } else {
            input
        }

        val row = IntArray(width)
        var minY = -1
        var maxY = -1
        var minX = width
        var maxX = -1

        // 1. Scan top-down to find the first non-transparent row and its exact horizontal bounds.
        for (y in 0 until height) {
            softwareBitmap.getPixels(row, 0, width, 0, y, width, 1)
            for (x in 0 until width) {
                if (((row[x] ushr 24) and 0xFF) > 15) {
                    if (minY == -1) minY = y
                    if (x < minX) minX = x
                    if (x > maxX) maxX = x
                }
            }
            if (minY != -1) break
        }

        if (minY == -1) {
            if (softwareBitmap !== input) softwareBitmap.recycle()
            return input
        }

        // 2. Scan bottom-up to find the last non-transparent row and update horizontal bounds.
        maxY = minY
        for (y in (height - 1) downTo (minY + 1)) {
            softwareBitmap.getPixels(row, 0, width, 0, y, width, 1)
            var foundInRow = false
            for (x in 0 until width) {
                if (((row[x] ushr 24) and 0xFF) > 15) {
                    foundInRow = true
                    if (x < minX) minX = x
                    if (x > maxX) maxX = x
                }
            }
            if (foundInRow) {
                maxY = y
                break
            }
        }

        // 3. Scan only outer margins on interior rows to tighten minX / maxX.
        for (y in (minY + 1) until maxY) {
            if (minX == 0 && maxX == width - 1) break
            softwareBitmap.getPixels(row, 0, width, 0, y, width, 1)
            for (x in 0 until minX) {
                if (((row[x] ushr 24) and 0xFF) > 15) {
                    minX = x
                    break
                }
            }
            for (x in (width - 1) downTo (maxX + 1)) {
                if (((row[x] ushr 24) and 0xFF) > 15) {
                    maxX = x
                    break
                }
            }
        }

        val trimmedW = maxX - minX + 1
        val trimmedH = maxY - minY + 1

        if (trimmedW == width && trimmedH == height) {
            if (softwareBitmap !== input) softwareBitmap.recycle()
            return input
        }

        val trimmed = Bitmap.createBitmap(softwareBitmap, minX, minY, trimmedW, trimmedH)
        if (softwareBitmap !== input) softwareBitmap.recycle()
        return trimmed
    }
}
