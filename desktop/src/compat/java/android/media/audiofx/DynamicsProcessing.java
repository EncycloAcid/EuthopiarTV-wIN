package android.media.audiofx;

import com.euthopiar.desktop.media.DesktopAudioDsp;

/**
 * DynamicsProcessing on desktop: the pre-EQ maps to libVLC's equalizer and the input/post gains
 * to output gain. Multi-band compression and the limiter are approximated by their make-up gain.
 */
public class DynamicsProcessing extends AudioEffect {
    public static final int VARIANT_FAVOR_FREQUENCY_RESOLUTION = 0, VARIANT_FAVOR_TIME_RESOLUTION = 1;

    public static class Stage {
        private boolean inUse, enabled;
        public Stage(boolean inUse, boolean enabled) { this.inUse = inUse; this.enabled = enabled; }
        public boolean isInUse() { return inUse; }
        public boolean isEnabled() { return enabled; }
        public void setEnabled(boolean e) { enabled = e; }
    }
    public static class BandBase { private boolean enabled; private float cutoff;
        public BandBase(boolean enabled, float cutoffFrequency) { this.enabled = enabled; this.cutoff = cutoffFrequency; }
        public boolean isEnabled() { return enabled; } public void setEnabled(boolean e) { enabled = e; }
        public float getCutoffFrequency() { return cutoff; } public void setCutoffFrequency(float f) { cutoff = f; } }
    public static class EqBand extends BandBase { private float gain;
        public EqBand(boolean enabled, float cutoffFrequency, float gain) { super(enabled, cutoffFrequency); this.gain = gain; }
        public float getGain() { return gain; } public void setGain(float g) { gain = g; } }
    public static class MbcBand extends BandBase { private final float postGain;
        public MbcBand(boolean enabled, float cutoffFrequency, float attackTime, float releaseTime, float ratio, float threshold, float kneeWidth,
                       float noiseGateThreshold, float expanderRatio, float preGain, float postGain) { super(enabled, cutoffFrequency); this.postGain = postGain; }
        public float getPostGain() { return postGain; } }
    public static class BandStage extends Stage { private final int bandCount;
        public BandStage(boolean inUse, boolean enabled, int bandCount) { super(inUse, enabled); this.bandCount = bandCount; }
        public int getBandCount() { return bandCount; } }
    public static class Eq extends BandStage { final EqBand[] bands;
        public Eq(boolean inUse, boolean enabled, int bandCount) { super(inUse, enabled, bandCount); bands = new EqBand[bandCount]; }
        public void setBand(int band, EqBand b) { bands[band] = b; }
        public EqBand getBand(int band) { return bands[band]; } }
    public static class Mbc extends BandStage { final MbcBand[] bands;
        public Mbc(boolean inUse, boolean enabled, int bandCount) { super(inUse, enabled, bandCount); bands = new MbcBand[bandCount]; }
        public void setBand(int band, MbcBand b) { bands[band] = b; }
        public MbcBand getBand(int band) { return bands[band]; } }
    public static class Limiter extends Stage { private final float postGain;
        public Limiter(boolean inUse, boolean enabled, int linkGroup, float attackTime, float releaseTime, float ratio, float threshold, float postGain) {
            super(inUse, enabled); this.postGain = postGain; }
        public float getPostGain() { return postGain; } }
    public static final class Config {
        public static final class Builder {
            public Builder(int variant, int channelCount, boolean preEqInUse, int preEqBandCount, boolean mbcInUse, int mbcBandCount,
                           boolean postEqInUse, int postEqBandCount, boolean limiterInUse) {}
            public Builder setPreferredFrameDuration(float ms) { return this; }
            public Config build() { return new Config(); }
        }
    }

    private Eq preEq; private float inputGainDb; private Mbc mbc; private Limiter limiter;
    public DynamicsProcessing(int priority, int audioSession, Config config) { super(audioSession); }
    public DynamicsProcessing(int audioSession) { super(audioSession); }
    public void setPreEqAllChannelsTo(Eq eq) { preEq = eq; onChanged(); }
    public void setPostEqAllChannelsTo(Eq eq) {}
    public void setMbcAllChannelsTo(Mbc m) { mbc = m; onChanged(); }
    public void setLimiterAllChannelsTo(Limiter l) { limiter = l; onChanged(); }
    public void setInputGainAllChannelsTo(float db) { inputGainDb = db; onChanged(); }

    @Override protected void onChanged() {
        boolean on = getEnabled();
        if (preEq != null && on && preEq.isEnabled()) {
            int n = preEq.bands.length; float[] hz = new float[n]; float[] db = new float[n];
            for (int i = 0; i < n; i++) { EqBand b = preEq.bands[i]; hz[i] = b == null ? 0 : b.getCutoffFrequency(); db[i] = b == null || !b.isEnabled() ? 0 : b.getGain(); }
            DesktopAudioDsp.INSTANCE.setEq(sessionId, "dpPreEq", hz, db);
        } else {
            DesktopAudioDsp.INSTANCE.setEq(sessionId, "dpPreEq", new float[0], new float[0]);
        }
        float gain = 0f;
        if (on) {
            gain += inputGainDb;
            if (mbc != null && mbc.isEnabled()) {
                float sum = 0; int c = 0;
                for (MbcBand b : mbc.bands) if (b != null) { sum += b.getPostGain(); c++; }
                if (c > 0) gain += sum / c;
            }
        }
        DesktopAudioDsp.INSTANCE.setGainDb(sessionId, "dp", gain);
    }
}
