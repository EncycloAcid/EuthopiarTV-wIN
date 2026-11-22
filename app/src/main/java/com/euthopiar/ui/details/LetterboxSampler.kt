package com.euthopiar.ui.details

import android.graphics.Bitmap
import android.os.Handler
import android.os.HandlerThread
import android.view.PixelCopy
import android.view.Surface
import android.view.TextureView
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlin.coroutines.resume

class LetterboxSampler {

    private val bitmap = Bitmap.createBitmap(
        LetterboxDetector.SAMPLE_WIDTH,
        LetterboxDetector.SAMPLE_HEIGHT,
        Bitmap.Config.ARGB_8888
    )
    private val pixels = IntArray(LetterboxDetector.SAMPLE_WIDTH * LetterboxDetector.SAMPLE_HEIGHT)
    private val copyThread = HandlerThread("LetterboxPixelCopy").apply { start() }
    private val copyHandler = Handler(copyThread.looper)

    @Volatile
    private var released = false

    suspend fun sample(textureView: TextureView): Float? {
        if (released) return null
        val surfaceTexture = withContext(Dispatchers.Main.immediate) {
            if (released || bitmap.isRecycled || !textureView.isAvailable) null else textureView.surfaceTexture
        } ?: return null

        val copied = suspendCancellableCoroutine { cont ->
            if (released || bitmap.isRecycled) {
                if (cont.isActive) cont.resume(false)
                return@suspendCancellableCoroutine
            }
            val surface = try {
                Surface(surfaceTexture)
            } catch (_: Throwable) {
                if (cont.isActive) cont.resume(false)
                return@suspendCancellableCoroutine
            }
            try {
                PixelCopy.request(
                    surface,
                    bitmap,
                    { result ->
                        runCatching { surface.release() }
                        if (cont.isActive) {
                            cont.resume(result == PixelCopy.SUCCESS)
                        }
                    },
                    copyHandler
                )
            } catch (_: Throwable) {
                runCatching { surface.release() }
                if (cont.isActive) cont.resume(false)
            }
        }
        if (!copied || released || bitmap.isRecycled) return null

        return withContext(Dispatchers.Default) {
            if (released || bitmap.isRecycled) return@withContext null
            bitmap.getPixels(pixels, 0, bitmap.width, 0, 0, bitmap.width, bitmap.height)
            LetterboxDetector.detectBar(pixels, bitmap.width, bitmap.height)
        }
    }

    fun release() {
        released = true
        runCatching { copyThread.quitSafely() }
        if (!bitmap.isRecycled) {
            bitmap.recycle()
        }
    }
}
