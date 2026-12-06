package androidx.media3.extractor;

import java.io.IOException;

public interface ExtractorInput extends androidx.media3.common.DataReader {
    int read(byte[] buffer, int offset, int length) throws IOException;
    boolean readFully(byte[] target, int offset, int length, boolean allowEndOfInput) throws IOException;
    void readFully(byte[] target, int offset, int length) throws IOException;
    int skip(int length) throws IOException;
    boolean skipFully(int length, boolean allowEndOfInput) throws IOException;
    void skipFully(int length) throws IOException;
    int peek(byte[] target, int offset, int length) throws IOException;
    boolean peekFully(byte[] target, int offset, int length, boolean allowEndOfInput) throws IOException;
    void peekFully(byte[] target, int offset, int length) throws IOException;
    boolean advancePeekPosition(int length, boolean allowEndOfInput) throws IOException;
    void advancePeekPosition(int length) throws IOException;
    void resetPeekPosition();
    long getPeekPosition();
    long getPosition();
    long getLength();
}
