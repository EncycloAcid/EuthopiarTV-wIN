package androidx.media3.common;

import java.util.Collections;
import java.util.List;

public final class Format {
    public static final int NO_VALUE = -1;
    public static final long OFFSET_SAMPLE_RELATIVE = Long.MAX_VALUE;

    public final String id;
    public final String label;
    public final List<Label> labels;
    public final String language;
    public final int selectionFlags;
    public final int roleFlags;
    public final int averageBitrate;
    public final int peakBitrate;
    public final int bitrate;
    public final String codecs;
    public final String containerMimeType;
    public final String sampleMimeType;
    public final int maxInputSize;
    public final int width;
    public final int height;
    public final float frameRate;
    public final int rotationDegrees;
    public final float pixelWidthHeightRatio;
    public final ColorInfo colorInfo;
    public final int channelCount;
    public final int sampleRate;
    public final int pcmEncoding;
    public final Metadata metadata;

    private Format(Builder b) {
        id = b.id; label = b.label; labels = b.labels; language = b.language; selectionFlags = b.selectionFlags; roleFlags = b.roleFlags;
        averageBitrate = b.averageBitrate; peakBitrate = b.peakBitrate; bitrate = peakBitrate != NO_VALUE ? peakBitrate : averageBitrate;
        codecs = b.codecs; containerMimeType = b.containerMimeType; sampleMimeType = b.sampleMimeType; maxInputSize = b.maxInputSize;
        width = b.width; height = b.height; frameRate = b.frameRate; rotationDegrees = 0; pixelWidthHeightRatio = 1f; colorInfo = b.colorInfo;
        channelCount = b.channelCount; sampleRate = b.sampleRate; pcmEncoding = NO_VALUE; metadata = null;
    }

    public Builder buildUpon() {
        return new Builder().setId(id).setLabel(label).setLanguage(language).setSelectionFlags(selectionFlags).setRoleFlags(roleFlags)
            .setAverageBitrate(averageBitrate).setPeakBitrate(peakBitrate).setCodecs(codecs).setContainerMimeType(containerMimeType)
            .setSampleMimeType(sampleMimeType).setWidth(width).setHeight(height).setFrameRate(frameRate).setColorInfo(colorInfo)
            .setChannelCount(channelCount).setSampleRate(sampleRate);
    }

    @Override public String toString() {
        return "Format(" + id + ", " + label + ", " + sampleMimeType + ", " + language + ", " + width + "x" + height + ", " + channelCount + "ch)";
    }

    public static final class Builder {
        String id; String label; List<Label> labels = Collections.emptyList(); String language; int selectionFlags; int roleFlags;
        int averageBitrate = NO_VALUE; int peakBitrate = NO_VALUE; String codecs; String containerMimeType; String sampleMimeType;
        int maxInputSize = NO_VALUE; int width = NO_VALUE; int height = NO_VALUE; float frameRate = NO_VALUE; ColorInfo colorInfo;
        int channelCount = NO_VALUE; int sampleRate = NO_VALUE;
        public Builder() {}
        public Builder setId(String v) { id = v; return this; }
        public Builder setId(int v) { id = Integer.toString(v); return this; }
        public Builder setLabel(String v) { label = v; return this; }
        public Builder setLanguage(String v) { language = v; return this; }
        public Builder setSelectionFlags(int v) { selectionFlags = v; return this; }
        public Builder setRoleFlags(int v) { roleFlags = v; return this; }
        public Builder setAverageBitrate(int v) { averageBitrate = v; return this; }
        public Builder setPeakBitrate(int v) { peakBitrate = v; return this; }
        public Builder setCodecs(String v) { codecs = v; return this; }
        public Builder setContainerMimeType(String v) { containerMimeType = v; return this; }
        public Builder setSampleMimeType(String v) { sampleMimeType = v; return this; }
        public Builder setMaxInputSize(int v) { maxInputSize = v; return this; }
        public Builder setWidth(int v) { width = v; return this; }
        public Builder setHeight(int v) { height = v; return this; }
        public Builder setFrameRate(float v) { frameRate = v; return this; }
        public Builder setColorInfo(ColorInfo v) { colorInfo = v; return this; }
        public Builder setChannelCount(int v) { channelCount = v; return this; }
        public Builder setSampleRate(int v) { sampleRate = v; return this; }
        public Format build() { return new Format(this); }
    }
}
