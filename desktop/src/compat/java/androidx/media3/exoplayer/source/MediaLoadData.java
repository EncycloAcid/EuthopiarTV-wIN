package androidx.media3.exoplayer.source;

import androidx.media3.common.Format;

public final class MediaLoadData {
    public final int dataType, trackType; public final Format trackFormat; public final long mediaStartTimeMs, mediaEndTimeMs;
    public MediaLoadData(int dataType, int trackType, Format f, long start, long end) { this.dataType = dataType; this.trackType = trackType; trackFormat = f; mediaStartTimeMs = start; mediaEndTimeMs = end; }
}
