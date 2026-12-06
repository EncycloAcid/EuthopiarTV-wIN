package androidx.media3.datasource;

import java.io.IOException;
import java.util.List;
import java.util.Map;

public interface HttpDataSource extends DataSource {
    interface Factory extends DataSource.Factory {
        @Override HttpDataSource createDataSource();
        Factory setDefaultRequestProperties(Map<String, String> properties);
    }
    void setRequestProperty(String name, String value);
    void clearRequestProperty(String name);
    void clearAllRequestProperties();
    int getResponseCode();

    class HttpDataSourceException extends IOException {
        public static final int TYPE_OPEN = 1, TYPE_READ = 2, TYPE_CLOSE = 3;
        public final DataSpec dataSpec; public final int type; public final int reason;
        public HttpDataSourceException(String msg, DataSpec spec, int reason, int type) { super(msg); dataSpec = spec; this.reason = reason; this.type = type; }
        public HttpDataSourceException(String msg, Throwable cause, DataSpec spec, int reason, int type) { super(msg, cause); dataSpec = spec; this.reason = reason; this.type = type; }
        public HttpDataSourceException(IOException cause, DataSpec spec, int reason, int type) { super(cause); dataSpec = spec; this.reason = reason; this.type = type; }
    }
    final class InvalidResponseCodeException extends HttpDataSourceException {
        public final int responseCode; public final String responseMessage; public final Map<String, List<String>> headerFields; public final byte[] responseBody;
        public InvalidResponseCodeException(int code, String message, IOException cause, Map<String, List<String>> headers, DataSpec spec, byte[] body) {
            super("Response code: " + code, cause, spec, 2004, TYPE_OPEN);
            responseCode = code; responseMessage = message; headerFields = headers; responseBody = body;
        }
    }
    final class InvalidContentTypeException extends HttpDataSourceException {
        public final String contentType;
        public InvalidContentTypeException(String contentType, DataSpec spec) { super("Invalid content type: " + contentType, spec, 2003, TYPE_OPEN); this.contentType = contentType; }
    }
}
