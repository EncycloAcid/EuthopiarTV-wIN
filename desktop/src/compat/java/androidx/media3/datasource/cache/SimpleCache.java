package androidx.media3.datasource.cache;

import java.io.File;

/**
 * Desktop: libVLC keeps its own read-ahead buffer, so the stream cache is a pass-through.
 * The directory is kept so storage accounting / cleanup in the shared code still works.
 */
public final class SimpleCache implements Cache {
    private final File dir;
    public SimpleCache(File dir, CacheEvictor evictor) { this(dir, evictor, null); }
    public SimpleCache(File dir, CacheEvictor evictor, Object databaseProvider) { this.dir = dir; dir.mkdirs(); }
    public File getDirectory() { return dir; }
    @Override public long getCacheSpace() { return size(dir); }
    @Override public void release() {}
    public static void delete(File dir, Object databaseProvider) { deleteRec(dir); }
    private static long size(File f) { if (f == null || !f.exists()) return 0; if (f.isFile()) return f.length(); long s = 0; File[] c = f.listFiles(); if (c != null) for (File x : c) s += size(x); return s; }
    private static void deleteRec(File f) { File[] c = f.listFiles(); if (c != null) for (File x : c) deleteRec(x); f.delete(); }
}
