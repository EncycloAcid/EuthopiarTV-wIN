package androidx.media3.exoplayer;

import android.content.Context;
import android.os.Handler;
import androidx.media3.exoplayer.audio.AudioRendererEventListener;
import androidx.media3.exoplayer.audio.AudioSink;
import androidx.media3.exoplayer.mediacodec.MediaCodecSelector;
import java.util.ArrayList;

/** Desktop: libVLC does decoding; this only carries the audio sink config (passthrough, downmix). */
public class DefaultRenderersFactory {
    public static final int EXTENSION_RENDERER_MODE_OFF = 0, EXTENSION_RENDERER_MODE_ON = 1, EXTENSION_RENDERER_MODE_PREFER = 2;
    private final Context context;
    private int extensionMode = EXTENSION_RENDERER_MODE_OFF;
    public DefaultRenderersFactory(Context context) { this.context = context; }
    public DefaultRenderersFactory setExtensionRendererMode(int mode) { extensionMode = mode; return this; }
    public int getExtensionRendererMode() { return extensionMode; }
    public DefaultRenderersFactory setEnableDecoderFallback(boolean b) { return this; }
    public DefaultRenderersFactory setEnableAudioTrackPlaybackParams(boolean b) { return this; }
    public DefaultRenderersFactory forceEnableMediaCodecAsynchronousQueueing() { return this; }
    public DefaultRenderersFactory setMediaCodecSelector(MediaCodecSelector s) { return this; }
    protected void buildAudioRenderers(Context context, int extensionRendererMode, MediaCodecSelector selector, boolean enableDecoderFallback,
                                       AudioSink audioSink, Handler eventHandler, AudioRendererEventListener eventListener, ArrayList<Renderer> out) {}
    protected AudioSink buildAudioSink(Context context, boolean enableFloatOutput, boolean enableAudioTrackPlaybackParams) {
        return new androidx.media3.exoplayer.audio.DefaultAudioSink.Builder(context).build();
    }
    /** Called by the desktop player to materialise the configured sink (applies DSP / passthrough). */
    public AudioSink createAudioSink() {
        AudioSink sink = buildAudioSink(context, false, false);
        buildAudioRenderers(context, extensionMode, MediaCodecSelector.DEFAULT, true, sink, null, new AudioRendererEventListener() {}, new ArrayList<>());
        return sink;
    }
}
