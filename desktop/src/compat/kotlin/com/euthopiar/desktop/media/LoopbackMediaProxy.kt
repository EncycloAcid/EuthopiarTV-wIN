package com.euthopiar.desktop.media

import android.net.Uri
import android.util.Log
import androidx.media3.datasource.DataSource
import androidx.media3.datasource.DataSpec
import androidx.media3.datasource.HttpDataSource
import com.sun.net.httpserver.HttpExchange
import com.sun.net.httpserver.HttpServer
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.URLDecoder
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.Executors

/**
 * Serves media to libVLC through the app's own Media3 DataSource chain (headers, cookies,
 * disguised-HLS repair, sequential cloud/P2P readers). Upstream URLs are mapped onto local
 * paths of the form `/m/<token>/<scheme>/<authority>/<path>?<query>` so relative URLs inside
 * HLS playlists and DASH manifests resolve back through the proxy automatically; absolute URLs
 * inside manifests are rewritten.
 */
object LoopbackMediaProxy {
    private const val TAG = "LoopbackMediaProxy"

    class Registration(val token: String, val factory: DataSource.Factory) {
        @Volatile var lastError: IOException? = null
        @Volatile var bytesServed: Long = 0
        @Volatile var lastResponseHeaders: Map<String, List<String>> = emptyMap()
        /** Parsed HLS multivariant playlist, exposed as the player's current manifest. */
        @Volatile var hlsManifest: androidx.media3.exoplayer.hls.HlsManifest? = null
    }

    private val registrations = ConcurrentHashMap<String, Registration>()

    private val server: HttpServer by lazy {
        HttpServer.create(InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 64).apply {
            executor = Executors.newCachedThreadPool { r -> Thread(r, "media-proxy").apply { isDaemon = true } }
            createContext("/m/") { ex -> handle(ex) }
            start()
        }
    }

    val port: Int get() = server.address.port

    fun register(factory: DataSource.Factory): Registration {
        val reg = Registration(UUID.randomUUID().toString().replace("-", "").take(16), factory)
        registrations[reg.token] = reg
        return reg
    }

    fun unregister(reg: Registration?) { if (reg != null) registrations.remove(reg.token) }

    fun proxiedUrl(reg: Registration, upstream: String): String {
        val sep = upstream.indexOf("://")
        if (sep <= 0) return upstream
        val scheme = upstream.substring(0, sep).lowercase()
        if (scheme != "http" && scheme != "https") return upstream
        val rest = upstream.substring(sep + 3).substringBefore('#')
        val cut = rest.indexOfFirst { it == '/' || it == '?' }.let { if (it < 0) rest.length else it }
        val authority = rest.substring(0, cut)
        var tail = rest.substring(cut)
        if (!tail.startsWith("/")) tail = "/$tail"
        return "http://127.0.0.1:$port/m/${reg.token}/$scheme/$authority$tail"
    }

    private fun upstreamFromRequest(path: String, rawQuery: String?): Pair<String, String>? {
        // /m/<token>/<scheme>/<authority>/<rest>
        val parts = path.removePrefix("/m/").split('/', limit = 4)
        if (parts.size < 3) return null
        val token = parts[0]
        val scheme = parts[1]
        val authority = parts[2]
        val rest = if (parts.size == 4) "/" + parts[3] else "/"
        val q = rawQuery?.let { "?$it" }.orEmpty()
        return token to "$scheme://$authority$rest$q"
    }

    private fun handle(ex: HttpExchange) {
        try {
            val (token, upstream) = upstreamFromRequest(ex.requestURI.rawPath, ex.requestURI.rawQuery)
                ?: return ex.respond(400)
            val reg = registrations[token] ?: return ex.respond(410)
            serve(ex, reg, upstream)
        } catch (e: IOException) {
            // client (VLC) closed the connection mid-stream: normal during seeks
        } catch (t: Throwable) {
            Log.w(TAG, "proxy failure: ${t.message}", t)
            runCatching { ex.respond(500) }
        } finally {
            runCatching { ex.close() }
        }
    }

    private fun HttpExchange.respond(code: Int) {
        sendResponseHeaders(code, -1)
    }

    private val rangeRegex = Regex("""bytes=(\d*)-(\d*)""")

    private fun serve(ex: HttpExchange, reg: Registration, upstream: String) {
        val isHead = ex.requestMethod.equals("HEAD", ignoreCase = true)
        val range = ex.requestHeaders.getFirst("Range")?.let { rangeRegex.find(it) }
        val start = range?.groupValues?.get(1)?.toLongOrNull() ?: 0L
        val end = range?.groupValues?.get(2)?.toLongOrNull()
        val length = if (end != null) end - start + 1 else -1L
        val spec = DataSpec.Builder().setUri(Uri.parse(upstream)).setPosition(start).setLength(length).build()
        val ds = reg.factory.createDataSource()
        val opened: Long
        try {
            opened = ds.open(spec)
        } catch (e: HttpDataSource.InvalidResponseCodeException) {
            reg.lastError = e
            runCatching { ds.close() }
            return ex.respond(e.responseCode)
        } catch (e: IOException) {
            reg.lastError = e
            runCatching { ds.close() }
            Log.w(TAG, "open failed for $upstream: ${e.message}")
            val code = if (androidx.media3.datasource.DataSourceException.isCausedByPositionOutOfRange(e)) 416 else 502
            return ex.respond(code)
        }
        try {
            val headers = ds.responseHeaders
            reg.lastResponseHeaders = headers
            val finalUrl = ds.uri?.toString()?.takeIf { it.startsWith("http", ignoreCase = true) } ?: upstream
            val contentType = headers.entries.firstOrNull { it.key.equals("Content-Type", true) }?.value?.firstOrNull()
            val totalLength = headers.entries.firstOrNull { it.key.equals("Content-Range", true) }?.value?.firstOrNull()
                ?.substringAfterLast('/')?.toLongOrNull()
                ?: if (opened >= 0) start + opened else null

            if (isHead) {
                ex.responseHeaders.add("Accept-Ranges", "bytes")
                contentType?.let { ex.responseHeaders.add("Content-Type", it) }
                if (totalLength != null && totalLength >= 0) {
                    ex.responseHeaders.add("Content-Length", totalLength.toString())
                }
                ex.sendResponseHeaders(200, -1)
                return
            }

            if (start == 0L && (isManifest(finalUrl, contentType) || isManifest(upstream, contentType))) {
                val body = readAll(ds)
                val text = body.toString(Charsets.UTF_8)
                val rewritten = when {
                    text.trimStart().startsWith("#EXTM3U") -> rewriteHls(reg, finalUrl, text)
                    text.contains("<MPD", ignoreCase = true) -> rewriteDash(reg, text)
                    else -> null
                }
                val out = rewritten?.toByteArray(Charsets.UTF_8) ?: body
                ex.responseHeaders.add("Content-Type", when {
                    rewritten == null -> contentType ?: "application/octet-stream"
                    text.contains("<MPD", true) -> "application/dash+xml"
                    else -> "application/vnd.apple.mpegurl"
                })
                ex.sendResponseHeaders(200, out.size.toLong())
                ex.responseBody.use { it.write(out) }
                reg.bytesServed += out.size
                return
            }

            ex.responseHeaders.add("Accept-Ranges", "bytes")
            contentType?.let { ex.responseHeaders.add("Content-Type", it) }
            val hasExplicitRange = range != null && (start > 0L || end != null || opened >= 0L)
            val partial = hasExplicitRange && (opened >= 0L || totalLength != null)
            if (partial) {
                val last = if (opened >= 0L) start + opened - 1L else (totalLength?.minus(1L) ?: -1L)
                ex.responseHeaders.add("Content-Range", "bytes $start-${if (last >= 0L) last else ""}/${totalLength ?: "*"}")
            }
            ex.sendResponseHeaders(if (partial) 206 else 200, if (opened >= 0L) opened else 0L)
            val buf = ByteArray(256 * 1024)
            ex.responseBody.use { out ->
                while (true) {
                    val n = ds.read(buf, 0, buf.size)
                    if (n == androidx.media3.common.C.RESULT_END_OF_INPUT) break
                    if (n > 0) { out.write(buf, 0, n); reg.bytesServed += n }
                }
            }
        } catch (e: IOException) {
            reg.lastError = e
            throw e
        } finally {
            runCatching { ds.close() }
        }
    }

    private fun isManifest(url: String, contentType: String?): Boolean {
        val ct = contentType?.lowercase().orEmpty()
        val path = url.substringBefore('?').lowercase()
        return ct.contains("mpegurl") || ct.contains("dash+xml") || path.endsWith(".m3u8") || path.endsWith(".m3u") || path.endsWith(".mpd") ||
            url.contains("m3u8", ignoreCase = true) || url.contains(".mpd", ignoreCase = true)
    }

    private fun readAll(ds: DataSource): ByteArray {
        val bos = ByteArrayOutputStream()
        val buf = ByteArray(64 * 1024)
        while (true) {
            val n = ds.read(buf, 0, buf.size)
            if (n == androidx.media3.common.C.RESULT_END_OF_INPUT) break
            if (n > 0) bos.write(buf, 0, n)
        }
        return bos.toByteArray()
    }

    private val uriAttr = Regex("""URI="([^"]+)"""")

    private fun resolve(base: String, ref: String): String = runCatching { java.net.URI(base).resolve(ref.trim()).toString() }.getOrDefault(ref)

    private val attrRegex = Regex("""([A-Z0-9-]+)=("[^"]*"|[^,]*)""")

    private fun captureVariants(reg: Registration, playlistUrl: String, text: String) {
        if (reg.hlsManifest != null || !text.contains("#EXT-X-STREAM-INF")) return
        val variants = mutableListOf<androidx.media3.exoplayer.hls.playlist.HlsMultivariantPlaylist.Variant>()
        val lines = text.lines()
        for ((i, line) in lines.withIndex()) {
            if (!line.startsWith("#EXT-X-STREAM-INF")) continue
            val attrs = attrRegex.findAll(line.substringAfter(':')).associate { it.groupValues[1] to it.groupValues[2].trim('"') }
            val uri = lines.drop(i + 1).firstOrNull { it.isNotBlank() && !it.startsWith("#") } ?: continue
            val res = attrs["RESOLUTION"]?.split('x')
            val fmt = androidx.media3.common.Format.Builder()
                .setId(variants.size)
                .setSampleMimeType("video/avc")
                .setCodecs(attrs["CODECS"])
                .setAverageBitrate(attrs["AVERAGE-BANDWIDTH"]?.toIntOrNull() ?: attrs["BANDWIDTH"]?.toIntOrNull() ?: -1)
                .setPeakBitrate(attrs["BANDWIDTH"]?.toIntOrNull() ?: -1)
                .setWidth(res?.getOrNull(0)?.toIntOrNull() ?: -1)
                .setHeight(res?.getOrNull(1)?.toIntOrNull() ?: -1)
                .setFrameRate(attrs["FRAME-RATE"]?.toFloatOrNull() ?: -1f)
                .build()
            variants += androidx.media3.exoplayer.hls.playlist.HlsMultivariantPlaylist.Variant(Uri.parse(resolve(playlistUrl, uri)), fmt)
        }
        reg.hlsManifest = androidx.media3.exoplayer.hls.HlsManifest(androidx.media3.exoplayer.hls.playlist.HlsMultivariantPlaylist(variants))
    }

    internal fun rewriteHls(reg: Registration, playlistUrl: String, text: String): String = also { captureVariants(reg, playlistUrl, text) }.let { text.lineSequence().joinToString("\n") { line ->
        val t = line.trim()
        when {
            t.isEmpty() -> line
            t.startsWith("#") -> uriAttr.replace(line) { m -> "URI=\"" + proxiedUrl(reg, resolve(playlistUrl, m.groupValues[1])) + "\"" }
            else -> proxiedUrl(reg, resolve(playlistUrl, t))
        }
    } }

    private val absoluteHttp = Regex("""(?<=[>"'])(https?://[^<"'\s]+)""")

    internal fun rewriteDash(reg: Registration, text: String): String = absoluteHttp.replace(text) { m ->
        // Template placeholders ($Number$ etc.) survive because they live in the path/query.
        proxiedUrl(reg, m.value.replace("&amp;", "&")).replace("&", "&amp;")
    }

    @Suppress("unused")
    private fun decode(s: String) = URLDecoder.decode(s, Charsets.UTF_8)
}
