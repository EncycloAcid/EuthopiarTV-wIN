package androidx.media3.extractor;

import androidx.media3.common.DataReader;
import androidx.media3.common.Format;
import androidx.media3.common.util.ParsableByteArray;
import java.io.IOException;

public final class DiscardingTrackOutput implements TrackOutput {
    private final byte[] scratch = new byte[4096];
    @Override public void format(Format format) {}
    @Override public int sampleData(DataReader input, int length, boolean allowEnd, int part) throws IOException { int n = input.read(scratch, 0, Math.min(scratch.length, length)); return n; }
    @Override public void sampleData(ParsableByteArray data, int length, int part) { data.skipBytes(length); }
    @Override public void sampleMetadata(long timeUs, int flags, int size, int offset, CryptoData cryptoData) {}
}
