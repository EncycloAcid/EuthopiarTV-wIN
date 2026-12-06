package androidx.media3.common.util;

public final class Util {
    private Util() {}
    public static long msToUs(long ms) { return ms == androidx.media3.common.C.TIME_UNSET ? ms : ms * 1000; }
    public static long usToMs(long us) { return us == androidx.media3.common.C.TIME_UNSET ? us : us / 1000; }
    public static String getUserAgent(Object ctx, String app) { return app + " (Windows) Euthopiar"; }
    public static int inferContentType(android.net.Uri uri) {
        String p = String.valueOf(uri.getPath()).toLowerCase();
        if (p.endsWith(".m3u8")) return androidx.media3.common.C.CONTENT_TYPE_HLS;
        if (p.endsWith(".mpd")) return androidx.media3.common.C.CONTENT_TYPE_DASH;
        return androidx.media3.common.C.CONTENT_TYPE_OTHER;
    }
    public static String toLowerInvariant(String s) { return s == null ? null : s.toLowerCase(java.util.Locale.ROOT); }
}
