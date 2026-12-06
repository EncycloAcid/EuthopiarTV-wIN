package androidx.media3.common.audio;

public final class ChannelMixingMatrix {
    private final int in, out; private final float[] coefficients;
    public ChannelMixingMatrix(int inputChannelCount, int outputChannelCount, float[] coefficients) { this.in = inputChannelCount; this.out = outputChannelCount; this.coefficients = coefficients; }
    public static ChannelMixingMatrix create(int in, int out) { return new ChannelMixingMatrix(in, out, new float[in * out]); }
    public int getInputChannelCount() { return in; }
    public int getOutputChannelCount() { return out; }
    public float getMixingCoefficient(int i, int o) { return coefficients[i * out + o]; }
    public ChannelMixingMatrix scaleBy(float f) { float[] c = coefficients.clone(); for (int i = 0; i < c.length; i++) c[i] *= f; return new ChannelMixingMatrix(in, out, c); }
}
