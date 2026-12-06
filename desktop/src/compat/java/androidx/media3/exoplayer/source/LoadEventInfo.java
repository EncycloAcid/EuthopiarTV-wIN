package androidx.media3.exoplayer.source;

import android.net.Uri;
import java.util.Collections;
import java.util.List;
import java.util.Map;

public final class LoadEventInfo {
    public final long loadTaskId; public final Uri uri; public final Map<String, List<String>> responseHeaders;
    public final long elapsedRealtimeMs, loadDurationMs, bytesLoaded;
    public LoadEventInfo(long id, Uri uri, long elapsed, long duration, long bytes) {
        loadTaskId = id; this.uri = uri; responseHeaders = Collections.emptyMap(); elapsedRealtimeMs = elapsed; loadDurationMs = duration; bytesLoaded = bytes;
    }
}
