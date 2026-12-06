package androidx.media3.exoplayer.trackselection;

import androidx.media3.common.TrackSelectionParameters;

public class DefaultTrackSelector {
    private TrackSelectionParameters parameters = TrackSelectionParameters.DEFAULT_WITHOUT_CONTEXT;
    public DefaultTrackSelector() {}
    public DefaultTrackSelector(Object context) {}
    public TrackSelectionParameters getParameters() { return parameters; }
    public void setParameters(TrackSelectionParameters p) { parameters = p; }
    public void setParameters(TrackSelectionParameters.Builder b) { parameters = b.build(); }
    public TrackSelectionParameters.Builder buildUponParameters() { return parameters.buildUpon(); }
}
