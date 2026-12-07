package com.euthopiar.desktop

import androidx.compose.ui.graphics.ColorMatrix
import com.euthopiar.ui.player.VideoFilterPreset
import com.euthopiar.ui.player.VideoPictureBridge
import com.euthopiar.ui.player.VideoPictureSettings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class VideoPictureSettingsTest {

    private fun applyMatrix(m: ColorMatrix, r: Float, g: Float, b: Float): Triple<Float, Float, Float> {
        val v = m.values
        val outR = (v[0] * r + v[1] * g + v[2] * b + v[3] * 255f + v[4]).coerceIn(0f, 255f)
        val outG = (v[5] * r + v[6] * g + v[7] * b + v[8] * 255f + v[9]).coerceIn(0f, 255f)
        val outB = (v[10] * r + v[11] * g + v[12] * b + v[13] * 255f + v[14]).coerceIn(0f, 255f)
        return Triple(outR, outG, outB)
    }

    @Test
    fun defaultSettingsProduceNoColorFilterAndIdentityMatrix() {
        val def = VideoPictureSettings.DEFAULT
        assertTrue(def.isDefault)
        assertNull(def.toColorFilterOrNull())
        assertNull(def.summaryBadge())

        val (r, g, b) = applyMatrix(def.buildColorMatrix(), 120f, 180f, 60f)
        assertEquals(120f, r, 0.5f)
        assertEquals(180f, g, 0.5f)
        assertEquals(60f, b, 0.5f)
    }

    @Test
    fun brightnessDimmingPreservesTrueBlackAndScalesMidtones() {
        val dim = VideoPictureSettings(brightness = 0.50f)
        assertFalse(dim.isDefault)
        assertNotNull(dim.toColorFilterOrNull())
        assertEquals("50%", dim.summaryBadge())

        val (br, bg, bb) = applyMatrix(dim.buildColorMatrix(), 0f, 0f, 0f)
        assertEquals(0f, br, 0.01f)
        assertEquals(0f, bg, 0.01f)
        assertEquals(0f, bb, 0.01f)

        val (mr, mg, mb) = applyMatrix(dim.buildColorMatrix(), 200f, 100f, 50f)
        assertEquals(100f, mr, 1f)
        assertEquals(50f, mg, 1f)
        assertEquals(25f, mb, 1f)
    }

    @Test
    fun brightnessBoostLiftsDarkAndMidScenes() {
        val bright = VideoPictureSettings(brightness = 1.40f)
        val (r, g, b) = applyMatrix(bright.buildColorMatrix(), 60f, 60f, 60f)
        assertTrue("Expected boosted brightness > 60, got $r", r > 80f)
        assertEquals(r, g, 0.5f)
        assertEquals(g, b, 0.5f)
    }

    @Test
    fun noirPresetDesaturatesToMonochrome() {
        val noir = VideoPictureSettings(preset = VideoFilterPreset.NOIR)
        assertEquals("Noir", noir.summaryBadge())
        val (r, g, b) = applyMatrix(noir.buildColorMatrix(), 220f, 80f, 40f)
        assertEquals(r, g, 0.5f)
        assertEquals(g, b, 0.5f)
    }

    @Test
    fun warmAndCoolColorTempShiftRedAndBlueInversely() {
        val warm = VideoPictureSettings(warmth = 0.40f)
        val (wr, _, wb) = applyMatrix(warm.buildColorMatrix(), 140f, 140f, 140f)
        assertTrue("Warm should boost red above blue ($wr vs $wb)", wr > wb + 15f)

        val cool = VideoPictureSettings(warmth = -0.40f)
        val (cr, _, cb) = applyMatrix(cool.buildColorMatrix(), 140f, 140f, 140f)
        assertTrue("Cool should boost blue above red ($cb vs $cr)", cb > cr + 15f)
    }

    @Test
    fun contrastExpandsValuesAwayFromMidGrey() {
        val highContrast = VideoPictureSettings(contrast = 1.40f)
        val (darkOut, _, _) = applyMatrix(highContrast.buildColorMatrix(), 64f, 64f, 64f)
        val (lightOut, _, _) = applyMatrix(highContrast.buildColorMatrix(), 192f, 192f, 192f)
        assertTrue("High contrast should darken values below 128 ($darkOut)", darkOut < 50f)
        assertTrue("High contrast should brighten values above 128 ($lightOut)", lightOut > 205f)
    }

    @Test
    fun clampingAndBridgeStateLifecycleWork() {
        val outOfRange = VideoPictureSettings(
            brightness = 5.0f,
            contrast = -2.0f,
            saturation = 10.0f,
            warmth = -3.0f
        ).clamped()
        assertEquals(VideoPictureSettings.MAX_BRIGHTNESS, outOfRange.brightness, 0.001f)
        assertEquals(VideoPictureSettings.MIN_CONTRAST, outOfRange.contrast, 0.001f)
        assertEquals(VideoPictureSettings.MAX_SATURATION, outOfRange.saturation, 0.001f)
        assertEquals(VideoPictureSettings.MIN_WARMTH, outOfRange.warmth, 0.001f)

        VideoPictureBridge.set(VideoPictureSettings(preset = VideoFilterPreset.CINEMA))
        assertNotNull(VideoPictureBridge.activeColorFilter.value)
        VideoPictureBridge.clear()
        assertNull(VideoPictureBridge.activeColorFilter.value)
    }
}
