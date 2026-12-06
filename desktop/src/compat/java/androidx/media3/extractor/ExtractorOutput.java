package androidx.media3.extractor;

public interface ExtractorOutput {
    ExtractorOutput PLACEHOLDER = new ExtractorOutput() {
        @Override public TrackOutput track(int id, int type) { return new DiscardingTrackOutput(); }
        @Override public void endTracks() {}
        @Override public void seekMap(SeekMap seekMap) {}
    };
    TrackOutput track(int id, int type);
    void endTracks();
    void seekMap(SeekMap seekMap);
}
