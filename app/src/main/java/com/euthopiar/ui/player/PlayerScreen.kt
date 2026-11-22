package com.euthopiar.ui.player

import android.app.Activity
import android.content.pm.ActivityInfo
import android.view.KeyEvent as AndroidKeyEvent
import android.view.WindowManager
import com.euthopiar.MainActivity
import androidx.activity.compose.BackHandler
import androidx.compose.animation.*
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.*
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.semantics.Role
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.outlined.Close
import com.euthopiar.ui.icons.LucideIcons
import androidx.compose.material.icons.outlined.WifiOff
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.zIndex
import coil3.compose.AsyncImage
import com.euthopiar.ui.components.AppAsyncImage
import com.euthopiar.core.model.EpisodeItem
import com.euthopiar.ui.player.subtitles.SubtitlePreset
import com.euthopiar.ui.components.PrimaryButton
import com.euthopiar.ui.components.SecondaryButton
import com.euthopiar.ui.components.VelvetAlertDialog
import com.euthopiar.ui.components.ErrorState
import com.euthopiar.ui.util.UserError
import androidx.compose.ui.res.stringResource
import com.euthopiar.R
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import com.euthopiar.core.model.MediaType
import com.euthopiar.ui.theme.*
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun PlayerScreen(
    mediaId: String,
    provider: String? = null,
    type: String? = null,
    episodeData: String? = null,
    mediaTitle: String? = null,
    episodeTitle: String? = null,
    initialSeason: Int? = null,
    initialEpisode: Int? = null,
    handoffId: String? = null,
    onBack: () -> Unit,
    onNavigateToPluginManager: (() -> Unit)? = null,
    viewModel: PlayerViewModel = viewModel()
) {
    val context = LocalContext.current
    val activity = context as? Activity
    val uiState by viewModel.uiState.collectAsState()
    val subtitleText by viewModel.currentSubtitleText.collectAsState()
    val currentCue by viewModel.currentSubtitleCue.collectAsState()
    val coroutineScope = rememberCoroutineScope()

    var showUnlockButton by remember { mutableStateOf(false) }
    var unlockDismissJob by remember { mutableStateOf<Job?>(null) }
    var showRemainingTime by remember { mutableStateOf(true) }
    val playerFocusRequester = remember { FocusRequester() }

    val exoPlayer = viewModel.getPlayer()
    var videoWidth by remember { mutableIntStateOf(0) }
    var videoHeight by remember { mutableIntStateOf(0) }

    DisposableEffect(exoPlayer) {
        if (exoPlayer == null) return@DisposableEffect onDispose {}
        val listener = object : androidx.media3.common.Player.Listener {
            override fun onVideoSizeChanged(videoSize: androidx.media3.common.VideoSize) {
                if (videoSize.width > 0 && videoSize.height > 0) {
                    videoWidth = videoSize.width
                    videoHeight = videoSize.height
                }
            }
        }
        exoPlayer.addListener(listener)
        val curSize = exoPlayer.videoSize
        if (curSize.width > 0 && curSize.height > 0) {
            videoWidth = curSize.width
            videoHeight = curSize.height
        }
        onDispose {
            exoPlayer.removeListener(listener)
        }
    }

    val displayMetrics = androidx.compose.ui.platform.LocalContext.current.resources.displayMetrics
    val screenW = displayMetrics.widthPixels.toFloat()
    val screenH = displayMetrics.heightPixels.toFloat()
    val screenAspect = if (screenH > 0f) maxOf(screenW, screenH) / minOf(screenW, screenH) else (16f / 9f)
    val videoAspect = if (videoWidth > 0 && videoHeight > 0) videoWidth.toFloat() / videoHeight.toFloat() else (16f / 9f)
    val fillScale = if (videoAspect > 0f && screenAspect > 0f) {
        maxOf(screenAspect / videoAspect, videoAspect / screenAspect).coerceIn(1.08f, 2.2f)
    } else {
        1.28f
    }

    var isPinchGestureInProgress by remember { mutableStateOf(false) }
    var videoSurfaceScale by remember {
        mutableFloatStateOf(if (uiState.aspectRatioMode == AspectRatioMode.ZOOM) fillScale else 1.0f)
    }

    LaunchedEffect(uiState.aspectRatioMode, fillScale) {
        if (!isPinchGestureInProgress) {
            val targetScale = when (uiState.aspectRatioMode) {
                AspectRatioMode.ZOOM -> fillScale
                else -> 1.0f
            }
            if (kotlin.math.abs(videoSurfaceScale - targetScale) > 0.005f) {
                val isZoomingOut = targetScale <= 1.01f
                val anim = Animatable(videoSurfaceScale)
                anim.animateTo(
                    targetValue = targetScale,
                    animationSpec = if (isZoomingOut) {
                        spring<Float>(stiffness = 650f, dampingRatio = Spring.DampingRatioNoBouncy)
                    } else {
                        spring<Float>(stiffness = 650f, dampingRatio = 0.82f)
                    }
                ) {
                    videoSurfaceScale = this.value
                }
            } else {
                videoSurfaceScale = targetScale
            }
        }
    }
    val playPauseFocusRequester = remember { FocusRequester() }
    val scrubberFocusRequester = remember { FocusRequester() }
    val bottomActionRowFocusRequester = remember { FocusRequester() }
    val panelFocusHandles = remember { TvHudPanelFocusHandles() }
    var pendingTvFocusTarget by remember { mutableStateOf<FocusRequester?>(null) }
    var lastOpenedTvPanel by remember { mutableStateOf(PlayerSidePanelType.NONE) }
    var hadOpenTvPanel by remember { mutableStateOf(false) }
    var isPlayerRootFocused by remember { mutableStateOf(false) }
    var ignoreNextBackKeyUp by remember { mutableStateOf(false) }
    val windowDimensions = com.euthopiar.ui.theme.rememberWindowDimensions()
    val streamsUiState by com.euthopiar.core.streams.StreamsRepository.uiState.collectAsState()

    LaunchedEffect(windowDimensions.isTV) {
        viewModel.setTvTimelineSplitEnabled(windowDimensions.isTV)
    }

    val tvActiveError = uiState.userError ?: uiState.errorMessage?.let { UserError.SourceUnavailable }
    val isTvStartupBuffering = windowDimensions.isTV &&
        !uiState.isPrePlaySourceSelectionActive &&
        tvActiveError == null &&
        !uiState.hasRenderedFirstFrame &&
        (uiState.isLoading || uiState.isBuffering)
    val isTvErrorVisible = windowDimensions.isTV &&
        !uiState.isPrePlaySourceSelectionActive &&
        tvActiveError != null &&
        !uiState.isLoading &&
        !uiState.isBuffering &&
        !uiState.isPlaying

    fun triggerShowUnlockButton() {
        showUnlockButton = true
        unlockDismissJob?.cancel()
        unlockDismissJob = coroutineScope.launch {
            delay(3500L)
            showUnlockButton = false
        }
    }

    val handleBackNavigation: () -> Unit = {
        when {
            windowDimensions.isTV && (uiState.showSkipIntro || uiState.showSkipOutro) -> viewModel.dismissSkipIntro()
            windowDimensions.isTV && uiState.showUpNextCard -> viewModel.dismissUpNextCard()
            windowDimensions.isTV && uiState.resumeNotice != null -> viewModel.dismissResumeNotice()
            windowDimensions.isTV && uiState.isPrePlaySourceSelectionActive -> onBack()
            windowDimensions.isTV && uiState.qualityConflictNotice != null -> viewModel.dismissQualityConflictNotice()
            uiState.isEpisodeSelectorOpen -> viewModel.setEpisodeSelectorOpen(false)
            uiState.activeSidePanel != PlayerSidePanelType.NONE -> viewModel.closeSidePanel()
            uiState.isScreenLocked -> triggerShowUnlockButton()
            windowDimensions.isTV && uiState.isScrubbing -> viewModel.cancelScrubbing()
            windowDimensions.isTV && (isTvStartupBuffering || isTvErrorVisible) -> {
                if (!uiState.isOfflinePlayback) {
                    viewModel.openPrePlaySourceSelectorFromPlayer()
                } else {
                    onBack()
                }
            }
            windowDimensions.isTV && uiState.controlsVisible -> viewModel.hideControls()
            windowDimensions.isTV && !uiState.isOfflinePlayback -> viewModel.openPrePlaySourceSelectorFromPlayer()
            else -> onBack()
        }
    }

    LaunchedEffect(
        windowDimensions.isTV,
        uiState.controlsVisible,
        uiState.isPrePlaySourceSelectionActive,
        isTvStartupBuffering,
        isTvErrorVisible,
        uiState.activeSidePanel,
        uiState.isEpisodeSelectorOpen,
        uiState.showSkipIntro,
        uiState.showSkipOutro,
        uiState.showUpNextCard,
        uiState.resumeNotice,
        uiState.qualityConflictNotice
    ) {
        val anyPanelOpen = uiState.activeSidePanel != PlayerSidePanelType.NONE ||
            uiState.isEpisodeSelectorOpen ||
            uiState.qualityConflictNotice != null
        if (anyPanelOpen) {
            hadOpenTvPanel = true
            if (uiState.activeSidePanel != PlayerSidePanelType.NONE) {
                lastOpenedTvPanel = uiState.activeSidePanel
            }
            return@LaunchedEffect
        }

        if (hadOpenTvPanel) {
            hadOpenTvPanel = false
            if (!uiState.isPrePlaySourceSelectionActive && !isTvStartupBuffering && !isTvErrorVisible) {
                pendingTvFocusTarget = panelFocusHandles.requesterFor(lastOpenedTvPanel) ?: bottomActionRowFocusRequester
                lastOpenedTvPanel = PlayerSidePanelType.NONE
            } else {
                lastOpenedTvPanel = PlayerSidePanelType.NONE
            }
        }

        if (!uiState.isPrePlaySourceSelectionActive && !isTvStartupBuffering && !isTvErrorVisible) {
            if (uiState.controlsVisible) {
                delay(90L)
                val target = pendingTvFocusTarget ?: playPauseFocusRequester
                pendingTvFocusTarget = null
                runCatching { target.requestFocus() }
            } else if (!uiState.showSkipIntro &&
                !uiState.showSkipOutro &&
                !uiState.showUpNextCard &&
                uiState.resumeNotice == null
            ) {
                delay(60L)
                runCatching { playerFocusRequester.requestFocus() }
            }
        }
    }

    // Intercept hardware / gesture back button:
    // First Back hides open sheets, panels or controls; second exits.
    BackHandler {
        handleBackNavigation()
    }

    // Register Ecosystem Companion callbacks
    DisposableEffect(viewModel, uiState.isPlaying, uiState.seekIntervalSeconds, uiState.hasPrevEpisode, uiState.hasNextEpisode) {
        com.euthopiar.tv.ecosystem.TvEcosystemBridge.registerPlayerCallbacks(
            onPlay = { viewModel.play() },
            onPause = { viewModel.pause() },
            onStop = onBack,
            onSeekRelative = { deltaMs -> viewModel.seekRelative(deltaMs) },
            onPrevEpisode = { if (uiState.hasPrevEpisode) viewModel.playPrevEpisode() },
            onNextEpisode = { if (uiState.hasNextEpisode) viewModel.playNextEpisode() }
        )
        onDispose {
            com.euthopiar.tv.ecosystem.TvEcosystemBridge.clearPlayerCallbacks()
        }
    }

    LaunchedEffect(
        mediaId,
        uiState.isPlaying,
        uiState.mediaTitle,
        uiState.episodeTitle,
        uiState.seasonNumber,
        uiState.episodeNumber,
        uiState.currentPositionMs,
        uiState.durationMs,
        uiState.posterUrl
    ) {
        com.euthopiar.tv.ecosystem.TvEcosystemBridge.updatePlaybackStatus(
            isPlaying = uiState.isPlaying,
            mediaId = mediaId,
            title = uiState.mediaTitle,
            episodeTitle = uiState.episodeTitle,
            seasonNumber = uiState.seasonNumber,
            episodeNumber = uiState.episodeNumber,
            positionMs = uiState.currentPositionMs,
            durationMs = uiState.durationMs,
            posterUrl = uiState.posterUrl ?: uiState.backdropUrl
        )
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP) {
                viewModel.pause()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    // Forced Immersive Landscape Setup & Teardown
    DisposableEffect(activity) {
        val window = activity?.window
        val originalOrientation = activity?.requestedOrientation ?: ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED

        // Lock landscape & Keep screen on
        activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
        window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

        // Hide status & navigation bars (immersive sticky)
        if (window != null) {
            WindowCompat.setDecorFitsSystemWindows(window, false)
            val controller = WindowCompat.getInsetsController(window, window.decorView)
            controller.hide(WindowInsetsCompat.Type.systemBars())
            controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        }

        onDispose {
            // Restore original orientation
            activity?.requestedOrientation = originalOrientation
            window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            if (window != null) {
                val lp = window.attributes
                lp.screenBrightness = WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
                window.attributes = lp
                WindowCompat.setDecorFitsSystemWindows(window, true)
                val controller = WindowCompat.getInsetsController(window, window.decorView)
                controller.show(WindowInsetsCompat.Type.systemBars())
            }
        }
    }

    val handoffArgs = remember(handoffId) { com.euthopiar.tv.ecosystem.TvCompanionHandoffStore.consume(handoffId) }

    // Load stream on initial launch or key parameter changes
    LaunchedEffect(mediaId, episodeData, handoffId) {
        val mediaType = try {
            if (type != null) MediaType.valueOf(type) else MediaType.MOVIE
        } catch (e: Exception) {
            MediaType.MOVIE
        }
        viewModel.loadStream(
            mediaId = mediaId,
            episodeData = episodeData,
            provider = provider,
            type = mediaType,
            title = mediaTitle,
            epTitle = episodeTitle,
            season = initialSeason,
            episode = initialEpisode,
            startInPrePlaySelection = windowDimensions.isTV && handoffArgs == null,
            handoffArgs = handoffArgs
        )
    }

    DisposableEffect(Unit) {
        onDispose {
            viewModel.onExitPlayer()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Background)
            .focusRequester(playerFocusRequester)
            .onFocusChanged { isPlayerRootFocused = it.isFocused }
            .onPreviewKeyEvent { event ->
                val keyCode = event.nativeKeyEvent.keyCode
                val isBackOrEscape = event.key == Key.Escape || keyCode == AndroidKeyEvent.KEYCODE_ESCAPE ||
                    event.key == Key.Back || keyCode == AndroidKeyEvent.KEYCODE_BACK
                if (isBackOrEscape) {
                    if (event.type == KeyEventType.KeyDown) {
                        if (event.nativeKeyEvent.repeatCount > 0) return@onPreviewKeyEvent true
                        ignoreNextBackKeyUp = true
                        handleBackNavigation()
                        return@onPreviewKeyEvent true
                    }
                    if (event.type == KeyEventType.KeyUp && ignoreNextBackKeyUp) {
                        ignoreNextBackKeyUp = false
                        return@onPreviewKeyEvent true
                    }
                }
                if (windowDimensions.isTV &&
                    event.type == KeyEventType.KeyDown &&
                    uiState.controlsVisible &&
                    !uiState.isPrePlaySourceSelectionActive &&
                    uiState.activeSidePanel == PlayerSidePanelType.NONE
                ) {
                    viewModel.resetAutoHideTimer()
                }
                false
            }
            .onKeyEvent { event ->
                val keyCode = event.nativeKeyEvent.keyCode
                val isDown = event.type == KeyEventType.KeyDown
                val isUp = event.type == KeyEventType.KeyUp

                val isSeekLeft = event.key == Key.DirectionLeft || keyCode == AndroidKeyEvent.KEYCODE_DPAD_LEFT
                val isSeekRight = event.key == Key.DirectionRight || keyCode == AndroidKeyEvent.KEYCODE_DPAD_RIGHT
                val isUpKey = event.key == Key.DirectionUp || keyCode == AndroidKeyEvent.KEYCODE_DPAD_UP
                val isDownKey = event.key == Key.DirectionDown || keyCode == AndroidKeyEvent.KEYCODE_DPAD_DOWN
                val isPlayPauseKey = event.key == Key.DirectionCenter ||
                        keyCode == AndroidKeyEvent.KEYCODE_DPAD_CENTER ||
                        event.key == Key.Enter || keyCode == AndroidKeyEvent.KEYCODE_ENTER ||
                        event.key == Key.NumPadEnter || keyCode == AndroidKeyEvent.KEYCODE_NUMPAD_ENTER ||
                        event.key == Key.Spacebar || keyCode == AndroidKeyEvent.KEYCODE_SPACE ||
                        event.key == Key.MediaPlayPause || keyCode == AndroidKeyEvent.KEYCODE_MEDIA_PLAY_PAUSE ||
                        keyCode == AndroidKeyEvent.KEYCODE_HEADSETHOOK
                val isMediaPlay = event.key == Key.MediaPlay || keyCode == AndroidKeyEvent.KEYCODE_MEDIA_PLAY
                val isMediaPause = event.key == Key.MediaPause || keyCode == AndroidKeyEvent.KEYCODE_MEDIA_PAUSE
                val isMediaStop = event.key == Key.MediaStop || keyCode == AndroidKeyEvent.KEYCODE_MEDIA_STOP
                val isFastForward = event.key == Key.MediaFastForward ||
                        keyCode == AndroidKeyEvent.KEYCODE_MEDIA_FAST_FORWARD ||
                        keyCode == AndroidKeyEvent.KEYCODE_MEDIA_STEP_FORWARD
                val isRewind = event.key == Key.MediaRewind ||
                        keyCode == AndroidKeyEvent.KEYCODE_MEDIA_REWIND ||
                        keyCode == AndroidKeyEvent.KEYCODE_MEDIA_STEP_BACKWARD
                val isNextKey = event.key == Key.MediaNext || keyCode == AndroidKeyEvent.KEYCODE_MEDIA_NEXT
                val isPrevKey = event.key == Key.MediaPrevious || keyCode == AndroidKeyEvent.KEYCODE_MEDIA_PREVIOUS
                val isBackOrEscape = event.key == Key.Escape || keyCode == AndroidKeyEvent.KEYCODE_ESCAPE ||
                        event.key == Key.Back || keyCode == AndroidKeyEvent.KEYCODE_BACK

                if (isUp) {
                    if (windowDimensions.isTV && !isPlayerRootFocused) {
                        return@onKeyEvent false
                    }
                    if (windowDimensions.isTV &&
                        (uiState.isPrePlaySourceSelectionActive ||
                            uiState.controlsVisible ||
                            uiState.activeSidePanel != PlayerSidePanelType.NONE ||
                            uiState.isEpisodeSelectorOpen ||
                            uiState.qualityConflictNotice != null ||
                            isTvStartupBuffering ||
                            isTvErrorVisible)
                    ) {
                        return@onKeyEvent false
                    }
                    return@onKeyEvent isSeekLeft || isSeekRight || isUpKey || isDownKey ||
                            isPlayPauseKey || isMediaPlay || isMediaPause || isMediaStop ||
                            isFastForward || isRewind || isNextKey || isPrevKey || isBackOrEscape
                }

                if (!isDown) return@onKeyEvent false

                if (isBackOrEscape) {
                    handleBackNavigation()
                    return@onKeyEvent true
                }

                if (windowDimensions.isTV &&
                    (uiState.isPrePlaySourceSelectionActive ||
                        uiState.activeSidePanel != PlayerSidePanelType.NONE ||
                        uiState.isEpisodeSelectorOpen ||
                        uiState.qualityConflictNotice != null ||
                        isTvStartupBuffering ||
                        isTvErrorVisible)
                ) {
                    return@onKeyEvent false
                }

                // On TV, when a child overlay (HUD, Skip Intro, Up Next, Resume Notice, Buffering Switch Source)
                // holds focus, only process dedicated hardware Media transport keys here — let D-pad & OK work natively!
                if (windowDimensions.isTV && (!isPlayerRootFocused || uiState.controlsVisible)) {
                    return@onKeyEvent when {
                        isMediaPlay -> {
                            viewModel.play()
                            viewModel.resetAutoHideTimer()
                            true
                        }
                        isMediaPause -> {
                            viewModel.pause()
                            viewModel.resetAutoHideTimer()
                            true
                        }
                        isMediaStop -> {
                            viewModel.pause()
                            true
                        }
                        isFastForward -> {
                            val base = (uiState.seekIntervalSeconds * 1000L).coerceAtLeast(5000L)
                            viewModel.seekRelative(base)
                            viewModel.resetAutoHideTimer()
                            true
                        }
                        isRewind -> {
                            val base = (uiState.seekIntervalSeconds * 1000L).coerceAtLeast(5000L)
                            viewModel.seekRelative(-base)
                            viewModel.resetAutoHideTimer()
                            true
                        }
                        isNextKey -> {
                            if (uiState.hasNextEpisode) viewModel.playNextEpisode()
                            true
                        }
                        isPrevKey -> {
                            if (uiState.hasPrevEpisode) viewModel.playPrevEpisode()
                            true
                        }
                        else -> false
                    }
                }

                if (uiState.isScreenLocked) {
                    if (isSeekLeft || isSeekRight || isUpKey || isDownKey || isPlayPauseKey ||
                        isMediaPlay || isMediaPause || isMediaStop || isFastForward ||
                        isRewind || isNextKey || isPrevKey
                    ) {
                        triggerShowUnlockButton()
                        return@onKeyEvent true
                    }
                    return@onKeyEvent false
                }

                val baseStepMs = (uiState.seekIntervalSeconds * 1000L).coerceAtLeast(5000L)
                val multiplier = when {
                    event.nativeKeyEvent.repeatCount >= 10 -> 4L
                    event.nativeKeyEvent.repeatCount >= 5 -> 2L
                    else -> 1L
                }
                val seekDeltaMs = baseStepMs * multiplier

                when {
                    isSeekLeft -> {
                        if (windowDimensions.isTV && !uiState.controlsVisible) pendingTvFocusTarget = scrubberFocusRequester
                        viewModel.seekRelative(-seekDeltaMs)
                        viewModel.showControls()
                        true
                    }
                    isSeekRight -> {
                        if (windowDimensions.isTV && !uiState.controlsVisible) pendingTvFocusTarget = scrubberFocusRequester
                        viewModel.seekRelative(seekDeltaMs)
                        viewModel.showControls()
                        true
                    }
                    isUpKey -> {
                        if (!uiState.controlsVisible) {
                            viewModel.showControls()
                        }
                        true
                    }
                    isDownKey -> {
                        if (windowDimensions.isTV && !uiState.controlsVisible) {
                            viewModel.showControls()
                            true
                        } else if (uiState.controlsVisible) {
                            viewModel.hideControls()
                            true
                        } else {
                            false
                        }
                    }
                    isPlayPauseKey -> {
                        viewModel.togglePlayPause()
                        if (windowDimensions.isTV) viewModel.showControls()
                        true
                    }
                    isMediaPlay -> {
                        viewModel.play()
                        true
                    }
                    isMediaPause -> {
                        viewModel.pause()
                        true
                    }
                    isMediaStop -> {
                        viewModel.pause()
                        true
                    }
                    isFastForward -> {
                        viewModel.seekRelative(baseStepMs)
                        viewModel.showControls()
                        true
                    }
                    isRewind -> {
                        viewModel.seekRelative(-baseStepMs)
                        viewModel.showControls()
                        true
                    }
                    isNextKey -> {
                        if (uiState.hasNextEpisode) {
                            viewModel.playNextEpisode()
                        }
                        true
                    }
                    isPrevKey -> {
                        if (uiState.hasPrevEpisode) {
                            viewModel.playPrevEpisode()
                        }
                        true
                    }
                    else -> false
                }
            }
            .focusable()
    ) {
        // Multi-episode check supporting both TV series and episodic anime
        val isMultiEpisode = uiState.mediaType == MediaType.TV_SERIES ||
            (uiState.mediaType == MediaType.ANIME && (uiState.seasonNumber != null || uiState.availableEpisodes.isNotEmpty()))

        if (uiState.isPrePlaySourceSelectionActive) {
            TvPrePlaySourceSelectionScreen(
                uiState = uiState,
                streamsUiState = streamsUiState,
                onSelectServer = { server -> viewModel.confirmPrePlayServerSelection(server) },
                onPauseAutoPlay = { viewModel.pausePrePlayAutoPlay() },
                onRetrySearch = { viewModel.retry() },
                onBack = onBack,
                onNavigateToPluginManager = onNavigateToPluginManager
            )
        } else {

            // Layer 1: ExoPlayer Video Surface
            if (exoPlayer != null) {
                AndroidView(
                    factory = { ctx ->
                        PlayerView(ctx).apply {
                            this.player = exoPlayer
                            useController = false
                            subtitleView?.visibility = android.view.View.GONE
                            resizeMode = when (uiState.aspectRatioMode) {
                                AspectRatioMode.FIT -> AspectRatioFrameLayout.RESIZE_MODE_FIT
                                AspectRatioMode.ZOOM -> AspectRatioFrameLayout.RESIZE_MODE_FIT
                                AspectRatioMode.FIXED_16_9 -> AspectRatioFrameLayout.RESIZE_MODE_FIT
                                AspectRatioMode.STRETCH -> AspectRatioFrameLayout.RESIZE_MODE_FILL
                            }
                        }
                    },
                    update = { view ->
                        if (view.player !== exoPlayer) {
                            view.player = exoPlayer
                        }
                        if (view.subtitleView?.visibility != android.view.View.GONE) {
                            view.subtitleView?.visibility = android.view.View.GONE
                        }
                        val targetResizeMode = when (uiState.aspectRatioMode) {
                            AspectRatioMode.FIT -> AspectRatioFrameLayout.RESIZE_MODE_FIT
                            AspectRatioMode.ZOOM -> AspectRatioFrameLayout.RESIZE_MODE_FIT
                            AspectRatioMode.FIXED_16_9 -> AspectRatioFrameLayout.RESIZE_MODE_FIT
                            AspectRatioMode.STRETCH -> AspectRatioFrameLayout.RESIZE_MODE_FILL
                        }
                        if (view.resizeMode != targetResizeMode) {
                            view.resizeMode = targetResizeMode
                        }
                    },
                    onRelease = { view ->
                        view.player = null
                    },
                    modifier = Modifier
                        .fillMaxSize()
                        .clipToBounds()
                        .graphicsLayer {
                            scaleX = videoSurfaceScale
                            scaleY = videoSurfaceScale
                        }
                )
            }

            // Slight 25% black dim when video is paused
            if (!uiState.isPlaying && !uiState.isLoading && !uiState.isBuffering) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Background.copy(alpha = 0.25f))
                )
            }

            run {
                    val activeError = tvActiveError
                    val showTvHud = !isTvStartupBuffering && !isTvErrorVisible
                    val hasTvModalOverlay = uiState.activeSidePanel != PlayerSidePanelType.NONE ||
                        uiState.isEpisodeSelectorOpen ||
                        uiState.qualityConflictNotice != null
                    val tvBottomPadding by animateDpAsState(
                        targetValue = if (uiState.controlsVisible && showTvHud) 156.dp else 32.dp,
                        animationSpec = spring(dampingRatio = 0.8f, stiffness = 400f),
                        label = "tvOverlayBottomPadding"
                    )

                    SubtitleOverlay(
                        text = currentCue?.text ?: subtitleText,
                        alignment = currentCue?.alignment ?: Alignment.BottomCenter,
                        controlsVisible = uiState.controlsVisible && showTvHud,
                        fontSizeSp = uiState.subtitleSizeSp,
                        backgroundEnabled = uiState.subtitleBackgroundEnabled,
                        subtitleColor = uiState.subtitleColor,
                        subtitleOutline = uiState.subtitleOutline,
                        hasResumeNotice = uiState.resumeNotice != null,
                        hudClearanceDp = 156.dp,
                        modifier = Modifier.align(currentCue?.alignment ?: Alignment.BottomCenter)
                    )

                    TvPlayerBufferingOverlay(
                        uiState = uiState,
                        hasActiveError = activeError != null,
                        onSwitchSource = { viewModel.openPrePlaySourceSelectorFromPlayer() },
                        modifier = Modifier.zIndex(8f)
                    )

                    if (isTvErrorVisible && activeError != null) {
                        TvPlayerErrorOverlay(
                            activeError = activeError,
                            hasAlternateSources = uiState.availableServers.isNotEmpty(),
                            onChooseAnotherSource = { viewModel.openPrePlaySourceSelectorFromPlayer() },
                            onRetry = { viewModel.retry() },
                            onOpenAddons = onNavigateToPluginManager,
                            onBack = onBack,
                            modifier = Modifier.zIndex(12f)
                        )
                    }

                    if (showTvHud) {
                        TvTvHudOverlayWithTimeline(
                            viewModel = viewModel,
                            uiState = uiState,
                            isTvSeries = isMultiEpisode,
                            showRemainingTime = showRemainingTime,
                            hasTvModalOverlay = hasTvModalOverlay,
                            onToggleRemainingTime = { showRemainingTime = !showRemainingTime },
                            playPauseFocusRequester = playPauseFocusRequester,
                            scrubberFocusRequester = scrubberFocusRequester,
                            bottomActionRowFocusRequester = bottomActionRowFocusRequester,
                            panelFocusHandles = panelFocusHandles
                        )
                    }

                    TvPlayerFloatingConsole(
                        uiState = uiState,
                        isTvSeries = isMultiEpisode,
                        onDismiss = { viewModel.closeSidePanel() },
                        onInteraction = { viewModel.resetAutoHideTimer() },
                        onSelectAudioTrack = { viewModel.selectAudioTrack(it) },
                        onSelectDialogueBoost = { viewModel.setDialogueBoostLevel(it) },
                        onToggleNightModeDrc = { viewModel.setNightModeDrc(it) },
                        onSelectSubtitle = { viewModel.selectSubtitle(it) },
                        onAdjustSubtitleOffset = { viewModel.adjustSubtitleOffset(it) },
                        onResetSubtitleOffset = { viewModel.resetSubtitleOffset() },
                        onSearchExternalSubtitles = { viewModel.searchExternalSubtitles() },
                        onApplySubtitlePreset = { viewModel.applySubtitlePreset(it) },
                        onSelectServer = { server ->
                            viewModel.selectServer(server)
                            viewModel.closeSidePanel()
                        },
                        onSelectQuality = { viewModel.selectQuality(it) },
                        onOpenFullSourceBrowser = { viewModel.openPrePlaySourceSelectorFromPlayer() },
                        onSelectSeason = { viewModel.selectSeasonInSelector(it) },
                        onSelectEpisode = { ep ->
                            viewModel.selectEpisode(ep)
                            viewModel.closeSidePanel()
                        },
                        onSelectPlaybackSpeed = { viewModel.setPlaybackSpeed(it) },
                        onSelectAspectRatio = { viewModel.setAspectRatio(it) },
                        onSelectSeekInterval = { viewModel.setSeekInterval(it) },
                        onToggleSmartFailover = { viewModel.setSmartFailoverEnabled(it) },
                        onSelectSleepTimer = { viewModel.setSleepTimer(it) },
                        modifier = Modifier.zIndex(20f)
                    )

                    val hideCornerPrompts = uiState.activeSidePanel != PlayerSidePanelType.NONE ||
                        isTvStartupBuffering ||
                        isTvErrorVisible

                    TvUpNextCountdownCard(
                        visible = uiState.showUpNextCard && !uiState.isLiveStream && !hideCornerPrompts,
                        nextEpisode = uiState.upNextEpisode,
                        countdownSeconds = uiState.upNextCountdownSeconds,
                        totalSeconds = uiState.upNextTotalSeconds,
                        fallbackBackdrop = uiState.backdropUrl ?: uiState.posterUrl,
                        controlsVisible = uiState.controlsVisible && showTvHud,
                        onPlayNow = { viewModel.playUpNextNow() },
                        onDismiss = { viewModel.dismissUpNextCard() },
                        onOpenControls = { viewModel.showControls() },
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(end = 48.dp, bottom = tvBottomPadding)
                            .zIndex(18f)
                    )

                    val isTvOutro = uiState.showSkipOutro
                    val isTvSkipVisible = (uiState.showSkipIntro || uiState.showSkipOutro) &&
                        !uiState.isLiveStream &&
                        !hideCornerPrompts
                    val tvSkipAlign = if (isTvOutro && uiState.showUpNextCard) Alignment.BottomStart else Alignment.BottomEnd
                    TvSkipIntroOverlay(
                        visible = isTvSkipVisible,
                        isOutro = isTvOutro,
                        skipLabel = if (isTvOutro) "Skip Outro" else uiState.skipIntroLabel,
                        controlsVisible = uiState.controlsVisible && showTvHud,
                        onSkip = { if (isTvOutro) viewModel.skipOutro() else viewModel.skipIntro() },
                        onDismiss = { viewModel.dismissSkipIntro() },
                        onOpenControls = { viewModel.showControls() },
                        modifier = Modifier
                            .align(tvSkipAlign)
                            .padding(
                                start = if (tvSkipAlign == Alignment.BottomStart) 48.dp else 0.dp,
                                end = if (tvSkipAlign == Alignment.BottomEnd) 48.dp else 0.dp,
                                bottom = if (tvSkipAlign == Alignment.BottomEnd && uiState.showUpNextCard) {
                                    tvBottomPadding + 168.dp
                                } else {
                                    tvBottomPadding
                                }
                            )
                            .zIndex(18f)
                    )

                    TvResumeNoticeOverlay(
                        resumeNotice = if (!hideCornerPrompts) uiState.resumeNotice else null,
                        controlsVisible = uiState.controlsVisible && showTvHud,
                        onStartOver = {
                            viewModel.seekTo(0L)
                            viewModel.dismissResumeNotice()
                        },
                        onDismiss = { viewModel.dismissResumeNotice() },
                        onOpenControls = { viewModel.showControls() },
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(start = 48.dp, bottom = tvBottomPadding)
                            .zIndex(18f)
                    )

                    TvFailoverBanner(
                        notice = uiState.failoverNotice,
                        controlsVisible = uiState.controlsVisible && showTvHud,
                        onDismiss = { viewModel.dismissFailoverNotice() },
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .zIndex(19f)
                    )

                    uiState.qualityConflictNotice?.let { conflict ->
                        TvQualityConflictDialog(
                            conflict = conflict,
                            onSwitchRecommended = { viewModel.confirmSwitchToRecommendedQuality() },
                            onContinueAnyway = { viewModel.continueAnywayWithConflictQuality() },
                            onDismiss = { viewModel.dismissQualityConflictNotice() }
                        )
                    }

                    TvPlayerToastPill(
                        message = uiState.toastMessage,
                        controlsVisible = uiState.controlsVisible && showTvHud,
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .zIndex(21f)
                    )
            }
        }
    }
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
private fun TvTvHudOverlayWithTimeline(
    viewModel: PlayerViewModel,
    uiState: PlayerUiState,
    isTvSeries: Boolean,
    showRemainingTime: Boolean,
    hasTvModalOverlay: Boolean,
    onToggleRemainingTime: () -> Unit,
    playPauseFocusRequester: FocusRequester,
    scrubberFocusRequester: FocusRequester,
    bottomActionRowFocusRequester: FocusRequester,
    panelFocusHandles: TvHudPanelFocusHandles
) {
    val tvTimelineState = viewModel.tvTimeline.collectAsState()
    TvPlayerHudOverlay(
        uiState = uiState,
        isTvSeries = isTvSeries,
        showRemainingTime = showRemainingTime,
        onToggleRemainingTime = onToggleRemainingTime,
        onTogglePlayPause = { viewModel.togglePlayPause() },
        onNextEpisode = { viewModel.playNextEpisode() },
        onOpenAudio = { viewModel.openSidePanel(PlayerSidePanelType.AUDIO) },
        onOpenSubtitles = { viewModel.openSidePanel(PlayerSidePanelType.SUBTITLES) },
        onOpenSources = { viewModel.openSidePanel(PlayerSidePanelType.SOURCES) },
        onOpenEpisodes = { viewModel.openSidePanel(PlayerSidePanelType.EPISODES) },
        onOpenSettings = { viewModel.openSidePanel(PlayerSidePanelType.SETTINGS) },
        onScrubStart = { pos -> viewModel.onScrubStart(pos) },
        onScrubProgress = { pos -> viewModel.onScrubProgress(pos) },
        onScrubSettle = { pos -> viewModel.scheduleScrubCommit(pos, 500L) },
        onScrubEnd = { pos -> viewModel.onScrubEnd(pos) },
        onInteraction = { viewModel.resetAutoHideTimer() },
        playPauseFocusRequester = playPauseFocusRequester,
        scrubberFocusRequester = scrubberFocusRequester,
        bottomActionRowFocusRequester = bottomActionRowFocusRequester,
        panelFocusHandles = panelFocusHandles,
        timelineProvider = { tvTimelineState.value },
        modifier = Modifier
            .zIndex(14f)
            .focusProperties { canFocus = !hasTvModalOverlay }
    )
}

/**
 * Modern Subtitle Overlay with smooth gliding animation
 */
@Composable
private fun SubtitleOverlay(
    text: String?,
    alignment: Alignment = Alignment.BottomCenter,
    controlsVisible: Boolean,
    fontSizeSp: Int = 18,
    backgroundEnabled: Boolean = false,
    subtitleColor: String = "WHITE",
    subtitleOutline: Boolean = true,
    hasResumeNotice: Boolean = false,
    hudClearanceDp: Dp = 96.dp,
    modifier: Modifier = Modifier
) {
    val isTop = alignment == Alignment.TopCenter || alignment == Alignment.TopStart || alignment == Alignment.TopEnd
    val targetBottomPadding = when {
        controlsVisible && hasResumeNotice -> maxOf(hudClearanceDp, 140.dp)
        controlsVisible -> hudClearanceDp
        hasResumeNotice -> 72.dp
        else -> 28.dp
    }
    val reduceMotion = LocalReduceMotion.current
    val bottomPadding by animateDpAsState(
        targetValue = targetBottomPadding,
        animationSpec = if (reduceMotion) snap() else tween(Motion.DurationStandard, easing = Motion.StandardEasing),
        label = "subBottomPadding"
    )
    val topPadding by animateDpAsState(
        targetValue = if (controlsVisible) 76.dp else 24.dp,
        animationSpec = if (reduceMotion) snap() else tween(Motion.DurationStandard, easing = Motion.StandardEasing),
        label = "subTopPadding"
    )

    // Subtitle colour presets (user content, not UI chrome)
    val textColor = when (subtitleColor.uppercase()) {
        "YELLOW" -> SubtitleColors.Yellow
        "CYAN" -> SubtitleColors.Cyan
        "GREEN" -> SubtitleColors.Green
        else -> SubtitleColors.White
    }

    val textShadow = if (subtitleOutline) {
        Shadow(
            color = Background.copy(alpha = 0.95f),
            offset = Offset(0f, 1.5f),
            blurRadius = if (backgroundEnabled) 3f else 6f
        )
    } else {
        Shadow(color = Color.Transparent, offset = Offset.Zero, blurRadius = 0f)
    }

    val cleanText = remember(text) {
        if (text.isNullOrBlank()) ""
        else SubtitleParser.sanitizeSubtitleText(text)
    }

    AnimatedVisibility(
        visible = cleanText.isNotBlank(),
        enter = fadeIn(tween(120)),
        exit = fadeOut(tween(120)),
        modifier = modifier
            .padding(
                start = 48.dp,
                end = 48.dp,
                top = if (isTop) topPadding else 0.dp,
                bottom = if (!isTop) bottomPadding else 0.dp
            )
    ) {
        Box(
            modifier = Modifier.fillMaxWidth(),
            contentAlignment = alignment
        ) {
            val containerModifier = if (backgroundEnabled) {
                Modifier
                    .clip(ShapeS)
                    .background(Background.copy(alpha = 0.60f))
                    .padding(horizontal = 16.dp, vertical = 6.dp)
            } else {
                Modifier.padding(horizontal = 14.dp, vertical = 4.dp)
            }

            Box(
                modifier = containerModifier
            ) {
                val effectiveSize = fontSizeSp.coerceIn(12, 28)
                Text(
                    text = cleanText,
                    color = textColor,
                    fontSize = effectiveSize.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 0.2.sp,
                    lineHeight = (effectiveSize * 1.36f).sp,
                    textAlign = when (alignment) {
                        Alignment.TopStart, Alignment.CenterStart, Alignment.BottomStart -> TextAlign.Start
                        Alignment.TopEnd, Alignment.CenterEnd, Alignment.BottomEnd -> TextAlign.End
                        else -> TextAlign.Center
                    },
                    style = TextStyle(
                        shadow = textShadow
                    )
                )
            }
        }
    }
}

@Composable
fun UpNextCountdownCard(
    visible: Boolean,
    nextEpisode: EpisodeItem?,
    countdownSeconds: Int,
    onPlayNow: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = visible && nextEpisode != null,
        enter = fadeIn(tween(260)) + slideInHorizontally(tween(260)) { it / 2 },
        exit = fadeOut(tween(200)) + slideOutHorizontally(tween(200)) { it / 2 },
        modifier = modifier
    ) {
        if (nextEpisode == null) return@AnimatedVisibility

        Box(
            modifier = Modifier
                .width(320.dp)
                .videoOverlayGlass(PlayerTokens.RadiusMedium)
                .padding(14.dp)
        ) {
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Up next in ${countdownSeconds}s",
                        color = Color.White.copy(alpha = 0.70f),
                        style = PlayerTokens.SheetSubtitle
                    )
                    Box(
                        modifier = Modifier
                            .size(Dimens.minTouchTarget)
                            .playerPressable(
                                role = Role.Button,
                                onClickLabel = "Dismiss next episode overlay"
                            ) { onDismiss() },
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(24.dp)
                                .videoOverlayGlass(CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Close,
                                contentDescription = "Dismiss",
                                tint = Color.White.copy(alpha = 0.70f),
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(width = 80.dp, height = 45.dp)
                            .clip(PlayerTokens.RadiusSmall)
                            .background(Color.White.copy(alpha = 0.05f))
                            .border(HairlineWidth, PlayerTokens.StandardGlassBorder, PlayerTokens.RadiusSmall)
                    ) {
                        AppAsyncImage(
                            model = nextEpisode.thumbnail,
                            contentDescription = null, // decorative - next episode title conveys content
                            contentScale = ContentScale.Crop,
                            titleForFallback = "E${nextEpisode.episodeNumber}",
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "S${nextEpisode.seasonNumber} · E${nextEpisode.episodeNumber}",
                            color = Color.White.copy(alpha = 0.70f),
                            style = PlayerTokens.RowMeta
                        )
                        Text(
                            text = nextEpisode.title.ifBlank { "Episode ${nextEpisode.episodeNumber}" },
                            color = Color.White,
                            style = PlayerTokens.RowTitle,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Solid white primary pill with near-black label
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp)
                        .clip(CircleShape)
                        .background(Color.White)
                        .playerPressable(
                            isWhiteElement = true,
                            role = Role.Button,
                            onClickLabel = "Play now"
                        ) {
                            onPlayNow()
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = LucideIcons.Play,
                            contentDescription = null,
                            tint = PlayerTokens.LabelDark,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Play now",
                            color = PlayerTokens.LabelDark,
                            style = AppTypography.labelLarge.copy(fontWeight = FontWeight.Medium)
                        )
                    }
                }
            }
        }
    }
}
