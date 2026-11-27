package com.euthopiar.ui.player

import androidx.media3.common.C
import androidx.media3.common.Format
import androidx.media3.exoplayer.hls.HlsManifest
import com.euthopiar.core.model.MediaType
import com.euthopiar.core.model.StreamContainer
import com.euthopiar.core.model.StreamSource
import com.euthopiar.core.network.PlayerPlaybackNetworking
import com.euthopiar.core.p2p.extractP2pStreamRequest
import com.euthopiar.core.streams.AudioLanguageDiscovery
import com.euthopiar.ui.player.sequential.SequentialStreamManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.util.Locale

internal data class VideoTrackCandidate(
    val groupIndex: Int,
    val trackIndex: Int,
    val height: Int,
    val bitrate: Int?
)

/**
 * Pure stateless stream scoring, deduplication, container sniffing, metadata extraction,
 * and latency probing helpers extracted from [PlayerViewModel].
 */
internal object PlayerStreamHelpers {

    fun looksLikeHlsUrl(
        url: String,
        headers: Map<String, String> = emptyMap(),
        responseHeaders: Map<String, String> = emptyMap()
    ): Boolean {
        val lower = url.lowercase()
        val cleanPath = lower.substringBefore('?').substringBefore('#')
        if (cleanPath.endsWith(".m3u8") || cleanPath.endsWith(".m3u")) return true
        if (lower.contains(".m3u8") || lower.contains("%2em3u8") || lower.contains("/hls/") ||
            lower.contains("/hls?") || lower.contains("/hls") ||
            lower.contains("format=hls") || lower.contains("type=hls") || lower.contains("output=hls") ||
            lower.contains("format=m3u8") || lower.contains("type=m3u8") ||
            lower.contains("playlist.m3u8") || lower.contains("master.m3u8") ||
            lower.contains("mime=application%2f") || lower.contains("mpegurl")
        ) {
            return true
        }
        val contentType = (responseHeaders["Content-Type"]
            ?: headers.entries.firstOrNull { it.key.equals("Content-Type", ignoreCase = true) }?.value)?.lowercase()
        return contentType != null && (contentType.contains("mpegurl") || contentType.contains("m3u8") || contentType.contains("application/vnd.apple"))
    }

    fun isDashStream(url: String, container: StreamContainer? = null): Boolean {
        if (container == StreamContainer.MKV || container == StreamContainer.MP4 || container == StreamContainer.WEBM) {
            return false
        }
        if (SequentialStreamManager.isKnownSequentialCloudHost(url)) return false
        val urlLower = url.lowercase()
        val path = urlLower.substringBefore('?')
        return urlLower.contains(".mpd") ||
            urlLower.contains("format=mpd") ||
            urlLower.contains("type=mpd") ||
            path.contains("/dash/") ||
            path.endsWith("/dash")
    }

    fun isDolbyVisionFormat(fmt: Format): Boolean {
        val mime = fmt.sampleMimeType.orEmpty()
        val codecs = fmt.codecs.orEmpty()
        return mime.contains("dolby-vision", ignoreCase = true) ||
            codecs.contains("dvh1", ignoreCase = true) ||
            codecs.contains("dvhe", ignoreCase = true) ||
            codecs.contains("dav1", ignoreCase = true)
    }

    @androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
    fun resolveTrackHeight(format: Format, trackIndex: Int, currentManifest: Any?): Int {
        if (format.height > 0) return format.height
        if (format.width > 0) {
            val w = format.width
            return when {
                w >= 3800 -> 2160
                w >= 2500 -> 1440
                w >= 1900 -> 1080
                w >= 1200 -> 720
                w >= 800 -> 480
                w >= 600 -> 360
                else -> (w * 9) / 16
            }
        }
        val labelHeight = parseResolutionHeight("${format.label.orEmpty()} ${format.id.orEmpty()}")
        if (labelHeight > 0) return labelHeight

        try {
            if (currentManifest is HlsManifest) {
                val variants = currentManifest.multivariantPlaylist.variants
                val matchedVariant = variants.firstOrNull { it.format.bitrate == format.bitrate }
                    ?: variants.getOrNull(trackIndex)
                if (matchedVariant != null) {
                    val vHeight = matchedVariant.format.height.takeIf { it > 0 }
                        ?: parseResolutionHeight(matchedVariant.url.toString())
                    if (vHeight > 0) return vHeight
                }
            }
        } catch (_: Throwable) {}
        return 0
    }

    private val RESOLUTION_BRAND_NOISE_REGEX =
        Regex("""(?i)\b(?:4khdhub|ds4k|4k\s*remaster(?:ed)?|hdr10\+?|hdr|hdrip|hdts|hdtv|hdtc|hdcam)\b""")

    fun parseResolutionHeight(label: String): Int {
        val clean = label.lowercase(Locale.US)
        when {
            Regex("""\b2160p?\b""").containsMatchIn(clean) -> return 2160
            Regex("""\b1440p?\b""").containsMatchIn(clean) -> return 1440
            Regex("""\b1080p?\b""").containsMatchIn(clean) -> return 1080
            Regex("""\b720p?\b""").containsMatchIn(clean) -> return 720
            Regex("""\b(?:576|480)p?\b""").containsMatchIn(clean) -> return 480
            Regex("""\b360p?\b""").containsMatchIn(clean) -> return 360
        }
        val stripped = clean.replace(RESOLUTION_BRAND_NOISE_REGEX, " ")
        return when {
            Regex("""\b(?:4k|uhd)\b""").containsMatchIn(stripped) -> 2160
            Regex("""\b(?:2k|qhd)\b""").containsMatchIn(stripped) -> 1440
            Regex("""\bfhd\b""").containsMatchIn(stripped) -> 1080
            Regex("""\bhd\b""").containsMatchIn(stripped) -> 720
            Regex("""\bsd\b""").containsMatchIn(stripped) -> 480
            else -> Regex("""(\d{3,4})p""").find(clean)?.groupValues?.get(1)?.toIntOrNull() ?: 0
        }
    }

    fun labelForHeight(h: Int): String = when {
        h >= 2160 -> "4K (2160p)"
        h >= 1440 -> "2K (1440p)"
        h >= 1080 -> "1080p (Full HD)"
        h >= 720 -> "720p (HD)"
        h >= 480 -> "480p (SD)"
        h >= 360 -> "360p (SD)"
        else -> "${h}p"
    }

    fun parseSizeToGb(sizeStr: String): Double? {
        if (sizeStr.isBlank()) return null
        val match = Regex("""([\d.]+)\s*(gb|mb|tb|g|m|t)""", RegexOption.IGNORE_CASE).find(sizeStr) ?: return null
        val num = match.groupValues[1].toDoubleOrNull() ?: return null
        val unit = match.groupValues[2].lowercase()
        return when {
            unit.startsWith("t") -> num * 1024.0
            unit.startsWith("g") -> num
            unit.startsWith("m") -> num / 1024.0
            else -> num
        }
    }

    fun scoreServerForInitialAutoPlay(
        option: ServerSourceOption,
        hasDebrid: Boolean,
        preferredQualityHeight: Int = 1080,
        failedServerIds: Set<String> = emptySet()
    ): Double {
        var score = 0.0
        val src = option.streamSource
        val url = src.url.lowercase()
        val isTorrent = option.isTorrent || src.infoHash != null || url.startsWith("magnet:") ||
            url.startsWith("torrent:") || url.startsWith("torrent://") ||
            extractP2pStreamRequest(src.url, src.infoHash) != null

        if (option.healthCategory == ServerHealthCategory.UNWATCHABLE || option.id in failedServerIds) {
            score -= 1000.0
        } else if (!isTorrent || hasDebrid) {
            score += when (option.healthCategory) {
                ServerHealthCategory.EXCELLENT -> 320.0
                ServerHealthCategory.AVERAGE -> 300.0
                ServerHealthCategory.POOR -> 150.0
                null -> 250.0
                ServerHealthCategory.UNWATCHABLE -> -1000.0
            }
        } else {
            val seeders = option.seeders ?: src.seeders ?: 0
            score += when {
                seeders >= 50 -> 150.0
                seeders >= 25 -> 100.0
                seeders >= 10 -> 50.0
                seeders >= 3 -> 20.0
                else -> -50.0
            }
        }

        val matchScore = src.matchScore
        score += when {
            matchScore >= 0.80 -> 200.0
            matchScore >= 0.65 -> 100.0
            matchScore > 0.0 -> matchScore * 100.0
            else -> 0.0
        }

        val height = parseResolutionHeight(option.resolutionLabel.ifBlank { src.quality })
        val combinedText = "${option.serverName} ${option.label}".lowercase()
        val isRemux = combinedText.contains("remux")
        val isDvOnly = (combinedText.contains("dovi") || combinedText.contains("dv") || combinedText.contains("dolby vision")) &&
            !combinedText.contains("hdr10") && !combinedText.contains("hdr")
        val sizeGb = parseSizeToGb(option.label) ?: parseSizeToGb(option.serverName) ?: 0.0
        val isHeavyRemux = isRemux && (sizeGb > 20.0 || sizeGb == 0.0)

        score += when {
            preferredQualityHeight >= 2160 -> when {
                height >= 2160 -> 220.0
                height == 1440 -> 160.0
                height == 1080 -> 120.0
                height == 0 -> 90.0
                height == 720 -> 80.0
                else -> 40.0
            }
            preferredQualityHeight == 1440 -> when {
                height == 1440 -> 220.0
                height == 1080 -> 150.0
                height >= 2160 -> 130.0
                height == 0 -> 100.0
                height == 720 -> 90.0
                else -> 50.0
            }
            preferredQualityHeight == 720 -> when {
                height == 720 -> 220.0
                height == 1080 -> 130.0
                height == 480 -> 110.0
                height == 0 -> 100.0
                height >= 1440 -> 70.0
                else -> 50.0
            }
            preferredQualityHeight == 480 -> when {
                height == 480 -> 220.0
                height == 720 -> 140.0
                height == 360 -> 110.0
                height == 0 -> 90.0
                height == 1080 -> 90.0
                else -> 40.0
            }
            else -> when {
                height == 1080 -> 200.0
                height == 720 -> 130.0
                height == 0 -> 115.0
                height >= 2160 -> 110.0
                height == 480 -> 80.0
                else -> 50.0
            }
        }

        if (isHeavyRemux) score -= 40.0
        if (isDvOnly) score -= 30.0
        return score
    }

    @androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
    fun computeMediaFormatInfo(
        vFormat: Format?,
        aFormat: Format?,
        selectedServer: ServerSourceOption?,
        selectedQualityHeight: Int?,
        selectedAudioLabel: String
    ): MediaFormatInfo {
        val serverName = selectedServer?.serverName ?: ""
        val resLabel = selectedServer?.resolutionLabel ?: ""
        val combinedMeta = "$serverName $resLabel $selectedAudioLabel"

        val height = vFormat?.height?.takeIf { it > 0 } ?: selectedQualityHeight ?: 0
        val width = vFormat?.width?.takeIf { it > 0 } ?: 0
        val resolutionBadge = when {
            height >= 2160 || width >= 3800 || combinedMeta.contains("4K", ignoreCase = true) || combinedMeta.contains("2160") -> "4K"
            height >= 1440 || width >= 2500 || combinedMeta.contains("1440") -> "1440p"
            height >= 1080 || width >= 1900 || combinedMeta.contains("1080") -> "1080p"
            height >= 720 || width >= 1200 || combinedMeta.contains("720") -> "720p"
            height in 1..719 -> "${height}p"
            else -> null
        }

        val mime = vFormat?.sampleMimeType ?: ""
        val codecs = vFormat?.codecs ?: ""
        val isDv = mime.contains("dolby-vision", ignoreCase = true) ||
            codecs.contains("dvh1", ignoreCase = true) ||
            codecs.contains("dvhe", ignoreCase = true) ||
            codecs.contains("dva1", ignoreCase = true) ||
            codecs.contains("dav1", ignoreCase = true) ||
            combinedMeta.contains("Dolby Vision", ignoreCase = true) ||
            combinedMeta.matches(Regex(".*\\b(DV|DoVi)\\b.*", RegexOption.IGNORE_CASE))

        val colorTransfer = vFormat?.colorInfo?.colorTransfer ?: C.INDEX_UNSET
        val colorSpace = vFormat?.colorInfo?.colorSpace ?: C.INDEX_UNSET
        val isHdr10Plus = combinedMeta.contains("HDR10+", ignoreCase = true)
        val isHdr10 = colorTransfer == C.COLOR_TRANSFER_ST2084 || combinedMeta.contains("HDR10", ignoreCase = true)
        val isHlg = colorTransfer == C.COLOR_TRANSFER_HLG || combinedMeta.contains("HLG", ignoreCase = true)
        val isGenericHdr = colorSpace == C.COLOR_SPACE_BT2020 || combinedMeta.contains("HDR", ignoreCase = true)

        val dynamicRangeBadge = when {
            isDv -> "DOLBY VISION"
            isHdr10Plus -> "HDR10+"
            isHdr10 -> "HDR10"
            isHlg -> "HLG HDR"
            isGenericHdr -> "HDR"
            else -> null
        }

        val aMime = aFormat?.sampleMimeType ?: ""
        val aCodecs = aFormat?.codecs ?: ""
        val channelCount = aFormat?.channelCount?.takeIf { it > 0 } ?: when {
            combinedMeta.contains("7.1", ignoreCase = true) -> 8
            combinedMeta.contains("5.1", ignoreCase = true) -> 6
            else -> 2
        }

        val isAtmos = aMime.contains("eac3-joc", ignoreCase = true) ||
            aCodecs.contains("joc", ignoreCase = true) ||
            combinedMeta.contains("Atmos", ignoreCase = true)

        val isDolbyAudio = isAtmos ||
            aMime.contains("eac3", ignoreCase = true) ||
            aMime.contains("ac3", ignoreCase = true) ||
            aMime.contains("ac-3", ignoreCase = true) ||
            aMime.contains("true-hd", ignoreCase = true) ||
            combinedMeta.contains("Dolby", ignoreCase = true) ||
            combinedMeta.contains("DDP", ignoreCase = true) ||
            combinedMeta.contains("AC3", ignoreCase = true) ||
            combinedMeta.contains("EAC3", ignoreCase = true)

        val audioBadge = when {
            isAtmos -> "DOLBY ATMOS"
            isDolbyAudio && channelCount >= 8 -> "DOLBY AUDIO 7.1"
            isDolbyAudio && channelCount >= 6 -> "DOLBY AUDIO 5.1"
            isDolbyAudio -> "DOLBY AUDIO"
            channelCount >= 8 -> "7.1 SURROUND"
            channelCount >= 6 -> "5.1 SURROUND"
            else -> null
        }

        return MediaFormatInfo(
            resolutionBadge = resolutionBadge,
            dynamicRangeBadge = dynamicRangeBadge,
            audioBadge = audioBadge,
            hasDolbyVision = isDv,
            hasDolbyAudio = isDolbyAudio,
            hasAtmos = isAtmos,
            hasHdr = isDv || isHdr10Plus || isHdr10 || isHlg || isGenericHdr
        )
    }

    suspend fun measureUrlLatency(
        streamingHttpClient: OkHttpClient,
        url: String,
        headers: Map<String, String>,
        seeders: Int? = null,
        isTorrent: Boolean = false,
        infoHash: String? = null,
        isLive: Boolean = false
    ): Pair<Long, ServerHealthCategory> = withContext(Dispatchers.IO) {
        val urlLower = url.lowercase()
        if (isLive) return@withContext 100L to ServerHealthCategory.EXCELLENT
        if (isTorrent || !infoHash.isNullOrBlank() || extractP2pStreamRequest(url, infoHash) != null ||
            urlLower.startsWith("magnet:") || urlLower.startsWith("torrent:") || urlLower.startsWith("torrent://") ||
            urlLower.contains("127.0.0.1") || urlLower.contains("localhost") || urlLower.contains("[::1]")
        ) {
            val s = seeders ?: 0
            return@withContext if (s >= 10) 250L to ServerHealthCategory.AVERAGE else 500L to ServerHealthCategory.POOR
        }
        val (cleanTargetUrl, extractedHeaders) = PlayerPlaybackNetworking.extractUrlAndInlineHeaders(url, headers)
        val safeHeaders = PlayerPlaybackNetworking.sanitizeHeaders(extractedHeaders)
        val start = System.currentTimeMillis()
        try {
            val req = Request.Builder().url(cleanTargetUrl).head()
                .apply { safeHeaders.forEach { (k, v) -> header(k, v) } }.build()
            streamingHttpClient.newCall(req).execute().use { resp ->
                if (resp.code == 405 || resp.code == 403 || resp.code == 501) {
                    throw java.io.IOException("HEAD ${resp.code} fallback to Range GET")
                }
                if (!resp.isSuccessful && resp.code !in 200..399) {
                    return@withContext 999L to ServerHealthCategory.UNWATCHABLE
                }
                val duration = (System.currentTimeMillis() - start).coerceAtLeast(1L)
                duration to healthForLatency(duration)
            }
        } catch (_: Exception) {
            try {
                val start2 = System.currentTimeMillis()
                val req2 = Request.Builder().url(cleanTargetUrl).header("Range", "bytes=0-1024")
                    .apply { safeHeaders.forEach { (k, v) -> if (!k.equals("Range", ignoreCase = true)) header(k, v) } }
                    .build()
                streamingHttpClient.newCall(req2).execute().use { resp2 ->
                    if (!resp2.isSuccessful && resp2.code != 206 && resp2.code !in 200..399) {
                        return@withContext 999L to ServerHealthCategory.UNWATCHABLE
                    }
                    val duration = (System.currentTimeMillis() - start2).coerceAtLeast(1L)
                    duration to healthForLatency(duration)
                }
            } catch (_: Exception) {
                999L to ServerHealthCategory.UNWATCHABLE
            }
        }
    }

    private fun healthForLatency(durationMs: Long): ServerHealthCategory = when {
        durationMs <= 150L -> ServerHealthCategory.EXCELLENT
        durationMs <= 350L -> ServerHealthCategory.AVERAGE
        durationMs <= 700L -> ServerHealthCategory.POOR
        else -> ServerHealthCategory.UNWATCHABLE
    }

    fun cleanAnimeTitle(raw: String): String {
        var s = raw.replace(Regex("(?i)\\(.*?\\)|\\[.*?\\]"), " ")
        s = s.replace(
            Regex("""(?i)\b(?:4k|2160p|1080p|720p|480p|uhd|fhd|hd|bluray|blu-ray|web-dl|webrip|brrip|dvdrip|hdtv|remux|hevc|x265|x264|avc|10bit|hdr|dovi|sdr|aac|atmos|ddp|truehd|multi|dual\s*audio|hindi|english|season\s*\d+|s\d+e\d+|series)\b"""),
            " "
        )
        s = s.replace(Regex("[^a-zA-Z0-9 ]"), " ")
        return s.replace(Regex("\\s+"), " ").trim()
    }

    fun extractSubtitleLookupFileMetadata(streamUrl: String?): Pair<String?, Long?> {
        val fname = streamUrl?.let { urlStr ->
            if (urlStr.startsWith("file://") || urlStr.startsWith("/")) {
                File(urlStr.removePrefix("file://")).name
            } else {
                try {
                    android.net.Uri.parse(urlStr).lastPathSegment
                } catch (_: Exception) {
                    null
                }
            }
        }
        val vSize = streamUrl?.let { urlStr ->
            if (urlStr.startsWith("file://") || urlStr.startsWith("/")) {
                val f = File(urlStr.removePrefix("file://"))
                if (f.exists()) f.length() else null
            } else null
        }
        return fname to vSize
    }

    fun deduplicateAndSortServers(
        options: List<ServerSourceOption>,
        hasDebrid: Boolean,
        sortPrefHeight: Int,
        failedServerIds: Set<String>
    ): List<ServerSourceOption> {
        if (options.isEmpty()) return emptyList()
        val transportGroups = options.groupBy { computeTransportKey(it.streamSource) }

        val tier1Deduped = transportGroups.values.map { group ->
            if (group.size == 1) {
                val single = group.first()
                if (!hasDebrid && (single.isCached || single.streamSource.isCached)) {
                    val rawIsTorrent = single.isTorrent || single.streamSource.infoHash != null ||
                        single.streamSource.url.startsWith("magnet:", ignoreCase = true) ||
                        single.streamSource.url.startsWith("torrent:", ignoreCase = true) ||
                        single.streamSource.url.startsWith("torrent://", ignoreCase = true) ||
                        extractP2pStreamRequest(single.streamSource.url, single.streamSource.infoHash) != null
                    single.copy(isCached = false, isTorrent = rawIsTorrent)
                } else {
                    single
                }
            } else {
                val best = group.maxWith(
                    compareBy<ServerSourceOption> { if (hasDebrid && it.isCached) 1 else 0 }
                        .thenBy { it.seeders ?: it.streamSource.seeders ?: 0 }
                        .thenBy { it.label.length }
                )
                val aggregatedAddons = group.flatMap { it.addonNames }.distinct().filter { it.isNotBlank() }
                val mergedSize = group.firstNotNullOfOrNull { it.size?.takeIf { s -> s.isNotBlank() } } ?: best.size
                val mergedSeeders = group.mapNotNull { it.seeders ?: it.streamSource.seeders }.maxOrNull() ?: best.seeders
                val mergedCached = if (hasDebrid) group.any { it.isCached || it.streamSource.isCached } else false
                val rawIsTorrent = group.any { it.isTorrent } || best.streamSource.infoHash != null ||
                    best.streamSource.url.startsWith("magnet:", ignoreCase = true) ||
                    best.streamSource.url.startsWith("torrent:", ignoreCase = true) ||
                    best.streamSource.url.startsWith("torrent://", ignoreCase = true) ||
                    extractP2pStreamRequest(best.streamSource.url, best.streamSource.infoHash) != null
                val mergedTorrent = if (hasDebrid) (!mergedCached && rawIsTorrent) else rawIsTorrent
                val mergedHdr = group.firstNotNullOfOrNull { it.hdrType?.takeIf { h -> h.isNotBlank() } } ?: best.hdrType
                val mergedCodec = group.firstNotNullOfOrNull { it.codec?.takeIf { c -> c.isNotBlank() } } ?: best.codec
                val mergedAudioBadge = group.firstNotNullOfOrNull { it.audioBadge?.takeIf { a -> a.isNotBlank() } } ?: best.audioBadge

                best.copy(
                    size = mergedSize,
                    seeders = mergedSeeders,
                    isCached = mergedCached,
                    isTorrent = mergedTorrent,
                    hdrType = mergedHdr,
                    codec = mergedCodec,
                    audioBadge = mergedAudioBadge,
                    addonNames = if (aggregatedAddons.isNotEmpty()) aggregatedAddons else best.addonNames
                )
            }
        }

        val userScores: Map<String, Double> = tier1Deduped.associate { opt ->
            val cachedBonus = if (hasDebrid && (opt.isCached || opt.streamSource.isCached)) 150.0 else 0.0
            opt.id to (scoreServerForInitialAutoPlay(opt, hasDebrid, sortPrefHeight, failedServerIds) + cachedBonus)
        }
        return tier1Deduped.sortedWith(
            compareBy<ServerSourceOption> { opt ->
                val m = opt.streamSource.matchScore
                when {
                    m >= 0.80 -> 0
                    m >= 0.65 -> 1
                    else -> 2
                }
            }.thenBy { opt ->
                val res = opt.resolutionLabel.lowercase()
                when {
                    res.contains("4k") || res.contains("2160") -> 0
                    res.contains("1440") || res.contains("2k") -> 1
                    res.contains("1080") || res.contains("fhd") -> 2
                    res.contains("720") || res.contains("hd") -> 3
                    res.contains("auto") -> 4
                    res.contains("480") || res.contains("sd") -> 5
                    else -> 6
                }
            }.thenBy { opt ->
                val combined = "${opt.serverName} ${opt.label}".lowercase()
                when {
                    combined.contains("remux") -> 0
                    combined.contains("dovi") || combined.contains("dolby vision") || combined.contains("dv") -> 1
                    combined.contains("hdr") -> 2
                    combined.contains("web-dl") || combined.contains("webrip") -> 3
                    combined.contains("bluray") || combined.contains("bdrip") -> 4
                    else -> 5
                }
            }.thenByDescending { opt ->
                userScores[opt.id] ?: 0.0
            }.thenByDescending { opt ->
                opt.streamSource.matchScore
            }.thenByDescending { opt ->
                opt.seeders ?: opt.streamSource.seeders ?: 0
            }.thenBy { opt ->
                opt.serverName.lowercase()
            }
        )
    }

    fun computeTransportKey(source: StreamSource): String {
        val hash = source.infoHash?.trim()?.lowercase()
        if (!hash.isNullOrBlank()) {
            return "torrent:$hash:${extractFileIndex(source.url)}"
        }
        val url = source.url.trim()
        val p2pReq = extractP2pStreamRequest(url, source.infoHash, trackers = source.trackers)
        if (p2pReq != null) {
            return "torrent:${p2pReq.infoHash.lowercase()}:${p2pReq.fileIdx ?: 0}"
        }
        if (url.startsWith("magnet:", ignoreCase = true)) {
            val btih = Regex("""xt=urn:btih:([a-zA-Z0-9]+)""", RegexOption.IGNORE_CASE)
                .find(url)?.groupValues?.get(1)?.lowercase()
            return "torrent:${btih ?: url.lowercase()}:${extractFileIndex(url)}"
        }
        if (url.startsWith("torrent://", ignoreCase = true) || url.startsWith("torrent:", ignoreCase = true)) {
            val raw = url.removePrefix("torrent://").removePrefix("TORRENT://")
                .removePrefix("torrent:").removePrefix("TORRENT:")
                .substringBefore('/').substringBefore('?').trim().lowercase()
            return "torrent:$raw:${extractFileIndex(url)}"
        }
        val clean = url.substringBefore('?')
        if (((clean.length == 40 || clean.length == 64) && clean.all { it in '0'..'9' || it.lowercaseChar() in 'a'..'f' }) ||
            (clean.length == 32 && clean.all { it.uppercaseChar() in 'A'..'Z' || it in '2'..'7' })
        ) {
            return "torrent:${clean.lowercase()}:0"
        }
        return "url:${normalizePlaybackUrl(url)}"
    }

    fun extractFileIndex(url: String): Int {
        val match = Regex("""(?:index|fileIdx|indices)=(\d+)""", RegexOption.IGNORE_CASE).find(url)
        return match?.groupValues?.get(1)?.toIntOrNull() ?: 0
    }

    fun normalizePlaybackUrl(url: String): String {
        val clean = url.trim()
        val qIdx = clean.indexOf('?')
        if (qIdx == -1) return clean.lowercase().trimEnd('/')
        val base = clean.substring(0, qIdx).lowercase().trimEnd('/')
        val query = clean.substring(qIdx + 1)
        val transientParams = setOf(
            "token", "_t", "expires", "auth", "sign", "signature",
            "key", "timestamp", "session", "sig", "h", "ip"
        )
        val filteredQuery = query.split('&').filterNot { param ->
            param.substringBefore('=').lowercase().trim() in transientParams
        }.sorted().joinToString("&")
        return if (filteredQuery.isEmpty()) base else "$base?$filteredQuery"
    }

    fun createServerSourceOption(
        s: StreamSource,
        sIndex: Int,
        originalLanguage: String?,
        mediaType: MediaType,
        hasDebrid: Boolean
    ): ServerSourceOption {
        val rLabel = if (s.resolutionLabel.isNotBlank()) s.resolutionLabel else "Auto"
        val cleanServerName = when {
            s.serverName.isNotBlank() && !s.serverName.equals("default", ignoreCase = true) && !s.serverName.startsWith("http") -> s.serverName
            s.quality.isNotBlank() && !s.quality.startsWith("http") -> s.quality
            else -> "Source $sIndex"
        }
        val (resolvedPrimaryServer, resolvedSubServer) = parseServerHierarchy(
            serverName = cleanServerName,
            primaryServer = s.primaryServer,
            subServer = s.subServer
        )
        val parsedLangs = if (s.audioTracks.isNotEmpty()) {
            s.audioTracks.map { it.isoCode.ifBlank { it.languageName } }
        } else {
            AudioLanguageDiscovery.parseAudioLanguagesFromMetadata(
                listOfNotNull(cleanServerName, s.description, s.language, s.url).joinToString(" "),
                originalLanguage ?: if (mediaType == MediaType.ANIME) "ja" else null
            )
        }
        val aBadge = AudioLanguageDiscovery.formatLanguageBadges(parsedLangs)
        val compactLanguageBadge = formatCompactLanguageBadge(parsedLangs, aBadge)

        val rawMeta = listOfNotNull(
            cleanServerName,
            s.description,
            s.tags.takeIf { it.isNotEmpty() }?.joinToString(" "),
            s.url,
            s.quality,
            s.resolutionLabel
        ).joinToString(" ")
        val parsedHdr = s.hdrType?.takeIf { it.isNotBlank() } ?: extractHdrType(rawMeta)
        val parsedCodec = s.codec?.takeIf { it.isNotBlank() } ?: extractCodec(rawMeta)
        val parsedAudioFormat = s.audioFormat?.takeIf { it.isNotBlank() } ?: extractAudioFormat(rawMeta)
        val parsedSourceType = s.sourceType?.takeIf { it.isNotBlank() } ?: extractSourceType(rawMeta)
        val parsedSize = s.size ?: extractSizeFromText(rawMeta)
        val rawIsTorrent = s.infoHash != null ||
            s.url.startsWith("magnet:", ignoreCase = true) ||
            s.url.startsWith("torrent:", ignoreCase = true) ||
            s.url.startsWith("torrent://", ignoreCase = true) ||
            extractP2pStreamRequest(s.url, s.infoHash) != null
        val isCached = if (hasDebrid) s.isCached || extractIsCached(rawMeta) else false
        val isTorrent = if (hasDebrid) !isCached && rawIsTorrent else rawIsTorrent
        val initialAddon = s.addonName?.takeIf { it.isNotBlank() }
            ?: s.addonId?.takeIf { it.isNotBlank() }
            ?: extractAddonName(cleanServerName)
        val finalAudioBadge = when {
            parsedAudioFormat != null && aBadge != null -> "$parsedAudioFormat • $aBadge"
            parsedAudioFormat != null -> parsedAudioFormat
            else -> aBadge
        }

        val knownStructuredUpper = listOfNotNull(
            parsedHdr,
            parsedCodec,
            parsedAudioFormat,
            parsedSourceType
        ).map { it.uppercase(Locale.US) }.toSet()
        val mergedTags = (s.tags + extractExtraTechnicalTags(rawMeta))
            .map { it.trim() }
            .filter { tag ->
                tag.isNotBlank() &&
                    tag.uppercase(Locale.US) !in knownStructuredUpper
            }
            .distinctBy { it.uppercase(Locale.US) }

        val streamTypeBadge = resolveStreamTypeBadge(s, isTorrent)

        return ServerSourceOption(
            id = "server_${sIndex}_${s.url.hashCode()}",
            serverName = cleanServerName,
            resolutionLabel = rLabel,
            label = if (finalAudioBadge != null) "$cleanServerName · $rLabel • $finalAudioBadge"
            else if (cleanServerName.contains(rLabel, ignoreCase = true)) cleanServerName
            else "$cleanServerName · $rLabel",
            streamSource = s,
            latencyMs = null,
            healthCategory = null,
            audioBadge = finalAudioBadge,
            size = parsedSize,
            seeders = s.seeders,
            isCached = isCached,
            isTorrent = isTorrent,
            hdrType = parsedHdr,
            codec = parsedCodec,
            addonNames = listOfNotNull(initialAddon),
            primaryServer = resolvedPrimaryServer,
            subServer = resolvedSubServer,
            streamTypeBadge = streamTypeBadge,
            audioFormat = parsedAudioFormat,
            sourceType = parsedSourceType,
            technicalTags = mergedTags,
            languageBadge = compactLanguageBadge,
            description = s.description?.trim()?.takeIf { it.isNotBlank() }
        )
    }

    fun parseServerHierarchy(
        serverName: String,
        primaryServer: String?,
        subServer: String?
    ): Pair<String, String?> {
        val explicitPrimary = primaryServer?.trim()?.takeIf { it.isNotBlank() }
        val explicitSub = subServer?.trim()?.takeIf { it.isNotBlank() }
        if (explicitPrimary != null) {
            val cleanSub = explicitSub?.takeUnless { it.equals(explicitPrimary, ignoreCase = true) }
            return explicitPrimary to cleanSub
        }
        val trimmed = serverName.trim()
        if (trimmed.contains("›")) {
            val parts = trimmed.split("›").map { it.trim() }.filter { it.isNotBlank() }
            if (parts.size >= 2) {
                return parts[0] to parts.drop(1).joinToString(" › ")
            }
        }
        val parenMatch = Regex("""^(.+?)\s*\(([^()]{2,32})\)\s*$""").find(trimmed)
        if (parenMatch != null) {
            val main = parenMatch.groupValues[1].trim()
            val inner = parenMatch.groupValues[2].trim()
            val isTransportOnly = inner.equals("P2P", ignoreCase = true) ||
                inner.equals("Debrid", ignoreCase = true) ||
                inner.equals("Debrid/P2P", ignoreCase = true)
            if (main.isNotBlank() && !isTransportOnly && !inner.equals(main, ignoreCase = true)) {
                return main to inner
            }
        }
        if (trimmed.contains(" • ")) {
            val left = trimmed.substringBefore(" • ").trim()
            val right = trimmed.substringAfter(" • ").trim()
            if (left.isNotBlank() && right.isNotBlank() && !left.equals(right, ignoreCase = true) && right.length <= 42) {
                return left to right
            }
        }
        return trimmed to explicitSub
    }

    fun resolveStreamTypeBadge(source: StreamSource, isTorrent: Boolean = false): String? {
        if (isTorrent || source.container == StreamContainer.P2P) return "P2P"
        val rawType = source.streamType?.trim()?.lowercase(Locale.US).orEmpty()
        return when {
            source.container == StreamContainer.HLS || source.isM3u8 || rawType == "hls" || rawType == "m3u8" || rawType.contains("adaptive") -> {
                if (source.isAdaptive == true) "Adaptive HLS" else "HLS"
            }
            source.container == StreamContainer.DASH || rawType == "dash" || rawType == "mpd" -> "DASH"
            source.container == StreamContainer.MKV || rawType == "mkv" -> "Direct MKV"
            source.container == StreamContainer.MP4 || rawType == "mp4" -> "Direct MP4"
            source.container == StreamContainer.WEBM || rawType == "webm" -> "Direct WebM"
            source.container == StreamContainer.TS || rawType == "ts" -> "MPEG-TS"
            rawType == "direct" -> "Direct"
            else -> null
        }
    }

    fun formatCompactLanguageBadge(langs: List<String>, fallbackBadge: String?): String? {
        val normalized = langs.mapNotNull { raw ->
            val clean = raw.trim().lowercase(Locale.US)
            when {
                clean.isBlank() || clean == "und" -> null
                clean == "multi" || clean.contains("multi") -> "MULTI"
                clean == "dual" || clean.contains("dual") -> "MULTI"
                clean.startsWith("en") -> "ENG"
                clean.startsWith("hi") -> "HIN"
                clean.startsWith("ja") || clean.startsWith("jp") -> "JPN"
                clean.startsWith("ko") -> "KOR"
                clean.startsWith("es") -> "SPA"
                clean.startsWith("fr") -> "FRE"
                clean.startsWith("de") -> "GER"
                clean.startsWith("ta") -> "TAM"
                clean.startsWith("te") -> "TEL"
                clean.startsWith("ml") -> "MAL"
                clean.startsWith("kn") -> "KAN"
                clean.length <= 3 -> clean.uppercase(Locale.US)
                else -> clean.take(3).uppercase(Locale.US)
            }
        }.distinct()
        return when {
            "MULTI" in normalized -> "[MULTI]"
            normalized.size >= 3 -> "[MULTI]"
            normalized.size == 2 -> "[${normalized.joinToString("/")}]"
            normalized.size == 1 -> "[${normalized.first()}]"
            !fallbackBadge.isNullOrBlank() -> fallbackBadge
            else -> null
        }
    }

    fun extractSourceType(text: String): String? {
        val upper = text.uppercase(Locale.US)
        return when {
            Regex("""\bREMUX\b""").containsMatchIn(upper) -> "REMUX"
            Regex("""\b(?:BLU-?RAY|BDRIP|BRRIP)\b""").containsMatchIn(upper) -> "BluRay"
            Regex("""\bWEB-?DL\b""").containsMatchIn(upper) -> "WEB-DL"
            Regex("""\bWEB-?RIP\b""").containsMatchIn(upper) -> "WEBRip"
            Regex("""\bHDTV\b""").containsMatchIn(upper) -> "HDTV"
            Regex("""\bDVDRIP\b""").containsMatchIn(upper) -> "DVDRip"
            else -> null
        }
    }

    fun extractExtraTechnicalTags(text: String): List<String> {
        val upper = text.uppercase(Locale.US)
        val out = mutableListOf<String>()
        if (Regex("""\b10-?BIT\b""").containsMatchIn(upper)) out.add("10bit")
        if (Regex("""\bIMAX\b""").containsMatchIn(upper)) out.add("IMAX")
        if (Regex("""\bHYBRID\b""").containsMatchIn(upper)) out.add("Hybrid")
        return out
    }

    fun extractHdrType(text: String): String? {
        val upper = text.uppercase(Locale.US)
        return when {
            upper.contains("DOLBY VISION") || upper.contains("DOVI") || Regex("""\bDV\b""").containsMatchIn(upper) -> "DV"
            upper.contains("HDR10+") || upper.contains("HDR10PLUS") -> "HDR10+"
            upper.contains("HDR10") -> "HDR10"
            Regex("""\bHDR\b""").containsMatchIn(upper) -> "HDR"
            upper.contains("HLG") -> "HLG"
            upper.contains("SDR") -> "SDR"
            else -> null
        }
    }

    fun extractCodec(text: String): String? {
        val upper = text.uppercase(Locale.US)
        return when {
            upper.contains("AV1") -> "AV1"
            upper.contains("HEVC") || upper.contains("H.265") || upper.contains("H265") || upper.contains("X265") -> "HEVC"
            upper.contains("AVC") || upper.contains("H.264") || upper.contains("H264") || upper.contains("X264") -> "AVC"
            upper.contains("VP9") -> "VP9"
            else -> null
        }
    }

    fun extractAudioFormat(text: String): String? {
        val upper = text.uppercase(Locale.US)
        val hasAtmos = upper.contains("ATMOS")
        val has71 = upper.contains("7.1") || upper.contains("7_1") || upper.contains("8CH")
        val has51 = upper.contains("5.1") || upper.contains("5_1") || upper.contains("6CH")
        val hasTrueHd = upper.contains("TRUEHD")
        val hasDdp = upper.contains("DDP") || upper.contains("DD+") || upper.contains("EAC3") || upper.contains("E-AC-3")
        val hasDts = upper.contains("DTS-HD") || upper.contains("DTS")
        return when {
            hasAtmos && has71 -> "Atmos 7.1"
            hasAtmos && has51 -> "Atmos 5.1"
            hasAtmos -> "Atmos"
            hasTrueHd && has71 -> "TrueHD 7.1"
            hasTrueHd -> "TrueHD"
            hasDdp && has51 -> "DDP 5.1"
            hasDdp -> "DDP"
            hasDts -> if (has71) "DTS-HD 7.1" else if (has51) "DTS 5.1" else "DTS"
            has71 -> "7.1"
            has51 -> "5.1"
            upper.contains("AAC") -> "AAC"
            else -> null
        }
    }

    fun extractIsCached(text: String): Boolean {
        val upper = text.uppercase(Locale.US)
        return upper.contains("[RD+]") || upper.contains("RD+") ||
            upper.contains("[TB+]") || upper.contains("TB+") ||
            upper.contains("[AD+]") || upper.contains("AD+") ||
            upper.contains("[PM+]") || upper.contains("PM+") ||
            upper.contains("REAL-DEBRID") || upper.contains("REALDEBRID") ||
            upper.contains("TORBOX") || upper.contains("ALLDEBRID") ||
            upper.contains("PREMIUMIZE") ||
            upper.contains("⚡")
    }

    fun extractSizeFromText(text: String): String? {
        val match = Regex("""([0-9]+(?:\.[0-9]+)?)\s*(GB|MB|GiB|MiB)""", RegexOption.IGNORE_CASE).find(text)
        return match?.let {
            val num = it.groupValues[1]
            val unit = it.groupValues[2].uppercase(Locale.US).replace("GIB", "GB").replace("MIB", "MB")
            "$num $unit"
        }
    }

    fun extractAddonName(text: String): String? {
        val firstPart = text.substringBefore("•").substringBefore("·").substringBefore("|").trim()
        val knownAddons = listOf("Torrentio", "Comet", "MediaFusion", "KnightCrawler", "Annatar", "Jackett", "Torbox", "StremThru")
        return knownAddons.firstOrNull { firstPart.contains(it, ignoreCase = true) }
    }
}
