package androidx.media3.exoplayer.dash.offline;

import androidx.media3.common.MediaItem;
import androidx.media3.datasource.cache.CacheDataSource;
import java.util.concurrent.Executor;

public final class DashDownloader extends androidx.media3.exoplayer.offline.UnsupportedDownloader {
    public DashDownloader(MediaItem mediaItem, CacheDataSource.Factory factory) {}
    public DashDownloader(MediaItem mediaItem, CacheDataSource.Factory factory, Executor executor) {}
}
