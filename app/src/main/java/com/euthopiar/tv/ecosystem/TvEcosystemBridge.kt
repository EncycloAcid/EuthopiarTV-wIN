package com.euthopiar.tv.ecosystem

import android.app.Activity
import android.content.Context
import android.media.AudioManager
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.view.KeyEvent
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import java.lang.ref.WeakReference
import java.util.UUID

data class TvHandoffEvent(
    val payload: TvHandoffPayload,
    val deviceName: String
)

enum class TvNavRemoteEvent {
    BACK,
    HOME
}

object TvEcosystemBridge {

    private data class PlaybackSnapshot(
        val isPlaying: Boolean = false,
        val mediaId: String? = null,
        val title: String? = null,
        val episodeTitle: String? = null,
        val seasonNumber: Int? = null,
        val episodeNumber: Int? = null,
        val positionMs: Long = 0L,
        val durationMs: Long = 0L,
        val posterUrl: String? = null
    )

    private data class InputTarget(
        val token: String,
        val hint: String,
        val onTextInput: (String) -> Unit
    )

    private val mainHandler = Handler(Looper.getMainLooper())
    private var activityRef: WeakReference<Activity>? = null

    @Volatile
    private var playbackSnapshot = PlaybackSnapshot()

    @Volatile
    private var activeInputTarget: InputTarget? = null

    private val _liveStatus = MutableStateFlow(TvLiveStatus())
    val liveStatus: StateFlow<TvLiveStatus> = _liveStatus.asStateFlow()

    private val _handoffEvents = MutableSharedFlow<TvHandoffEvent>(extraBufferCapacity = 8)
    val handoffEvents: SharedFlow<TvHandoffEvent> = _handoffEvents.asSharedFlow()

    private val _navEvents = MutableSharedFlow<TvNavRemoteEvent>(extraBufferCapacity = 8)
    val navEvents: SharedFlow<TvNavRemoteEvent> = _navEvents.asSharedFlow()

    private val _toastEvents = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val toastEvents: SharedFlow<String> = _toastEvents.asSharedFlow()

    @Volatile private var onPlayCb: (() -> Unit)? = null
    @Volatile private var onPauseCb: (() -> Unit)? = null
    @Volatile private var onStopCb: (() -> Unit)? = null
    @Volatile private var onSeekRelativeCb: ((Long) -> Unit)? = null
    @Volatile private var onPrevEpisodeCb: (() -> Unit)? = null
    @Volatile private var onNextEpisodeCb: (() -> Unit)? = null

    fun attachActivity(activity: Activity) {
        activityRef = WeakReference(activity)
    }

    fun detachActivity(activity: Activity) {
        if (activityRef?.get() === activity) {
            activityRef = null
        }
    }

    fun registerPlayerCallbacks(
        onPlay: () -> Unit,
        onPause: () -> Unit,
        onStop: () -> Unit,
        onSeekRelative: (Long) -> Unit,
        onPrevEpisode: () -> Unit,
        onNextEpisode: () -> Unit
    ) {
        onPlayCb = onPlay
        onPauseCb = onPause
        onStopCb = onStop
        onSeekRelativeCb = onSeekRelative
        onPrevEpisodeCb = onPrevEpisode
        onNextEpisodeCb = onNextEpisode
    }

    fun clearPlayerCallbacks() {
        onPlayCb = null
        onPauseCb = null
        onStopCb = null
        onSeekRelativeCb = null
        onPrevEpisodeCb = null
        onNextEpisodeCb = null
        clearPlaybackStatus()
    }

    fun updatePlaybackStatus(
        isPlaying: Boolean,
        mediaId: String?,
        title: String?,
        episodeTitle: String?,
        seasonNumber: Int?,
        episodeNumber: Int?,
        positionMs: Long,
        durationMs: Long,
        posterUrl: String?
    ) {
        playbackSnapshot = PlaybackSnapshot(
            isPlaying = isPlaying,
            mediaId = mediaId,
            title = title?.takeIf { it.isNotBlank() },
            episodeTitle = episodeTitle?.takeIf { it.isNotBlank() },
            seasonNumber = seasonNumber?.takeIf { it > 0 },
            episodeNumber = episodeNumber?.takeIf { it > 0 },
            positionMs = positionMs.coerceAtLeast(0L),
            durationMs = durationMs.coerceAtLeast(0L),
            posterUrl = posterUrl?.takeIf { it.isNotBlank() }
        )
        publishCombinedStatus()
    }

    fun clearPlaybackStatus() {
        playbackSnapshot = PlaybackSnapshot()
        publishCombinedStatus()
    }

    fun registerInputTarget(hint: String, onTextInput: (String) -> Unit): String {
        val token = UUID.randomUUID().toString()
        activeInputTarget = InputTarget(token = token, hint = hint, onTextInput = onTextInput)
        publishCombinedStatus()
        return token
    }

    fun unregisterInputTarget(token: String) {
        val current = activeInputTarget ?: return
        if (current.token == token) {
            activeInputTarget = null
            publishCombinedStatus()
        }
    }

    private fun publishCombinedStatus() {
        val snap = playbackSnapshot
        val input = activeInputTarget
        _liveStatus.value = TvLiveStatus(
            isPlaying = snap.isPlaying,
            mediaId = snap.mediaId,
            title = snap.title,
            episodeTitle = snap.episodeTitle,
            seasonNumber = snap.seasonNumber,
            episodeNumber = snap.episodeNumber,
            positionMs = snap.positionMs,
            durationMs = snap.durationMs,
            posterUrl = snap.posterUrl,
            activeInputFocused = input != null,
            currentInputHint = input?.hint
        )
    }

    fun emitHandoff(payload: TvHandoffPayload, deviceName: String) {
        _handoffEvents.tryEmit(TvHandoffEvent(payload = payload, deviceName = deviceName))
    }

    fun emitToast(message: String) {
        if (message.isNotBlank()) _toastEvents.tryEmit(message)
    }

    fun dispatchRemoteCommand(context: Context, command: TvRemoteCommand) {
        when (command.command) {
            "play" -> mainHandler.post { onPlayCb?.invoke() }
            "pause" -> mainHandler.post { onPauseCb?.invoke() }
            "stop" -> mainHandler.post { onStopCb?.invoke() }
            "seek_relative" -> {
                val delta = command.valueMs ?: 0L
                if (delta != 0L) mainHandler.post { onSeekRelativeCb?.invoke(delta) }
            }
            "prev_episode" -> mainHandler.post { onPrevEpisodeCb?.invoke() }
            "next_episode" -> mainHandler.post { onNextEpisodeCb?.invoke() }
            "volume_up" -> adjustMediaVolume(context, AudioManager.ADJUST_RAISE)
            "volume_down" -> adjustMediaVolume(context, AudioManager.ADJUST_LOWER)
            "volume_mute" -> adjustMediaVolume(context, AudioManager.ADJUST_TOGGLE_MUTE)
            "dpad_up" -> dispatchKey(KeyEvent.KEYCODE_DPAD_UP)
            "dpad_down" -> dispatchKey(KeyEvent.KEYCODE_DPAD_DOWN)
            "dpad_left" -> dispatchKey(KeyEvent.KEYCODE_DPAD_LEFT)
            "dpad_right" -> dispatchKey(KeyEvent.KEYCODE_DPAD_RIGHT)
            "dpad_center" -> dispatchKey(KeyEvent.KEYCODE_DPAD_CENTER)
            "back" -> {
                val act = activityRef?.get()
                if (act != null && !act.isFinishing && !act.isDestroyed) {
                    dispatchKey(KeyEvent.KEYCODE_BACK)
                } else {
                    _navEvents.tryEmit(TvNavRemoteEvent.BACK)
                }
            }
            "home" -> _navEvents.tryEmit(TvNavRemoteEvent.HOME)
            "text_input" -> {
                val target = activeInputTarget
                val incoming = command.text
                if (target != null && incoming != null) {
                    mainHandler.post { target.onTextInput(incoming) }
                }
            }
        }
    }

    private fun adjustMediaVolume(context: Context, direction: Int) {
        mainHandler.post {
            runCatching {
                val am = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
                am?.adjustStreamVolume(AudioManager.STREAM_MUSIC, direction, AudioManager.FLAG_SHOW_UI)
            }
        }
    }

    private fun dispatchKey(keyCode: Int) {
        mainHandler.post {
            val activity = activityRef?.get() ?: return@post
            if (activity.isFinishing || activity.isDestroyed) return@post
            val now = SystemClock.uptimeMillis()
            runCatching {
                activity.dispatchKeyEvent(KeyEvent(now, now, KeyEvent.ACTION_DOWN, keyCode, 0))
                activity.dispatchKeyEvent(KeyEvent(now, now, KeyEvent.ACTION_UP, keyCode, 0))
            }
        }
    }
}
