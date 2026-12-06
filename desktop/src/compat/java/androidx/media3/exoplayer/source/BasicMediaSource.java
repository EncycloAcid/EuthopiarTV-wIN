package androidx.media3.exoplayer.source;

import androidx.media3.common.MediaItem;
import androidx.media3.datasource.DataSource;

public class BasicMediaSource implements MediaSource {
    private final MediaItem item; private final DataSource.Factory factory; private final int kind;
    public BasicMediaSource(MediaItem item, DataSource.Factory factory, int kind) { this.item = item; this.factory = factory; this.kind = kind; }
    @Override public MediaItem getMediaItem() { return item; }
    @Override public DataSource.Factory getDataSourceFactory() { return factory; }
    @Override public int getKind() { return kind; }
}
