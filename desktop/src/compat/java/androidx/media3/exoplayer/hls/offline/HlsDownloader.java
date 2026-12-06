package androidx.media3.exoplayer.hls.offline;

import androidx.media3.common.MediaItem;
import androidx.media3.datasource.cache.CacheDataSource;
import java.util.concurrent.Executor;

public final class HlsDownloader extends androidx.media3.exoplayer.offline.UnsupportedDownloader {
    public HlsDownloader(MediaItem mediaItem, CacheDataSource.Factory factory) {}
    public HlsDownloader(MediaItem mediaItem, CacheDataSource.Factory factory, Executor executor) {}
}
