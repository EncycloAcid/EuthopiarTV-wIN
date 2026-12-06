package androidx.media3.exoplayer.source;

import androidx.media3.common.MediaItem;
import androidx.media3.datasource.DataSource;

/**
 * Desktop MediaSource: a description of what to play (item + the app's data-source chain).
 * The VLC-backed player reads it through a loopback proxy so every header/repair layer applies.
 */
public interface MediaSource {
    int KIND_AUTO = 0, KIND_PROGRESSIVE = 1, KIND_HLS = 2, KIND_DASH = 3;
    MediaItem getMediaItem();
    default DataSource.Factory getDataSourceFactory() { return null; }
    default int getKind() { return KIND_AUTO; }
    default MediaSource[] getMergedSources() { return null; }

    interface Factory {
        Factory setLoadErrorHandlingPolicy(androidx.media3.exoplayer.upstream.LoadErrorHandlingPolicy policy);
        MediaSource createMediaSource(MediaItem mediaItem);
    }
}
