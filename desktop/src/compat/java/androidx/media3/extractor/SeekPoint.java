package androidx.media3.extractor;

public final class SeekPoint {
    public static final SeekPoint START = new SeekPoint(0, 0);
    public final long timeUs; public final long position;
    public SeekPoint(long timeUs, long position) { this.timeUs = timeUs; this.position = position; }
    @Override public String toString() { return "[timeUs=" + timeUs + ", position=" + position + "]"; }
}
