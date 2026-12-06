package androidx.media3.datasource;

import android.net.Uri;
import java.io.File;
import java.io.IOException;
import java.io.RandomAccessFile;

public final class FileDataSource extends BaseDataSource {
    public static final class Factory implements DataSource.Factory { @Override public FileDataSource createDataSource() { return new FileDataSource(); } }
    private RandomAccessFile file; private Uri uri; private long remaining; private boolean opened;
    public FileDataSource() { super(false); }
    @Override public long open(DataSpec spec) throws IOException {
        uri = spec.uri;
        transferInitializing(spec);
        String path = "file".equals(spec.uri.getScheme()) || spec.uri.getScheme() == null ? spec.uri.getPath() : spec.uri.toString();
        File f = new File(path);
        if (!f.exists()) throw new DataSourceException("File not found: " + path, null, 2005);
        file = new RandomAccessFile(f, "r");
        file.seek(spec.position);
        remaining = spec.length == -1 ? file.length() - spec.position : spec.length;
        if (remaining < 0) throw new DataSourceException(2008);
        opened = true;
        transferStarted(spec);
        return remaining;
    }
    @Override public int read(byte[] b, int off, int len) throws IOException {
        if (len == 0) return 0;
        if (remaining == 0) return androidx.media3.common.C.RESULT_END_OF_INPUT;
        int n = file.read(b, off, (int) Math.min(remaining, len));
        if (n > 0) { remaining -= n; bytesTransferred(n); }
        return n == -1 ? androidx.media3.common.C.RESULT_END_OF_INPUT : n;
    }
    @Override public Uri getUri() { return uri; }
    @Override public void close() throws IOException {
        uri = null;
        try { if (file != null) file.close(); } finally { file = null; if (opened) { opened = false; transferEnded(); } }
    }
}
