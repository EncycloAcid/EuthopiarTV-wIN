package com.euthopiar.ui.components

import android.content.Context
import android.graphics.Matrix
import android.view.TextureView
import android.view.ViewGroup
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.widget.FrameLayout
import androidx.annotation.OptIn
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.focusable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import com.euthopiar.ui.icons.LucideIcons
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.zIndex
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.VideoSize
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.exoplayer.source.MergingMediaSource
import com.euthopiar.core.trailer.TrailerExtractionPlatform
import com.euthopiar.core.trailer.TrailerPlaybackResolver
import com.euthopiar.core.trailer.TrailerPlaybackSource
import com.euthopiar.ui.details.YoutubeChunkedDataSourceFactory
import com.euthopiar.ui.theme.AppFontFamily
import com.euthopiar.ui.theme.EuthopiarMotionTokens
import com.euthopiar.ui.theme.HairlineWidth
import com.euthopiar.ui.theme.LocalAmoledMode
import com.euthopiar.ui.theme.LocalReduceMotion
import com.euthopiar.ui.theme.ShapeFull
import com.euthopiar.ui.theme.heroMoodGlassSurface
import com.euthopiar.ui.theme.pressable
import com.euthopiar.ui.theme.rememberHeroMoodGlassColor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Extracts a clean 11-character YouTube video ID from various URL formats.
 */
fun extractYouTubeVideoId(url: String): String? {
    val clean = url.trim()
    return when {
        clean.contains("v=") -> clean.substringAfter("v=").substringBefore("&")
        clean.contains("youtu.be/") -> clean.substringAfter("youtu.be/").substringBefore("?").substringBefore("&")
        clean.contains("embed/") -> clean.substringAfter("embed/").substringBefore("?").substringBefore("&")
        clean.matches(Regex("^[a-zA-Z0-9_-]{11}$")) -> clean
        else -> null
    }
}

/**
 * Native hardware-accelerated Media3 ExoPlayer trailer player surface.
 *
 * Uses InnerTube stream extraction and YoutubeChunkedDataSourceFactory to stream raw
 * video and audio directly with zero iframe chrome, zero webview overhead, and instant response.
 */
@OptIn(UnstableApi::class, ExperimentalComposeUiApi::class)
@Composable
fun TrailerPlayerSurface(
    trailerUrl: String,
    modifier: Modifier = Modifier,
    startMuted: Boolean = true,
    autoPlay: Boolean = true,
    posterUrl: String? = null,
    showBuiltInTopChrome: Boolean = true,
    isFullscreen: Boolean = false,
    enableTvRemoteControls: Boolean = false,
    playPauseFocusRequester: FocusRequester? = null,
    onToggleFullscreen: (() -> Unit)? = null,
    onControlsVisibilityChanged: ((Boolean) -> Unit)? = null,
    onPlaybackFailure: (() -> Unit)? = null,
    onOpenExternal: (() -> Unit)? = null,
    onCloseVideo: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val reduceMotion = LocalReduceMotion.current
    val isAmoled = LocalAmoledMode.current
    val coroutineScope = rememberCoroutineScope()

    val latestOnControlsVisibilityChanged = rememberUpdatedState(onControlsVisibilityChanged)
    val latestOnPlaybackFailure = rememberUpdatedState(onPlaybackFailure)

    var playbackSource by remember(trailerUrl) { mutableStateOf<TrailerPlaybackSource?>(null) }
    var isPlayerReady by remember { mutableStateOf(false) }
    var isPlaying by remember { mutableStateOf(false) }
    var isBuffering by remember { mutableStateOf(true) }
    var isMuted by remember { mutableStateOf(startMuted) }
    var showPlayPauseIndicator by remember { mutableStateOf(false) }
    var hasRenderedFirstFrame by remember(trailerUrl) { mutableStateOf(false) }
    var playerContainer by remember { mutableStateOf<TrailerTextureContainer?>(null) }
    var positionMs by remember(trailerUrl) { mutableLongStateOf(0L) }
    var durationMs by remember(trailerUrl) { mutableLongStateOf(0L) }
    var pendingSeekTargetMs by remember(trailerUrl) { mutableStateOf<Long?>(null) }
    var seekDebounceJob by remember(trailerUrl) { mutableStateOf<Job?>(null) }

    var controlsVisible by remember { mutableStateOf(true) }
    var interactionTick by remember { mutableIntStateOf(0) }

    // Notify controls visibility changes
    LaunchedEffect(controlsVisible, isPlaying) {
        latestOnControlsVisibilityChanged.value?.invoke(controlsVisible || !isPlaying)
    }

    // Auto-hide controls when playing (2600ms inactivity timer)
    LaunchedEffect(controlsVisible, isPlaying, interactionTick) {
        if (!isPlaying) {
            controlsVisible = true
        } else if (controlsVisible) {
            delay(2600L)
            controlsVisible = false
        }
    }

    // Resolve InnerTube stream sources
    LaunchedEffect(trailerUrl) {
        if (trailerUrl.isBlank()) {
            isBuffering = false
            latestOnPlaybackFailure.value?.invoke()
            return@LaunchedEffect
        }
        isBuffering = true
        val resolved = withContext(Dispatchers.IO) {
            TrailerPlaybackResolver.resolveFromYouTubeUrl(
                youtubeUrl = trailerUrl,
                maxVideoHeight = 1080
            )
        }
        if (resolved == null) {
            isBuffering = false
            latestOnPlaybackFailure.value?.invoke()
        } else {
            playbackSource = resolved
        }
    }

    val source = playbackSource

    // Build ExoPlayer instance when playbackSource is resolved
    val exoPlayer = remember(source) {
        if (source == null) null
        else {
            val dataSourceFactory = YoutubeChunkedDataSourceFactory(TrailerExtractionPlatform.defaultHeaders)
            val mediaSourceFactory = DefaultMediaSourceFactory(dataSourceFactory)
            ExoPlayer.Builder(context)
                .setMediaSourceFactory(mediaSourceFactory)
                .build()
                .apply {
                    trackSelectionParameters = trackSelectionParameters
                        .buildUpon()
                        .setMaxVideoSize(1920, 1080)
                        .setMaxVideoBitrate(8_000_000)
                        .build()
                    val audioUrl = source.audioUrl
                    if (!audioUrl.isNullOrBlank()) {
                        val videoSource = mediaSourceFactory.createMediaSource(MediaItem.fromUri(source.videoUrl))
                        val audioSource = mediaSourceFactory.createMediaSource(MediaItem.fromUri(audioUrl))
                        setMediaSource(MergingMediaSource(videoSource, audioSource))
                    } else {
                        setMediaItem(MediaItem.fromUri(source.videoUrl))
                    }
                    repeatMode = Player.REPEAT_MODE_OFF
                    volume = if (isMuted) 0f else 1f
                    playWhenReady = autoPlay
                    prepare()
                }
        }
    }

    // Auto-hide play/pause indicator after 700ms (built-in top chrome mode)
    LaunchedEffect(showPlayPauseIndicator) {
        if (showPlayPauseIndicator) {
            delay(700L)
            showPlayPauseIndicator = false
        }
    }

    // Attach ExoPlayer listeners and lifecycle observers
    DisposableEffect(exoPlayer, lifecycleOwner) {
        fun detachVideoSurface() {
            exoPlayer?.let { playerContainer?.detachPlayer(it) }
        }

        val listener = object : Player.Listener {
            override fun onVideoSizeChanged(videoSize: VideoSize) {
                playerContainer?.setVideoSize(videoSize)
            }

            override fun onRenderedFirstFrame() {
                hasRenderedFirstFrame = true
                isBuffering = false
                isPlayerReady = true
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                when (playbackState) {
                    Player.STATE_BUFFERING -> {
                        isBuffering = true
                    }
                    Player.STATE_READY -> {
                        isBuffering = false
                        isPlayerReady = true
                    }
                    Player.STATE_ENDED -> {
                        isBuffering = false
                        isPlaying = false
                        exoPlayer?.seekTo(0)
                        if (autoPlay) {
                            exoPlayer?.play()
                        }
                    }
                    Player.STATE_IDLE -> Unit
                }
            }

            override fun onIsPlayingChanged(playing: Boolean) {
                isPlaying = playing
                if (playing) {
                    isBuffering = false
                }
            }

            override fun onPlayerError(error: PlaybackException) {
                detachVideoSurface()
                TrailerPlaybackResolver.invalidateCache(trailerUrl)
                isBuffering = false
                isPlaying = false
                latestOnPlaybackFailure.value?.invoke()
            }
        }

        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_PAUSE, Lifecycle.Event.ON_STOP -> {
                    exoPlayer?.pause()
                    detachVideoSurface()
                }
                Lifecycle.Event.ON_RESUME -> {
                    exoPlayer?.let { player ->
                        playerContainer?.attachPlayer(player)
                        if (autoPlay && isPlaying) {
                            player.play()
                        }
                    }
                }
                else -> Unit
            }
        }

        exoPlayer?.addListener(listener)
        lifecycleOwner.lifecycle.addObserver(observer)

        onDispose {
            seekDebounceJob?.cancel()
            seekDebounceJob = null
            pendingSeekTargetMs = null
            lifecycleOwner.lifecycle.removeObserver(observer)
            exoPlayer?.removeListener(listener)
            detachVideoSurface()
            exoPlayer?.stop()
            exoPlayer?.release()
            playerContainer = null
        }
    }

    // React to mute toggle
    LaunchedEffect(exoPlayer, isMuted) {
        exoPlayer?.volume = if (isMuted) 0f else 1f
    }

    // Track trailer progress while cinema HUD is visible
    LaunchedEffect(exoPlayer, controlsVisible, isPlaying) {
        val player = exoPlayer ?: return@LaunchedEffect
        while (controlsVisible || !isPlaying) {
            if (pendingSeekTargetMs == null) {
                positionMs = player.currentPosition.coerceAtLeast(0L)
            }
            durationMs = player.duration.takeIf { it > 0L } ?: 0L
            delay(250L)
        }
    }

    fun seekTrailerBy(deltaMs: Long) {
        val player = exoPlayer ?: return
        val effectiveDuration = player.duration.takeIf { it > 0L } ?: durationMs
        val anchor = pendingSeekTargetMs ?: player.currentPosition.coerceAtLeast(0L)
        val rawTarget = anchor + deltaMs
        val clamped = if (effectiveDuration > 0L) {
            rawTarget.coerceIn(0L, effectiveDuration)
        } else {
            rawTarget.coerceAtLeast(0L)
        }
        pendingSeekTargetMs = clamped
        positionMs = clamped
        if (effectiveDuration > 0L) {
            durationMs = effectiveDuration
        }
        seekDebounceJob?.cancel()
        seekDebounceJob = coroutineScope.launch {
            delay(220L)
            val commitTarget = pendingSeekTargetMs ?: clamped
            player.seekTo(commitTarget)
            pendingSeekTargetMs = null
        }
        controlsVisible = true
        interactionTick++
    }

    val hudVisible = controlsVisible || !isPlaying || isBuffering
    val fallbackPlayFocusRequester = remember { FocusRequester() }
    val resolvedPlayFocusRequester = playPauseFocusRequester ?: fallbackPlayFocusRequester
    val trailerHostFocusRequester = remember { FocusRequester() }
    LaunchedEffect(enableTvRemoteControls, hudVisible) {
        if (!enableTvRemoteControls) return@LaunchedEffect
        val target = if (hudVisible) resolvedPlayFocusRequester else trailerHostFocusRequester
        for (attempt in 0 until 6) {
            withFrameNanos { }
            val focused = runCatching {
                target.requestFocus()
                true
            }.getOrDefault(false)
            if (focused) break
        }
    }

    val surfaceAlpha by animateFloatAsState(
        targetValue = if (hasRenderedFirstFrame) 1f else 0f,
        animationSpec = if (reduceMotion) snap() else tween(durationMillis = 400),
        label = "trailerSurfaceAlpha"
    )
    var trailerBackArmed by remember { mutableStateOf(false) }

    Box(
        modifier = modifier
            .background(Color.Black)
            .clipToBounds()
            .then(
                if (enableTvRemoteControls) {
                    Modifier
                        .focusGroup()
                        .onPreviewKeyEvent { event ->
                            val nativeKeyCode = event.nativeKeyEvent.keyCode
                            val isBackKey = event.key == Key.Back ||
                                event.key == Key.Escape ||
                                nativeKeyCode == android.view.KeyEvent.KEYCODE_BACK ||
                                nativeKeyCode == android.view.KeyEvent.KEYCODE_ESCAPE
                            if (isBackKey && onCloseVideo != null) {
                                return@onPreviewKeyEvent when (event.type) {
                                    KeyEventType.KeyDown -> {
                                        if (event.nativeKeyEvent.repeatCount == 0) {
                                            trailerBackArmed = true
                                        }
                                        true
                                    }
                                    KeyEventType.KeyUp -> {
                                        val wasArmed = trailerBackArmed
                                        trailerBackArmed = false
                                        if (wasArmed && !event.nativeKeyEvent.isCanceled) {
                                            exoPlayer?.pause()
                                            onCloseVideo()
                                        }
                                        true
                                    }
                                    else -> false
                                }
                            }
                            if (event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                            when {
                                event.key == Key.MediaPlayPause ||
                                    event.key == Key.Spacebar ||
                                    nativeKeyCode == android.view.KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE ||
                                    nativeKeyCode == android.view.KeyEvent.KEYCODE_SPACE ||
                                    nativeKeyCode == android.view.KeyEvent.KEYCODE_HEADSETHOOK -> {
                                    exoPlayer?.let { player ->
                                        if (player.isPlaying) player.pause() else player.play()
                                    }
                                    controlsVisible = true
                                    interactionTick++
                                    true
                                }
                                event.key == Key.MediaPlay ||
                                    nativeKeyCode == android.view.KeyEvent.KEYCODE_MEDIA_PLAY -> {
                                    exoPlayer?.play()
                                    controlsVisible = true
                                    interactionTick++
                                    true
                                }
                                event.key == Key.MediaPause ||
                                    nativeKeyCode == android.view.KeyEvent.KEYCODE_MEDIA_PAUSE -> {
                                    exoPlayer?.pause()
                                    controlsVisible = true
                                    interactionTick++
                                    true
                                }
                                event.key == Key.MediaRewind ||
                                    nativeKeyCode == android.view.KeyEvent.KEYCODE_MEDIA_REWIND ||
                                    nativeKeyCode == android.view.KeyEvent.KEYCODE_MEDIA_STEP_BACKWARD -> {
                                    seekTrailerBy(-10_000L)
                                    true
                                }
                                event.key == Key.MediaFastForward ||
                                    nativeKeyCode == android.view.KeyEvent.KEYCODE_MEDIA_FAST_FORWARD ||
                                    nativeKeyCode == android.view.KeyEvent.KEYCODE_MEDIA_STEP_FORWARD -> {
                                    seekTrailerBy(10_000L)
                                    true
                                }
                                event.key == Key.VolumeMute || event.key == Key.M -> {
                                    isMuted = !isMuted
                                    controlsVisible = true
                                    interactionTick++
                                    true
                                }
                                !hudVisible && (event.key == Key.DirectionLeft ||
                                    nativeKeyCode == android.view.KeyEvent.KEYCODE_DPAD_LEFT) -> {
                                    seekTrailerBy(-10_000L)
                                    true
                                }
                                !hudVisible && (event.key == Key.DirectionRight ||
                                    nativeKeyCode == android.view.KeyEvent.KEYCODE_DPAD_RIGHT) -> {
                                    seekTrailerBy(10_000L)
                                    true
                                }
                                !hudVisible && (event.key == Key.DirectionUp ||
                                    event.key == Key.DirectionDown ||
                                    event.key == Key.DirectionCenter ||
                                    event.key == Key.Enter ||
                                    event.key == Key.NumPadEnter ||
                                    nativeKeyCode == android.view.KeyEvent.KEYCODE_DPAD_CENTER ||
                                    nativeKeyCode == android.view.KeyEvent.KEYCODE_ENTER ||
                                    nativeKeyCode == android.view.KeyEvent.KEYCODE_NUMPAD_ENTER) -> {
                                    controlsVisible = true
                                    interactionTick++
                                    true
                                }
                                else -> false
                            }
                        }
                } else Modifier
            )
    ) {
        // 0. Backdrop / Poster placeholder before first frame
        if (!posterUrl.isNullOrBlank() && !hasRenderedFirstFrame) {
            AppAsyncImage(
                model = posterUrl,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer { alpha = 0.55f }
            )
        }

        // 1. Native TextureView Video Surface
        if (exoPlayer != null) {
            AndroidView(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer { alpha = surfaceAlpha },
                factory = { viewContext ->
                    TrailerTextureContainer(viewContext).apply {
                        layoutParams = ViewGroup.LayoutParams(MATCH_PARENT, MATCH_PARENT)
                        attachPlayer(exoPlayer)
                        playerContainer = this
                    }
                },
                update = { container ->
                    if (playerContainer !== container) {
                        playerContainer = container
                    }
                    container.attachPlayer(exoPlayer)
                }
            )
        }

        // 2. Gesture overlay for touch/pointer interaction (never intercepts TV D-pad focus)
        if (!enableTvRemoteControls) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {
                            if (showBuiltInTopChrome) {
                                exoPlayer?.let { player ->
                                    if (player.isPlaying) {
                                        player.pause()
                                    } else {
                                        player.play()
                                    }
                                    showPlayPauseIndicator = true
                                }
                            } else {
                                controlsVisible = !controlsVisible
                                interactionTick++
                            }
                        }
                    )
            )
        }

        if (showBuiltInTopChrome) {
            // Top gradient scrim so native overlay buttons remain legible
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .height(40.dp)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color.Black.copy(alpha = 0.35f),
                                Color.Transparent
                            )
                        )
                    )
            )

            // 4. Center Loading spinner while initializing/buffering
            AnimatedVisibility(
                visible = isBuffering && !isPlaying,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier.align(Alignment.Center)
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.65f)),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(
                        color = Color.White,
                        strokeWidth = 2.5.dp,
                        modifier = Modifier.size(26.dp)
                    )
                }
            }

            // 5. Center Play / Pause momentary flash indicator
            AnimatedVisibility(
                visible = showPlayPauseIndicator,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier.align(Alignment.Center)
            ) {
                Box(
                    modifier = Modifier
                        .size(54.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.60f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isPlaying) LucideIcons.Play else LucideIcons.Pause,
                        contentDescription = if (isPlaying) "Playing" else "Paused",
                        tint = Color.White,
                        modifier = Modifier.size(30.dp)
                    )
                }
            }

            // 6. Top-Right Native Controls: Mute toggle & Close button
            Row(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Mute / Unmute button
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.55f))
                        .border(0.5.dp, Color.White.copy(alpha = 0.20f), CircleShape)
                        .clickable {
                            isMuted = !isMuted
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isMuted) LucideIcons.VolumeMute else LucideIcons.VolumeUp,
                        contentDescription = if (isMuted) "Unmute" else "Mute",
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                }

                // Close button (if provided)
                if (onCloseVideo != null) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.55f))
                            .border(0.5.dp, Color.White.copy(alpha = 0.20f), CircleShape)
                        .clickable {
                            exoPlayer?.pause()
                            onCloseVideo()
                        },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = LucideIcons.Close,
                            contentDescription = "Close trailer",
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        } else if (enableTvRemoteControls) {
            // 10-foot TV Cinema Overlay: buffer indicator center + unified horizontal bottom dock
            if (isBuffering && !hasRenderedFirstFrame) {
                Box(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .size(60.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF0E1017).copy(alpha = 0.74f))
                        .border(0.6.dp, Color.White.copy(alpha = 0.22f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(
                        color = Color.White,
                        strokeWidth = 2.4.dp,
                        modifier = Modifier.size(28.dp)
                    )
                }
            }

            // Focus sentinel keeps D-pad input trapped inside the trailer overlay when the HUD auto-hides.
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .focusRequester(trailerHostFocusRequester)
                    .focusProperties {
                        canFocus = !hudVisible
                        up = FocusRequester.Cancel
                        down = FocusRequester.Cancel
                        left = FocusRequester.Cancel
                        right = FocusRequester.Cancel
                    }
                    .focusable(enabled = !hudVisible)
            )

            AnimatedVisibility(
                visible = hudVisible,
                enter = if (reduceMotion) {
                    fadeIn(snap())
                } else {
                    fadeIn(tween(200, easing = FastOutSlowInEasing)) +
                        slideInVertically(tween(220, easing = FastOutSlowInEasing)) { it / 4 }
                },
                exit = if (reduceMotion) {
                    fadeOut(snap())
                } else {
                    fadeOut(tween(180)) +
                        slideOutVertically(tween(180)) { it / 5 }
                },
                modifier = Modifier.fillMaxSize()
            ) {
                val rewindFocus = remember { FocusRequester() }
                val forwardFocus = remember { FocusRequester() }
                val muteFocus = remember { FocusRequester() }
                val externalFocus = remember { FocusRequester() }
                val closeFocus = remember { FocusRequester() }

                val railOrder = remember(onOpenExternal != null, onCloseVideo != null) {
                    buildList {
                        add(rewindFocus)
                        add(resolvedPlayFocusRequester)
                        add(forwardFocus)
                        add(muteFocus)
                        if (onOpenExternal != null) add(externalFocus)
                        if (onCloseVideo != null) add(closeFocus)
                    }
                }
                fun neighborModifiers(idx: Int): Modifier {
                    val leftReq = railOrder.getOrNull(idx - 1) ?: FocusRequester.Cancel
                    val rightReq = railOrder.getOrNull(idx + 1) ?: FocusRequester.Cancel
                    return Modifier.focusProperties {
                        left = leftReq
                        right = rightReq
                        up = FocusRequester.Cancel
                        down = FocusRequester.Cancel
                    }
                }

                val heroMoodColor = rememberHeroMoodGlassColor(label = "tvTrailerDockMood")

                Box(modifier = Modifier.fillMaxSize()) {
                    // Bottom Cinema Gradient Protection (non-blocking atmospheric scrim for transport dock)
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .height(204.dp)
                            .background(
                                Brush.verticalGradient(
                                    0.00f to Color.Transparent,
                                    0.35f to Color.Black.copy(alpha = 0.42f),
                                    0.72f to Color.Black.copy(alpha = 0.78f),
                                    1.00f to Color.Black.copy(alpha = 0.90f)
                                )
                            )
                    )

                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .padding(horizontal = 36.dp, vertical = 28.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        // Sleek Cinema Time Readout + Progress Rail (isolated scope so 250ms ticks don't recompose dock/video)
                        TrailerCinemaProgressSection(
                            positionMsProvider = { positionMs },
                            durationMsProvider = { durationMs }
                        )

                        // Aligned Single-Row Hero-Glass Cinema Dock (Transport Circles/CTA Left <-> Utility Pills Right)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                TvTrailerDockButton(
                                    icon = LucideIcons.Replay10,
                                    label = null,
                                    contentDescription = "Rewind 10 seconds",
                                    moodColor = heroMoodColor,
                                    modifier = Modifier
                                        .focusRequester(rewindFocus)
                                        .then(neighborModifiers(0)),
                                    onFocus = { interactionTick++ },
                                    onClick = { seekTrailerBy(-10_000L) }
                                )

                                TvTrailerDockButton(
                                    icon = if (isPlaying) LucideIcons.Pause else LucideIcons.Play,
                                    label = if (isPlaying) "Pause" else "Play",
                                    contentDescription = if (isPlaying) "Pause trailer" else "Play trailer",
                                    moodColor = heroMoodColor,
                                    isPrimary = true,
                                    modifier = Modifier
                                        .focusRequester(resolvedPlayFocusRequester)
                                        .then(neighborModifiers(1)),
                                    onFocus = { interactionTick++ },
                                    onClick = {
                                        exoPlayer?.let { player ->
                                            if (player.isPlaying) player.pause() else player.play()
                                        }
                                        interactionTick++
                                    }
                                )

                                TvTrailerDockButton(
                                    icon = LucideIcons.Forward10,
                                    label = null,
                                    contentDescription = "Forward 10 seconds",
                                    moodColor = heroMoodColor,
                                    modifier = Modifier
                                        .focusRequester(forwardFocus)
                                        .then(neighborModifiers(2)),
                                    onFocus = { interactionTick++ },
                                    onClick = { seekTrailerBy(10_000L) }
                                )

                                TvTrailerDockButton(
                                    icon = if (isMuted) LucideIcons.VolumeMute else LucideIcons.VolumeUp,
                                    label = null,
                                    contentDescription = if (isMuted) "Unmute trailer" else "Mute trailer",
                                    moodColor = heroMoodColor,
                                    modifier = Modifier
                                        .focusRequester(muteFocus)
                                        .then(neighborModifiers(3)),
                                    onFocus = { interactionTick++ },
                                    onClick = {
                                        isMuted = !isMuted
                                        interactionTick++
                                    }
                                )
                            }

                            Row(
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                var utilityIdx = 4
                                if (onOpenExternal != null) {
                                    val idx = utilityIdx++
                                    TvTrailerDockButton(
                                        icon = LucideIcons.OpenInNew,
                                        label = "External",
                                        contentDescription = "Open trailer externally",
                                        moodColor = heroMoodColor,
                                        modifier = Modifier
                                            .focusRequester(externalFocus)
                                            .then(neighborModifiers(idx)),
                                        onFocus = { interactionTick++ },
                                        onClick = {
                                            interactionTick++
                                            onOpenExternal()
                                        }
                                    )
                                }
                                if (onCloseVideo != null) {
                                    val idx = utilityIdx
                                    TvTrailerDockButton(
                                        icon = LucideIcons.Close,
                                        label = "Close",
                                        contentDescription = "Close trailer",
                                        moodColor = heroMoodColor,
                                        modifier = Modifier
                                            .focusRequester(closeFocus)
                                            .then(neighborModifiers(idx)),
                                        onFocus = { interactionTick++ },
                                        onClick = {
                                            exoPlayer?.pause()
                                            onCloseVideo()
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        } else {
            // Mobile & Tablet Clean Cinema mode controls overlay
            AnimatedVisibility(
                visible = controlsVisible || !isPlaying || isBuffering,
                enter = fadeIn(tween(180)),
                exit = fadeOut(tween(220)),
                modifier = Modifier.fillMaxSize()
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    // Subtle bottom gradient scrim (height 64.dp, aligned BottomCenter)
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .height(64.dp)
                            .background(
                                Brush.verticalGradient(
                                    listOf(Color.Transparent, Color.Black.copy(alpha = 0.55f))
                                )
                            )
                    )

                    // Center Play/Pause Glass Pill (56.dp circle)
                    Box(
                        modifier = Modifier.align(Alignment.Center),
                        contentAlignment = Alignment.Center
                    ) {
                        if (isBuffering && !hasRenderedFirstFrame) {
                            Box(
                                modifier = Modifier
                                    .size(56.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFF0E1017).copy(alpha = 0.72f))
                                    .border(0.5.dp, Color.White.copy(alpha = 0.22f), CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                CircularProgressIndicator(
                                    color = Color.White,
                                    strokeWidth = 2.2.dp,
                                    modifier = Modifier.size(26.dp)
                                )
                            }
                        } else {
                            val togglePlayPause: () -> Unit = {
                                exoPlayer?.let { player ->
                                    if (player.isPlaying) {
                                        player.pause()
                                    } else {
                                        player.play()
                                    }
                                }
                                interactionTick++
                            }
                            Box(
                                modifier = Modifier
                                    .size(56.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFF0E1017).copy(alpha = 0.72f))
                                    .border(0.5.dp, Color.White.copy(alpha = 0.22f), CircleShape)
                                    .pressable(
                                        role = Role.Button,
                                        onClick = togglePlayPause
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (isPlaying) LucideIcons.Pause else LucideIcons.Play,
                                    contentDescription = if (isPlaying) "Pause" else "Play",
                                    tint = Color.White,
                                    modifier = Modifier.size(28.dp)
                                )
                            }
                        }
                    }

                    // Bottom-Right Control Pill Row
                    Row(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color(0xFF0E1017).copy(alpha = 0.72f))
                                .border(0.5.dp, Color.White.copy(alpha = 0.18f), RoundedCornerShape(12.dp))
                                .pressable(
                                    role = Role.Button,
                                    onClick = {
                                        isMuted = !isMuted
                                        interactionTick++
                                    }
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (isMuted) LucideIcons.VolumeMute else LucideIcons.VolumeUp,
                                contentDescription = if (isMuted) "Unmute" else "Mute",
                                tint = Color.White,
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        if (onToggleFullscreen != null) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(Color(0xFF0E1017).copy(alpha = 0.72f))
                                    .border(0.5.dp, Color.White.copy(alpha = 0.18f), RoundedCornerShape(12.dp))
                                    .pressable(
                                        role = Role.Button,
                                        onClick = {
                                            onToggleFullscreen()
                                            interactionTick++
                                        }
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (isFullscreen) LucideIcons.FullscreenExit else LucideIcons.Fullscreen,
                                    contentDescription = if (isFullscreen) "Exit Fullscreen" else "Fullscreen",
                                    tint = Color.White,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TvTrailerDockButton(
    icon: ImageVector,
    label: String?,
    contentDescription: String,
    moodColor: Color,
    modifier: Modifier = Modifier,
    isPrimary: Boolean = false,
    onFocus: () -> Unit,
    onClick: () -> Unit
) {
    val reduceMotion = LocalReduceMotion.current
    val isAmoled = LocalAmoledMode.current
    var isFocused by remember { mutableStateOf(false) }
    val buttonShape = if (label == null) CircleShape else ShapeFull

    val contentTint by animateColorAsState(
        targetValue = if (isFocused) Color(0xFF0B0B0F) else Color.White,
        animationSpec = if (reduceMotion) snap() else tween(140),
        label = "tvTrailerDockTint"
    )
    val focusFillAlpha by animateFloatAsState(
        targetValue = if (isFocused) 1f else 0f,
        animationSpec = if (reduceMotion) snap() else tween(160, easing = FastOutSlowInEasing),
        label = "tvTrailerDockFill"
    )

    Box(
        modifier = modifier
            .height(48.dp)
            .then(if (label == null) Modifier.width(48.dp) else Modifier)
            .zIndex(if (isFocused) 2f else 0f)
            .tvClickable(
                shape = buttonShape,
                focusedScale = EuthopiarMotionTokens.ControlFocusScale,
                pressScale = EuthopiarMotionTokens.KeyPressRecoilScale,
                focusedBorderWidth = 0.dp,
                focusedElevation = 12.dp,
                onFocusChange = { focused ->
                    isFocused = focused
                    if (focused) onFocus()
                },
                onClickLabel = contentDescription,
                onClick = onClick
            )
            .heroMoodGlassSurface(
                shape = buttonShape,
                moodColor = moodColor,
                isAmoled = isAmoled,
                hazeState = null,
                blurRadius = 12.dp,
                borderWidth = HairlineWidth,
                topLightAlpha = if (isPrimary) 0.24f else 0.13f,
                catchlightAlpha = if (isPrimary) 0.56f else 0.44f,
                useWindowBlurTranslucentFill = !isAmoled
            )
            .then(
                if (focusFillAlpha > 0.001f) {
                    Modifier.background(Color.White.copy(alpha = focusFillAlpha), buttonShape)
                } else {
                    Modifier
                }
            )
            .padding(
                horizontal = when {
                    label == null -> 0.dp
                    isPrimary -> 22.dp
                    else -> 18.dp
                }
            ),
        contentAlignment = Alignment.Center
    ) {
        if (label == null) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = contentTint,
                modifier = Modifier.size(20.dp)
            )
        } else {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = contentTint,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = label,
                    style = TextStyle(
                        fontFamily = AppFontFamily,
                        fontSize = 16.sp,
                        fontWeight = if (isFocused || isPrimary) FontWeight.SemiBold else FontWeight.Medium,
                        color = contentTint,
                        platformStyle = PlatformTextStyle(includeFontPadding = false)
                    ),
                    maxLines = 1,
                    softWrap = false
                )
            }
        }
    }
}

@Composable
private fun TrailerCinemaProgressSection(
    positionMsProvider: () -> Long,
    durationMsProvider: () -> Long
) {
    val positionMs = positionMsProvider()
    val durationMs = durationMsProvider()
    val progressFraction = if (durationMs > 0L) {
        (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
    } else 0f

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = formatTrailerTimeMs(positionMs),
                style = TextStyle(
                    fontFamily = AppFontFamily,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    fontFeatureSettings = "tnum",
                    color = Color.White.copy(alpha = 0.92f),
                    platformStyle = PlatformTextStyle(includeFontPadding = false)
                )
            )
            Text(
                text = if (durationMs > 0L) formatTrailerTimeMs(durationMs) else "--:--",
                style = TextStyle(
                    fontFamily = AppFontFamily,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    fontFeatureSettings = "tnum",
                    color = Color.White.copy(alpha = 0.56f),
                    platformStyle = PlatformTextStyle(includeFontPadding = false)
                )
            )
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(10.dp),
            contentAlignment = Alignment.CenterStart
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp)
                    .clip(ShapeFull)
                    .background(Color.White.copy(alpha = 0.16f))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(progressFraction)
                        .fillMaxHeight()
                        .clip(ShapeFull)
                        .background(
                            Brush.horizontalGradient(
                                listOf(
                                    Color.White.copy(alpha = 0.84f),
                                    Color.White
                                )
                            )
                        )
                )
            }
            if (progressFraction > 0.005f) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Spacer(modifier = Modifier.weight(progressFraction.coerceIn(0.001f, 0.999f)))
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(Color.White)
                    )
                    if (progressFraction < 0.995f) {
                        Spacer(modifier = Modifier.weight((1f - progressFraction).coerceIn(0.001f, 0.999f)))
                    }
                }
            }
        }
    }
}

private fun formatTrailerTimeMs(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    val hrs = totalSec / 3600L
    val mins = (totalSec % 3600L) / 60L
    val secs = totalSec % 60L
    return if (hrs > 0L) "%d:%02d:%02d".format(hrs, mins, secs) else "%d:%02d".format(mins, secs)
}

private class TrailerTextureContainer(
    context: Context,
) : FrameLayout(context) {
    val textureView = TextureView(context)
    private val textureTransform = Matrix()
    private var videoAspectRatio = 16f / 9f
    private var attachedPlayer: ExoPlayer? = null

    init {
        clipChildren = true
        clipToPadding = true
        isFocusable = false
        addView(
            textureView,
            LayoutParams(MATCH_PARENT, MATCH_PARENT),
        )
        textureView.isFocusable = false
        textureView.isClickable = false
    }

    fun attachPlayer(player: ExoPlayer) {
        if (attachedPlayer === player) return
        attachedPlayer?.clearVideoTextureView(textureView)
        attachedPlayer = player
        player.setVideoTextureView(textureView)
    }

    fun detachPlayer(player: ExoPlayer) {
        if (attachedPlayer === player) {
            player.clearVideoTextureView(textureView)
            attachedPlayer = null
        }
    }

    fun setVideoSize(videoSize: VideoSize) {
        if (videoSize.width <= 0 || videoSize.height <= 0) return
        videoAspectRatio = videoSize.width * videoSize.pixelWidthHeightRatio / videoSize.height
        updateTextureTransform()
    }

    override fun onSizeChanged(width: Int, height: Int, oldWidth: Int, oldHeight: Int) {
        super.onSizeChanged(width, height, oldWidth, oldHeight)
        updateTextureTransform()
    }

    private fun updateTextureTransform() {
        val viewWidth = width.toFloat()
        val viewHeight = height.toFloat()
        if (viewWidth <= 0f || viewHeight <= 0f || videoAspectRatio <= 0f) return

        val viewAspectRatio = viewWidth / viewHeight
        textureTransform.reset()
        if (viewAspectRatio > videoAspectRatio) {
            val scaleY = viewAspectRatio / videoAspectRatio
            textureTransform.setScale(1f, scaleY, viewWidth / 2f, viewHeight / 2f)
        } else {
            val scaleX = videoAspectRatio / viewAspectRatio
            textureTransform.setScale(scaleX, 1f, viewWidth / 2f, viewHeight / 2f)
        }
        textureView.setTransform(textureTransform)
    }
}
