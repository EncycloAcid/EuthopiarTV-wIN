package com.euthopiar.ui.details

import android.graphics.Bitmap
import android.os.Handler
import android.os.HandlerThread
import android.os.Looper
import android.view.PixelCopy
import android.view.Surface
import android.view.TextureView
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicInteger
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

    private val bitmapLock = Any()
    private val released = AtomicBoolean(false)
    private val pendingCopies = AtomicInteger(0)

    suspend fun sample(textureView: TextureView): Float? {
        if (released.get()) return null
        val surfaceTexture = withContext(Dispatchers.Main.immediate) {
            if (released.get() || !textureView.isAvailable) null else textureView.surfaceTexture
        } ?: return null

        val copied = suspendCancellableCoroutine { cont ->
            if (released.get()) {
                if (cont.isActive) cont.resume(false)
                return@suspendCancellableCoroutine
            }
            val surface = try {
                Surface(surfaceTexture)
            } catch (_: Throwable) {
                if (cont.isActive) cont.resume(false)
                return@suspendCancellableCoroutine
            }
            pendingCopies.incrementAndGet()
            if (released.get()) {
                runCatching { surface.release() }
                onCopyFinished()
                if (cont.isActive) cont.resume(false)
                return@suspendCancellableCoroutine
            }
            try {
                PixelCopy.request(
                    surface,
                    bitmap,
                    { result ->
                        runCatching { surface.release() }
                        onCopyFinished()
                        if (cont.isActive) {
                            cont.resume(result == PixelCopy.SUCCESS)
                        }
                    },
                    copyHandler
                )
            } catch (_: Throwable) {
                runCatching { surface.release() }
                onCopyFinished()
                if (cont.isActive) cont.resume(false)
            }
        }
        if (!copied || released.get()) return null

        return withContext(Dispatchers.Default) {
            val width: Int
            val height: Int
            synchronized(bitmapLock) {
                if (released.get() || bitmap.isRecycled) return@withContext null
                width = bitmap.width
                height = bitmap.height
                bitmap.getPixels(pixels, 0, width, 0, 0, width, height)
            }
            LetterboxDetector.detectBar(pixels, width, height)
        }
    }

    fun release() {
        if (!released.compareAndSet(false, true)) return
        if (pendingCopies.get() == 0) {
            val posted = runCatching { copyHandler.post { recycleAndQuitOnHandler() } }.getOrDefault(false)
            if (!posted) {
                recycleAndQuitOnHandler()
            }
        }
    }

    private fun onCopyFinished() {
        val remaining = pendingCopies.decrementAndGet().coerceAtLeast(0)
        if (released.get() && remaining == 0) {
            if (Looper.myLooper() == copyThread.looper) {
                recycleAndQuitOnHandler()
            } else {
                val posted = runCatching { copyHandler.post { recycleAndQuitOnHandler() } }.getOrDefault(false)
                if (!posted) {
                    recycleAndQuitOnHandler()
                }
            }
        }
    }

    private fun recycleAndQuitOnHandler() {
        if (!released.get() || pendingCopies.get() > 0) return
        synchronized(bitmapLock) {
            if (!bitmap.isRecycled) {
                bitmap.recycle()
            }
        }
        runCatching { copyThread.quitSafely() }
    }
}
