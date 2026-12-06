package androidx.media3.extractor.ts;

public final class DefaultTsPayloadReaderFactory {
    public static final int FLAG_ALLOW_NON_IDR_KEYFRAMES = 1, FLAG_IGNORE_AAC_STREAM = 1 << 1, FLAG_IGNORE_H264_STREAM = 1 << 2,
        FLAG_DETECT_ACCESS_UNITS = 1 << 3, FLAG_IGNORE_SPLICE_INFO_STREAM = 1 << 4, FLAG_OVERRIDE_CAPTION_DESCRIPTORS = 1 << 5,
        FLAG_ENABLE_HDMV_DTS_AUDIO_STREAMS = 1 << 6;
    public DefaultTsPayloadReaderFactory() {}
    public DefaultTsPayloadReaderFactory(int flags) {}
}
