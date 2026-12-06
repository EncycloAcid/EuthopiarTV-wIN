package androidx.media3.exoplayer.source;

import androidx.media3.common.MediaItem;

public final class MergingMediaSource implements MediaSource {
    private final MediaSource[] sources;
    public MergingMediaSource(MediaSource... sources) { this.sources = sources; }
    public MergingMediaSource(boolean adjustPeriodTimeOffsets, MediaSource... sources) { this.sources = sources; }
    @Override public MediaItem getMediaItem() { return sources[0].getMediaItem(); }
    @Override public androidx.media3.datasource.DataSource.Factory getDataSourceFactory() { return sources[0].getDataSourceFactory(); }
    @Override public int getKind() { return sources[0].getKind(); }
    @Override public MediaSource[] getMergedSources() { return sources; }
}
