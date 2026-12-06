package android.view;

/**
 * Desktop: a View that displays frames of a player. The Compose AndroidView host draws the
 * frames of the attached player, applying {@link #getVideoScaleX()}/{@link #getVideoScaleY()}.
 */
public interface VideoSinkView {
    Object getAttachedPlayer();
    default int getResizeMode() { return 0; }
    default float getVideoScaleX() { return 1f; }
    default float getVideoScaleY() { return 1f; }
}
