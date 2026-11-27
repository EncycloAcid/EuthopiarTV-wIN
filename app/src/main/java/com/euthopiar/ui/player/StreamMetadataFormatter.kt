package com.euthopiar.ui.player

import androidx.compose.ui.graphics.Color
import com.euthopiar.core.streams.StreamItem
import com.euthopiar.ui.theme.TextPrimary
import java.util.Locale

data class KeyedStreamItem(
    val key: String,
    val stream: StreamItem
)

data class RankedStreams(
    val hero: StreamItem?,
    val remaining: List<StreamItem>
)

data class ParsedStreamSize(
    val numericValue: Double,
    val formattedNumeral: String,
    val unit: String
)

/**
 * Pure stream ranking, resolution parsing, size estimation, and seed-health monochrome tokens
 * used by live playback source sheets and stream metadata formatters.
 */
object StreamMetadataFormatter {
    val textPrimary: Color = TextPrimary
    val textSecondary: Color = Color(0xFF9A9BA8)
    val textMuted: Color = Color(0xFF6B6C78)
    const val DIRECT_SOURCE_SEED_THRESHOLD = 100

    fun getHealthTierColor(seeds: Int?, isDirect: Boolean): Color {
        if (isDirect) return textPrimary
        val count = seeds ?: 0
        return when {
            count >= 100 -> textPrimary
            count >= 10 -> textSecondary
            else -> textMuted
        }
    }

    fun rankAndPartitionStreams(
        streams: List<StreamItem>,
        directSeedThreshold: Int = DIRECT_SOURCE_SEED_THRESHOLD
    ): RankedStreams {
        if (streams.isEmpty()) {
            return RankedStreams(hero = null, remaining = emptyList())
        }

        val torrents = streams.filter { it.isTorrentStream }
        val directs = streams.filter { !it.isTorrentStream }

        val hero: StreamItem
        val remainingPool: List<StreamItem>

        if (torrents.isNotEmpty()) {
            val heroCandidate = torrents.maxByOrNull { it.seeders ?: 0 } ?: torrents.first()
            val heroIndex = torrents.indexOfFirst { it === heroCandidate }.takeIf { it >= 0 } ?: 0
            hero = torrents[heroIndex]
            val remainingTorrents = torrents.filterIndexed { index, _ -> index != heroIndex }
            val (highSeedTorrents, lowerSeedTorrents) = remainingTorrents.partition {
                (it.seeders ?: 0) >= directSeedThreshold
            }
            remainingPool =
                highSeedTorrents.sortedByDescending { it.seeders ?: 0 } +
                    directs +
                    lowerSeedTorrents.sortedByDescending { it.seeders ?: 0 }
        } else {
            hero = directs.first()
            remainingPool = directs.drop(1)
        }

        return RankedStreams(hero = hero, remaining = remainingPool)
    }

    fun extractResolution(quality: String?, fallbackName: String? = null): String? {
        val target = quality?.takeIf { it.isNotBlank() } ?: fallbackName ?: return null
        val upper = target.uppercase(Locale.US)
        return when {
            upper.contains("4K") || upper.contains("2160") || upper.contains("UHD") -> "4K 2160p"
            upper.contains("1440P") || upper.contains("1440") || upper.contains("2K") -> "1440p"
            upper.contains("1080P") || upper.contains("1080") || upper.contains("FHD") -> "1080p"
            upper.contains("720P") || upper.contains("720") || Regex("""\bHD\b""").containsMatchIn(upper) -> "720p"
            upper.contains("480P") || upper.contains("480") || Regex("""\bSD\b""").containsMatchIn(upper) -> "480p"
            upper.contains("360P") || upper.contains("360") -> "360p"
            quality != null && Regex("""\b\d{3,4}[pP]\b""").containsMatchIn(quality) -> quality.trim()
            else -> null
        }
    }

    fun parseRuntimeMinutes(duration: String?): Int {
        if (duration == null) return 120
        val cleaned = duration.lowercase(Locale.US)
        val hours = Regex("""(\d+)\s*h""").find(cleaned)?.groupValues?.get(1)?.toIntOrNull() ?: 0
        val mins = Regex("""(\d+)\s*m""").find(cleaned)?.groupValues?.get(1)?.toIntOrNull() ?: 0
        val total = hours * 60 + mins
        return if (total > 0) total else 120
    }

    fun calculateEstimatedStreamSize(runtimeMin: Int, quality: String?): String {
        val q = quality ?: ""
        val gbPerHour = when {
            q.contains("4K", ignoreCase = true) || q.contains("2160") || q.contains("UHD", ignoreCase = true) -> 4.5
            q.contains("1080") || q.contains("FHD", ignoreCase = true) -> 2.2
            q.contains("720") || q.contains("HD", ignoreCase = true) -> 1.2
            q.contains("480") || q.contains("SD", ignoreCase = true) -> 0.6
            else -> 1.5
        }
        val totalGb = (runtimeMin / 60.0) * gbPerHour
        return if (totalGb >= 1.0) {
            String.format(Locale.US, "%.2f GB", totalGb)
        } else {
            val mb = (totalGb * 1024).toInt()
            "$mb MB"
        }
    }

    fun parseCommonResolution(streams: List<StreamItem>): String? {
        if (streams.isEmpty()) return null
        val resolutions = streams.mapNotNull { extractResolution(it.quality, it.name ?: it.title) }
        return if (resolutions.size == streams.size && resolutions.distinct().size == 1) {
            resolutions.first()
        } else {
            null
        }
    }

    fun parseStreamSize(raw: String?, fallbackEstimate: String = "2.00 GB"): ParsedStreamSize {
        val input = raw?.takeIf { it.isNotBlank() } ?: fallbackEstimate
        val cleaned = input.replace(",", "").trim().removePrefix("~").trim()
        val match = Regex("""([0-9]+(?:\.[0-9]+)?)\s*([a-zA-Z]+)?""").find(cleaned)
        if (match != null) {
            val numeric = match.groupValues[1].toDoubleOrNull() ?: 0.0
            val unitStr = match.groupValues[2].ifEmpty { "GB" }.uppercase(Locale.US)
            return ParsedStreamSize(
                numericValue = numeric,
                formattedNumeral = String.format(Locale.US, "%.2f", numeric),
                unit = unitStr
            )
        }
        return ParsedStreamSize(numericValue = 0.0, formattedNumeral = "0.00", unit = "GB")
    }

    fun getStreamAccessibilityDescription(stream: StreamItem, displaySize: String): String {
        val quality = extractResolution(stream.quality, stream.name)
            ?: stream.quality
            ?: if (stream.isTorrentStream) "Torrent" else "Direct"
        val sizeText = displaySize.replace("GB", "gigabytes", ignoreCase = true)
            .replace("MB", "megabytes", ignoreCase = true)
        val source = stream.sourceName?.takeIf { it.isNotBlank() } ?: stream.addonName

        return if (stream.isTorrentStream) {
            val seeds = stream.seeders ?: 0
            "$quality, $sizeText, $seeds seeds, torrent via $source. Download"
        } else {
            "$quality, $sizeText, direct via $source. Download"
        }
    }

    fun getStableStreamKey(stream: StreamItem, disambiguationIndex: Int = 0): String {
        val rawId = stream.playableDirectUrl
            ?: stream.effectiveMagnetOrHash
            ?: stream.url
            ?: "${stream.name.orEmpty()}_${stream.title.orEmpty()}_${stream.quality.orEmpty()}_${stream.size.orEmpty()}"
        val sanitized = rawId.replace(Regex("""[^a-zA-Z0-9._-]"""), "_").take(120).ifBlank { "stream" }
        val addon = stream.addonId.ifBlank { "unknown" }
        return if (disambiguationIndex == 0) {
            "${addon}_$sanitized"
        } else {
            "${addon}_${sanitized}_$disambiguationIndex"
        }
    }
}

fun List<StreamItem>.toKeyedStreamItems(): List<KeyedStreamItem> {
    val seenCounts = mutableMapOf<String, Int>()
    return map { stream ->
        val rawKey = StreamMetadataFormatter.getStableStreamKey(stream, 0)
        val count = seenCounts.getOrDefault(rawKey, 0)
        seenCounts[rawKey] = count + 1
        val uniqueKey = "row_${if (count == 0) rawKey else "${rawKey}_$count"}"
        KeyedStreamItem(key = uniqueKey, stream = stream)
    }
}
