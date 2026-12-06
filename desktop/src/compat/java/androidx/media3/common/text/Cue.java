package androidx.media3.common.text;

public final class Cue {
    public final CharSequence text;
    public final android.graphics.Bitmap bitmap = null;
    public final float line = -3.4028235E38f;
    public final float position = -3.4028235E38f;
    public Cue(CharSequence text) { this.text = text; }
    public static final class Builder {
        CharSequence text;
        public Builder setText(CharSequence t) { text = t; return this; }
        public Cue build() { return new Cue(text); }
    }
}
