package com.euthopiar.ui.player

import android.app.Application
import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.media3.common.C
import androidx.media3.common.PlaybackException
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.common.Timeline
import androidx.media3.common.Tracks
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.okhttp.OkHttpDataSource
import com.euthopiar.core.network.WebViewCookieJar
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.SeekParameters
import androidx.media3.common.text.CueGroup
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import com.euthopiar.core.model.EpisodeItem
import com.euthopiar.core.model.MediaType
import com.euthopiar.core.model.StreamResult
import com.euthopiar.core.repository.ProviderRepository
import com.euthopiar.data.preferences.PreferencesRepository
import com.euthopiar.ui.player.subtitles.SubtitleCue
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.withContext
import okhttp3.ConnectionPool
import okhttp3.OkHttpClient
import java.util.concurrent.TimeUnit

class PlayerViewModel(
    application: Application
) : AndroidViewModel(application) {

    internal val playbackSyncCoordinator by lazy { com.euthopiar.data.sync.supabase.PlaybackSyncCoordinator(getApplication()) }
    internal val repository: ProviderRepository = ProviderRepository.Default
    internal val downloadRepository: com.euthopiar.download.DownloadRepository =
        com.euthopiar.download.DownloadRepository.getInstance(application)
    internal val libraryRepository: com.euthopiar.data.repository.LibraryRepository =
        com.euthopiar.data.repository.LibraryRepository.getInstance(application)
    internal val preferencesRepository: PreferencesRepository =
        PreferencesRepository.getInstance(application)

    internal val persistenceScope = kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.SupervisorJob() + Dispatchers.IO)
    internal var currentPosterUrl: String? = null
    internal var currentBackdropUrl: String? = null
    internal var lastProgressSaveTimestamp: Long = 0L
    internal var lastScrobbleTimestampMs: Long = 0L
    internal var lastScrobbleAction: String? = null
    internal var lastScrobbleMediaKey: String? = null
    internal var completedScrobbleKey: String? = null
    internal var resumeDismissJob: Job? = null
    internal var currentCanonicalStream: com.euthopiar.core.model.CanonicalStream? = null
    fun getCurrentCanonicalStream(): com.euthopiar.core.model.CanonicalStream? = currentCanonicalStream

    internal val _uiState = MutableStateFlow(PlayerUiState())
    val uiState: StateFlow<PlayerUiState> = _uiState.asStateFlow()

    internal val _tvTimeline = MutableStateFlow(TvPlaybackTimeline())
    val tvTimeline: StateFlow<TvPlaybackTimeline> = _tvTimeline.asStateFlow()

    @Volatile
    internal var isTvTimelineSplitEnabled: Boolean = false
    @Volatile
    internal var isTvMode: Boolean = false
    internal val isConfirmingPrePlaySelection = java.util.concurrent.atomic.AtomicBoolean(false)

    fun setTvTimelineSplitEnabled(enabled: Boolean) {
        isTvTimelineSplitEnabled = enabled
        if (enabled) {
            isTvMode = true
            if (_uiState.value.isScreenLocked) {
                _uiState.update { it.copy(isScreenLocked = false) }
            }
        }
    }

    fun setTvMode(enabled: Boolean) {
        isTvMode = enabled
        if (enabled && _uiState.value.isScreenLocked) {
            _uiState.update { it.copy(isScreenLocked = false, controlsVisible = true) }
            resetAutoHideTimer()
        }
    }

    internal var exoPlayer: ExoPlayer? = null
    internal val _exoPlayerFlow = MutableStateFlow<ExoPlayer?>(null)
    val exoPlayerFlow: StateFlow<ExoPlayer?> = _exoPlayerFlow.asStateFlow()
    internal val playerReadyDeferred = CompletableDeferred<ExoPlayer>()
    @Volatile
    internal var isPlayerReleased: Boolean = false
    @Volatile
    internal var countdownNextEpisodeSec: Int = 10

    private data class StartupPlayerConfig(
        val bufferMb: Int,
        val hwAccel: Boolean,
        val audioPassthrough: Boolean,
        val seekSeconds: Int
    )
    internal var userDefaultQuality: String = "Auto"
    internal var streamJob: Job? = null
    internal var tickerJob: Job? = null
    internal var autoHideJob: Job? = null
    internal var toastJob: Job? = null
    internal var subtitleJob: Job? = null
    internal var p2pStateJob: Job? = null
    internal var sourcePrepJob: Job? = null
    internal var fastStartJob: Job? = null
    internal var prePlayTimerJob: Job? = null
    internal var scrubCommitJob: Job? = null
    internal var seasonEnrichJob: Job? = null
    internal var pendingInitialResumePosition: Long? = null
    internal var usePrePlaySelectionMode: Boolean = false
    internal val probeSemaphore = Semaphore(permits = 3)
    internal var currentYear: Int? = null

    internal var pre2xSpeed: Float = 1.0f
    internal var videoFrameRendered: Boolean = false
    @Volatile
    internal var pendingDeferredSeekMs: Long? = null
    internal var activeSubtitleCues: List<SubtitleCue> = emptyList()
    internal val _currentSubtitleCue = MutableStateFlow<SubtitleCue?>(null)
    val currentSubtitleCue: StateFlow<SubtitleCue?> = _currentSubtitleCue.asStateFlow()
    internal val _currentSubtitleText = MutableStateFlow<String?>(null)
    val currentSubtitleText: StateFlow<String?> = _currentSubtitleText.asStateFlow()

    internal val httpClient = OkHttpClient.Builder()
        .connectTimeout(10, java.util.concurrent.TimeUnit.SECONDS)
        .readTimeout(10, java.util.concurrent.TimeUnit.SECONDS)
        .build()

    internal val webViewCookieJar = WebViewCookieJar()

    internal var currentMediaId: String? = null
    internal var currentEpisodeData: String? = null
    internal var currentImdbId: String? = null
    internal var currentProvider: String? = null
    internal var currentType: MediaType = MediaType.MOVIE
    internal var loadedEpisodes: List<EpisodeItem> = emptyList()
    internal var streamResult: StreamResult? = null

    internal val streamingHttpClient = OkHttpClient.Builder()
        .connectionPool(ConnectionPool(12, 5, TimeUnit.MINUTES))
        .connectTimeout(8, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .retryOnConnectionFailure(true)
        .build()

    @Volatile
    internal var lastReportedTracks: Tracks? = null
    @Volatile
    internal var lastReportedManifest: Any? = null
    @Volatile
    internal var lastReportedVideoFormat: androidx.media3.common.Format? = null
    @Volatile
    internal var lastReportedAudioFormat: androidx.media3.common.Format? = null
    internal val failedServerIds = java.util.concurrent.ConcurrentHashMap.newKeySet<String>()
    internal val failedAudioTrackIds = java.util.concurrent.ConcurrentHashMap.newKeySet<String>()
    internal var pendingSeekTargetMs: Long? = null
    internal var seekDebounceJob: Job? = null
    internal var networkCallback: ConnectivityManager.NetworkCallback? = null

    internal var activeRefreshableSource: com.euthopiar.core.streams.RefreshableSource? = null
    internal var bufferingStallStartTime: Long? = null
    internal var transientIoRetryCount: Int = 0
    internal var userExplicitServerSelection: Boolean = false
    internal var isCurrentLiveStream: Boolean = false
    internal var hasStartedPlayback: Boolean = false
    internal var playbackStartTimestampMs: Long = 0L
    internal var autoUpgradedOnce: Boolean = false
    internal var userPreferredAudioLanguage: String? = null
    internal val audioDspManager by lazy { AudioDspManager(application) }
    internal var loudnessEnhancer: android.media.audiofx.LoudnessEnhancer? = null
    internal var dynamicsProcessing: android.media.audiofx.DynamicsProcessing? = null
    internal var sleepTimerJob: Job? = null
    internal var upNextJob: Job? = null
    internal var isUpNextDismissed: Boolean = false
    internal var isAutoPlayNextEnabled: Boolean = true
    internal var isAutoSkipIntroEnabled: Boolean = false
    internal var isExternalSubtitlesEnabled: Boolean = true

    internal var totalBytesLoadedCumulative: Long = 0L
    internal var lastVelocityCheckTimeMs: Long = 0L
    internal var lastBytesLoaded: Long = 0L
    internal var stallInitialBytesLoaded: Long = 0L
    internal var lastStarvationCheckTimeMs: Long = 0L
    internal var lastStarvationBytesLoaded: Long = 0L
    internal var lastSeqHighWaterMark: Long = 0L
    internal var lastActiveDownloadTimeMs: Long = 0L

    internal val playbackTransferListener = object : androidx.media3.datasource.TransferListener {
        override fun onTransferInitializing(source: androidx.media3.datasource.DataSource, dataSpec: androidx.media3.datasource.DataSpec, isNetwork: Boolean) {}
        override fun onTransferStart(source: androidx.media3.datasource.DataSource, dataSpec: androidx.media3.datasource.DataSpec, isNetwork: Boolean) {}
        override fun onBytesTransferred(source: androidx.media3.datasource.DataSource, dataSpec: androidx.media3.datasource.DataSpec, isNetwork: Boolean, bytesTransferred: Int) {
            if (bytesTransferred > 0) {
                totalBytesLoadedCumulative += bytesTransferred
            }
        }
        override fun onTransferEnd(source: androidx.media3.datasource.DataSource, dataSpec: androidx.media3.datasource.DataSpec, isNetwork: Boolean) {}
    }

    internal var currentGracePeriodMs: Long = 5_000L
    internal var lastBufferedPositionMs: Long = 0L
    internal var lastP2pBufferProgress: Float = 0f
    internal var lastPeerCount: Int = 0
    internal var starvationConsecutiveSeconds: Int = 0
    internal var continuousPlayTimeMs: Long = 0L
    internal val boostedTiersForSession = java.util.concurrent.ConcurrentHashMap.newKeySet<String>()
    internal var pendingQualityOption: VideoQualityOption? = null
    internal var pendingServerOption: ServerSourceOption? = null
    internal var currentOriginalLanguage: String? = null
    @Volatile
    internal var isUserDebridActiveCached: Boolean = false

    internal fun isUserDebridActive(): Boolean {
        if (isUserDebridActiveCached) return true
        if (com.euthopiar.core.debrid.DebridManager.hasActiveDebrid()) return true
        return false
    }

    internal suspend fun resolveUserHasDebrid(): Boolean {
        val debridEnabled = preferencesRepository.debridEnabled.firstOrNull() ?: false
        if (!debridEnabled) {
            isUserDebridActiveCached = false
            com.euthopiar.core.debrid.DebridManager.getInstance().setActiveProviders(emptyList())
            return false
        }
        val providerStr = preferencesRepository.activeDebridProvider.firstOrNull() ?: "NONE"
        val pType = com.euthopiar.core.debrid.DebridProviderType.fromId(providerStr)
        val key = when (pType) {
            com.euthopiar.core.debrid.DebridProviderType.REAL_DEBRID -> preferencesRepository.realDebridApiKey.firstOrNull() ?: ""
            com.euthopiar.core.debrid.DebridProviderType.ALL_DEBRID -> preferencesRepository.allDebridApiKey.firstOrNull() ?: ""
            com.euthopiar.core.debrid.DebridProviderType.TORBOX -> preferencesRepository.torBoxApiKey.firstOrNull() ?: ""
            com.euthopiar.core.debrid.DebridProviderType.NONE -> ""
        }
        val active = pType != com.euthopiar.core.debrid.DebridProviderType.NONE && key.isNotBlank()
        isUserDebridActiveCached = active
        if (active) {
            com.euthopiar.core.debrid.DebridManager.getInstance().setActiveProviders(
                listOf(com.euthopiar.core.debrid.DebridManager.ActiveDebridProvider(pType, true))
            )
        } else {
            com.euthopiar.core.debrid.DebridManager.getInstance().setActiveProviders(emptyList())
        }
        return active
    }

    /** User's preferred quality height, used to rank sources by "best for the user". */
    @Volatile internal var sortPrefHeight: Int = 1080

    init {
        viewModelScope.launch {
            val config = withContext(Dispatchers.IO) {
                val bufferMb = try {
                    preferencesRepository.playbackBufferSizeMb.first()
                } catch (_: Throwable) {
                    50
                }
                val hwAccel = try {
                    preferencesRepository.hardwareAccelerationEnabled.first()
                } catch (_: Throwable) {
                    true
                }
                val audioPassthrough = try {
                    preferencesRepository.audioPassthroughEnabled.first()
                } catch (_: Throwable) {
                    false
                }
                val seekSeconds = try {
                    preferencesRepository.seekIntervalSeconds.first()
                } catch (_: Throwable) {
                    10
                }
                StartupPlayerConfig(
                    bufferMb = bufferMb,
                    hwAccel = hwAccel,
                    audioPassthrough = audioPassthrough,
                    seekSeconds = seekSeconds
                )
            }
            if (!isActive || isPlayerReleased) return@launch
            initExoPlayerWithConfig(
                bufferMb = config.bufferMb,
                hwAccel = config.hwAccel,
                audioPassthrough = config.audioPassthrough,
                seekSeconds = config.seekSeconds
            )
        }
        observeUserPreferences()
        registerNetworkCallback()
        viewModelScope.launch {
            preferencesRepository.defaultQuality.collect { q ->
                sortPrefHeight = qualityPreferenceHeight(q)
            }
        }
    }

    internal fun registerNetworkCallback() {
        try {
            val cm = getApplication<Application>().getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return
            val request = NetworkRequest.Builder()
                .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
                .build()
            val callback = object : ConnectivityManager.NetworkCallback() {
                override fun onAvailable(network: Network) {
                    if (failedServerIds.isNotEmpty()) {
                        android.util.Log.i("PlayerViewModel", "Network restored: clearing ${failedServerIds.size} failed server IDs")
                        failedServerIds.clear()
                    }
                }
            }
            cm.registerNetworkCallback(request, callback)
            networkCallback = callback
        } catch (_: Throwable) {
            // Ignore in restricted sandbox or unit test
        }
    }

    internal fun unregisterNetworkCallback() {
        try {
            networkCallback?.let { cb ->
                val cm = getApplication<Application>().getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
                cm?.unregisterNetworkCallback(cb)
            }
        } catch (_: Throwable) {}
        networkCallback = null
    }

    internal fun observeUserPreferences() {
        viewModelScope.launch {
            preferencesRepository.subtitleSizeSp.collect { size ->
                _uiState.update { it.copy(subtitleSizeSp = size) }
            }
        }
        viewModelScope.launch {
            preferencesRepository.subtitleBackgroundEnabled.collect { bgEnabled ->
                _uiState.update { it.copy(subtitleBackgroundEnabled = bgEnabled) }
            }
        }
        viewModelScope.launch {
            preferencesRepository.subtitleColor.collect { color ->
                _uiState.update { it.copy(subtitleColor = color) }
            }
        }
        viewModelScope.launch {
            preferencesRepository.subtitleOutline.collect { outline ->
                _uiState.update { it.copy(subtitleOutline = outline) }
            }
        }
        viewModelScope.launch {
            preferencesRepository.seekIntervalSeconds.collect { interval ->
                _uiState.update { it.copy(seekIntervalSeconds = interval) }
            }
        }
        viewModelScope.launch {
            preferencesRepository.defaultQuality.collect { q ->
                userDefaultQuality = q
            }
        }
        viewModelScope.launch {
            preferencesRepository.autoPlayNextEpisode.collect { enabled ->
                isAutoPlayNextEnabled = enabled
                if (!enabled && upNextJob != null) {
                    upNextJob?.cancel()
                    upNextJob = null
                    _uiState.update { it.copy(showUpNextCard = false) }
                }
            }
        }
        viewModelScope.launch {
            preferencesRepository.countdownNextEpisodeSeconds.collect { sec ->
                countdownNextEpisodeSec = sec
                _uiState.update { it.copy(upNextCountdownSeconds = sec) }
            }
        }
        viewModelScope.launch {
            preferencesRepository.autoSkipIntro.collect { enabled ->
                isAutoSkipIntroEnabled = enabled
            }
        }
        viewModelScope.launch {
            preferencesRepository.skipIntroDurationSeconds.collect { durSec ->
                _uiState.update { it.copy(skipIntroSeconds = durSec) }
            }
        }
        viewModelScope.launch {
            preferencesRepository.skipOutroDurationSeconds.collect { durSec ->
                _uiState.update { it.copy(skipOutroSeconds = durSec) }
            }
        }
        viewModelScope.launch {
            preferencesRepository.externalSubtitlesEnabled.collect { enabled ->
                isExternalSubtitlesEnabled = enabled
            }
        }
        viewModelScope.launch {
            preferencesRepository.smartFailoverEnabled.collect { enabled ->
                _uiState.update { it.copy(smartFailoverEnabled = enabled) }
            }
        }
        viewModelScope.launch {
            kotlinx.coroutines.flow.combine(
                preferencesRepository.debridEnabled,
                preferencesRepository.activeDebridProvider,
                preferencesRepository.realDebridApiKey,
                preferencesRepository.allDebridApiKey,
                preferencesRepository.torBoxApiKey
            ) { debridEnabled, providerStr, rdKey, adKey, tbKey ->
                if (!debridEnabled) {
                    isUserDebridActiveCached = false
                    com.euthopiar.core.debrid.DebridManager.getInstance().setActiveProviders(emptyList())
                    return@combine
                }
                val pType = com.euthopiar.core.debrid.DebridProviderType.fromId(providerStr)
                val key = when (pType) {
                    com.euthopiar.core.debrid.DebridProviderType.REAL_DEBRID -> rdKey
                    com.euthopiar.core.debrid.DebridProviderType.ALL_DEBRID -> adKey
                    com.euthopiar.core.debrid.DebridProviderType.TORBOX -> tbKey
                    com.euthopiar.core.debrid.DebridProviderType.NONE -> ""
                }
                val active = pType != com.euthopiar.core.debrid.DebridProviderType.NONE && key.isNotBlank()
                isUserDebridActiveCached = active
                if (active) {
                    com.euthopiar.core.debrid.DebridManager.getInstance().setActiveProviders(
                        listOf(com.euthopiar.core.debrid.DebridManager.ActiveDebridProvider(pType, true))
                    )
                } else {
                    com.euthopiar.core.debrid.DebridManager.getInstance().setActiveProviders(emptyList())
                }
            }.collect { }
        }
    }

    internal fun initExoPlayerWithConfig(
        bufferMb: Int,
        hwAccel: Boolean,
        audioPassthrough: Boolean,
        seekSeconds: Int
    ) {
        if (isPlayerReleased) return
        val context = getApplication<Application>()

        val loadControl = PlayerExoConfigHelper.createAdaptiveLoadControl(context, bufferMb)
        val renderersFactory = PlayerExoConfigHelper.createRenderersFactory(context, audioPassthrough, hwAccel)
        val trackSelector = PlayerExoConfigHelper.createTrackSelector(context)

        val okHttpDataSourceFactory = OkHttpDataSource.Factory(com.euthopiar.core.network.PlayerPlaybackNetworking.playbackHttpClient)
        val overridingDataSourceFactory = ResponseHeaderOverridingDataSource.Factory(okHttpDataSourceFactory)

        val extractorsFactory = PlayerExoConfigHelper.createDefaultExtractorsFactory()

        val mediaSourceFactory = DefaultMediaSourceFactory(context, extractorsFactory)
            .setDataSourceFactory(DefaultDataSource.Factory(context, overridingDataSourceFactory))

        val audioAttributes = androidx.media3.common.AudioAttributes.Builder()
            .setUsage(C.USAGE_MEDIA)
            .setContentType(C.AUDIO_CONTENT_TYPE_MOVIE)
            .build()

        val hasWakeLock = try {
            androidx.core.content.ContextCompat.checkSelfPermission(
                context,
                android.Manifest.permission.WAKE_LOCK
            ) == android.content.pm.PackageManager.PERMISSION_GRANTED
        } catch (_: Throwable) {
            false
        }

        val player = ExoPlayer.Builder(context, renderersFactory)
            .setLoadControl(loadControl)
            .setTrackSelector(trackSelector)
            .setMediaSourceFactory(mediaSourceFactory)
            .setAudioAttributes(audioAttributes, true)
            .setHandleAudioBecomingNoisy(true)
            .apply {
                if (hasWakeLock) {
                    try {
                        setWakeMode(C.WAKE_MODE_NETWORK)
                    } catch (_: Throwable) {}
                }
            }
            .setSeekBackIncrementMs(seekSeconds * 1000L)
            .setSeekForwardIncrementMs(seekSeconds * 1000L)
            .build()
        player.setSeekParameters(SeekParameters.DEFAULT)
        val initSessionId = player.audioSessionId
        if (initSessionId != C.AUDIO_SESSION_ID_UNSET && initSessionId > 0) {
            audioDspManager.setAudioSessionId(initSessionId)
        }

        player.addListener(object : Player.Listener {
            override fun onAudioSessionIdChanged(audioSessionId: Int) {
                if (audioSessionId != C.AUDIO_SESSION_ID_UNSET && audioSessionId > 0) {
                    audioDspManager.setAudioSessionId(audioSessionId)
                }
            }

            override fun onPlaybackParametersChanged(playbackParameters: PlaybackParameters) {
                val pos = player.currentPosition.coerceAtLeast(0L)
                updateSubtitleForPosition(pos)
            }

            override fun onTimelineChanged(timeline: Timeline, reason: Int) {
                if (timeline.isEmpty) return
                val window = Timeline.Window()
                val windowIndex = player.currentMediaItemIndex.coerceIn(0, (timeline.windowCount - 1).coerceAtLeast(0))
                timeline.getWindow(windowIndex, window)
                val duration = window.durationMs.takeIf { it > 0 } ?: player.duration.takeIf { it > 0 }
                val isExplicitVod = currentType == MediaType.MOVIE || currentType == MediaType.TV_SERIES || currentType == MediaType.ANIME || currentEpisodeData != null
                val isSourceExplicitLive = currentType == MediaType.LIVE_TV || _uiState.value.selectedServer?.streamSource?.isLive == true
                val isLive = if (isExplicitVod && !isSourceExplicitLive) {
                    false
                } else {
                    isSourceExplicitLive || isCurrentLiveStream || window.isDynamic || player.isCurrentMediaItemLive
                }
                if (isLive) {
                    _uiState.update { it.copy(isLiveStream = true, durationMs = 0L) }
                } else {
                    val fallbackDuration = duration ?: run {
                        val sessionDurationUs = com.euthopiar.ui.player.sequential.SequentialStreamManager.getActiveSession()?.let { session ->
                            val parsedDur = session.clusterIndex.parsedDurationUs
                            if (parsedDur != androidx.media3.common.C.TIME_UNSET && parsedDur > 0L) parsedDur else session.clusterIndex.getMaxIndexedTimeUs()
                        } ?: 0L
                        if (sessionDurationUs > 0L) sessionDurationUs / 1000L else null
                    }
                    if (fallbackDuration != null && fallbackDuration > 0L) {
                        _uiState.update { it.copy(durationMs = fallbackDuration, isLiveStream = false) }
                    } else {
                        _uiState.update { current ->
                            current.copy(
                                isLiveStream = false,
                                durationMs = if (current.durationMs > 0L) current.durationMs else 0L
                            )
                        }
                    }
                }
                android.util.Log.d("PlayerViewModel", "onTimelineChanged: isSeekable=${window.isSeekable}, durationMs=${window.durationMs}, dynamic=${window.isDynamic}, playerDuration=${player.duration}, isLive=$isLive")
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                when (playbackState) {
                    Player.STATE_BUFFERING -> {
                        _uiState.update { it.copy(isBuffering = true) }
                    }
                    Player.STATE_READY -> {
                        val deferredSeek = pendingDeferredSeekMs
                        if (deferredSeek != null && deferredSeek > 0L) {
                            pendingDeferredSeekMs = null
                            player.seekTo(deferredSeek)
                            _uiState.update { it.copy(isBuffering = true, currentPositionMs = deferredSeek) }
                            return
                        }

                        starvationConsecutiveSeconds = 0
                        val duration = player.duration.takeIf { it > 0 } ?: _uiState.value.durationMs

                        // Honeypot Resilience: detect short warning/honeypot clips (< 95s) for full Movies/TV/Anime (only if auto-selected)
                        if (_uiState.value.smartFailoverEnabled && !userExplicitServerSelection && duration in 1000L..95000L && _uiState.value.mediaType in listOf(MediaType.MOVIE, MediaType.TV_SERIES, MediaType.ANIME)) {
                            val badServer = _uiState.value.selectedServer
                            if (badServer != null && badServer.id !in failedServerIds) {
                                failedServerIds.add(badServer.id)
                                val remaining = _uiState.value.availableServers.filterNot { it.id in failedServerIds }
                                if (remaining.isNotEmpty()) {
                                    val nextServer = remaining.first()
                                    showToast("Notice/warning clip detected (${duration / 1000}s). Switching to ${nextServer.serverName}...")
                                    selectServer(nextServer)
                                    return
                                }
                            }
                        }

                        _uiState.update {
                            it.copy(
                                isLoading = false,
                                isBuffering = false,
                                durationMs = duration,
                                isPlaying = player.isPlaying,
                                userError = null,
                                errorMessage = null
                            )
                        }
                        transientIoRetryCount = 0
                        probeAllPendingServers()
                        updateMediaFormatInfo()
                        resetAutoHideTimer()
                        applyDialogueBoost()
                        applyNightModeDrc()
                    }
                    Player.STATE_ENDED -> {
                        _uiState.update { it.copy(isBuffering = false, isPlaying = false) }
                        val endSaveJob = savePlaybackProgress(
                            notifyCloud = false,
                            triggerScrobble = true,
                            scrobbleAction = "stop"
                        )
                        playbackSyncCoordinator.onPlaybackEndedOrExited(endSaveJob)
                        if (_uiState.value.selectedSleepTimer == SleepTimerOption.END_OF_EPISODE) {
                            _uiState.update { it.copy(selectedSleepTimer = SleepTimerOption.OFF) }
                            showToast("Bedtime sleep timer: paused at end of episode")
                        } else if (isAutoPlayNextEnabled && _uiState.value.hasNextEpisode) {
                            playNextEpisode()
                        }
                    }
                    Player.STATE_IDLE -> {
                        _uiState.update { it.copy(isBuffering = false) }
                    }
                }
            }

            override fun onRenderedFirstFrame() {
                android.util.Log.d("PlayerViewModel", "onRenderedFirstFrame: First video frame rendered successfully")
                videoFrameRendered = true
                transientIoRetryCount = 0
                _uiState.update { it.copy(hasRenderedFirstFrame = true, userError = null, errorMessage = null) }
                updateMediaFormatInfo()
            }

            override fun onIsPlayingChanged(isPlaying: Boolean) {
                _uiState.update {
                    it.copy(
                        isPlaying = isPlaying,
                        hasRenderedFirstFrame = it.hasRenderedFirstFrame || (isPlaying && videoFrameRendered)
                    )
                }
                if (isPlaying) {
                    resetAutoHideTimer()
                    applyDialogueBoost()
                    applyNightModeDrc()
                    playbackSyncCoordinator.onPlaybackResumed()
                    val pos = exoPlayer?.currentPosition ?: _uiState.value.currentPositionMs
                    val dur = exoPlayer?.duration?.takeIf { it > 0L } ?: _uiState.value.durationMs
                    val pct = if (dur > 0L) (pos.toFloat() / dur.toFloat()) * 100f else 0f
                    persistenceScope.launch {
                        dispatchScrobble("start", pct, forceAction = false)
                    }
                } else {
                    savePlaybackProgress(
                        notifyCloud = false,
                        triggerScrobble = true,
                        scrobbleAction = "pause"
                    )
                    playbackSyncCoordinator.onPlaybackPaused()
                }
            }

            override fun onPositionDiscontinuity(
                oldPosition: Player.PositionInfo,
                newPosition: Player.PositionInfo,
                reason: Int
            ) {
                if (reason == Player.DISCONTINUITY_REASON_SEEK) {
                    playbackSyncCoordinator.onPlaybackSeeked()
                }
            }

            override fun onPlayerError(error: PlaybackException) {
                handlePlayerError(error)
            }

            override fun onTracksChanged(tracks: Tracks) {
                lastReportedTracks = tracks
                lastReportedManifest = runCatching { player.currentManifest }.getOrNull()
                lastReportedVideoFormat = runCatching { player.videoFormat }.getOrNull()
                lastReportedAudioFormat = runCatching { player.audioFormat }.getOrNull()
                extractExoPlayerTracks(tracks)
            }

            override fun onVideoSizeChanged(videoSize: androidx.media3.common.VideoSize) {
                lastReportedVideoFormat = runCatching { player.videoFormat }.getOrNull() ?: lastReportedVideoFormat
                if (videoSize.width > 0 && videoSize.height > 0) {
                    updateMediaFormatInfo()
                }
            }

            override fun onCues(cueGroup: CueGroup) {
                if (activeSubtitleCues.isEmpty()) {
                    try {
                        val rawText = if (cueGroup.cues.isNotEmpty()) {
                            cueGroup.cues.joinToString("\n") { it.text?.toString() ?: "" }.trim()
                        } else null
                        val sanitized = if (!rawText.isNullOrBlank()) {
                            val stripped = rawText
                                .replace(Regex("<[^>]*>"), "")
                                .replace(Regex("\\{[^}]*\\}"), "")
                            SubtitleParser.sanitizeSubtitleText(stripped)
                        } else null
                        if (_currentSubtitleText.value != sanitized && _uiState.value.selectedSubtitle.id != "off") {
                            _currentSubtitleText.value = sanitized.takeIf { !it.isNullOrBlank() }
                        }
                    } catch (t: Throwable) {
                        android.util.Log.e("PlayerViewModel", "Error in onCues: ${t.message}", t)
                    }
                }
            }
        })

        // Diagnostic AnalyticsListener for format tracking, decoder initialization, and playback state monitoring
        player.addAnalyticsListener(object : androidx.media3.exoplayer.analytics.AnalyticsListener {
            override fun onDownstreamFormatChanged(
                eventTime: androidx.media3.exoplayer.analytics.AnalyticsListener.EventTime,
                mediaLoadData: androidx.media3.exoplayer.source.MediaLoadData
            ) {
                android.util.Log.d(
                    "PlayerAnalytics",
                    "onDownstreamFormatChanged: trackType=${mediaLoadData.trackType}, mime=${mediaLoadData.trackFormat?.sampleMimeType}, res=${mediaLoadData.trackFormat?.width}x${mediaLoadData.trackFormat?.height}, codecs=${mediaLoadData.trackFormat?.codecs}"
                )
            }

            override fun onLoadCompleted(
                eventTime: androidx.media3.exoplayer.analytics.AnalyticsListener.EventTime,
                loadEventInfo: androidx.media3.exoplayer.source.LoadEventInfo,
                mediaLoadData: androidx.media3.exoplayer.source.MediaLoadData
            ) {
                android.util.Log.d(
                    "PlayerAnalytics",
                    "onLoadCompleted: trackType=${mediaLoadData.trackType}, uri=${loadEventInfo.uri}, bytes=${loadEventInfo.bytesLoaded}, durationMs=${loadEventInfo.loadDurationMs}"
                )
            }

            override fun onVideoDecoderInitialized(
                eventTime: androidx.media3.exoplayer.analytics.AnalyticsListener.EventTime,
                decoderName: String,
                initializedTimestampMs: Long,
                initializationDurationMs: Long
            ) {
                android.util.Log.d(
                    "PlayerAnalytics",
                    "onVideoDecoderInitialized: decoder=$decoderName, durationMs=$initializationDurationMs"
                )
            }

            override fun onAudioDecoderInitialized(
                eventTime: androidx.media3.exoplayer.analytics.AnalyticsListener.EventTime,
                decoderName: String,
                initializedTimestampMs: Long,
                initializationDurationMs: Long
            ) {
                android.util.Log.d(
                    "PlayerAnalytics",
                    "onAudioDecoderInitialized: decoder=$decoderName, durationMs=$initializationDurationMs"
                )
            }

            override fun onPlayerError(
                eventTime: androidx.media3.exoplayer.analytics.AnalyticsListener.EventTime,
                error: PlaybackException
            ) {
                android.util.Log.e(
                    "PlayerAnalytics",
                    "onPlayerError: errorCode=${error.errorCode}, message=${error.message}",
                    error
                )
            }

            override fun onPlaybackStateChanged(
                eventTime: androidx.media3.exoplayer.analytics.AnalyticsListener.EventTime,
                state: Int
            ) {
                val stateStr = when (state) {
                    Player.STATE_IDLE -> "STATE_IDLE"
                    Player.STATE_BUFFERING -> "STATE_BUFFERING"
                    Player.STATE_READY -> "STATE_READY"
                    Player.STATE_ENDED -> "STATE_ENDED"
                    else -> "STATE_UNKNOWN($state)"
                }
                android.util.Log.d("PlayerAnalytics", "onPlaybackStateChanged: state=$stateStr")
            }
        })

        val currentSpeed = _uiState.value.playbackSpeed
        if (currentSpeed != 1.0f) {
            player.playbackParameters = PlaybackParameters(currentSpeed)
        }
        exoPlayer = player
        _exoPlayerFlow.value = player
        playerReadyDeferred.complete(player)
        startPositionTicker()
    }

    internal suspend fun awaitReadyPlayer(): ExoPlayer? {
        exoPlayer?.let { return it }
        if (isPlayerReleased) return null
        return try {
            playerReadyDeferred.await().takeUnless { isPlayerReleased }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Throwable) {
            null
        }
    }


    fun getPlayer(): ExoPlayer? = _exoPlayerFlow.value ?: exoPlayer

    fun initializePlayer(
        mediaId: String,
        episodeData: String?,
        provider: String?,
        type: MediaType = MediaType.MOVIE,
        title: String? = null,
        epTitle: String? = null,
        season: Int? = null,
        episode: Int? = null,
        year: Int? = null,
        startInPrePlaySelection: Boolean = usePrePlaySelectionMode
    ) = loadStream(mediaId, episodeData, provider, type, title, epTitle, season, episode, year, startInPrePlaySelection)


    fun loadStream(
        mediaId: String,
        episodeData: String?,
        provider: String?,
        type: MediaType = MediaType.MOVIE,
        title: String? = null,
        epTitle: String? = null,
        season: Int? = null,
        episode: Int? = null,
        year: Int? = null,
        startInPrePlaySelection: Boolean = usePrePlaySelectionMode,
        handoffArgs: com.euthopiar.tv.ecosystem.TvHandoffLaunchArgs? = null
    ) = loadStreamImpl(
        mediaId, episodeData, provider, type, title, epTitle,
        season, episode, year, startInPrePlaySelection, handoffArgs
    )

    internal val probedLatencies = java.util.concurrent.ConcurrentHashMap<String, Pair<Long, ServerHealthCategory>>()


    fun resolveTrackHeight(format: androidx.media3.common.Format, trackIndex: Int): Int {
        val manifest = if (android.os.Looper.myLooper() == android.os.Looper.getMainLooper()) {
            runCatching { exoPlayer?.currentManifest }.getOrNull() ?: lastReportedManifest
        } else {
            lastReportedManifest
        }
        return PlayerStreamHelpers.resolveTrackHeight(format, trackIndex, manifest)
    }

    fun parseResolutionHeight(label: String): Int =
        PlayerStreamHelpers.parseResolutionHeight(label)

    fun labelForHeight(h: Int): String =
        PlayerStreamHelpers.labelForHeight(h)

    fun parseSizeToGb(sizeStr: String): Double? =
        PlayerStreamHelpers.parseSizeToGb(sizeStr)

    fun scoreServerForInitialAutoPlay(
        option: ServerSourceOption,
        hasDebrid: Boolean,
        preferredQualityHeight: Int = 1080
    ): Double = PlayerStreamHelpers.scoreServerForInitialAutoPlay(
        option = option,
        hasDebrid = hasDebrid,
        preferredQualityHeight = preferredQualityHeight,
        failedServerIds = failedServerIds
    )


    fun updateMediaFormatInfo() = updateMediaFormatInfoImpl()

    fun probeAllPendingServers() = probeAllPendingServersImpl()

    fun isPrimeCandidate(option: ServerSourceOption, hasDebrid: Boolean, prefHeight: Int = 1080): Boolean =
        isPrimeCandidateImpl(option, hasDebrid, prefHeight)

    fun rebuildUnifiedQualityOptions(
        currentTracks: Tracks? = if (android.os.Looper.myLooper() == android.os.Looper.getMainLooper()) {
            try { exoPlayer?.currentTracks } catch (_: Throwable) { lastReportedTracks }
        } else {
            lastReportedTracks
        }
    ) = rebuildUnifiedQualityOptionsImpl(currentTracks)

    fun selectServer(serverOption: ServerSourceOption, isUserExplicit: Boolean = true) =
        selectServerImpl(serverOption, isUserExplicit)

    internal fun isCloudStreamSource(option: ServerSourceOption): Boolean =
        isCloudStreamSourceImpl(option)

    internal fun isTorrentStreamSource(option: ServerSourceOption): Boolean =
        isTorrentStreamSourceImpl(option)

    internal fun isEligibleForBestMatchAutoPlay(option: ServerSourceOption): Boolean =
        isEligibleForBestMatchAutoPlayImpl(option)

    internal fun computeBestAutoPlayCandidate(
        servers: List<ServerSourceOption>,
        hasDebrid: Boolean = isUserDebridActive(),
        prefHeight: Int = sortPrefHeight
    ): ServerSourceOption? = computeBestAutoPlayCandidateImpl(servers, hasDebrid, prefHeight)

    internal fun refreshPrePlayBestCandidate(hasDebrid: Boolean = isUserDebridActive()) =
        refreshPrePlayBestCandidateImpl(hasDebrid)

    fun pausePrePlayAutoPlay() = pausePrePlayAutoPlayImpl()

    fun confirmPrePlayServerSelection(server: ServerSourceOption) =
        confirmPrePlayServerSelectionImpl(server)

    fun openPrePlaySourceSelectorFromPlayer() = openPrePlaySourceSelectorFromPlayerImpl()

    fun dismissFailoverNotice() {
        _uiState.update { it.copy(failoverNotice = null) }
    }

    fun selectQuality(option: VideoQualityOption) = selectQualityImpl(option)

    fun confirmSwitchToRecommendedQuality() = confirmSwitchToRecommendedQualityImpl()

    fun continueAnywayWithConflictQuality() = continueAnywayWithConflictQualityImpl()

    fun dismissQualityConflictNotice() = dismissQualityConflictNoticeImpl()

    fun selectAudioLanguage(isoCode: String) = selectAudioLanguageImpl(isoCode)

    fun selectAudioTrack(option: AudioTrackOption) = selectAudioTrackImpl(option)

    fun selectSubtitle(option: SubtitleOption) = selectSubtitleImpl(option)

    fun searchExternalSubtitles() = searchExternalSubtitlesImpl()

    /**
     * Adjusts Compose subtitle cue rendering offset in milliseconds.
     * Note: Applies to external SRT/VTT/ASS sidecar cues rendered in the Compose layer;
     * embedded muxed MKV/PGS tracks rendered natively by ExoPlayer are not shifted without pre-parsing.
     */
    fun adjustSubtitleOffset(deltaMs: Long) {
        _uiState.update { it.copy(subtitleOffsetMs = it.subtitleOffsetMs + deltaMs) }
        val player = exoPlayer ?: return
        updateSubtitleForPosition(player.currentPosition)
    }

    fun resetSubtitleOffset() {
        _uiState.update { it.copy(subtitleOffsetMs = 0L) }
        val player = exoPlayer ?: return
        updateSubtitleForPosition(player.currentPosition)
    }

    fun setSubtitleSize(sizeSp: Int) {
        val clamped = sizeSp.coerceIn(14, 36)
        _uiState.update { it.copy(subtitleSizeSp = clamped) }
        viewModelScope.launch { preferencesRepository.setSubtitleSizeSp(clamped) }
    }

    fun setSubtitleBackground(enabled: Boolean) {
        _uiState.update { it.copy(subtitleBackgroundEnabled = enabled) }
        viewModelScope.launch { preferencesRepository.setSubtitleBackgroundEnabled(enabled) }
    }

    fun togglePlayPause() {
        val player = exoPlayer ?: return
        val shouldPause = player.isPlaying || (player.playWhenReady && player.playbackState != Player.STATE_ENDED)
        if (shouldPause) {
            player.pause()
        } else {
            player.play()
        }
        resetAutoHideTimer()
    }

    fun play() {
        val player = exoPlayer
        if (player != null) {
            if (!player.isPlaying) {
                player.play()
                resetAutoHideTimer()
            }
            return
        }
        viewModelScope.launch {
            val ready = awaitReadyPlayer() ?: return@launch
            if (!ready.isPlaying && ready.mediaItemCount > 0) {
                ready.play()
                resetAutoHideTimer()
            }
        }
    }

    fun pause() {
        val player = exoPlayer ?: return
        if (player.isPlaying) {
            player.pause()
            resetAutoHideTimer()
        }
    }

    fun seekTo(positionMs: Long) {
        val player = exoPlayer
        seekDebounceJob?.cancel()
        scrubCommitJob?.cancel()
        pendingSeekTargetMs = null
        pendingDeferredSeekMs = null
        val effectiveDuration = player?.duration?.takeIf { it > 0 } ?: _uiState.value.durationMs
        val clamped = if (effectiveDuration > 0) positionMs.coerceIn(0L, effectiveDuration) else positionMs.coerceAtLeast(0L)
        android.util.Log.d("PlayerViewModel", "seekTo: target=$positionMs, clamped=$clamped, duration=$effectiveDuration, isSeekable=${player?.isCurrentMediaItemSeekable}")
        if (player != null) {
            player.seekTo(clamped)
        } else {
            viewModelScope.launch {
                val ready = awaitReadyPlayer() ?: return@launch
                if (ready.mediaItemCount > 0) {
                    ready.seekTo(clamped)
                }
            }
        }
        _tvTimeline.update { it.copy(currentPositionMs = clamped, isScrubbing = false, scrubPositionMs = clamped) }
        _uiState.update { it.copy(currentPositionMs = clamped, isScrubbing = false, scrubPositionMs = clamped) }
        updateSubtitleForPosition(clamped)
        resetAutoHideTimer()
        savePlaybackProgress(notifyCloud = false, triggerScrobble = false)
    }

    fun seekRelative(deltaMs: Long) {
        val player = exoPlayer
        val playerPos = (player?.currentPosition ?: _uiState.value.currentPositionMs).coerceAtLeast(0L)
        val current = pendingSeekTargetMs ?: playerPos
        val effectiveDuration = player?.duration?.takeIf { it > 0 } ?: _uiState.value.durationMs
        val target = current + deltaMs
        val newPos = if (effectiveDuration > 0) target.coerceIn(0L, effectiveDuration) else target.coerceAtLeast(0L)
        android.util.Log.d("PlayerViewModel", "seekRelative: delta=$deltaMs, current=$current, target=$newPos, duration=$effectiveDuration, isSeekable=${player?.isCurrentMediaItemSeekable}")
        pendingSeekTargetMs = newPos
        _tvTimeline.update { it.copy(currentPositionMs = newPos, scrubPositionMs = newPos) }
        if (!isTvTimelineSplitEnabled) {
            _uiState.update { it.copy(currentPositionMs = newPos) }
        }
        updateSubtitleForPosition(newPos)
        resetAutoHideTimer()

        seekDebounceJob?.cancel()
        val seekDebounceMs = if (com.euthopiar.ui.navigation.NavChrome.desktopChrome) 180L else 500L
        seekDebounceJob = viewModelScope.launch {
            delay(seekDebounceMs)
            val seekTarget = pendingSeekTargetMs ?: newPos
            val readyPlayer = exoPlayer ?: awaitReadyPlayer()
            if (readyPlayer != null && readyPlayer.mediaItemCount > 0) {
                readyPlayer.seekTo(seekTarget)
            }
            delay(200L)
            if (pendingSeekTargetMs == seekTarget) {
                pendingSeekTargetMs = null
            }
        }
    }

    fun onScrubStart(positionMs: Long) {
        scrubCommitJob?.cancel()
        seekDebounceJob?.cancel()
        _tvTimeline.update { it.copy(isScrubbing = true, scrubPositionMs = positionMs) }
        _uiState.update { it.copy(isScrubbing = true, scrubPositionMs = positionMs) }
        autoHideJob?.cancel()
    }

    fun onScrubProgress(positionMs: Long) {
        scrubCommitJob?.cancel()
        _tvTimeline.update { it.copy(isScrubbing = true, scrubPositionMs = positionMs) }
        if (!isTvTimelineSplitEnabled) {
            _uiState.update { it.copy(scrubPositionMs = positionMs) }
        }
        updateSubtitleForPosition(positionMs)
    }

    fun scheduleScrubCommit(positionMs: Long, delayMs: Long = 500L) {
        scrubCommitJob?.cancel()
        _tvTimeline.update { it.copy(isScrubbing = true, scrubPositionMs = positionMs) }
        scrubCommitJob = viewModelScope.launch {
            delay(delayMs)
            if (_tvTimeline.value.isScrubbing || _uiState.value.isScrubbing) {
                seekTo(positionMs)
            }
        }
    }

    fun cancelScrubbing() {
        scrubCommitJob?.cancel()
        seekDebounceJob?.cancel()
        pendingSeekTargetMs = null
        val actualPos = exoPlayer?.currentPosition?.coerceAtLeast(0L) ?: _tvTimeline.value.currentPositionMs
        _tvTimeline.update { it.copy(currentPositionMs = actualPos, isScrubbing = false, scrubPositionMs = actualPos) }
        _uiState.update { it.copy(isScrubbing = false, scrubPositionMs = actualPos, currentPositionMs = actualPos) }
        updateSubtitleForPosition(actualPos)
        resetAutoHideTimer()
    }

    fun onScrubEnd(positionMs: Long) {
        scrubCommitJob?.cancel()
        seekTo(positionMs)
    }

    internal var aspectToastDismissJob: Job? = null
    internal var qualityToastDismissJob: Job? = null

    fun showQualityIndicator(option: VideoQualityOption, isAutoStepDown: Boolean = false) {
        val (_, fullTitle) = resolveQualityFullTitle(option)
        val text = if (isAutoStepDown) "Auto-Adjusted · $fullTitle" else fullTitle
        _uiState.update { it.copy(qualityIndicatorToast = text) }
        qualityToastDismissJob?.cancel()
        qualityToastDismissJob = viewModelScope.launch {
            delay(4000L)
            _uiState.update {
                if (it.qualityIndicatorToast == text) it.copy(qualityIndicatorToast = null) else it
            }
        }
    }

    fun dismissQualityIndicator() {
        qualityToastDismissJob?.cancel()
        _uiState.update { it.copy(qualityIndicatorToast = null) }
    }

    fun dismissAspectToast() {
        aspectToastDismissJob?.cancel()
        _uiState.update { it.copy(pinchAspectToast = null) }
    }

    fun showAspectIndicator(mode: AspectRatioMode) {
        val label = when (mode) {
            AspectRatioMode.FIT -> "Fit to Screen"
            AspectRatioMode.ZOOM -> "Fill Screen"
            AspectRatioMode.FIXED_16_9 -> "16:9 Widescreen"
            AspectRatioMode.STRETCH -> "Stretch to Fill"
        }
        _uiState.update { it.copy(pinchAspectToast = label) }
        aspectToastDismissJob?.cancel()
        aspectToastDismissJob = viewModelScope.launch {
            delay(4000L)
            _uiState.update {
                if (it.pinchAspectToast == label) it.copy(pinchAspectToast = null) else it
            }
        }
    }

    fun cycleAspectRatio() {
        val nextMode = when (_uiState.value.aspectRatioMode) {
            AspectRatioMode.FIT -> AspectRatioMode.ZOOM
            AspectRatioMode.ZOOM -> AspectRatioMode.FIXED_16_9
            AspectRatioMode.FIXED_16_9 -> AspectRatioMode.STRETCH
            AspectRatioMode.STRETCH -> AspectRatioMode.FIT
        }
        _uiState.update { it.copy(aspectRatioMode = nextMode) }
        showAspectIndicator(nextMode)
        resetAutoHideTimer()
    }

    fun onHold2xStart() {
        val player = exoPlayer ?: return
        if (!_uiState.value.isFastForwarding2x) {
            pre2xSpeed = _uiState.value.playbackSpeed
            player.playbackParameters = PlaybackParameters(2.0f)
            _uiState.update { it.copy(isFastForwarding2x = true) }
        }
    }

    fun onHold2xEnd() {
        val player = exoPlayer ?: return
        if (_uiState.value.isFastForwarding2x) {
            val restoreSpeed = pre2xSpeed
            player.playbackParameters = PlaybackParameters(restoreSpeed)
            _uiState.update { it.copy(isFastForwarding2x = false) }
        }
    }

    fun cyclePlaybackSpeed() {
        val speeds = listOf(1.0f, 1.25f, 1.5f, 2.0f, 0.75f)
        val currentIndex = speeds.indexOf(_uiState.value.playbackSpeed)
        val nextSpeed = speeds[(currentIndex + 1) % speeds.size]

        exoPlayer?.playbackParameters = PlaybackParameters(nextSpeed)
        pre2xSpeed = nextSpeed
        _uiState.update { it.copy(playbackSpeed = nextSpeed) }
        showToast("Speed: ${nextSpeed}x")
        resetAutoHideTimer()
    }

    internal fun findNextEpisode(episodes: List<EpisodeItem>, curSeason: Int, curEpisode: Int): EpisodeItem? {
        return episodes
            .filter { it.seasonNumber == curSeason && it.episodeNumber > curEpisode }
            .minByOrNull { it.episodeNumber }
            ?: episodes
                .filter { it.seasonNumber > curSeason }
                .minWithOrNull(compareBy({ it.seasonNumber }, { it.episodeNumber }))
    }

    internal fun findPrevEpisode(episodes: List<EpisodeItem>, curSeason: Int, curEpisode: Int): EpisodeItem? {
        return episodes
            .filter { it.seasonNumber == curSeason && it.episodeNumber < curEpisode }
            .maxByOrNull { it.episodeNumber }
            ?: episodes
                .filter { it.seasonNumber < curSeason }
                .maxWithOrNull(compareBy({ it.seasonNumber }, { it.episodeNumber }))
    }

    fun playNextEpisode() {
        savePlaybackProgress(notifyCloud = false, triggerScrobble = true)
        val curSeason = _uiState.value.seasonNumber ?: 1
        val curEpisode = _uiState.value.episodeNumber ?: 1
        val eps = loadedEpisodes.ifEmpty { _uiState.value.availableEpisodes }
        val nextEp = findNextEpisode(eps, curSeason, curEpisode) ?: return

        loadStream(
            mediaId = currentMediaId ?: "",
            episodeData = nextEp.data,
            provider = currentProvider,
            type = currentType,
            title = _uiState.value.mediaTitle,
            epTitle = nextEp.title,
            season = nextEp.seasonNumber,
            episode = nextEp.episodeNumber,
            startInPrePlaySelection = usePrePlaySelectionMode
        )
    }

    fun playPrevEpisode() {
        savePlaybackProgress(notifyCloud = false, triggerScrobble = true)
        val curSeason = _uiState.value.seasonNumber ?: 1
        val curEpisode = _uiState.value.episodeNumber ?: 1
        val eps = loadedEpisodes.ifEmpty { _uiState.value.availableEpisodes }
        val prevEp = findPrevEpisode(eps, curSeason, curEpisode) ?: return

        loadStream(
            mediaId = currentMediaId ?: "",
            episodeData = prevEp.data,
            provider = currentProvider,
            type = currentType,
            title = _uiState.value.mediaTitle,
            epTitle = prevEp.title,
            season = prevEp.seasonNumber,
            episode = prevEp.episodeNumber,
            startInPrePlaySelection = usePrePlaySelectionMode
        )
    }

    internal fun isTvLockDisabled(): Boolean =
        isTvMode || isTvTimelineSplitEnabled || usePrePlaySelectionMode

    fun toggleControls() {
        if (!isTvLockDisabled() && _uiState.value.isScreenLocked) return
        val nextVisible = !_uiState.value.controlsVisible
        _uiState.update {
            it.copy(
                controlsVisible = nextVisible,
                isEpisodeSelectorOpen = if (!nextVisible) false else it.isEpisodeSelectorOpen,
                activeSidePanel = if (!nextVisible) PlayerSidePanelType.NONE else it.activeSidePanel
            )
        }
        if (nextVisible) {
            resetAutoHideTimer()
        } else {
            autoHideJob?.cancel()
        }
    }

    fun showControls() {
        if (!isTvLockDisabled() && _uiState.value.isScreenLocked) return
        _uiState.update { it.copy(controlsVisible = true) }
        resetAutoHideTimer()
    }

    fun hideControls() {
        _uiState.update {
            it.copy(
                controlsVisible = false,
                isEpisodeSelectorOpen = false,
                activeSidePanel = PlayerSidePanelType.NONE
            )
        }
        autoHideJob?.cancel()
    }

    fun resetAutoHideTimer(customDelayMs: Long? = null) {
        autoHideJob?.cancel()
        val state = _uiState.value
        val isCurrentlyPlaying = exoPlayer?.isPlaying == true || state.isPlaying
        val isBufferingOrLoading = state.isLoading || state.isBuffering
        val isScrubbing = state.isScrubbing || _tvTimeline.value.isScrubbing
        val isPanelOpen = state.isEpisodeSelectorOpen ||
            state.activeSidePanel != PlayerSidePanelType.NONE ||
            state.qualityConflictNotice != null
        val isLocked = !isTvLockDisabled() && state.isScreenLocked

        // Controls hide after 5.0s on TV (3.5s on mobile), never while paused, buffering, scrubbing, or overlay open
        if (isCurrentlyPlaying && !isBufferingOrLoading && !isScrubbing && !isPanelOpen && !isLocked) {
            val defaultDelay = if (isTvTimelineSplitEnabled || usePrePlaySelectionMode) 5000L else 3500L
            val timeout = customDelayMs ?: if (state.isEpisodeSelectorOpen) 8000L else defaultDelay
            autoHideJob = viewModelScope.launch {
                delay(timeout)
                _uiState.update {
                    it.copy(
                        controlsVisible = false,
                        isEpisodeSelectorOpen = false,
                        activeSidePanel = PlayerSidePanelType.NONE
                    )
                }
            }
        }
    }

    fun openSidePanel(panel: PlayerSidePanelType) {
        if (panel == PlayerSidePanelType.SOURCES) {
            probeAllPendingServers()
        }
        _uiState.update {
            it.copy(
                activeSidePanel = panel,
                isEpisodeSelectorOpen = false,
                controlsVisible = true
            )
        }
        resetAutoHideTimer()
    }

    fun closeSidePanel() {
        _uiState.update { it.copy(activeSidePanel = PlayerSidePanelType.NONE) }
        resetAutoHideTimer()
    }

    fun setSmartFailoverEnabled(enabled: Boolean) {
        _uiState.update { it.copy(smartFailoverEnabled = enabled) }
        viewModelScope.launch { preferencesRepository.setSmartFailoverEnabled(enabled) }
    }

    fun setScreenLocked(locked: Boolean) {
        val effectiveLocked = if (isTvLockDisabled()) false else locked
        _uiState.update {
            it.copy(
                isScreenLocked = effectiveLocked,
                controlsVisible = if (effectiveLocked) false else true,
                activeSidePanel = PlayerSidePanelType.NONE,
                isEpisodeSelectorOpen = false
            )
        }
        if (!effectiveLocked) {
            resetAutoHideTimer()
        } else {
            autoHideJob?.cancel()
        }
    }

    fun toggleScreenLock() {
        if (isTvLockDisabled()) {
            setScreenLocked(false)
            return
        }
        setScreenLocked(!_uiState.value.isScreenLocked)
    }

    fun showPinchBadge(label: String) {
        val cleanLabel = when (label.trim().uppercase()) {
            "FIT" -> "Fit to Screen"
            "FILL" -> "Fill Screen"
            else -> label
        }
        _uiState.update { it.copy(pinchAspectToast = cleanLabel) }
    }

    fun triggerPinchAspect(mode: AspectRatioMode, label: String) {
        showAspectIndicator(mode)
    }

    fun setPlaybackSpeed(speed: Float) {
        exoPlayer?.playbackParameters = PlaybackParameters(speed)
        pre2xSpeed = speed
        _uiState.update { it.copy(playbackSpeed = speed) }
        resetAutoHideTimer()
    }

    fun setSeekInterval(seconds: Int) {
        viewModelScope.launch {
            preferencesRepository.setSeekIntervalSeconds(seconds)
        }
        _uiState.update { it.copy(seekIntervalSeconds = seconds) }
    }

    fun setAspectRatio(mode: AspectRatioMode) {
        _uiState.update { it.copy(aspectRatioMode = mode) }
        showAspectIndicator(mode)
        resetAutoHideTimer()
    }

    fun toggleEpisodeSelector() {
        val nextState = !_uiState.value.isEpisodeSelectorOpen
        _uiState.update {
            it.copy(
                isEpisodeSelectorOpen = nextState,
                activeSidePanel = PlayerSidePanelType.NONE
            )
        }
        resetAutoHideTimer(if (nextState) 8000L else 4000L)
    }

    fun setEpisodeSelectorOpen(isOpen: Boolean) {
        _uiState.update {
            it.copy(
                isEpisodeSelectorOpen = isOpen,
                activeSidePanel = if (isOpen) PlayerSidePanelType.NONE else it.activeSidePanel
            )
        }
        resetAutoHideTimer(if (isOpen) 8000L else 4000L)
    }

    fun selectSeasonInSelector(season: Int) {
        _uiState.update { it.copy(selectedSeasonForSelector = season) }
        seasonEnrichJob?.cancel()
        currentMediaId?.let { id ->
            seasonEnrichJob = viewModelScope.launch(Dispatchers.IO) {
                enrichSeasonEpisodesFromTmdbIfNeeded(id, season)
            }
        }
        resetAutoHideTimer(8000L)
    }

    internal suspend fun enrichSeasonEpisodesFromTmdbIfNeeded(mediaId: String, season: Int) {
        val cleanTmdbId = mediaId
            .trim()
            .removePrefix("tmdb:")
            .removePrefix("tmdb/")
            .substringBefore(':')
            .substringBefore('/')
        if (!cleanTmdbId.all { it.isDigit() } || cleanTmdbId.isBlank()) return
        val currentEpisodes = _uiState.value.availableEpisodes
        val seasonEps = currentEpisodes.filter { it.seasonNumber == season }
        if (seasonEps.isEmpty()) return
        val needsEnrichment = seasonEps.any {
            it.thumbnail.isNullOrBlank() || it.description.isNullOrBlank() || it.duration.isNullOrBlank()
        }
        if (!needsEnrichment) return
        val fetched = runCatching {
            com.euthopiar.core.util.TmdbBridge.fetchTmdbSeasons(
                client = httpClient,
                tmdbId = cleanTmdbId,
                seasons = listOf(season)
            )[season]
        }.getOrNull() ?: return
        if (fetched.isEmpty()) return

        val updated = _uiState.value.availableEpisodes.map { ep ->
            if (ep.seasonNumber != season) return@map ep
            val tmdbEp = fetched[ep.episodeNumber] ?: return@map ep
            ep.copy(
                title = ep.title.takeIf { it.isNotBlank() && !it.equals("Episode ${ep.episodeNumber}", ignoreCase = true) }
                    ?: tmdbEp.name.ifBlank { ep.title },
                thumbnail = ep.thumbnail?.takeIf { it.isNotBlank() } ?: tmdbEp.stillUrl,
                description = ep.description?.takeIf { it.isNotBlank() } ?: tmdbEp.overview,
                duration = ep.duration?.takeIf { it.isNotBlank() } ?: tmdbEp.duration
            )
        }
        loadedEpisodes = updated
        val curSeason = _uiState.value.seasonNumber
        val curEpisode = _uiState.value.episodeNumber
        val curEpUpdated = if (curSeason != null && curEpisode != null) {
            updated.firstOrNull { it.seasonNumber == curSeason && it.episodeNumber == curEpisode }
        } else null
        val nextEpUpdated = if (curSeason != null && curEpisode != null) {
            findNextEpisode(updated, curSeason, curEpisode)
        } else null

        _uiState.update { state ->
            state.copy(
                availableEpisodes = updated,
                upNextEpisode = nextEpUpdated ?: state.upNextEpisode,
                episodeTitle = curEpUpdated?.title ?: state.episodeTitle,
                runtimeLabel = curEpUpdated?.duration?.takeIf { it.isNotBlank() } ?: state.runtimeLabel,
                synopsis = curEpUpdated?.description?.takeIf { it.isNotBlank() } ?: state.synopsis
            )
        }
    }

    fun selectEpisode(episode: EpisodeItem) {
        if (episode.seasonNumber == _uiState.value.seasonNumber &&
            episode.episodeNumber == _uiState.value.episodeNumber
        ) {
            setEpisodeSelectorOpen(false)
            return
        }
        savePlaybackProgress(notifyCloud = false, triggerScrobble = true)
        setEpisodeSelectorOpen(false)
        val mediaId = currentMediaId ?: return
        loadStream(
            mediaId = mediaId,
            episodeData = episode.data,
            provider = currentProvider,
            type = if (currentType == MediaType.ANIME) MediaType.ANIME else MediaType.TV_SERIES,
            title = _uiState.value.mediaTitle,
            epTitle = episode.title,
            season = episode.seasonNumber,
            episode = episode.episodeNumber,
            startInPrePlaySelection = usePrePlaySelectionMode
        )
    }

    fun showToast(message: String) {
        toastJob?.cancel()
        _uiState.update { it.copy(toastMessage = message) }
        toastJob = viewModelScope.launch {
            delay(1500)
            _uiState.update { it.copy(toastMessage = null) }
        }
    }

    fun retry() {
        currentMediaId?.let { mediaId ->
            loadStream(
                mediaId = mediaId,
                episodeData = currentEpisodeData,
                provider = currentProvider,
                type = currentType,
                title = _uiState.value.mediaTitle,
                epTitle = _uiState.value.episodeTitle,
                season = _uiState.value.seasonNumber,
                episode = _uiState.value.episodeNumber
            )
        }
    }


    fun setDialogueBoostLevel(level: DialogueBoostLevel) {
        _uiState.update { it.copy(dialogueBoostLevel = level) }
        applyDialogueBoost(level)
        showToast("Dialogue Boost: ${level.label}")
    }

    internal fun applyDialogueBoost(level: DialogueBoostLevel = _uiState.value.dialogueBoostLevel) {
        val sessionId = exoPlayer?.audioSessionId ?: 0
        if (sessionId != C.AUDIO_SESSION_ID_UNSET && sessionId > 0) {
            audioDspManager.setAudioSessionId(sessionId)
        }
        audioDspManager.updateParameters(
            boostLevel = level,
            nightModeDrc = _uiState.value.isNightModeDrcEnabled
        )
    }

    fun setNightModeDrc(enabled: Boolean) {
        _uiState.update { it.copy(isNightModeDrcEnabled = enabled) }
        applyNightModeDrc(enabled)
        showToast(if (enabled) "Night Mode DRC: On (Dialogue boosted, spikes limited)" else "Night Mode DRC: Off")
    }

    internal fun applyNightModeDrc(enabled: Boolean = _uiState.value.isNightModeDrcEnabled) {
        val sessionId = exoPlayer?.audioSessionId ?: 0
        if (sessionId != C.AUDIO_SESSION_ID_UNSET && sessionId > 0) {
            audioDspManager.setAudioSessionId(sessionId)
        }
        audioDspManager.updateParameters(
            boostLevel = _uiState.value.dialogueBoostLevel,
            nightModeDrc = enabled
        )
    }

    fun setSleepTimer(option: SleepTimerOption) {
        sleepTimerJob?.cancel()
        _uiState.update { it.copy(selectedSleepTimer = option) }

        if (option == SleepTimerOption.OFF) {
            _uiState.update { it.copy(sleepTimerRemainingSeconds = null) }
            exoPlayer?.volume = 1.0f
            showToast("Sleep timer turned off")
            return
        }

        if (option == SleepTimerOption.END_OF_EPISODE) {
            _uiState.update { it.copy(sleepTimerRemainingSeconds = null) }
            showToast("Playback will stop at end of episode")
            return
        }

        val totalSeconds = option.minutes * 60
        _uiState.update { it.copy(sleepTimerRemainingSeconds = totalSeconds) }
        showToast("Sleep timer set for ${option.label}")

        sleepTimerJob = viewModelScope.launch {
            var remaining = totalSeconds
            while (remaining > 0 && isActive) {
                delay(1000L)
                remaining--
                _uiState.update { it.copy(sleepTimerRemainingSeconds = remaining) }

                // In last 10 seconds, smoothly fade audio volume
                if (remaining <= 10) {
                    val fadeVol = (remaining / 10f).coerceIn(0f, 1f)
                    exoPlayer?.volume = fadeVol
                }
            }

            if (isActive) {
                exoPlayer?.pause()
                exoPlayer?.volume = 1.0f
                _uiState.update {
                    it.copy(
                        selectedSleepTimer = SleepTimerOption.OFF,
                        sleepTimerRemainingSeconds = null
                    )
                }
                showToast("Bedtime sleep timer: playback paused")
            }
        }
    }

    fun setSubtitleColor(color: String) {
        _uiState.update { it.copy(subtitleColor = color) }
        viewModelScope.launch {
            preferencesRepository.setSubtitleColor(color)
        }
    }

    fun setSubtitleOutline(enabled: Boolean) {
        _uiState.update { it.copy(subtitleOutline = enabled) }
        viewModelScope.launch {
            preferencesRepository.setSubtitleOutline(enabled)
        }
    }

    fun playUpNextNow() {
        upNextJob?.cancel()
        upNextJob = null
        _uiState.update { it.copy(showUpNextCard = false) }
        playNextEpisode()
    }

    fun dismissUpNextCard() {
        upNextJob?.cancel()
        upNextJob = null
        isUpNextDismissed = true
        _uiState.update { it.copy(showUpNextCard = false) }
    }

    internal fun getNextEpisode(): EpisodeItem? {
        val curSeason = _uiState.value.seasonNumber ?: 1
        val curEpisode = _uiState.value.episodeNumber ?: 1
        val eps = loadedEpisodes.ifEmpty { _uiState.value.availableEpisodes }
        return findNextEpisode(eps, curSeason, curEpisode)
    }


    internal var hasPromptedSkipIntro = false
    internal var hasDismissedSkipOutro = false
    internal var currentAniSkipTimestamps: com.euthopiar.core.aniskip.SkipTimestamps? = null

    fun skipIntro() {
        hasPromptedSkipIntro = true
        _uiState.update { it.copy(showSkipIntro = false) }
        viewModelScope.launch {
            val aniEnd = currentAniSkipTimestamps?.introEndSeconds
            if (aniEnd != null && aniEnd > 0) {
                exoPlayer?.seekTo((aniEnd * 1000).toLong())
                showToast("Skipped intro (AniSkip)")
            } else {
                val introDur = _uiState.value.skipIntroSeconds
                seekRelative(introDur * 1000L)
                showToast("Skipped intro (+${introDur}s)")
            }
        }
    }

    fun dismissSkipIntro() {
        hasPromptedSkipIntro = true
        if (_uiState.value.showSkipOutro) {
            hasDismissedSkipOutro = true
        }
        _uiState.update { it.copy(showSkipIntro = false, showSkipOutro = false) }
    }

    fun skipOutro() {
        hasDismissedSkipOutro = true
        if (_uiState.value.hasNextEpisode) {
            playNextEpisode()
        } else {
            val dur = _uiState.value.durationMs
            val outroDurMs = _uiState.value.skipOutroSeconds.coerceIn(10, 180) * 1000L
            if (dur > 0L) {
                val target = ((exoPlayer?.currentPosition ?: _uiState.value.currentPositionMs) + outroDurMs)
                    .coerceAtMost((dur - 2000L).coerceAtLeast(0L))
                exoPlayer?.seekTo(target)
                showToast("Skipped outro (+${_uiState.value.skipOutroSeconds}s)")
            }
        }
        _uiState.update { it.copy(showSkipOutro = false) }
    }


    fun applySubtitlePreset(preset: com.euthopiar.ui.player.subtitles.SubtitlePreset) {
        _uiState.update {
            it.copy(
                subtitleSizeSp = preset.sizeSp,
                subtitleColor = preset.color,
                subtitleBackgroundEnabled = preset.backgroundEnabled,
                subtitleOutline = preset.outline
            )
        }
        viewModelScope.launch {
            preferencesRepository.setSubtitleSizeSp(preset.sizeSp)
            preferencesRepository.setSubtitleColor(preset.color)
            preferencesRepository.setSubtitleBackgroundEnabled(preset.backgroundEnabled)
            preferencesRepository.setSubtitleOutline(preset.outline)
        }
    }


    fun savePlaybackProgress(
        notifyCloud: Boolean = false,
        triggerScrobble: Boolean = false,
        scrobbleAction: String? = null
    ): Job? {
        if (isCurrentLiveStream || currentType == MediaType.LIVE_TV || _uiState.value.isLiveStream) return null
        val mediaId = currentMediaId ?: return null
        if (pendingDeferredSeekMs != null) return null
        val pos = exoPlayer?.currentPosition ?: _uiState.value.currentPositionMs
        val duration = exoPlayer?.duration?.takeIf { it > 0L } ?: _uiState.value.durationMs
        if (pos <= 0L) return null

        val isTv = currentType == MediaType.TV_SERIES ||
            (currentType == MediaType.ANIME && (_uiState.value.seasonNumber != null || _uiState.value.episodeNumber != null || _uiState.value.availableEpisodes.isNotEmpty()))
        val s = if (isTv) _uiState.value.seasonNumber else null
        val e = if (isTv) _uiState.value.episodeNumber else null
        val epTitle = if (isTv) _uiState.value.episodeTitle else null

        val progressPercent = if (duration > 0L) (pos.toFloat() / duration.toFloat()) * 100f else 0f
        val isCompletedThreshold = duration > 0L && pos >= duration * 0.9f
        val resolvedAction = when {
            isCompletedThreshold -> "stop"
            scrobbleAction != null -> scrobbleAction
            else -> "pause"
        }

        if (triggerScrobble) {
            dispatchScrobble(
                action = resolvedAction,
                progressPercent = progressPercent,
                forceAction = (resolvedAction == "stop" || scrobbleAction == null)
            )
        }

        return persistenceScope.launch {
            libraryRepository.updatePlaybackProgress(
                mediaId = mediaId,
                title = _uiState.value.mediaTitle,
                episodeTitle = epTitle,
                seasonNumber = s,
                episodeNumber = e,
                currentPositionMs = pos,
                durationMs = duration,
                backdropUrl = currentBackdropUrl,
                posterUrl = currentPosterUrl,
                provider = currentProvider ?: _uiState.value.providerName,
                mediaType = currentType.name,
                episodeData = currentEpisodeData,
                notifyCloud = notifyCloud
            )
        }
    }

    fun dismissResumeNotice() {
        resumeDismissJob?.cancel()
        _uiState.update { it.copy(resumeNotice = null) }
    }

    fun onExitPlayer() {
        val saveJob = savePlaybackProgress(notifyCloud = false, triggerScrobble = true)
        playbackSyncCoordinator.onPlaybackEndedOrExited(saveJob)
        seekDebounceJob?.cancel()
        scrubCommitJob?.cancel()
        seasonEnrichJob?.cancel()
        isConfirmingPrePlaySelection.set(false)
        pendingSeekTargetMs = null
        pendingDeferredSeekMs = null
        unregisterNetworkCallback()
        sourcePrepJob?.cancel()
        fastStartJob?.cancel()
        prePlayTimerJob?.cancel()
        streamJob?.cancel()
        try {
            com.euthopiar.core.network.PlayerPlaybackNetworking.cancelLoopbackPlaybackCalls()
        } catch (_: Throwable) {}
        val hadP2p = _uiState.value.isP2pStream
        try {
            com.euthopiar.core.p2p.P2pStreamingEngine.stopStream(evictTorrent = true)
        } catch (_: Throwable) {}
        if (hadP2p) {
            persistenceScope.launch {
                try {
                    if (preferencesRepository.autoClearP2pOnExit.first()) {
                        delay(450L)
                        com.euthopiar.data.cache.AppCacheManager.cleanP2pCacheIfIdle(getApplication())
                    }
                } catch (_: Throwable) {}
            }
        }
        p2pStateJob?.cancel()
        tickerJob?.cancel()
        autoHideJob?.cancel()
        toastJob?.cancel()
        subtitleJob?.cancel()
        resumeDismissJob?.cancel()
        upNextJob?.cancel()
        sleepTimerJob?.cancel()
        try {
            audioDspManager.release()
        } catch (_: Exception) {}
        try {
            dynamicsProcessing?.release()
        } catch (_: Exception) {}
        dynamicsProcessing = null
        try {
            loudnessEnhancer?.release()
        } catch (_: Exception) {}
        loudnessEnhancer = null
        isPlayerReleased = true
        if (!playerReadyDeferred.isCompleted) {
            playerReadyDeferred.cancel(CancellationException("Player released"))
        }
        exoPlayer?.pause()
        exoPlayer?.release()
        exoPlayer = null
        _exoPlayerFlow.value = null
        try {
            com.euthopiar.ui.player.sequential.SequentialStreamManager.releaseActiveSession()
            com.euthopiar.ui.player.sequential.SequentialStreamManager.clearPinnedUrls()
        } catch (_: Throwable) {}
    }

    internal fun deduplicateAndSortServers(
        options: List<ServerSourceOption>,
        hasDebrid: Boolean = isUserDebridActive()
    ): List<ServerSourceOption> = PlayerStreamHelpers.deduplicateAndSortServers(
        options = options,
        hasDebrid = hasDebrid,
        sortPrefHeight = sortPrefHeight,
        failedServerIds = failedServerIds
    )

    private fun isDashStream(
        url: String,
        container: com.euthopiar.core.model.StreamContainer? = null
    ): Boolean = PlayerStreamHelpers.isDashStream(url, container)

    private fun looksLikeHlsUrl(
        url: String,
        headers: Map<String, String> = emptyMap(),
        responseHeaders: Map<String, String> = emptyMap()
    ): Boolean = PlayerStreamHelpers.looksLikeHlsUrl(url, headers, responseHeaders)

    override fun onCleared() {
        isPlayerReleased = true
        if (!playerReadyDeferred.isCompleted) {
            playerReadyDeferred.cancel(CancellationException("PlayerViewModel cleared"))
        }
        onExitPlayer()
        super.onCleared()
    }
}
