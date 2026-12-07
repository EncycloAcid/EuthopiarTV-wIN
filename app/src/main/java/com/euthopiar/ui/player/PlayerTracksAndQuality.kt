package com.euthopiar.ui.player

import androidx.lifecycle.viewModelScope
import androidx.media3.common.C
import androidx.media3.common.Player
import androidx.media3.common.Tracks
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.common.TrackSelectionOverride
import com.euthopiar.core.model.MediaType
import com.euthopiar.core.util.CharsetNormalizer
import com.euthopiar.ui.player.subtitles.AssSubtitleParser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import okhttp3.Request

internal fun PlayerViewModel.extractExoPlayerTracks(tracks: Tracks) {
    val detectedResolutions = mutableListOf<VideoQualityOption>()
    detectedResolutions.add(VideoQualityOption("auto", "Auto (Adaptive)", isAuto = true))

    val detectedAudio = mutableListOf<AudioTrackOption>()
    detectedAudio.add(AudioTrackOption("auto", "Auto (Default)", isAuto = true))
    var currentSelectedAudio = _uiState.value.selectedAudioTrack

    val detectedSubs = mutableListOf<SubtitleOption>()

    val rawVideoTracks = mutableListOf<VideoTrackCandidate>()
    for ((groupIndex, group) in tracks.groups.withIndex()) {
        if (group.type == C.TRACK_TYPE_VIDEO) {
            for (i in 0 until group.length) {
                val format = group.getTrackFormat(i)
                val h = resolveTrackHeight(format, i)
                val bitrate = if (format.bitrate != androidx.media3.common.Format.NO_VALUE && format.bitrate > 0) format.bitrate else null
                if (h > 0 || (group.length > 1 && bitrate != null && bitrate > 0)) {
                    rawVideoTracks.add(VideoTrackCandidate(groupIndex, i, h, bitrate))
                }
            }
        }
    }
    val heightCounts = mutableMapOf<Int, Int>()
    for (cand in rawVideoTracks) {
        heightCounts[cand.height] = (heightCounts[cand.height] ?: 0) + 1
    }
    for (cand in rawVideoTracks) {
        val baseLabel = when {
            cand.height >= 2160 -> "4K (2160p)"
            cand.height >= 1440 -> "2K (1440p)"
            cand.height >= 1080 -> "1080p (Full HD)"
            cand.height >= 720 -> "720p (HD)"
            cand.height >= 480 -> "480p (SD)"
            cand.height > 0 -> "${cand.height}p"
            else -> "Adaptive"
        }
        val label = if (cand.bitrate != null && cand.bitrate > 0) {
            val mbpsStr = if (cand.bitrate >= 1_000_000) {
                String.format(java.util.Locale.US, "%.1f Mbps", cand.bitrate / 1_000_000.0)
            } else {
                "${cand.bitrate / 1000} kbps"
            }
            if (cand.height <= 0) {
                "Adaptive ($mbpsStr)"
            } else if ((heightCounts[cand.height] ?: 0) > 1) {
                "${cand.height}p ($mbpsStr)"
            } else {
                baseLabel
            }
        } else {
            baseLabel
        }
        detectedResolutions.add(
            VideoQualityOption(
                id = "video_${cand.groupIndex}_${cand.trackIndex}",
                label = label,
                height = cand.height.takeIf { it > 0 },
                bitrate = cand.bitrate,
                groupIndex = cand.groupIndex,
                trackIndex = cand.trackIndex,
                isAuto = false
            )
        )
    }

    for ((groupIndex, group) in tracks.groups.withIndex()) {
        if (group.type == C.TRACK_TYPE_AUDIO) {
            var firstPlayableIndex: Int? = null
            var currentlySelectedIndex: Int? = null
            for (i in 0 until group.length) {
                val format = group.getTrackFormat(i)
                val isSupported = group.isTrackSupported(i)
                val isSelected = group.isTrackSelected(i)
                if (isSelected) currentlySelectedIndex = i
                if (isSupported && firstPlayableIndex == null) firstPlayableIndex = i

                val lang = format.language?.takeIf { it.isNotBlank() && it != "und" }
                val labelBuilder = StringBuilder()
                if (!format.label.isNullOrBlank()) {
                    labelBuilder.append(format.label)
                } else if (lang != null) {
                    val displayLang = try {
                        java.util.Locale(lang).displayLanguage.replaceFirstChar { it.uppercase() }
                    } catch (_: Exception) {
                        lang.uppercase()
                    }
                    labelBuilder.append(displayLang)
                } else {
                    labelBuilder.append("Audio Track ${detectedAudio.size}")
                }

                val codecName = when {
                    format.sampleMimeType?.contains("eac3-joc", ignoreCase = true) == true -> "DDP Atmos"
                    format.sampleMimeType?.contains("eac3", ignoreCase = true) == true -> "DDP 5.1"
                    format.sampleMimeType?.contains("ac3", ignoreCase = true) == true -> "AC3"
                    format.sampleMimeType?.contains("true-hd", ignoreCase = true) == true -> "TrueHD Atmos"
                    format.sampleMimeType?.contains("dts", ignoreCase = true) == true -> "DTS"
                    format.sampleMimeType?.contains("mp4a", ignoreCase = true) == true || format.sampleMimeType?.contains("aac", ignoreCase = true) == true -> "AAC"
                    format.sampleMimeType?.contains("opus", ignoreCase = true) == true -> "Opus"
                    else -> null
                }

                if (format.channelCount > 0) {
                    val channels = when (format.channelCount) {
                        1 -> "Mono"
                        2 -> "Stereo"
                        6 -> "5.1 Surround"
                        8 -> "7.1 Surround"
                        else -> "${format.channelCount} Ch"
                    }
                    if (codecName != null) {
                        labelBuilder.append(" ($channels • $codecName)")
                    } else {
                        labelBuilder.append(" ($channels)")
                    }
                } else if (codecName != null) {
                    labelBuilder.append(" ($codecName)")
                }

                val optId = "audio_${groupIndex}_$i"
                val audioOpt = AudioTrackOption(
                    id = optId,
                    label = labelBuilder.toString(),
                    language = lang,
                    isoCode = lang ?: "und",
                    displayName = labelBuilder.toString(),
                    isSelected = isSelected,
                    trackIndex = i,
                    groupIndex = groupIndex,
                    isAuto = false
                )
                detectedAudio.add(audioOpt)
                if (isSelected && _uiState.value.selectedAudioTrack.isAuto) {
                    currentSelectedAudio = audioOpt
                }
            }

            // Auto-fallback: if the current selected track is not supported (silent/TrueHD), switch to a playable track!
            if (currentlySelectedIndex != null && !group.isTrackSupported(currentlySelectedIndex) && firstPlayableIndex != null) {
                val targetOpt = detectedAudio.firstOrNull { it.trackIndex == firstPlayableIndex && it.groupIndex == groupIndex }
                if (targetOpt != null) {
                    selectAudioTrack(targetOpt)
                }
            }
        } else if (group.type == C.TRACK_TYPE_TEXT) {
            for (i in 0 until group.length) {
                val format = group.getTrackFormat(i)
                val lang = format.language?.takeIf { it.isNotBlank() && it != "und" }
                val label = format.label ?: lang?.let {
                    try {
                        java.util.Locale(it).displayLanguage.replaceFirstChar { c -> c.uppercase() }
                    } catch (_: Exception) {
                        it.uppercase()
                    }
                } ?: "Track ${detectedSubs.size + 1}"

                val subOpt = SubtitleOption(
                    id = "embedded_${groupIndex}_$i",
                    label = "$label (Embedded)",
                    language = lang,
                    url = null
                )
                detectedSubs.add(subOpt)
            }
        }
    }

    rebuildUnifiedQualityOptions(tracks)

    if (detectedAudio.size > 1) {
        val prefLang = userPreferredAudioLanguage
        val preferredTrack = if (prefLang != null) {
            detectedAudio.firstOrNull { opt ->
                !opt.isAuto && (
                    opt.language?.equals(prefLang, ignoreCase = true) == true ||
                    opt.isoCode.equals(prefLang, ignoreCase = true)
                )
            }
        } else null

        val activeSelected = preferredTrack ?: _uiState.value.selectedAudioTrack
        val effectiveSelected = if (activeSelected.id in detectedAudio.map { a -> a.id }) {
            activeSelected
        } else {
            detectedAudio.first()
        }
        if (preferredTrack != null && !effectiveSelected.isAuto) {
            selectAudioTrack(effectiveSelected)
        }
        _uiState.update {
            it.copy(
                availableAudioTracks = detectedAudio.map { opt ->
                    opt.copy(isSelected = opt.id == effectiveSelected.id)
                },
                selectedAudioTrack = effectiveSelected
            )
        }
    }

    if (detectedSubs.isNotEmpty()) {
        _uiState.update { state ->
            val existing = state.availableSubtitles
            val merged = (existing + detectedSubs).distinctBy { it.label }
            state.copy(availableSubtitles = merged)
        }
    }

    // Video track validation: ensure at least one video track is selected if video tracks exist
    val videoGroups = tracks.groups.filter { it.type == C.TRACK_TYPE_VIDEO }
    if (videoGroups.isNotEmpty()) {
        val hasSelectedVideo = videoGroups.any { group ->
            (0 until group.length).any { group.isTrackSelected(it) }
        }
        if (!hasSelectedVideo) {
            android.util.Log.w("PlayerViewModel", "No video track selected in video group! Attempting force-selection of playable track...")
            var forceSelected = false
            // Prioritize supported non-Dolby-Vision tracks first for devices that cannot decode Dolby Vision
            for (group in videoGroups) {
                for (i in 0 until group.length) {
                    if (group.isTrackSupported(i)) {
                        val fmt = group.getTrackFormat(i)
                        if (!PlayerStreamHelpers.isDolbyVisionFormat(fmt)) {
                            val mime = fmt.sampleMimeType.orEmpty()
                            android.util.Log.i("PlayerViewModel", "Force-selecting supported non-DV video track at index $i ($mime)")
                            exoPlayer?.trackSelectionParameters = exoPlayer?.trackSelectionParameters?.buildUpon()
                                ?.setOverrideForType(
                                    androidx.media3.common.TrackSelectionOverride(group.mediaTrackGroup, listOf(i))
                                )
                                ?.build() ?: break
                            forceSelected = true
                            break
                        }
                    }
                }
                if (forceSelected) break
            }
            if (!forceSelected) {
                for (group in videoGroups) {
                    for (i in 0 until group.length) {
                        if (group.isTrackSupported(i)) {
                            android.util.Log.i("PlayerViewModel", "Force-selecting supported video track at index $i")
                            exoPlayer?.trackSelectionParameters = exoPlayer?.trackSelectionParameters?.buildUpon()
                                ?.setOverrideForType(
                                    androidx.media3.common.TrackSelectionOverride(group.mediaTrackGroup, listOf(i))
                                )
                                ?.build() ?: break
                            forceSelected = true
                            break
                        }
                    }
                    if (forceSelected) break
                }
            }
            if (_uiState.value.smartFailoverEnabled && !forceSelected && !userExplicitServerSelection) {
                // All video tracks in this source are unsupported by device decoder. Gracefully fallback!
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
                    showToast("Switching to compatible video stream (${fallback.resolutionLabel})...")
                    selectServer(fallback)
                }
            }
        }
    }
    updateMediaFormatInfo()
}

internal fun PlayerViewModel.updateMediaFormatInfoImpl() {
    val isMain = android.os.Looper.myLooper() == android.os.Looper.getMainLooper()
    val player = if (isMain) exoPlayer else null
    val vFormat = if (isMain) {
        runCatching { player?.videoFormat }.getOrNull()?.also { lastReportedVideoFormat = it } ?: lastReportedVideoFormat
    } else {
        lastReportedVideoFormat
    }
    val aFormat = if (isMain) {
        runCatching { player?.audioFormat }.getOrNull()?.also { lastReportedAudioFormat = it } ?: lastReportedAudioFormat
    } else {
        lastReportedAudioFormat
    }
    val info = PlayerStreamHelpers.computeMediaFormatInfo(
        vFormat = vFormat,
        aFormat = aFormat,
        selectedServer = _uiState.value.selectedServer,
        selectedQualityHeight = _uiState.value.selectedQuality.height,
        selectedAudioLabel = _uiState.value.selectedAudioTrack.label
    )
    _uiState.update { it.copy(mediaFormatInfo = info) }
}

internal fun PlayerViewModel.probeServerLatency(option: ServerSourceOption) {
    val url = option.streamSource.url
    if (url.startsWith("file://") || url.startsWith("content://") || option.id == "offline_cache") {
        updateServerLatency(option.id, 0L, ServerHealthCategory.EXCELLENT)
        return
    }

    viewModelScope.launch(Dispatchers.IO) {
        val cached = probedLatencies[url]
        if (cached != null) {
            withContext(Dispatchers.Main.immediate) {
                updateServerLatency(option.id, cached.first, cached.second)
            }
            return@launch
        }

        probeSemaphore.withPermit {
            val cachedAgain = probedLatencies[url]
            if (cachedAgain != null) {
                withContext(Dispatchers.Main.immediate) {
                    updateServerLatency(option.id, cachedAgain.first, cachedAgain.second)
                }
                return@withPermit
            }

            val result = PlayerStreamHelpers.measureUrlLatency(
                streamingHttpClient = streamingHttpClient,
                url = url,
                headers = option.streamSource.headers,
                seeders = option.seeders ?: option.streamSource.seeders,
                isTorrent = option.isTorrent,
                infoHash = option.streamSource.infoHash,
                isLive = isCurrentLiveStream || currentType == MediaType.LIVE_TV
            )
            probedLatencies[url] = result
            withContext(Dispatchers.Main.immediate) {
                updateServerLatency(option.id, result.first, result.second)
            }
        }
    }
}

internal fun PlayerViewModel.probeAllPendingServersImpl() {
    val servers = _uiState.value.availableServers
    servers.forEach { option ->
        val url = option.streamSource.url
        if (!url.startsWith("file://") && !url.startsWith("content://") && option.id != "offline_cache" && probedLatencies[url] == null) {
            probeServerLatency(option)
        }
    }
}

internal fun PlayerViewModel.observeP2pEngineState() {
    p2pStateJob?.cancel()
    p2pStateJob = viewModelScope.launch {
        com.euthopiar.core.p2p.P2pStreamingEngine.state.collect { st ->
            when (st) {
                is com.euthopiar.core.p2p.P2pStreamingState.Streaming -> {
                    val phase = when {
                        st.peers == 0 && st.seeds == 0 -> "Searching DHT & trackers for peers..."
                        st.bufferProgress < 0.05f && st.downloadSpeed <= 0L -> "Retrieving torrent metadata..."
                        _uiState.value.isBuffering && _uiState.value.currentPositionMs == 0L && st.bufferProgress < 0.05f ->
                            if (st.seeds > 0) "Preparing stream index (${st.seeds} seeds)..." else "Preparing stream index..."
                        else -> "Pre-buffering video pieces · ${(st.bufferProgress * 100).toInt()}%"
                    }
                    _uiState.update {
                        it.copy(
                            isP2pStream = true,
                            p2pPeers = st.peers,
                            p2pSeeds = st.seeds,
                            p2pDownloadSpeed = st.downloadSpeed,
                            p2pBufferProgress = st.bufferProgress,
                            p2pPhaseLabel = phase
                        )
                    }
                }
                is com.euthopiar.core.p2p.P2pStreamingState.Connecting -> {
                    val phase = when {
                        st.peers == 0 && st.seeds == 0 -> "Searching DHT & trackers for peers..."
                        else -> "Retrieving torrent metadata..."
                    }
                    _uiState.update {
                        it.copy(
                            isP2pStream = true,
                            p2pPeers = st.peers,
                            p2pSeeds = st.seeds,
                            p2pDownloadSpeed = st.downloadSpeed,
                            p2pBufferProgress = 0f,
                            p2pPhaseLabel = phase
                        )
                    }
                }
                is com.euthopiar.core.p2p.P2pStreamingState.Error -> {
                    val err = st.message.ifBlank { "P2P streaming session error" }
                    showToast(err)
                    _uiState.update { it.copy(isLoading = false, isBuffering = false, errorMessage = err) }
                }
                is com.euthopiar.core.p2p.P2pStreamingState.Idle -> {
                    _uiState.update { it.copy(isP2pStream = false, p2pPhaseLabel = null) }
                }
            }
        }
    }
}

internal fun PlayerViewModel.updateServerLatency(optionId: String, latencyMs: Long, category: ServerHealthCategory) {
    _uiState.update { state ->
        val updatedServers = state.availableServers.map { s ->
            if (s.id == optionId) s.copy(latencyMs = latencyMs, healthCategory = category) else s
        }
        val isSelectedMatch = state.selectedServer?.id == optionId
        val updatedSelected = if (isSelectedMatch) {
            state.selectedServer?.copy(latencyMs = latencyMs, healthCategory = category)
        } else state.selectedServer

        val updatedQualities = if (isSelectedMatch) {
            state.availableQualities.map { q ->
                q.copy(latencyMs = latencyMs, healthCategory = category)
            }
        } else state.availableQualities

        val updatedSelectedQuality = if (isSelectedMatch) {
            state.selectedQuality.copy(latencyMs = latencyMs, healthCategory = category)
        } else state.selectedQuality

        state.copy(
            availableServers = updatedServers,
            selectedServer = updatedSelected,
            availableQualities = updatedQualities,
            selectedQuality = updatedSelectedQuality
        )
    }
    val prePlayState = _uiState.value
    if (!prePlayState.isPrePlaySourceSelectionActive) {
        rebuildUnifiedQualityOptions()
    } else if (prePlayState.prePlayElapsedSeconds in 5..12 &&
        !prePlayState.isPrePlayBestServerLocked
    ) {
        refreshPrePlayBestCandidate()
    }
}

internal fun PlayerViewModel.isPrimeCandidateImpl(option: ServerSourceOption, hasDebrid: Boolean, prefHeight: Int): Boolean {
    val src = option.streamSource
    if (!src.isOfficialProvider && src.matchScore < 0.80) return false
    if (src.matchScore < 0.75) return false
    val url = src.url.lowercase()
    val isTorrent = src.infoHash != null || url.startsWith("magnet:") || url.startsWith("torrent:") || url.startsWith("torrent://") || com.euthopiar.core.p2p.extractP2pStreamRequest(src.url, src.infoHash) != null
    if (isTorrent && !hasDebrid) {
        val seeders = src.seeders ?: option.seeders ?: 0
        val isPrimary = _uiState.value.availableServers.firstOrNull()?.id == option.id
        if (seeders < 3 && !isPrimary) return false
    }
    val h = parseResolutionHeight(option.resolutionLabel.ifBlank { src.quality })
    val matchesPreferred = when {
        h <= 0 -> false
        prefHeight >= 2160 -> h >= 2160
        else -> h == prefHeight
    }
    if (!matchesPreferred) return false
    val combinedText = "${option.serverName} ${option.label}".lowercase()
    if (combinedText.contains("remux")) {
        val sizeGb = parseSizeToGb(option.label) ?: parseSizeToGb(option.serverName) ?: 0.0
        if (sizeGb > 20.0 || sizeGb == 0.0) return false
    }
    val probed = probedLatencies[src.url]
    if (probed != null && probed.second == ServerHealthCategory.UNWATCHABLE) return false
    return true
}

internal fun PlayerViewModel.rebuildUnifiedQualityOptionsImpl(
    currentTracks: Tracks?
) {
    val activeServer = _uiState.value.selectedServer
    val availableServers = _uiState.value.availableServers
    val exoTracks = mutableListOf<VideoTrackCandidate>()

    if (currentTracks != null) {
        for ((groupIndex, group) in currentTracks.groups.withIndex()) {
            if (group.type == C.TRACK_TYPE_VIDEO) {
                for (i in 0 until group.length) {
                    val format = group.getTrackFormat(i)
                    val h = resolveTrackHeight(format, i)
                    val bitrate = if (format.bitrate != androidx.media3.common.Format.NO_VALUE && format.bitrate > 0) format.bitrate else null
                    if (h > 0 || (group.length > 1 && bitrate != null && bitrate > 0)) {
                        exoTracks.add(VideoTrackCandidate(groupIndex, i, h, bitrate))
                    }
                }
            }
        }
    }
    exoTracks.sortWith(compareByDescending<VideoTrackCandidate> { it.height }.thenByDescending { it.bitrate ?: 0 })

    val resultQualities = mutableListOf<VideoQualityOption>()

    val source = activeServer?.streamSource
    val isHlsOrDash = source?.isM3u8 == true ||
        source?.container in listOf(
            com.euthopiar.core.model.StreamContainer.HLS,
            com.euthopiar.core.model.StreamContainer.DASH
        )
    val hasDiscoveredTracks = currentTracks != null && exoTracks.isNotEmpty()
    val isAdaptiveStream = when {
        exoTracks.size > 1 -> true
        source?.isAdaptive == false -> false
        hasDiscoveredTracks && exoTracks.size <= 1 -> false
        isHlsOrDash && source?.isAdaptive == true -> true
        else -> false
    }

    if (isAdaptiveStream) {
        // Adaptive multi-rendition stream (HLS / DASH)
        resultQualities.add(
            VideoQualityOption(
                id = "auto",
                label = "Auto (Adaptive)",
                height = null,
                bitrate = null,
                groupIndex = -1,
                trackIndex = -1,
                isAuto = true,
                latencyMs = activeServer?.latencyMs,
                healthCategory = activeServer?.healthCategory
            )
        )
        val heightCounts = mutableMapOf<Int, Int>()
        for (cand in exoTracks) {
            heightCounts[cand.height] = (heightCounts[cand.height] ?: 0) + 1
        }
        for (cand in exoTracks) {
            val baseLabel = if (cand.height > 0) labelForHeight(cand.height) else "Adaptive"
            val label = if (cand.bitrate != null && cand.bitrate > 0) {
                val mbpsStr = if (cand.bitrate >= 1_000_000) {
                    String.format(java.util.Locale.US, "%.1f Mbps", cand.bitrate / 1_000_000.0)
                } else {
                    "${cand.bitrate / 1000} kbps"
                }
                if (cand.height <= 0) {
                    "Adaptive ($mbpsStr)"
                } else if ((heightCounts[cand.height] ?: 0) > 1) {
                    "${cand.height}p ($mbpsStr)"
                } else {
                    baseLabel
                }
            } else {
                baseLabel
            }
            resultQualities.add(
                VideoQualityOption(
                    id = "video_${cand.groupIndex}_${cand.trackIndex}",
                    label = label,
                    height = cand.height.takeIf { it > 0 },
                    bitrate = cand.bitrate,
                    groupIndex = cand.groupIndex,
                    trackIndex = cand.trackIndex,
                    isAuto = false,
                    isServerSwitch = false,
                    latencyMs = activeServer?.latencyMs,
                    healthCategory = activeServer?.healthCategory
                )
            )
        }
    } else {
        // Single-resolution direct / debrid / P2P / single-variant HLS stream
        val single = exoTracks.firstOrNull()
        val activeHeight = single?.height?.takeIf { it > 0 } ?: parseResolutionHeight(
            activeServer?.resolutionLabel.orEmpty().ifBlank { activeServer?.streamSource?.quality.orEmpty() }
        )

        val activeBaseName = activeServer?.serverName?.substringBefore("•")?.trim().orEmpty()
        val activeAddon = activeServer?.streamSource?.addonName ?: activeServer?.streamSource?.addonId ?: currentProvider
        val healthyServers = availableServers.filter { s ->
            s.id !in failedServerIds &&
            s.healthCategory != ServerHealthCategory.UNWATCHABLE &&
            s.id != activeServer?.id &&
            activeBaseName.isNotBlank() &&
            s.serverName.substringBefore("•").trim().equals(activeBaseName, ignoreCase = true) &&
            (s.streamSource.addonName?.equals(activeAddon, ignoreCase = true) == true ||
             (s.streamSource.addonId != null && s.streamSource.addonId.equals(activeAddon, ignoreCase = true)))
        }

        val otherTiers = healthyServers.groupBy {
            parseResolutionHeight(it.resolutionLabel.ifBlank { it.streamSource.quality })
        }.filter { (tierHeight, _) ->
            tierHeight > 0 && tierHeight != activeHeight
        }

        val isFixedSingleVariant = activeHeight > 0 && otherTiers.isEmpty()
        resultQualities.add(
            VideoQualityOption(
                id = "auto",
                label = if (isFixedSingleVariant) labelForHeight(activeHeight) else "Auto (Recommended)",
                height = if (isFixedSingleVariant) activeHeight else null,
                bitrate = if (isFixedSingleVariant) single?.bitrate else null,
                groupIndex = -1,
                trackIndex = -1,
                isAuto = true,
                latencyMs = activeServer?.latencyMs,
                healthCategory = activeServer?.healthCategory
            )
        )

        if (activeHeight > 0 && !isFixedSingleVariant) {
            resultQualities.add(
                VideoQualityOption(
                    id = single?.let { "video_${it.groupIndex}_${it.trackIndex}" } ?: "current_res_$activeHeight",
                    label = "${labelForHeight(activeHeight)} (Current)",
                    height = activeHeight,
                    bitrate = single?.bitrate,
                    groupIndex = single?.groupIndex ?: -1,
                    trackIndex = single?.trackIndex ?: -1,
                    isAuto = false,
                    linkedServerId = activeServer?.id,
                    isServerSwitch = false,
                    latencyMs = activeServer?.latencyMs,
                    healthCategory = activeServer?.healthCategory
                )
            )
        }

        for ((tierHeight, tierServers) in otherTiers) {
            val bestServer = tierServers.maxWithOrNull(
                compareBy<ServerSourceOption> {
                    when (it.healthCategory) {
                        ServerHealthCategory.EXCELLENT -> 3
                        ServerHealthCategory.AVERAGE -> 2
                        null -> 1
                        ServerHealthCategory.POOR -> 0
                        else -> -1
                    }
                }
                .thenBy { it.streamSource.matchScore }
                .thenBy { it.streamSource.seeders ?: 0 }
            )
            if (bestServer != null) {
                resultQualities.add(
                    VideoQualityOption(
                        id = "server_res_$tierHeight",
                        label = "${labelForHeight(tierHeight)} · ${bestServer.serverName}",
                        height = tierHeight,
                        linkedServerId = bestServer.id,
                        isServerSwitch = true,
                        latencyMs = bestServer.latencyMs,
                        healthCategory = bestServer.healthCategory
                    )
                )
            }
        }
    }

    val autoOpt = resultQualities.firstOrNull { it.id == "auto" }
    val nonAuto = resultQualities.filter { it.id != "auto" }.sortedWith(
        compareByDescending<VideoQualityOption> { it.height ?: 0 }.thenByDescending { it.bitrate ?: 0 }
    )
    val finalQualities = if (autoOpt != null) listOf(autoOpt) + nonAuto else nonAuto

    _uiState.update { state ->
        val prevSelected = state.selectedQuality
        val updatedSelected = when {
            prevSelected.id == "auto" -> autoOpt ?: prevSelected
            finalQualities.any { it.id == prevSelected.id } -> {
                finalQualities.first { it.id == prevSelected.id }
            }
            prevSelected.linkedServerId != null && prevSelected.linkedServerId == activeServer?.id -> {
                finalQualities.firstOrNull { it.linkedServerId == activeServer.id } ?: prevSelected
            }
            prevSelected.height != null -> {
                finalQualities.firstOrNull { it.height == prevSelected.height } ?: prevSelected
            }
            else -> autoOpt ?: finalQualities.firstOrNull() ?: prevSelected
        }
        state.copy(
            availableQualities = finalQualities,
            selectedQuality = updatedSelected
        )
    }
}

internal fun PlayerViewModel.selectServerImpl(serverOption: ServerSourceOption, isUserExplicit: Boolean) {
    sourcePrepJob?.cancel()
    sourcePrepJob = null
    fastStartJob?.cancel()
    fastStartJob = null
    bufferingStallStartTime = null
    transientIoRetryCount = 0
    userExplicitServerSelection = isUserExplicit
    if (isUserExplicit) {
        hasStartedPlayback = true
    }
    failedServerIds.remove(serverOption.id)
    failedAudioTrackIds.clear()

    val currentPos = (pendingDeferredSeekMs ?: exoPlayer?.currentPosition?.takeIf { it > 0L } ?: _uiState.value.currentPositionMs).coerceAtLeast(0L)

    // 1. Immediately stop playback & clear media items to prevent old audio/video bleed
    exoPlayer?.stop()
    exoPlayer?.clearMediaItems()

    // 2. Stop P2P streaming and release SequentialStreamManager active session
    try {
        com.euthopiar.core.network.PlayerPlaybackNetworking.cancelLoopbackPlaybackCalls()
    } catch (_: Throwable) {}
    val isTargetP2p = serverOption.isTorrent
    try {
        // Evict torrent when switching away from P2P to a CDN/HLS stream to eliminate background swarm downloading
        com.euthopiar.core.p2p.P2pStreamingEngine.stopStream(evictTorrent = !isTargetP2p)
    } catch (_: Throwable) {}
    p2pStateJob?.cancel()
    p2pStateJob = null
    com.euthopiar.ui.player.sequential.SequentialStreamManager.releaseActiveSession()

    if (isUserExplicit && serverOption.resolutionLabel.isNotBlank() && !serverOption.resolutionLabel.contains("Auto", ignoreCase = true)) {
        val estimated = com.euthopiar.core.network.BandwidthEstimator.Default.getEstimatedBandwidthBps(getApplication())
        val conflict = com.euthopiar.core.network.BandwidthEstimator.Default.checkQualityConflict(serverOption.resolutionLabel, estimated)
        if (conflict != null) {
            pendingServerOption = serverOption
            _uiState.update { it.copy(qualityConflictNotice = conflict) }
            return
        }
    }

    val nonAdaptiveHeight = if (serverOption.streamSource.isAdaptive == false) {
        parseResolutionHeight(serverOption.resolutionLabel.ifBlank { serverOption.streamSource.quality }).takeIf { it > 0 }
    } else null
    val defaultAutoQuality = VideoQualityOption(
        id = "auto",
        label = nonAdaptiveHeight?.let { labelForHeight(it) } ?: "Auto (Adaptive)",
        height = nonAdaptiveHeight,
        isAuto = true,
        latencyMs = serverOption.latencyMs,
        healthCategory = serverOption.healthCategory
    )
    _uiState.update { state ->
        val updatedQualities = state.availableQualities.map { q ->
            q.copy(latencyMs = serverOption.latencyMs, healthCategory = serverOption.healthCategory)
        }
        val keepQuality = state.selectedQuality.takeIf { it.linkedServerId == serverOption.id }
        state.copy(
            selectedServer = serverOption,
            availableQualities = updatedQualities,
            selectedQuality = keepQuality ?: defaultAutoQuality,
            userError = null,
            errorMessage = null
        )
    }
    rebuildUnifiedQualityOptions()
    playStreamSource(
        source = serverOption.streamSource,
        subtitles = streamResult?.subtitles ?: emptyList(),
        seekToPosition = currentPos
    )
    updateMediaFormatInfo()
    if (!isUserExplicit) {
        _uiState.update {
            it.copy(
                failoverNotice = FailoverNotice(
                    serverName = serverOption.serverName,
                    resolutionLabel = serverOption.resolutionLabel.ifBlank { "Auto" }
                )
            )
        }
    } else {
        showToast("Switched to ${serverOption.serverName}")
    }
}

internal fun PlayerViewModel.isCloudStreamSourceImpl(option: ServerSourceOption): Boolean {
    val url = option.streamSource.url.trim()
    val urlLower = url.lowercase(java.util.Locale.US)
    if (com.euthopiar.ui.player.sequential.SequentialStreamManager.isKnownSequentialCloudHost(url)) return true
    if (com.euthopiar.ui.player.sequential.SequentialStreamManager.isSequentialStream(
            url = url,
            container = option.streamSource.container,
            responseHeaders = option.streamSource.responseHeaders,
            isLive = option.streamSource.isLive
        )
    ) return true
    val cloudHostTokens = listOf(
        "hubcloud", "vcloud", "fastcloud", "driveseed", "gdflix", "gdtot",
        "filepress", "pixeldrain", "gofile", "r2.dev", "cloudflarestorage",
        "drive.google", "googleusercontent", "workers.dev", "video-seed",
        "cdn.video-gen", "gpdl.", "fast-dl"
    )
    if (cloudHostTokens.any { urlLower.contains(it) }) return true
    val labelLower = "${option.serverName} ${option.streamSource.serverName} ${option.label}".lowercase(java.util.Locale.US)
    val cloudLabelTokens = listOf(
        "cloud stream", "fast cloud", "hubcloud", "gdflix", "gofile",
        "pixeldrain", "driveseed", "filepress"
    )
    return cloudLabelTokens.any { labelLower.contains(it) } ||
        Regex("""\bfsl\b""", RegexOption.IGNORE_CASE).containsMatchIn(labelLower)
}

internal fun PlayerViewModel.isTorrentStreamSourceImpl(option: ServerSourceOption): Boolean {
    val url = option.streamSource.url.trim()
    val urlLower = url.lowercase(java.util.Locale.US)
    return option.isTorrent ||
        !option.streamSource.infoHash.isNullOrBlank() ||
        urlLower.startsWith("magnet:") ||
        urlLower.startsWith("torrent:") ||
        urlLower.startsWith("torrent://") ||
        com.euthopiar.core.p2p.extractP2pStreamRequest(url, option.streamSource.infoHash) != null ||
        (option.seeders ?: option.streamSource.seeders ?: 0) > 0
}

internal fun PlayerViewModel.isEligibleForBestMatchAutoPlayImpl(option: ServerSourceOption): Boolean {
    if (option.id in failedServerIds) return false
    if (option.healthCategory == ServerHealthCategory.UNWATCHABLE) return false
    if (isCloudStreamSource(option)) return false
    if (isTorrentStreamSource(option)) return false
    return true
}

internal fun PlayerViewModel.computeBestAutoPlayCandidateImpl(
    servers: List<ServerSourceOption>,
    hasDebrid: Boolean,
    prefHeight: Int
): ServerSourceOption? {
    val eligible = servers.filter { isEligibleForBestMatchAutoPlay(it) }
    if (eligible.isEmpty()) return null
    return eligible.maxWithOrNull(
        compareBy<ServerSourceOption> { opt ->
            val m = opt.streamSource.matchScore
            when {
                m >= 0.80 -> 2
                m >= 0.65 -> 1
                else -> 0
            }
        }.thenBy { opt ->
            val base = scoreServerForInitialAutoPlay(opt, hasDebrid, prefHeight)
            val latencyPenalty = (opt.latencyMs?.takeIf { it > 0L } ?: 450L).coerceIn(1L, 1200L) / 8.0
            base - latencyPenalty
        }.thenBy { opt ->
            opt.streamSource.matchScore
        }
    )
}

internal fun PlayerViewModel.refreshPrePlayBestCandidateImpl(hasDebrid: Boolean) {
    val state = _uiState.value
    if (!state.isPrePlaySourceSelectionActive || state.isPrePlayBestServerLocked) return
    val best = computeBestAutoPlayCandidate(state.availableServers, hasDebrid, sortPrefHeight)
    if (best != state.prePlayBestServer) {
        _uiState.update { cur ->
            if (!cur.isPrePlayBestServerLocked) cur.copy(prePlayBestServer = best) else cur
        }
    }
}

internal fun PlayerViewModel.startPrePlayAutoPlayCoordinator() {
    prePlayTimerJob?.cancel()
    prePlayTimerJob = viewModelScope.launch {
        val startElapsedMs = android.os.SystemClock.elapsedRealtime()
        var nextTickSecond = 1
        while (isActive && nextTickSecond <= 15) {
            val targetMs = startElapsedMs + nextTickSecond * 1000L
            val sleepMs = (targetMs - android.os.SystemClock.elapsedRealtime()).coerceAtLeast(10L)
            delay(sleepMs)
            if (!isActive) break

            val state = _uiState.value
            if (!state.isPrePlaySourceSelectionActive) break

            val elapsed = nextTickSecond
            val remaining = (15 - elapsed).coerceAtLeast(0)
            val shouldEvaluateBest = elapsed >= 5 && !state.isPrePlayBestServerLocked
            val evaluatedBest = if (shouldEvaluateBest) {
                computeBestAutoPlayCandidate(state.availableServers, isUserDebridActive(), sortPrefHeight)
            } else {
                state.prePlayBestServer
            }
            val lockNow = state.isPrePlayBestServerLocked || (elapsed >= 13 && evaluatedBest != null)

            _uiState.update { cur ->
                if (!cur.isPrePlaySourceSelectionActive) {
                    cur
                } else {
                    cur.copy(
                        prePlayElapsedSeconds = elapsed,
                        prePlayCountdownRemainingSeconds = remaining,
                        prePlayBestServer = evaluatedBest ?: cur.prePlayBestServer,
                        isPrePlayBestServerLocked = lockNow
                    )
                }
            }

            if (elapsed >= 15) {
                val latest = _uiState.value
                if (latest.isPrePlaySourceSelectionActive && !latest.isPrePlayAutoPlayPaused) {
                    val target = latest.prePlayBestServer
                        ?: computeBestAutoPlayCandidate(latest.availableServers, isUserDebridActive(), sortPrefHeight)
                    if (target != null) {
                        withContext(Dispatchers.Main) {
                            confirmPrePlayServerSelection(target)
                        }
                    } else {
                        _uiState.update { it.copy(isPrePlayAutoPlayPaused = true) }
                    }
                }
                break
            }
            nextTickSecond++
        }
    }
}

internal fun PlayerViewModel.pausePrePlayAutoPlayImpl() {
    prePlayTimerJob?.cancel()
    prePlayTimerJob = null
    if (!_uiState.value.isPrePlayAutoPlayPaused) {
        _uiState.update { it.copy(isPrePlayAutoPlayPaused = true) }
    }
}

internal fun PlayerViewModel.confirmPrePlayServerSelectionImpl(server: ServerSourceOption) {
    if (!isConfirmingPrePlaySelection.compareAndSet(false, true)) return
    prePlayTimerJob?.cancel()
    prePlayTimerJob = null
    fastStartJob?.cancel()
    fastStartJob = null
    sourcePrepJob?.cancel()
    sourcePrepJob = null
    bufferingStallStartTime = null
    transientIoRetryCount = 0
    userExplicitServerSelection = true
    hasStartedPlayback = true
    playbackStartTimestampMs = System.currentTimeMillis()
    failedServerIds.remove(server.id)
    failedAudioTrackIds.clear()

    val state = _uiState.value
    val player = exoPlayer
    val samePlayingServer = state.selectedServer?.id == server.id &&
        player != null &&
        player.playbackState == Player.STATE_READY &&
        state.currentPositionMs > 0L

    if (samePlayingServer) {
        _uiState.update {
            it.copy(
                isPrePlaySourceSelectionActive = false,
                isLoading = false,
                userError = null,
                errorMessage = null
            )
        }
        player?.play()
        resetAutoHideTimer()
        return
    }

    val resumePos = (pendingDeferredSeekMs
        ?: player?.currentPosition?.takeIf { it > 0L }
        ?: state.currentPositionMs.takeIf { it > 0L }
        ?: pendingInitialResumePosition)?.coerceAtLeast(0L)

    exoPlayer?.stop()
    exoPlayer?.clearMediaItems()
    try {
        com.euthopiar.core.network.PlayerPlaybackNetworking.cancelLoopbackPlaybackCalls()
    } catch (_: Throwable) {}
    val isTargetP2p = server.isTorrent
    try {
        com.euthopiar.core.p2p.P2pStreamingEngine.stopStream(evictTorrent = !isTargetP2p)
    } catch (_: Throwable) {}
    p2pStateJob?.cancel()
    p2pStateJob = null
    com.euthopiar.ui.player.sequential.SequentialStreamManager.releaseActiveSession()

    val nonAdaptiveHeight = if (server.streamSource.isAdaptive == false) {
        parseResolutionHeight(server.resolutionLabel.ifBlank { server.streamSource.quality }).takeIf { it > 0 }
    } else null
    val defaultAutoQuality = VideoQualityOption(
        id = "auto",
        label = nonAdaptiveHeight?.let { labelForHeight(it) } ?: "Auto (Adaptive)",
        height = nonAdaptiveHeight,
        isAuto = true,
        latencyMs = server.latencyMs,
        healthCategory = server.healthCategory
    )

    _uiState.update { cur ->
        val updatedQualities = cur.availableQualities.map { q ->
            q.copy(latencyMs = server.latencyMs, healthCategory = server.healthCategory)
        }
        cur.copy(
            isPrePlaySourceSelectionActive = false,
            isLoading = true,
            isBuffering = true,
            hasRenderedFirstFrame = false,
            selectedServer = server,
            availableQualities = updatedQualities,
            selectedQuality = defaultAutoQuality,
            userError = null,
            errorMessage = null
        )
    }
    rebuildUnifiedQualityOptions()
    val initialResumeForNotice = pendingInitialResumePosition?.takeIf { it > 5000L && state.currentPositionMs == 0L }
    pendingInitialResumePosition = null

    playStreamSource(
        source = server.streamSource,
        subtitles = streamResult?.subtitles ?: emptyList(),
        seekToPosition = resumePos?.takeIf { it > 0L }
    )
    if (initialResumeForNotice != null) {
        _uiState.update { it.copy(resumeNotice = "Resumed from ${formatTimecode(initialResumeForNotice)}") }
        resumeDismissJob?.cancel()
        resumeDismissJob = viewModelScope.launch {
            delay(5500L)
            _uiState.update { it.copy(resumeNotice = null) }
        }
    }
    updateMediaFormatInfo()
    if (isExternalSubtitlesEnabled && (streamResult?.subtitles?.isEmpty() != false)) {
        viewModelScope.launch(Dispatchers.IO) {
            autoFetchExternalSubtitlesIfNeeded(_uiState.value.mediaTitle.ifBlank { currentMediaId.orEmpty() }, _uiState.value.seasonNumber, _uiState.value.episodeNumber)
        }
    }
}

internal fun PlayerViewModel.openPrePlaySourceSelectorFromPlayerImpl() {
    isConfirmingPrePlaySelection.set(false)
    prePlayTimerJob?.cancel()
    prePlayTimerJob = null
    sourcePrepJob?.cancel()
    sourcePrepJob = null
    fastStartJob?.cancel()
    fastStartJob = null
    exoPlayer?.pause()
    probeAllPendingServers()
    _uiState.update {
        it.copy(
            isPrePlaySourceSelectionActive = true,
            isPrePlayAutoPlayPaused = true,
            isLoading = false,
            isBuffering = false,
            isPlaying = false,
            activeSidePanel = PlayerSidePanelType.NONE,
            isEpisodeSelectorOpen = false,
            userError = null,
            errorMessage = null
        )
    }
}

internal fun PlayerViewModel.selectQualityImpl(option: VideoQualityOption) {
    if (option.id != "auto" && option.label.isNotBlank() && !option.label.contains("Auto", ignoreCase = true)) {
        val estimated = com.euthopiar.core.network.BandwidthEstimator.Default.getEstimatedBandwidthBps(getApplication())
        val conflict = com.euthopiar.core.network.BandwidthEstimator.Default.checkQualityConflict(option.label, estimated)
        if (conflict != null) {
            pendingQualityOption = option
            _uiState.update { it.copy(qualityConflictNotice = conflict) }
            return
        }
    }
    applyQuality(option)
}

internal fun PlayerViewModel.confirmSwitchToRecommendedQualityImpl() {
    val conflict = _uiState.value.qualityConflictNotice ?: return
    val rec = conflict.recommendedQuality
    _uiState.update { it.copy(qualityConflictNotice = null) }
    val targetServer = pendingServerOption
    val targetOpt = pendingQualityOption
    pendingServerOption = null
    pendingQualityOption = null

    if (targetServer != null) {
        val alternative = _uiState.value.availableServers.firstOrNull {
            it.resolutionLabel.contains(rec, ignoreCase = true)
        }
        if (alternative != null) {
            selectServer(alternative, isUserExplicit = false)
        } else {
            selectServer(targetServer, isUserExplicit = false)
            val targetQuality = _uiState.value.availableQualities.firstOrNull {
                it.label.contains(rec, ignoreCase = true)
            } ?: VideoQualityOption(id = "auto", label = "Auto ($rec)")
            applyQuality(targetQuality)
        }
    } else {
        val finalTargetOpt = targetOpt ?: _uiState.value.availableQualities.firstOrNull {
            it.label.contains(rec, ignoreCase = true)
        } ?: _uiState.value.availableQualities.firstOrNull { it.id == "auto" }
          ?: VideoQualityOption(id = "auto", label = "Auto ($rec)")
        applyQuality(finalTargetOpt)
    }
}

internal fun PlayerViewModel.continueAnywayWithConflictQualityImpl() {
    val conflict = _uiState.value.qualityConflictNotice
    if (conflict != null) {
        com.euthopiar.core.network.BandwidthEstimator.Default.suppressConflictForSession(conflict.requestedQuality)
    }
    val targetServer = pendingServerOption
    val targetQuality = pendingQualityOption
    _uiState.update { it.copy(qualityConflictNotice = null) }
    pendingServerOption = null
    pendingQualityOption = null

    if (targetServer != null) {
        selectServer(targetServer, isUserExplicit = true)
    } else if (targetQuality != null) {
        applyQuality(targetQuality)
    }
}

internal fun PlayerViewModel.dismissQualityConflictNoticeImpl() {
    _uiState.update { it.copy(qualityConflictNotice = null) }
    pendingQualityOption = null
    pendingServerOption = null
}

internal fun PlayerViewModel.applyQuality(option: VideoQualityOption) {
    _uiState.update { it.copy(selectedQuality = option) }

    if (option.isServerSwitch && option.linkedServerId != null) {
        val targetServer = _uiState.value.availableServers.find { it.id == option.linkedServerId }
        if (targetServer != null && targetServer.id != _uiState.value.selectedServer?.id) {
            selectServer(targetServer, isUserExplicit = true)
        }
        return
    }

    val player = exoPlayer ?: return

    if (option.isAuto || (option.groupIndex < 0 && option.trackIndex < 0 && option.height == null)) {
        player.trackSelectionParameters = player.trackSelectionParameters
            .buildUpon()
            .clearVideoSizeConstraints()
            .clearOverridesOfType(C.TRACK_TYPE_VIDEO)
            .build()
        updateMediaFormatInfo()
        showQualityIndicator(option)
    } else if (option.groupIndex >= 0 && option.trackIndex >= 0) {
        val group = player.currentTracks.groups.getOrNull(option.groupIndex)
        if (group != null && option.trackIndex in 0 until group.length) {
            player.trackSelectionParameters = player.trackSelectionParameters
                .buildUpon()
                .clearVideoSizeConstraints()
                .clearOverridesOfType(C.TRACK_TYPE_VIDEO)
                .setOverrideForType(TrackSelectionOverride(group.mediaTrackGroup, listOf(option.trackIndex)))
                .build()
        } else {
            player.trackSelectionParameters = player.trackSelectionParameters
                .buildUpon()
                .clearVideoSizeConstraints()
                .clearOverridesOfType(C.TRACK_TYPE_VIDEO)
                .build()
        }
        updateMediaFormatInfo()
        showQualityIndicator(option)
    } else if (option.height != null) {
        val targetHeight = option.height
        player.trackSelectionParameters = player.trackSelectionParameters
            .buildUpon()
            .clearOverridesOfType(C.TRACK_TYPE_VIDEO)
            .setMaxVideoSize(Int.MAX_VALUE, targetHeight)
            .setMinVideoSize(0, (targetHeight - 100).coerceAtLeast(0))
            .build()
        updateMediaFormatInfo()
        showQualityIndicator(option)
    }
}

internal fun PlayerViewModel.stepDownQualityOnStarvation() {
    val curOpt = _uiState.value.selectedQuality
    val curHeight = curOpt.height ?: 1080
    val nextOption = _uiState.value.availableQualities.firstOrNull { opt ->
        val h = opt.height ?: 0
        h > 0 && h < curHeight
    }
    if (nextOption != null) {
        android.util.Log.w("PlayerViewModel", "Sub-bitrate starvation detected: stepping down from ${curOpt.label} to ${nextOption.label}")
        showQualityIndicator(nextOption, isAutoStepDown = true)
        applyQuality(nextOption)
    }
}

internal fun PlayerViewModel.selectAudioLanguageImpl(isoCode: String) {
    val player = exoPlayer ?: return
    if (isoCode.equals("auto", ignoreCase = true) || isoCode.isBlank()) {
        player.trackSelectionParameters = player.trackSelectionParameters
            .buildUpon()
            .clearOverridesOfType(C.TRACK_TYPE_AUDIO)
            .setPreferredAudioLanguage(null)
            .build()
        _uiState.update { state ->
            val updated = state.availableAudioTracks.map {
                it.copy(isSelected = it.isAuto || it.isoCode.equals("auto", ignoreCase = true))
            }
            state.copy(
                availableAudioTracks = updated,
                selectedAudioTrack = updated.firstOrNull { it.isSelected } ?: state.selectedAudioTrack
            )
        }
        updateMediaFormatInfo()
        showToast("Audio: Auto (Default)")
        return
    }
    player.trackSelectionParameters = player.trackSelectionParameters
        .buildUpon()
        .clearOverridesOfType(C.TRACK_TYPE_AUDIO)
        .setPreferredAudioLanguage(isoCode)
        .setTrackTypeDisabled(C.TRACK_TYPE_AUDIO, false)
        .build()
    _uiState.update { state ->
        val updated = state.availableAudioTracks.map {
            it.copy(isSelected = it.isoCode.equals(isoCode, ignoreCase = true) || it.language.equals(isoCode, ignoreCase = true))
        }
        state.copy(
            availableAudioTracks = updated,
            selectedAudioTrack = updated.firstOrNull { it.isSelected } ?: state.selectedAudioTrack
        )
    }
    updateMediaFormatInfo()
    if (isoCode.isNotBlank() && isoCode != "und" && isoCode != "auto") {
        userPreferredAudioLanguage = isoCode
    }
    val display = _uiState.value.availableAudioTracks.firstOrNull { it.isoCode.equals(isoCode, ignoreCase = true) }?.displayName ?: isoCode
    showToast("Audio: $display")
}

internal fun PlayerViewModel.selectAudioTrackImpl(option: AudioTrackOption) {
    val prefLang = option.language?.takeIf { it.isNotBlank() && it != "und" }
        ?: option.isoCode.takeIf { it.isNotBlank() && it != "und" && it != "auto" }
    if (prefLang != null) {
        userPreferredAudioLanguage = prefLang
    }
    _uiState.update { state ->
        state.copy(
            selectedAudioTrack = option,
            availableAudioTracks = state.availableAudioTracks.map {
                it.copy(isSelected = it.id == option.id)
            }
        )
    }
    updateMediaFormatInfo()
    val player = exoPlayer ?: return

    if (!option.isAuto && option.groupIndex >= 0 && option.trackIndex >= 0) {
        val tracks = player.currentTracks
        if (option.groupIndex < tracks.groups.size) {
            val group = tracks.groups[option.groupIndex]
            if (group.type == C.TRACK_TYPE_AUDIO && option.trackIndex < group.length) {
                player.trackSelectionParameters = player.trackSelectionParameters
                    .buildUpon()
                    .clearOverridesOfType(C.TRACK_TYPE_AUDIO)
                    .setOverrideForType(
                        TrackSelectionOverride(
                            group.mediaTrackGroup,
                            listOf(option.trackIndex)
                        )
                    )
                    .apply {
                        option.language?.let { setPreferredAudioLanguage(it) }
                    }
                    .build()
                showToast("Audio: ${option.label}")
                return
            }
        }
    }

    if (!option.isoCode.isBlank() && option.isoCode != "und" && option.isoCode != "auto") {
        selectAudioLanguage(option.isoCode)
        return
    }

    // Auto or reset
    player.trackSelectionParameters = player.trackSelectionParameters
        .buildUpon()
        .clearOverridesOfType(C.TRACK_TYPE_AUDIO)
        .setPreferredAudioLanguage(null)
        .build()
    showToast("Audio: Auto (Default)")
}

internal fun PlayerViewModel.selectSubtitleImpl(option: SubtitleOption) {
    try {
        _uiState.update { it.copy(selectedSubtitle = option) }
        val player = exoPlayer

        if (option.id == "off") {
            activeSubtitleCues = emptyList()
            _currentSubtitleCue.value = null
            _currentSubtitleText.value = null
            if (player != null) {
                try {
                    player.trackSelectionParameters = player.trackSelectionParameters
                        .buildUpon()
                        .clearOverridesOfType(C.TRACK_TYPE_TEXT)
                        .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, true)
                        .build()
                } catch (_: Throwable) {}
            }
            showToast("Subtitles turned off")
        } else if (option.url.isNullOrBlank()) {
            // Embedded Track via ExoPlayer native text renderer
            activeSubtitleCues = emptyList()
            _currentSubtitleCue.value = null
            _currentSubtitleText.value = null
            if (player == null) {
                showToast("Subtitles: ${option.label}")
                return
            }

            val parts = option.id.split("_")
            val gIdx = parts.getOrNull(1)?.toIntOrNull()
            val tIdx = parts.getOrNull(2)?.toIntOrNull()
            val currentTracks = player.currentTracks

            if (gIdx != null && tIdx != null && gIdx < currentTracks.groups.size) {
                val group = currentTracks.groups[gIdx]
                if (group.type == C.TRACK_TYPE_TEXT && tIdx < group.length) {
                    val format = group.getTrackFormat(tIdx)
                    val mime = format.sampleMimeType ?: ""
                    if (!group.isTrackSupported(tIdx) || mime.contains("pgs", ignoreCase = true) || mime.contains("vobsub", ignoreCase = true)) {
                        showToast("Embedded subtitle format (${mime.substringAfterLast("/")}) not supported by player")
                        return
                    }
                    try {
                        player.trackSelectionParameters = player.trackSelectionParameters
                            .buildUpon()
                            .clearOverridesOfType(C.TRACK_TYPE_TEXT)
                            .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, false)
                            .setOverrideForType(TrackSelectionOverride(group.mediaTrackGroup, listOf(tIdx)))
                            .build()
                        showToast("Subtitles: ${option.label}")
                        return
                    } catch (t: Throwable) {
                        android.util.Log.e("PlayerViewModel", "Error applying track override: ${t.message}", t)
                    }
                }
            }

            try {
                player.trackSelectionParameters = player.trackSelectionParameters
                    .buildUpon()
                    .clearOverridesOfType(C.TRACK_TYPE_TEXT)
                    .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, false)
                    .apply {
                        option.language?.let { setPreferredTextLanguage(it) }
                    }
                    .build()
            } catch (_: Throwable) {}
            showToast("Subtitles: ${option.label}")
        } else {
            // External sidecar track (.srt, .vtt, .ass)
            loadSubtitleCues(option.url, option.headers)
            if (player != null) {
                try {
                    // Disable ExoPlayer's internal text tracks so ExoPlayer does not crash on ASS/unsupported formats
                    player.trackSelectionParameters = player.trackSelectionParameters
                        .buildUpon()
                        .clearOverridesOfType(C.TRACK_TYPE_TEXT)
                        .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, true)
                        .build()
                } catch (_: Throwable) {}
            }
            showToast("Subtitles: ${option.label}")
        }
    } catch (t: Throwable) {
        android.util.Log.e("PlayerViewModel", "selectSubtitle failed: ${t.message}", t)
        showToast("Failed to enable subtitle")
    }
}

internal fun PlayerViewModel.loadSubtitleCues(url: String, headers: Map<String, String> = emptyMap()) {
    subtitleJob?.cancel()
    subtitleJob = viewModelScope.launch(Dispatchers.IO) {
        try {
            val (cleanSubUrl, inlineHeaders) = com.euthopiar.core.network.PlayerPlaybackNetworking.extractUrlAndInlineHeaders(url, headers)
            val reqBuilder = Request.Builder()
                .url(cleanSubUrl)
                .header("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36")
            inlineHeaders.forEach { (k, v) ->
                reqBuilder.header(k, v)
            }
            val resp = com.euthopiar.core.network.PlayerPlaybackNetworking.playbackHttpClient.newCall(reqBuilder.build()).execute()
            if (resp.isSuccessful) {
                val rawBytes = resp.body?.bytes() ?: ByteArray(0)
                val bytes = if (rawBytes.size >= 2 && rawBytes[0] == 0x1f.toByte() && rawBytes[1] == 0x8b.toByte()) {
                    try {
                        java.util.zip.GZIPInputStream(java.io.ByteArrayInputStream(rawBytes)).readBytes()
                    } catch (_: Exception) {
                        rawBytes
                    }
                } else {
                    rawBytes
                }
                val langHint = _uiState.value.selectedSubtitle.language ?: _uiState.value.selectedSubtitle.label
                val content = CharsetNormalizer.decodeBytes(bytes, langHint)
                val cues = if (AssSubtitleParser.isAss(content)) {
                    AssSubtitleParser.parse(content)
                } else {
                    SubtitleParser.parse(content)
                }
                withContext(Dispatchers.Main) {
                    activeSubtitleCues = cues
                    val currentPos = (exoPlayer?.currentPosition ?: 0L) + _uiState.value.subtitleOffsetMs
                    val active = cues.firstOrNull { currentPos in it.startMs..it.endMs }
                    _currentSubtitleCue.value = active
                    _currentSubtitleText.value = active?.text
                    android.util.Log.d("PlayerViewModel", "Loaded ${cues.size} subtitle cues for $url")
                    if (cues.isEmpty()) {
                        showToast("Selected subtitle track has no displayable cues")
                    }
                }
            } else {
                android.util.Log.w("PlayerViewModel", "Failed to load subtitles HTTP ${resp.code}: $url")
                withContext(Dispatchers.Main) {
                    showToast("Subtitle source returned error ${resp.code}")
                }
            }
        } catch (e: Exception) {
            // Gracefully ignore network or parsing errors for subtitles
        }
    }
}

internal fun PlayerViewModel.updateSubtitleForPosition(positionMs: Long) {
    if (activeSubtitleCues.isEmpty()) {
        if (_currentSubtitleText.value != null && _uiState.value.selectedSubtitle.id == "off") {
            _currentSubtitleText.value = null
            _currentSubtitleCue.value = null
        }
        return
    }
    val effectivePosition = positionMs + _uiState.value.subtitleOffsetMs
    val matchingCue = activeSubtitleCues.firstOrNull { effectivePosition in it.startMs..it.endMs }
    if (_currentSubtitleCue.value != matchingCue) {
        _currentSubtitleCue.value = matchingCue
        _currentSubtitleText.value = matchingCue?.text
    }
}

internal fun PlayerViewModel.searchExternalSubtitlesImpl() {
    val title = _uiState.value.mediaTitle
    if (title.isBlank()) return
    viewModelScope.launch(Dispatchers.IO) {
        withContext(Dispatchers.Main) {
            _uiState.update { it.copy(isSearchingExternalSubtitles = true) }
            showToast("Searching subtitles online...")
        }
        val foundSubs = try {
            val imdb = currentImdbId ?: Regex("""tt\d+""").find("${currentMediaId.orEmpty()} ${currentEpisodeData.orEmpty()}")?.value
            val (fname, vSize) = PlayerStreamHelpers.extractSubtitleLookupFileMetadata(_uiState.value.selectedServer?.streamSource?.url)
            ExternalSubtitleEngine.searchSubtitles(
                title = title,
                season = _uiState.value.seasonNumber,
                episode = _uiState.value.episodeNumber,
                imdbId = imdb,
                videoSize = vSize,
                filename = fname
            )
        } catch (_: Exception) {
            emptyList()
        }
        withContext(Dispatchers.Main) {
            _uiState.update { it.copy(isSearchingExternalSubtitles = false) }
            if (foundSubs.isEmpty()) {
                showToast("No external subtitles found")
            } else {
                val existingUrls = _uiState.value.availableSubtitles.mapNotNull { it.url }.toSet()
                val newOptions = foundSubs.filter { it.url !in existingUrls }.mapIndexed { index, sub ->
                    SubtitleOption(
                        id = "ext_${System.currentTimeMillis()}_$index",
                        label = sub.language,
                        language = sub.language,
                        url = sub.url
                    )
                }
                if (newOptions.isNotEmpty()) {
                    _uiState.update { state ->
                        state.copy(availableSubtitles = state.availableSubtitles + newOptions)
                    }
                    showToast("Added ${newOptions.size} external subtitles")
                } else {
                    showToast("External subtitles already loaded")
                }
            }
        }
    }
}

internal suspend fun PlayerViewModel.autoFetchExternalSubtitlesIfNeeded(title: String, season: Int?, episode: Int?) {
    if (!isExternalSubtitlesEnabled) return
    if (_uiState.value.availableSubtitles.size > 1) return
    try {
        val imdb = currentImdbId ?: Regex("""tt\d+""").find("${currentMediaId.orEmpty()} ${currentEpisodeData.orEmpty()}")?.value
        val (fname, vSize) = PlayerStreamHelpers.extractSubtitleLookupFileMetadata(_uiState.value.selectedServer?.streamSource?.url)
        val foundSubs = ExternalSubtitleEngine.searchSubtitles(
            title = title,
            season = season,
            episode = episode,
            imdbId = imdb,
            videoSize = vSize,
            filename = fname
        )
        if (foundSubs.isNotEmpty()) {
            val existingUrls = _uiState.value.availableSubtitles.mapNotNull { it.url }.toSet()
            val newOptions = foundSubs.filter { it.url !in existingUrls }.mapIndexed { index, sub ->
                SubtitleOption(
                    id = "ext_auto_${System.currentTimeMillis()}_$index",
                    label = sub.language,
                    language = sub.language,
                    url = sub.url
                )
            }
            if (newOptions.isNotEmpty()) {
                withContext(Dispatchers.Main) {
                    val shouldAutoSelect = _uiState.value.selectedSubtitle.id == "off"
                    val autoSub = if (shouldAutoSelect) {
                        newOptions.firstOrNull { it.language?.contains("eng", ignoreCase = true) == true } ?: newOptions.first()
                    } else null

                    _uiState.update { state ->
                        state.copy(
                            availableSubtitles = (state.availableSubtitles + newOptions).distinctBy { it.url ?: it.id },
                            selectedSubtitle = autoSub ?: state.selectedSubtitle
                        )
                    }
                    if (autoSub?.url != null) {
                        loadSubtitleCues(autoSub.url, autoSub.headers)
                    }
                }
            }
        }
    } catch (_: Exception) {}
}
