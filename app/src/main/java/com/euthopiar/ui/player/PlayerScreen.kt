package com.euthopiar.ui.player

import android.app.Activity
import android.content.pm.ActivityInfo
import android.view.KeyEvent as AndroidKeyEvent
import android.view.WindowManager
import com.euthopiar.MainActivity
import androidx.activity.compose.BackHandler
import androidx.compose.animation.*
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.tween
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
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
import com.euthopiar.ui.icons.LucideIcons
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

    val exoPlayer by viewModel.exoPlayerFlow.collectAsState()
    var videoWidth by remember { mutableIntStateOf(0) }
    var videoHeight by remember { mutableIntStateOf(0) }

    DisposableEffect(exoPlayer) {
        val currentPlayer = exoPlayer ?: return@DisposableEffect onDispose {}
        val listener = object : androidx.media3.common.Player.Listener {
            override fun onVideoSizeChanged(videoSize: androidx.media3.common.VideoSize) {
                if (videoSize.width > 0 && videoSize.height > 0) {
                    videoWidth = videoSize.width
                    videoHeight = videoSize.height
                }
            }
        }
        currentPlayer.addListener(listener)
        val curSize = currentPlayer.videoSize
        if (curSize.width > 0 && curSize.height > 0) {
            videoWidth = curSize.width
            videoHeight = curSize.height
        }
        onDispose {
            currentPlayer.removeListener(listener)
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

    val reduceMotion = LocalReduceMotion.current
    var isPinchGestureInProgress by remember { mutableStateOf(false) }
    var videoSurfaceScale by remember {
        mutableFloatStateOf(if (uiState.aspectRatioMode == AspectRatioMode.ZOOM) fillScale else 1.0f)
    }

    LaunchedEffect(uiState.aspectRatioMode, fillScale, reduceMotion) {
        if (!isPinchGestureInProgress) {
            val targetScale = when (uiState.aspectRatioMode) {
                AspectRatioMode.ZOOM -> fillScale
                else -> 1.0f
            }
            if (!reduceMotion && kotlin.math.abs(videoSurfaceScale - targetScale) > 0.005f) {
                val isZoomingOut = targetScale <= 1.01f
                val anim = Animatable(videoSurfaceScale)
                anim.animateTo(
                    targetValue = targetScale,
                    animationSpec = if (isZoomingOut) {
                        spring<Float>(stiffness = 650f, dampingRatio = Spring.DampingRatioNoBouncy)
                    } else {
                        spring<Float>(stiffness = 650f, dampingRatio = 0.90f)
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
    var ignoreNextPreviewPlaybackKeyUp by remember { mutableStateOf(false) }
    var ignoreNextCenterRevealKeyUp by remember { mutableStateOf(false) }
    val windowDimensions = com.euthopiar.ui.theme.rememberWindowDimensions()
    val streamsUiState by com.euthopiar.core.streams.StreamsRepository.uiState.collectAsState()
    var videoPictureSettings by remember(context) {
        mutableStateOf(
            if (com.euthopiar.ui.navigation.NavChrome.desktopChrome) VideoPictureStore.load(context)
            else VideoPictureSettings.DEFAULT
        )
    }

    LaunchedEffect(videoPictureSettings) {
        if (com.euthopiar.ui.navigation.NavChrome.desktopChrome) {
            VideoPictureBridge.set(videoPictureSettings)
            VideoPictureStore.save(context, videoPictureSettings)
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            VideoPictureBridge.clear()
        }
    }

    LaunchedEffect(windowDimensions.isTV) {
        viewModel.setTvTimelineSplitEnabled(windowDimensions.isTV)
        viewModel.setTvMode(windowDimensions.isTV)
    }

    LaunchedEffect(windowDimensions.isTV, uiState.isScreenLocked) {
        if (windowDimensions.isTV && uiState.isScreenLocked) {
            viewModel.setScreenLocked(false)
        }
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
        if (windowDimensions.isTV) return
        showUnlockButton = true
        unlockDismissJob?.cancel()
        unlockDismissJob = coroutineScope.launch {
            delay(3500L)
            showUnlockButton = false
        }
    }

    val handleBackNavigation: () -> Unit = {
        val isDesktop = com.euthopiar.ui.navigation.NavChrome.desktopChrome
        when {
            windowDimensions.isTV && (uiState.showSkipIntro || uiState.showSkipOutro) -> viewModel.dismissSkipIntro()
            windowDimensions.isTV && uiState.showUpNextCard -> viewModel.dismissUpNextCard()
            windowDimensions.isTV && uiState.resumeNotice != null -> viewModel.dismissResumeNotice()
            windowDimensions.isTV && uiState.isPrePlaySourceSelectionActive -> onBack()
            windowDimensions.isTV && uiState.qualityConflictNotice != null -> viewModel.dismissQualityConflictNotice()
            uiState.isEpisodeSelectorOpen -> viewModel.setEpisodeSelectorOpen(false)
            uiState.activeSidePanel != PlayerSidePanelType.NONE -> viewModel.closeSidePanel()
            isDesktop && com.euthopiar.ui.navigation.NavChrome.isWindowFullscreen -> com.euthopiar.ui.navigation.NavChrome.onToggleWindowFullscreen()
            !windowDimensions.isTV && uiState.isScreenLocked -> triggerShowUnlockButton()
            windowDimensions.isTV && uiState.isScrubbing -> viewModel.cancelScrubbing()
            isDesktop -> onBack()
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

    var desktopVolume by remember(exoPlayer) {
        mutableFloatStateOf((exoPlayer?.volume ?: 1f).coerceIn(0f, 1f))
    }
    var lastNonZeroVolume by remember { mutableFloatStateOf(1f) }
    val setDesktopVolume: (Float, Boolean) -> Unit = { target, showToast ->
        val clamped = target.coerceIn(0f, 1f)
        desktopVolume = clamped
        if (clamped > 0.01f) lastNonZeroVolume = clamped
        exoPlayer?.volume = clamped
        if (showToast) {
            val pct = (clamped * 100f).toInt()
            viewModel.showToast(if (pct == 0) "Muted" else "Volume: $pct%")
        }
        viewModel.resetAutoHideTimer()
    }
    val toggleDesktopMute: () -> Unit = {
        if (desktopVolume > 0.01f) {
            setDesktopVolume(0f, true)
        } else {
            setDesktopVolume(lastNonZeroVolume.coerceAtLeast(0.25f), true)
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
        val isDesktop = com.euthopiar.ui.navigation.NavChrome.desktopChrome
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

        if (isDesktop) {
            // On desktop, keep keyboard focus on the player root when no drawer is open so
            // Space/Arrows/F/V/M shortcuts work reliably and mouse hover never steals focus rings.
            hadOpenTvPanel = false
            lastOpenedTvPanel = PlayerSidePanelType.NONE
            pendingTvFocusTarget = null
            if (!uiState.isPrePlaySourceSelectionActive && !isTvStartupBuffering && !isTvErrorVisible) {
                withFrameNanos { }
                runCatching { playerFocusRequester.requestFocus() }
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
                val target = pendingTvFocusTarget ?: playPauseFocusRequester
                pendingTvFocusTarget = null
                for (frame in 0 until 8) {
                    withFrameNanos { }
                    if (runCatching { target.requestFocus(); true }.getOrDefault(false)) break
                }
            } else if (!uiState.showSkipIntro &&
                !uiState.showSkipOutro &&
                !uiState.showUpNextCard &&
                uiState.resumeNotice == null
            ) {
                repeat(2) { withFrameNanos { } }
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
            onNextEpisode = { if (uiState.hasNextEpisode) viewModel.playNextEpisode() },
            onSeekTo = { posMs -> viewModel.seekTo(posMs) }
        )
        onDispose {
            com.euthopiar.tv.ecosystem.TvEcosystemBridge.clearPlayerCallbacks()
        }
    }

    TvEcosystemPlaybackReporter(
        viewModel = viewModel,
        mediaId = mediaId,
        isPlaying = uiState.isPlaying,
        mediaTitle = uiState.mediaTitle,
        episodeTitle = uiState.episodeTitle,
        seasonNumber = uiState.seasonNumber,
        episodeNumber = uiState.episodeNumber,
        durationMs = uiState.durationMs,
        fallbackPositionMs = uiState.currentPositionMs,
        posterUrl = uiState.posterUrl ?: uiState.backdropUrl
    )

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
            .background(Color.Black)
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

                val isTvScreen = windowDimensions.isTV
                val isDedicatedPlayPauseKey = event.key == Key.Spacebar || keyCode == AndroidKeyEvent.KEYCODE_SPACE ||
                    event.key == Key.MediaPlayPause || keyCode == AndroidKeyEvent.KEYCODE_MEDIA_PLAY_PAUSE ||
                    keyCode == AndroidKeyEvent.KEYCODE_HEADSETHOOK
                val isCenterOrEnterKey = event.key == Key.DirectionCenter || keyCode == AndroidKeyEvent.KEYCODE_DPAD_CENTER ||
                    event.key == Key.Enter || keyCode == AndroidKeyEvent.KEYCODE_ENTER ||
                    event.key == Key.NumPadEnter || keyCode == AndroidKeyEvent.KEYCODE_NUMPAD_ENTER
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
                val isCaptionsKey = keyCode == AndroidKeyEvent.KEYCODE_CAPTIONS
                val isAudioTrackKey = keyCode == AndroidKeyEvent.KEYCODE_MEDIA_AUDIO_TRACK
                val isInfoKey = keyCode == AndroidKeyEvent.KEYCODE_INFO
                val isMenuKey = keyCode == AndroidKeyEvent.KEYCODE_MENU
                val isSeekLeft = event.key == Key.DirectionLeft || keyCode == AndroidKeyEvent.KEYCODE_DPAD_LEFT
                val isSeekRight = event.key == Key.DirectionRight || keyCode == AndroidKeyEvent.KEYCODE_DPAD_RIGHT
                val isDownKey = event.key == Key.DirectionDown || keyCode == AndroidKeyEvent.KEYCODE_DPAD_DOWN

                val isPlaybackActiveForRemote = !uiState.isPrePlaySourceSelectionActive &&
                    !isTvStartupBuffering &&
                    !isTvErrorVisible &&
                    uiState.qualityConflictNotice == null

                if (isTvScreen && isPlaybackActiveForRemote) {
                    if (event.type == KeyEventType.KeyUp) {
                        if (ignoreNextCenterRevealKeyUp && isCenterOrEnterKey) {
                            ignoreNextCenterRevealKeyUp = false
                            return@onPreviewKeyEvent true
                        }
                        if (ignoreNextPreviewPlaybackKeyUp &&
                            (isDedicatedPlayPauseKey || isMediaPlay || isMediaPause || isMediaStop ||
                                isFastForward || isRewind || isNextKey || isPrevKey ||
                                isCaptionsKey || isAudioTrackKey || isInfoKey || isMenuKey ||
                                isSeekLeft || isSeekRight || isDownKey)
                        ) {
                            ignoreNextPreviewPlaybackKeyUp = false
                            return@onPreviewKeyEvent true
                        }
                    }

                    if (event.type == KeyEventType.KeyDown) {
                        val noOpenSheet = uiState.activeSidePanel == PlayerSidePanelType.NONE &&
                            !uiState.isEpisodeSelectorOpen
                        val hasActiveCornerPrompt = !uiState.isLiveStream &&
                            (uiState.showSkipIntro || uiState.showSkipOutro || uiState.showUpNextCard || uiState.resumeNotice != null)
                        val baseStepMs = (uiState.seekIntervalSeconds * 1000L).coerceAtLeast(5000L)
                        val multiplier = when {
                            event.nativeKeyEvent.repeatCount >= 10 -> 4L
                            event.nativeKeyEvent.repeatCount >= 5 -> 2L
                            else -> 1L
                        }
                        val seekDeltaMs = baseStepMs * multiplier

                        when {
                            com.euthopiar.ui.navigation.NavChrome.desktopChrome && event.key == Key.V &&
                                (noOpenSheet || uiState.activeSidePanel == PlayerSidePanelType.VIDEO) -> {
                                if (event.nativeKeyEvent.repeatCount == 0) {
                                    if (uiState.activeSidePanel == PlayerSidePanelType.VIDEO) {
                                        viewModel.closeSidePanel()
                                    } else {
                                        viewModel.openSidePanel(PlayerSidePanelType.VIDEO)
                                    }
                                }
                                return@onPreviewKeyEvent true
                            }
                            com.euthopiar.ui.navigation.NavChrome.desktopChrome && noOpenSheet && event.key == Key.A -> {
                                if (event.nativeKeyEvent.repeatCount == 0) {
                                    val nextEnabled = !videoPictureSettings.ambientGlowEnabled
                                    videoPictureSettings = videoPictureSettings.copy(ambientGlowEnabled = nextEnabled)
                                    val pct = (videoPictureSettings.ambientGlowIntensity * 100f).toInt()
                                    viewModel.showToast(if (nextEnabled) "Ambient Glow · On ($pct%)" else "Ambient Glow · Off")
                                }
                                return@onPreviewKeyEvent true
                            }
                            com.euthopiar.ui.navigation.NavChrome.desktopChrome && event.key == Key.X &&
                                (noOpenSheet || uiState.activeSidePanel == PlayerSidePanelType.XRAY) -> {
                                if (event.nativeKeyEvent.repeatCount == 0) {
                                    if (uiState.activeSidePanel == PlayerSidePanelType.XRAY) {
                                        viewModel.closeSidePanel()
                                    } else {
                                        viewModel.openSidePanel(PlayerSidePanelType.XRAY)
                                    }
                                }
                                return@onPreviewKeyEvent true
                            }
                            com.euthopiar.ui.navigation.NavChrome.desktopChrome && noOpenSheet && event.key == Key.F -> {
                                if (event.nativeKeyEvent.repeatCount == 0) {
                                    com.euthopiar.ui.navigation.NavChrome.onToggleWindowFullscreen()
                                }
                                return@onPreviewKeyEvent true
                            }
                            com.euthopiar.ui.navigation.NavChrome.desktopChrome && noOpenSheet && event.key == Key.K -> {
                                if (event.nativeKeyEvent.repeatCount == 0) {
                                    viewModel.togglePlayPause()
                                    viewModel.showControls()
                                }
                                return@onPreviewKeyEvent true
                            }
                            com.euthopiar.ui.navigation.NavChrome.desktopChrome && noOpenSheet && event.key == Key.M -> {
                                if (event.nativeKeyEvent.repeatCount == 0) {
                                    toggleDesktopMute()
                                }
                                return@onPreviewKeyEvent true
                            }
                            com.euthopiar.ui.navigation.NavChrome.desktopChrome && noOpenSheet && event.key == Key.C -> {
                                if (event.nativeKeyEvent.repeatCount == 0) {
                                    viewModel.openSidePanel(PlayerSidePanelType.SUBTITLES)
                                }
                                return@onPreviewKeyEvent true
                            }
                            com.euthopiar.ui.navigation.NavChrome.desktopChrome && noOpenSheet && (isSeekLeft || event.key == Key.J) -> {
                                ignoreNextPreviewPlaybackKeyUp = true
                                viewModel.seekRelative(-seekDeltaMs)
                                viewModel.showControls()
                                return@onPreviewKeyEvent true
                            }
                            com.euthopiar.ui.navigation.NavChrome.desktopChrome && noOpenSheet && (isSeekRight || event.key == Key.L) -> {
                                ignoreNextPreviewPlaybackKeyUp = true
                                viewModel.seekRelative(seekDeltaMs)
                                viewModel.showControls()
                                return@onPreviewKeyEvent true
                            }
                            com.euthopiar.ui.navigation.NavChrome.desktopChrome && noOpenSheet &&
                                (event.key == Key.DirectionUp || keyCode == AndroidKeyEvent.KEYCODE_DPAD_UP) -> {
                                setDesktopVolume(desktopVolume + 0.05f, true)
                                return@onPreviewKeyEvent true
                            }
                            com.euthopiar.ui.navigation.NavChrome.desktopChrome && noOpenSheet && isDownKey -> {
                                ignoreNextPreviewPlaybackKeyUp = true
                                setDesktopVolume(desktopVolume - 0.05f, true)
                                return@onPreviewKeyEvent true
                            }
                            isCaptionsKey -> {
                                if (event.nativeKeyEvent.repeatCount == 0) {
                                    ignoreNextPreviewPlaybackKeyUp = true
                                    if (uiState.activeSidePanel == PlayerSidePanelType.SUBTITLES) {
                                        viewModel.closeSidePanel()
                                    } else {
                                        viewModel.openSidePanel(PlayerSidePanelType.SUBTITLES)
                                    }
                                }
                                return@onPreviewKeyEvent true
                            }
                            isAudioTrackKey -> {
                                if (event.nativeKeyEvent.repeatCount == 0) {
                                    ignoreNextPreviewPlaybackKeyUp = true
                                    if (uiState.activeSidePanel == PlayerSidePanelType.AUDIO) {
                                        viewModel.closeSidePanel()
                                    } else {
                                        viewModel.openSidePanel(PlayerSidePanelType.AUDIO)
                                    }
                                }
                                return@onPreviewKeyEvent true
                            }
                            isInfoKey -> {
                                if (event.nativeKeyEvent.repeatCount == 0) {
                                    ignoreNextPreviewPlaybackKeyUp = true
                                    if (!uiState.controlsVisible) {
                                        viewModel.showControls()
                                    } else {
                                        viewModel.resetAutoHideTimer()
                                    }
                                }
                                return@onPreviewKeyEvent true
                            }
                            isMenuKey -> {
                                if (event.nativeKeyEvent.repeatCount == 0) {
                                    ignoreNextPreviewPlaybackKeyUp = true
                                    if (!uiState.controlsVisible) {
                                        viewModel.showControls()
                                    } else if (uiState.activeSidePanel == PlayerSidePanelType.SETTINGS) {
                                        viewModel.closeSidePanel()
                                    } else {
                                        viewModel.openSidePanel(PlayerSidePanelType.SETTINGS)
                                    }
                                }
                                return@onPreviewKeyEvent true
                            }
                            noOpenSheet && isDedicatedPlayPauseKey -> {
                                if (event.nativeKeyEvent.repeatCount == 0) {
                                    ignoreNextPreviewPlaybackKeyUp = true
                                    viewModel.togglePlayPause()
                                    if (uiState.controlsVisible) viewModel.resetAutoHideTimer()
                                }
                                return@onPreviewKeyEvent true
                            }
                            noOpenSheet && isMediaPlay -> {
                                ignoreNextPreviewPlaybackKeyUp = true
                                viewModel.play()
                                if (uiState.controlsVisible) viewModel.resetAutoHideTimer()
                                return@onPreviewKeyEvent true
                            }
                            noOpenSheet && isMediaPause -> {
                                ignoreNextPreviewPlaybackKeyUp = true
                                viewModel.pause()
                                if (uiState.controlsVisible) viewModel.resetAutoHideTimer()
                                return@onPreviewKeyEvent true
                            }
                            noOpenSheet && isMediaStop -> {
                                ignoreNextPreviewPlaybackKeyUp = true
                                viewModel.pause()
                                return@onPreviewKeyEvent true
                            }
                            noOpenSheet && isFastForward -> {
                                ignoreNextPreviewPlaybackKeyUp = true
                                pendingTvFocusTarget = scrubberFocusRequester
                                viewModel.seekRelative(seekDeltaMs)
                                viewModel.showControls()
                                return@onPreviewKeyEvent true
                            }
                            noOpenSheet && isRewind -> {
                                ignoreNextPreviewPlaybackKeyUp = true
                                pendingTvFocusTarget = scrubberFocusRequester
                                viewModel.seekRelative(-seekDeltaMs)
                                viewModel.showControls()
                                return@onPreviewKeyEvent true
                            }
                            noOpenSheet && isNextKey -> {
                                if (event.nativeKeyEvent.repeatCount == 0 && uiState.hasNextEpisode) {
                                    ignoreNextPreviewPlaybackKeyUp = true
                                    viewModel.playNextEpisode()
                                }
                                return@onPreviewKeyEvent true
                            }
                            noOpenSheet && isPrevKey -> {
                                if (event.nativeKeyEvent.repeatCount == 0 && uiState.hasPrevEpisode) {
                                    ignoreNextPreviewPlaybackKeyUp = true
                                    viewModel.playPrevEpisode()
                                }
                                return@onPreviewKeyEvent true
                            }
                            noOpenSheet && !uiState.controlsVisible && hasActiveCornerPrompt && (isSeekLeft || isSeekRight) -> {
                                ignoreNextPreviewPlaybackKeyUp = true
                                pendingTvFocusTarget = scrubberFocusRequester
                                viewModel.seekRelative(if (isSeekLeft) -seekDeltaMs else seekDeltaMs)
                                viewModel.showControls()
                                return@onPreviewKeyEvent true
                            }
                            noOpenSheet && !uiState.controlsVisible && hasActiveCornerPrompt && isDownKey -> {
                                if (event.nativeKeyEvent.repeatCount == 0) {
                                    ignoreNextPreviewPlaybackKeyUp = true
                                    when {
                                        uiState.showUpNextCard -> viewModel.dismissUpNextCard()
                                        uiState.showSkipIntro || uiState.showSkipOutro -> viewModel.dismissSkipIntro()
                                        uiState.resumeNotice != null -> viewModel.dismissResumeNotice()
                                    }
                                }
                                return@onPreviewKeyEvent true
                            }
                        }
                    }
                }

                if (isTvScreen &&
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
                val isCenterOrEnterKey = event.key == Key.DirectionCenter ||
                    keyCode == AndroidKeyEvent.KEYCODE_DPAD_CENTER ||
                    event.key == Key.Enter || keyCode == AndroidKeyEvent.KEYCODE_ENTER ||
                    event.key == Key.NumPadEnter || keyCode == AndroidKeyEvent.KEYCODE_NUMPAD_ENTER
                val isDedicatedPlayPauseKey = event.key == Key.Spacebar || keyCode == AndroidKeyEvent.KEYCODE_SPACE ||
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
                        isCenterOrEnterKey || isDedicatedPlayPauseKey ||
                        isMediaPlay || isMediaPause || isMediaStop ||
                        isFastForward || isRewind || isNextKey || isPrevKey || isBackOrEscape
                }

                if (!isDown) return@onKeyEvent false

                if (isBackOrEscape) {
                    handleBackNavigation()
                    return@onKeyEvent true
                }

                if (com.euthopiar.ui.navigation.NavChrome.desktopChrome &&
                    event.key == Key.V &&
                    !uiState.isPrePlaySourceSelectionActive &&
                    !isTvStartupBuffering &&
                    !isTvErrorVisible
                ) {
                    if (uiState.activeSidePanel == PlayerSidePanelType.VIDEO) {
                        viewModel.closeSidePanel()
                    } else {
                        viewModel.openSidePanel(PlayerSidePanelType.VIDEO)
                    }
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

                // When HUD controls are visible or a child holds focus on TV, keep Center/OK acting on focused control.
                if (windowDimensions.isTV && (!isPlayerRootFocused || uiState.controlsVisible)) {
                    return@onKeyEvent false
                }

                if (!windowDimensions.isTV && uiState.isScreenLocked) {
                    if (isSeekLeft || isSeekRight || isUpKey || isDownKey ||
                        isCenterOrEnterKey || isDedicatedPlayPauseKey ||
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
                val hasActiveCornerPrompt = windowDimensions.isTV && !uiState.isLiveStream &&
                    (uiState.showSkipIntro || uiState.showSkipOutro || uiState.showUpNextCard || uiState.resumeNotice != null)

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
                    isCenterOrEnterKey -> {
                        if (windowDimensions.isTV) {
                            if (hasActiveCornerPrompt) {
                                when {
                                    uiState.showUpNextCard -> viewModel.playUpNextNow()
                                    uiState.showSkipOutro -> viewModel.skipOutro()
                                    uiState.showSkipIntro -> viewModel.skipIntro()
                                    uiState.resumeNotice != null -> {
                                        viewModel.seekTo(0L)
                                        viewModel.dismissResumeNotice()
                                    }
                                }
                            } else if (!uiState.controlsVisible) {
                                ignoreNextCenterRevealKeyUp = true
                                viewModel.showControls()
                            }
                        } else {
                            viewModel.togglePlayPause()
                        }
                        true
                    }
                    isDedicatedPlayPauseKey -> {
                        viewModel.togglePlayPause()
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
                        viewModel.seekRelative(seekDeltaMs)
                        viewModel.showControls()
                        true
                    }
                    isRewind -> {
                        viewModel.seekRelative(-seekDeltaMs)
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
                            setBackgroundColor(android.graphics.Color.BLACK)
                            setShutterBackgroundColor(android.graphics.Color.BLACK)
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

            // Subtle live Ambient Cinema Glow whisper illuminating the translucent HUD edges on desktop
            if (com.euthopiar.ui.navigation.NavChrome.desktopChrome && uiState.controlsVisible && videoPictureSettings.ambientGlowEnabled) {
                androidx.compose.foundation.Canvas(modifier = Modifier.fillMaxSize()) {
                    val glow = VideoPictureBridge.ambientColors.value
                    val intensity = VideoPictureBridge.ambientIntensity.value
                    if (!glow.isEmpty && intensity > 0.01f) {
                        val hudAlpha = (0.18f * intensity).coerceIn(0f, 0.22f)
                        drawRect(
                            brush = androidx.compose.ui.graphics.Brush.verticalGradient(
                                0.0f to glow.topCenter.copy(alpha = hudAlpha * 0.75f),
                                0.22f to Color.Transparent,
                                0.74f to Color.Transparent,
                                1.0f to glow.bottomCenter.copy(alpha = hudAlpha)
                            )
                        )
                    }
                }
            }

            // Slight 25% black dim when video is paused
            if (!uiState.isPlaying && !uiState.isLoading && !uiState.isBuffering) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.25f))
                )
            }

            // Desktop mouse interaction layer:
            // - Mouse move reveals HUD immediately
            // - Mouse wheel adjusts volume (+/- 5%)
            // - Single click toggles play/pause instantly (0ms lag); quick second click (<260ms) toggles fullscreen
            if (com.euthopiar.ui.navigation.NavChrome.desktopChrome && !isTvStartupBuffering && !isTvErrorVisible) {
                var lastMoveNotifyMs by remember { mutableLongStateOf(0L) }
                var lastClickTimeMs by remember { mutableLongStateOf(0L) }
                var lastClickToggledPlay by remember { mutableStateOf(false) }
                val latestDesktopVolume by rememberUpdatedState(desktopVolume)
                val latestSetDesktopVolume by rememberUpdatedState(setDesktopVolume)
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(uiState.activeSidePanel, uiState.isEpisodeSelectorOpen) {
                            awaitPointerEventScope {
                                while (true) {
                                    val event = awaitPointerEvent(androidx.compose.ui.input.pointer.PointerEventPass.Initial)
                                    when (event.type) {
                                        PointerEventType.Move -> {
                                            val now = System.currentTimeMillis()
                                            if (now - lastMoveNotifyMs > 180L) {
                                                lastMoveNotifyMs = now
                                                viewModel.showControls()
                                            }
                                        }
                                        PointerEventType.Scroll -> {
                                            if (uiState.activeSidePanel == PlayerSidePanelType.NONE && !uiState.isEpisodeSelectorOpen) {
                                                val dy = event.changes.firstOrNull()?.scrollDelta?.y ?: 0f
                                                if (dy != 0f) {
                                                    val delta = if (dy < 0f) 0.05f else -0.05f
                                                    latestSetDesktopVolume(latestDesktopVolume + delta, true)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        .pointerInput(uiState.activeSidePanel, uiState.isEpisodeSelectorOpen) {
                            detectTapGestures(
                                onTap = {
                                    if (uiState.activeSidePanel != PlayerSidePanelType.NONE) {
                                        viewModel.closeSidePanel()
                                        lastClickTimeMs = 0L
                                        lastClickToggledPlay = false
                                    } else if (uiState.isEpisodeSelectorOpen) {
                                        viewModel.setEpisodeSelectorOpen(false)
                                        lastClickTimeMs = 0L
                                        lastClickToggledPlay = false
                                    } else {
                                        val now = System.currentTimeMillis()
                                        if (now - lastClickTimeMs in 1L..280L) {
                                            // Double-click: revert the first click's pause toggle and toggle fullscreen.
                                            if (lastClickToggledPlay) {
                                                viewModel.togglePlayPause()
                                            }
                                            lastClickTimeMs = 0L
                                            lastClickToggledPlay = false
                                            com.euthopiar.ui.navigation.NavChrome.onToggleWindowFullscreen()
                                        } else {
                                            lastClickTimeMs = now
                                            lastClickToggledPlay = true
                                            viewModel.togglePlayPause()
                                            viewModel.showControls()
                                        }
                                    }
                                }
                            )
                        }
                )
            }

            run {
                    val activeError = tvActiveError
                    val showTvHud = !isTvStartupBuffering && !isTvErrorVisible
                    val hasTvModalOverlay = uiState.activeSidePanel != PlayerSidePanelType.NONE ||
                        uiState.isEpisodeSelectorOpen ||
                        uiState.qualityConflictNotice != null
                    val density = LocalDensity.current
                    val tvHudShiftPx = remember(density) { with(density) { (156.dp - 32.dp).toPx() } }
                    val tvOverlayTranslationY by animateFloatAsState(
                        targetValue = if (uiState.controlsVisible && showTvHud) -tvHudShiftPx else 0f,
                        animationSpec = if (reduceMotion) snap() else EuthopiarMotionTokens.SpringFocus,
                        label = "tvOverlayTranslationY"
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
                        onBack = onBack,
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
                            onBack = onBack,
                            videoPictureSettings = videoPictureSettings,
                            desktopVolume = desktopVolume,
                            onVolumeChange = { setDesktopVolume(it, false) },
                            onToggleMute = toggleDesktopMute,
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
                        onSelectSubtitleSize = { viewModel.setSubtitleSize(it) },
                        onSelectSubtitleColor = { viewModel.setSubtitleColor(it) },
                        onToggleSubtitleBackground = { viewModel.setSubtitleBackground(it) },
                        onToggleSubtitleOutline = { viewModel.setSubtitleOutline(it) },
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
                        videoPictureSettings = videoPictureSettings,
                        onUpdateVideoPicture = { videoPictureSettings = it.clamped() },
                        onResetVideoPicture = { videoPictureSettings = VideoPictureSettings.DEFAULT },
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
                            .padding(end = Dimens.TvOverscanPadding, bottom = 32.dp)
                            .graphicsLayer { translationY = tvOverlayTranslationY }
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
                                start = if (tvSkipAlign == Alignment.BottomStart) Dimens.TvOverscanPadding else 0.dp,
                                end = if (tvSkipAlign == Alignment.BottomEnd) Dimens.TvOverscanPadding else 0.dp,
                                bottom = if (tvSkipAlign == Alignment.BottomEnd && uiState.showUpNextCard) {
                                    32.dp + 168.dp
                                } else {
                                    32.dp
                                }
                            )
                            .graphicsLayer { translationY = tvOverlayTranslationY }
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
                            .padding(start = Dimens.TvOverscanPadding, bottom = 32.dp)
                            .graphicsLayer { translationY = tvOverlayTranslationY }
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
    onBack: () -> Unit,
    videoPictureSettings: VideoPictureSettings,
    desktopVolume: Float,
    onVolumeChange: (Float) -> Unit,
    onToggleMute: () -> Unit,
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
        onOpenVideo = { viewModel.openSidePanel(PlayerSidePanelType.VIDEO) },
        onOpenXRay = { viewModel.openSidePanel(PlayerSidePanelType.XRAY) },
        videoPictureSettings = videoPictureSettings,
        desktopVolume = desktopVolume,
        onVolumeChange = onVolumeChange,
        onToggleMute = onToggleMute,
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
        onBack = onBack,
        modifier = Modifier
            .zIndex(14f)
            .focusProperties { canFocus = !hasTvModalOverlay }
    )
}

@Composable
private fun TvEcosystemPlaybackReporter(
    viewModel: PlayerViewModel,
    mediaId: String,
    isPlaying: Boolean,
    mediaTitle: String,
    episodeTitle: String?,
    seasonNumber: Int?,
    episodeNumber: Int?,
    durationMs: Long,
    fallbackPositionMs: Long,
    posterUrl: String?
) {
    val tvTimeline by viewModel.tvTimeline.collectAsState()
    val effectivePosMs = if (tvTimeline.currentPositionMs > 0L || fallbackPositionMs == 0L) {
        tvTimeline.currentPositionMs
    } else {
        fallbackPositionMs
    }
    val effectiveDurationMs = if (tvTimeline.durationMs > 0L) tvTimeline.durationMs else durationMs
    val currentPosSec = effectivePosMs / 1000L

    LaunchedEffect(
        mediaId,
        isPlaying,
        mediaTitle,
        episodeTitle,
        seasonNumber,
        episodeNumber,
        currentPosSec,
        effectiveDurationMs,
        posterUrl
    ) {
        com.euthopiar.tv.ecosystem.TvEcosystemBridge.updatePlaybackStatus(
            isPlaying = isPlaying,
            mediaId = mediaId,
            title = mediaTitle,
            episodeTitle = episodeTitle,
            seasonNumber = seasonNumber,
            episodeNumber = episodeNumber,
            positionMs = effectivePosMs,
            durationMs = effectiveDurationMs,
            posterUrl = posterUrl
        )
    }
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
    val baseBottomDp = 28.dp
    val baseTopDp = 24.dp
    val targetBottomPadding = when {
        controlsVisible && hasResumeNotice -> maxOf(hudClearanceDp, 140.dp)
        controlsVisible -> hudClearanceDp
        hasResumeNotice -> 72.dp
        else -> baseBottomDp
    }
    val reduceMotion = LocalReduceMotion.current
    val density = LocalDensity.current
    val targetTranslationY = remember(isTop, targetBottomPadding, controlsVisible, density) {
        with(density) {
            if (isTop) {
                if (controlsVisible) (76.dp - baseTopDp).toPx() else 0f
            } else {
                -((targetBottomPadding - baseBottomDp).coerceAtLeast(0.dp)).toPx()
            }
        }
    }
    val subtitleTranslationY by animateFloatAsState(
        targetValue = targetTranslationY,
        animationSpec = if (reduceMotion) snap() else EuthopiarMotionTokens.SpringFocus,
        label = "subTranslationY"
    )

    // Subtitle colour presets (user content, not UI chrome)
    val textColor = SubtitleColors.resolve(subtitleColor)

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
        enter = if (reduceMotion) fadeIn(snap()) else fadeIn(tween(Motion.DurationMicro, easing = HudEnterEasing)),
        exit = if (reduceMotion) fadeOut(snap()) else fadeOut(tween(Motion.DurationHudExit, easing = HudExitEasing)),
        modifier = modifier
            .padding(
                start = Dimens.TvOverscanPadding,
                end = Dimens.TvOverscanPadding,
                top = if (isTop) baseTopDp else 0.dp,
                bottom = if (!isTop) baseBottomDp else 0.dp
            )
            .graphicsLayer { translationY = subtitleTranslationY }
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
                val effectiveSize = fontSizeSp.coerceIn(14, 36)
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
    val reduceMotion = LocalReduceMotion.current
    AnimatedVisibility(
        visible = visible && nextEpisode != null,
        enter = if (reduceMotion) fadeIn(snap()) else fadeIn(tween(240, easing = HudEnterEasing)) +
            slideInHorizontally(tween(240, easing = HudEnterEasing)) { it / 2 },
        exit = if (reduceMotion) fadeOut(snap()) else fadeOut(tween(Motion.DurationHudExit, easing = HudExitEasing)) +
            slideOutHorizontally(tween(Motion.DurationHudExit, easing = HudExitEasing)) { it / 2 },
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
                        style = PlayerTokens.SheetSubtitle.copy(fontSize = 14.sp, fontFeatureSettings = "tnum")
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
                                imageVector = LucideIcons.Close,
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
                            targetSize = coil3.size.Size(240, 135),
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "S${nextEpisode.seasonNumber} · E${nextEpisode.episodeNumber}",
                            color = Color.White.copy(alpha = 0.70f),
                            style = PlayerTokens.RowMeta.copy(fontSize = 14.sp, fontFeatureSettings = "tnum")
                        )
                        Text(
                            text = nextEpisode.title.ifBlank { "Episode ${nextEpisode.episodeNumber}" },
                            color = Color.White,
                            style = PlayerTokens.RowTitle.copy(fontSize = 16.sp),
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
                        .height(48.dp)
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
                            style = AppTypography.labelLarge.copy(fontSize = 16.sp, fontWeight = FontWeight.Medium)
                        )
                    }
                }
            }
        }
    }
}
