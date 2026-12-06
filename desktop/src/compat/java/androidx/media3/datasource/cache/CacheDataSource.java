package androidx.media3.datasource.cache;

import android.net.Uri;
import androidx.media3.datasource.*;
import java.io.IOException;
import java.util.Collections;
import java.util.List;
import java.util.Map;

public final class CacheDataSource implements DataSource {
    public static final int FLAG_BLOCK_ON_CACHE = 1, FLAG_IGNORE_CACHE_ON_ERROR = 2, FLAG_IGNORE_CACHE_FOR_UNSET_LENGTH_REQUESTS = 4;
    public static final class Factory implements DataSource.Factory {
        private Cache cache; private DataSource.Factory upstream; private int flags; private TransferListener listener;
        public Factory setCache(Cache c) { cache = c; return this; }
        public Cache getCache() { return cache; }
        public Factory setUpstreamDataSourceFactory(DataSource.Factory f) { upstream = f; return this; }
        public Factory setCacheWriteDataSinkFactory(DataSink.Factory f) { return this; }
        public Factory setCacheReadDataSourceFactory(DataSource.Factory f) { return this; }
        public Factory setCacheKeyFactory(Object f) { return this; }
        public Factory setFlags(int f) { flags = f; return this; }
        public Factory setEventListener(Object l) { return this; }
        public Factory setUpstreamPriority(int p) { return this; }
        public Factory setUpstreamPriorityTaskManager(Object m) { return this; }
        @Override public CacheDataSource createDataSource() { return new CacheDataSource(upstream == null ? null : upstream.createDataSource()); }
        public CacheDataSource createDataSourceForDownloading() { return createDataSource(); }
    }
    private final DataSource upstream;
    public CacheDataSource(DataSource upstream) { this.upstream = upstream; }
    private DataSource req() throws IOException { if (upstream == null) throw new IOException("Content is not cached on this device"); return upstream; }
    @Override public void addTransferListener(TransferListener l) { if (upstream != null) upstream.addTransferListener(l); }
    @Override public long open(DataSpec spec) throws IOException { return req().open(spec); }
    @Override public int read(byte[] b, int o, int l) throws IOException { return req().read(b, o, l); }
    @Override public Uri getUri() { return upstream == null ? null : upstream.getUri(); }
    @Override public Map<String, List<String>> getResponseHeaders() { return upstream == null ? Collections.emptyMap() : upstream.getResponseHeaders(); }
    @Override public void close() throws IOException { if (upstream != null) upstream.close(); }
}
