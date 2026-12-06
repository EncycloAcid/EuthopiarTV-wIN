package android.view;

import android.content.Context;
import android.graphics.Matrix;

public class TextureView extends View implements VideoSinkView {
    private Object player;
    private final Matrix transform = new Matrix();
    public TextureView(Context context) { super(context); }
    /** Called by the desktop player when it is bound to this surface. */
    public void setAttachedPlayer(Object p) { player = p; invalidate(); }
    @Override public Object getAttachedPlayer() { return player; }
    public void setTransform(Matrix m) { transform.set(m); invalidate(); }
    public Matrix getTransform(Matrix out) { Matrix r = out != null ? out : new Matrix(); r.set(transform); return r; }
    @Override public float getVideoScaleX() { return transform.getScaleX(); }
    @Override public float getVideoScaleY() { return transform.getScaleY(); }
    public boolean isAvailable() { return true; }
    public void setOpaque(boolean b) {}
    public void setSurfaceTextureListener(Object l) {}
    public android.graphics.Bitmap getBitmap() { return null; }
}
