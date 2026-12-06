package androidx.media3.common;

import androidx.media3.common.text.CueGroup;

public interface Player {
    int STATE_IDLE = 1, STATE_BUFFERING = 2, STATE_READY = 3, STATE_ENDED = 4;
    int REPEAT_MODE_OFF = 0, REPEAT_MODE_ONE = 1, REPEAT_MODE_ALL = 2;
    int DISCONTINUITY_REASON_AUTO_TRANSITION = 0, DISCONTINUITY_REASON_SEEK = 1, DISCONTINUITY_REASON_SEEK_ADJUSTMENT = 2,
        DISCONTINUITY_REASON_SKIP = 3, DISCONTINUITY_REASON_REMOVE = 4, DISCONTINUITY_REASON_INTERNAL = 5;
    int TIMELINE_CHANGE_REASON_PLAYLIST_CHANGED = 0, TIMELINE_CHANGE_REASON_SOURCE_UPDATE = 1;
    int PLAY_WHEN_READY_CHANGE_REASON_USER_REQUEST = 1;
    int MEDIA_ITEM_TRANSITION_REASON_REPEAT = 0, MEDIA_ITEM_TRANSITION_REASON_AUTO = 1, MEDIA_ITEM_TRANSITION_REASON_SEEK = 2, MEDIA_ITEM_TRANSITION_REASON_PLAYLIST_CHANGED = 3;
    int COMMAND_PLAY_PAUSE = 1, COMMAND_SEEK_IN_CURRENT_MEDIA_ITEM = 5, COMMAND_GET_TRACKS = 30, COMMAND_SET_TRACK_SELECTION_PARAMETERS = 29, COMMAND_SET_SPEED_AND_PITCH = 13, COMMAND_SET_VOLUME = 24;

    final class PositionInfo {
        public final Object windowUid = null; public final int mediaItemIndex = 0; public final long positionMs; public final long contentPositionMs;
        public PositionInfo(long positionMs) { this.positionMs = positionMs; this.contentPositionMs = positionMs; }
    }
    final class Events { public boolean contains(int e) { return false; } public boolean containsAny(int... e) { return false; } }

    interface Listener {
        default void onEvents(Player player, Events events) {}
        default void onTimelineChanged(Timeline timeline, int reason) {}
        default void onMediaItemTransition(MediaItem mediaItem, int reason) {}
        default void onTracksChanged(Tracks tracks) {}
        default void onIsLoadingChanged(boolean isLoading) {}
        default void onPlaybackStateChanged(int playbackState) {}
        default void onPlayWhenReadyChanged(boolean playWhenReady, int reason) {}
        default void onIsPlayingChanged(boolean isPlaying) {}
        default void onRepeatModeChanged(int repeatMode) {}
        default void onPlayerError(PlaybackException error) {}
        default void onPlayerErrorChanged(PlaybackException error) {}
        default void onPositionDiscontinuity(PositionInfo oldPosition, PositionInfo newPosition, int reason) {}
        default void onPlaybackParametersChanged(PlaybackParameters playbackParameters) {}
        default void onAudioSessionIdChanged(int audioSessionId) {}
        default void onVolumeChanged(float volume) {}
        default void onVideoSizeChanged(VideoSize videoSize) {}
        default void onSurfaceSizeChanged(int width, int height) {}
        default void onRenderedFirstFrame() {}
        default void onCues(CueGroup cueGroup) {}
        default void onTrackSelectionParametersChanged(TrackSelectionParameters parameters) {}
    }

    void addListener(Listener listener);
    void removeListener(Listener listener);
    void prepare();
    void play();
    void pause();
    void stop();
    void release();
    void seekTo(long positionMs);
    void seekTo(int mediaItemIndex, long positionMs);
    void seekToDefaultPosition();
    void seekBack();
    void seekForward();
    void setMediaItem(MediaItem item);
    void setMediaItem(MediaItem item, long startPositionMs);
    void setMediaItem(MediaItem item, boolean resetPosition);
    void clearMediaItems();
    boolean isPlaying();
    boolean isLoading();
    boolean getPlayWhenReady();
    void setPlayWhenReady(boolean playWhenReady);
    int getPlaybackState();
    long getCurrentPosition();
    long getContentPosition();
    long getDuration();
    long getContentDuration();
    long getBufferedPosition();
    long getTotalBufferedDuration();
    int getBufferedPercentage();
    boolean isCurrentMediaItemLive();
    boolean isCurrentMediaItemSeekable();
    boolean isCurrentMediaItemDynamic();
    long getCurrentLiveOffset();
    int getCurrentMediaItemIndex();
    int getMediaItemCount();
    MediaItem getCurrentMediaItem();
    Timeline getCurrentTimeline();
    Object getCurrentManifest();
    Tracks getCurrentTracks();
    TrackSelectionParameters getTrackSelectionParameters();
    void setTrackSelectionParameters(TrackSelectionParameters parameters);
    PlaybackParameters getPlaybackParameters();
    void setPlaybackParameters(PlaybackParameters parameters);
    void setPlaybackSpeed(float speed);
    float getVolume();
    void setVolume(float volume);
    VideoSize getVideoSize();
    PlaybackException getPlayerError();
    CueGroup getCurrentCues();
    int getRepeatMode();
    void setRepeatMode(int mode);
    boolean isCommandAvailable(int command);
    boolean hasNextMediaItem();
    void clearVideoSurface();
    void setVideoTextureView(android.view.TextureView view);
    void clearVideoTextureView(android.view.TextureView view);
    void setVideoSurfaceView(android.view.SurfaceView view);
    void clearVideoSurfaceView(android.view.SurfaceView view);
    void setVideoSurface(android.view.Surface surface);
    android.os.Looper getApplicationLooper();
}
