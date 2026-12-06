package androidx.media3.extractor.mp4;

import androidx.media3.extractor.PassiveExtractor;

public class FragmentedMp4Extractor extends PassiveExtractor {
    public static final int FLAG_WORKAROUND_EVERY_VIDEO_FRAME_IS_SYNC_FRAME = 1, FLAG_WORKAROUND_IGNORE_TFDT_BOX = 1 << 1,
        FLAG_ENABLE_EMSG_TRACK = 1 << 2, FLAG_WORKAROUND_IGNORE_EDIT_LISTS = 1 << 4;
    public FragmentedMp4Extractor() {}
    public FragmentedMp4Extractor(int flags) {}
}
