package androidx.media3.common;

import java.util.*;

public class TrackSelectionParameters {
    public static final TrackSelectionParameters DEFAULT_WITHOUT_CONTEXT = new Builder().build();
    public final Map<TrackGroup, TrackSelectionOverride> overrides;
    public final Set<Integer> disabledTrackTypes;
    public final List<String> preferredAudioLanguages;
    public final List<String> preferredTextLanguages;
    public final int maxVideoWidth, maxVideoHeight, minVideoWidth, minVideoHeight, maxVideoBitrate;
    public final boolean forceHighestSupportedBitrate;

    protected TrackSelectionParameters(Builder b) {
        overrides = Collections.unmodifiableMap(new LinkedHashMap<>(b.overrides));
        disabledTrackTypes = Collections.unmodifiableSet(new HashSet<>(b.disabled));
        preferredAudioLanguages = new ArrayList<>(b.audioLangs);
        preferredTextLanguages = new ArrayList<>(b.textLangs);
        maxVideoWidth = b.maxW; maxVideoHeight = b.maxH; minVideoWidth = b.minW; minVideoHeight = b.minH; maxVideoBitrate = b.maxBitrate;
        forceHighestSupportedBitrate = b.forceHighest;
    }
    public Builder buildUpon() { return new Builder(this); }

    public static class Builder {
        final LinkedHashMap<TrackGroup, TrackSelectionOverride> overrides = new LinkedHashMap<>();
        final Set<Integer> disabled = new HashSet<>();
        List<String> audioLangs = new ArrayList<>();
        List<String> textLangs = new ArrayList<>();
        int maxW = Integer.MAX_VALUE, maxH = Integer.MAX_VALUE, minW = 0, minH = 0, maxBitrate = Integer.MAX_VALUE;
        boolean forceHighest;
        public Builder() {}
        public Builder(Object context) {}
        protected Builder(TrackSelectionParameters p) {
            overrides.putAll(p.overrides); disabled.addAll(p.disabledTrackTypes); audioLangs = new ArrayList<>(p.preferredAudioLanguages);
            textLangs = new ArrayList<>(p.preferredTextLanguages); maxW = p.maxVideoWidth; maxH = p.maxVideoHeight; minW = p.minVideoWidth;
            minH = p.minVideoHeight; maxBitrate = p.maxVideoBitrate; forceHighest = p.forceHighestSupportedBitrate;
        }
        public Builder addOverride(TrackSelectionOverride o) { overrides.put(o.mediaTrackGroup, o); return this; }
        public Builder setOverrideForType(TrackSelectionOverride o) { clearOverridesOfType(o.getType()); return addOverride(o); }
        public Builder clearOverride(TrackGroup g) { overrides.remove(g); return this; }
        public Builder clearOverrides() { overrides.clear(); return this; }
        public Builder clearOverridesOfType(int type) { overrides.values().removeIf(o -> o.getType() == type); return this; }
        public Builder setTrackTypeDisabled(int type, boolean disabledFlag) { if (disabledFlag) disabled.add(type); else disabled.remove(type); return this; }
        public Builder setPreferredAudioLanguage(String lang) { audioLangs = lang == null ? new ArrayList<>() : new ArrayList<>(List.of(lang)); return this; }
        public Builder setPreferredAudioLanguages(String... langs) { audioLangs = new ArrayList<>(Arrays.asList(langs)); return this; }
        public Builder setPreferredTextLanguage(String lang) { textLangs = lang == null ? new ArrayList<>() : new ArrayList<>(List.of(lang)); return this; }
        public Builder setPreferredTextLanguages(String... langs) { textLangs = new ArrayList<>(Arrays.asList(langs)); return this; }
        public Builder setMaxVideoSize(int w, int h) { maxW = w; maxH = h; return this; }
        public Builder setMinVideoSize(int w, int h) { minW = w; minH = h; return this; }
        public Builder setMaxVideoSizeSd() { return setMaxVideoSize(1279, 719); }
        public Builder clearVideoSizeConstraints() { maxW = Integer.MAX_VALUE; maxH = Integer.MAX_VALUE; minW = 0; minH = 0; return this; }
        public Builder setMaxVideoBitrate(int b) { maxBitrate = b; return this; }
        public Builder setForceHighestSupportedBitrate(boolean b) { forceHighest = b; return this; }
        public Builder setForceLowestBitrate(boolean b) { return this; }
        public Builder setSelectUndeterminedTextLanguage(boolean b) { return this; }
        public Builder setIgnoredTextSelectionFlags(int f) { return this; }
        public Builder setPreferredVideoMimeTypes(String... m) { return this; }
        public Builder setPreferredVideoMimeType(String m) { return this; }
        public Builder setPreferredAudioMimeTypes(String... m) { return this; }
        public Builder setExceedVideoConstraintsIfNecessary(boolean b) { return this; }
        public Builder setExceedRendererCapabilitiesIfNecessary(boolean b) { return this; }
        public Builder setTunnelingEnabled(boolean b) { return this; }
        public Builder setAllowVideoMixedMimeTypeAdaptiveness(boolean b) { return this; }
        public Builder setAllowAudioMixedMimeTypeAdaptiveness(boolean b) { return this; }
        public Builder setAudioOffloadPreferences(Object o) { return this; }
        public Builder setViewportSizeToPhysicalDisplaySize(Object ctx, boolean b) { return this; }
        public Builder setViewportSize(int w, int h, boolean b) { return this; }
        public Builder setMaxAudioChannelCount(int c) { return this; }
        public Builder setAllowInvalidateSelectionsOnRendererCapabilitiesChange(boolean b) { return this; }
        public Builder setAllowVideoNonSeamlessAdaptiveness(boolean b) { return this; }
        public Builder setAllowAudioMixedChannelCountAdaptiveness(boolean b) { return this; }
        public Builder setAllowAudioMixedSampleRateAdaptiveness(boolean b) { return this; }
        public Builder setAllowMultipleAdaptiveSelections(boolean b) { return this; }
        public TrackSelectionParameters build() { return new TrackSelectionParameters(this); }
    }
}
