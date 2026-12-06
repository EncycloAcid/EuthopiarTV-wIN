package androidx.media3.common;

public abstract class Timeline {
    public static final Timeline EMPTY = new SingleWindow(C.TIME_UNSET, false, false, false);
    public abstract int getWindowCount();
    public abstract Window getWindow(int index, Window window);
    public boolean isEmpty() { return getWindowCount() == 0; }
    public int getPeriodCount() { return getWindowCount(); }

    public static final class Window {
        public Object uid = new Object();
        public MediaItem mediaItem = MediaItem.EMPTY;
        public Object manifest;
        public boolean isSeekable;
        public boolean isDynamic;
        public boolean isLive() { return isLive; }
        boolean isLive;
        public long defaultPositionUs;
        public long durationUs = C.TIME_UNSET;
        public long windowStartTimeMs = C.TIME_UNSET;
        public long getDurationMs() { return durationUs == C.TIME_UNSET ? C.TIME_UNSET : durationUs / 1000; }
        public long getDefaultPositionMs() { return defaultPositionUs / 1000; }
        public long getCurrentUnixTimeMs() { return System.currentTimeMillis(); }
        public boolean isPlaceholder;
    }

    /** One-window timeline as produced by the desktop player. */
    public static final class SingleWindow extends Timeline {
        private final long durationUs; private final boolean seekable; private final boolean dynamic; private final boolean live;
        public Object manifest;
        public SingleWindow(long durationUs, boolean seekable, boolean dynamic, boolean live) { this.durationUs = durationUs; this.seekable = seekable; this.dynamic = dynamic; this.live = live; }
        @Override public int getWindowCount() { return durationUs == C.TIME_UNSET && !live && !seekable ? 0 : 1; }
        @Override public Window getWindow(int index, Window w) {
            w.durationUs = durationUs; w.isSeekable = seekable; w.isDynamic = dynamic; w.isLive = live; w.manifest = manifest; return w;
        }
    }
}
