package androidx.media3.common.util;

public final class ParsableByteArray {
    private byte[] data; private int position; private int limit;
    public ParsableByteArray() { data = new byte[0]; }
    public ParsableByteArray(int limit) { data = new byte[limit]; this.limit = limit; }
    public ParsableByteArray(byte[] data) { this.data = data; limit = data.length; }
    public ParsableByteArray(byte[] data, int limit) { this.data = data; this.limit = limit; }
    public byte[] getData() { return data; }
    public int getPosition() { return position; }
    public int limit() { return limit; }
    public int bytesLeft() { return limit - position; }
    public void setPosition(int p) { position = p; }
    public void skipBytes(int n) { position += n; }
    public void reset(byte[] d) { data = d; limit = d.length; position = 0; }
    public void reset(int l) { if (data.length < l) data = new byte[l]; limit = l; position = 0; }
    public void readBytes(byte[] buffer, int offset, int length) { System.arraycopy(data, position, buffer, offset, length); position += length; }
    public int readUnsignedByte() { return data[position++] & 0xFF; }
    public int readInt() { return (readUnsignedByte() << 24) | (readUnsignedByte() << 16) | (readUnsignedByte() << 8) | readUnsignedByte(); }
}
