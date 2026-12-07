package com.euthopiar.desktop.media

import android.os.Looper
import android.util.Log
import android.view.SurfaceView
import android.view.TextureView
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asComposeImageBitmap
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.Format
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.common.Timeline
import androidx.media3.common.TrackGroup
import androidx.media3.common.TrackSelectionParameters
import androidx.media3.common.Tracks
import androidx.media3.common.VideoSize
import androidx.media3.common.text.CueGroup
import androidx.media3.datasource.HttpDataSource
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.SeekParameters
import androidx.media3.exoplayer.analytics.AnalyticsListener
import androidx.media3.exoplayer.source.BasicMediaSource
import androidx.media3.exoplayer.source.MediaSource
import androidx.media3.exoplayer.trackselection.DefaultTrackSelector
import org.jetbrains.skia.Bitmap
import org.jetbrains.skia.ColorAlphaType
import org.jetbrains.skia.ColorType
import org.jetbrains.skia.ImageInfo
import uk.co.caprica.vlcj.media.TrackType
import uk.co.caprica.vlcj.player.base.MediaPlayer
import uk.co.caprica.vlcj.player.base.MediaPlayerEventAdapter
import uk.co.caprica.vlcj.player.embedded.EmbeddedMediaPlayer
import uk.co.caprica.vlcj.player.embedded.videosurface.callback.BufferFormat
import uk.co.caprica.vlcj.player.embedded.videosurface.callback.BufferFormatCallback
import uk.co.caprica.vlcj.player.embedded.videosurface.callback.RenderCallback
import uk.co.caprica.vlcj.player.embedded.videosurface.callback.format.RV32BufferFormat
import java.io.File
import java.io.IOException
import java.nio.ByteBuffer
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.atomic.AtomicInteger
import javax.swing.SwingUtilities

/**
 * Media3 [ExoPlayer] implemented on libVLC. Media is fed through [LoopbackMediaProxy] so the
 * app's DataSource stack still decides headers, retries and stream repair; decoding, adaptive
 * streaming and audio output are done by libVLC. Frames are rendered off-screen and published
 * to Compose through [frame].
 */
class VlcExoPlayer(private val builder: ExoPlayer.Builder) : ExoPlayer {
    companion object {
        private const val TAG = "VlcExoPlayer"
        private val sessionIds = AtomicInteger(1000)
        // Cap vmem RV32 software conversion to 1080p so 4K streams play smoothly without choking CPU/VRAM.
        private const val MAX_FRAME_WIDTH = 1920
        private const val MAX_FRAME_HEIGHT = 1080
    }

    // ---- rendering -------------------------------------------------------------------------
    /** Latest decoded frame; drawn by the AndroidView interop for PlayerView/TextureView. */
    val frame: MutableState<ImageBitmap?> = mutableStateOf(null)

    private val listeners = CopyOnWriteArrayList<Player.Listener>()
    private val analyticsListeners = CopyOnWriteArrayList<AnalyticsListener>()

    private val audioSessionIdValue = sessionIds.incrementAndGet()
    private val trackSelector = builder.trackSelector ?: DefaultTrackSelector(builder.context)
    private val loadControl = builder.loadControl as? DefaultLoadControl

    @Volatile private var mp: EmbeddedMediaPlayer? = null
    @Volatile private var released = false

    // ---- source/state ----------------------------------------------------------------------
    private var mediaSource: MediaSource? = null
    private var registration: LoopbackMediaProxy.Registration? = null
    @Volatile private var mediaItem: MediaItem? = null
    @Volatile private var startPositionMs: Long = 0
    @Volatile private var playWhenReadyValue = false
    @Volatile private var state = Player.STATE_IDLE
    @Volatile private var vlcPlaying = false
    @Volatile private var buffering = false
    @Volatile private var bufferingPercent = 0f
    @Volatile private var durationMsValue = C.TIME_UNSET
    @Volatile private var seekable = false
    @Volatile private var lastTimeMs = 0L
    @Volatile private var lastTimeAt = 0L
    @Volatile private var pendingSeekTargetMs = C.TIME_UNSET
    @Volatile private var pendingSeekIssuedAtMs = 0L
    @Volatile private var deferredSeekWhenReadyMs = C.TIME_UNSET
    @Volatile private var volumeValue = 1f
    @Volatile private var params = PlaybackParameters.DEFAULT
    @Volatile private var repeat = Player.REPEAT_MODE_OFF
    @Volatile private var error: PlaybackException? = null
    @Volatile private var tracks = Tracks.EMPTY
    @Volatile private var videoSizeValue = VideoSize.UNKNOWN
    @Volatile private var firstFrameRendered = false
    @Volatile private var seekParams = SeekParameters.DEFAULT
    @Volatile private var trackParams: TrackSelectionParameters = trackSelector.parameters
    @Volatile private var awaitingInitialTrackApply = false
    private var textureView: TextureView? = null
    private var surfaceView: SurfaceView? = null

    private val vlcExecutor = java.util.concurrent.Executors.newSingleThreadExecutor { r ->
        Thread(r, "vlc-cmd-$audioSessionIdValue").apply { isDaemon = true }
    }
    private val playGeneration = AtomicInteger(0)

    private fun main(block: () -> Unit) {
        if (SwingUtilities.isEventDispatchThread()) block() else SwingUtilities.invokeLater { if (!released) block() }
    }

    /** Serializes all native libVLC JNI calls off the Swing EDT so playback/stop/seek never freeze the UI. */
    private fun onVlc(block: () -> Unit) {
        if (released) return
        runCatching {
            vlcExecutor.execute {
                if (!released) runCatching { block() }.onFailure { Log.w(TAG, "vlc command error: ${it.message}") }
            }
        }
    }

    private fun eventTime() = AnalyticsListener.EventTime(System.currentTimeMillis(), currentTimeline, currentPosition)

    // ---- libVLC wiring (always called on vlcExecutor) --------------------------------------
    private fun player(): EmbeddedMediaPlayer? {
        mp?.let { return it }
        val factory = VlcRuntime.factory ?: return null
        val p = factory.mediaPlayers().newEmbeddedMediaPlayer()
        p.videoSurface().set(factory.videoSurfaces().newVideoSurface(formatCallback, renderCallback, true))
        p.events().addMediaPlayerEventListener(events)
        mp = p
        return p
    }

    private var frameInfo: ImageInfo? = null
    private var frameBytes: ByteArray = ByteArray(0)
    private var sourceWidth = 0
    private var sourceHeight = 0
    @Volatile private var lastRenderCopyNs = 0L
    private val pendingBitmap = java.util.concurrent.atomic.AtomicReference<Bitmap?>(null)
    private val pendingAmbientColors = java.util.concurrent.atomic.AtomicReference<com.euthopiar.ui.player.AmbientGlowColors?>(null)
    private val ambientSampler = AmbientEdgeSampler()
    private val framePublishScheduled = java.util.concurrent.atomic.AtomicBoolean(false)
    // Accessed only on Swing EDT: keeps 3 recent frames alive so Skiko Direct3D never reads a
    // closed bitmap mid-frame, while bounding native video RAM to ~24 MB at 1080p.
    private val liveBitmaps = ArrayDeque<Bitmap>(5)

    private fun closeQuietly(bmp: Bitmap?) {
        if (bmp != null && !bmp.isClosed) runCatching { bmp.close() }
    }

    private fun drainLiveBitmapsLater() {
        ambientSampler.reset()
        pendingAmbientColors.set(null)
        val scheduleDrain = {
            frame.value = null
            com.euthopiar.ui.player.VideoPictureBridge.resetAmbient()
            if (liveBitmaps.isNotEmpty()) {
                val toClose = liveBitmaps.toList()
                liveBitmaps.clear()
                javax.swing.Timer(200) { toClose.forEach(::closeQuietly) }.apply {
                    isRepeats = false
                    start()
                }
            }
        }
        if (SwingUtilities.isEventDispatchThread()) scheduleDrain() else SwingUtilities.invokeLater(scheduleDrain)
    }

    private fun publishPendingFrame() {
        framePublishScheduled.set(false)
        val next = pendingBitmap.getAndSet(null) ?: return
        if (released) {
            closeQuietly(next)
            return
        }
        frame.value = next.asComposeImageBitmap()
        pendingAmbientColors.getAndSet(null)?.let { colors ->
            if (com.euthopiar.ui.player.VideoPictureBridge.ambientEnabled.value) {
                com.euthopiar.ui.player.VideoPictureBridge.updateAmbientColors(colors)
            }
        }
        liveBitmaps.addLast(next)
        while (liveBitmaps.size > 3) {
            closeQuietly(liveBitmaps.removeFirst())
        }
    }

    private val formatCallback = object : BufferFormatCallback {
        override fun getBufferFormat(w: Int, h: Int): BufferFormat {
            sourceWidth = w; sourceHeight = h
            var bw = w; var bh = h
            if (bw > MAX_FRAME_WIDTH || bh > MAX_FRAME_HEIGHT) {
                val s = minOf(MAX_FRAME_WIDTH.toFloat() / bw, MAX_FRAME_HEIGHT.toFloat() / bh)
                bw = (bw * s).toInt() and 0x7FFFFFFE; bh = (bh * s).toInt() and 0x7FFFFFFE
            }
            // libVLC reports the decoder-aligned size (e.g. 1088 rows for 1080p); the extra rows
            // at the bottom/right are padding. Draw only the visible picture.
            val (visW, visH) = visibleSize(w, h)
            val cropW = (visW.toLong() * bw / w).toInt().coerceIn(1, bw)
            val cropH = (visH.toLong() * bh / h).toInt().coerceIn(1, bh)
            frameInfo = ImageInfo(cropW, cropH, ColorType.BGRA_8888, ColorAlphaType.OPAQUE)
            frameBytes = ByteArray(cropH * bw * 4)
            val size = VideoSize(visW, visH, sampleAspect())
            if (size != videoSizeValue) {
                videoSizeValue = size
                main { listeners.forEach { it.onVideoSizeChanged(size) } }
            }
            return RV32BufferFormat(bw, bh)
        }

        override fun allocatedBuffers(buffers: Array<out ByteBuffer>) {}
    }

    private val renderCallback = RenderCallback { _, nativeBuffers, bufferFormat ->
        if (released) return@RenderCallback
        val info = frameInfo ?: return@RenderCallback
        // Backpressure: if the EDT has not yet consumed a freshly copied frame (<14ms old),
        // skip this redundant burst frame before paying for an 8MB native-to-JVM copy.
        val nowNs = System.nanoTime()
        if (pendingBitmap.get() != null && (nowNs - lastRenderCopyNs) < 14_000_000L) {
            return@RenderCallback
        }
        val pitch = bufferFormat.pitches[0]
        val needed = info.height * pitch
        if (needed <= 0) return@RenderCallback
        if (frameBytes.size < needed) frameBytes = ByteArray(needed)
        val buf = nativeBuffers[0]
        if (buf.capacity() < needed) return@RenderCallback
        buf.rewind()
        buf.get(frameBytes, 0, needed)
        lastRenderCopyNs = nowNs

        if (com.euthopiar.ui.player.VideoPictureBridge.ambientEnabled.value) {
            ambientSampler.sampleIfDue(frameBytes, info.width, info.height, pitch, nowNs)?.let { colors ->
                pendingAmbientColors.set(colors)
            }
        }

        val bmp = Bitmap()
        if (!bmp.installPixels(info, frameBytes, pitch)) {
            bmp.allocPixels(info)
            bmp.installPixels(info, frameBytes, pitch)
        }
        bmp.setImmutable()
        val dropped = pendingBitmap.getAndSet(bmp)
        closeQuietly(dropped)
        if (framePublishScheduled.compareAndSet(false, true)) {
            SwingUtilities.invokeLater { publishPendingFrame() }
        }
        if (!firstFrameRendered) {
            firstFrameRendered = true
            main { listeners.forEach { it.onRenderedFirstFrame() } }
        }
    }

    private fun visibleSize(w: Int, h: Int): Pair<Int, Int> = runCatching {
        val v = mp?.media()?.info()?.videoTracks()?.firstOrNull()
        val tw = v?.width() ?: 0
        val th = v?.height() ?: 0
        // Only trust the track size when it is the same picture minus alignment padding.
        if (tw in (w - 64)..w && th in (h - 64)..h && tw > 0 && th > 0) tw to th else w to h
    }.getOrDefault(w to h)

    private fun sampleAspect(): Float = runCatching {
        val v = mp?.media()?.info()?.videoTracks()?.firstOrNull()
        if (v != null && v.sampleAspectRatio() > 0 && v.sampleAspectRatioBase() > 0) v.sampleAspectRatio().toFloat() / v.sampleAspectRatioBase() else 1f
    }.getOrDefault(1f)

    private val events = object : MediaPlayerEventAdapter() {
        override fun opening(mediaPlayer: MediaPlayer) {
            bufferingPercent = 0f
            setState(Player.STATE_BUFFERING)
        }

        override fun buffering(mediaPlayer: MediaPlayer, newCache: Float) {
            bufferingPercent = newCache.coerceIn(0f, 100f)
            val wasBuffering = buffering
            buffering = newCache < 100f
            if (buffering != wasBuffering && state != Player.STATE_IDLE && state != Player.STATE_ENDED) {
                setState(if (buffering) Player.STATE_BUFFERING else Player.STATE_READY)
                notifyIsPlaying()
            }
        }

        override fun playing(mediaPlayer: MediaPlayer) {
            val shouldPlay = playWhenReadyValue
            vlcPlaying = shouldPlay
            buffering = false
            bufferingPercent = 100f
            onVlc {
                val p = mp ?: return@onVlc
                if (!playWhenReadyValue) {
                    runCatching { p.controls().setPause(true) }
                }
                val pct = (volumeValue * 100 * DesktopAudioDsp.gainFor(audioSessionIdValue)).toInt().coerceIn(0, 200)
                runCatching { p.audio().setVolume(pct) }
                if (params.speed != 1f) runCatching { p.controls().setRate(params.speed) }
                val deferred = deferredSeekWhenReadyMs
                if (deferred != C.TIME_UNSET && deferred > 0L) {
                    deferredSeekWhenReadyMs = C.TIME_UNSET
                    applyVlcSeek(p, deferred)
                }
            }
            setState(Player.STATE_READY)
            notifyIsPlaying()
        }

        override fun paused(mediaPlayer: MediaPlayer) {
            vlcPlaying = false
            if (state == Player.STATE_BUFFERING && !buffering) setState(Player.STATE_READY)
            notifyIsPlaying()
        }

        override fun stopped(mediaPlayer: MediaPlayer) {
            vlcPlaying = false
            notifyIsPlaying()
        }

        override fun finished(mediaPlayer: MediaPlayer) {
            vlcPlaying = false
            pendingSeekTargetMs = C.TIME_UNSET
            if (repeat != Player.REPEAT_MODE_OFF) {
                main { startMedia(0L) }
                return
            }
            lastTimeMs = durationMsValue.takeIf { it > 0 } ?: lastTimeMs
            setState(Player.STATE_ENDED)
            notifyIsPlaying()
        }

        override fun timeChanged(mediaPlayer: MediaPlayer, newTime: Long) {
            val pending = pendingSeekTargetMs
            if (pending != C.TIME_UNSET) {
                val elapsed = System.currentTimeMillis() - pendingSeekIssuedAtMs
                // Ignore stale pre-seek frames still draining from libVLC's pipeline until seek lands.
                if (kotlin.math.abs(newTime - pending) > 4_000L && elapsed < 3_500L) {
                    return
                }
                pendingSeekTargetMs = C.TIME_UNSET
            }
            lastTimeMs = newTime
            lastTimeAt = System.nanoTime()
        }

        override fun lengthChanged(mediaPlayer: MediaPlayer, newLength: Long) {
            val d = if (newLength > 0) newLength else C.TIME_UNSET
            if (d != durationMsValue) {
                durationMsValue = d
                notifyTimeline()
            }
        }

        override fun seekableChanged(mediaPlayer: MediaPlayer, newSeekable: Int) {
            val s = newSeekable != 0
            if (s != seekable) {
                seekable = s
                if (s) {
                    val deferred = deferredSeekWhenReadyMs
                    if (deferred != C.TIME_UNSET && deferred > 0L) {
                        deferredSeekWhenReadyMs = C.TIME_UNSET
                        onVlc { mp?.let { applyVlcSeek(it, deferred) } }
                    }
                }
                notifyTimeline()
            }
        }

        override fun elementaryStreamAdded(mediaPlayer: MediaPlayer, type: TrackType, id: Int) = scheduleTrackRefresh()
        override fun elementaryStreamDeleted(mediaPlayer: MediaPlayer, type: TrackType, id: Int) = scheduleTrackRefresh()
        override fun elementaryStreamSelected(mediaPlayer: MediaPlayer, type: TrackType, id: Int) = scheduleTrackRefresh()

        override fun error(mediaPlayer: MediaPlayer) {
            vlcPlaying = false
            val reg = registration
            val cause = reg?.lastError
            val e = when (cause) {
                is HttpDataSource.InvalidResponseCodeException -> PlaybackException("HTTP ${cause.responseCode}", cause, PlaybackException.ERROR_CODE_IO_BAD_HTTP_STATUS)
                is IOException -> PlaybackException(cause.message ?: "Source error", cause, PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_FAILED)
                else -> if ((reg?.bytesServed ?: 1L) == 0L) {
                    PlaybackException("Source unreachable", null, PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_FAILED)
                } else {
                    PlaybackException("libVLC could not play this stream", null, PlaybackException.ERROR_CODE_DECODING_FAILED)
                }
            }
            main {
                error = e
                listeners.forEach { it.onPlayerErrorChanged(e); it.onPlayerError(e) }
                analyticsListeners.forEach { it.onPlayerError(eventTime(), e) }
            }
            setState(Player.STATE_IDLE)
            notifyIsPlaying()
        }
    }

    private fun setState(s: Int) {
        if (state == s) return
        state = s
        main {
            listeners.forEach { it.onPlaybackStateChanged(s) }
            val et = eventTime()
            analyticsListeners.forEach { it.onPlaybackStateChanged(et, s) }
            listeners.forEach { it.onIsLoadingChanged(isLoading) }
        }
    }

    private var lastNotifiedPlaying = false
    private fun notifyIsPlaying() {
        main {
            val p = isPlaying
            if (p != lastNotifiedPlaying) {
                lastNotifiedPlaying = p
                listeners.forEach { it.onIsPlayingChanged(p) }
            }
        }
    }

    private fun notifyTimeline() {
        main {
            val tl = currentTimeline
            listeners.forEach { it.onTimelineChanged(tl, Player.TIMELINE_CHANGE_REASON_SOURCE_UPDATE) }
        }
    }

    // ---- tracks ----------------------------------------------------------------------------
    @Volatile private var trackRefreshPending = false
    private fun scheduleTrackRefresh() {
        if (trackRefreshPending) return
        trackRefreshPending = true
        onVlc {
            trackRefreshPending = false
            refreshTracks()
        }
    }

    private fun mimeFor(type: Int, codec: String?): String {
        val c = codec.orEmpty().trim().lowercase()
        return when (type) {
            C.TRACK_TYPE_VIDEO -> when {
                c.startsWith("h264") || c.startsWith("avc") -> "video/avc"
                c.startsWith("hevc") || c.startsWith("h265") || c.startsWith("hvc") -> "video/hevc"
                c.startsWith("av01") || c == "av1" -> "video/av01"
                c.startsWith("vp09") || c == "vp9" -> "video/x-vnd.on2.vp9"
                c.startsWith("vp08") || c == "vp8" -> "video/x-vnd.on2.vp8"
                c.startsWith("mp4v") -> "video/mp4v-es"
                c.startsWith("mpgv") -> "video/mpeg2"
                else -> "video/x-vlc-$c"
            }
            C.TRACK_TYPE_AUDIO -> when {
                c.startsWith("mp4a") -> "audio/mp4a-latm"
                c.startsWith("a52") || c.startsWith("ac-3") || c.startsWith("ac3") -> "audio/ac3"
                c.startsWith("eac3") || c.startsWith("ec-3") -> "audio/eac3"
                c.startsWith("dts") -> "audio/vnd.dts"
                c.startsWith("mlp") || c.startsWith("trhd") -> "audio/true-hd"
                c.startsWith("opus") -> "audio/opus"
                c.startsWith("vorb") -> "audio/vorbis"
                c.startsWith("flac") -> "audio/flac"
                c.startsWith("mpga") || c.startsWith("mp3") -> "audio/mpeg"
                else -> "audio/x-vlc-$c"
            }
            else -> when {
                c.startsWith("subt") || c.startsWith("srt") -> "application/x-subrip"
                c.startsWith("ssa") || c.startsWith("ass") -> "text/x-ssa"
                c.startsWith("wvtt") || c.startsWith("webvtt") -> "text/vtt"
                c.startsWith("tx3g") -> "application/x-quicktime-tx3g"
                c.startsWith("pgs") || c.startsWith("pgss") -> "application/pgs"
                c.startsWith("spu") || c.startsWith("dvds") -> "application/vobsub"
                c.startsWith("dvbs") -> "application/dvbsubs"
                c.startsWith("ttml") -> "application/ttml+xml"
                else -> "text/x-vlc-$c"
            }
        }
    }

    private fun refreshTracks() {
        val p = mp ?: return
        val info = runCatching { p.media().info() }.getOrNull() ?: return
        val selAudio = runCatching { p.audio().track() }.getOrDefault(-1)
        val selText = runCatching { p.subpictures().track() }.getOrDefault(-1)
        val selVideo = runCatching { p.video().track() }.getOrDefault(-1)
        val descriptions = buildMap {
            runCatching { p.audio().trackDescriptions() }.getOrNull()?.forEach { put("a${it.id()}", it.description()) }
            runCatching { p.subpictures().trackDescriptions() }.getOrNull()?.forEach { put("t${it.id()}", it.description()) }
        }
        val groups = mutableListOf<Tracks.Group>()

        val video = runCatching { info.videoTracks() }.getOrDefault(emptyList())
        val audio = runCatching { info.audioTracks() }.getOrDefault(emptyList())
        if (video.isNotEmpty()) {
            val formats = video.map { v ->
                Format.Builder().setId("vlc:${v.id()}")
                    .setSampleMimeType(mimeFor(C.TRACK_TYPE_VIDEO, v.codecName()))
                    .setCodecs(v.codecName()?.trim())
                    .setWidth(v.width()).setHeight(v.height())
                    .setAverageBitrate(v.bitRate().takeIf { it > 0 } ?: Format.NO_VALUE)
                    .setFrameRate(if (v.frameRateBase() > 0) v.frameRate().toFloat() / v.frameRateBase() else Format.NO_VALUE.toFloat())
                    .setLanguage(v.language())
                    .setLabel(v.description())
                    .build()
            }
            val group = TrackGroup("vlc-video", *formats.toTypedArray())
            groups += Tracks.Group(group, false, IntArray(formats.size) { C.FORMAT_HANDLED },
                BooleanArray(formats.size) { video[it].id() == selVideo || (selVideo < 0 && formats.size == 1) })
        }
        audio.forEach { a ->
            val f = Format.Builder().setId("vlc:${a.id()}")
                .setSampleMimeType(mimeFor(C.TRACK_TYPE_AUDIO, a.codecName()))
                .setCodecs(a.codecName()?.trim())
                .setChannelCount(a.channels()).setSampleRate(a.rate())
                .setAverageBitrate(a.bitRate().takeIf { it > 0 } ?: Format.NO_VALUE)
                .setLanguage(a.language())
                .setLabel(a.description() ?: descriptions["a${a.id()}"])
                .build()
            groups += Tracks.Group(TrackGroup("vlc-audio-${a.id()}", f), false, intArrayOf(C.FORMAT_HANDLED), booleanArrayOf(a.id() == selAudio))
        }
        runCatching { info.textTracks() }.getOrDefault(emptyList()).forEach { t ->
            val f = Format.Builder().setId("vlc:${t.id()}")
                .setSampleMimeType(mimeFor(C.TRACK_TYPE_TEXT, t.codecName()))
                .setCodecs(t.codecName()?.trim())
                .setLanguage(t.language())
                .setLabel(t.description() ?: descriptions["t${t.id()}"])
                .build()
            groups += Tracks.Group(TrackGroup("vlc-text-${t.id()}", f), false, intArrayOf(C.FORMAT_HANDLED), booleanArrayOf(t.id() == selText))
        }
        val newTracks = Tracks(groups)
        val notifyDecoders = awaitingInitialTrackApply && groups.isNotEmpty()
        if (notifyDecoders) {
            awaitingInitialTrackApply = false
            tracks = newTracks
            applyTrackParams(trackParams, initial = true)
        }
        val videoCodec = video.firstOrNull()?.codecName()?.trim()
        val audioCodec = audio.firstOrNull()?.codecName()?.trim()
        val tracksChanged = newTracks != tracks || notifyDecoders
        tracks = newTracks
        main {
            if (notifyDecoders) {
                analyticsListeners.forEach {
                    val et = eventTime()
                    if (videoCodec != null) it.onVideoDecoderInitialized(et, "libvlc.$videoCodec", System.currentTimeMillis(), 0)
                    if (audioCodec != null) it.onAudioDecoderInitialized(et, "libvlc.$audioCodec", System.currentTimeMillis(), 0)
                }
            }
            if (tracksChanged) {
                listeners.forEach { it.onTracksChanged(newTracks) }
            }
        }
    }

    private fun esId(format: Format): Int? = format.id?.removePrefix("vlc:")?.toIntOrNull()

    private fun applyTrackParams(p: TrackSelectionParameters, initial: Boolean = false) {
        val player = mp ?: return
        val current = tracks
        fun overrideFor(type: Int) = p.overrides.values.firstOrNull { it.type == type }
        // Audio
        if (C.TRACK_TYPE_AUDIO in p.disabledTrackTypes) {
            player.audio().setTrack(-1)
        } else {
            val o = overrideFor(C.TRACK_TYPE_AUDIO)
            val id = o?.trackIndices?.firstOrNull()?.let { esId(o.mediaTrackGroup.getFormat(it)) }
                ?: if (initial || o == null) pickByLanguage(current, C.TRACK_TYPE_AUDIO, p.preferredAudioLanguages) else null
            if (id != null && (o != null || initial)) player.audio().setTrack(id)
        }
        // Text (rendered by libVLC into the frame when an embedded track is chosen)
        if (C.TRACK_TYPE_TEXT in p.disabledTrackTypes) {
            player.subpictures().setTrack(-1)
        } else {
            val o = overrideFor(C.TRACK_TYPE_TEXT)
            val id = o?.trackIndices?.firstOrNull()?.let { esId(o.mediaTrackGroup.getFormat(it)) }
                ?: pickByLanguage(current, C.TRACK_TYPE_TEXT, p.preferredTextLanguages)
            if (id != null) player.subpictures().setTrack(id) else if (initial) player.subpictures().setTrack(-1)
        }
        // Video
        if (C.TRACK_TYPE_VIDEO in p.disabledTrackTypes) {
            player.video().setTrack(-1)
        } else {
            val o = overrideFor(C.TRACK_TYPE_VIDEO)
            o?.trackIndices?.firstOrNull()?.let { esId(o.mediaTrackGroup.getFormat(it)) }?.let { player.video().setTrack(it) }
        }
    }

    private fun pickByLanguage(t: Tracks, type: Int, langs: List<String>): Int? {
        if (langs.isEmpty()) return null
        for (lang in langs) {
            val l = lang.lowercase().take(2)
            for (g in t.groups) {
                if (g.type != type) continue
                val f = g.getTrackFormat(0)
                val fl = f.language?.lowercase().orEmpty()
                if (fl.startsWith(l) || f.label?.lowercase()?.contains(lang.lowercase()) == true) return esId(f)
            }
        }
        return null
    }

    // ---- media loading ---------------------------------------------------------------------
    private fun isLoopbackHost(host: String?) = host == "127.0.0.1" || host == "localhost" || host == "::1" || host == "[::1]"

    private fun mrlFor(item: MediaItem, source: MediaSource?): String {
        val uri = item.localConfiguration?.uri ?: return ""
        val s = uri.toString()
        val scheme = uri.scheme?.lowercase()
        return when {
            scheme == null || scheme == "file" || scheme.length == 1 -> {
                val path = if (scheme == "file") uri.path ?: s.removePrefix("file://") else s
                File(path).absolutePath
            }
            (scheme == "http" || scheme == "https") && !isLoopbackHost(uri.host) -> {
                val reg = registration ?: LoopbackMediaProxy.register(
                    source?.dataSourceFactory ?: androidx.media3.datasource.DefaultDataSource.Factory(builder.context)
                ).also { registration = it }
                LoopbackMediaProxy.proxiedUrl(reg, s)
            }
            else -> s
        }
    }

    private fun applyVlcSeek(p: EmbeddedMediaPlayer, targetMs: Long) {
        val d = durationMsValue
        val clamped = if (d > 0L) targetMs.coerceIn(0L, (d - 250L).coerceAtLeast(0L)) else targetMs.coerceAtLeast(0L)
        runCatching { p.controls().setTime(clamped) }
        // Some HLS/MKV streams respond better to normalized position seek if time wasn't indexed yet.
        if (d > 0L && !seekable) {
            val frac = (clamped.toDouble() / d.toDouble()).toFloat().coerceIn(0f, 0.999f)
            runCatching { p.controls().setPosition(frac) }
        }
    }

    private fun startMedia(positionMs: Long) {
        val item = mediaItem ?: return
        val source = mediaSource
        val tp = trackParams
        val gen = playGeneration.incrementAndGet()

        firstFrameRendered = false
        awaitingInitialTrackApply = true
        lastTimeMs = positionMs
        lastTimeAt = System.nanoTime()
        pendingSeekTargetMs = if (positionMs > 0L) positionMs else C.TIME_UNSET
        pendingSeekIssuedAtMs = if (positionMs > 0L) System.currentTimeMillis() else 0L
        deferredSeekWhenReadyMs = C.TIME_UNSET
        bufferingPercent = 0f
        durationMsValue = C.TIME_UNSET
        seekable = false
        error = null
        tracks = Tracks.EMPTY
        drainLiveBitmapsLater()
        setState(Player.STATE_BUFFERING)

        onVlc {
            if (released || playGeneration.get() != gen) return@onVlc
            val p = player()
            if (p == null) {
                val e = PlaybackException("Video engine (libVLC) not found. Reinstall Lumi or install VLC 3.", null, PlaybackException.ERROR_CODE_DECODING_FAILED)
                main {
                    error = e
                    listeners.forEach { it.onPlayerErrorChanged(e); it.onPlayerError(e) }
                }
                setState(Player.STATE_IDLE)
                return@onVlc
            }
            LoopbackMediaProxy.unregister(registration)
            registration = null
            val mrl = mrlFor(item, source)
            val opts = mutableListOf<String>()
            // 2000ms caching gives snappy startup & seek recovery without stalling broadband streams.
            val caching = (loadControl?.bufferForPlaybackMs ?: 2000).coerceIn(1500, 3000)
            opts += ":network-caching=$caching"
            opts += ":file-caching=600"
            opts += ":live-caching=$caching"
            if (positionMs > 0) opts += ":start-time=${positionMs / 1000.0}"
            when (source?.kind) {
                MediaSource.KIND_HLS, MediaSource.KIND_DASH -> opts += ":demux=adaptive,any"
            }
            if (tp.maxVideoHeight in 1 until Int.MAX_VALUE) opts += ":adaptive-maxheight=${tp.maxVideoHeight}"
            if (tp.maxVideoWidth in 1 until Int.MAX_VALUE) opts += ":adaptive-maxwidth=${tp.maxVideoWidth}"
            if (tp.forceHighestSupportedBitrate) opts += ":adaptive-logic=highest"
            source?.mergedSources?.drop(1)?.forEach { extra ->
                val extraItem = extra.mediaItem
                val extraMrl = if (extra.dataSourceFactory != null && extraItem.localConfiguration?.uri?.scheme?.startsWith("http") == true) {
                    val reg = registration ?: LoopbackMediaProxy.register(extra.dataSourceFactory).also { registration = it }
                    LoopbackMediaProxy.proxiedUrl(reg, extraItem.localConfiguration!!.uri.toString())
                } else mrlFor(extraItem, extra)
                opts += ":input-slave=$extraMrl"
            }
            if (released || playGeneration.get() != gen) return@onVlc
            Log.d(TAG, "play $mrl ${opts.joinToString(" ")}")
            val started = p.media().play(mrl, *opts.toTypedArray())
            if (!started) events.error(p)
        }
    }

    // ---- ExoPlayer API ---------------------------------------------------------------------
    override fun setMediaSource(mediaSource: MediaSource) = setMediaSource(mediaSource, true)
    override fun setMediaSource(mediaSource: MediaSource, resetPosition: Boolean) {
        this.mediaSource = mediaSource
        this.mediaItem = mediaSource.mediaItem
        if (resetPosition) startPositionMs = 0
        notifyItem()
    }
    override fun setMediaSource(mediaSource: MediaSource, startPositionMs: Long) {
        this.mediaSource = mediaSource
        this.mediaItem = mediaSource.mediaItem
        this.startPositionMs = startPositionMs.coerceAtLeast(0)
        notifyItem()
    }

    private fun notifyItem() {
        val item = mediaItem
        main { listeners.forEach { it.onMediaItemTransition(item, Player.MEDIA_ITEM_TRANSITION_REASON_PLAYLIST_CHANGED) } }
    }

    override fun setMediaItem(item: MediaItem) = setMediaItem(item, true)
    override fun setMediaItem(item: MediaItem, startPositionMs: Long) {
        val f = builder.mediaSourceFactory
        setMediaSource(f?.createMediaSource(item) ?: BasicMediaSource(item, null, MediaSource.KIND_AUTO), startPositionMs)
    }
    override fun setMediaItem(item: MediaItem, resetPosition: Boolean) {
        val f = builder.mediaSourceFactory
        setMediaSource(f?.createMediaSource(item) ?: BasicMediaSource(item, null, MediaSource.KIND_AUTO), resetPosition)
    }

    override fun prepare() {
        if (released || mediaItem == null) return
        startMedia(startPositionMs)
    }

    override fun play() { playWhenReady = true }
    override fun pause() { playWhenReady = false }

    override fun getPlayWhenReady(): Boolean = playWhenReadyValue
    override fun setPlayWhenReady(playWhenReady: Boolean) {
        if (playWhenReadyValue == playWhenReady) return
        playWhenReadyValue = playWhenReady
        if (state == Player.STATE_ENDED && playWhenReady) {
            startMedia(0)
        } else if (state != Player.STATE_IDLE) {
            vlcPlaying = playWhenReady
            onVlc { mp?.controls()?.setPause(!playWhenReady) }
        }
        listeners.forEach { it.onPlayWhenReadyChanged(playWhenReady, Player.PLAY_WHEN_READY_CHANGE_REASON_USER_REQUEST) }
        notifyIsPlaying()
    }

    override fun stop() {
        playGeneration.incrementAndGet()
        vlcPlaying = false
        pendingSeekTargetMs = C.TIME_UNSET
        deferredSeekWhenReadyMs = C.TIME_UNSET
        setState(Player.STATE_IDLE)
        notifyIsPlaying()
        onVlc { mp?.controls()?.stop() }
    }

    override fun release() {
        if (released) return
        released = true
        playGeneration.incrementAndGet()
        pendingSeekTargetMs = C.TIME_UNSET
        deferredSeekWhenReadyMs = C.TIME_UNSET
        val p = mp
        mp = null
        LoopbackMediaProxy.unregister(registration)
        registration = null
        textureView?.setAttachedPlayer(null)
        surfaceView?.setAttachedPlayer(null)
        listeners.clear()
        analyticsListeners.clear()
        closeQuietly(pendingBitmap.getAndSet(null))
        drainLiveBitmapsLater()
        // Release libVLC off the Swing EDT and shut down the command executor cleanly.
        runCatching {
            vlcExecutor.execute {
                val target = p ?: mp
                mp = null
                if (target != null) {
                    runCatching { target.controls().stop() }
                    runCatching { target.release() }
                }
            }
            vlcExecutor.shutdown()
        }
    }

    override fun clearMediaItems() {
        stop()
        mediaSource = null
        mediaItem = null
        LoopbackMediaProxy.unregister(registration)
        registration = null
        drainLiveBitmapsLater()
    }

    override fun seekTo(positionMs: Long) {
        val old = Player.PositionInfo(currentPosition)
        val d = durationMsValue
        val target = if (d > 0L) positionMs.coerceIn(0L, d) else positionMs.coerceAtLeast(0L)
        pendingSeekTargetMs = target
        pendingSeekIssuedAtMs = System.currentTimeMillis()
        lastTimeMs = target
        lastTimeAt = System.nanoTime()
        if (state == Player.STATE_IDLE) {
            startPositionMs = target
        } else if (state == Player.STATE_ENDED) {
            startMedia(target)
        } else if (!firstFrameRendered && !seekable && d <= 0L) {
            deferredSeekWhenReadyMs = target
            onVlc { mp?.let { applyVlcSeek(it, target) } }
        } else {
            deferredSeekWhenReadyMs = C.TIME_UNSET
            onVlc { mp?.let { applyVlcSeek(it, target) } }
        }
        val new = Player.PositionInfo(target)
        listeners.forEach { it.onPositionDiscontinuity(old, new, Player.DISCONTINUITY_REASON_SEEK) }
    }
    override fun seekTo(mediaItemIndex: Int, positionMs: Long) = seekTo(positionMs)
    override fun seekToDefaultPosition() = seekTo(0)
    override fun seekBack() = seekTo((currentPosition - builder.seekBackMs).coerceAtLeast(0))
    override fun seekForward() = seekTo(currentPosition + builder.seekForwardMs)

    override fun isPlaying(): Boolean = playWhenReadyValue && state == Player.STATE_READY && vlcPlaying
    override fun isLoading(): Boolean = state == Player.STATE_BUFFERING
    override fun getPlaybackState(): Int = state

    override fun getCurrentPosition(): Long {
        val pending = pendingSeekTargetMs
        if (pending != C.TIME_UNSET) {
            if (System.currentTimeMillis() - pendingSeekIssuedAtMs < 3_500L) {
                return pending
            }
            pendingSeekTargetMs = C.TIME_UNSET
        }
        var pos = lastTimeMs
        if (vlcPlaying && state == Player.STATE_READY && lastTimeAt > 0) {
            pos += (((System.nanoTime() - lastTimeAt) / 1_000_000L) * params.speed).toLong().coerceIn(0, 1000)
        }
        val d = durationMsValue
        return if (d > 0) pos.coerceIn(0, d) else pos.coerceAtLeast(0)
    }
    override fun getContentPosition(): Long = currentPosition
    override fun getDuration(): Long = durationMsValue
    override fun getContentDuration(): Long = durationMsValue
    override fun getBufferedPosition(): Long {
        val pos = currentPosition
        val baseAhead = (loadControl?.bufferForPlaybackMs ?: 2000).toLong().coerceIn(1500L, 4000L)
        val ahead = when {
            state == Player.STATE_READY -> baseAhead * 2
            state == Player.STATE_BUFFERING && ((registration?.bytesServed ?: 0L) > 0L || bufferingPercent > 0f) ->
                ((baseAhead * bufferingPercent / 100f).toLong()).coerceAtLeast(500L)
            else -> 0L
        }
        val d = durationMsValue
        return if (d > 0) (pos + ahead).coerceAtMost(d) else pos + ahead
    }
    override fun getTotalBufferedDuration(): Long = bufferedPosition - currentPosition
    override fun getBufferedPercentage(): Int = if (durationMsValue > 0) ((bufferedPosition * 100) / durationMsValue).toInt() else 0

    private fun isLiveSource(): Boolean = (mediaSource?.kind == MediaSource.KIND_HLS || mediaSource?.kind == MediaSource.KIND_DASH) &&
        state != Player.STATE_IDLE && durationMsValue == C.TIME_UNSET && !seekable
    override fun isCurrentMediaItemLive(): Boolean = isLiveSource()
    override fun isCurrentMediaItemSeekable(): Boolean = seekable
    override fun isCurrentMediaItemDynamic(): Boolean = isLiveSource()
    override fun getCurrentLiveOffset(): Long = C.TIME_UNSET
    override fun getCurrentMediaItemIndex(): Int = 0
    override fun getMediaItemCount(): Int = if (mediaItem != null) 1 else 0
    override fun getCurrentMediaItem(): MediaItem? = mediaItem
    override fun getCurrentTimeline(): Timeline {
        if (mediaItem == null) return Timeline.EMPTY
        val live = isLiveSource()
        return Timeline.SingleWindow(if (durationMsValue > 0) durationMsValue * 1000 else C.TIME_UNSET, seekable, live, live).also {
            it.manifest = currentManifest
        }
    }
    override fun getCurrentManifest(): Any? = registration?.hlsManifest
    override fun getCurrentTracks(): Tracks = tracks

    override fun getTrackSelectionParameters(): TrackSelectionParameters = trackParams
    override fun setTrackSelectionParameters(parameters: TrackSelectionParameters) {
        trackParams = parameters
        trackSelector.setParameters(parameters)
        listeners.forEach { it.onTrackSelectionParametersChanged(parameters) }
        onVlc {
            runCatching { applyTrackParams(parameters) }.onFailure { Log.w(TAG, "track selection failed: ${it.message}") }
            refreshTracks()
        }
    }

    override fun getPlaybackParameters(): PlaybackParameters = params
    override fun setPlaybackParameters(parameters: PlaybackParameters) {
        params = parameters
        onVlc { mp?.controls()?.setRate(parameters.speed) }
        listeners.forEach { it.onPlaybackParametersChanged(parameters) }
    }
    override fun setPlaybackSpeed(speed: Float) = setPlaybackParameters(PlaybackParameters(speed))

    override fun getVolume(): Float = volumeValue
    override fun setVolume(volume: Float) {
        volumeValue = volume.coerceIn(0f, 2f)
        val pct = (volumeValue * 100 * DesktopAudioDsp.gainFor(audioSessionIdValue)).toInt().coerceIn(0, 200)
        onVlc { mp?.audio()?.setVolume(pct) }
        listeners.forEach { it.onVolumeChanged(volumeValue) }
    }

    /** Re-applies volume after DSP gain changes (dialogue boost / loudness). */
    internal fun reapplyVolume() {
        val pct = (volumeValue * 100 * DesktopAudioDsp.gainFor(audioSessionIdValue)).toInt().coerceIn(0, 200)
        onVlc { mp?.audio()?.setVolume(pct) }
    }
    internal fun applyEqualizer(eq: uk.co.caprica.vlcj.player.base.Equalizer?) { onVlc { mp?.audio()?.setEqualizer(eq) } }
    internal fun applyAudioDelayUs(us: Long) { onVlc { mp?.audio()?.setDelay(us) } }
    fun setSubtitleDelayMs(ms: Long) { onVlc { mp?.subpictures()?.setDelay(ms * 1000) } }

    override fun getVideoSize(): VideoSize = videoSizeValue
    override fun getPlayerError(): PlaybackException? = error
    override fun getCurrentCues(): CueGroup = CueGroup.EMPTY_TIME_ZERO
    override fun getRepeatMode(): Int = repeat
    override fun setRepeatMode(mode: Int) {
        repeat = mode
        listeners.forEach { it.onRepeatModeChanged(mode) }
    }
    override fun isCommandAvailable(command: Int): Boolean = true
    override fun hasNextMediaItem(): Boolean = false

    override fun clearVideoSurface() { textureView?.setAttachedPlayer(null); textureView = null; surfaceView?.setAttachedPlayer(null); surfaceView = null }
    override fun setVideoTextureView(view: TextureView?) {
        if (textureView !== view) textureView?.setAttachedPlayer(null)
        textureView = view
        view?.setAttachedPlayer(this)
    }
    override fun clearVideoTextureView(view: TextureView?) {
        if (view != null && view === textureView) { view.setAttachedPlayer(null); textureView = null }
    }
    override fun setVideoSurfaceView(view: SurfaceView?) {
        if (surfaceView !== view) surfaceView?.setAttachedPlayer(null)
        surfaceView = view
        view?.setAttachedPlayer(this)
    }
    override fun clearVideoSurfaceView(view: SurfaceView?) {
        if (view != null && view === surfaceView) { view.setAttachedPlayer(null); surfaceView = null }
    }
    override fun setVideoSurface(surface: android.view.Surface?) {}
    override fun getApplicationLooper(): Looper = Looper.getMainLooper()

    override fun addListener(listener: Player.Listener) { listeners.addIfAbsent(listener) }
    override fun removeListener(listener: Player.Listener) { listeners.remove(listener) }
    override fun addAnalyticsListener(listener: AnalyticsListener) { analyticsListeners.addIfAbsent(listener) }
    override fun removeAnalyticsListener(listener: AnalyticsListener) { analyticsListeners.remove(listener) }

    override fun setSeekParameters(seekParameters: SeekParameters?) { seekParams = seekParameters ?: SeekParameters.DEFAULT }
    override fun getSeekParameters(): SeekParameters = seekParams
    override fun getAudioSessionId(): Int = audioSessionIdValue.also { DesktopAudioDsp.register(it, this) }

    private fun selectedFormat(type: Int): Format? = tracks.groups.firstOrNull { it.type == type && it.isSelected }?.let { g ->
        (0 until g.length).firstOrNull { g.isTrackSelected(it) }?.let { g.getTrackFormat(it) }
    }
    override fun getVideoFormat(): Format? = selectedFormat(C.TRACK_TYPE_VIDEO)?.let { f ->
        if (f.width <= 0 && videoSizeValue.width > 0) f.buildUpon().setWidth(videoSizeValue.width).setHeight(videoSizeValue.height).build() else f
    }
    override fun getAudioFormat(): Format? = selectedFormat(C.TRACK_TYPE_AUDIO)
    override fun setVideoScalingMode(mode: Int) {}
    override fun setSkipSilenceEnabled(enabled: Boolean) {}
    override fun setWakeMode(mode: Int) {}
    override fun setHandleAudioBecomingNoisy(handle: Boolean) {}
    override fun setAudioAttributes(attributes: AudioAttributes, handleAudioFocus: Boolean) {}
    override fun getTrackSelector(): DefaultTrackSelector = trackSelector
}
