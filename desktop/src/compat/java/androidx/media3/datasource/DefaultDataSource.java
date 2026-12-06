package androidx.media3.datasource;

import android.net.Uri;
import java.io.IOException;
import java.util.List;
import java.util.Map;

/** Routes file/asset URIs to FileDataSource and everything else to the given HTTP factory. */
public final class DefaultDataSource implements DataSource {
    public static final class Factory implements DataSource.Factory {
        private final DataSource.Factory upstream;
        private TransferListener listener;
        public Factory(Object context) { this(context, new DefaultHttpDataSource.Factory()); }
        public Factory(Object context, DataSource.Factory baseDataSourceFactory) { this.upstream = baseDataSourceFactory; }
        public Factory setTransferListener(TransferListener l) { listener = l; return this; }
        public DataSource.Factory getUpstream() { return upstream; }
        @Override public DefaultDataSource createDataSource() {
            DefaultDataSource ds = new DefaultDataSource(upstream);
            if (listener != null) ds.addTransferListener(listener);
            return ds;
        }
    }
    private final DataSource.Factory upstreamFactory;
    private final java.util.List<TransferListener> listeners = new java.util.ArrayList<>();
    private DataSource active;
    DefaultDataSource(DataSource.Factory upstream) { this.upstreamFactory = upstream; }
    @Override public void addTransferListener(TransferListener l) { listeners.add(l); }
    @Override public long open(DataSpec spec) throws IOException {
        String scheme = spec.uri.getScheme();
        boolean local = scheme == null || "file".equals(scheme) || scheme.length() == 1;
        active = local ? new FileDataSource() : upstreamFactory.createDataSource();
        for (TransferListener l : listeners) active.addTransferListener(l);
        return active.open(spec);
    }
    @Override public int read(byte[] b, int off, int len) throws IOException { return active.read(b, off, len); }
    @Override public Uri getUri() { return active == null ? null : active.getUri(); }
    @Override public Map<String, List<String>> getResponseHeaders() { return active == null ? java.util.Collections.emptyMap() : active.getResponseHeaders(); }
    @Override public void close() throws IOException { if (active != null) { try { active.close(); } finally { active = null; } } }
}
