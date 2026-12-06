package androidx.media3.exoplayer.hls;

import androidx.media3.datasource.DataSource;
import androidx.media3.exoplayer.source.BaseFactory;
import androidx.media3.exoplayer.source.MediaSource;

public final class HlsMediaSource {
    private HlsMediaSource() {}
    public static final class Factory extends BaseFactory<Factory> {
        public Factory(DataSource.Factory f) { super(f, MediaSource.KIND_HLS); }
        public Factory setAllowChunklessPreparation(boolean b) { return this; }
        public Factory setExtractorFactory(Object f) { return this; }
        public Factory setTimestampAdjusterInitializationTimeoutMs(long ms) { return this; }
    }
}
