package androidx.media3.extractor;

import androidx.media3.common.DataReader;
import androidx.media3.common.Format;
import androidx.media3.common.util.ParsableByteArray;
import java.io.IOException;

public interface TrackOutput {
    final class CryptoData {
        public final int cryptoMode; public final byte[] encryptionKey; public final int encryptedBlocks; public final int clearBlocks;
        public CryptoData(int mode, byte[] key, int enc, int clear) { cryptoMode = mode; encryptionKey = key; encryptedBlocks = enc; clearBlocks = clear; }
    }
    int SAMPLE_DATA_PART_MAIN = 0, SAMPLE_DATA_PART_ENCRYPTION = 1, SAMPLE_DATA_PART_SUPPLEMENTAL = 2;
    void format(Format format);
    default int sampleData(DataReader input, int length, boolean allowEndOfInput) throws IOException { return sampleData(input, length, allowEndOfInput, SAMPLE_DATA_PART_MAIN); }
    int sampleData(DataReader input, int length, boolean allowEndOfInput, int sampleDataPart) throws IOException;
    default void sampleData(ParsableByteArray data, int length) { sampleData(data, length, SAMPLE_DATA_PART_MAIN); }
    void sampleData(ParsableByteArray data, int length, int sampleDataPart);
    void sampleMetadata(long timeUs, int flags, int size, int offset, CryptoData cryptoData);
}
