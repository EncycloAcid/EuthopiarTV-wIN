package androidx.media3.extractor;

import android.net.Uri;
import java.util.List;
import java.util.Map;

public interface ExtractorsFactory {
    ExtractorsFactory EMPTY = () -> new Extractor[0];
    Extractor[] createExtractors();
    default Extractor[] createExtractors(Uri uri, Map<String, List<String>> responseHeaders) { return createExtractors(); }
}
