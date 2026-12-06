package androidx.media3.exoplayer.upstream;

public class DefaultLoadErrorHandlingPolicy implements LoadErrorHandlingPolicy {
    public DefaultLoadErrorHandlingPolicy() {}
    public DefaultLoadErrorHandlingPolicy(int minimumLoadableRetryCount) {}
    @Override public long getRetryDelayMsFor(LoadErrorInfo info) { return Math.min((info.errorCount - 1) * 1000L, 5000L); }
    @Override public int getMinimumLoadableRetryCount(int dataType) { return 3; }
}
