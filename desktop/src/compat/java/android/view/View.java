package android.view;

import android.content.Context;
import java.util.concurrent.CopyOnWriteArrayList;

/** Minimal android.view.View: enough state for AndroidView interop to lay out and render. */
public class View {
    public static final int VISIBLE = 0, INVISIBLE = 4, GONE = 8;
    public static final int SYSTEM_UI_FLAG_FULLSCREEN = 4, SYSTEM_UI_FLAG_HIDE_NAVIGATION = 2, SYSTEM_UI_FLAG_IMMERSIVE_STICKY = 4096,
        SYSTEM_UI_FLAG_LAYOUT_STABLE = 256, SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN = 1024, SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION = 512;
    public static final int LAYER_TYPE_NONE = 0, LAYER_TYPE_SOFTWARE = 1, LAYER_TYPE_HARDWARE = 2;
    public static final int FOCUS_DOWN = 130, FOCUS_UP = 33;

    private final Context context;
    private int width, height, visibility = VISIBLE, backgroundColor, systemUiVisibility;
    private float alpha = 1f;
    private boolean keepScreenOn, focusable, clickable;
    private ViewGroup.LayoutParams layoutParams;
    ViewGroup parent;
    private final CopyOnWriteArrayList<Runnable> invalidationListeners = new CopyOnWriteArrayList<>();

    public View() { this(null); }
    public View(Context context) { this.context = context; }
    public Context getContext() { return context != null ? context : com.euthopiar.desktop.compat.DesktopPlatform.INSTANCE.getApplication(); }

    public final int getWidth() { return width; }
    public final int getHeight() { return height; }
    public final int getMeasuredWidth() { return width; }
    public final int getMeasuredHeight() { return height; }
    /** Called by the Compose host when the slot size changes. */
    public void layout(int l, int t, int r, int b) {
        int w = r - l, h = b - t;
        if (w != width || h != height) { int ow = width, oh = height; width = w; height = h; onSizeChanged(w, h, ow, oh); }
        if (this instanceof ViewGroup) { ViewGroup g = (ViewGroup) this; for (int i = 0; i < g.getChildCount(); i++) g.getChildAt(i).layout(0, 0, w, h); }
    }
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {}
    protected void onAttachedToWindow() {}
    protected void onDetachedFromWindow() {}

    public int getVisibility() { return visibility; }
    public void setVisibility(int v) { visibility = v; invalidate(); }
    public float getAlpha() { return alpha; }
    public void setAlpha(float a) { alpha = a; invalidate(); }
    public boolean getKeepScreenOn() { return keepScreenOn; }
    public void setKeepScreenOn(boolean v) { keepScreenOn = v; com.euthopiar.desktop.compat.DesktopPlatform.INSTANCE.keepScreenOn(v); }
    public int getSystemUiVisibility() { return systemUiVisibility; }
    public void setSystemUiVisibility(int v) { systemUiVisibility = v; }
    public ViewGroup.LayoutParams getLayoutParams() { return layoutParams; }
    public void setLayoutParams(ViewGroup.LayoutParams p) { layoutParams = p; }
    public boolean isFocusable() { return focusable; }
    public void setFocusable(boolean f) { focusable = f; }
    public void setFocusableInTouchMode(boolean f) {}
    public boolean isClickable() { return clickable; }
    public void setClickable(boolean c) { clickable = c; }
    public void setBackgroundColor(int c) { backgroundColor = c; invalidate(); }
    public int getBackgroundColorInt() { return backgroundColor; }
    public void setBackground(Object drawable) {}
    public void setLayerType(int type, Object paint) {}
    public ViewGroup getParent() { return parent; }
    public View getRootView() { View v = this; while (v.parent != null) v = v.parent; return v; }
    public boolean post(Runnable r) { javax.swing.SwingUtilities.invokeLater(r); return true; }
    public boolean postDelayed(Runnable r, long delay) { return new android.os.Handler(android.os.Looper.getMainLooper()).postDelayed(r, delay); }
    public boolean removeCallbacks(Runnable r) { return true; }
    public boolean requestFocus() { return true; }
    public boolean performHapticFeedback(int c) { return false; }
    public void requestLayout() {}
    public void invalidate() { for (Runnable r : invalidationListeners) r.run(); if (parent != null) parent.invalidate(); }
    public void addInvalidationListener(Runnable r) { invalidationListeners.add(r); }
    public void removeInvalidationListener(Runnable r) { invalidationListeners.remove(r); }
    public boolean isAttachedToWindow() { return true; }
    public boolean isInEditMode() { return false; }
    public boolean hasWindowFocus() { return com.euthopiar.desktop.compat.DesktopPlatform.INSTANCE.getWindowFocused(); }
    public void postOnAnimation(Runnable r) { new android.os.Handler(android.os.Looper.getMainLooper()).postDelayed(r, 16); }
    public boolean dispatchKeyEvent(KeyEvent e) { return com.euthopiar.desktop.compat.DesktopPlatform.INSTANCE.dispatchKey(e); }
    public void setOnClickListener(Object l) {}
    public void setOnKeyListener(Object l) {}
}
