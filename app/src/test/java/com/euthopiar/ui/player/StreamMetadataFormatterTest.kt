package com.euthopiar.ui.player

import com.euthopiar.core.streams.StreamItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class StreamMetadataFormatterTest {

    private val torrentHighSeed = StreamItem(
        name = "Movie.2024.2160p",
        quality = "4K 2160p",
        size = "12.5 GB",
        seeders = 350,
        sourceName = "Torrentio",
        addonName = "Torrentio",
        addonId = "torrentio",
        magnetUrl = "magnet:?xt=urn:btih:hash1"
    )

    private val torrentMediumSeed = StreamItem(
        name = "Movie.2024.1080p",
        quality = "1080p",
        size = "4.5 GB",
        seeders = 150,
        sourceName = "Comet",
        addonName = "Comet",
        addonId = "comet",
        magnetUrl = "magnet:?xt=urn:btih:hash2"
    )

    private val torrentLowSeed = StreamItem(
        name = "Movie.2024.720p",
        quality = "720p",
        size = "1.8 GB",
        seeders = 12,
        sourceName = "MediaFusion",
        addonName = "MediaFusion",
        addonId = "mediafusion",
        magnetUrl = "magnet:?xt=urn:btih:hash3"
    )

    private val torrentPoorSeed = StreamItem(
        name = "Movie.2024.480p",
        quality = "480p",
        size = "700 MB",
        seeders = 3,
        sourceName = "MediaFusion",
        addonName = "MediaFusion",
        addonId = "mediafusion",
        magnetUrl = "magnet:?xt=urn:btih:hash4"
    )

    private val directStream1 = StreamItem(
        name = "Movie.2024.Direct1",
        quality = "1080p",
        size = "2.8 GB",
        sourceName = "4KHDHub",
        addonName = "4KHDHub",
        addonId = "4khdhub",
        url = "https://example.com/stream1.mp4"
    )

    private val directStream2 = StreamItem(
        name = "Movie.2024.Direct2",
        quality = "720p",
        size = "1.2 GB",
        sourceName = "SuperStream",
        addonName = "SuperStream",
        addonId = "superstream",
        url = "https://example.com/stream2.mp4"
    )

    @Test
    fun testRankAndPartition_torrentsAndDirect_correctHeroAndSlotting() {
        val streams = listOf(
            torrentLowSeed,
            directStream1,
            torrentHighSeed,
            torrentPoorSeed,
            torrentMediumSeed,
            directStream2
        )

        val ranked = StreamMetadataFormatter.rankAndPartitionStreams(streams)
        assertEquals(torrentHighSeed, ranked.hero)

        val remaining = ranked.remaining
        assertEquals(5, remaining.size)
        assertEquals(torrentMediumSeed, remaining[0])
        assertEquals(directStream1, remaining[1])
        assertEquals(directStream2, remaining[2])
        assertEquals(torrentLowSeed, remaining[3])
        assertEquals(torrentPoorSeed, remaining[4])
    }

    @Test
    fun testRankAndPartition_onlyDirectSources_picksFirstDirectAsHero() {
        val streams = listOf(directStream1, directStream2)
        val ranked = StreamMetadataFormatter.rankAndPartitionStreams(streams)

        assertEquals(directStream1, ranked.hero)
        assertEquals(listOf(directStream2), ranked.remaining)
    }

    @Test
    fun testRankAndPartition_emptyList() {
        val ranked = StreamMetadataFormatter.rankAndPartitionStreams(emptyList())
        assertNull(ranked.hero)
        assertTrue(ranked.remaining.isEmpty())
    }

    @Test
    fun testHealthTierColors() {
        assertEquals(StreamMetadataFormatter.textPrimary, StreamMetadataFormatter.getHealthTierColor(seeds = 0, isDirect = true))
        assertEquals(StreamMetadataFormatter.textPrimary, StreamMetadataFormatter.getHealthTierColor(seeds = 500, isDirect = true))

        assertEquals(StreamMetadataFormatter.textPrimary, StreamMetadataFormatter.getHealthTierColor(seeds = 100, isDirect = false))
        assertEquals(StreamMetadataFormatter.textPrimary, StreamMetadataFormatter.getHealthTierColor(seeds = 250, isDirect = false))

        assertEquals(StreamMetadataFormatter.textSecondary, StreamMetadataFormatter.getHealthTierColor(seeds = 10, isDirect = false))
        assertEquals(StreamMetadataFormatter.textSecondary, StreamMetadataFormatter.getHealthTierColor(seeds = 99, isDirect = false))

        assertEquals(StreamMetadataFormatter.textMuted, StreamMetadataFormatter.getHealthTierColor(seeds = 9, isDirect = false))
        assertEquals(StreamMetadataFormatter.textMuted, StreamMetadataFormatter.getHealthTierColor(seeds = 0, isDirect = false))
        assertEquals(StreamMetadataFormatter.textMuted, StreamMetadataFormatter.getHealthTierColor(seeds = null, isDirect = false))
    }

    @Test
    fun testParseStreamSize() {
        val p1 = StreamMetadataFormatter.parseStreamSize("11.98 GB")
        assertEquals(11.98, p1.numericValue, 0.001)
        assertEquals("11.98", p1.formattedNumeral)
        assertEquals("GB", p1.unit)

        val p2 = StreamMetadataFormatter.parseStreamSize("~2.0 GB")
        assertEquals(2.0, p2.numericValue, 0.001)
        assertEquals("2.00", p2.formattedNumeral)
        assertEquals("GB", p2.unit)

        val p3 = StreamMetadataFormatter.parseStreamSize("850 MB")
        assertEquals(850.0, p3.numericValue, 0.001)
        assertEquals("850.00", p3.formattedNumeral)
        assertEquals("MB", p3.unit)

        val p4 = StreamMetadataFormatter.parseStreamSize(null, "3.5 GB")
        assertEquals(3.5, p4.numericValue, 0.001)
        assertEquals("3.50", p4.formattedNumeral)
        assertEquals("GB", p4.unit)

        val p5 = StreamMetadataFormatter.parseStreamSize("1,250 MB")
        assertEquals(1250.0, p5.numericValue, 0.001)
        assertEquals("1250.00", p5.formattedNumeral)
        assertEquals("MB", p5.unit)
    }

    @Test
    fun testExtractResolution_uhdAndWordBoundaries() {
        assertEquals("4K 2160p", StreamMetadataFormatter.extractResolution("UHD"))
        assertEquals("4K 2160p", StreamMetadataFormatter.extractResolution("4K UHD"))
        assertEquals("4K 2160p", StreamMetadataFormatter.extractResolution("2160p"))

        assertEquals("1080p", StreamMetadataFormatter.extractResolution("1080p"))
        assertEquals("1080p", StreamMetadataFormatter.extractResolution("FHD"))

        assertEquals("720p", StreamMetadataFormatter.extractResolution("720p"))
        assertEquals("720p", StreamMetadataFormatter.extractResolution("HD"))

        assertNull(StreamMetadataFormatter.extractResolution("HDR"))
        assertEquals("4K 2160p", StreamMetadataFormatter.extractResolution("4KHDR"))
    }

    @Test
    fun testCalculateEstimatedStreamSize() {
        val runtimeMin = 120
        assertEquals("9.00 GB", StreamMetadataFormatter.calculateEstimatedStreamSize(runtimeMin, "4K 2160p"))
        assertEquals("4.40 GB", StreamMetadataFormatter.calculateEstimatedStreamSize(runtimeMin, "1080p"))
        assertEquals("2.40 GB", StreamMetadataFormatter.calculateEstimatedStreamSize(runtimeMin, "720p"))
        assertEquals("1.20 GB", StreamMetadataFormatter.calculateEstimatedStreamSize(runtimeMin, "480p"))

        val shortEpMin = 20
        assertEquals("204 MB", StreamMetadataFormatter.calculateEstimatedStreamSize(shortEpMin, "480p"))
    }

    @Test
    fun testCommonResolutionExtraction() {
        val uniformStreams = listOf(
            torrentHighSeed.copy(quality = "1080p"),
            directStream1.copy(quality = "1080p")
        )
        assertEquals("1080p", StreamMetadataFormatter.parseCommonResolution(uniformStreams))

        val mixedStreams = listOf(
            torrentHighSeed.copy(quality = "4K 2160p"),
            directStream1.copy(quality = "1080p")
        )
        assertNull(StreamMetadataFormatter.parseCommonResolution(mixedStreams))
    }

    @Test
    fun testAccessibilityDescription() {
        val torrentDesc = StreamMetadataFormatter.getStreamAccessibilityDescription(torrentHighSeed, "12.5 GB")
        assertTrue(torrentDesc.contains("4K 2160p"))
        assertTrue(torrentDesc.contains("12.5 gigabytes"))
        assertTrue(torrentDesc.contains("350 seeds"))
        assertTrue(torrentDesc.contains("Torrentio"))

        val directDesc = StreamMetadataFormatter.getStreamAccessibilityDescription(directStream1, "2.8 GB")
        assertTrue(directDesc.contains("1080p"))
        assertTrue(directDesc.contains("2.8 gigabytes"))
        assertTrue(directDesc.contains("direct via 4KHDHub"))
    }

    @Test
    fun testRankAndPartition_equalSeedCountsPreservesAll() {
        val torrent1 = torrentHighSeed.copy(name = "T1", magnetUrl = "magnet:?xt=urn:btih:h1")
        val torrent2 = torrentHighSeed.copy(name = "T2", magnetUrl = "magnet:?xt=urn:btih:h2")
        val ranked = StreamMetadataFormatter.rankAndPartitionStreams(listOf(torrent1, torrent2))
        assertEquals(torrent1, ranked.hero)
        assertEquals(1, ranked.remaining.size)
        assertEquals(torrent2, ranked.remaining[0])
    }

    @Test
    fun testStableStreamKeys_strictlyUniqueAcrossIdenticalStreams() {
        val duplicate1 = torrentHighSeed.copy()
        val duplicate2 = torrentHighSeed.copy()
        val duplicate3 = torrentHighSeed.copy(magnetUrl = null, url = null, name = "Same", title = "Same")
        val duplicate4 = torrentHighSeed.copy(magnetUrl = null, url = null, name = "Same", title = "Same")

        val keyed = listOf(duplicate1, duplicate2, duplicate3, duplicate4).toKeyedStreamItems()
        assertEquals(4, keyed.size)
        assertEquals(4, keyed.map { it.key }.distinct().size)
    }

    @Test
    fun testRankAndPartition_p2pAndDirectCategoryFiltering() {
        val mixedStreams = listOf(torrentHighSeed, directStream1, torrentMediumSeed, directStream2)
        val p2pRanked = StreamMetadataFormatter.rankAndPartitionStreams(mixedStreams.filter { it.isTorrentStream })
        assertEquals(torrentHighSeed, p2pRanked.hero)
        assertEquals(listOf(torrentMediumSeed), p2pRanked.remaining)

        val directRanked = StreamMetadataFormatter.rankAndPartitionStreams(mixedStreams.filter { !it.isTorrentStream })
        assertEquals(directStream1, directRanked.hero)
        assertEquals(listOf(directStream2), directRanked.remaining)
    }
}
