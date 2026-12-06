package com.nuvio.engine

import java.io.File

enum class NuvioEventType(val nativeValue: Int) {
    TorrentAdded(1), TorrentMetadataReady(2), TorrentError(3), StreamPrepared(4), TorrentRemoved(5), StreamStopped(6), DiskCacheReclaimed(7);
    companion object
}

enum class NuvioTorrentProfile { Soft, Balanced, Fast }
enum class NuvioUploadMode { Disabled, Unlimited, Limited }

class NuvioEngineException(val status: Int, message: String) : Exception(message)

data class NuvioEngineConfig(
    val dataDirectory: File,
    val cacheDirectory: File,
    val memoryCacheCapacityBytes: Long = 64L * 1024 * 1024,
    val diskCacheCapacityBytes: Long = 8L * 1024 * 1024 * 1024,
    val torrentProfile: NuvioTorrentProfile = NuvioTorrentProfile.Balanced,
    val listenPort: Int = 0,
    val uploadMode: NuvioUploadMode = NuvioUploadMode.Unlimited,
    val uploadLimitBytesPerSecond: Long = 0,
    val streamInactivityTimeoutMilliseconds: Int = 0,
    val warmTorrentTimeoutMilliseconds: Int = 120_000,
    val tlsCaBundle: File? = null,
) {
    companion object { const val MAXIMUM_TLS_CA_BUNDLE_BYTES: Long = 4L * 1024 * 1024 }
}

data class NuvioEvent(
    val type: NuvioEventType,
    val sequence: Long = 0,
    val requestId: Long = 0,
    val droppedEvents: Long = 0,
    val torrentId: String? = null,
    val message: String? = null,
    val fileIndex: Int? = null,
    val fileSize: Long = 0,
    val streamId: String? = null,
    val streamUrl: String? = null,
)

data class NuvioStream(val id: String, val url: String, val torrentId: String, val fileIndex: Int, val fileSize: Long)

data class NuvioTorrentFile(val index: Int, val offset: Long, val size: Long, val path: String, val pathTruncated: Boolean)

data class NuvioStreamStats(
    val fileIndex: Int = 0,
    val fileSize: Long = 0,
    val contiguousReadyBytes: Long = 0,
    val verifiedFileBytes: Long = 0,
    val deliveredBytes: Long = 0,
    val activeDemands: Int = 0,
    val scheduledPieces: Int = 0,
    val blockingPieces: Int = 0,
    val primaryBlockingPiece: Int = -1,
    val secondaryBlockingPiece: Int = -1,
    val lastReadyPiece: Int = -1,
    val primaryDemandStart: Long = 0,
    val primaryDemandEnd: Long = 0,
    val secondaryDemandStart: Long = 0,
    val secondaryDemandEnd: Long = 0,
    val scheduleRevision: Long = 0,
) {
    val bufferProgress: Float get() = if (fileSize <= 0) 0f else (contiguousReadyBytes.toFloat() / minOf(fileSize, 32L * 1024 * 1024)).coerceIn(0f, 1f)
    val fileProgress: Float get() = if (fileSize <= 0) 0f else (verifiedFileBytes.toFloat() / fileSize).coerceIn(0f, 1f)
}

data class NuvioEngineStats(
    val activeTorrents: Int = 0, val activeStreams: Int = 0, val activeHttpRequests: Int = 0, val connectedPeers: Int = 0,
    val connectedSeeds: Int = 0, val knownPeers: Int = 0, val connectCandidates: Int = 0, val interestedPeers: Int = 0,
    val unchokedPeers: Int = 0, val downloadingPeers: Int = 0, val snubbedPeers: Int = 0, val pendingBlockRequests: Int = 0,
    val targetBlockRequests: Int = 0, val timedOutBlockRequests: Int = 0, val connectingPeers: Int = 0, val handshakingPeers: Int = 0,
    val targetPiecePeers: Int = 0, val targetPieceUnchokedPeers: Int = 0, val targetPieceDownloadingPeers: Int = 0,
    val offTargetDownloadingPeers: Int = 0, val trackerReplyEvents: Int = 0, val trackerErrorEvents: Int = 0, val dhtReplyEvents: Int = 0,
    val trackerPeersReturned: Long = 0, val dhtPeersReturned: Long = 0, val peerConnectEvents: Long = 0, val peerDisconnectEvents: Long = 0,
    val peerDisconnectTimeouts: Long = 0, val peerDisconnectConnectFailures: Long = 0, val peerDisconnectRedundant: Long = 0,
    val peerDisconnectTurnover: Long = 0, val peerDisconnectOther: Long = 0, val torrentFinishedEvents: Long = 0, val pendingPieceReads: Int = 0,
    val downloadRateBytesPerSecond: Long = 0, val uploadRateBytesPerSecond: Long = 0, val totalPayloadDownloadBytes: Long = 0,
    val totalPayloadUploadBytes: Long = 0, val memoryCacheCapacityBytes: Long = 0, val memoryCacheUsedBytes: Long = 0,
    val memoryCacheHits: Long = 0, val memoryCacheMisses: Long = 0, val memoryCacheEvictions: Long = 0, val memoryCacheEntries: Long = 0,
    val warmTorrents: Int = 0, val quiescedTorrents: Int = 0, val diskCacheCapacityBytes: Long = 0, val diskCacheUsedBytes: Long = 0,
    val diskCacheProtectedBytes: Long = 0, val diskCacheEvictions: Long = 0, val diskCacheReclaimedBytes: Long = 0, val diskCacheOverBudget: Boolean = false,
)
