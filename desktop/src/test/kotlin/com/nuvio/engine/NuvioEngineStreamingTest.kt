package com.nuvio.engine

import com.frostwire.jlibtorrent.TorrentBuilder
import com.sun.net.httpserver.HttpServer
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assume.assumeTrue
import org.junit.Test
import java.io.File
import java.io.RandomAccessFile
import java.net.HttpURLConnection
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.URI
import java.nio.file.Files
import kotlin.random.Random
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * End to end through libtorrent: a two-file torrent whose only source is a local HTTP web seed.
 * The engine adds it, picks the video file, and the loopback stream URL must return the exact
 * bytes, for whole-file and range requests (including a seek near the end, as players do).
 */
class NuvioEngineStreamingTest {
    private fun nativesAvailable(): Boolean = runCatching {
        com.euthopiar.desktop.compat.NativeLibs.ensureJlibtorrent()
        com.frostwire.jlibtorrent.LibTorrent.version()
    }.isSuccess

    @Test
    fun streamsFileFromWebSeedWithRanges() {
        assumeTrue("jlibtorrent natives not available on this platform", nativesAvailable())
        val work = Files.createTempDirectory("nuvio-test").toFile()
        val seedRoot = File(work, "seed/Show").apply { mkdirs() }
        val payload = Random(42).nextBytes(3 * 1024 * 1024 + 12_345)
        File(seedRoot, "episode.mkv").writeBytes(payload)
        File(seedRoot, "readme.txt").writeText("not the video")

        // Web seed: serves <root>/<torrent name>/<path> with Range support.
        val http = HttpServer.create(InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 8)
        http.createContext("/") { ex ->
            val f = File(File(work, "seed"), URI(ex.requestURI.toString()).path.removePrefix("/"))
            if (!f.isFile) { ex.sendResponseHeaders(404, -1); ex.close(); return@createContext }
            val size = f.length()
            val range = ex.requestHeaders.getFirst("Range")
            var start = 0L; var end = size - 1
            if (range != null) {
                val spec = range.removePrefix("bytes=")
                start = spec.substringBefore('-').toLong()
                spec.substringAfter('-').takeIf { it.isNotEmpty() }?.let { end = minOf(it.toLong(), size - 1) }
                ex.responseHeaders.add("Content-Range", "bytes $start-$end/$size")
            }
            val bytes = RandomAccessFile(f, "r").use { r -> ByteArray((end - start + 1).toInt()).also { r.seek(start); r.readFully(it) } }
            ex.sendResponseHeaders(if (range != null) 206 else 200, bytes.size.toLong())
            ex.responseBody.use { it.write(bytes) }
        }
        http.start()

        val torrentBytes = TorrentBuilder().path(seedRoot).pieceSize(64 * 1024)
            .addUrlSeed("http://127.0.0.1:${http.address.port}/")
            .generate().entry().bencode()

        val engine = NuvioEngine.create(
            NuvioEngineConfig(
                dataDirectory = File(work, "data"), cacheDirectory = File(work, "cache"),
                memoryCacheCapacityBytes = 16L shl 20, diskCacheCapacityBytes = 256L shl 20,
                torrentProfile = NuvioTorrentProfile.Balanced, listenPort = 0,
                uploadMode = NuvioUploadMode.Disabled, uploadLimitBytesPerSecond = 0,
                streamInactivityTimeoutMilliseconds = 0, warmTorrentTimeoutMilliseconds = 60_000,
            )
        )
        try {
            runBlocking {
                withTimeout(120_000) {
                    val id = engine.addTorrent(torrentBytes)
                    val files = engine.files(id)
                    assertEquals(2, files.size)
                    val stream = engine.prepareStream(id, null, "", 0L)
                    assertEquals("Show/episode.mkv", files[stream.fileIndex].path.replace('\\', '/'))
                    assertEquals(payload.size.toLong(), stream.fileSize)

                    // Seek near the end first (container index), then a mid range, then everything.
                    val tail = get(stream.url, "bytes=${payload.size - 5000}-")
                    assertEquals(206, tail.first)
                    assertContentEquals(payload.copyOfRange(payload.size - 5000, payload.size), tail.second)

                    val mid = get(stream.url, "bytes=1000000-1199999")
                    assertContentEquals(payload.copyOfRange(1_000_000, 1_200_000), mid.second)

                    val all = get(stream.url, null)
                    assertEquals(200, all.first)
                    assertContentEquals(payload, all.second)

                    val stats = engine.currentStreamStats(stream.id)
                    assertTrue(stats.deliveredBytes >= payload.size, "delivered ${stats.deliveredBytes}")
                    assertEquals(NuvioEventType.StreamStopped, engine.stopStream(stream.id).type)
                    assertEquals(NuvioEventType.TorrentRemoved, engine.removeTorrent(id).type)
                }
            }
        } finally {
            engine.close()
            http.stop(0)
            work.deleteRecursively()
        }
    }

    private fun get(url: String, range: String?): Pair<Int, ByteArray> {
        val c = URI(url).toURL().openConnection() as HttpURLConnection
        c.connectTimeout = 10_000; c.readTimeout = 60_000
        if (range != null) c.setRequestProperty("Range", range)
        return c.responseCode to c.inputStream.use { it.readBytes() }
    }
}
