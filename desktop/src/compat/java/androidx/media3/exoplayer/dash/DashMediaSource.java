package androidx.media3.exoplayer.dash;

import androidx.media3.datasource.DataSource;
import androidx.media3.exoplayer.source.BaseFactory;
import androidx.media3.exoplayer.source.MediaSource;
import androidx.media3.exoplayer.upstream.ParsingLoadable;

public final class DashMediaSource {
    private DashMediaSource() {}
    public static final class Factory extends BaseFactory<Factory> {
        public Factory(DataSource.Factory f) { super(f, MediaSource.KIND_DASH); }
        public Factory setManifestParser(ParsingLoadable.Parser<?> p) { return this; }
    }
}
