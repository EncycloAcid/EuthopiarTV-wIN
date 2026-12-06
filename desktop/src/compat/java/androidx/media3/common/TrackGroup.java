package androidx.media3.common;

import java.util.Arrays;

public final class TrackGroup {
    public final int length;
    public final String id;
    public final int type;
    private final Format[] formats;
    public TrackGroup(Format... formats) { this("", formats); }
    public TrackGroup(String id, Format... formats) {
        this.id = id; this.formats = formats; this.length = formats.length;
        this.type = formats.length == 0 ? C.TRACK_TYPE_UNKNOWN : MimeTypes.getTrackType(formats[0].sampleMimeType);
    }
    public Format getFormat(int index) { return formats[index]; }
    public int indexOf(Format f) { for (int i = 0; i < formats.length; i++) if (formats[i] == f) return i; return C.INDEX_UNSET; }
    @Override public boolean equals(Object o) { return o instanceof TrackGroup && Arrays.equals(((TrackGroup) o).formats, formats) && ((TrackGroup) o).id.equals(id); }
    @Override public int hashCode() { return id.hashCode() * 31 + Arrays.hashCode(formats); }
}
