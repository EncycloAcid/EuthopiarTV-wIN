package androidx.media3.common;

public final class StreamKey {
    public final int periodIndex, groupIndex, streamIndex;
    public StreamKey(int groupIndex, int streamIndex) { this(0, groupIndex, streamIndex); }
    public StreamKey(int periodIndex, int groupIndex, int streamIndex) { this.periodIndex = periodIndex; this.groupIndex = groupIndex; this.streamIndex = streamIndex; }
}
