package androidx.media3.common;

import java.util.Collections;
import java.util.List;

public final class TrackSelectionOverride {
    public final TrackGroup mediaTrackGroup;
    public final List<Integer> trackIndices;
    public TrackSelectionOverride(TrackGroup group, int trackIndex) { this(group, Collections.singletonList(trackIndex)); }
    public TrackSelectionOverride(TrackGroup group, List<Integer> indices) { this.mediaTrackGroup = group; this.trackIndices = indices; }
    public int getType() { return mediaTrackGroup.type; }
}
