package androidx.media3.exoplayer.hls.playlist;

import android.net.Uri;
import androidx.media3.common.Format;
import java.util.Collections;
import java.util.List;

public final class HlsMultivariantPlaylist {
    public static final class Variant {
        public final Uri url; public final Format format;
        public Variant(Uri url, Format format) { this.url = url; this.format = format; }
    }
    public final List<Variant> variants;
    public HlsMultivariantPlaylist(List<Variant> variants) { this.variants = variants == null ? Collections.emptyList() : variants; }
}
