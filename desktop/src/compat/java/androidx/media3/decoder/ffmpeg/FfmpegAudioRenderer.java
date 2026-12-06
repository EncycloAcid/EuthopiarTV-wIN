package androidx.media3.decoder.ffmpeg;

public final class FfmpegAudioRenderer implements androidx.media3.exoplayer.Renderer {
    public FfmpegAudioRenderer() {}
    public FfmpegAudioRenderer(android.os.Handler h, androidx.media3.exoplayer.audio.AudioRendererEventListener l, androidx.media3.exoplayer.audio.AudioSink s) {}
    @Override public int getTrackType() { return androidx.media3.common.C.TRACK_TYPE_AUDIO; }
}
