package androidx.media3.exoplayer.upstream;

import java.io.IOException;

public interface LoadErrorHandlingPolicy {
    final class LoadErrorInfo {
        public final IOException exception; public final int errorCount;
        public LoadErrorInfo(IOException e, int count) { exception = e; errorCount = count; }
    }
    long getRetryDelayMsFor(LoadErrorInfo loadErrorInfo);
    int getMinimumLoadableRetryCount(int dataType);
}
