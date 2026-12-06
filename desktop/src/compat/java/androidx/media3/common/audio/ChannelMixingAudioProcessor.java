package androidx.media3.common.audio;

/** Channel mixing (downmix / dialogue boost) is applied by the libVLC audio chain on desktop. */
public final class ChannelMixingAudioProcessor implements AudioProcessor {
    private volatile ChannelMixingMatrix last;
    public void putChannelMixingMatrix(ChannelMixingMatrix m) { last = m; com.euthopiar.desktop.media.DesktopAudioDsp.INSTANCE.onChannelMatrix(m); }
    public ChannelMixingMatrix getLastMatrix() { return last; }
}
