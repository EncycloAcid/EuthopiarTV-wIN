package androidx.media3.common;

import android.net.Uri;
import java.util.*;

public final class MediaItem {
    public static final MediaItem EMPTY = new Builder().build();
    public final String mediaId;
    public final LocalConfiguration localConfiguration;
    public final MediaMetadata mediaMetadata;
    public final LiveConfiguration liveConfiguration = new LiveConfiguration();

    private MediaItem(String mediaId, LocalConfiguration lc, MediaMetadata md) { this.mediaId = mediaId; this.localConfiguration = lc; this.mediaMetadata = md; }

    public static MediaItem fromUri(String uri) { return new Builder().setUri(uri).build(); }
    public static MediaItem fromUri(Uri uri) { return new Builder().setUri(uri).build(); }
    public Builder buildUpon() {
        Builder b = new Builder().setMediaId(mediaId).setMediaMetadata(mediaMetadata);
        if (localConfiguration != null) {
            b.setUri(localConfiguration.uri).setMimeType(localConfiguration.mimeType).setSubtitleConfigurations(localConfiguration.subtitleConfigurations)
             .setDrmConfiguration(localConfiguration.drmConfiguration).setTag(localConfiguration.tag).setCustomCacheKey(localConfiguration.customCacheKey);
        }
        return b;
    }

    public static final class LocalConfiguration {
        public final Uri uri;
        public final String mimeType;
        public final List<SubtitleConfiguration> subtitleConfigurations;
        public final DrmConfiguration drmConfiguration;
        public final Object tag;
        public final String customCacheKey;
        LocalConfiguration(Uri uri, String mime, List<SubtitleConfiguration> subs, DrmConfiguration drm, Object tag, String key) {
            this.uri = uri; this.mimeType = mime; this.subtitleConfigurations = subs; this.drmConfiguration = drm; this.tag = tag; this.customCacheKey = key;
        }
    }
    public static final class LiveConfiguration {
        public final long targetOffsetMs = C.TIME_UNSET;
        public static final class Builder {
            public Builder setTargetOffsetMs(long v) { return this; }
            public Builder setMinPlaybackSpeed(float v) { return this; }
            public Builder setMaxPlaybackSpeed(float v) { return this; }
            public LiveConfiguration build() { return new LiveConfiguration(); }
        }
    }

    public static final class SubtitleConfiguration {
        public final Uri uri; public final String mimeType; public final String language; public final String label; public final int selectionFlags; public final int roleFlags; public final String id;
        SubtitleConfiguration(Builder b) { uri = b.uri; mimeType = b.mimeType; language = b.language; label = b.label; selectionFlags = b.selectionFlags; roleFlags = b.roleFlags; id = b.id; }
        public static final class Builder {
            Uri uri; String mimeType; String language; String label; int selectionFlags; int roleFlags; String id;
            public Builder(Uri uri) { this.uri = uri; }
            public Builder setMimeType(String v) { mimeType = v; return this; }
            public Builder setLanguage(String v) { language = v; return this; }
            public Builder setLabel(String v) { label = v; return this; }
            public Builder setSelectionFlags(int v) { selectionFlags = v; return this; }
            public Builder setRoleFlags(int v) { roleFlags = v; return this; }
            public Builder setId(String v) { id = v; return this; }
            public SubtitleConfiguration build() { return new SubtitleConfiguration(this); }
        }
    }

    public static final class DrmConfiguration {
        public final UUID scheme; public final Uri licenseUri; public final Map<String, String> licenseRequestHeaders;
        DrmConfiguration(UUID s, Uri u, Map<String, String> h) { scheme = s; licenseUri = u; licenseRequestHeaders = h; }
        public static final class Builder {
            UUID scheme; Uri licenseUri; Map<String, String> headers = new HashMap<>();
            public Builder(UUID scheme) { this.scheme = scheme; }
            public Builder setLicenseUri(String u) { licenseUri = u == null ? null : Uri.parse(u); return this; }
            public Builder setLicenseUri(Uri u) { licenseUri = u; return this; }
            public Builder setLicenseRequestHeaders(Map<String, String> h) { headers = new HashMap<>(h); return this; }
            public Builder setMultiSession(boolean b) { return this; }
            public Builder setForceDefaultLicenseUri(boolean b) { return this; }
            public Builder setPlayClearContentWithoutKey(boolean b) { return this; }
            public DrmConfiguration build() { return new DrmConfiguration(scheme, licenseUri, headers); }
        }
    }

    public static final class Builder {
        String mediaId = ""; Uri uri; String mimeType; List<SubtitleConfiguration> subs = new ArrayList<>(); DrmConfiguration drm; Object tag; String cacheKey;
        MediaMetadata metadata = MediaMetadata.EMPTY;
        public Builder() {}
        public Builder setUri(String u) { uri = u == null ? null : Uri.parse(u); return this; }
        public Builder setUri(Uri u) { uri = u; return this; }
        public Builder setMediaId(String v) { mediaId = v == null ? "" : v; return this; }
        public Builder setMimeType(String v) { mimeType = v; return this; }
        public Builder setSubtitleConfigurations(List<SubtitleConfiguration> v) { subs = v == null ? new ArrayList<>() : new ArrayList<>(v); return this; }
        public Builder setDrmConfiguration(DrmConfiguration v) { drm = v; return this; }
        public Builder setTag(Object v) { tag = v; return this; }
        public Builder setCustomCacheKey(String v) { cacheKey = v; return this; }
        public Builder setStreamKeys(java.util.List<StreamKey> keys) { return this; }
        public Builder setMediaMetadata(MediaMetadata v) { metadata = v; return this; }
        public Builder setLiveConfiguration(LiveConfiguration v) { return this; }
        public Builder setRequestMetadata(Object v) { return this; }
        public MediaItem build() {
            return new MediaItem(mediaId, uri == null ? null : new LocalConfiguration(uri, mimeType, subs, drm, tag, cacheKey), metadata);
        }
    }
}
