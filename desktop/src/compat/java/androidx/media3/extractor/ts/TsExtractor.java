package androidx.media3.extractor.ts;

import androidx.media3.extractor.PassiveExtractor;

public final class TsExtractor extends PassiveExtractor {
    public static final int TS_PACKET_SIZE = 188, TS_SYNC_BYTE = 0x47;
    public static final int MODE_MULTI_PMT = 0, MODE_SINGLE_PMT = 1, MODE_HLS = 2;
    public static final int DEFAULT_TIMESTAMP_SEARCH_BYTES = 600 * TS_PACKET_SIZE;
    public TsExtractor() {}
    public TsExtractor(int defaultTsPayloadReaderFlags) {}
}
