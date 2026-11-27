package com.euthopiar.ui.player

import androidx.lifecycle.viewModelScope
import androidx.media3.common.C
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.common.TrackSelectionOverride
import androidx.media3.exoplayer.Renderer
import com.euthopiar.ui.util.UserError
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.Request

internal fun PlayerViewModel.handlePlayerError(error: PlaybackException) {
        android.util.Log.e("PlayerViewModel", "ExoPlayer onPlayerError: ${error.errorCodeName} (${error.errorCode}) - ${error.message}", error)

        // -1. Unrecognized Input Format / Progressive fallback to HLS
        val isUnrecognizedFormat = error.errorCode == PlaybackException.ERROR_CODE_PARSING_CONTAINER_UNSUPPORTED ||
                error.cause?.javaClass?.name?.contains("UnrecognizedInputFormatException") == true ||
                error.message?.contains("None of the available extractors", ignoreCase = true) == true ||
                error.cause?.message?.contains("None of the available extractors", ignoreCase = true) == true

        if (isUnrecognizedFormat) {
            val server = _uiState.value.selectedServer
            if (server != null) {
                val src = server.streamSource
                val isAutoOrUnpromoted = src.container == com.euthopiar.core.model.StreamContainer.AUTO ||
                        (!src.isM3u8 && src.container != com.euthopiar.core.model.StreamContainer.HLS && src.container != com.euthopiar.core.model.StreamContainer.DASH)
                if (isAutoOrUnpromoted) {
                    val probeText = src.manifestContent?.trim() ?: ""
                    if (probeText.isBlank() && (src.url.startsWith("http://", ignoreCase = true) || src.url.startsWith("https://", ignoreCase = true))) {
                        viewModelScope.launch(Dispatchers.IO) {
                            var probedContainer = com.euthopiar.core.model.StreamContainer.AUTO
                            try {
                                val (cleanProbeUrl, inlineHeaders) = com.euthopiar.core.network.PlayerPlaybackNetworking.extractUrlAndInlineHeaders(src.url, src.headers)
                                val probeUrl = cleanProbeUrl.substringBefore('#')
                                val req = okhttp3.Request.Builder()
                                    .url(probeUrl)
                                    .header("Range", "bytes=0-511")
                                    .apply { (src.headers + inlineHeaders).forEach { (k, v) -> header(k, v) } }
                                    .build()
                                com.euthopiar.core.network.PlayerPlaybackNetworking.playbackHttpClient.newCall(req).execute().use { resp ->
                                    val ct = resp.header("Content-Type")?.lowercase() ?: ""
                                    val peek = resp.peekBody(512).string()
                                    if (peek.contains("<MPD", ignoreCase = true) || ct.contains("dash") || ct.contains("mpd")) {
                                        probedContainer = com.euthopiar.core.model.StreamContainer.DASH
                                    } else if (peek.contains("#EXTM3U", ignoreCase = true) || ct.contains("mpegurl") || ct.contains("m3u8")) {
                                        probedContainer = com.euthopiar.core.model.StreamContainer.HLS
                                    }
                                }
                            } catch (_: Throwable) {}
                            withContext(Dispatchers.Main) {
                                if (probedContainer == com.euthopiar.core.model.StreamContainer.AUTO) {
                                    fallbackToNextServer(server, error)
                                    return@withContext
                                }
                                android.util.Log.i("PlayerViewModel", "Probed AUTO stream format: $probedContainer. Retrying playback...")
                                val updatedSource = src.copy(
                                    container = probedContainer,
                                    isM3u8 = (probedContainer == com.euthopiar.core.model.StreamContainer.HLS)
                                )
                                val updatedServer = server.copy(streamSource = updatedSource)
                                _uiState.update { it.copy(selectedServer = updatedServer) }
                                playStreamSource(updatedSource, streamResult?.subtitles ?: emptyList(), seekToPosition = exoPlayer?.currentPosition ?: _uiState.value.currentPositionMs)
                            }
                        }
                        return
                    }

                    val promotedContainer = when {
                        probeText.contains("<MPD", ignoreCase = true) || PlayerStreamHelpers.isDashStream(src.url, src.container) -> com.euthopiar.core.model.StreamContainer.DASH
                        probeText.contains("#EXTM3U", ignoreCase = true) || PlayerStreamHelpers.looksLikeHlsUrl(src.url, src.headers, src.responseHeaders) -> com.euthopiar.core.model.StreamContainer.HLS
                        else -> com.euthopiar.core.model.StreamContainer.AUTO
                    }
                    if (promotedContainer == com.euthopiar.core.model.StreamContainer.AUTO) {
                        fallbackToNextServer(server, error)
                        return
                    }
                    android.util.Log.i("PlayerViewModel", "Unrecognized input format on AUTO stream. Self-healing promotion to $promotedContainer...")
                    val updatedSource = src.copy(
                        container = promotedContainer,
                        isM3u8 = (promotedContainer == com.euthopiar.core.model.StreamContainer.HLS)
                    )
                    val updatedServer = server.copy(streamSource = updatedSource)
                    _uiState.update { it.copy(selectedServer = updatedServer) }
                    playStreamSource(updatedSource, streamResult?.subtitles ?: emptyList(), seekToPosition = exoPlayer?.currentPosition ?: _uiState.value.currentPositionMs)
                    return
                }
            }
        }

        // 0. Subtitle / Text Renderer Recovery
        val isSubtitleError = (error.errorCode == PlaybackException.ERROR_CODE_DECODING_FAILED && (
                    error.message?.contains("TextRenderer", ignoreCase = true) == true ||
                    error.message?.contains("subtitle", ignoreCase = true) == true ||
                    error.cause?.javaClass?.name?.contains("subtitle", ignoreCase = true) == true ||
                    error.cause?.javaClass?.name?.contains("text", ignoreCase = true) == true
                )) ||
                error.message?.contains("subtitle", ignoreCase = true) == true ||
                error.message?.contains("Subrip", ignoreCase = true) == true ||
                error.message?.contains("Webvtt", ignoreCase = true) == true ||
                error.message?.contains("Ssa", ignoreCase = true) == true ||
                error.message?.contains("Ttml", ignoreCase = true) == true ||
                error.message?.contains("TextRenderer", ignoreCase = true) == true ||
                error.message?.contains("text/", ignoreCase = true) == true ||
                error.cause?.message?.contains("subtitle", ignoreCase = true) == true ||
                error.cause?.message?.contains("text", ignoreCase = true) == true ||
                error.cause?.message?.contains("Subrip", ignoreCase = true) == true ||
                error.cause?.message?.contains("Webvtt", ignoreCase = true) == true ||
                error.cause?.message?.contains("Ssa", ignoreCase = true) == true ||
                error.cause?.message?.contains("Ttml", ignoreCase = true) == true ||
                error.cause?.message?.contains("TextRenderer", ignoreCase = true) == true

        if (isSubtitleError) {
            try {
                exoPlayer?.trackSelectionParameters = exoPlayer?.trackSelectionParameters?.buildUpon()
                    ?.clearOverridesOfType(C.TRACK_TYPE_TEXT)
                    ?.setTrackTypeDisabled(C.TRACK_TYPE_TEXT, true)
                    ?.build() ?: return
                _uiState.update { it.copy(selectedSubtitle = SubtitleOption("off", "Off")) }
                showToast("Subtitle parsing error. Disabling subtitle track.")
                exoPlayer?.prepare()
                exoPlayer?.play()
                return
            } catch (_: Throwable) {}
        }

        // 1. Audio Decoder / Audio Renderer Recovery
        val isAudioError = error.errorCode == PlaybackException.ERROR_CODE_DECODER_INIT_FAILED ||
                error.errorCode == PlaybackException.ERROR_CODE_AUDIO_TRACK_INIT_FAILED ||
                error.errorCode == PlaybackException.ERROR_CODE_DECODING_FORMAT_UNSUPPORTED ||
                error.errorCode == PlaybackException.ERROR_CODE_DECODER_QUERY_FAILED ||
                error.message?.contains("MediaCodecAudioRenderer", ignoreCase = true) == true ||
                error.message?.contains("AudioRenderer", ignoreCase = true) == true ||
                error.message?.contains("audio/", ignoreCase = true) == true ||
                error.cause?.message?.contains("Audio", ignoreCase = true) == true

        if (isAudioError) {
            val tracks = exoPlayer?.currentTracks
            if (tracks != null) {
                for (gIdx in 0 until tracks.groups.size) {
                    val grp = tracks.groups[gIdx]
                    if (grp.type == C.TRACK_TYPE_AUDIO) {
                        for (tIdx in 0 until grp.length) {
                            if (grp.isTrackSelected(tIdx)) {
                                failedAudioTrackIds.add("audio_${gIdx}_$tIdx")
                            }
                        }
                    }
                }
            }

            val selectedTrack = _uiState.value.selectedAudioTrack
            if (!selectedTrack.isAuto && selectedTrack.id.isNotBlank()) {
                failedAudioTrackIds.add(selectedTrack.id)
            }
            _uiState.value.availableAudioTracks.filter { it.isSelected }.forEach {
                failedAudioTrackIds.add(it.id)
            }

            val fallback = _uiState.value.availableAudioTracks.firstOrNull { opt ->
                opt.id !in failedAudioTrackIds && !opt.isSelected && !opt.isAuto &&
                        (tracks == null || opt.groupIndex < 0 || opt.groupIndex >= tracks.groups.size || tracks.groups[opt.groupIndex].isTrackSupported(opt.trackIndex, false))
            } ?: _uiState.value.availableAudioTracks.firstOrNull { opt ->
                opt.id !in failedAudioTrackIds && !opt.isSelected && !opt.isAuto
            }

            if (fallback != null) {
                showToast("Switching to compatible audio track: ${fallback.displayName}...")
                selectAudioTrack(fallback)
                exoPlayer?.prepare()
                exoPlayer?.play()
                return
            } else {
                // Disable audio track to allow uninterrupted video playback rather than failing completely
                exoPlayer?.trackSelectionParameters = exoPlayer?.trackSelectionParameters?.buildUpon()
                    ?.setTrackTypeDisabled(C.TRACK_TYPE_AUDIO, true)
                    ?.build() ?: return
                showToast("Audio format unsupported on this device. Playing video.")
                exoPlayer?.prepare()
                exoPlayer?.play()
                return
            }
        }

        // 2. Video Decoder / Capabilities Recovery (including Dolby Vision fallback)
        val isVideoDecoderError = error.errorCode == PlaybackException.ERROR_CODE_DECODING_FAILED ||
                error.errorCode == PlaybackException.ERROR_CODE_DECODER_INIT_FAILED ||
                error.errorCode == PlaybackException.ERROR_CODE_DECODING_FORMAT_UNSUPPORTED ||
                error.cause is androidx.media3.exoplayer.video.MediaCodecVideoDecoderException ||
                error.message?.contains("MediaCodecVideoRenderer", ignoreCase = true) == true ||
                error.message?.contains("NO_EXCEEDS_CAPABILITIES", ignoreCase = true) == true

        if (isVideoDecoderError) {
            val tracks = exoPlayer?.currentTracks
            val videoGroups = tracks?.groups?.filter { it.type == C.TRACK_TYPE_VIDEO }.orEmpty()

            // Check if there is an alternative compatible video track in current stream (e.g. HDR10/HEVC base or non-DV)
            var fallbackTrackSelected = false
            for (group in videoGroups) {
                for (i in 0 until group.length) {
                    if (!group.isTrackSelected(i) && group.isTrackSupported(i)) {
                        val fmt = group.getTrackFormat(i)
                        val isDv = PlayerStreamHelpers.isDolbyVisionFormat(fmt)
                        if (!isDv) {
                            val mime = fmt.sampleMimeType.orEmpty()
                            android.util.Log.i("PlayerViewModel", "Falling back from unsupported DV video track to compatible track index $i ($mime)")
                            exoPlayer?.trackSelectionParameters = exoPlayer?.trackSelectionParameters?.buildUpon()
                                ?.clearOverridesOfType(C.TRACK_TYPE_VIDEO)
                                ?.setOverrideForType(
                                    androidx.media3.common.TrackSelectionOverride(group.mediaTrackGroup, listOf(i))
                                )
                                ?.build() ?: break
                            showToast("Switching to compatible video stream...")
                            exoPlayer?.prepare()
                            exoPlayer?.play()
                            fallbackTrackSelected = true
                            break
                        }
                    }
                }
                if (fallbackTrackSelected) break
            }

            if (fallbackTrackSelected) {
                return
            }

            if (_uiState.value.smartFailoverEnabled) {
                val currentServer = _uiState.value.selectedServer
                if (currentServer != null) {
                    failedServerIds.add(currentServer.id)
                }
                val non4kFallback = _uiState.value.availableServers.firstOrNull {
                    it.id !in failedServerIds &&
                            !it.resolutionLabel.contains("2160") &&
                            !it.resolutionLabel.contains("4k", ignoreCase = true)
                }
                val fallback = non4kFallback ?: _uiState.value.availableServers.firstOrNull { it.id !in failedServerIds }
                if (fallback != null) {
                    showToast("Stream exceeds hardware decoder limits. Switching to ${fallback.serverName} (${fallback.resolutionLabel})...")
                    selectServer(fallback, isUserExplicit = false)
                    return
                }
            }
        }

        // 3. HTTP 401/403 Token Auto-Refresh Prevention via RefreshableSource
        val currentServer = _uiState.value.selectedServer
        val isHttpAuthError = error.errorCode == PlaybackException.ERROR_CODE_IO_BAD_HTTP_STATUS ||
                (error.cause as? androidx.media3.datasource.HttpDataSource.InvalidResponseCodeException)?.let {
                    it.responseCode == 401 || it.responseCode == 403
                } == true ||
                error.message?.contains("401") == true ||
                error.message?.contains("403") == true ||
                error.cause?.message?.contains("401") == true ||
                error.cause?.message?.contains("403") == true

        val refreshable = activeRefreshableSource
        if (isHttpAuthError && refreshable != null && currentServer != null && !failedServerIds.contains(currentServer.id + "_refreshed")) {
            failedServerIds.add(currentServer.id + "_refreshed")
            val staleUrl = currentServer.streamSource.url
            viewModelScope.launch(Dispatchers.IO) {
                val refreshedUrl = refreshable.refreshOnExpiredToken(staleUrl)
                if (!refreshedUrl.isNullOrBlank() && refreshedUrl != staleUrl) {
                    withContext(Dispatchers.Main) {
                        showToast("Token refreshed. Resuming playback...")
                        val updatedSource = currentServer.streamSource.copy(
                            url = refreshedUrl,
                            headers = refreshable.currentHeaders
                        )
                        val updatedServer = currentServer.copy(streamSource = updatedSource)
                        _uiState.update { it.copy(selectedServer = updatedServer) }
                        playStreamSource(updatedSource, streamResult?.subtitles ?: emptyList(), seekToPosition = exoPlayer?.currentPosition ?: _uiState.value.currentPositionMs)
                    }
                    return@launch
                } else {
                    withContext(Dispatchers.Main) {
                        fallbackToNextServer(currentServer, error)
                    }
                }
            }
            return
        }

        // 3.5. Transient IO / EOF / Interrupted Seek Auto-Recovery on Active Server
        val isTransientIo = error.errorCode == PlaybackException.ERROR_CODE_IO_UNSPECIFIED ||
                error.errorCode == PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_FAILED ||
                error.errorCode == PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_TIMEOUT ||
                error.errorCode == PlaybackException.ERROR_CODE_IO_READ_POSITION_OUT_OF_RANGE ||
                error.cause is java.io.EOFException ||
                error.cause is java.net.SocketException ||
                error.cause is java.net.SocketTimeoutException ||
                error.message?.contains("EOFException", ignoreCase = true) == true ||
                error.cause?.message?.contains("EOFException", ignoreCase = true) == true

        if (isTransientIo && currentServer != null && transientIoRetryCount < 3) {
            transientIoRetryCount++
            val resumePos = (pendingDeferredSeekMs ?: exoPlayer?.currentPosition?.takeIf { it > 0L } ?: _uiState.value.currentPositionMs).coerceAtLeast(0L)
            android.util.Log.i("PlayerViewModel", "Transient playback IO error ($transientIoRetryCount/3) on ${currentServer.serverName}. Auto-recovering at ${resumePos}ms...")
            viewModelScope.launch {
                kotlinx.coroutines.delay(200L)
                exoPlayer?.seekTo(resumePos)
                exoPlayer?.prepare()
                exoPlayer?.play()
            }
            return
        }

        // 4. Server Source Fallback
        fallbackToNextServer(currentServer, error)
}

internal fun PlayerViewModel.isInstantFailure(error: PlaybackException): Boolean {
    val httpCode = (error.cause as? androidx.media3.datasource.HttpDataSource.InvalidResponseCodeException)?.responseCode
    if (httpCode != null && (httpCode == 401 || httpCode == 403 || httpCode == 404 || httpCode == 410 || httpCode in 500..599)) {
        return true
    }
    val msg = (error.message.orEmpty() + " " + error.cause?.message.orEmpty()).lowercase()
    if (msg.contains("eof") || msg.contains("end of file") || msg.contains("dead host") ||
        msg.contains("unknownhost") || msg.contains("connection refused") || msg.contains("connection reset") ||
        msg.contains("401") || msg.contains("403") || msg.contains("404") || msg.contains("410") ||
        msg.contains("500") || msg.contains("502") || msg.contains("503")
    ) {
        return true
    }
    if (error.errorCode == PlaybackException.ERROR_CODE_DECODER_INIT_FAILED ||
        error.cause is androidx.media3.exoplayer.video.MediaCodecVideoDecoderException ||
        error.cause?.javaClass?.name?.contains("DecoderInitializationException") == true
    ) {
        return true
    }
    return false
}

internal fun PlayerViewModel.fallbackToNextServer(currentServer: ServerSourceOption?, error: PlaybackException) {
    val instant = isInstantFailure(error)
    if (instant) {
        android.util.Log.d("PlayerViewModel", "Instant failover triggered (0ms) for error: ${error.errorCodeName} - ${error.message}")
    }
    if (!_uiState.value.smartFailoverEnabled) {
        android.util.Log.w("PlayerViewModel", "Smart failover disabled; playback error on ${currentServer?.serverName}: ${error.localizedMessage}", error)
        _uiState.update {
            it.copy(
                isLoading = false,
                isBuffering = false,
                userError = com.euthopiar.ui.util.UserError.SourceUnavailable,
                errorMessage = null
            )
        }
        return
    }
    if (currentServer != null) {
        failedServerIds.add(currentServer.id)
    }
    val otherServers = _uiState.value.availableServers
        .filter { it.id !in failedServerIds }
        .sortedBy { if (it.healthCategory == ServerHealthCategory.UNWATCHABLE) 1 else 0 }
    if (otherServers.isNotEmpty()) {
        val fallback = otherServers.first()
        val name = currentServer?.serverName ?: "Server"
        showToast("$name error. Switching to ${fallback.serverName}…")
        selectServer(fallback, isUserExplicit = false)
    } else {
        if (streamJob?.isActive == true) {
            android.util.Log.d("PlayerViewModel", "No fallback available yet, but streamJob is active. Waiting for more sources...")
            _uiState.update {
                it.copy(
                    isLoading = true,
                    isBuffering = true,
                    userError = null,
                    errorMessage = null
                )
            }
        } else {
            android.util.Log.w("PlayerViewModel", "Playback error: ${error.localizedMessage}", error)
            _uiState.update {
                it.copy(
                    isLoading = false,
                    isBuffering = false,
                    userError = com.euthopiar.ui.util.UserError.SourceUnavailable,
                    errorMessage = null
                )
            }
        }
    }
}

internal fun PlayerViewModel.startPositionTicker() {
    tickerJob?.cancel()
    tickerJob = viewModelScope.launch {
        var lastTimelineUpdateElapsedMs = 0L
        while (isActive) {
            exoPlayer?.let { player ->
                val pos = player.currentPosition.coerceAtLeast(0L)
                val isBuffering = _uiState.value.isBuffering || player.playbackState == Player.STATE_BUFFERING
                val nowMs = System.currentTimeMillis()

                if (_uiState.value.smartFailoverEnabled && isBuffering && !_uiState.value.isLoading) {
                    continuousPlayTimeMs = 0L
                    val curServer = _uiState.value.selectedServer
                    val urlLower = curServer?.streamSource?.url?.lowercase().orEmpty()
                    val isP2p = _uiState.value.isP2pStream || urlLower.startsWith("magnet:") || urlLower.contains("127.0.0.1") || urlLower.contains("localhost") || com.euthopiar.core.p2p.extractP2pStreamRequest(urlLower) != null
                    val isSequentialCloud = com.euthopiar.ui.player.sequential.SequentialStreamManager.isKnownSequentialCloudHost(urlLower) ||
                            com.euthopiar.ui.player.sequential.SequentialStreamManager.getActiveSession() != null
                    val is4k = curServer?.resolutionLabel?.contains("2160") == true || curServer?.resolutionLabel?.contains("4k", ignoreCase = true) == true
                    // Startup = no video frame rendered yet for this source; give it far more time than a mid-playback rebuffer.
                    val isStartup = !videoFrameRendered
                    val isLive = isCurrentLiveStream || _uiState.value.isLiveStream
                    val maxGraceMs = when {
                        isLive && isStartup -> 15_000L
                        isP2p -> 40_000L
                        isSequentialCloud -> 35_000L
                        isStartup && is4k -> 40_000L
                        isStartup -> 30_000L
                        is4k -> 20_000L
                        else -> 15_000L
                    }

                    val startTime = bufferingStallStartTime
                    if (startTime == null) {
                        bufferingStallStartTime = nowMs
                        lastVelocityCheckTimeMs = nowMs
                        lastBytesLoaded = totalBytesLoadedCumulative
                        val seqSession = com.euthopiar.ui.player.sequential.SequentialStreamManager.getActiveSession()
                        lastSeqHighWaterMark = seqSession?.highWaterMark ?: 0L
                        stallInitialBytesLoaded = totalBytesLoadedCumulative + lastSeqHighWaterMark
                        lastActiveDownloadTimeMs = nowMs
                        lastBufferedPositionMs = player.bufferedPosition.coerceAtLeast(0L)
                        lastP2pBufferProgress = _uiState.value.p2pBufferProgress
                        lastPeerCount = _uiState.value.p2pPeers
                        currentGracePeriodMs = when {
                            isLive && isStartup -> 10_000L
                            isP2p -> 14_000L
                            isStartup && is4k -> 25_000L
                            isStartup -> 15_000L
                            isSequentialCloud -> 15_000L
                            else -> 5000L
                        }
                    } else {
                        val elapsedMs = nowMs - startTime

                        // Fast-failover dead-swarm circuit breaker: If isP2p && elapsedMs >= 8_000L && peers == 0 && seeds == 0, trigger failover immediately at 8s
                        if (isP2p && elapsedMs >= 8_000L && _uiState.value.p2pPeers == 0 && _uiState.value.p2pSeeds == 0) {
                            android.util.Log.w("PlayerViewModel", "Dead swarm detected at ${elapsedMs}ms (0 peers, 0 seeds). Triggering circuit breaker failover.")
                            bufferingStallStartTime = null
                            triggerFailover("Dead torrent swarm (no seeds or peers)")
                            return@let
                        }

                        // Fast-failover zero-byte circuit breaker for non-torrent streams:
                        // If a non-P2P stream is in startup buffering and has received 0 bytes for 6.5s, fail over immediately instead of waiting 15s-25s.
                        val currentSeqHwm = com.euthopiar.ui.player.sequential.SequentialStreamManager.getActiveSession()?.highWaterMark ?: 0L
                        val totalBytesSinceStallStart = (totalBytesLoadedCumulative + currentSeqHwm) - stallInitialBytesLoaded
                        if (!isP2p && isStartup && elapsedMs >= 6_500L && totalBytesSinceStallStart <= 0L && player.bufferedPosition <= 0L) {
                            android.util.Log.w("PlayerViewModel", "Zero-byte non-torrent stream detected at ${elapsedMs}ms on ${curServer?.serverName}. Triggering fast failover.")
                            bufferingStallStartTime = null
                            triggerFailover("No data received from source")
                            return@let
                        }

                        // Velocity / Swarm ramp-up check every 1s
                        if (nowMs - lastVelocityCheckTimeMs >= 1000L) {
                            val dt = (nowMs - lastVelocityCheckTimeMs).coerceAtLeast(1L)
                            val seqSession = com.euthopiar.ui.player.sequential.SequentialStreamManager.getActiveSession()
                            val currentHwm = seqSession?.highWaterMark ?: 0L
                            val seqBytesDelta = (currentHwm - lastSeqHighWaterMark).coerceAtLeast(0L)
                            lastSeqHighWaterMark = currentHwm

                            val socketBytesDelta = (totalBytesLoadedCumulative - lastBytesLoaded).coerceAtLeast(0L)
                            val bytesDelta = socketBytesDelta + seqBytesDelta
                            if (bytesDelta > 0L) {
                                lastActiveDownloadTimeMs = nowMs
                            }
                            val speedBps = (bytesDelta * 1000L) / dt
                            val curBuffered = player.bufferedPosition.coerceAtLeast(0L)
                            val bufferGrowing = curBuffered > lastBufferedPositionMs

                            lastVelocityCheckTimeMs = nowMs
                            lastBytesLoaded = totalBytesLoadedCumulative
                            lastBufferedPositionMs = curBuffered

                            if (isP2p) {
                                // Healthy ramp-up rule: If p2pSpeed > 50 * 1024L || p2pBufferProgress > lastP2pBufferProgress || p2pPeers > lastPeerCount, extend grace lease by +3000L up to 40s
                                val p2pSpeed = _uiState.value.p2pDownloadSpeed
                                val p2pBuf = _uiState.value.p2pBufferProgress
                                val p2pPeers = _uiState.value.p2pPeers
                                if (p2pSpeed > 50 * 1024L || p2pBuf > lastP2pBufferProgress || p2pPeers > lastPeerCount) {
                                    currentGracePeriodMs = (currentGracePeriodMs + 3000L).coerceAtMost(maxGraceMs)
                                    android.util.Log.d("PlayerViewModel", "P2P ramp-up: speed=${p2pSpeed / 1024} KB/s, buf=$p2pBuf, peers=$p2pPeers. Extended grace to ${currentGracePeriodMs}ms (max ${maxGraceMs}ms)")
                                }
                                lastP2pBufferProgress = p2pBuf
                                lastPeerCount = p2pPeers
                            } else {
                                // At startup or sequential streaming, any sign of progress (bytes arriving or buffer growing) counts as healthy.
                                val progressing = if (isStartup || isSequentialCloud) (bytesDelta > 0L || bufferGrowing) else (speedBps > 150 * 1024L && bufferGrowing)
                                if (progressing) {
                                    currentGracePeriodMs = (currentGracePeriodMs + 3000L).coerceAtMost(maxGraceMs)
                                    android.util.Log.d("PlayerViewModel", "Velocity ramp-up: ${speedBps / 1024} KB/s (seqDelta=$seqBytesDelta), buffer growing=$bufferGrowing. Extended grace to ${currentGracePeriodMs}ms (max ${maxGraceMs}ms)")
                                }
                            }
                        }

                        if (elapsedMs > currentGracePeriodMs) {
                            val seqSession = com.euthopiar.ui.player.sequential.SequentialStreamManager.getActiveSession()
                            val isSeqActivelyGrowing = seqSession != null && !seqSession.isClosed &&
                                    ((nowMs - lastActiveDownloadTimeMs <= 3000L) || seqSession.highWaterMark > lastSeqHighWaterMark)
                            if (isSeqActivelyGrowing) {
                                bufferingStallStartTime = nowMs
                                currentGracePeriodMs = 15_000L
                                android.util.Log.d("PlayerViewModel", "Sequential stream actively downloading (hwm=${seqSession.highWaterMark}). Postponing stall watchdog.")
                            } else {
                                bufferingStallStartTime = null
                                triggerFailover("Buffering stalled")
                            }
                        }
                    }
                } else if (!_uiState.value.smartFailoverEnabled || player.playbackState == Player.STATE_READY || player.isPlaying) {
                    bufferingStallStartTime = null
                }

                // Continuous Playback 90s Unbuffered Booster & Sub-bitrate Starvation check
                if (player.isPlaying) {
                    continuousPlayTimeMs += 500L
                    if (continuousPlayTimeMs >= 90_000L) {
                        val tier = _uiState.value.selectedServer?.resolutionLabel ?: _uiState.value.selectedQuality.label
                        val normTier = com.euthopiar.core.network.BandwidthEstimator.Default.normalizeTier(tier)
                        if (boostedTiersForSession.add(normTier)) {
                            com.euthopiar.core.network.BandwidthEstimator.Default.onUnbufferedPlaybackAchieved(normTier)
                            android.util.Log.d("PlayerViewModel", "90s continuous unbuffered playback achieved. Boosted bandwidth estimate for tier: $normTier")
                        }
                    }
                }

                // Sub-bitrate Starvation (<15% bitrate for 5s triggers step-down).
                // Evaluated ONLY when player is buffering and actively trying to play (playWhenReady == true).
                val isBufferingStarvationCandidate = player.playbackState == Player.STATE_BUFFERING && player.playWhenReady
                if (isBufferingStarvationCandidate) {
                    val activeSeqSession = com.euthopiar.ui.player.sequential.SequentialStreamManager.getActiveSession()
                    val currentTotalBytes = totalBytesLoadedCumulative + (activeSeqSession?.highWaterMark ?: 0L)
                    if (activeSeqSession?.bridgeState?.value is com.euthopiar.ui.player.sequential.BridgeState.FastForwarding) {
                        starvationConsecutiveSeconds = 0
                    }
                    if (lastStarvationCheckTimeMs == 0L) {
                        lastStarvationCheckTimeMs = nowMs
                        lastStarvationBytesLoaded = currentTotalBytes
                    }
                    if (nowMs - lastStarvationCheckTimeMs >= 1000L) {
                        val dt = (nowMs - lastStarvationCheckTimeMs).coerceAtLeast(1L)
                        lastStarvationCheckTimeMs = nowMs

                        val curServer = _uiState.value.selectedServer
                        val urlLower = curServer?.streamSource?.url?.lowercase().orEmpty()
                        val isP2p = _uiState.value.isP2pStream || urlLower.startsWith("magnet:") || urlLower.contains("127.0.0.1") || urlLower.contains("localhost") || com.euthopiar.core.p2p.extractP2pStreamRequest(urlLower) != null

                        val activeTier = _uiState.value.selectedQuality.label
                        val requiredBitrate = com.euthopiar.core.network.BandwidthEstimator.Default.getRequiredBitrate(activeTier)
                        val starvationThreshold = requiredBitrate * 0.15

                        // For P2P streams: evaluate download health using native P2P engine download speed / swarm ingress
                        // rather than local HTTP socket byte delta (since 16MB pieces take time to hash-verify before flushing to loopback)
                        val throughputBps = if (isP2p) {
                            _uiState.value.p2pDownloadSpeed * 8.0
                        } else {
                            val bytesDelta = (currentTotalBytes - lastStarvationBytesLoaded).coerceAtLeast(0L)
                            (bytesDelta * 8.0 * 1000.0) / dt
                        }
                        lastStarvationBytesLoaded = currentTotalBytes

                        if (activeSeqSession?.bridgeState?.value is com.euthopiar.ui.player.sequential.BridgeState.FastForwarding) {
                            starvationConsecutiveSeconds = 0
                        } else if (throughputBps in 1.0..starvationThreshold) {
                            starvationConsecutiveSeconds++
                            if (starvationConsecutiveSeconds >= 5) {
                                starvationConsecutiveSeconds = 0
                                stepDownQualityOnStarvation()
                            }
                        } else if (throughputBps > starvationThreshold) {
                            starvationConsecutiveSeconds = 0
                        }
                    }
                } else {
                    starvationConsecutiveSeconds = 0
                    lastStarvationCheckTimeMs = 0L
                }

                // Video Black Screen Recovery: if audio is playing for > 2.5s but 0 video frames rendered on screen, fallback!
                if (_uiState.value.smartFailoverEnabled && player.isPlaying && pos > 2500L && !videoFrameRendered) {
                    val hasVideoTrack = player.currentTracks.groups.any { it.type == C.TRACK_TYPE_VIDEO }
                    val currentServer = _uiState.value.selectedServer
                    if (hasVideoTrack && currentServer != null && currentServer.id !in failedServerIds) {
                        android.util.Log.w("PlayerViewModel", "Black screen detected: audio playing at ${pos}ms but 0 video frames rendered. Switching source...")
                        failedServerIds.add(currentServer.id)
                        val non4kFallback = _uiState.value.availableServers.firstOrNull {
                            it.id !in failedServerIds &&
                                    !it.resolutionLabel.contains("2160") &&
                                    !it.resolutionLabel.contains("4k", ignoreCase = true)
                        }
                        val fallback = non4kFallback ?: _uiState.value.availableServers.firstOrNull { it.id !in failedServerIds }
                        if (fallback != null) {
                            showToast("Video stream unsupported. Switching to ${fallback.serverName} (${fallback.resolutionLabel})...")
                            selectServer(fallback, isUserExplicit = false)
                        }
                    }
                }

                val deferred = pendingDeferredSeekMs
                val elapsedNowMs = android.os.SystemClock.elapsedRealtime()
                if (elapsedNowMs - lastTimelineUpdateElapsedMs >= 250L &&
                    !_uiState.value.isScrubbing &&
                    pendingSeekTargetMs == null &&
                    (player.playbackState == Player.STATE_READY || player.isPlaying || deferred != null)
                ) {
                    lastTimelineUpdateElapsedMs = elapsedNowMs
                    val effectivePos = deferred ?: pos
                    val curState = _uiState.value
                    val resolvedDurationMs = if (player.duration > 0) {
                        player.duration
                    } else if (!curState.isLiveStream && !isCurrentLiveStream) {
                        val clusterIndex = com.euthopiar.ui.player.sequential.SequentialStreamManager.getActiveSession()?.clusterIndex
                        val sessionDurationUs = clusterIndex?.let { idx ->
                            when {
                                idx.parsedDurationUs > 0L -> idx.parsedDurationUs
                                idx.getMaxIndexedTimeUs() > 0L -> idx.getMaxIndexedTimeUs()
                                else -> 0L
                            }
                        } ?: 0L
                        val sessionDurationMs = sessionDurationUs / 1000L
                        maxOf(curState.durationMs, sessionDurationMs)
                    } else {
                        curState.durationMs
                    }
                    val effectiveBuf = if (deferred != null) _tvTimeline.value.bufferedPositionMs else player.bufferedPosition.coerceAtLeast(0L)
                    _tvTimeline.update { tl ->
                        tl.copy(
                            currentPositionMs = effectivePos,
                            bufferedPositionMs = effectiveBuf,
                            durationMs = resolvedDurationMs
                        )
                    }
                    if (!isTvTimelineSplitEnabled) {
                        _uiState.update {
                            it.copy(
                                currentPositionMs = effectivePos,
                                bufferedPositionMs = if (deferred != null) it.bufferedPositionMs else effectiveBuf,
                                durationMs = resolvedDurationMs
                            )
                        }
                    } else if (curState.durationMs != resolvedDurationMs) {
                        _uiState.update { it.copy(durationMs = resolvedDurationMs) }
                    }
                    val effectiveDur = if (player.duration > 0) player.duration else resolvedDurationMs
                    if (!_uiState.value.isLiveStream && !isCurrentLiveStream) {
                        checkAndTriggerUpNext(effectivePos, effectiveDur)
                        checkSkipIntroAndOutro(effectivePos, effectiveDur)
                    }
                }
                val subtitlePos = deferred ?: pos
                updateSubtitleForPosition(subtitlePos)

                val now = System.currentTimeMillis()
                if (now - lastProgressSaveTimestamp >= 5000L && player.isPlaying && pos > 0L && deferred == null) {
                    lastProgressSaveTimestamp = now
                    savePlaybackProgress(notifyCloud = false, triggerScrobble = false)
                }
            }
            val currentSpeed = exoPlayer?.playbackParameters?.speed ?: 1.0f
            val delayMs = when {
                _uiState.value.isScrubbing -> 100L
                activeSubtitleCues.isNotEmpty() || _uiState.value.selectedSubtitle.id != "off" -> {
                    (50L / currentSpeed.coerceAtLeast(0.25f)).toLong().coerceIn(20L, 100L)
                }
                _uiState.value.controlsVisible -> 250L
                else -> 500L
            }
            delay(delayMs)
        }
    }
}

internal fun PlayerViewModel.triggerFailover(reason: String = "Buffering stalled") {
    val currentServer = _uiState.value.selectedServer
    if (currentServer != null) {
        failedServerIds.add(currentServer.id)
    }
    val otherServers = _uiState.value.availableServers
        .filter { it.id !in failedServerIds }
        .sortedBy { if (it.healthCategory == ServerHealthCategory.UNWATCHABLE) 1 else 0 }
    if (otherServers.isNotEmpty()) {
        val fallback = otherServers.first()
        showToast("$reason. Switching to ${fallback.serverName}…")
        selectServer(fallback, isUserExplicit = false)
    } else {
        if (streamJob?.isActive == true) {
            android.util.Log.d("PlayerViewModel", "triggerFailover: No fallback available yet, but streamJob is active. Waiting for more sources...")
            _uiState.update {
                it.copy(
                    isLoading = true,
                    isBuffering = true,
                    userError = null,
                    errorMessage = null
                )
            }
        } else {
            android.util.Log.w("PlayerViewModel", "Stream source unreachable for ${currentServer?.serverName} ($reason)")
            _uiState.update {
                it.copy(
                    isLoading = false,
                    isBuffering = false,
                    userError = com.euthopiar.ui.util.UserError.SourceUnavailable,
                    errorMessage = null
                )
            }
        }
    }
}

internal fun PlayerViewModel.checkAndTriggerUpNext(pos: Long, duration: Long) {
    if (!isAutoPlayNextEnabled || isUpNextDismissed || upNextJob != null || !_uiState.value.hasNextEpisode || duration <= 0L || _uiState.value.selectedSleepTimer == SleepTimerOption.END_OF_EPISODE) return
    val remaining = duration - pos
    if (remaining in 1L..35_000L) {
        val nextEp = _uiState.value.upNextEpisode ?: getNextEpisode() ?: return
        val countdownTotal = countdownNextEpisodeSec
        _uiState.update {
            it.copy(
                showUpNextCard = true,
                upNextCountdownSeconds = countdownTotal,
                upNextTotalSeconds = countdownTotal.coerceAtLeast(1),
                upNextEpisode = nextEp
            )
        }
        upNextJob = viewModelScope.launch {
            for (sec in countdownTotal downTo 1) {
                _uiState.update { it.copy(upNextCountdownSeconds = sec) }
                delay(1000L)
            }
            _uiState.update { it.copy(showUpNextCard = false, upNextCountdownSeconds = 0) }
            upNextJob = null
            playNextEpisode()
        }
    }
}

internal fun PlayerViewModel.checkSkipIntroAndOutro(pos: Long, duration: Long) {
    if (duration <= 180_000L) return
    val ani = currentAniSkipTimestamps
    val introStart = ani?.introStartSeconds
    val introEnd = ani?.introEndSeconds
    val outroStart = ani?.outroStartSeconds

    val isIntroRange = if (introStart != null && introEnd != null) {
        val startMs = (introStart * 1000).toLong()
        val endMs = (introEnd * 1000).toLong()
        pos in (startMs - 1000L)..endMs
    } else {
        pos in 3_000L..120_000L
    }

    val outroWindowMs = (_uiState.value.skipOutroSeconds.coerceIn(10, 180) * 1000L)
    val isOutroRange = if (outroStart != null) {
        val startMs = (outroStart * 1000).toLong()
        pos >= startMs
    } else {
        (duration - pos) in 5_000L..outroWindowMs
    }

    val dynamicIntroLabel = if (introStart != null && introStart > 20.0 && pos < (introStart * 1000).toLong()) {
        "Skip Recap"
    } else {
        "Skip Intro"
    }

    if (isIntroRange && !hasPromptedSkipIntro) {
        if (isAutoSkipIntroEnabled) {
            skipIntro()
        } else if (!_uiState.value.showSkipIntro) {
            _uiState.update { it.copy(showSkipIntro = true, skipIntroLabel = dynamicIntroLabel) }
        }
    } else if (!isIntroRange && _uiState.value.showSkipIntro) {
        _uiState.update { it.copy(showSkipIntro = false) }
    }

    _uiState.update { state ->
        state.copy(showSkipOutro = isOutroRange && !hasDismissedSkipOutro)
    }
}

internal fun PlayerViewModel.dispatchScrobble(action: String, progressPercent: Float, forceAction: Boolean = false) {
    val mediaId = currentMediaId ?: return
    val profileType = com.euthopiar.data.profile.ProfileManager.getInstance(getApplication()).activeProfile.value?.type
    if (!com.euthopiar.data.sync.TrackerReconciliationPolicy.shouldSyncTrackersForProfile(profileType)) return

    val mediaKey = "${mediaId}_s${_uiState.value.seasonNumber ?: -1}_e${_uiState.value.episodeNumber ?: -1}"
    synchronized(this) {
        if (action == "start" && progressPercent < 10f && completedScrobbleKey == mediaKey) {
            completedScrobbleKey = null
        }
        if (action == "stop" && completedScrobbleKey == mediaKey) return

        val now = System.currentTimeMillis()
        if (!forceAction && action == lastScrobbleAction && mediaKey == lastScrobbleMediaKey && now - lastScrobbleTimestampMs < 15_000L) {
            return
        }
        lastScrobbleTimestampMs = now
        lastScrobbleAction = action
        lastScrobbleMediaKey = mediaKey
        if (action == "stop") {
            completedScrobbleKey = mediaKey
        }
    }

    scrobbleToTrakt(action, progressPercent)
    scrobbleToSimkl(action, progressPercent)
}

internal fun PlayerViewModel.scrobbleToTrakt(action: String, progressPercent: Float) {
    val state = _uiState.value
    val isTv = PlayerScrobbleHelper.isTvMediaForScrobble(
        currentType = currentType,
        seasonNumber = state.seasonNumber,
        episodeNumber = state.episodeNumber,
        hasEpisodes = state.availableEpisodes.isNotEmpty()
    )
    persistenceScope.launch {
        PlayerScrobbleHelper.scrobbleToTrakt(
            context = getApplication(),
            preferencesRepository = preferencesRepository,
            action = action,
            progressPercent = progressPercent,
            isTv = isTv,
            mediaTitle = state.mediaTitle,
            mediaYear = currentYear,
            seasonNumber = state.seasonNumber,
            episodeNumber = state.episodeNumber,
            episodeTitle = state.episodeTitle,
            cleanMediaId = currentMediaId,
            currentImdbId = currentImdbId
        )
    }
}

internal fun PlayerViewModel.scrobbleToSimkl(action: String, progressPercent: Float) {
    val state = _uiState.value
    val isTv = PlayerScrobbleHelper.isTvMediaForScrobble(
        currentType = currentType,
        seasonNumber = state.seasonNumber,
        episodeNumber = state.episodeNumber,
        hasEpisodes = state.availableEpisodes.isNotEmpty()
    )
    persistenceScope.launch {
        PlayerScrobbleHelper.scrobbleToSimkl(
            preferencesRepository = preferencesRepository,
            action = action,
            progressPercent = progressPercent,
            isTv = isTv,
            mediaTitle = state.mediaTitle,
            mediaYear = currentYear,
            seasonNumber = state.seasonNumber,
            episodeNumber = state.episodeNumber,
            cleanMediaId = currentMediaId,
            currentImdbId = currentImdbId
        )
    }
}
