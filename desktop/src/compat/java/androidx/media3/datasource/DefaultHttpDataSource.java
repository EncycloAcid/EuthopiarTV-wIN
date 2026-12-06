package androidx.media3.datasource;

import androidx.media3.datasource.okhttp.OkHttpDataSource;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.TimeUnit;

public class DefaultHttpDataSource extends OkHttpDataSource {
    public static final int DEFAULT_CONNECT_TIMEOUT_MILLIS = 8000;
    public static final int DEFAULT_READ_TIMEOUT_MILLIS = 8000;
    DefaultHttpDataSource(okhttp3.Call.Factory client, String ua, Map<String, String> defaults) { super(client, ua, null, defaults); }
    public static final class Factory implements HttpDataSource.Factory {
        private final Map<String, String> defaults = new HashMap<>();
        private String ua; private int connect = DEFAULT_CONNECT_TIMEOUT_MILLIS, read = DEFAULT_READ_TIMEOUT_MILLIS; private boolean crossProtocol = true;
        private TransferListener listener;
        @Override public Factory setDefaultRequestProperties(Map<String, String> p) { defaults.clear(); defaults.putAll(p); return this; }
        public Factory setUserAgent(String u) { ua = u; return this; }
        public Factory setConnectTimeoutMs(int ms) { connect = ms; return this; }
        public Factory setReadTimeoutMs(int ms) { read = ms; return this; }
        public Factory setAllowCrossProtocolRedirects(boolean b) { crossProtocol = b; return this; }
        public Factory setKeepPostFor302Redirects(boolean b) { return this; }
        public Factory setTransferListener(TransferListener l) { listener = l; return this; }
        @Override public DefaultHttpDataSource createDataSource() {
            okhttp3.OkHttpClient client = com.euthopiar.core.network.PlayerPlaybackNetworking.INSTANCE.getPlaybackHttpClient().newBuilder()
                .connectTimeout(connect, TimeUnit.MILLISECONDS).readTimeout(read, TimeUnit.MILLISECONDS).followSslRedirects(crossProtocol).build();
            DefaultHttpDataSource ds = new DefaultHttpDataSource(client, ua, defaults);
            if (listener != null) ds.addTransferListener(listener);
            return ds;
        }
    }
}
