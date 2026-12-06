package androidx.media3.extractor;

import java.io.IOException;

public interface Extractor {
    int RESULT_CONTINUE = 0, RESULT_SEEK = 1, RESULT_END_OF_INPUT = -1;
    boolean sniff(ExtractorInput input) throws IOException;
    void init(ExtractorOutput output);
    int read(ExtractorInput input, PositionHolder seekPosition) throws IOException;
    void seek(long position, long timeUs);
    void release();
    default Extractor getUnderlyingImplementation() { return this; }
}
