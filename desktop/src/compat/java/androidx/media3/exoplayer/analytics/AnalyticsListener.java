package androidx.media3.exoplayer.analytics;

import androidx.media3.common.PlaybackException;
import androidx.media3.common.Timeline;
import androidx.media3.exoplayer.source.LoadEventInfo;
import androidx.media3.exoplayer.source.MediaLoadData;

public interface AnalyticsListener {
    final class EventTime {
        public final long realtimeMs; public final Timeline timeline; public final long currentPlaybackPositionMs;
        public EventTime(long realtimeMs, Timeline timeline, long pos) { this.realtimeMs = realtimeMs; this.timeline = timeline; currentPlaybackPositionMs = pos; }
    }
    default void onPlaybackStateChanged(EventTime t, int state) {}
    default void onPlayerError(EventTime t, PlaybackException error) {}
    default void onDownstreamFormatChanged(EventTime t, MediaLoadData d) {}
    default void onLoadCompleted(EventTime t, LoadEventInfo i, MediaLoadData d) {}
    default void onVideoDecoderInitialized(EventTime t, String name, long initializedTimestampMs, long durationMs) {}
    default void onAudioDecoderInitialized(EventTime t, String name, long initializedTimestampMs, long durationMs) {}
    default void onDroppedVideoFrames(EventTime t, int droppedFrames, long elapsedMs) {}
    default void onBandwidthEstimate(EventTime t, int totalLoadTimeMs, long totalBytesLoaded, long bitrateEstimate) {}
}
