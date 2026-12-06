package androidx.media3.datasource.cache;

import java.util.Collections;
import java.util.Set;

public interface Cache {
    class CacheException extends java.io.IOException {
        public CacheException(String m) { super(m); }
        public CacheException(Throwable c) { super(c); }
        public CacheException(String m, Throwable c) { super(m, c); }
    }
    long getCacheSpace();
    void release();
    default Set<String> getKeys() { return Collections.emptySet(); }
    default void removeResource(String key) {}
}
