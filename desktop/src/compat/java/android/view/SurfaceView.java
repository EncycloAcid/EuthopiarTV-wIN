package android.view;

import android.content.Context;

public class SurfaceView extends View implements VideoSinkView {
    private Object player;
    public SurfaceView(Context context) { super(context); }
    public void setAttachedPlayer(Object p) { player = p; invalidate(); }
    @Override public Object getAttachedPlayer() { return player; }
    public Object getHolder() { return null; }
    public void setZOrderMediaOverlay(boolean b) {}
    public void setSecure(boolean b) {}
}
