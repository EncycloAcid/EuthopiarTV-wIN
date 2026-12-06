package androidx.media3.common.text;

import java.util.Collections;
import java.util.List;

public final class CueGroup {
    public static final CueGroup EMPTY_TIME_ZERO = new CueGroup(Collections.emptyList(), 0);
    public final List<Cue> cues;
    public final long presentationTimeUs;
    public CueGroup(List<Cue> cues, long presentationTimeUs) { this.cues = cues; this.presentationTimeUs = presentationTimeUs; }
}
