package com.nuvio.engine

import com.frostwire.jlibtorrent.Priority
import com.frostwire.jlibtorrent.SessionManager
import com.frostwire.jlibtorrent.SessionParams
import com.frostwire.jlibtorrent.SettingsPack
import com.frostwire.jlibtorrent.Sha1Hash
import com.frostwire.jlibtorrent.TorrentFlags
import com.frostwire.jlibtorrent.TorrentHandle
import com.frostwire.jlibtorrent.TorrentInfo
import com.sun.net.httpserver.HttpExchange
import com.sun.net.httpserver.HttpServer
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.Closeable
import java.io.File
import java.io.RandomAccessFile
import java.net.InetAddress
import java.net.InetSocketAddress
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicLong

/**
 * Desktop implementation of the Nuvio streaming engine API on libtorrent (jlibtorrent).
 *
 * Same contract the Android native engine offers the app: add a magnet, list files, prepare a
 * loopback HTTP stream of one file (range requests supported), report buffering stats.
 * Pieces under the read head get deadlines so playback starts and seeks quickly.
 */
class NuvioEngine private constructor(private val config: NuvioEngineConfig, private val dispatcher: CoroutineDispatcher) : Closeable {
    private val scope = CoroutineScope(SupervisorJob() + dispatcher)
    private val session = SessionManager()
    private val sequence = AtomicLong()
    private val _events = MutableSharedFlow<NuvioEvent>(extraBufferCapacity = 64)
    private val _stats = MutableStateFlow(NuvioEngineStats(diskCacheCapacityBytes = config.diskCacheCapacityBytes))
    val events: Flow<NuvioEvent> = _events.asSharedFlow()
    val stats: StateFlow<NuvioEngineStats> = _stats.asStateFlow()

    private val payloadDir = File(config.cacheDirectory, "payload").apply { mkdirs() }
    private val torrents = ConcurrentHashMap<String, TorrentInfo>()
    private val streams = ConcurrentHashMap<String, StreamState>()
    private val activeRequests = AtomicInteger()
    @Volatile private var closed = false
    private val server: HttpServer

    private class StreamState(val stream: NuvioStream, val handle: TorrentHandle, val info: TorrentInfo, val file: File) {
        val delivered = AtomicLong()
        @Volatile var readHead = 0L
    }

    init {
        val pack = SettingsPack()
        // The loopback server reads verified pieces straight from the payload files, so blocks
        // must reach disk before a piece is reported complete: no write-back cache.
        pack.cacheSize(0)
        when (config.uploadMode) {
            NuvioUploadMode.Disabled -> pack.uploadRateLimit(1024)
            NuvioUploadMode.Limited -> pack.uploadRateLimit(config.uploadLimitBytesPerSecond.toInt().coerceAtLeast(1024))
            NuvioUploadMode.Unlimited -> pack.uploadRateLimit(0)
        }
        pack.connectionsLimit(when (config.torrentProfile) { NuvioTorrentProfile.Soft -> 80; NuvioTorrentProfile.Balanced -> 200; NuvioTorrentProfile.Fast -> 400 })
        if (config.listenPort > 0) pack.listenInterfaces("0.0.0.0:${config.listenPort},[::]:${config.listenPort}")
        session.start(SessionParams(pack))
        server = HttpServer.create(InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 16).apply {
            createContext("/stream/") { ex -> runCatching { serve(ex) }.onFailure { runCatching { ex.close() } } }
            executor = java.util.concurrent.Executors.newCachedThreadPool { r -> Thread(r, "nuvio-http").apply { isDaemon = true } }
            start()
        }
        scope.launch { while (isActive && !closed) { sampleStats(); delay(1000) } }
    }

    private fun emit(type: NuvioEventType, torrentId: String? = null, streamId: String? = null, message: String? = null, fileIndex: Int? = null, fileSize: Long = 0, url: String? = null) =
        NuvioEvent(type, sequence.incrementAndGet(), 0, 0, torrentId, message, fileIndex, fileSize, streamId, url).also { _events.tryEmit(it) }

    private fun ensureOpen() { if (closed) throw NuvioEngineException(-1, "engine closed") }

    suspend fun addMagnet(magnet: String): String = withContext(Dispatchers.IO) {
        ensureOpen()
        val tmp = File(config.cacheDirectory, "meta").apply { mkdirs() }
        val bytes = session.fetchMagnet(magnet, 90) ?: run {
            emit(NuvioEventType.TorrentError, message = "Metadata timeout")
            throw NuvioEngineException(-2, "Timed out fetching torrent metadata")
        }
        addInfo(TorrentInfo.bdecode(bytes))
    }

    suspend fun addTorrent(bytes: ByteArray): String = withContext(Dispatchers.IO) { ensureOpen(); addInfo(TorrentInfo.bdecode(bytes)) }

    private fun addInfo(info: TorrentInfo): String {
        val id = info.infoHash().toHex()
        if (torrents.putIfAbsent(id, info) == null) {
            val prios = Array(info.numFiles()) { Priority.IGNORE }
            session.download(info, payloadDir, null, prios, null)
            emit(NuvioEventType.TorrentAdded, id)
            emit(NuvioEventType.TorrentMetadataReady, id)
        }
        return id
    }

    suspend fun files(torrentId: String): List<NuvioTorrentFile> {
        val info = torrents[torrentId] ?: throw NuvioEngineException(-3, "Unknown torrent")
        val fs = info.files()
        return (0 until fs.numFiles()).map { i -> NuvioTorrentFile(i, fs.fileOffset(i), fs.fileSize(i), fs.filePath(i), false) }
    }

    suspend fun prepareStream(torrentId: String, fileIndex: Int? = null, filenameHint: String? = null, startOffset: Long = 0L): NuvioStream = withContext(Dispatchers.IO) {
        ensureOpen()
        val info = torrents[torrentId] ?: throw NuvioEngineException(-3, "Unknown torrent")
        val handle = session.find(Sha1Hash(torrentId)) ?: throw NuvioEngineException(-3, "Torrent not active")
        val fs = info.files()
        val videoExt = Regex("\\.(mkv|mp4|avi|m4v|mov|webm|ts|wmv|flv)$", RegexOption.IGNORE_CASE)
        val idx = fileIndex?.takeIf { it in 0 until fs.numFiles() }
            ?: filenameHint?.let { hint -> (0 until fs.numFiles()).firstOrNull { fs.filePath(it).endsWith(hint, ignoreCase = true) } }
            ?: (0 until fs.numFiles()).filter { videoExt.containsMatchIn(fs.filePath(it)) }.maxByOrNull { fs.fileSize(it) }
            ?: (0 until fs.numFiles()).maxBy { fs.fileSize(it) }
        val prios = Array(fs.numFiles()) { if (it == idx) Priority.SEVEN else Priority.IGNORE }
        handle.prioritizeFiles(prios)
        handle.setFlags(TorrentFlags.SEQUENTIAL_DOWNLOAD)
        handle.resume()
        val streamId = UUID.randomUUID().toString().replace("-", "")
        val stream = NuvioStream(streamId, "http://127.0.0.1:${server.address.port}/stream/$streamId", torrentId, idx, fs.fileSize(idx))
        val state = StreamState(stream, handle, info, File(payloadDir, fs.filePath(idx)))
        state.readHead = startOffset
        streams[streamId] = state
        prioritizeAround(state, startOffset)
        emit(NuvioEventType.StreamPrepared, torrentId, streamId, fileIndex = idx, fileSize = stream.fileSize, url = stream.url)
        stream
    }

    private fun pieceAt(state: StreamState, offset: Long): Int =
        state.info.mapFile(state.stream.fileIndex, offset.coerceIn(0, (state.stream.fileSize - 1).coerceAtLeast(0)), 1).piece()

    private fun prioritizeAround(state: StreamState, offset: Long) {
        val first = pieceAt(state, offset)
        val last = pieceAt(state, state.stream.fileSize - 1)
        val window = 24
        for (i in 0 until window) {
            val p = first + i
            if (p > last) break
            if (!state.handle.havePiece(p)) state.handle.setPieceDeadline(p, 200 + i * 150)
        }
        // The tail usually holds the container index (MP4 moov / MKV cues).
        for (p in maxOf(first, last - 2)..last) if (!state.handle.havePiece(p)) state.handle.setPieceDeadline(p, 500)
    }

    private fun contiguousReady(state: StreamState, from: Long): Long {
        val pieceLen = state.info.pieceLength().toLong()
        var p = pieceAt(state, from)
        val last = pieceAt(state, state.stream.fileSize - 1)
        while (p <= last && state.handle.havePiece(p)) p++
        val fileStart = state.info.files().fileOffset(state.stream.fileIndex)
        val endAbs = p.toLong() * pieceLen
        return (endAbs - fileStart - from).coerceIn(0, state.stream.fileSize - from)
    }

    suspend fun currentStreamStats(streamId: String): NuvioStreamStats {
        val s = streams[streamId] ?: throw NuvioEngineException(-4, "Unknown stream")
        val ready = contiguousReady(s, s.readHead)
        val st = s.handle.status()
        return NuvioStreamStats(
            fileIndex = s.stream.fileIndex, fileSize = s.stream.fileSize,
            contiguousReadyBytes = ready, verifiedFileBytes = st.totalWantedDone(), deliveredBytes = s.delivered.get(),
            activeDemands = activeRequests.get(), primaryBlockingPiece = pieceAt(s, s.readHead + ready),
            primaryDemandStart = s.readHead, primaryDemandEnd = s.readHead + ready,
        )
    }

    suspend fun preloadStream(stream: NuvioStream, bytes: Long): NuvioStreamStats {
        streams[stream.id]?.let { prioritizeAround(it, 0) }
        return currentStreamStats(stream.id)
    }

    suspend fun stopStream(streamId: String): NuvioEvent {
        val s = streams.remove(streamId)
        if (s != null && streams.values.none { it.stream.torrentId == s.stream.torrentId }) runCatching { s.handle.pause() }
        return emit(NuvioEventType.StreamStopped, s?.stream?.torrentId, streamId)
    }

    suspend fun removeTorrent(torrentId: String): NuvioEvent = withContext(Dispatchers.IO) {
        streams.entries.removeIf { it.value.stream.torrentId == torrentId }
        session.find(Sha1Hash(torrentId))?.let { runCatching { session.remove(it) } }
        torrents.remove(torrentId)
        emit(NuvioEventType.TorrentRemoved, torrentId)
    }

    suspend fun reclaimDiskCache(targetBytes: Long): NuvioEvent = withContext(Dispatchers.IO) {
        val activeFiles = streams.values.map { it.file.absolutePath }.toSet()
        var freed = 0L
        payloadDir.walkBottomUp().forEach { f ->
            if (f.isFile && f.absolutePath !in activeFiles) { freed += f.length(); f.delete() }
            else if (f.isDirectory && f != payloadDir && f.list()?.isEmpty() == true) f.delete()
        }
        _stats.value = _stats.value.copy(diskCacheReclaimedBytes = _stats.value.diskCacheReclaimedBytes + freed)
        emit(NuvioEventType.DiskCacheReclaimed, message = "$freed")
    }

    suspend fun shutdown() { close() }

    override fun close() {
        if (closed) return
        closed = true
        runCatching { server.stop(0) }
        runCatching { session.stop() }
        scope.cancel()
    }

    private fun sampleStats() {
        val handles = torrents.keys.mapNotNull { session.find(Sha1Hash(it)) }
        val statuses = handles.mapNotNull { runCatching { it.status() }.getOrNull() }
        val used = payloadDir.walkTopDown().filter { it.isFile }.sumOf { it.length() }
        _stats.value = _stats.value.copy(
            activeTorrents = torrents.size,
            activeStreams = streams.size,
            activeHttpRequests = activeRequests.get(),
            connectedPeers = statuses.sumOf { it.numPeers() },
            connectedSeeds = statuses.sumOf { it.numSeeds() },
            knownPeers = statuses.sumOf { it.listPeers() },
            downloadingPeers = statuses.sumOf { it.numPeers() - it.numSeeds() }.coerceAtLeast(0),
            downloadRateBytesPerSecond = session.downloadRate(),
            uploadRateBytesPerSecond = session.uploadRate(),
            totalPayloadDownloadBytes = session.totalDownload(),
            totalPayloadUploadBytes = session.totalUpload(),
            diskCacheCapacityBytes = config.diskCacheCapacityBytes,
            diskCacheUsedBytes = used,
            diskCacheOverBudget = used > config.diskCacheCapacityBytes,
        )
    }

    // ---- Loopback HTTP --------------------------------------------------------------------------

    private fun serve(ex: HttpExchange) {
        val id = ex.requestURI.path.removePrefix("/stream/").substringBefore('/')
        val s = streams[id] ?: run { ex.sendResponseHeaders(404, -1); ex.close(); return }
        val size = s.stream.fileSize
        val range = ex.requestHeaders.getFirst("Range")
        var start = 0L
        var end = size - 1
        if (range != null && range.startsWith("bytes=")) {
            val spec = range.removePrefix("bytes=").substringBefore(',')
            val a = spec.substringBefore('-'); val b = spec.substringAfter('-')
            if (a.isNotEmpty()) { start = a.toLong(); if (b.isNotEmpty()) end = minOf(b.toLong(), size - 1) }
            else if (b.isNotEmpty()) start = (size - b.toLong()).coerceAtLeast(0)
        }
        val len = end - start + 1
        val name = s.file.name.lowercase()
        ex.responseHeaders.add("Content-Type", when {
            name.endsWith(".mkv") -> "video/x-matroska"; name.endsWith(".mp4") || name.endsWith(".m4v") -> "video/mp4"
            name.endsWith(".webm") -> "video/webm"; name.endsWith(".avi") -> "video/x-msvideo"; else -> "application/octet-stream"
        })
        ex.responseHeaders.add("Accept-Ranges", "bytes")
        if (range != null) ex.responseHeaders.add("Content-Range", "bytes $start-$end/$size")
        if (ex.requestMethod == "HEAD") { ex.sendResponseHeaders(if (range != null) 206 else 200, -1); ex.close(); return }
        ex.sendResponseHeaders(if (range != null) 206 else 200, len)
        activeRequests.incrementAndGet()
        try {
            ex.responseBody.use { out ->
                var pos = start
                val buf = ByteArray(256 * 1024)
                s.readHead = pos
                prioritizeAround(s, pos)
                while (pos <= end && streams.containsKey(id) && !closed) {
                    val piece = pieceAt(s, pos)
                    var waited = 0
                    while (!s.handle.havePiece(piece) && streams.containsKey(id) && !closed) {
                        if (waited % 20 == 0) prioritizeAround(s, pos)
                        Thread.sleep(50); waited++
                    }
                    if (!streams.containsKey(id) || closed) break
                    val ready = contiguousReady(s, pos).coerceAtLeast(1)
                    val chunk = minOf(ready, (end - pos + 1), buf.size.toLong()).toInt()
                    val n = RandomAccessFile(s.file, "r").use { raf -> raf.seek(pos); raf.read(buf, 0, chunk) }
                    if (n <= 0) { Thread.sleep(50); continue }
                    out.write(buf, 0, n)
                    pos += n
                    s.readHead = pos
                    s.delivered.addAndGet(n.toLong())
                }
            }
        } finally {
            activeRequests.decrementAndGet()
            ex.close()
        }
    }

    companion object {
        val version: String get() = "desktop-" + com.frostwire.jlibtorrent.LibTorrent.jlibtorrentVersion()
        val protocolBackendVersion: String get() = "libtorrent " + com.frostwire.jlibtorrent.LibTorrent.version()

        @JvmStatic
        fun create(config: NuvioEngineConfig, dispatcher: CoroutineDispatcher = Dispatchers.IO): NuvioEngine {
            com.euthopiar.desktop.compat.NativeLibs.ensureJlibtorrent()
            config.dataDirectory.mkdirs(); config.cacheDirectory.mkdirs()
            return NuvioEngine(config, dispatcher)
        }
    }
}
