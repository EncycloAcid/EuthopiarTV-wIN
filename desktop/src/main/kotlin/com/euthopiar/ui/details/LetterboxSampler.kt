package com.euthopiar.ui.details

import android.view.TextureView
import androidx.compose.ui.graphics.toAwtImage
import com.euthopiar.desktop.media.VlcExoPlayer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.awt.RenderingHints
import java.awt.image.BufferedImage
import java.util.concurrent.atomic.AtomicBoolean

/** Desktop: samples the latest libVLC frame of the player bound to the TextureView. */
class LetterboxSampler {
    private val released = AtomicBoolean(false)
    private val pixels = IntArray(LetterboxDetector.SAMPLE_WIDTH * LetterboxDetector.SAMPLE_HEIGHT)

    suspend fun sample(textureView: TextureView): Float? {
        if (released.get()) return null
        val player = textureView.attachedPlayer as? VlcExoPlayer ?: return null
        val frame = player.frame.value ?: return null
        return withContext(Dispatchers.Default) {
            val w = LetterboxDetector.SAMPLE_WIDTH
            val h = LetterboxDetector.SAMPLE_HEIGHT
            val scaled = BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB)
            val g = scaled.createGraphics()
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR)
            g.drawImage(frame.toAwtImage(), 0, 0, w, h, null)
            g.dispose()
            synchronized(pixels) {
                scaled.getRGB(0, 0, w, h, pixels, 0, w)
                LetterboxDetector.detectBar(pixels, w, h)
            }
        }
    }

    fun release() { released.set(true) }
}
