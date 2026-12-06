package androidx.media3.common;

public final class VideoSize {
    public static final VideoSize UNKNOWN = new VideoSize(0, 0);
    public final int width;
    public final int height;
    public final float pixelWidthHeightRatio;
    public final int unappliedRotationDegrees = 0;
    public VideoSize(int width, int height) { this(width, height, 1f); }
    public VideoSize(int width, int height, float ratio) { this.width = width; this.height = height; this.pixelWidthHeightRatio = ratio; }
    @Override public boolean equals(Object o) { return o instanceof VideoSize && ((VideoSize) o).width == width && ((VideoSize) o).height == height; }
    @Override public int hashCode() { return width * 31 + height; }
}
