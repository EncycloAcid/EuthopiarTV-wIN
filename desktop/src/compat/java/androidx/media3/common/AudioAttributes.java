package androidx.media3.common;

public final class AudioAttributes {
    public static final AudioAttributes DEFAULT = new Builder().build();
    public static final class Builder {
        public Builder setUsage(int u) { return this; }
        public Builder setContentType(int c) { return this; }
        public Builder setSpatializationBehavior(int b) { return this; }
        public Builder setAllowedCapturePolicy(int p) { return this; }
        public AudioAttributes build() { return new AudioAttributes(); }
    }
}
