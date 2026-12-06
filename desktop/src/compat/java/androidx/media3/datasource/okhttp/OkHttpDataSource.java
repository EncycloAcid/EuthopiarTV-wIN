package androidx.media3.datasource.okhttp;

import android.net.Uri;
import androidx.media3.datasource.*;
import okhttp3.*;
import java.io.IOException;
import java.io.InputStream;
import java.util.*;

/** OkHttp-backed HttpDataSource, behaviourally equivalent to Media3's for range reads. */
public class OkHttpDataSource extends BaseDataSource implements HttpDataSource {
    public static final class Factory implements HttpDataSource.Factory {
        private final Call.Factory callFactory;
        private final Map<String, String> defaults = new HashMap<>();
        private String userAgent;
        private TransferListener transferListener;
        private CacheControl cacheControl;
        public Factory(Call.Factory callFactory) { this.callFactory = callFactory; }
        @Override public Factory setDefaultRequestProperties(Map<String, String> p) { defaults.clear(); defaults.putAll(p); return this; }
        public Factory setUserAgent(String ua) { userAgent = ua; return this; }
        public Factory setTransferListener(TransferListener l) { transferListener = l; return this; }
        public Factory setCacheControl(CacheControl c) { cacheControl = c; return this; }
        public Factory setContentTypePredicate(Object p) { return this; }
        public Map<String, String> getDefaultRequestProperties() { return defaults; }
        @Override public OkHttpDataSource createDataSource() {
            OkHttpDataSource ds = new OkHttpDataSource(callFactory, userAgent, cacheControl, defaults);
            if (transferListener != null) ds.addTransferListener(transferListener);
            return ds;
        }
    }

    private final Call.Factory callFactory;
    private final String userAgent;
    private final CacheControl cacheControl;
    private final Map<String, String> defaults;
    private final Map<String, String> requestProperties = new HashMap<>();
    private Response response;
    private InputStream stream;
    private DataSpec dataSpec;
    private long bytesToRead, bytesRead;
    private boolean opened;

    public OkHttpDataSource(Call.Factory callFactory, String userAgent, CacheControl cacheControl, Map<String, String> defaults) {
        super(true);
        this.callFactory = callFactory; this.userAgent = userAgent; this.cacheControl = cacheControl; this.defaults = new HashMap<>(defaults);
    }

    @Override public Uri getUri() { return response == null ? (dataSpec == null ? null : dataSpec.uri) : Uri.parse(response.request().url().toString()); }
    @Override public int getResponseCode() { return response == null ? -1 : response.code(); }
    @Override public Map<String, List<String>> getResponseHeaders() { return response == null ? Collections.emptyMap() : response.headers().toMultimap(); }
    @Override public void setRequestProperty(String n, String v) { requestProperties.put(n, v); }
    @Override public void clearRequestProperty(String n) { requestProperties.remove(n); }
    @Override public void clearAllRequestProperties() { requestProperties.clear(); }

    @Override public long open(DataSpec spec) throws IOException {
        dataSpec = spec; bytesRead = 0; bytesToRead = 0;
        transferInitializing(spec);
        HttpUrl url = HttpUrl.parse(spec.uri.toString());
        if (url == null) throw new HttpDataSourceException("Malformed URL", spec, 1004, HttpDataSourceException.TYPE_OPEN);
        Request.Builder rb = new Request.Builder().url(url);
        if (cacheControl != null) rb.cacheControl(cacheControl);
        Map<String, String> headers = new HashMap<>(defaults);
        headers.putAll(requestProperties);
        headers.putAll(spec.httpRequestHeaders);
        for (Map.Entry<String, String> e : headers.entrySet()) rb.header(e.getKey(), e.getValue());
        if (spec.position != 0 || spec.length != -1) {
            String range = "bytes=" + spec.position + "-" + (spec.length != -1 ? (spec.position + spec.length - 1) : "");
            rb.header("Range", range);
        }
        if (userAgent != null && !headers.containsKey("User-Agent")) rb.header("User-Agent", userAgent);
        if (!spec.isFlagSet(DataSpec.FLAG_ALLOW_GZIP)) rb.header("Accept-Encoding", "identity");
        RequestBody body = spec.httpBody != null ? RequestBody.create(spec.httpBody) : (spec.httpMethod == DataSpec.HTTP_METHOD_POST ? RequestBody.create(new byte[0]) : null);
        rb.method(spec.getHttpMethodString(), body);
        try {
            response = callFactory.newCall(rb.build()).execute();
        } catch (IOException e) {
            throw new HttpDataSourceException(e, spec, 2001, HttpDataSourceException.TYPE_OPEN);
        }
        int code = response.code();
        if (code < 200 || code > 299) {
            byte[] errBody = new byte[0];
            try { errBody = response.body() != null ? response.body().bytes() : errBody; } catch (IOException ignored) {}
            Map<String, List<String>> h = response.headers().toMultimap();
            closeQuietly();
            if (code == 416) throw new DataSourceException(2008);
            throw new HttpDataSource.InvalidResponseCodeException(code, response.message(), null, h, spec, errBody);
        }
        ResponseBody rbody = response.body();
        stream = rbody.byteStream();
        long skip = (code == 200 && spec.position != 0) ? spec.position : 0;
        if (spec.length != -1) bytesToRead = spec.length;
        else { long cl = rbody.contentLength(); bytesToRead = cl != -1 ? cl - skip : -1; }
        if (skip > 0) { long s = stream.skip(skip); while (s < skip) { long n = stream.skip(skip - s); if (n <= 0) break; s += n; } }
        opened = true;
        transferStarted(spec);
        return bytesToRead;
    }

    @Override public int read(byte[] buffer, int offset, int length) throws IOException {
        if (length == 0) return 0;
        if (bytesToRead != -1) { long remaining = bytesToRead - bytesRead; if (remaining == 0) return androidx.media3.common.C.RESULT_END_OF_INPUT; length = (int) Math.min(length, remaining); }
        int n;
        try { n = stream.read(buffer, offset, length); }
        catch (IOException e) { throw new HttpDataSourceException(e, dataSpec, 2000, HttpDataSourceException.TYPE_READ); }
        if (n == -1) return androidx.media3.common.C.RESULT_END_OF_INPUT;
        bytesRead += n;
        bytesTransferred(n);
        return n;
    }

    private void closeQuietly() { if (response != null) { try { response.close(); } catch (Exception ignored) {} } stream = null; }

    @Override public void close() {
        if (opened) { opened = false; transferEnded(); }
        closeQuietly();
        response = null;
    }
}
