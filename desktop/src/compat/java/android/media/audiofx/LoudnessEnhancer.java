package android.media.audiofx;

import com.euthopiar.desktop.media.DesktopAudioDsp;

public class LoudnessEnhancer extends AudioEffect {
    private int gainMb;
    public LoudnessEnhancer(int audioSession) { super(audioSession); }
    public void setTargetGain(int gainmB) { gainMb = gainmB; onChanged(); }
    public float getTargetGain() { return gainMb; }
    @Override protected void onChanged() { DesktopAudioDsp.INSTANCE.setGainDb(sessionId, "loudness", getEnabled() ? gainMb / 100f : 0f); }
}
