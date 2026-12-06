package android.view;

import android.content.Context;
import java.util.ArrayList;
import java.util.List;

public class ViewGroup extends View {
    public static class LayoutParams {
        public static final int MATCH_PARENT = -1, FILL_PARENT = -1, WRAP_CONTENT = -2;
        public int width, height;
        public LayoutParams(int width, int height) { this.width = width; this.height = height; }
    }
    private final List<View> children = new ArrayList<>();
    private boolean clipChildren = true, clipToPadding = true;
    public ViewGroup() { super(); }
    public ViewGroup(Context context) { super(context); }
    public void addView(View v) { addView(v, null); }
    public void addView(View v, LayoutParams lp) {
        if (lp != null) v.setLayoutParams(lp);
        children.add(v); v.parent = this; v.layout(0, 0, getWidth(), getHeight()); v.onAttachedToWindow(); invalidate();
    }
    public void addView(View v, int index) { children.add(Math.max(0, Math.min(index, children.size())), v); v.parent = this; invalidate(); }
    public void removeView(View v) { if (children.remove(v)) { v.parent = null; v.onDetachedFromWindow(); invalidate(); } }
    public void removeAllViews() { for (View v : new ArrayList<>(children)) removeView(v); }
    public int getChildCount() { return children.size(); }
    public View getChildAt(int i) { return children.get(i); }
    public boolean getClipChildren() { return clipChildren; }
    public void setClipChildren(boolean b) { clipChildren = b; }
    public boolean getClipToPadding() { return clipToPadding; }
    public void setClipToPadding(boolean b) { clipToPadding = b; }
}
