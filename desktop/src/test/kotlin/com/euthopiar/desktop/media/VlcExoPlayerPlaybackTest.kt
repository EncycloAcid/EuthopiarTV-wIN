package com.euthopiar.desktop.media

import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import com.euthopiar.desktop.compat.DesktopPlatform
import com.sun.net.httpserver.HttpServer
import org.junit.Assume.assumeTrue
import org.junit.Test
import androidx.compose.ui.graphics.toAwtImage
import java.io.File
import java.net.InetSocketAddress
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import javax.swing.SwingUtilities
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/**
 * End-to-end check of the ExoPlayer facade: HTTP source → loopback proxy (app DataSource chain)
 * → libVLC → decoded frames. Needs libVLC and a 10 s 320x180 clip in EUTHOPIAR_TEST_CLIP.
 * Skipped when either is missing.
 */
class VlcExoPlayerPlaybackTest {

    @Test
    fun playsHttpClipThroughProxyAndRendersFrames() {
        val clip = (System.getProperty("euthopiar.testClip") ?: System.getenv("EUTHOPIAR_TEST_CLIP"))?.let(::File)
        assumeTrue("set EUTHOPIAR_TEST_CLIP to an mp4", clip?.isFile == true)
        assumeTrue("libVLC not found", VlcRuntime.factory != null)

        val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0).apply {
            createContext("/clip.mp4") { ex ->
                val bytes = clip!!.readBytes()
                val range = ex.requestHeaders.getFirst("Range")
                ex.responseHeaders.add("Content-Type", "video/mp4")
                ex.responseHeaders.add("Accept-Ranges", "bytes")
                if (range != null && range.startsWith("bytes=")) {
                    val (a, b) = range.removePrefix("bytes=").split("-")
                    val start = a.toInt()
                    val end = if (b.isBlank()) bytes.size - 1 else minOf(b.toInt(), bytes.size - 1)
                    ex.responseHeaders.add("Content-Range", "bytes $start-$end/${bytes.size}")
                    ex.sendResponseHeaders(206, (end - start + 1).toLong())
                    ex.responseBody.use { it.write(bytes, start, end - start + 1) }
                } else {
                    ex.sendResponseHeaders(200, bytes.size.toLong())
                    ex.responseBody.use { it.write(bytes) }
                }
            }
            start()
        }
        try {
            val ready = CountDownLatch(1)
            lateinit var player: ExoPlayer
            SwingUtilities.invokeAndWait {
                player = ExoPlayer.Builder(DesktopPlatform.application).build()
                player.addListener(object : Player.Listener {
                    override fun onPlaybackStateChanged(state: Int) { if (state == Player.STATE_READY) ready.countDown() }
                })
                player.setMediaItem(MediaItem.fromUri("http://127.0.0.1:${server.address.port}/clip.mp4"))
                player.prepare()
                player.play()
            }
            assertTrue(ready.await(30, TimeUnit.SECONDS), "player never became READY")
            val vlc = player as VlcExoPlayer
            val deadline = System.currentTimeMillis() + 15_000
            while (vlc.frame.value == null && System.currentTimeMillis() < deadline) Thread.sleep(100)
            val frame = assertNotNull(vlc.frame.value, "no video frame decoded")
            System.getenv("EUTHOPIAR_TEST_FRAME_OUT")?.let { out ->
                javax.imageio.ImageIO.write(frame.toAwtImage(), "png", File(out))
            }
            assertEquals(320, frame.width)
            assertEquals(180, frame.height)
            val duration = player.duration
            assertTrue(duration in 9_000..11_000, "duration was $duration")

            SwingUtilities.invokeAndWait { player.seekTo(6_000) }
            Thread.sleep(1_500)
            assertTrue(player.currentPosition >= 6_000, "seek ignored, position ${player.currentPosition}")
            SwingUtilities.invokeAndWait { player.release() }
        } finally {
            server.stop(0)
        }
    }
}
