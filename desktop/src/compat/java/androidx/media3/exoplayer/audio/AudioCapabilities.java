package androidx.media3.exoplayer.audio;

public final class AudioCapabilities {
    public static final AudioCapabilities DEFAULT_AUDIO_CAPABILITIES = new AudioCapabilities(false);
    /** Desktop: passthrough decision lives in libVLC (spdif) */
    public final boolean passthrough;
    private AudioCapabilities(boolean p) { passthrough = p; }
    public static AudioCapabilities getCapabilities(Object context) { return new AudioCapabilities(true); }
    public boolean supportsEncoding(int encoding) { return passthrough; }
}
