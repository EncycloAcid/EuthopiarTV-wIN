package androidx.media3.extractor;

import androidx.media3.extractor.mkv.MatroskaExtractor;
import androidx.media3.extractor.mp4.FragmentedMp4Extractor;
import androidx.media3.extractor.ts.TsExtractor;

public final class DefaultExtractorsFactory implements ExtractorsFactory {
    private int tsFlags, mkvFlags, mp4Flags, fmp4Flags;
    public DefaultExtractorsFactory setConstantBitrateSeekingEnabled(boolean b) { return this; }
    public DefaultExtractorsFactory setConstantBitrateSeekingAlwaysEnabled(boolean b) { return this; }
    public DefaultExtractorsFactory setTsExtractorFlags(int f) { tsFlags = f; return this; }
    public DefaultExtractorsFactory setTsExtractorMode(int m) { return this; }
    public DefaultExtractorsFactory setTsExtractorTimestampSearchBytes(int n) { return this; }
    public DefaultExtractorsFactory setMatroskaExtractorFlags(int f) { mkvFlags = f; return this; }
    public DefaultExtractorsFactory setMp4ExtractorFlags(int f) { mp4Flags = f; return this; }
    public DefaultExtractorsFactory setFragmentedMp4ExtractorFlags(int f) { fmp4Flags = f; return this; }
    public DefaultExtractorsFactory setMp3ExtractorFlags(int f) { return this; }
    public DefaultExtractorsFactory setAdtsExtractorFlags(int f) { return this; }
    public DefaultExtractorsFactory setTextTrackTranscodingEnabled(boolean b) { return this; }
    public DefaultExtractorsFactory setJpegExtractorFlags(int f) { return this; }
    @Override public synchronized Extractor[] createExtractors() {
        return new Extractor[] { new MatroskaExtractor(mkvFlags), new FragmentedMp4Extractor(fmp4Flags), new TsExtractor(tsFlags) };
    }
}
