package androidx.media3.exoplayer.upstream;

import android.net.Uri;
import java.io.IOException;
import java.io.InputStream;

public final class ParsingLoadable<T> {
    public interface Parser<T> { T parse(Uri uri, InputStream inputStream) throws IOException; }
}
