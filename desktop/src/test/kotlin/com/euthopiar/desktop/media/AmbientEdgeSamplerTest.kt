package com.euthopiar.desktop.media

import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AmbientEdgeSamplerTest {

    private fun makeBgraFrame(
        width: Int,
        height: Int,
        pixelColor: (x: Int, y: Int) -> Triple<Int, Int, Int>
    ): ByteArray {
        val bytes = ByteArray(width * height * 4)
        for (y in 0 until height) {
            val rowOff = y * width * 4
            for (x in 0 until width) {
                val (r, g, b) = pixelColor(x, y)
                val o = rowOff + x * 4
                bytes[o] = b.toByte()
                bytes[o + 1] = g.toByte()
                bytes[o + 2] = r.toByte()
                bytes[o + 3] = 0xFF.toByte()
            }
        }
        return bytes
    }

    @Test
    fun samplesDistinctPerimeterZonesAndSkipsLetterboxBars() {
        val w = 160
        val h = 100
        // Top 14% and bottom 14% are pure black letterbox bars; active picture has
        // bright red along the top edge and bright blue along the bottom edge.
        val bytes = makeBgraFrame(w, h) { _, y ->
            when {
                y < 14 || y >= 86 -> Triple(0, 0, 0)
                y < 50 -> Triple(220, 40, 30)
                else -> Triple(20, 110, 235)
            }
        }

        val sampler = AmbientEdgeSampler()
        val colors = sampler.sampleIfDue(bytes, w, h, w * 4, nowNs = 1_000_000_000L)
        assertNotNull(colors)
        // Top center should be strongly red (skipping the black letterbox bar)
        assertTrue("Expected red topCenter, got ${colors!!.topCenter}", colors.topCenter.red > 0.7f && colors.topCenter.blue < 0.3f)
        // Bottom center should be strongly blue (skipping the bottom black letterbox bar)
        assertTrue("Expected blue bottomCenter, got ${colors.bottomCenter}", colors.bottomCenter.blue > 0.7f && colors.bottomCenter.red < 0.3f)

        // Sampling again within 65ms should be throttled (returns null).
        val throttled = sampler.sampleIfDue(bytes, w, h, w * 4, nowNs = 1_020_000_000L)
        assertNull(throttled)
    }

    @Test
    fun smoothsColorTransitionsGradually() {
        val w = 120
        val h = 80
        val redFrame = makeBgraFrame(w, h) { _, _ -> Triple(240, 20, 20) }
        val cyanFrame = makeBgraFrame(w, h) { _, _ -> Triple(20, 220, 240) }

        val sampler = AmbientEdgeSampler()
        val first = sampler.sampleIfDue(redFrame, w, h, w * 4, nowNs = 1_000_000_000L)!!
        val next = sampler.sampleIfDue(cyanFrame, w, h, w * 4, nowNs = 1_100_000_000L)!!

        // Exponential smoothing blends gradually (~20%) rather than snapping instantly.
        assertTrue("Red should decay smoothly", next.topCenter.red < first.topCenter.red && next.topCenter.red > 0.5f)
        assertTrue("Blue should rise smoothly", next.topCenter.blue > first.topCenter.blue && next.topCenter.blue < 0.5f)
    }
}
