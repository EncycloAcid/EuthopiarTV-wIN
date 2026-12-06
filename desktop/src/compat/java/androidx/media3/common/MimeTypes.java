package androidx.media3.common;

public final class MimeTypes {
    private MimeTypes() {}
    public static final String VIDEO_MP4 = "video/mp4";
    public static final String VIDEO_MATROSKA = "video/x-matroska";
    public static final String VIDEO_WEBM = "video/webm";
    public static final String VIDEO_H264 = "video/avc";
    public static final String VIDEO_H265 = "video/hevc";
    public static final String VIDEO_AV1 = "video/av01";
    public static final String VIDEO_VP9 = "video/x-vnd.on2.vp9";
    public static final String VIDEO_MP2T = "video/mp2t";
    public static final String VIDEO_DOLBY_VISION = "video/dolby-vision";
    public static final String AUDIO_AAC = "audio/mp4a-latm";
    public static final String AUDIO_AC3 = "audio/ac3";
    public static final String AUDIO_E_AC3 = "audio/eac3";
    public static final String AUDIO_E_AC3_JOC = "audio/eac3-joc";
    public static final String AUDIO_TRUEHD = "audio/true-hd";
    public static final String AUDIO_DTS = "audio/vnd.dts";
    public static final String AUDIO_DTS_HD = "audio/vnd.dts.hd";
    public static final String AUDIO_OPUS = "audio/opus";
    public static final String AUDIO_MPEG = "audio/mpeg";
    public static final String AUDIO_FLAC = "audio/flac";
    public static final String AUDIO_VORBIS = "audio/vorbis";
    public static final String TEXT_VTT = "text/vtt";
    public static final String TEXT_SSA = "text/x-ssa";
    public static final String APPLICATION_SUBRIP = "application/x-subrip";
    public static final String APPLICATION_TTML = "application/ttml+xml";
    public static final String APPLICATION_M3U8 = "application/x-mpegURL";
    public static final String APPLICATION_MPD = "application/dash+xml";
    public static final String APPLICATION_SS = "application/vnd.ms-sstr+xml";
    public static final String APPLICATION_MP4 = "application/mp4";
    public static final String APPLICATION_MEDIA3_CUES = "application/x-media3-cues";
    public static boolean isVideo(String m) { return m != null && m.startsWith("video/"); }
    public static boolean isAudio(String m) { return m != null && m.startsWith("audio/"); }
    public static boolean isText(String m) { return m != null && (m.startsWith("text/") || m.equals(APPLICATION_SUBRIP) || m.equals(APPLICATION_TTML) || m.equals(APPLICATION_MEDIA3_CUES) || m.equals("application/pgs") || m.equals("application/vobsub") || m.equals("application/dvbsubs") || m.equals("application/x-quicktime-tx3g") || m.equals("application/x-mp4-vtt")); }
    public static int getTrackType(String m) {
        if (isVideo(m)) return C.TRACK_TYPE_VIDEO;
        if (isAudio(m)) return C.TRACK_TYPE_AUDIO;
        if (isText(m)) return C.TRACK_TYPE_TEXT;
        return C.TRACK_TYPE_UNKNOWN;
    }
}
