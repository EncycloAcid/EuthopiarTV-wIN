package androidx.media3.common;

public final class ColorInfo {
    public final int colorSpace;
    public final int colorRange;
    public final int colorTransfer;
    public ColorInfo(int colorSpace, int colorRange, int colorTransfer) { this.colorSpace = colorSpace; this.colorRange = colorRange; this.colorTransfer = colorTransfer; }
    public boolean isDataSpaceValid() { return true; }
    public static boolean isTransferHdr(ColorInfo c) { return c != null && (c.colorTransfer == C.COLOR_TRANSFER_ST2084 || c.colorTransfer == C.COLOR_TRANSFER_HLG); }
}
