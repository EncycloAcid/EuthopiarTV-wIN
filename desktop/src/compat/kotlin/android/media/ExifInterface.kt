package android.media

import java.io.DataInputStream
import java.io.File

/** Reads the EXIF orientation tag of JPEG files (the only tag the app uses). */
class ExifInterface(path: String) {
    private val orientation: Int = runCatching { readOrientation(File(path)) }.getOrDefault(ORIENTATION_NORMAL)

    fun getAttributeInt(tag: String, defaultValue: Int): Int = if (tag == TAG_ORIENTATION) orientation else defaultValue
    fun getAttribute(tag: String): String? = if (tag == TAG_ORIENTATION) orientation.toString() else null

    private fun readOrientation(f: File): Int = DataInputStream(f.inputStream().buffered()).use { inp ->
        if (inp.readUnsignedShort() != 0xFFD8) return ORIENTATION_NORMAL
        while (true) {
            val marker = inp.readUnsignedShort()
            val len = inp.readUnsignedShort()
            if (marker == 0xFFE1) {
                val data = ByteArray(len - 2); inp.readFully(data)
                if (String(data, 0, 4, Charsets.US_ASCII) != "Exif") return ORIENTATION_NORMAL
                val t = 6
                val le = data[t] == 'I'.code.toByte()
                fun u16(o: Int) = if (le) (data[o].toInt() and 0xFF) or ((data[o + 1].toInt() and 0xFF) shl 8) else ((data[o].toInt() and 0xFF) shl 8) or (data[o + 1].toInt() and 0xFF)
                fun u32(o: Int) = if (le) u16(o) or (u16(o + 2) shl 16) else (u16(o) shl 16) or u16(o + 2)
                val ifd = t + u32(t + 4)
                val n = u16(ifd)
                for (i in 0 until n) {
                    val e = ifd + 2 + i * 12
                    if (u16(e) == 0x0112) return u16(e + 8)
                }
                return ORIENTATION_NORMAL
            }
            if (marker == 0xFFDA || (marker and 0xFF00) != 0xFF00) return ORIENTATION_NORMAL
            inp.skipBytes(len - 2)
        }
        @Suppress("UNREACHABLE_CODE") ORIENTATION_NORMAL
    }

    companion object {
        const val TAG_ORIENTATION = "Orientation"
        const val ORIENTATION_UNDEFINED = 0; const val ORIENTATION_NORMAL = 1; const val ORIENTATION_FLIP_HORIZONTAL = 2
        const val ORIENTATION_ROTATE_180 = 3; const val ORIENTATION_FLIP_VERTICAL = 4; const val ORIENTATION_TRANSPOSE = 5
        const val ORIENTATION_ROTATE_90 = 6; const val ORIENTATION_TRANSVERSE = 7; const val ORIENTATION_ROTATE_270 = 8
    }
}
