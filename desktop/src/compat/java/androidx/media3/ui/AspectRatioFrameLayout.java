package androidx.media3.ui;

import android.content.Context;

public class AspectRatioFrameLayout extends android.widget.FrameLayout {
    public static final int RESIZE_MODE_FIT = 0, RESIZE_MODE_FIXED_WIDTH = 1, RESIZE_MODE_FIXED_HEIGHT = 2, RESIZE_MODE_FILL = 3, RESIZE_MODE_ZOOM = 4;
    private int resizeMode;
    public AspectRatioFrameLayout(Context c) { super(c); }
    public int getResizeMode() { return resizeMode; }
    public void setResizeMode(int m) { resizeMode = m; invalidate(); }
}
