package androidx.media3.exoplayer.source;

import androidx.media3.common.MediaItem;
import androidx.media3.common.MimeTypes;
import androidx.media3.datasource.DataSource;
import androidx.media3.datasource.DefaultDataSource;
import androidx.media3.extractor.ExtractorsFactory;

public final class DefaultMediaSourceFactory extends BaseFactory<DefaultMediaSourceFactory> {
    public DefaultMediaSourceFactory(Object context) { super(new DefaultDataSource.Factory(context), MediaSource.KIND_AUTO); }
    public DefaultMediaSourceFactory(Object context, ExtractorsFactory extractors) { this(context); }
    public DefaultMediaSourceFactory(DataSource.Factory f) { super(f, MediaSource.KIND_AUTO); }
    public DefaultMediaSourceFactory(DataSource.Factory f, ExtractorsFactory extractors) { super(f, MediaSource.KIND_AUTO); }
    public DefaultMediaSourceFactory setDataSourceFactory(DataSource.Factory f) { dataSourceFactory = f; return this; }
    @Override protected int kindFor(MediaItem item) {
        String mime = item.localConfiguration == null ? null : item.localConfiguration.mimeType;
        String uri = item.localConfiguration == null ? "" : String.valueOf(item.localConfiguration.uri).toLowerCase();
        if (MimeTypes.APPLICATION_M3U8.equals(mime) || uri.contains(".m3u8")) return MediaSource.KIND_HLS;
        if (MimeTypes.APPLICATION_MPD.equals(mime) || uri.contains(".mpd")) return MediaSource.KIND_DASH;
        return MediaSource.KIND_PROGRESSIVE;
    }
}
