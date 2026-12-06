package androidx.media3.extractor;

public interface SeekMap {
    boolean isSeekable();
    long getDurationUs();
    SeekPoints getSeekPoints(long timeUs);

    final class SeekPoints {
        public final SeekPoint first; public final SeekPoint second;
        public SeekPoints(SeekPoint point) { this(point, point); }
        public SeekPoints(SeekPoint first, SeekPoint second) { this.first = first; this.second = second; }
    }
    class Unseekable implements SeekMap {
        private final long durationUs; private final SeekPoints start;
        public Unseekable(long durationUs) { this(durationUs, 0); }
        public Unseekable(long durationUs, long startPosition) { this.durationUs = durationUs; start = new SeekPoints(startPosition == 0 ? SeekPoint.START : new SeekPoint(0, startPosition)); }
        @Override public boolean isSeekable() { return false; }
        @Override public long getDurationUs() { return durationUs; }
        @Override public SeekPoints getSeekPoints(long timeUs) { return start; }
    }
}
