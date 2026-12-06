package androidx.media3.exoplayer.offline;

import java.util.concurrent.Executor;

public final class DownloadManager {
    private int maxParallelDownloads = 3;
    public DownloadManager(Object context, Object databaseProvider, Object cache, Object upstreamFactory, Executor executor) {}
    public int getMaxParallelDownloads() { return maxParallelDownloads; }
    public void setMaxParallelDownloads(int n) { maxParallelDownloads = n; }
    public void release() {}
}
