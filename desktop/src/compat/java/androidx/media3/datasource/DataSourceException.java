package androidx.media3.datasource;

import java.io.IOException;

public class DataSourceException extends IOException {
    public final int reason;
    public DataSourceException(int reason) { this.reason = reason; }
    public DataSourceException(String message, Throwable cause, int reason) { super(message, cause); this.reason = reason; }
    public DataSourceException(Throwable cause, int reason) { super(cause); this.reason = reason; }
    public DataSourceException(String message, int reason) { super(message); this.reason = reason; }
    public static boolean isCausedByPositionOutOfRange(IOException e) {
        Throwable t = e; while (t != null) { if (t instanceof DataSourceException && ((DataSourceException) t).reason == 2008) return true; t = t.getCause(); } return false;
    }
}
