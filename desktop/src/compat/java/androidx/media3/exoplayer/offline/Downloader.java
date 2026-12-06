package androidx.media3.exoplayer.offline;

import java.io.IOException;

public interface Downloader {
    interface ProgressListener { void onProgress(long contentLength, long bytesDownloaded, float percentDownloaded); }
    void download(ProgressListener progressListener) throws IOException, InterruptedException;
    void cancel();
    void remove();
}
