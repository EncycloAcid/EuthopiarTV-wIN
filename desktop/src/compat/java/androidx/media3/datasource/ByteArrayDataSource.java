package androidx.media3.datasource;

import android.net.Uri;
import java.io.IOException;

public final class ByteArrayDataSource extends BaseDataSource {
    private final byte[] data; private Uri uri; private int readPosition, bytesRemaining; private boolean opened;
    public ByteArrayDataSource(byte[] data) { super(false); this.data = data; }
    @Override public long open(DataSpec spec) throws IOException {
        uri = spec.uri; transferInitializing(spec);
        if (spec.position > data.length) throw new DataSourceException(2008);
        readPosition = (int) spec.position;
        bytesRemaining = data.length - readPosition;
        if (spec.length != -1) bytesRemaining = (int) Math.min(bytesRemaining, spec.length);
        opened = true; transferStarted(spec);
        return spec.length != -1 ? spec.length : bytesRemaining;
    }
    @Override public int read(byte[] b, int off, int len) {
        if (len == 0) return 0;
        if (bytesRemaining == 0) return androidx.media3.common.C.RESULT_END_OF_INPUT;
        len = Math.min(len, bytesRemaining);
        System.arraycopy(data, readPosition, b, off, len);
        readPosition += len; bytesRemaining -= len; bytesTransferred(len);
        return len;
    }
    @Override public Uri getUri() { return uri; }
    @Override public void close() { if (opened) { opened = false; transferEnded(); } uri = null; }
}
