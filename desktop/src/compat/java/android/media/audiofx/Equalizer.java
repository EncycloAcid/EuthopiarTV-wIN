package android.media.audiofx;

import com.euthopiar.desktop.media.DesktopAudioDsp;

/** 5-band Android equalizer projected onto libVLC's 10-band equalizer. */
public class Equalizer extends AudioEffect {
    static final int[] CENTERS_MHZ = { 60000, 230000, 910000, 3600000, 14000000 };
    private final short[] levels = new short[5];
    public Equalizer(int priority, int audioSession) { super(audioSession); }
    public short getNumberOfBands() { return 5; }
    public short[] getBandLevelRange() { return new short[] { -1500, 1500 }; }
    public void setBandLevel(short band, short level) { levels[band] = level; onChanged(); }
    public short getBandLevel(short band) { return levels[band]; }
    public int getCenterFreq(short band) { return CENTERS_MHZ[band]; }
    @Override protected void onChanged() {
        float[] hz = new float[5]; float[] db = new float[5];
        for (int i = 0; i < 5; i++) { hz[i] = CENTERS_MHZ[i] / 1000f; db[i] = getEnabled() ? levels[i] / 100f : 0f; }
        DesktopAudioDsp.INSTANCE.setEq(sessionId, "legacyEq", hz, db);
    }
}
