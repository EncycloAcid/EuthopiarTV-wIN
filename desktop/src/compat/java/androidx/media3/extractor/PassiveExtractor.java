package androidx.media3.extractor;

import java.io.IOException;

/**
 * Desktop: container parsing is done by libVLC, so the concrete Media3 extractors exist only so
 * the shared extractor wrappers (seek-map fixes for P2P/loopback streams) compile; they never
 * claim a stream.
 */
public abstract class PassiveExtractor implements Extractor {
    @Override public boolean sniff(ExtractorInput input) throws IOException { return false; }
    @Override public void init(ExtractorOutput output) {}
    @Override public int read(ExtractorInput input, PositionHolder seekPosition) throws IOException { return RESULT_END_OF_INPUT; }
    @Override public void seek(long position, long timeUs) {}
    @Override public void release() {}
}
