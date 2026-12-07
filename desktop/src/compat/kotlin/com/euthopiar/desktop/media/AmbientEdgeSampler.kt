package com.euthopiar.desktop.media

import androidx.compose.ui.graphics.Color
import com.euthopiar.ui.player.AmbientGlowColors
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow

/**
 * Zero-allocation real-time 8-zone perimeter color sampler for Lumi's Ambient Cinema Glow
 * (Philips Ambilight effect).
 *
 * Samples directly from libVLC's BGRA_8888 pixel byte buffer with:
 * - Automatic letterbox / pillarbox inset detection so 2.39:1 cinemascope and 4:3 videos still
 *   glow vibrantly along all four edges instead of sampling black bars.
 * - Cinema vibrance & dark-scene boost so moody scenes radiate atmospheric color without
 *   brightening pure fade-to-black cuts.
 * - Exponential temporal smoothing (~280ms bloom) so scene cuts breathe organically with zero
 *   strobing or flicker.
 */
internal class AmbientEdgeSampler {
    // 8 zones x 3 RGB floats (0f..1f), pre-allocated for zero GC churn on the render thread.
    private val smoothed = FloatArray(24)
    private var initialized = false
    private var lastSampleNs = 0L

    fun reset() {
        smoothed.fill(0f)
        initialized = false
        lastSampleNs = 0L
    }

    /**
     * Samples the BGRA_8888 [bytes] buffer if enough time has elapsed (~15 Hz), returning the
     * newly smoothed [AmbientGlowColors] or `null` if this frame was throttled.
     */
    fun sampleIfDue(
        bytes: ByteArray,
        width: Int,
        height: Int,
        pitch: Int,
        nowNs: Long
    ): AmbientGlowColors? {
        if (width < 16 || height < 16 || pitch < width * 4) return null
        if (bytes.size < (height - 1) * pitch + width * 4) return null
        if (initialized && (nowNs - lastSampleNs) < SAMPLE_INTERVAL_NS) return null
        lastSampleNs = nowNs

        // 1. Detect active picture bounds to skip baked-in cinemascope letterbox / pillarbox bars.
        var activeTop = 0
        val maxTopScan = (height * 0.22f).toInt()
        val topStep = max(2, height / 50)
        var y = 0
        while (y < maxTopScan) {
            if (isRowLit(bytes, width, y, pitch)) {
                activeTop = y
                break
            }
            y += topStep
        }

        var activeBottom = height - 1
        val minBottomScan = height - 1 - maxTopScan
        y = height - 1
        while (y > minBottomScan) {
            if (isRowLit(bytes, width, y, pitch)) {
                activeBottom = y
                break
            }
            y -= topStep
        }

        if (activeBottom - activeTop < height / 3) {
            activeTop = 0
            activeBottom = height - 1
        }

        var activeLeft = 0
        val maxLeftScan = (width * 0.16f).toInt()
        val leftStep = max(2, width / 50)
        var x = 0
        while (x < maxLeftScan) {
            if (isColLit(bytes, activeTop, activeBottom, x, pitch)) {
                activeLeft = x
                break
            }
            x += leftStep
        }

        var activeRight = width - 1
        val minRightScan = width - 1 - maxLeftScan
        x = width - 1
        while (x > minRightScan) {
            if (isColLit(bytes, activeTop, activeBottom, x, pitch)) {
                activeRight = x
                break
            }
            x -= leftStep
        }

        if (activeRight - activeLeft < width / 3) {
            activeLeft = 0
            activeRight = width - 1
        }

        val aw = (activeRight - activeLeft).coerceAtLeast(1)
        val ah = (activeBottom - activeTop).coerceAtLeast(1)
        val bandH = (ah * 0.13f).toInt().coerceAtLeast(4)
        val bandW = (aw * 0.13f).toInt().coerceAtLeast(4)

        val x1 = activeLeft + aw / 3
        val x2 = activeLeft + (aw * 2) / 3
        val y1 = activeTop + ah / 4
        val y2 = activeTop + (ah * 3) / 4

        val blend = if (initialized) SMOOTH_ALPHA else 1.0f
        initialized = true

        // 8 perimeter zones: TL, TC, TR, RC, BR, BC, BL, LC
        val cTL = sampleZone(bytes, pitch, activeLeft, x1, activeTop, activeTop + bandH, 0, blend)
        val cTC = sampleZone(bytes, pitch, x1, x2, activeTop, activeTop + bandH, 1, blend)
        val cTR = sampleZone(bytes, pitch, x2, activeRight, activeTop, activeTop + bandH, 2, blend)
        val cRC = sampleZone(bytes, pitch, activeRight - bandW, activeRight, y1, y2, 3, blend)
        val cBR = sampleZone(bytes, pitch, x2, activeRight, activeBottom - bandH, activeBottom, 4, blend)
        val cBC = sampleZone(bytes, pitch, x1, x2, activeBottom - bandH, activeBottom, 5, blend)
        val cBL = sampleZone(bytes, pitch, activeLeft, x1, activeBottom - bandH, activeBottom, 6, blend)
        val cLC = sampleZone(bytes, pitch, activeLeft, activeLeft + bandW, y1, y2, 7, blend)

        return AmbientGlowColors(
            topLeft = cTL,
            topCenter = cTC,
            topRight = cTR,
            rightCenter = cRC,
            bottomRight = cBR,
            bottomCenter = cBC,
            bottomLeft = cBL,
            leftCenter = cLC
        )
    }

    private fun isRowLit(bytes: ByteArray, width: Int, y: Int, pitch: Int): Boolean {
        val rowOff = y * pitch
        var lit = 0
        for (i in 1..5) {
            val px = (width * i) / 6
            val o = rowOff + px * 4
            val sum = (bytes[o].toInt() and 0xFF) +
                (bytes[o + 1].toInt() and 0xFF) +
                (bytes[o + 2].toInt() and 0xFF)
            if (sum > LETTERBOX_LUMA_THRESHOLD) lit++
        }
        return lit >= 2
    }

    private fun isColLit(bytes: ByteArray, top: Int, bottom: Int, x: Int, pitch: Int): Boolean {
        val h = (bottom - top).coerceAtLeast(1)
        var lit = 0
        for (i in 1..5) {
            val py = top + (h * i) / 6
            val o = py * pitch + x * 4
            val sum = (bytes[o].toInt() and 0xFF) +
                (bytes[o + 1].toInt() and 0xFF) +
                (bytes[o + 2].toInt() and 0xFF)
            if (sum > LETTERBOX_LUMA_THRESHOLD) lit++
        }
        return lit >= 2
    }

    private fun sampleZone(
        bytes: ByteArray,
        pitch: Int,
        xStart: Int,
        xEnd: Int,
        yStart: Int,
        yEnd: Int,
        zoneIndex: Int,
        blend: Float
    ): Color {
        val cols = 6
        val rows = 4
        val spanX = (xEnd - xStart).coerceAtLeast(1)
        val spanY = (yEnd - yStart).coerceAtLeast(1)

        var rSum = 0f
        var gSum = 0f
        var bSum = 0f
        var count = 0

        for (ry in 0 until rows) {
            val py = yStart + ((ry * 2 + 1) * spanY) / (rows * 2)
            val rowOff = py * pitch
            for (rx in 0 until cols) {
                val px = xStart + ((rx * 2 + 1) * spanX) / (cols * 2)
                val o = rowOff + px * 4
                // BGRA_8888 layout
                val b = (bytes[o].toInt() and 0xFF)
                val g = (bytes[o + 1].toInt() and 0xFF)
                val r = (bytes[o + 2].toInt() and 0xFF)
                rSum += r
                gSum += g
                bSum += b
                count++
            }
        }

        val inv = 1f / (count.coerceAtLeast(1) * 255f)
        val rawR = (rSum * inv).coerceIn(0f, 1f)
        val rawG = (gSum * inv).coerceIn(0f, 1f)
        val rawB = (bSum * inv).coerceIn(0f, 1f)

        // Boost cinema vibrance & lift mid-dark hues gently while keeping true blackouts dark.
        val maxC = max(rawR, max(rawG, rawB))
        val minC = min(rawR, min(rawG, rawB))
        val targetR: Float
        val targetG: Float
        val targetB: Float

        if (maxC < 0.032f) {
            targetR = 0f
            targetG = 0f
            targetB = 0f
        } else {
            val delta = maxC - minC
            val sat = if (maxC > 0f) delta / maxC else 0f
            val boostedSat = (sat * 1.40f).coerceIn(0f, 0.96f)
            val boostedVal = maxC.toDouble().pow(0.76).toFloat().coerceIn(0f, 1f)

            if (delta < 1e-4f) {
                targetR = boostedVal * 0.85f
                targetG = boostedVal * 0.85f
                targetB = boostedVal * 0.85f
            } else {
                val h = when (maxC) {
                    rawR -> ((rawG - rawB) / delta) % 6f
                    rawG -> (rawB - rawR) / delta + 2f
                    else -> (rawR - rawG) / delta + 4f
                }
                val hue = ((h * 60f) + 360f) % 360f
                val c = boostedVal * boostedSat
                val xVal = c * (1f - kotlin.math.abs((hue / 60f) % 2f - 1f))
                val m = boostedVal - c
                when {
                    hue < 60f -> { targetR = c + m; targetG = xVal + m; targetB = m }
                    hue < 120f -> { targetR = xVal + m; targetG = c + m; targetB = m }
                    hue < 180f -> { targetR = m; targetG = c + m; targetB = xVal + m }
                    hue < 240f -> { targetR = m; targetG = xVal + m; targetB = c + m }
                    hue < 300f -> { targetR = xVal + m; targetG = m; targetB = c + m }
                    else -> { targetR = c + m; targetG = m; targetB = xVal + m }
                }
            }
        }

        val base = zoneIndex * 3
        val sR = smoothed[base] + (targetR - smoothed[base]) * blend
        val sG = smoothed[base + 1] + (targetG - smoothed[base + 1]) * blend
        val sB = smoothed[base + 2] + (targetB - smoothed[base + 2]) * blend
        smoothed[base] = sR
        smoothed[base + 1] = sG
        smoothed[base + 2] = sB

        return Color(
            red = sR.coerceIn(0f, 1f),
            green = sG.coerceIn(0f, 1f),
            blue = sB.coerceIn(0f, 1f),
            alpha = 1f
        )
    }

    private companion object {
        private const val SAMPLE_INTERVAL_NS = 65_000_000L // ~15 Hz ambient sampling
        private const val SMOOTH_ALPHA = 0.20f // ~280ms organic Philips Ambilight bloom
        private const val LETTERBOX_LUMA_THRESHOLD = 36
    }
}
