package androidx.media3.exoplayer.offline;

import java.io.IOException;

/** Desktop downloads use the app's DownloadEngine; Media3 downloaders are not available. */
public abstract class UnsupportedDownloader implements Downloader {
    @Override public void download(ProgressListener l) throws IOException { throw new IOException("Media3 downloader not available on desktop"); }
    @Override public void cancel() {}
    @Override public void remove() {}
}
