package com.euthopiar.ui.details

import android.graphics.Bitmap
import android.view.TextureView
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class LetterboxSampler {

    private val bitmap = Bitmap.createBitmap(
        LetterboxDetector.SAMPLE_WIDTH,
        LetterboxDetector.SAMPLE_HEIGHT,
        Bitmap.Config.ARGB_8888
    )
    private val pixels = IntArray(LetterboxDetector.SAMPLE_WIDTH * LetterboxDetector.SAMPLE_HEIGHT)

    suspend fun sample(textureView: TextureView): Float? {
        val captured = withContext(Dispatchers.Main.immediate) {
            if (bitmap.isRecycled || !textureView.isAvailable) return@withContext false
            textureView.getBitmap(bitmap)
            if (bitmap.isRecycled) return@withContext false
            bitmap.getPixels(pixels, 0, bitmap.width, 0, 0, bitmap.width, bitmap.height)
            true
        }
        if (!captured) return null
        return withContext(Dispatchers.Default) {
            LetterboxDetector.detectBar(pixels, bitmap.width, bitmap.height)
        }
    }

    fun release() {
        if (!bitmap.isRecycled) {
            bitmap.recycle()
        }
    }
}
