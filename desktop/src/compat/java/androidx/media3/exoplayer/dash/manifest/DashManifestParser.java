package androidx.media3.exoplayer.dash.manifest;

import android.net.Uri;
import androidx.media3.exoplayer.upstream.ParsingLoadable;
import java.io.IOException;
import java.io.InputStream;

public class DashManifestParser implements ParsingLoadable.Parser<DashManifest> {
    @Override public DashManifest parse(Uri uri, InputStream in) throws IOException {
        return new DashManifest(new String(in.readAllBytes(), java.nio.charset.StandardCharsets.UTF_8));
    }
}
