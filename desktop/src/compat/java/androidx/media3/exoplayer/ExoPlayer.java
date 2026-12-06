package androidx.media3.exoplayer;

import android.content.Context;
import androidx.media3.common.AudioAttributes;
import androidx.media3.common.Format;
import androidx.media3.common.Player;
import androidx.media3.exoplayer.analytics.AnalyticsListener;
import androidx.media3.exoplayer.source.MediaSource;
import androidx.media3.exoplayer.trackselection.DefaultTrackSelector;

public interface ExoPlayer extends Player {
    long DEFAULT_RELEASE_TIMEOUT_MS = 500;
    void setMediaSource(MediaSource mediaSource);
    void setMediaSource(MediaSource mediaSource, boolean resetPosition);
    void setMediaSource(MediaSource mediaSource, long startPositionMs);
    void addAnalyticsListener(AnalyticsListener listener);
    void removeAnalyticsListener(AnalyticsListener listener);
    void setSeekParameters(SeekParameters seekParameters);
    SeekParameters getSeekParameters();
    int getAudioSessionId();
    Format getVideoFormat();
    Format getAudioFormat();
    void setVideoScalingMode(int mode);
    void setSkipSilenceEnabled(boolean enabled);
    void setWakeMode(int mode);
    void setHandleAudioBecomingNoisy(boolean handle);
    void setAudioAttributes(AudioAttributes attributes, boolean handleAudioFocus);
    DefaultTrackSelector getTrackSelector();

    final class Builder {
        public final Context context;
        public DefaultRenderersFactory renderersFactory;
        public LoadControl loadControl;
        public DefaultTrackSelector trackSelector;
        public MediaSource.Factory mediaSourceFactory;
        public long seekBackMs = 10_000, seekForwardMs = 10_000;
        public boolean handleAudioFocus;
        private boolean built;
        public Builder(Context context) { this.context = context; }
        public Builder(Context context, DefaultRenderersFactory renderersFactory) { this.context = context; this.renderersFactory = renderersFactory; }
        public Builder setLoadControl(LoadControl c) { loadControl = c; return this; }
        public Builder setTrackSelector(DefaultTrackSelector s) { trackSelector = s; return this; }
        public Builder setMediaSourceFactory(MediaSource.Factory f) { mediaSourceFactory = f; return this; }
        public Builder setRenderersFactory(DefaultRenderersFactory f) { renderersFactory = f; return this; }
        public Builder setAudioAttributes(AudioAttributes a, boolean focus) { handleAudioFocus = focus; return this; }
        public Builder setHandleAudioBecomingNoisy(boolean b) { return this; }
        public Builder setWakeMode(int m) { return this; }
        public Builder setSeekBackIncrementMs(long ms) { seekBackMs = ms; return this; }
        public Builder setSeekForwardIncrementMs(long ms) { seekForwardMs = ms; return this; }
        public Builder setUseLazyPreparation(boolean b) { return this; }
        public Builder setReleaseTimeoutMs(long ms) { return this; }
        public Builder setLooper(Object looper) { return this; }
        public Builder setPauseAtEndOfMediaItems(boolean b) { return this; }
        public Builder setVideoScalingMode(int m) { return this; }
        public Builder setBandwidthMeter(Object m) { return this; }
        public ExoPlayer build() {
            if (built) throw new IllegalStateException("build() already called");
            built = true;
            return new com.euthopiar.desktop.media.VlcExoPlayer(this);
        }
    }
}
