package android.media.audiofx;

public abstract class AudioEffect {
    protected final int sessionId;
    private boolean enabled;
    protected AudioEffect(int sessionId) { this.sessionId = sessionId; }
    public boolean getEnabled() { return enabled; }
    public int setEnabled(boolean e) { enabled = e; onChanged(); return 0; }
    public boolean hasControl() { return true; }
    public void release() { enabled = false; onChanged(); }
    public int getId() { return sessionId; }
    protected abstract void onChanged();
}
