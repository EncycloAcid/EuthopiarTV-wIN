package com.euthopiar.ui.player

/**
 * Maps the "Default stream quality" preference ("Auto", "1080p", "720p", "480p", ...)
 * to a target vertical resolution, defaulting "Auto" to 1080 to match auto-play scoring.
 */
fun qualityPreferenceHeight(pref: String): Int = when {
    pref.contains("4K", ignoreCase = true) || pref.contains("2160", ignoreCase = true) -> 2160
    pref.contains("1440", ignoreCase = true) || pref.contains("2K", ignoreCase = true) -> 1440
    pref.contains("720", ignoreCase = true) -> 720
    pref.contains("480", ignoreCase = true) -> 480
    pref.contains("360", ignoreCase = true) -> 360
    else -> 1080
}

/**
 * Explicit target height from "Default stream quality", or null when set to "Auto".
 */
fun explicitQualityPreferenceHeight(pref: String): Int? =
    if (pref.isBlank() || pref.equals("Auto", ignoreCase = true)) null else qualityPreferenceHeight(pref)

private val RESOLUTION_BRAND_NOISE_REGEX =
    Regex("""(?i)\b(?:4khdhub|ds4k|4k\s*remaster(?:ed)?|hdr10\+?|hdr|hdrip|hdts|hdtv|hdtc|hdcam)\b""")

private fun heightToBadge(height: Int): String? = when {
    height >= 2160 -> "4K"
    height >= 1440 -> "1440p"
    height >= 1080 -> "1080p"
    height >= 720 -> "720p"
    height in 1..719 -> "${height}p"
    else -> null
}

/**
 * Boundary-safe resolution parser that treats underscores as word separators and strips
 * noisy host/codec/size tokens such as "4KHDHub", "DS4K", "HDR", "HDRip", "1440MB", and "2kbps".
 */
internal fun parseResolutionHeightFromMeta(label: String): Int {
    if (label.isBlank()) return 0
    val cleaned = label
        .replace('_', ' ')
        .replace(Regex("""(?i)\b4k(?=hdr(?:10\+?)?\b)"""), "4k ")
        .replace(RESOLUTION_BRAND_NOISE_REGEX, " ")
        .lowercase(java.util.Locale.US)
    return when {
        Regex("""\b2160p?\b(?!\s*(?:mb|gb|kb|kbps|mbps|hz|fps))""").containsMatchIn(cleaned) ||
            Regex("""\b(?:4k|uhd)\b""").containsMatchIn(cleaned) -> 2160
        Regex("""\b1440p?\b(?!\s*(?:mb|gb|kb|kbps|mbps|hz|fps))""").containsMatchIn(cleaned) ||
            Regex("""\b(?:2k|qhd)\b(?!\s*(?:mb|gb|kb|kbps|mbps|hz|fps))""").containsMatchIn(cleaned) -> 1440
        Regex("""\b1080p?\b(?!\s*(?:mb|gb|kb|kbps|mbps|hz|fps))""").containsMatchIn(cleaned) ||
            Regex("""\bfhd\b""").containsMatchIn(cleaned) -> 1080
        Regex("""\b720p?\b(?!\s*(?:mb|gb|kb|kbps|mbps|hz|fps))""").containsMatchIn(cleaned) ||
            Regex("""\bhd\b""").containsMatchIn(cleaned) -> 720
        Regex("""\b480p?\b(?!\s*(?:mb|gb|kb|kbps|mbps|hz|fps))""").containsMatchIn(cleaned) ||
            Regex("""\bsd\b""").containsMatchIn(cleaned) -> 480
        Regex("""\b360p?\b(?!\s*(?:mb|gb|kb|kbps|mbps|hz|fps))""").containsMatchIn(cleaned) -> 360
        else -> Regex("""\b(\d{3,4})p\b""").find(cleaned)?.groupValues?.get(1)?.toIntOrNull() ?: 0
    }
}

/**
 * Resolves a stream's vertical height using boundary-safe metadata parsing across
 * explicit quality and stream/server names.
 */
internal fun streamHeightFromMetadata(
    quality: String?,
    fallbackName: String? = null,
    fallbackTitle: String? = null
): Int {
    val explicit = quality?.let(::parseResolutionHeightFromMeta)?.takeIf { it > 0 }
    if (explicit != null) return explicit
    val combinedFallback = listOfNotNull(fallbackName, fallbackTitle, quality)
        .filter { it.isNotBlank() }
        .joinToString(" ")
    return parseResolutionHeightFromMeta(combinedFallback)
}

/**
 * Strictly prioritizes decoded ExoPlayer video frame dimensions (with CinemaScope-aware
 * width thresholds), falling back to selected quality height and noise-stripped metadata.
 */
internal fun resolveAccurateResolutionBadge(
    decodedWidth: Int,
    decodedHeight: Int,
    selectedQualityHeight: Int = 0,
    fallbackMeta: String = ""
): String? {
    // 1. Actual decoded frame dimensions (CinemaScope-aware width thresholds)
    if (decodedHeight > 0 || decodedWidth > 0) {
        return when {
            decodedHeight >= 2100 || decodedWidth >= 3800 -> "4K"
            decodedHeight >= 1400 || decodedWidth >= 2500 -> "1440p"
            decodedHeight >= 1000 || decodedWidth >= 1900 -> "1080p"
            decodedHeight >= 680 || decodedWidth >= 1200 -> "720p"
            decodedHeight in 1..679 -> "${decodedHeight}p"
            else -> null
        }
    }
    // 2. Explicitly selected quality height
    if (selectedQualityHeight > 0) {
        return heightToBadge(selectedQualityHeight)
    }
    // 3. Brand-stripped word-boundary fallback (ignores "4KHDHub", "1440MB", "2kbps", etc.)
    return heightToBadge(parseResolutionHeightFromMeta(fallbackMeta))
}
