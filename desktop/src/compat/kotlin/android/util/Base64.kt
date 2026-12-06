package android.util

object Base64 {
    const val DEFAULT = 0; const val NO_PADDING = 1; const val NO_WRAP = 2; const val CRLF = 4; const val URL_SAFE = 8; const val NO_CLOSE = 16

    @JvmStatic fun encodeToString(input: ByteArray, flags: Int): String = String(encode(input, flags), Charsets.US_ASCII)
    @JvmStatic fun encodeToString(input: ByteArray, offset: Int, len: Int, flags: Int): String = encodeToString(input.copyOfRange(offset, offset + len), flags)
    @JvmStatic fun encode(input: ByteArray, flags: Int): ByteArray {
        var enc = if (flags and URL_SAFE != 0) java.util.Base64.getUrlEncoder() else java.util.Base64.getEncoder()
        if (flags and NO_PADDING != 0) enc = enc.withoutPadding()
        val raw = enc.encodeToString(input)
        val out = if (flags and NO_WRAP != 0) raw else raw.chunked(76).joinToString(if (flags and CRLF != 0) "\r\n" else "\n", postfix = if (raw.isEmpty()) "" else "\n")
        return out.toByteArray(Charsets.US_ASCII)
    }
    @JvmStatic fun decode(str: String, flags: Int): ByteArray {
        val clean = str.filterNot { it.isWhitespace() }
        val urlSafe = flags and URL_SAFE != 0 || clean.contains('-') || clean.contains('_')
        val normalized = clean.trimEnd('=')
        val padded = normalized + "=".repeat((4 - normalized.length % 4) % 4)
        return try {
            (if (urlSafe) java.util.Base64.getUrlDecoder() else java.util.Base64.getDecoder()).decode(padded)
        } catch (e: IllegalArgumentException) {
            java.util.Base64.getMimeDecoder().decode(padded)
        }
    }
    @JvmStatic fun decode(input: ByteArray, flags: Int): ByteArray = decode(String(input, Charsets.US_ASCII), flags)
}
