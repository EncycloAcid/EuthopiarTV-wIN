package androidx.media3.datasource;

import java.io.IOException;
import java.io.InputStream;

public final class DataSourceInputStream extends InputStream {
    private final DataSource ds; private final DataSpec spec; private boolean opened; private final byte[] one = new byte[1];
    public DataSourceInputStream(DataSource ds, DataSpec spec) { this.ds = ds; this.spec = spec; }
    public void open() throws IOException { if (!opened) { ds.open(spec); opened = true; } }
    @Override public int read() throws IOException { int n = read(one, 0, 1); return n == -1 ? -1 : (one[0] & 0xFF); }
    @Override public int read(byte[] b, int off, int len) throws IOException { open(); int n = ds.read(b, off, len); return n == androidx.media3.common.C.RESULT_END_OF_INPUT ? -1 : n; }
    @Override public void close() throws IOException { ds.close(); }
}
