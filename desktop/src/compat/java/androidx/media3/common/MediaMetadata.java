package androidx.media3.common;

public final class MediaMetadata {
    public static final MediaMetadata EMPTY = new Builder().build();
    public final CharSequence title; public final CharSequence artist; public final android.net.Uri artworkUri;
    MediaMetadata(Builder b) { title = b.title; artist = b.artist; artworkUri = b.artworkUri; }
    public static final class Builder {
        CharSequence title; CharSequence artist; android.net.Uri artworkUri;
        public Builder setTitle(CharSequence v) { title = v; return this; }
        public Builder setArtist(CharSequence v) { artist = v; return this; }
        public Builder setDisplayTitle(CharSequence v) { return this; }
        public Builder setArtworkUri(android.net.Uri v) { artworkUri = v; return this; }
        public MediaMetadata build() { return new MediaMetadata(this); }
    }
}
