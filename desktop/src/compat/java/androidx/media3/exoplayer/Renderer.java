package androidx.media3.exoplayer;

public interface Renderer { default String getName() { return getClass().getSimpleName(); } int getTrackType(); }
