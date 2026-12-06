package androidx.media3.exoplayer.source;

import androidx.media3.datasource.DataSource;
import androidx.media3.extractor.ExtractorsFactory;

public final class ProgressiveMediaSource {
    private ProgressiveMediaSource() {}
    public static final class Factory extends BaseFactory<Factory> {
        public Factory(DataSource.Factory f) { super(f, MediaSource.KIND_PROGRESSIVE); }
        public Factory(DataSource.Factory f, ExtractorsFactory extractors) { super(f, MediaSource.KIND_PROGRESSIVE); }
        public Factory setContinueLoadingCheckIntervalBytes(int n) { return this; }
    }
}
