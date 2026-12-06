package androidx.media3.exoplayer;

public final class DefaultLoadControl implements LoadControl {
    public static final int DEFAULT_MIN_BUFFER_MS = 50_000, DEFAULT_MAX_BUFFER_MS = 50_000, DEFAULT_BUFFER_FOR_PLAYBACK_MS = 2500, DEFAULT_BUFFER_FOR_PLAYBACK_AFTER_REBUFFER_MS = 5000;
    public final int minBufferMs, maxBufferMs, bufferForPlaybackMs, targetBufferBytes;
    private DefaultLoadControl(int min, int max, int play, int bytes) { minBufferMs = min; maxBufferMs = max; bufferForPlaybackMs = play; targetBufferBytes = bytes; }
    public DefaultLoadControl() { this(DEFAULT_MIN_BUFFER_MS, DEFAULT_MAX_BUFFER_MS, DEFAULT_BUFFER_FOR_PLAYBACK_MS, -1); }
    public static final class Builder {
        int min = DEFAULT_MIN_BUFFER_MS, max = DEFAULT_MAX_BUFFER_MS, play = DEFAULT_BUFFER_FOR_PLAYBACK_MS, bytes = -1;
        public Builder setTargetBufferBytes(int b) { bytes = b; return this; }
        public Builder setBufferDurationsMs(int min, int max, int play, int rebuffer) { this.min = min; this.max = max; this.play = play; return this; }
        public Builder setPrioritizeTimeOverSizeThresholds(boolean b) { return this; }
        public Builder setBackBuffer(int ms, boolean retainFromKeyframe) { return this; }
        public Builder setAllocator(Object a) { return this; }
        public DefaultLoadControl build() { return new DefaultLoadControl(min, max, play, bytes); }
    }
}
