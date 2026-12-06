package androidx.media3.exoplayer.offline;

import androidx.media3.common.MediaItem;
import androidx.media3.datasource.cache.CacheDataSource;
import java.util.concurrent.Executor;

public final class ProgressiveDownloader extends androidx.media3.exoplayer.offline.UnsupportedDownloader {
    public ProgressiveDownloader(MediaItem mediaItem, CacheDataSource.Factory factory) {}
    public ProgressiveDownloader(MediaItem mediaItem, CacheDataSource.Factory factory, Executor executor) {}
}
