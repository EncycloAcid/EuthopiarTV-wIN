package androidx.media3.exoplayer.audio;

import androidx.media3.common.audio.AudioProcessor;

public final class DefaultAudioSink implements AudioSink {
    public final AudioCapabilities capabilities; public final AudioProcessor[] processors;
    private DefaultAudioSink(AudioCapabilities c, AudioProcessor[] p) { capabilities = c; processors = p; }
    public static final class Builder {
        private AudioCapabilities caps = AudioCapabilities.DEFAULT_AUDIO_CAPABILITIES; private AudioProcessor[] procs = new AudioProcessor[0];
        public Builder() {}
        public Builder(Object context) {}
        public Builder setAudioCapabilities(AudioCapabilities c) { caps = c; return this; }
        public Builder setEnableFloatOutput(boolean b) { return this; }
        public Builder setEnableAudioTrackPlaybackParams(boolean b) { return this; }
        public Builder setAudioProcessors(AudioProcessor[] p) { procs = p; return this; }
        public DefaultAudioSink build() { return new DefaultAudioSink(caps, procs); }
    }
}
