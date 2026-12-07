package com.euthopiar.ui.player

import android.app.Application
import android.net.Uri
import androidx.lifecycle.viewModelScope
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.PlaybackParameters
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.okhttp.OkHttpDataSource
import com.euthopiar.core.network.AppUserAgent
import androidx.media3.exoplayer.dash.DashMediaSource
import androidx.media3.exoplayer.hls.HlsMediaSource
import androidx.media3.exoplayer.source.MediaSource
import androidx.media3.exoplayer.source.ProgressiveMediaSource
import androidx.media3.extractor.Extractor
import androidx.media3.extractor.ExtractorsFactory
import android.media.MediaMetadataRetriever
import com.euthopiar.core.model.MediaType
import com.euthopiar.core.model.StreamResult
import com.euthopiar.core.model.StreamSource
import com.euthopiar.core.model.SubtitleTrack
import com.euthopiar.ui.util.UserError
import com.euthopiar.ui.util.toUserError
import com.euthopiar.data.local.PlaybackHistoryEntity
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import okhttp3.Request

internal fun PlayerViewModel.loadStreamImpl(
    mediaId: String,
    episodeData: String?,
    provider: String?,
    type: MediaType,
    title: String?,
    epTitle: String?,
    season: Int?,
    episode: Int?,
    year: Int?,
    startInPrePlaySelection: Boolean,
    handoffArgs: com.euthopiar.tv.ecosystem.TvHandoffLaunchArgs?
) {
    usePrePlaySelectionMode = startInPrePlaySelection
    if (startInPrePlaySelection) {
        isTvMode = true
    }
    val isTv = (type == MediaType.TV_SERIES || type == MediaType.ANIME) && type != MediaType.LIVE_TV
    val targetEpisodeData = when {
        isTv && season != null && episode != null -> {
            if (!episodeData.isNullOrBlank() && episodeData.contains(":")) episodeData else "$mediaId:$season:$episode"
        }
        !episodeData.isNullOrBlank() -> episodeData
        else -> mediaId
    }
    currentMediaId = mediaId
    currentEpisodeData = targetEpisodeData
    currentProvider = provider
    currentType = type
    isCurrentLiveStream = (type == MediaType.LIVE_TV)
    currentYear = year
    sourcePrepJob?.cancel()
    sourcePrepJob = null
    fastStartJob?.cancel()
    fastStartJob = null
    prePlayTimerJob?.cancel()
    prePlayTimerJob = null
    pendingInitialResumePosition = null
    userExplicitServerSelection = false
    failedServerIds.clear()
    failedAudioTrackIds.clear()
    activeRefreshableSource = null
    bufferingStallStartTime = null
    isUpNextDismissed = false
    upNextJob?.cancel()
    upNextJob = null
    hasPromptedSkipIntro = false
    currentAniSkipTimestamps = null
    currentImdbId = Regex("""tt\d+""").find("$mediaId $targetEpisodeData")?.value

    // Check in-memory TMDB enriched cache (0ms lookup, 0 network bytes)
    val cachedEnriched = com.euthopiar.core.util.TmdbBridge.getCachedEnrichedDetails(mediaId, isTv)
    currentPosterUrl = cachedEnriched?.posterUrl?.takeIf { it.isNotBlank() }
        ?: handoffArgs?.posterUrl?.takeIf { it.isNotBlank() }
    currentBackdropUrl = cachedEnriched?.backdropUrl?.takeIf { it.isNotBlank() }
        ?: handoffArgs?.backdropUrl?.takeIf { it.isNotBlank() }
        ?: currentPosterUrl
    if (cachedEnriched != null) {
        if (currentImdbId == null && !cachedEnriched.imdbId.isNullOrBlank()) {
            currentImdbId = cachedEnriched.imdbId
        }
        if (currentOriginalLanguage == null && !cachedEnriched.originalLanguage.isNullOrBlank()) {
            currentOriginalLanguage = cachedEnriched.originalLanguage
        }
        if (currentYear == null && (cachedEnriched.premiereYear != null || cachedEnriched.year != null)) {
            currentYear = cachedEnriched.premiereYear ?: cachedEnriched.year
        }
    }

    if (isTv && episode != null) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val rawTitle = title ?: mediaId
                val sTitle = PlayerStreamHelpers.cleanAnimeTitle(rawTitle)
                if (sTitle.isNotBlank()) {
                    val res = com.euthopiar.core.aniskip.AniSkipClient.getInstance().getSkipTimesByTitle(sTitle, episode)
                    if (res.isSuccess) {
                        currentAniSkipTimestamps = res.getOrNull()
                    }
                }
            } catch (_: Exception) {}
        }
    }
    android.util.Log.d("PlayerViewModel", "loadStream: mediaId=$mediaId, targetEpisodeData=$targetEpisodeData, provider=$provider, year=$currentYear, imdbId=$currentImdbId")

    // 1. Cancel previous stream collection, clear player items, and reset cues
    try {
        com.euthopiar.core.network.PlayerPlaybackNetworking.cancelLoopbackPlaybackCalls()
    } catch (_: Throwable) {}
    try {
        com.euthopiar.core.p2p.P2pStreamingEngine.stopStream(evictTorrent = false)
    } catch (_: Throwable) {}
    try {
        com.euthopiar.ui.player.sequential.SequentialStreamManager.releaseActiveSession()
    } catch (_: Throwable) {}
    p2pStateJob?.cancel()
    streamJob?.cancel()
    subtitleJob?.cancel()
    scrubCommitJob?.cancel()
    seasonEnrichJob?.cancel()
    isConfirmingPrePlaySelection.set(false)
    _tvTimeline.value = TvPlaybackTimeline()
    lastReportedTracks = null
    lastReportedManifest = null
    lastReportedVideoFormat = null
    lastReportedAudioFormat = null
    exoPlayer?.stop()
    exoPlayer?.clearMediaItems()
    exoPlayer?.playbackParameters = PlaybackParameters(1.0f)
    pre2xSpeed = 1.0f
    activeSubtitleCues = emptyList()
    _currentSubtitleCue.value = null
    hasDismissedSkipOutro = false
    _uiState.update {
        it.copy(
            playbackSpeed = 1.0f,
            isLoading = true,
            isBuffering = true,
            userError = null,
            errorMessage = null,
            mediaId = mediaId,
            mediaType = type,
            isLiveStream = (type == MediaType.LIVE_TV),
            mediaTitle = title ?: cachedEnriched?.title ?: mediaId,
            backdropUrl = currentBackdropUrl ?: cachedEnriched?.backdropUrl,
            posterUrl = currentPosterUrl ?: cachedEnriched?.posterUrl,
            logoUrl = cachedEnriched?.logoUrl,
            genres = cachedEnriched?.genres ?: emptyList(),
            cast = cachedEnriched?.cast ?: emptyList(),
            directors = cachedEnriched?.directors ?: emptyList(),
            rating = cachedEnriched?.rating,
            rottenTomatoesRating = cachedEnriched?.rottenTomatoesRating,
            contentRating = cachedEnriched?.contentRating,
            releaseYear = cachedEnriched?.year ?: currentYear,
            runtimeLabel = cachedEnriched?.duration,
            synopsis = cachedEnriched?.synopsis,
            seasonNames = cachedEnriched?.seasonNames ?: emptyMap(),
            seasonYears = cachedEnriched?.seasonYears ?: emptyMap(),
            episodeTitle = if (isTv) epTitle else null,
            seasonNumber = if (isTv) season else null,
            episodeNumber = if (isTv) episode else null,
            providerName = provider ?: "Universal",
            isScreenLocked = false,
            controlsVisible = true,
            hasNextEpisode = false,
            hasPrevEpisode = false,
            showUpNextCard = false,
            upNextCountdownSeconds = 10,
            upNextTotalSeconds = 10,
            upNextEpisode = null,
            isEpisodeSelectorOpen = false,
            selectedSeasonForSelector = if (isTv) (season ?: 1) else 1,
            availableServers = emptyList(),
            selectedServer = null,
            availableSubtitles = listOf(SubtitleOption("off", "Off")),
            selectedSubtitle = SubtitleOption("off", "Off"),
            availableQualities = listOf(VideoQualityOption("auto", "Auto (Adaptive)", isAuto = true)),
            selectedQuality = VideoQualityOption("auto", "Auto (Adaptive)", isAuto = true),
            availableAudioTracks = listOf(AudioTrackOption("auto", "Auto (Default)", isAuto = true)),
            selectedAudioTrack = AudioTrackOption("auto", "Auto (Default)", isAuto = true),
            currentPositionMs = 0L,
            bufferedPositionMs = 0L,
            durationMs = 0L,
            isPlaying = false,
            hasRenderedFirstFrame = false,
            isOfflinePlayback = false,
            isPrePlaySourceSelectionActive = startInPrePlaySelection,
            prePlayElapsedSeconds = 0,
            prePlayCountdownRemainingSeconds = 15,
            isPrePlayAutoPlayPaused = false,
            prePlayBestServer = null,
            isPrePlayBestServerLocked = false
        )
    }
    if (startInPrePlaySelection) {
        startPrePlayAutoPlayCoordinator()
    }

    streamJob = viewModelScope.launch(Dispatchers.IO) {
        val historyId = PlaybackHistoryEntity.buildId(provider, mediaId, season, episode)
        val legacyId = if (isTv && season != null && episode != null) "${mediaId}_s${season}_e${episode}" else mediaId
        val savedProgress = libraryRepository.getPlaybackProgress(historyId, provider, mediaId, season, episode)
            ?: libraryRepository.getPlaybackProgress(legacyId)
        if (savedProgress != null) {
            if (currentPosterUrl.isNullOrBlank() && !savedProgress.posterUrl.isNullOrBlank()) {
                currentPosterUrl = savedProgress.posterUrl
            }
            if (currentBackdropUrl.isNullOrBlank()) {
                currentBackdropUrl = savedProgress.backdropUrl?.takeIf { it.isNotBlank() } ?: savedProgress.posterUrl?.takeIf { it.isNotBlank() }
            }
        }
        val handoffPos = handoffArgs?.initialPositionMs?.takeIf { it > 0L }
        val resumePosition = handoffPos ?: if (savedProgress != null && savedProgress.currentPositionMs > 5000L && !savedProgress.isCompleted) {
            savedProgress.currentPositionMs
        } else {
            null
        }
        pendingInitialResumePosition = resumePosition

        if (isTv) {
            _uiState.update { it.copy(isEpisodesLoading = true) }
            launch {
                try {
                    val detail = repository.getDetails(mediaId, type, provider)
                    loadedEpisodes = detail.episodes
                    val seasons = detail.episodes.map { it.seasonNumber }.distinct().sorted()
                    val curSeason = season ?: 1
                    val curEpisode = episode ?: 1
                    val currentEpItem = loadedEpisodes.firstOrNull {
                        it.seasonNumber == curSeason && it.episodeNumber == curEpisode
                    }
                    val nextEp = findNextEpisode(loadedEpisodes, curSeason, curEpisode)
                    val prevEp = findPrevEpisode(loadedEpisodes, curSeason, curEpisode)

                    currentPosterUrl = detail.posterUrl?.takeIf { it.isNotBlank() } ?: currentPosterUrl
                    currentBackdropUrl = (detail.backdropUrl ?: detail.posterUrl ?: currentEpItem?.thumbnail)?.takeIf { it.isNotBlank() } ?: currentBackdropUrl

                    _uiState.update {
                        it.copy(
                            mediaTitle = detail.title.ifBlank { it.mediaTitle },
                            episodeTitle = currentEpItem?.title ?: it.episodeTitle,
                            logoUrl = detail.logoUrl ?: cachedEnriched?.logoUrl ?: it.logoUrl,
                            genres = if (detail.genres.isNotEmpty()) detail.genres else (cachedEnriched?.genres ?: it.genres),
                            cast = if (detail.cast.isNotEmpty()) detail.cast else (cachedEnriched?.cast ?: it.cast),
                            directors = if (detail.directors.isNotEmpty()) detail.directors else (cachedEnriched?.directors ?: it.directors),
                            rating = detail.rating ?: cachedEnriched?.rating ?: it.rating,
                            rottenTomatoesRating = detail.rottenTomatoesRating ?: cachedEnriched?.rottenTomatoesRating ?: it.rottenTomatoesRating,
                            contentRating = detail.contentRating ?: cachedEnriched?.contentRating ?: it.contentRating,
                            releaseYear = detail.year ?: cachedEnriched?.year ?: it.releaseYear,
                            runtimeLabel = currentEpItem?.duration?.takeIf { d -> d.isNotBlank() }
                                ?: detail.duration ?: cachedEnriched?.duration ?: it.runtimeLabel,
                            synopsis = currentEpItem?.description?.takeIf { s -> s.isNotBlank() }
                                ?: detail.synopsis ?: cachedEnriched?.synopsis ?: it.synopsis,
                            seasonNames = detail.seasonNames.ifEmpty { cachedEnriched?.seasonNames ?: it.seasonNames },
                            seasonYears = detail.seasonYears.ifEmpty { cachedEnriched?.seasonYears ?: it.seasonYears },
                            hasNextEpisode = nextEp != null,
                            upNextEpisode = nextEp,
                            hasPrevEpisode = prevEp != null,
                            availableEpisodes = detail.episodes,
                            availableSeasons = seasons.ifEmpty { listOf(1) },
                            isEpisodesLoading = false,
                            backdropUrl = currentBackdropUrl,
                            posterUrl = currentPosterUrl ?: it.posterUrl
                        )
                    }
                    enrichSeasonEpisodesFromTmdbIfNeeded(mediaId, curSeason)
                } catch (e: Exception) {
                    _uiState.update { it.copy(isEpisodesLoading = false) }
                }
            }
            launch {
                libraryRepository.getPlaybackForMedia(mediaId).collect { list ->
                    val map = list.mapNotNull { item ->
                        val s = item.seasonNumber
                        val e = item.episodeNumber
                        if (s != null && e != null) (s to e) to item else null
                    }.toMap()
                    _uiState.update { it.copy(episodePlaybackMap = map) }
                }
            }
        } else {
            launch {
                try {
                    val detail = repository.getDetails(mediaId, type, provider)
                    currentPosterUrl = detail.posterUrl?.takeIf { it.isNotBlank() } ?: currentPosterUrl
                    currentBackdropUrl = (detail.backdropUrl ?: detail.posterUrl)?.takeIf { it.isNotBlank() } ?: currentBackdropUrl
                    _uiState.update {
                        it.copy(
                            mediaTitle = detail.title.ifBlank { it.mediaTitle },
                            episodeTitle = null,
                            logoUrl = detail.logoUrl ?: cachedEnriched?.logoUrl ?: it.logoUrl,
                            genres = if (detail.genres.isNotEmpty()) detail.genres else (cachedEnriched?.genres ?: it.genres),
                            cast = if (detail.cast.isNotEmpty()) detail.cast else (cachedEnriched?.cast ?: it.cast),
                            directors = if (detail.directors.isNotEmpty()) detail.directors else (cachedEnriched?.directors ?: it.directors),
                            rating = detail.rating ?: cachedEnriched?.rating ?: it.rating,
                            rottenTomatoesRating = detail.rottenTomatoesRating ?: cachedEnriched?.rottenTomatoesRating ?: it.rottenTomatoesRating,
                            contentRating = detail.contentRating ?: cachedEnriched?.contentRating ?: it.contentRating,
                            releaseYear = detail.year ?: cachedEnriched?.year ?: it.releaseYear,
                            runtimeLabel = detail.duration ?: cachedEnriched?.duration ?: it.runtimeLabel,
                            synopsis = detail.synopsis ?: cachedEnriched?.synopsis ?: it.synopsis,
                            seasonNumber = null,
                            episodeNumber = null,
                            hasNextEpisode = false,
                            hasPrevEpisode = false,
                            availableEpisodes = emptyList(),
                            availableSeasons = emptyList(),
                            isEpisodesLoading = false,
                            backdropUrl = currentBackdropUrl,
                            posterUrl = currentPosterUrl ?: it.posterUrl
                        )
                    }
                } catch (_: Exception) {}
            }
        }

        if (resumePosition != null && !startInPrePlaySelection) {
            withContext(Dispatchers.Main) {
                _uiState.update { it.copy(resumeNotice = "Resumed from ${formatTimecode(resumePosition)}") }
                resumeDismissJob?.cancel()
                resumeDismissJob = viewModelScope.launch {
                    delay(3500)
                    _uiState.update { it.copy(resumeNotice = null) }
                }
            }
        }

        // Check if media is downloaded locally for seamless offline playback
        val downloadedItem = if (isTv) {
            downloadRepository.getDownloadedItem(mediaId, targetEpisodeData)
                ?: downloadRepository.downloads.value.firstOrNull { item ->
                    downloadRepository.matchesItem(item, mediaId, targetEpisodeData) &&
                            item.state == com.euthopiar.download.DownloadState.COMPLETED
                }
        } else {
            downloadRepository.getDownloadedItem(mediaId, null)
                ?: downloadRepository.downloads.value.firstOrNull { item ->
                    downloadRepository.matchesItem(item, mediaId, null) &&
                            item.state == com.euthopiar.download.DownloadState.COMPLETED
                }
        }
        if (downloadedItem != null) {
            currentPosterUrl = downloadedItem.posterUrl?.takeIf { it.isNotBlank() } ?: currentPosterUrl
            currentBackdropUrl = downloadedItem.backdropUrl?.takeIf { it.isNotBlank() } ?: currentBackdropUrl
            _uiState.update {
                it.copy(
                    isOfflinePlayback = true,
                    mediaTitle = downloadedItem.title.ifBlank { it.mediaTitle },
                    episodeTitle = downloadedItem.subtitle ?: it.episodeTitle,
                    backdropUrl = currentBackdropUrl
                )
            }
            var localFile = downloadedItem.localFilePath?.let { java.io.File(it) }
            if (localFile != null && localFile.isDirectory) {
                val indexFile = java.io.File(localFile, "index.m3u8")
                if (indexFile.exists()) {
                    localFile = indexFile
                }
            }
            if (localFile == null || !localFile.exists() || (!localFile.isDirectory && localFile.length() <= 0L)) {
                try {
                    val dir = com.euthopiar.download.DownloadEngine(getApplication()).getDownloadDirectory()
                    val candidate = dir.listFiles()?.firstOrNull { f ->
                        f.name.contains(downloadedItem.id, ignoreCase = true) && !f.name.endsWith(".part") &&
                                (if (f.isDirectory) java.io.File(f, "index.m3u8").exists() else f.length() > 0L)
                    }
                    if (candidate != null) {
                        localFile = if (candidate.isDirectory) java.io.File(candidate, "index.m3u8") else candidate
                    }
                } catch (_: Exception) {}
            }
            val hasLocalFile = localFile != null && localFile.exists() &&
                    (if (localFile.isDirectory) java.io.File(localFile, "index.m3u8").exists() else localFile.length() > 0L)
            if (localFile != null && localFile.isDirectory) {
                val idx = java.io.File(localFile, "index.m3u8")
                if (idx.exists()) localFile = idx
            }
            var localDurationMs = 0L
            if (hasLocalFile && localFile != null) {
                if (localFile.name.endsWith(".m3u8", ignoreCase = true) || localFile.name.contains("index.m3u8")) {
                    try {
                        var sumDuration = 0.0
                        localFile.forEachLine { line ->
                            if (line.startsWith("#EXTINF:")) {
                                val sec = line.removePrefix("#EXTINF:").substringBefore(',').trim().toDoubleOrNull() ?: 0.0
                                sumDuration += sec
                            }
                        }
                        localDurationMs = (sumDuration * 1000.0).toLong()
                    } catch (_: Throwable) {}
                } else {
                    val retriever = MediaMetadataRetriever()
                    try {
                        retriever.setDataSource(localFile.absolutePath)
                        val durStr = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                        localDurationMs = durStr?.toLongOrNull() ?: 0L
                    } catch (e: Throwable) {
                        android.util.Log.w("PlayerViewModel", "MediaMetadataRetriever error: ${e.message}")
                    } finally {
                        try { retriever.release() } catch (_: Throwable) {}
                    }
                    if (localDurationMs <= 0L && (localFile.name.endsWith(".ts", ignoreCase = true) || sniffContainer(localFile) == ContainerType.TS)) {
                        localDurationMs = getTsFileDurationMs(localFile)
                    }
                }
            }
            val targetUrl = if (hasLocalFile && localFile != null) {
                android.net.Uri.fromFile(localFile).toString()
            } else {
                downloadedItem.streamUrl
            }
            val offlineSource = StreamSource(
                url = targetUrl,
                quality = "${downloadedItem.qualityLabel} (Offline)",
                isM3u8 = downloadedItem.isM3u8 || targetUrl.contains(".m3u8"),
                headers = downloadedItem.headers,
                container = downloadedItem.container
            )
            val serverOption = ServerSourceOption(
                id = "offline_cache",
                serverName = "Offline Storage",
                label = "Offline File (${downloadedItem.qualityLabel})",
                streamSource = offlineSource,
                latencyMs = 0L,
                healthCategory = ServerHealthCategory.EXCELLENT
            )
            prePlayTimerJob?.cancel()
            prePlayTimerJob = null
            withContext(Dispatchers.Main) {
                _uiState.update {
                    it.copy(
                        isPrePlaySourceSelectionActive = false,
                        availableServers = listOf(serverOption),
                        selectedServer = serverOption,
                        durationMs = if (localDurationMs > 0L) localDurationMs else it.durationMs,
                        posterUrl = currentPosterUrl ?: it.posterUrl
                    )
                }
                playStreamSource(offlineSource, emptyList(), seekToPosition = resumePosition, isOffline = true)
            }
            return@launch
        }

        // Resolve streaming links progressively via getStreamFlow
        hasStartedPlayback = false
        playbackStartTimestampMs = 0L
        autoUpgradedOnce = false
        _uiState.update { it.copy(isSearchingStreams = true) }
        try {
            val hasDebrid = resolveUserHasDebrid()
            android.util.Log.d("PlayerViewModel", "Calling getStreamFlow for $targetEpisodeData on provider $provider (hasDebrid=$hasDebrid)")
            val collectedStreams = mutableListOf<StreamSource>()
            val collectedSubtitles = mutableListOf<SubtitleTrack>()

            val directUrl = handoffArgs?.directStreamUrl?.takeIf { it.isNotBlank() }
            if (directUrl != null && !startInPrePlaySelection) {
                val directSource = StreamSource(
                    url = directUrl,
                    quality = if (handoffArgs.directIsM3u8) "Handoff HLS" else "Mobile Handoff",
                    isM3u8 = handoffArgs.directIsM3u8,
                    headers = handoffArgs.directStreamHeaders,
                    matchScore = 1.0
                )
                collectedStreams.add(directSource)
                val directSubUrl = handoffArgs.directSubtitleUrl?.takeIf { it.isNotBlank() }
                if (directSubUrl != null) {
                    collectedSubtitles.add(
                        SubtitleTrack(
                            url = directSubUrl,
                            language = handoffArgs.directSubtitleLabel?.ifBlank { "English" } ?: "English"
                        )
                    )
                }
                val directOption = ServerSourceOption(
                    id = "handoff_direct",
                    serverName = "Mobile Handoff",
                    resolutionLabel = if (handoffArgs.directIsM3u8) "HLS" else "Direct",
                    label = "Mobile Handoff",
                    streamSource = directSource,
                    healthCategory = ServerHealthCategory.EXCELLENT
                )
                hasStartedPlayback = true
                playbackStartTimestampMs = System.currentTimeMillis()
                streamResult = StreamResult(collectedStreams, collectedSubtitles)
                withContext(Dispatchers.Main) {
                    _uiState.update { state ->
                        state.copy(
                            isLoading = false,
                            userError = null,
                            errorMessage = null,
                            availableServers = listOf(directOption),
                            selectedServer = directOption
                        )
                    }
                    playStreamSource(
                        directSource,
                        collectedSubtitles,
                        seekToPosition = resumePosition
                    )
                }
            }

            val streamTitle = _uiState.value.mediaTitle.takeIf { it.isNotBlank() }
            val candidateImdbId = currentImdbId ?: currentMediaId?.takeIf { it.startsWith("tt") }
            val candidateMediaType = when (_uiState.value.mediaType) {
                MediaType.LIVE_TV -> "live"
                MediaType.TV_SERIES, MediaType.ANIME -> "tv"
                MediaType.MOVIE -> "movie"
            }

            val prePlayBatchMutex = Mutex()
            val pendingPrePlayOptions = mutableListOf<ServerSourceOption>()
            val probedServerIds = mutableSetOf<String>()
            var lastPrePlayFlushMs = 0L
            var prePlayFlushCount = 0
            var pendingPrePlayFlushJob: Job? = null

            suspend fun flushPendingPrePlayBatch(force: Boolean) {
                val batch: List<ServerSourceOption>
                prePlayBatchMutex.withLock {
                    if (pendingPrePlayOptions.isEmpty()) return
                    val now = System.currentTimeMillis()
                    if (!force && prePlayFlushCount >= 2 && pendingPrePlayOptions.size < 30 && (now - lastPrePlayFlushMs) < 180L) {
                        return
                    }
                    batch = pendingPrePlayOptions.toList()
                    pendingPrePlayOptions.clear()
                    lastPrePlayFlushMs = now
                    prePlayFlushCount++
                    streamResult = StreamResult(collectedStreams.toList(), collectedSubtitles.toList())
                }

                _uiState.update { state ->
                    val updatedList = deduplicateAndSortServers(state.availableServers + batch, hasDebrid = hasDebrid)
                    val updatedSelected = if (state.isPrePlaySourceSelectionActive) {
                        updatedList.find { it.id == state.selectedServer?.id } ?: state.selectedServer
                    } else {
                        updatedList.find { it.id == state.selectedServer?.id }
                            ?: state.selectedServer
                            ?: batch.lastOrNull()
                    }
                    state.copy(
                        availableServers = updatedList,
                        selectedServer = updatedSelected
                    )
                }

                val st = _uiState.value
                android.util.Log.i(
                    "PlayerViewModel",
                    "SourceBatchFlushed: batch=${batch.size}, total=${st.availableServers.size}, latest=${batch.lastOrNull()?.label}"
                )
                val probeCandidates = prePlayBatchMutex.withLock {
                    st.availableServers.take(10).filter { probedServerIds.add(it.id) }
                }
                probeCandidates.forEach { probeServerLatency(it) }

                if (st.isPrePlaySourceSelectionActive && st.prePlayElapsedSeconds in 5..12 && !st.isPrePlayBestServerLocked) {
                    refreshPrePlayBestCandidate(hasDebrid)
                }
            }

            suspend fun enqueuePrePlayOption(s: StreamSource) {
                var shouldFlushNow = false
                prePlayBatchMutex.withLock {
                    collectedStreams.add(s)
                    val option = PlayerStreamHelpers.createServerSourceOption(
                        s = s,
                        sIndex = collectedStreams.size,
                        originalLanguage = currentOriginalLanguage,
                        mediaType = currentType,
                        hasDebrid = hasDebrid
                    )
                    pendingPrePlayOptions.add(option)
                    val now = System.currentTimeMillis()
                    if (prePlayFlushCount < 2 || pendingPrePlayOptions.size >= 30 || (now - lastPrePlayFlushMs) >= 180L) {
                        pendingPrePlayFlushJob?.cancel()
                        pendingPrePlayFlushJob = null
                        shouldFlushNow = true
                    } else if (pendingPrePlayFlushJob?.isActive != true) {
                        pendingPrePlayFlushJob = launch(Dispatchers.IO) {
                            delay(180L)
                            flushPendingPrePlayBatch(force = true)
                        }
                    }
                }
                if (shouldFlushNow) {
                    flushPendingPrePlayBatch(force = true)
                }
            }

            suspend fun finalizePrePlayBatch() {
                prePlayBatchMutex.withLock {
                    pendingPrePlayFlushJob?.cancel()
                    pendingPrePlayFlushJob = null
                }
                flushPendingPrePlayBatch(force = true)
            }

            repository.getStreamFlow(
                episodeData = targetEpisodeData,
                providerName = provider,
                mediaType = candidateMediaType,
                imdbId = candidateImdbId,
                title = streamTitle,
                year = currentYear,
                originalLanguage = currentOriginalLanguage
            )
                .collect { emission ->
                    when (emission) {
                        is com.euthopiar.core.model.StreamEmission.SourceFound -> {
                            val s = emission.source
                            if (_uiState.value.isPrePlaySourceSelectionActive) {
                                enqueuePrePlayOption(s)
                                return@collect
                            }

                            val sIndex = prePlayBatchMutex.withLock {
                                collectedStreams.add(s)
                                streamResult = StreamResult(collectedStreams.toList(), collectedSubtitles.toList())
                                collectedStreams.size
                            }
                            val option = PlayerStreamHelpers.createServerSourceOption(
                                s = s,
                                sIndex = sIndex,
                                originalLanguage = currentOriginalLanguage,
                                mediaType = currentType,
                                hasDebrid = hasDebrid
                            )

                            _uiState.update { state ->
                                val updatedList = deduplicateAndSortServers(state.availableServers + option, hasDebrid = hasDebrid)
                                android.util.Log.i("PlayerViewModel", "SourceFound: total=${updatedList.size}, torrents=${updatedList.count { it.streamSource.infoHash != null || it.streamSource.url.startsWith("magnet:") }}, latest=${option.label}")
                                val updatedSelected = updatedList.find { it.id == state.selectedServer?.id }
                                    ?: updatedList.find { PlayerStreamHelpers.computeTransportKey(it.streamSource) == state.selectedServer?.let { s -> PlayerStreamHelpers.computeTransportKey(s.streamSource) } }
                                    ?: state.selectedServer
                                    ?: option
                                state.copy(
                                    availableServers = updatedList,
                                    selectedServer = updatedSelected
                                )
                            }
                            rebuildUnifiedQualityOptions()

                            val topProbeTargets = _uiState.value.availableServers.take(8)
                            if (topProbeTargets.any { it.id == option.id } && prePlayBatchMutex.withLock { probedServerIds.add(option.id) }) {
                                probeServerLatency(option)
                            }

                            // FAST PLAYBACK: Readiness Window (450ms) & Auto-Start
                            val curSelected = _uiState.value.selectedServer
                            if (curSelected?.id == "handoff_direct" && curSelected.id !in failedServerIds) {
                                return@collect
                            }
                            val needsStart = !userExplicitServerSelection && (!hasStartedPlayback || _uiState.value.errorMessage != null || _uiState.value.userError != null || (curSelected != null && curSelected.id in failedServerIds))
                            if (needsStart) {
                                val prefQualityStr = preferencesRepository.defaultQuality.firstOrNull() ?: "Auto"
                                val prefHeight = qualityPreferenceHeight(prefQualityStr)

                                if (isPrimeCandidate(option, hasDebrid, prefHeight)) {
                                    // Immediate 0ms start for prime candidate
                                    fastStartJob?.cancel()
                                    fastStartJob = null
                                    hasStartedPlayback = true
                                    playbackStartTimestampMs = System.currentTimeMillis()
                                    withContext(Dispatchers.Main) {
                                        _uiState.update { it.copy(isLoading = false, userError = null, errorMessage = null, selectedServer = option) }
                                        playStreamSource(option.streamSource, collectedSubtitles, seekToPosition = resumePosition)
                                    }
                                } else if (!hasStartedPlayback) {
                                    // Dynamic readiness window: wait longer if first arrival is unverified 3rd-party
                                    val isLowConfidenceThirdParty = !option.streamSource.isOfficialProvider && option.streamSource.matchScore < 0.80
                                    val readinessWindowMs = if (isLowConfidenceThirdParty) 1400L else 450L
                                    if (fastStartJob == null || !fastStartJob!!.isActive) {
                                        fastStartJob = viewModelScope.launch {
                                            delay(readinessWindowMs)
                                            if (isActive && !hasStartedPlayback) {
                                                hasStartedPlayback = true
                                                playbackStartTimestampMs = System.currentTimeMillis()
                                                withContext(Dispatchers.Main) {
                                                    val candidates = _uiState.value.availableServers.filter {
                                                        it.id !in failedServerIds && it.healthCategory != ServerHealthCategory.UNWATCHABLE
                                                    }
                                                    val bestServer = candidates.maxByOrNull {
                                                        scoreServerForInitialAutoPlay(it, hasDebrid, prefHeight)
                                                    } ?: _uiState.value.availableServers.firstOrNull { it.id !in failedServerIds } ?: option

                                                    _uiState.update { it.copy(isLoading = false, userError = null, errorMessage = null, selectedServer = bestServer) }
                                                    playStreamSource(bestServer.streamSource, collectedSubtitles, seekToPosition = resumePosition)
                                                }
                                            }
                                        }
                                    }
                                } else {
                                    // Recovery from failed server
                                    val candidates = _uiState.value.availableServers.filter {
                                        it.id !in failedServerIds && it.healthCategory != ServerHealthCategory.UNWATCHABLE
                                    }
                                    val bestServer = candidates.maxByOrNull {
                                        scoreServerForInitialAutoPlay(it, hasDebrid, prefHeight)
                                    } ?: _uiState.value.availableServers.firstOrNull { it.id !in failedServerIds } ?: option
                                    playbackStartTimestampMs = System.currentTimeMillis()
                                    withContext(Dispatchers.Main) {
                                        _uiState.update { it.copy(isLoading = false, userError = null, errorMessage = null, selectedServer = bestServer) }
                                        playStreamSource(bestServer.streamSource, collectedSubtitles, seekToPosition = resumePosition)
                                    }
                                }
                            } else if (hasStartedPlayback && !userExplicitServerSelection && !autoUpgradedOnce && curSelected != null) {
                                val withinUpgradeWindow = !videoFrameRendered || (System.currentTimeMillis() - playbackStartTimestampMs <= 8_000L)
                                if (withinUpgradeWindow && option.id !in failedServerIds && option.healthCategory != ServerHealthCategory.UNWATCHABLE) {
                                    val prefQualityStr = userDefaultQuality
                                    val prefHeight = sortPrefHeight
                                    val curHeight = parseResolutionHeight(curSelected.resolutionLabel.ifBlank { curSelected.streamSource.quality })
                                    val newHeight = parseResolutionHeight(option.resolutionLabel.ifBlank { option.streamSource.quality })
                                    val curMatchesPref = if (prefHeight >= 2160) curHeight >= 2160 else curHeight == prefHeight
                                    val newMatchesPref = if (prefHeight >= 2160) newHeight >= 2160 else newHeight == prefHeight
                                    val curScore = scoreServerForInitialAutoPlay(curSelected, hasDebrid, prefHeight)
                                    val newScore = scoreServerForInitialAutoPlay(option, hasDebrid, prefHeight)
                                    // Upgrade if current stream did NOT match user's preferred quality (or had weaker match confidence)
                                    // and the newly arrived stream matches preferred quality with a significantly better score (+45).
                                    val shouldUpgrade = (!curMatchesPref && newMatchesPref && newScore >= curScore + 45.0 && option.streamSource.matchScore >= 0.75) ||
                                            (curSelected.streamSource.matchScore < 0.80 && option.streamSource.matchScore >= 0.80 && newScore >= curScore + 60.0)
                                    if (shouldUpgrade) {
                                        autoUpgradedOnce = true
                                        fastStartJob?.cancel()
                                        fastStartJob = null
                                        android.util.Log.i("PlayerViewModel", "Auto-upgrading initial stream from ${curSelected.label} (score=$curScore) to better match ${option.label} (score=$newScore)")
                                        withContext(Dispatchers.Main) {
                                            val resumePos = (pendingDeferredSeekMs ?: exoPlayer?.currentPosition?.takeIf { it > 0L } ?: resumePosition ?: 0L).coerceAtLeast(0L)
                                            _uiState.update { it.copy(isLoading = false, userError = null, errorMessage = null, selectedServer = option) }
                                            playStreamSource(option.streamSource, collectedSubtitles, seekToPosition = resumePos.takeIf { it > 0L })
                                        }
                                    }
                                }
                            }
                        }
                        is com.euthopiar.core.model.StreamEmission.SubtitleFound -> {
                            val rawLang = emission.track.language.trim()
                            val isCc = rawLang.contains("[CC]", ignoreCase = true)
                            val baseLang = rawLang.replace(Regex("""\s*\[CC\]""", RegexOption.IGNORE_CASE), "").replace(Regex("""\s*#\d+"""), "").trim().lowercase()

                            val alreadyHasRegular = collectedSubtitles.any {
                                val b = it.language.replace(Regex("""\s*\[CC\]""", RegexOption.IGNORE_CASE), "").replace(Regex("""\s*#\d+"""), "").trim().lowercase()
                                b == baseLang && !it.language.contains("[CC]", ignoreCase = true)
                            }
                            val alreadyHasCc = collectedSubtitles.any {
                                val b = it.language.replace(Regex("""\s*\[CC\]""", RegexOption.IGNORE_CASE), "").replace(Regex("""\s*#\d+"""), "").trim().lowercase()
                                b == baseLang && it.language.contains("[CC]", ignoreCase = true)
                            }

                            val isDuplicateVariant = (isCc && alreadyHasCc) || (!isCc && alreadyHasRegular)
                            if (!isDuplicateVariant && collectedSubtitles.none { it.url == emission.track.url }) {
                                val subIndex = prePlayBatchMutex.withLock {
                                    collectedSubtitles.add(emission.track)
                                    streamResult = StreamResult(collectedStreams.toList(), collectedSubtitles.toList())
                                    collectedSubtitles.size
                                }
                                val opt = SubtitleOption(
                                    id = "sub_$subIndex",
                                    label = emission.track.language,
                                    language = emission.track.language,
                                    url = emission.track.url,
                                    headers = emission.track.headers
                                )
                                val isEng = emission.track.language.contains("eng", ignoreCase = true)
                                val shouldAutoSelect = _uiState.value.selectedSubtitle.id == "off" && (isEng || subIndex == 1)
                                _uiState.update { state ->
                                    state.copy(
                                        availableSubtitles = (state.availableSubtitles + opt).distinctBy { it.url ?: it.id },
                                        selectedSubtitle = if (shouldAutoSelect) opt else state.selectedSubtitle
                                    )
                                }
                                if (shouldAutoSelect && opt.url != null) {
                                    loadSubtitleCues(opt.url, opt.headers)
                                }
                            }
                        }
                        is com.euthopiar.core.model.StreamEmission.StatusUpdate -> {
                            android.util.Log.d("PlayerViewModel", "StatusUpdate [${emission.serverName}]: ${emission.message}")
                        }
                    }
                }
            finalizePrePlayBatch()

            if (!hasStartedPlayback && _uiState.value.availableServers.isEmpty()) {
                if (isTv) {
                    val curSeason = season ?: 1
                    val curEpisode = episode ?: 1
                    val backupEp = loadedEpisodes.firstOrNull { it.seasonNumber == curSeason && it.episodeNumber == curEpisode }
                        ?: run {
                            try {
                                val detail = repository.getDetails(mediaId, type, provider)
                                loadedEpisodes = detail.episodes
                                detail.episodes.firstOrNull { it.seasonNumber == curSeason && it.episodeNumber == curEpisode }
                            } catch (_: Exception) { null }
                        }

                    if (backupEp != null && backupEp.data.isNotBlank() && backupEp.data != targetEpisodeData) {
                        android.util.Log.i("PlayerViewModel", "Retrying getStreamFlow with fresh episode data for S${curSeason}E$curEpisode")
                        repository.getStreamFlow(
                            episodeData = backupEp.data,
                            providerName = provider,
                            mediaType = candidateMediaType,
                            imdbId = candidateImdbId,
                            title = streamTitle,
                            year = currentYear,
                            originalLanguage = currentOriginalLanguage
                        )
                            .collect { emission ->
                                when (emission) {
                                    is com.euthopiar.core.model.StreamEmission.SourceFound -> {
                                        val s = emission.source
                                        if (_uiState.value.isPrePlaySourceSelectionActive) {
                                            enqueuePrePlayOption(s)
                                            return@collect
                                        }
                                        val sIndex = prePlayBatchMutex.withLock {
                                            collectedStreams.add(s)
                                            streamResult = StreamResult(collectedStreams.toList(), collectedSubtitles.toList())
                                            collectedStreams.size
                                        }
                                        val option = PlayerStreamHelpers.createServerSourceOption(
                                            s = s,
                                            sIndex = sIndex,
                                            originalLanguage = currentOriginalLanguage,
                                            mediaType = currentType,
                                            hasDebrid = hasDebrid
                                        )
                                        _uiState.update { state ->
                                            val updatedList = deduplicateAndSortServers(state.availableServers + option, hasDebrid = hasDebrid)
                                            val updatedSelected = updatedList.find { it.id == state.selectedServer?.id }
                                                ?: updatedList.find { PlayerStreamHelpers.computeTransportKey(it.streamSource) == state.selectedServer?.let { s -> PlayerStreamHelpers.computeTransportKey(s.streamSource) } }
                                                ?: state.selectedServer
                                                ?: option
                                            state.copy(availableServers = updatedList, selectedServer = updatedSelected)
                                        }
                                        val topProbeTargets = _uiState.value.availableServers.take(8)
                                        if (topProbeTargets.any { it.id == option.id } && prePlayBatchMutex.withLock { probedServerIds.add(option.id) }) {
                                            probeServerLatency(option)
                                        }
                                        val curSelected = _uiState.value.selectedServer
                                        val needsStart = !userExplicitServerSelection && (!hasStartedPlayback || _uiState.value.errorMessage != null || _uiState.value.userError != null || (curSelected != null && curSelected.id in failedServerIds))
                                        if (needsStart) {
                                            hasStartedPlayback = true
                                            withContext(Dispatchers.Main) {
                                                val targetServer = _uiState.value.availableServers.firstOrNull { it.id !in failedServerIds } ?: option
                                                _uiState.update { it.copy(isLoading = false, userError = null, errorMessage = null, selectedServer = targetServer) }
                                                playStreamSource(targetServer.streamSource, collectedSubtitles, seekToPosition = resumePosition)
                                            }
                                            if (isExternalSubtitlesEnabled && collectedSubtitles.isEmpty()) {
                                                launch(Dispatchers.IO) {
                                                    autoFetchExternalSubtitlesIfNeeded(title ?: mediaId, season, episode)
                                                }
                                            }
                                        }
                                    }
                                    is com.euthopiar.core.model.StreamEmission.SubtitleFound -> {
                                        val rawLang = emission.track.language.trim()
                                        val isCc = rawLang.contains("[CC]", ignoreCase = true)
                                        val baseLang = rawLang.replace(Regex("""\s*\[CC\]""", RegexOption.IGNORE_CASE), "").replace(Regex("""\s*#\d+"""), "").trim().lowercase()

                                        val alreadyHasRegular = collectedSubtitles.any {
                                            val b = it.language.replace(Regex("""\s*\[CC\]""", RegexOption.IGNORE_CASE), "").replace(Regex("""\s*#\d+"""), "").trim().lowercase()
                                            b == baseLang && !it.language.contains("[CC]", ignoreCase = true)
                                        }
                                        val alreadyHasCc = collectedSubtitles.any {
                                            val b = it.language.replace(Regex("""\s*\[CC\]""", RegexOption.IGNORE_CASE), "").replace(Regex("""\s*#\d+"""), "").trim().lowercase()
                                            b == baseLang && it.language.contains("[CC]", ignoreCase = true)
                                        }

                                        val isDuplicateVariant = (isCc && alreadyHasCc) || (!isCc && alreadyHasRegular)
                                        if (!isDuplicateVariant && collectedSubtitles.none { it.url == emission.track.url }) {
                                            val subIndex = prePlayBatchMutex.withLock {
                                                collectedSubtitles.add(emission.track)
                                                streamResult = StreamResult(collectedStreams.toList(), collectedSubtitles.toList())
                                                collectedSubtitles.size
                                            }
                                            val opt = SubtitleOption(
                                                id = "sub_$subIndex",
                                                label = emission.track.language,
                                                language = emission.track.language,
                                                url = emission.track.url,
                                                headers = emission.track.headers
                                            )
                                            val isEng = emission.track.language.contains("eng", ignoreCase = true)
                                            val shouldAutoSelect = _uiState.value.selectedSubtitle.id == "off" && (isEng || subIndex == 1)
                                            _uiState.update { state ->
                                                state.copy(
                                                    availableSubtitles = (state.availableSubtitles + opt).distinctBy { it.url ?: it.id },
                                                    selectedSubtitle = if (shouldAutoSelect) opt else state.selectedSubtitle
                                                )
                                            }
                                            if (shouldAutoSelect && opt.url != null) {
                                                loadSubtitleCues(opt.url, opt.headers)
                                            }
                                        }
                                    }
                                    is com.euthopiar.core.model.StreamEmission.StatusUpdate -> {}
                                }
                            }
                        finalizePrePlayBatch()
                    }
                }
            }

            if (fastStartJob?.isActive == true) {
                fastStartJob?.join()
            }

            if (_uiState.value.isPrePlaySourceSelectionActive) {
                val st = _uiState.value
                if (st.prePlayElapsedSeconds >= 5 && !st.isPrePlayBestServerLocked) {
                    refreshPrePlayBestCandidate(hasDebrid)
                }
                if (_uiState.value.availableServers.isEmpty()) {
                    prePlayTimerJob?.cancel()
                    prePlayTimerJob = null
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            isPrePlayAutoPlayPaused = true,
                            userError = com.euthopiar.ui.util.UserError.NoSources,
                            errorMessage = null
                        )
                    }
                }
            } else {
                if (!hasStartedPlayback && _uiState.value.availableServers.isNotEmpty()) {
                    val prefQualityStr = preferencesRepository.defaultQuality.firstOrNull() ?: "Auto"
                    val prefHeight = qualityPreferenceHeight(prefQualityStr)
                    val candidates = _uiState.value.availableServers.filter {
                        it.id !in failedServerIds && it.healthCategory != ServerHealthCategory.UNWATCHABLE
                    }
                    val bestServer = candidates.maxByOrNull {
                        scoreServerForInitialAutoPlay(it, hasDebrid, prefHeight)
                    } ?: _uiState.value.availableServers.firstOrNull { it.id !in failedServerIds }
                    if (bestServer != null) {
                        hasStartedPlayback = true
                        withContext(Dispatchers.Main) {
                            _uiState.update { it.copy(isLoading = false, userError = null, errorMessage = null, selectedServer = bestServer) }
                            playStreamSource(bestServer.streamSource, collectedSubtitles, seekToPosition = resumePosition)
                        }
                    }
                }

                if (!hasStartedPlayback && _uiState.value.availableServers.isEmpty()) {
                    android.util.Log.w("PlayerViewModel", "getStreamFlow yielded 0 streams for $targetEpisodeData")
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            userError = com.euthopiar.ui.util.UserError.NoSources,
                            errorMessage = null
                        )
                    }
                }
            }
        } catch (e: Exception) {
            if (e is kotlinx.coroutines.CancellationException) {
                throw e
            }
            android.util.Log.w("PlayerViewModel", "Stream extraction failed for $targetEpisodeData", e)
            if (!hasStartedPlayback && _uiState.value.selectedServer == null && _uiState.value.availableServers.isEmpty() && !_uiState.value.isPlaying) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        userError = e.toUserError(),
                        errorMessage = null
                    )
                }
            }
        } finally {
            _uiState.update { it.copy(isSearchingStreams = false) }
        }
    }
}

internal fun PlayerViewModel.buildMediaSource(
    source: StreamSource,
    subtitles: List<SubtitleTrack> = emptyList(),
    isOffline: Boolean = false
): MediaSource {
    val context = getApplication<Application>()
    val (cleanStreamUrl, inlineHeaders) = com.euthopiar.core.network.PlayerPlaybackNetworking.extractUrlAndInlineHeaders(source.url, source.headers)
    val uri = if (cleanStreamUrl.startsWith("/")) Uri.fromFile(java.io.File(cleanStreamUrl)) else Uri.parse(cleanStreamUrl)
    val urlLower = cleanStreamUrl.lowercase()
    val cleanUrlPath = cleanStreamUrl.substringBefore('?').substringBefore('#')

    val requestHeaders = com.euthopiar.core.network.PlayerPlaybackNetworking.sanitizeHeaders(inlineHeaders)
    val userAgent = requestHeaders.entries.firstOrNull { it.key.equals("User-Agent", ignoreCase = true) }?.value
        ?: AppUserAgent.get(context)

    val playbackHttpClient = com.euthopiar.core.network.PlayerPlaybackNetworking.createClient(webViewCookieJar)

    val okHttpDataSourceFactory = OkHttpDataSource.Factory(playbackHttpClient)
        .setUserAgent(userAgent)
        .setTransferListener(playbackTransferListener)
    okHttpDataSourceFactory.setDefaultRequestProperties(requestHeaders)

    val overridingDataSourceFactory = ResponseHeaderOverridingDataSource.Factory(
        upstreamFactory = okHttpDataSourceFactory,
        overriddenHeaders = source.responseHeaders
    )

    val isLocalFile = cleanStreamUrl.startsWith("file://") || cleanStreamUrl.startsWith("/")
    val isOfflinePlayback = isOffline || _uiState.value.isOfflinePlayback
    val isDownloaded = isOfflinePlayback ||
            downloadRepository.isMediaDownloaded(currentMediaId ?: "", currentEpisodeData)
    val hostLower = uri.host.orEmpty().lowercase()
    val isLoopback = hostLower == "127.0.0.1" || hostLower == "localhost" || hostLower == "::1" ||
            urlLower.contains("://127.0.0.1") || urlLower.contains("://localhost") || urlLower.contains("://[::1]")

    val dataSourceFactory: androidx.media3.datasource.DataSource.Factory = when {
        isLocalFile -> DefaultDataSource.Factory(context)
        isOfflinePlayback -> downloadRepository.getOfflineCacheDataSourceFactory()
        !isLoopback && isDownloaded -> downloadRepository.getCacheDataSourceFactory(requestHeaders)
        else -> DefaultDataSource.Factory(context, overridingDataSourceFactory)
    }

    val isDashSource = source.container == com.euthopiar.core.model.StreamContainer.DASH || PlayerStreamHelpers.isDashStream(cleanStreamUrl, source.container)
    val cleanUrl = cleanStreamUrl.substringBefore('#')
    val playUri = if (cleanStreamUrl.startsWith("http://", ignoreCase = true) || cleanStreamUrl.startsWith("https://", ignoreCase = true)) {
        Uri.parse(cleanUrl)
    } else {
        uri
    }

    val subtitleConfigs = PlayerExoConfigHelper.buildSubtitleConfigurations(subtitles)

    val isLive = source.isLive || currentType == MediaType.LIVE_TV || isCurrentLiveStream
    val isHlsDetected = source.isM3u8 || PlayerStreamHelpers.looksLikeHlsUrl(cleanStreamUrl, requestHeaders, source.responseHeaders) ||
            (isLive && !cleanUrlPath.lowercase().endsWith(".mpd") && !cleanUrlPath.lowercase().endsWith(".ts"))

    val mediaItem = MediaItem.Builder()
        .setUri(playUri)
        .apply {
            if (isLocalFile) {
                PlayerExoConfigHelper.detectLocalMediaMimeType(cleanStreamUrl)?.let { setMimeType(it) }
            }
            val contentType = (source.responseHeaders["Content-Type"]
                ?: requestHeaders.entries.firstOrNull { it.key.equals("Content-Type", ignoreCase = true) }?.value)?.lowercase()
            when {
                isHlsDetected -> {
                    setMimeType(MimeTypes.APPLICATION_M3U8)
                }
                source.container == com.euthopiar.core.model.StreamContainer.DASH || PlayerStreamHelpers.isDashStream(cleanStreamUrl, source.container) || contentType?.contains("dash") == true || contentType?.contains("mpd") == true -> {
                    setMimeType(MimeTypes.APPLICATION_MPD)
                }
            }
        }
        .apply {
            source.drm?.let { drm ->
                setDrmConfiguration(PlayerExoConfigHelper.buildDrmConfiguration(drm))
            }
        }
        .setSubtitleConfigurations(subtitleConfigs)
        .build()

    android.util.Log.d("PlayerViewModel", "buildMediaSource: url=$cleanStreamUrl, isM3u8=${source.isM3u8}, isHlsDetected=$isHlsDetected")

    // 2. Format Sniffing & MediaSource Dispatch
    return when {
        // HLS (Adaptive Master Playlists & Media Playlists)
        source.container == com.euthopiar.core.model.StreamContainer.HLS || isHlsDetected || mediaItem.localConfiguration?.mimeType == MimeTypes.APPLICATION_M3U8 -> {
            val loadErrorPolicy = object : androidx.media3.exoplayer.upstream.DefaultLoadErrorHandlingPolicy() {
                override fun getRetryDelayMsFor(loadErrorInfo: androidx.media3.exoplayer.upstream.LoadErrorHandlingPolicy.LoadErrorInfo): Long {
                    return if (loadErrorInfo.errorCount <= 3) 300L else androidx.media3.common.C.TIME_UNSET
                }
                override fun getMinimumLoadableRetryCount(dataType: Int): Int = 3
            }
            HlsMediaSource.Factory(DisguisedHlsDataSource.Factory(dataSourceFactory, cleanStreamUrl, requestHeaders))
                .setLoadErrorHandlingPolicy(loadErrorPolicy)
                .createMediaSource(mediaItem)
        }
        // MPEG-DASH
        source.container == com.euthopiar.core.model.StreamContainer.DASH || PlayerStreamHelpers.isDashStream(cleanStreamUrl, source.container) ||
                mediaItem.localConfiguration?.mimeType == MimeTypes.APPLICATION_MPD -> {
            DashMediaSource.Factory(dataSourceFactory)
                .setManifestParser(SanitizingDashManifestParser())
                .createMediaSource(mediaItem)
        }
        // Direct Progressive MP4 / MKV / WebM / Cloud Download Links
        else -> {
            val isLiveStream = source.isLive || currentType == MediaType.LIVE_TV || isCurrentLiveStream
            val isSequential = !isLocalFile && !isOfflinePlayback && !isDownloaded && !isLiveStream &&
                    com.euthopiar.ui.player.sequential.SequentialStreamManager.isSequentialStream(
                        cleanStreamUrl,
                        source.container,
                        source.responseHeaders,
                        isLive = isLiveStream
                    )

            if (isSequential) {
                android.util.Log.i("PlayerViewModel", "Using SequentialStreamEngine for cloud progressive stream: $cleanStreamUrl")
                val session = com.euthopiar.ui.player.sequential.SequentialStreamManager.getOrCreateSession(
                    context = context,
                    url = cleanStreamUrl,
                    headers = requestHeaders,
                    okHttpClient = streamingHttpClient
                )
                val seqDataSourceFactory = com.euthopiar.ui.player.sequential.SequentialStreamDataSource.Factory(session, playbackTransferListener)
                val seqExtractorsFactory = com.euthopiar.ui.player.sequential.SequentialMatroskaExtractorsFactory(session)
                return ProgressiveMediaSource.Factory(seqDataSourceFactory, seqExtractorsFactory)
                    .createMediaSource(mediaItem)
            }

            val progressiveExtractorsFactory: ExtractorsFactory = if (isLocalFile) {
                val filePath = if (source.url.startsWith("file://")) {
                    Uri.parse(source.url).path ?: source.url.removePrefix("file://")
                } else {
                    source.url
                }
                val localFile = java.io.File(filePath)
                val knownDurationUs = if (_uiState.value.durationMs > 0L) {
                    _uiState.value.durationMs * 1000L
                } else {
                    try {
                        val retriever = MediaMetadataRetriever()
                        retriever.setDataSource(localFile.absolutePath)
                        val durStr = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                        val parsedMs = durStr?.toLongOrNull() ?: 0L
                        retriever.release()
                        if (parsedMs > 0L) {
                            _uiState.update { it.copy(durationMs = parsedMs) }
                            parsedMs * 1000L
                        } else 0L
                    } catch (_: Exception) {
                        0L
                    }
                }
                val container = sniffContainer(localFile)
                when (container) {
                    ContainerType.TS -> {
                        val tsIndex = getOrBuildTsIndex(localFile, knownDurationUs)
                        ExtractorsFactory {
                            val list = mutableListOf<Extractor>()
                            list.add(IndexedTsExtractor(tsIndex))
                            list.addAll(PlayerExoConfigHelper.createDefaultExtractorsFactory().createExtractors())
                            list.toTypedArray()
                        }
                    }
                    ContainerType.FMP4 -> {
                        SeekableExtractorsFactory(knownDurationUs, localFile)
                    }
                    else -> {
                        PlayerExoConfigHelper.createDefaultExtractorsFactory()
                    }
                }
            } else if (isLoopback) {
                android.util.Log.i("PlayerViewModel", "Using LoopbackMatroskaExtractorsFactory for loopback P2P torrent stream: $cleanStreamUrl")
                val torrentFileSize = com.euthopiar.core.p2p.P2pStreamingEngine.activeStreamFileSize
                com.euthopiar.ui.player.sequential.LoopbackMatroskaExtractorsFactory(
                    totalContentLengthProvider = {
                        if (torrentFileSize > 0L) torrentFileSize else (_uiState.value.durationMs * 1000L)
                    },
                    durationMsProvider = {
                        _uiState.value.durationMs
                    }
                )
            } else {
                PlayerExoConfigHelper.createDefaultExtractorsFactory()
            }
            ProgressiveMediaSource.Factory(dataSourceFactory, progressiveExtractorsFactory)
                .createMediaSource(mediaItem)
        }
    }
}

internal fun PlayerViewModel.extractP2pStreamRequest(
    rawUrl: String?,
    fallbackInfoHash: String? = null,
    defaultFileIdx: Int? = null,
    defaultSeason: Int? = null,
    defaultEpisode: Int? = null,
    trackers: List<String> = emptyList()
): com.euthopiar.core.p2p.P2pStreamRequest? =
    com.euthopiar.core.p2p.extractP2pStreamRequest(rawUrl, fallbackInfoHash, defaultFileIdx, defaultSeason, defaultEpisode, trackers)

internal fun PlayerViewModel.playStreamSource(
    source: StreamSource,
    subtitles: List<SubtitleTrack>,
    seekToPosition: Long? = null,
    isOffline: Boolean = false
) {
    try {
        com.euthopiar.core.network.PlayerPlaybackNetworking.cancelLoopbackPlaybackCalls()
    } catch (_: Throwable) {}
    sourcePrepJob?.cancel()
    sourcePrepJob = null
    fastStartJob?.cancel()
    fastStartJob = null
    _uiState.update { it.copy(userError = null, errorMessage = null) }

    val activeScraper = com.euthopiar.core.js.JsPluginStorage.getInstanceOrNull()?.scrapersFlow?.value?.find {
        it.name.equals(currentProvider, ignoreCase = true) || it.id.equals(currentProvider, ignoreCase = true)
    }
    currentCanonicalStream = com.euthopiar.core.model.CanonicalStream(
        mediaId = currentMediaId.orEmpty(),
        title = _uiState.value.mediaTitle,
        uri = source.url,
        headers = source.headers,
        responseHeaders = source.responseHeaders,
        quality = source.resolutionLabel.ifBlank { source.quality }.ifBlank { "Auto" },
        isM3u8 = source.isM3u8,
        repoId = activeScraper?.canonicalRepoId,
        pluginId = activeScraper?.id ?: currentProvider
    )

    val cleanUrl = source.url.trim()
    val isHttp = cleanUrl.startsWith("http://", ignoreCase = true) || cleanUrl.startsWith("https://", ignoreCase = true)
    val isTorrent = cleanUrl.startsWith("magnet:", ignoreCase = true) ||
            cleanUrl.startsWith("torrent://", ignoreCase = true) ||
            cleanUrl.startsWith("torrent:", ignoreCase = true) ||
            com.euthopiar.core.p2p.extractP2pStreamRequest(cleanUrl, source.infoHash) != null
    val isP2pOrTorrent = isTorrent || (_uiState.value.selectedServer?.isTorrent == true) || !source.infoHash.isNullOrBlank()

    if (!isOffline && !userExplicitServerSelection && !isP2pOrTorrent) {
        val selServer = _uiState.value.selectedServer
        val cachedLatency = probedLatencies[source.url]
        val isUnwatchable = selServer?.healthCategory == ServerHealthCategory.UNWATCHABLE ||
                cachedLatency?.second == ServerHealthCategory.UNWATCHABLE
        if (isUnwatchable) {
            if (selServer != null) failedServerIds.add(selServer.id)
            triggerFailover("Source unreachable")
            return
        }
    }

    if (!isTorrent && !source.url.startsWith("http://127.0.0.1") && !source.url.startsWith("http://localhost") && !source.url.startsWith("http://[::1]")) {
        try {
            com.euthopiar.core.p2p.P2pStreamingEngine.stopStream()
        } catch (_: Throwable) {}
        p2pStateJob?.cancel()
    }

    val urlLower = source.url.lowercase()
    val isLoopback = urlLower.contains("://127.0.0.1") || urlLower.contains("://localhost") || urlLower.contains("://[::1]")
    val isLive = source.isLive || currentType == MediaType.LIVE_TV || isCurrentLiveStream
    val isAmbiguousHttp = isHttp && !isLoopback && !isLive && !source.isM3u8 &&
            !urlLower.contains(".m3u8") &&
            !urlLower.contains(".mpd") &&
            !urlLower.contains(".mp4") &&
            !urlLower.contains(".mkv") &&
            !urlLower.contains(".webm")
    val isAddonStream = (!source.addonId.isNullOrBlank() || !source.addonName.isNullOrBlank() || isTorrent) && !isLoopback

    if (isTorrent || isAmbiguousHttp || isAddonStream) {
        sourcePrepJob = viewModelScope.launch {
            ensureActive()
            var currentSource = source

            // 1. Debrid unrestrict for magnets or info hashes
            if (isTorrent) {
                _uiState.update { it.copy(isLoading = true, isBuffering = true) }
                val debridEnabled = preferencesRepository.debridEnabled.firstOrNull() ?: false
                val activeProviderStr = if (debridEnabled) preferencesRepository.activeDebridProvider.firstOrNull() ?: "NONE" else "NONE"
                val pType = com.euthopiar.core.debrid.DebridProviderType.fromId(activeProviderStr)
                var apiKey = if (!debridEnabled) "" else when (pType) {
                    com.euthopiar.core.debrid.DebridProviderType.REAL_DEBRID -> preferencesRepository.realDebridApiKey.firstOrNull() ?: ""
                    com.euthopiar.core.debrid.DebridProviderType.ALL_DEBRID -> preferencesRepository.allDebridApiKey.firstOrNull() ?: ""
                    com.euthopiar.core.debrid.DebridProviderType.TORBOX -> preferencesRepository.torBoxApiKey.firstOrNull() ?: ""
                    com.euthopiar.core.debrid.DebridProviderType.NONE -> ""
                }
                var effectiveProvider = pType
                if (debridEnabled && apiKey.isBlank()) {
                    val rdKey = preferencesRepository.realDebridApiKey.firstOrNull() ?: ""
                    if (rdKey.isNotBlank()) {
                        apiKey = rdKey
                        effectiveProvider = com.euthopiar.core.debrid.DebridProviderType.REAL_DEBRID
                    }
                }

                val allowP2p = com.euthopiar.core.p2p.P2pSettingsRepository.isP2pEnabled()
                if (apiKey.isBlank()) {
                    if (!allowP2p) {
                        val err = "P2P streams are disabled in settings (configure Debrid or enable P2P)"
                        val srv = _uiState.value.selectedServer
                        if (srv != null) failedServerIds.add(srv.id)
                        if (_uiState.value.smartFailoverEnabled) {
                            triggerFailover(err)
                        } else {
                            showToast(err)
                            _uiState.update { it.copy(isLoading = false, isBuffering = false, userError = com.euthopiar.ui.util.UserError.SourceUnavailable, errorMessage = err) }
                        }
                        return@launch
                    }
                    // Route through P2P Streaming Engine when no Debrid key is present
                    val p2pRequest = extractP2pStreamRequest(
                        rawUrl = currentSource.url,
                        fallbackInfoHash = currentSource.infoHash,
                        defaultFileIdx = currentSource.fileIdx,
                        defaultSeason = currentSource.season,
                        defaultEpisode = currentSource.episode,
                        trackers = currentSource.trackers
                    )
                    if (p2pRequest == null) {
                        val err = "Real-Debrid API Key required or invalid torrent link"
                        val srv = _uiState.value.selectedServer
                        if (srv != null) failedServerIds.add(srv.id)
                        if (_uiState.value.smartFailoverEnabled) {
                            triggerFailover(err)
                        } else {
                            showToast(err)
                            _uiState.update { it.copy(isLoading = false, isBuffering = false, userError = com.euthopiar.ui.util.UserError.SourceUnavailable, errorMessage = err) }
                        }
                        return@launch
                    }

                    try {
                        _uiState.update { it.copy(isLoading = true, isBuffering = true) }
                        val loopbackUrl = startP2pStreamWithTimeout(p2pRequest)
                        ensureActive()
                        observeP2pEngineState()
                        currentSource = currentSource.copy(url = loopbackUrl)
                    } catch (e: Exception) {
                        if (e is kotlinx.coroutines.CancellationException) throw e
                        val err = e.message ?: "Failed to start P2P stream"
                        val srv = _uiState.value.selectedServer
                        if (srv != null) failedServerIds.add(srv.id)
                        if (_uiState.value.smartFailoverEnabled) {
                            triggerFailover(err)
                        } else {
                            showToast(err)
                            _uiState.update { it.copy(isLoading = false, isBuffering = false, userError = com.euthopiar.ui.util.UserError.SourceUnavailable, errorMessage = err) }
                        }
                        return@launch
                    }
                } else {
                    val resolveResult = withContext(Dispatchers.IO) {
                        com.euthopiar.core.debrid.DebridManager.getInstance().resolveStream(
                            providerType = effectiveProvider,
                            apiKey = apiKey,
                            linkOrMagnet = currentSource.url,
                            fileIdx = currentSource.fileIdx,
                            season = currentSource.season,
                            episode = currentSource.episode,
                            originalResolutionLabel = currentSource.resolutionLabel.takeIf { it.isNotBlank() && !it.equals("Auto", ignoreCase = true) },
                            originalQuality = currentSource.quality.takeIf { it.isNotBlank() && !it.equals("Auto", ignoreCase = true) }
                        )
                    }
                    ensureActive()

                    if (resolveResult.isSuccess) {
                        val resolved = resolveResult.getOrThrow()
                        currentSource = resolved.copy(
                            addonId = currentSource.addonId,
                            addonName = currentSource.addonName,
                            container = if (currentSource.container != com.euthopiar.core.model.StreamContainer.AUTO) currentSource.container else resolved.container
                        )
                    } else {
                        // If Debrid resolution fails, attempt fallback to native P2P engine only if P2P is allowed
                        val p2pRequest = if (allowP2p) {
                            extractP2pStreamRequest(
                                rawUrl = currentSource.url,
                                fallbackInfoHash = currentSource.infoHash,
                                defaultFileIdx = currentSource.fileIdx,
                                defaultSeason = currentSource.season,
                                defaultEpisode = currentSource.episode,
                                trackers = currentSource.trackers
                            )
                        } else null
                        if (p2pRequest != null) {
                            try {
                                val loopbackUrl = startP2pStreamWithTimeout(p2pRequest)
                                ensureActive()
                                observeP2pEngineState()
                                currentSource = currentSource.copy(url = loopbackUrl)
                            } catch (p2pErr: Exception) {
                                if (p2pErr is kotlinx.coroutines.CancellationException) throw p2pErr
                                val err = if (p2pErr is P2pStartTimeoutException) {
                                    p2pErr.message ?: "No active P2P peers found"
                                } else {
                                    resolveResult.exceptionOrNull()?.message ?: "Debrid resolution failed"
                                }
                                val srv = _uiState.value.selectedServer
                                if (srv != null) failedServerIds.add(srv.id)
                                if (_uiState.value.smartFailoverEnabled) {
                                    triggerFailover(err)
                                } else {
                                    showToast(if (p2pErr is P2pStartTimeoutException) err else "Debrid resolution failed: $err")
                                    _uiState.update { it.copy(isLoading = false, isBuffering = false, userError = com.euthopiar.ui.util.UserError.SourceUnavailable, errorMessage = err) }
                                }
                                return@launch
                            }
                        } else {
                            val err = resolveResult.exceptionOrNull()?.message
                                ?: if (!allowP2p) "Debrid failed (P2P fallback disabled)" else "Unknown Debrid error"
                            val srv = _uiState.value.selectedServer
                            if (srv != null) failedServerIds.add(srv.id)
                            if (_uiState.value.smartFailoverEnabled) {
                                triggerFailover(err)
                            } else {
                                showToast(if (!allowP2p) err else "Debrid resolution failed: $err")
                                _uiState.update { it.copy(isLoading = false, isBuffering = false, userError = com.euthopiar.ui.util.UserError.SourceUnavailable, errorMessage = err) }
                            }
                            return@launch
                        }
                    }
                }
            }

            // 2. Active HEAD probe and byte-sniffing for ambiguous HTTP URLs to detect HLS/DASH playlists
            val effectiveUrlLower = currentSource.url.lowercase()
            val isEffectiveLoopback = effectiveUrlLower.contains("://127.0.0.1") ||
                    effectiveUrlLower.contains("://localhost") ||
                    effectiveUrlLower.contains("://[::1]")
            val isProbeLive = currentSource.isLive || currentType == MediaType.LIVE_TV || isCurrentLiveStream
            if (!isEffectiveLoopback && !isProbeLive && currentSource.url.startsWith("http", ignoreCase = true) && !currentSource.isM3u8 &&
                !effectiveUrlLower.contains(".m3u8") && !effectiveUrlLower.contains(".mpd") &&
                !effectiveUrlLower.contains(".mp4") && !effectiveUrlLower.contains(".mkv") &&
                !effectiveUrlLower.contains(".webm")) {
                val (cleanProbeUrl, rawProbeHeaders) = com.euthopiar.core.network.PlayerPlaybackNetworking.extractUrlAndInlineHeaders(currentSource.url, currentSource.headers)
                val safeProbeHeaders = com.euthopiar.core.network.PlayerPlaybackNetworking.sanitizeHeaders(rawProbeHeaders)
                var shouldPeekBytes = false
                try {
                    val probeRequest = Request.Builder()
                        .url(cleanProbeUrl)
                        .head()
                        .apply {
                            safeProbeHeaders.forEach { (k, v) -> addHeader(k, v) }
                        }
                        .build()
                    val response = withContext(Dispatchers.IO) {
                        com.euthopiar.core.network.PlayerPlaybackNetworking.probeHttpClient.newCall(probeRequest).execute()
                    }
                    val statusCode = response.code
                    if (statusCode == 403) {
                        response.close()
                        shouldPeekBytes = true
                    } else if (!userExplicitServerSelection && (statusCode in listOf(404, 410) || statusCode >= 500)) {
                        response.close()
                        val selServer = _uiState.value.selectedServer
                        if (selServer != null) failedServerIds.add(selServer.id)
                        triggerFailover("Source unreachable")
                        return@launch
                    }

                    if (!shouldPeekBytes) {
                        val ct = response.header("Content-Type")?.lowercase() ?: ""
                        val finalUrl = response.request.url.toString().lowercase()
                        val isSuccessful = response.isSuccessful
                        response.close()

                        if (isSuccessful && ct.contains("text/html")) {
                            try {
                                val resolver = com.euthopiar.core.browser.HeadlessWebResolver.getInstance(getApplication())
                                val resolveRes = resolver.resolve(
                                    com.euthopiar.core.browser.BrowserResolveRequest(
                                        url = currentSource.url,
                                        headers = currentSource.headers,
                                        urlSniffRegex = Regex("""\.(?:m3u8|mpd|mp4|mkv)(?:\?|$|#)|(?:master|playlist|index)\.(?:m3u8|txt)|/hls/""", RegexOption.IGNORE_CASE),
                                        stopOnFirstMediaMatch = true,
                                        timeoutMs = 12000L
                                    )
                                )
                                val sniffed = resolveRes.sniffedMedia.firstOrNull { !it.isSubtitles } ?: resolveRes.sniffedMedia.firstOrNull()
                                val sniffedUrl = sniffed?.url ?: resolveRes.sniffedUrls.firstOrNull()
                                if (sniffedUrl != null) {
                                    val isHls = sniffedUrl.contains(".m3u8", ignoreCase = true) ||
                                            sniffedUrl.contains("/hls/", ignoreCase = true) ||
                                            sniffed?.mimeType?.contains("mpegurl", ignoreCase = true) == true
                                    currentSource = currentSource.copy(
                                        url = sniffedUrl,
                                        headers = currentSource.headers + (sniffed?.headers ?: emptyMap()),
                                        isM3u8 = isHls
                                    )
                                }
                            } catch (_: Throwable) {}
                        }

                        val confirmedKnownFormat = isSuccessful && (
                                ct.contains("video/mp4") || ct.contains("video/x-matroska") ||
                                ct.contains("video/webm") || finalUrl.contains(".mp4") ||
                                finalUrl.contains(".mkv") || finalUrl.contains(".webm")
                        )

                        if (isSuccessful && (ct.contains("mpegurl") || ct.contains("m3u8") || finalUrl.contains(".m3u8"))) {
                            currentSource = currentSource.copy(isM3u8 = true)
                        } else if (isSuccessful && (ct.contains("dash") || ct.contains("mpd") || finalUrl.contains(".mpd"))) {
                            currentSource = currentSource.copy(headers = currentSource.headers + ("Content-Type" to "application/dash+xml"))
                        } else if (!confirmedKnownFormat) {
                            shouldPeekBytes = true
                        }
                    }
                } catch (e: Throwable) {
                    if (e is kotlinx.coroutines.CancellationException) throw e
                    shouldPeekBytes = true
                }

                if (shouldPeekBytes && !currentSource.isM3u8) {
                    try {
                        val (cleanPeekUrl, rawPeekHeaders) = com.euthopiar.core.network.PlayerPlaybackNetworking.extractUrlAndInlineHeaders(currentSource.url, currentSource.headers)
                        val safePeekHeaders = com.euthopiar.core.network.PlayerPlaybackNetworking.sanitizeHeaders(rawPeekHeaders)
                        val peekRequest = Request.Builder()
                            .url(cleanPeekUrl)
                            .header("Range", "bytes=0-127")
                            .apply {
                                safePeekHeaders.forEach { (k, v) ->
                                    if (!k.equals("Range", ignoreCase = true)) {
                                        addHeader(k, v)
                                    }
                                }
                            }
                            .build()
                        val peekResponse = withContext(Dispatchers.IO) {
                            com.euthopiar.core.network.PlayerPlaybackNetworking.probeHttpClient.newCall(peekRequest).execute()
                        }
                        val peekStatusCode = peekResponse.code
                        if (!userExplicitServerSelection && (peekStatusCode in listOf(403, 404, 410) || peekStatusCode >= 500)) {
                            peekResponse.close()
                            val selServer = _uiState.value.selectedServer
                            if (selServer != null) failedServerIds.add(selServer.id)
                            triggerFailover("Source unreachable")
                            return@launch
                        }
                        val peekCt = peekResponse.header("Content-Type")?.lowercase() ?: ""
                        val peekFinalUrl = peekResponse.request.url.toString().lowercase()
                        val peekBody = peekResponse.body
                        if (peekBody != null) {
                            val peekBytes = ByteArray(128)
                            val bytesRead = peekBody.byteStream().use { stream ->
                                var total = 0
                                while (total < 128) {
                                    val r = stream.read(peekBytes, total, 128 - total)
                                    if (r == -1) break
                                    total += r
                                }
                                total
                            }
                            peekResponse.close()
                            if (bytesRead > 0) {
                                val peekText = String(peekBytes, 0, bytesRead, Charsets.UTF_8)
                                val trimmed = peekText.trimStart('\uFEFF', ' ', '\t', '\r', '\n')
                                if (peekCt.contains("text/html") || trimmed.startsWith("<!DOCTYPE", ignoreCase = true) || trimmed.startsWith("<html", ignoreCase = true)) {
                                    try {
                                        val resolver = com.euthopiar.core.browser.HeadlessWebResolver.getInstance(getApplication())
                                        val resolveRes = resolver.resolve(
                                            com.euthopiar.core.browser.BrowserResolveRequest(
                                                url = currentSource.url,
                                                headers = currentSource.headers,
                                                urlSniffRegex = Regex("""\.(?:m3u8|mpd|mp4|mkv)(?:\?|$|#)|(?:master|playlist|index)\.(?:m3u8|txt)|/hls/""", RegexOption.IGNORE_CASE),
                                                stopOnFirstMediaMatch = true,
                                                timeoutMs = 12000L
                                            )
                                        )
                                        val sniffed = resolveRes.sniffedMedia.firstOrNull { !it.isSubtitles } ?: resolveRes.sniffedMedia.firstOrNull()
                                        val sniffedUrl = sniffed?.url ?: resolveRes.sniffedUrls.firstOrNull()
                                        if (sniffedUrl != null) {
                                            val isHls = sniffedUrl.contains(".m3u8", ignoreCase = true) ||
                                                    sniffedUrl.contains("/hls/", ignoreCase = true) ||
                                                    sniffed?.mimeType?.contains("mpegurl", ignoreCase = true) == true
                                            currentSource = currentSource.copy(
                                                url = sniffedUrl,
                                                headers = currentSource.headers + (sniffed?.headers ?: emptyMap()),
                                                isM3u8 = isHls
                                            )
                                        }
                                    } catch (_: Throwable) {}
                                } else if (trimmed.startsWith("#EXTM3U") || peekText.contains("#EXTM3U") || peekText.contains("#EXT-X-") ||
                                    peekCt.contains("mpegurl") || peekCt.contains("m3u8") || peekFinalUrl.contains(".m3u8")) {
                                    currentSource = currentSource.copy(isM3u8 = true)
                                } else if (peekText.contains("<MPD", ignoreCase = true) || peekCt.contains("dash") || peekCt.contains("mpd") || peekFinalUrl.contains(".mpd")) {
                                    currentSource = currentSource.copy(headers = currentSource.headers + ("Content-Type" to "application/dash+xml"))
                                }
                            }
                        } else {
                            peekResponse.close()
                            if (peekCt.contains("mpegurl") || peekCt.contains("m3u8") || peekFinalUrl.contains(".m3u8")) {
                                currentSource = currentSource.copy(isM3u8 = true)
                            } else if (peekCt.contains("dash") || peekCt.contains("mpd") || peekFinalUrl.contains(".mpd")) {
                                currentSource = currentSource.copy(headers = currentSource.headers + ("Content-Type" to "application/dash+xml"))
                            }
                        }
                    } catch (e: Throwable) {
                        if (e is kotlinx.coroutines.CancellationException) throw e
                        // Keep source as-is on peek failure
                    }
                }
            }

            val (rawCleanUrl, inlineHeaders) = com.euthopiar.core.network.PlayerPlaybackNetworking.extractUrlAndInlineHeaders(
                currentSource.url,
                currentSource.headers
            )
            val cleanSeqUrl = rawCleanUrl.substringBefore('#')
            val sanitizedHeaders = com.euthopiar.core.network.PlayerPlaybackNetworking.sanitizeHeaders(inlineHeaders).toMutableMap()
            if (sanitizedHeaders.keys.none { it.equals("User-Agent", ignoreCase = true) }) {
                sanitizedHeaders["User-Agent"] = AppUserAgent.get(getApplication())
            }
            currentSource = currentSource.copy(url = cleanSeqUrl, headers = sanitizedHeaders)

            val isExplicitVod = currentType == MediaType.MOVIE || currentType == MediaType.TV_SERIES || currentType == MediaType.ANIME || currentEpisodeData != null
            val isLiveTv = if (isExplicitVod && !currentSource.isLive) {
                false
            } else {
                currentSource.isLive || currentType == MediaType.LIVE_TV ||
                        currentSource.url.contains("stremio_type:channel", ignoreCase = true) ||
                        currentSource.url.contains("stremio_type:tv_channel", ignoreCase = true) ||
                        currentSource.url.contains("stremio_type:live", ignoreCase = true)
            }
            isCurrentLiveStream = isLiveTv
            val effectiveSeek = if (isLiveTv) 0L else seekToPosition

            if (exoPlayer == null) {
                awaitReadyPlayer() ?: return@launch
            }
            ensureActive()
            playStreamSourceInternal(currentSource, subtitles, effectiveSeek, isOffline)
        }
        return
    }

    val (rawCleanUrl, inlineHeaders) = com.euthopiar.core.network.PlayerPlaybackNetworking.extractUrlAndInlineHeaders(
        source.url,
        source.headers
    )
    val cleanSeqUrl = rawCleanUrl.substringBefore('#')
    val sanitizedHeaders = com.euthopiar.core.network.PlayerPlaybackNetworking.sanitizeHeaders(inlineHeaders).toMutableMap()
    if (sanitizedHeaders.keys.none { it.equals("User-Agent", ignoreCase = true) }) {
        sanitizedHeaders["User-Agent"] = AppUserAgent.get(getApplication())
    }
    val cleanSource = source.copy(url = cleanSeqUrl, headers = sanitizedHeaders)

    val isExplicitVod = currentType == MediaType.MOVIE || currentType == MediaType.TV_SERIES || currentType == MediaType.ANIME || currentEpisodeData != null
    val isLiveTv = if (isExplicitVod && !cleanSource.isLive) {
        false
    } else {
        cleanSource.isLive || currentType == MediaType.LIVE_TV ||
                cleanSource.url.contains("stremio_type:channel", ignoreCase = true) ||
                cleanSource.url.contains("stremio_type:tv_channel", ignoreCase = true) ||
                cleanSource.url.contains("stremio_type:live", ignoreCase = true)
    }
    isCurrentLiveStream = isLiveTv
    val effectiveSeek = if (isLiveTv) 0L else seekToPosition
    if (exoPlayer != null) {
        playStreamSourceInternal(cleanSource, subtitles, effectiveSeek, isOffline)
    } else {
        sourcePrepJob = viewModelScope.launch {
            awaitReadyPlayer() ?: return@launch
            ensureActive()
            playStreamSourceInternal(cleanSource, subtitles, effectiveSeek, isOffline)
        }
    }
}

internal fun PlayerViewModel.playStreamSourceInternal(
    source: StreamSource,
    subtitles: List<SubtitleTrack>,
    seekToPosition: Long? = null,
    isOffline: Boolean = false
) {
    val player = exoPlayer ?: return
    videoFrameRendered = false
    player.stop()
    continuousPlayTimeMs = 0L
    failedAudioTrackIds.clear()

    val activeScraper = com.euthopiar.core.js.JsPluginStorage.getInstanceOrNull()?.scrapersFlow?.value?.find {
        it.name.equals(currentProvider, ignoreCase = true) || it.id.equals(currentProvider, ignoreCase = true)
    }
    currentCanonicalStream = com.euthopiar.core.model.CanonicalStream(
        mediaId = currentMediaId.orEmpty(),
        title = _uiState.value.mediaTitle,
        uri = source.url,
        headers = source.headers,
        responseHeaders = source.responseHeaders,
        quality = source.resolutionLabel.ifBlank { source.quality }.ifBlank { "Auto" },
        isM3u8 = source.isM3u8,
        repoId = activeScraper?.canonicalRepoId,
        pluginId = activeScraper?.id ?: currentProvider
    )

    val mId = currentMediaId
    if (mId != null && !isOffline) {
        val mType = if (currentType == MediaType.TV_SERIES || currentType == MediaType.ANIME) "tv" else "movie"
        activeRefreshableSource = com.euthopiar.core.streams.RefreshableSource(
            scraperId = source.addonId?.removePrefix("plugin:") ?: currentProvider ?: "tmdb",
            mediaType = mType,
            videoId = mId,
            season = _uiState.value.seasonNumber,
            episode = _uiState.value.episodeNumber,
            quality = source.resolutionLabel.ifBlank { null },
            host = try { java.net.URI(source.url).host } catch (_: Exception) { null },
            name = source.serverName.ifBlank { null },
            initialUrl = source.url,
            initialHeaders = source.headers,
            imdbId = currentImdbId,
            title = _uiState.value.mediaTitle
        )
    } else {
        activeRefreshableSource = null
    }

    val effectiveSubtitles = (subtitles + source.subtitles).distinctBy { it.url }
    val mediaSource = buildMediaSource(source, effectiveSubtitles, isOffline)

    // Subtitles list
    val subtitleOptions = mutableListOf(SubtitleOption("off", "Off"))
    var defaultSubtitle: SubtitleOption? = null
    effectiveSubtitles.forEachIndexed { idx, sub ->
        val opt = SubtitleOption(
            id = "sub_$idx",
            label = sub.name ?: sub.language,
            language = sub.language,
            url = sub.url,
            headers = sub.headers
        )
        subtitleOptions.add(opt)
        if (defaultSubtitle == null && (sub.language.contains("eng", ignoreCase = true) || idx == 0)) {
            defaultSubtitle = opt
        }
    }

    val prevSelectedSubtitle = _uiState.value.selectedSubtitle
    val initialSubtitle = if (prevSelectedSubtitle.id != "off") {
        subtitleOptions.find { it.url == prevSelectedSubtitle.url }
            ?: subtitleOptions.find { !it.language.isNullOrBlank() && it.language.equals(prevSelectedSubtitle.language, ignoreCase = true) }
            ?: subtitleOptions.find { it.label.equals(prevSelectedSubtitle.label, ignoreCase = true) }
            ?: prevSelectedSubtitle
    } else {
        defaultSubtitle ?: SubtitleOption("off", "Off")
    }
    if (initialSubtitle.url != null) {
        loadSubtitleCues(initialSubtitle.url, initialSubtitle.headers)
    } else if (initialSubtitle.id == "off") {
        activeSubtitleCues = emptyList()
        _currentSubtitleText.value = null
    }

    val activeServer = _uiState.value.selectedServer
    _uiState.update {
        it.copy(
            availableSubtitles = subtitleOptions,
            selectedSubtitle = initialSubtitle,
            availableAudioTracks = listOf(AudioTrackOption("auto", "Auto (Default)", isAuto = true)),
            userError = null,
            errorMessage = null,
            isLoading = false,
            isBuffering = true,
            hasRenderedFirstFrame = false
        )
    }
    rebuildUnifiedQualityOptions()

    val trackParamsBuilder = player.trackSelectionParameters.buildUpon()
        .clearOverridesOfType(C.TRACK_TYPE_VIDEO)
        .setPreferredVideoMimeType(null)
    if (!userDefaultQuality.equals("Auto", ignoreCase = true) && sortPrefHeight > 0) {
        trackParamsBuilder.setMaxVideoSize(Int.MAX_VALUE, sortPrefHeight)
    } else {
        trackParamsBuilder.clearVideoSizeConstraints()
    }
    player.trackSelectionParameters = trackParamsBuilder.build()

    val isLoopback = source.url.contains("://127.0.0.1") || source.url.contains("://localhost") || source.url.contains("://[::1]")
    val isSeekLive = source.isLive || currentType == MediaType.LIVE_TV || isCurrentLiveStream
    val isSequential = !isSeekLive && com.euthopiar.ui.player.sequential.SequentialStreamManager.isSequentialStream(source.url, source.container, source.responseHeaders, isLive = isSeekLive)
    val isTorrentOrP2p = source.container == com.euthopiar.core.model.StreamContainer.P2P ||
            source.infoHash != null || source.url.contains("://127.0.0.1:6881") || source.url.contains("info_hash=")
    val isAddonRequiringDeferredSeek = (!source.addonId.isNullOrBlank() || !source.addonName.isNullOrBlank()) &&
            (isTorrentOrP2p || isSequential)
    val needsDeferredSeek = !isCurrentLiveStream && (isSequential || isTorrentOrP2p || isAddonRequiringDeferredSeek) && !isLoopback

    if (seekToPosition != null && seekToPosition > 0L && !isCurrentLiveStream) {
        if (needsDeferredSeek) {
            pendingDeferredSeekMs = seekToPosition
            _uiState.update { it.copy(currentPositionMs = seekToPosition) }
            player.setMediaSource(mediaSource, /* resetPosition = */ true)
        } else {
            pendingDeferredSeekMs = null
            player.setMediaSource(mediaSource, seekToPosition)
        }
    } else {
        pendingDeferredSeekMs = null
        player.setMediaSource(mediaSource, /* resetPosition = */ true)
    }
    player.prepare()
    player.playWhenReady = true
}

private class P2pStartTimeoutException(message: String) : Exception(message)

/**
 * Starts a P2P stream under a bounded 30s handshake timeout so dead swarms fail cleanly.
 */
private suspend fun PlayerViewModel.startP2pStreamWithTimeout(
    p2pRequest: com.euthopiar.core.p2p.P2pStreamRequest
): String {
    com.euthopiar.core.p2p.P2pStreamingEngine.initialize(getApplication())
    return try {
        kotlinx.coroutines.withTimeout(30_000L) {
            com.euthopiar.core.p2p.P2pStreamingEngine.startStream(p2pRequest)
        }
    } catch (_: kotlinx.coroutines.TimeoutCancellationException) {
        try {
            com.euthopiar.core.p2p.P2pStreamingEngine.stopStream(evictTorrent = true)
        } catch (_: Throwable) {}
        throw P2pStartTimeoutException(
            "No active P2P peers found — try a Direct server, a higher-seed source, or connect Debrid in Settings."
        )
    }
}
