package androidx.media3.common.audio;

public interface AudioProcessor {
    final class AudioFormat {
        public static final AudioFormat NOT_SET = new AudioFormat(-1, -1, -1);
        public final int sampleRate, channelCount, encoding;
        public AudioFormat(int sampleRate, int channelCount, int encoding) { this.sampleRate = sampleRate; this.channelCount = channelCount; this.encoding = encoding; }
    }
}
