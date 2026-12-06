package androidx.media3.exoplayer.offline;

import android.net.Uri;
import androidx.media3.common.StreamKey;
import java.util.Collections;
import java.util.List;

public final class DownloadRequest {
    public final String id; public final Uri uri; public final String mimeType; public final List<StreamKey> streamKeys; public final String customCacheKey; public final byte[] data;
    public DownloadRequest(String id, Uri uri, String mimeType, List<StreamKey> keys, String cacheKey, byte[] data) {
        this.id = id; this.uri = uri; this.mimeType = mimeType; this.streamKeys = keys == null ? Collections.emptyList() : keys; this.customCacheKey = cacheKey; this.data = data;
    }
}
