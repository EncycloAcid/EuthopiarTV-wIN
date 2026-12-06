package androidx.media3.extractor.mkv;

import androidx.media3.extractor.PassiveExtractor;

public class MatroskaExtractor extends PassiveExtractor {
    public static final int FLAG_DISABLE_SEEK_FOR_CUES = 1;
    public MatroskaExtractor() {}
    public MatroskaExtractor(int flags) {}
}
