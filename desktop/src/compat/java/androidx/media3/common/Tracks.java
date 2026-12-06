package androidx.media3.common;

import java.util.Collections;
import java.util.List;

public final class Tracks {
    public static final Tracks EMPTY = new Tracks(Collections.emptyList());
    private final List<Group> groups;
    public Tracks(List<Group> groups) { this.groups = groups; }
    public List<Group> getGroups() { return groups; }
    public boolean isEmpty() { return groups.isEmpty(); }
    public boolean containsType(int type) { for (Group g : groups) if (g.type == type) return true; return false; }
    public boolean isTypeSelected(int type) { for (Group g : groups) if (g.type == type && g.isSelected()) return true; return false; }
    public boolean isTypeSupported(int type) { return containsType(type); }
    @Override public boolean equals(Object o) { return o instanceof Tracks && ((Tracks) o).groups.equals(groups); }
    @Override public int hashCode() { return groups.hashCode(); }

    public static final class Group {
        public final int length;
        private final TrackGroup mediaTrackGroup;
        private final boolean adaptiveSupported;
        private final int[] trackSupport;
        private final boolean[] trackSelected;
        public final int type;
        public Group(TrackGroup group, boolean adaptiveSupported, int[] trackSupport, boolean[] trackSelected) {
            this.mediaTrackGroup = group; this.length = group.length; this.adaptiveSupported = adaptiveSupported;
            this.trackSupport = trackSupport; this.trackSelected = trackSelected; this.type = group.type;
        }
        public TrackGroup getMediaTrackGroup() { return mediaTrackGroup; }
        public Format getTrackFormat(int i) { return mediaTrackGroup.getFormat(i); }
        public int getTrackSupport(int i) { return trackSupport[i]; }
        public boolean isAdaptiveSupported() { return adaptiveSupported; }
        public boolean isSelected() { for (boolean b : trackSelected) if (b) return true; return false; }
        public boolean isSupported() { return true; }
        public boolean isTrackSupported(int i) { return true; }
        public boolean isTrackSupported(int i, boolean allowExceedsCapabilities) { return true; }
        public boolean isTrackSelected(int i) { return trackSelected[i]; }
        public int getType() { return type; }
        @Override public boolean equals(Object o) {
            return o instanceof Group && ((Group) o).mediaTrackGroup.equals(mediaTrackGroup) && java.util.Arrays.equals(((Group) o).trackSelected, trackSelected);
        }
        @Override public int hashCode() { return mediaTrackGroup.hashCode() * 31 + java.util.Arrays.hashCode(trackSelected); }
    }
}
