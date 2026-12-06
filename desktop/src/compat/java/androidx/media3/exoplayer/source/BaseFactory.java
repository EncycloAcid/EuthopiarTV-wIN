package androidx.media3.exoplayer.source;

import androidx.media3.common.MediaItem;
import androidx.media3.datasource.DataSource;
import androidx.media3.exoplayer.upstream.LoadErrorHandlingPolicy;

public abstract class BaseFactory<F extends BaseFactory<F>> implements MediaSource.Factory {
    protected DataSource.Factory dataSourceFactory; private final int kind;
    protected BaseFactory(DataSource.Factory f, int kind) { dataSourceFactory = f; this.kind = kind; }
    @SuppressWarnings("unchecked") @Override public F setLoadErrorHandlingPolicy(LoadErrorHandlingPolicy p) { return (F) this; }
    @Override public MediaSource createMediaSource(MediaItem item) { return new BasicMediaSource(item, dataSourceFactory, kindFor(item)); }
    protected int kindFor(MediaItem item) { return kind; }
}
