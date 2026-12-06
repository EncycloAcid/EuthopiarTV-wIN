package androidx.media3.ui;

import android.content.Context;
import androidx.media3.common.Player;

/** Desktop PlayerView: hosts the frames of a VLC-backed player inside Compose via AndroidView. */
public class PlayerView extends android.widget.FrameLayout implements android.view.VideoSinkView {
    public static final int SHOW_BUFFERING_NEVER = 0, SHOW_BUFFERING_WHEN_PLAYING = 1, SHOW_BUFFERING_ALWAYS = 2;
    private Player player;
    private boolean useController = true;
    private int resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FIT;
    private final SubtitleView subtitleView;
    public PlayerView(Context c) { super(c); subtitleView = new SubtitleView(c); }
    public Player getPlayer() { return player; }
    public void setPlayer(Player p) { if (player == p) return; player = p; invalidate(); }
    @Override public Object getAttachedPlayer() { return player; }
    @Override public int getResizeMode() { return resizeMode; }
    public void setResizeMode(int m) { resizeMode = m; invalidate(); }
    public boolean getUseController() { return useController; }
    public void setUseController(boolean b) { useController = b; }
    public SubtitleView getSubtitleView() { return subtitleView; }
    public void setShutterBackgroundColor(int c) {}
    public void setKeepContentOnPlayerReset(boolean b) {}
    public void setShowBuffering(int m) {}
    public void hideController() {}
    public void showController() {}
    public void setControllerAutoShow(boolean b) {}
    public void onPause() {}
    public void onResume() {}
}
