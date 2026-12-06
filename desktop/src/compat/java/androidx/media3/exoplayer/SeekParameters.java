package androidx.media3.exoplayer;

public final class SeekParameters {
    public static final SeekParameters EXACT = new SeekParameters(0, 0);
    public static final SeekParameters CLOSEST_SYNC = new SeekParameters(Long.MAX_VALUE, Long.MAX_VALUE);
    public static final SeekParameters PREVIOUS_SYNC = new SeekParameters(Long.MAX_VALUE, 0);
    public static final SeekParameters NEXT_SYNC = new SeekParameters(0, Long.MAX_VALUE);
    public static final SeekParameters DEFAULT = EXACT;
    public final long toleranceBeforeUs, toleranceAfterUs;
    public SeekParameters(long before, long after) { toleranceBeforeUs = before; toleranceAfterUs = after; }
    public boolean isExact() { return toleranceBeforeUs == 0 && toleranceAfterUs == 0; }
}
