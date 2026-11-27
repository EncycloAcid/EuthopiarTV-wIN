package com.euthopiar.ui.player

import android.app.Application
import androidx.media3.common.C
import androidx.media3.common.Format
import androidx.media3.common.TrackGroup
import androidx.media3.common.Tracks
import com.euthopiar.core.model.MediaType
import com.euthopiar.core.model.StreamContainer
import com.euthopiar.core.model.StreamSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class AdaptiveStreamQualitySelectionTest {

    private lateinit var application: Application
    private lateinit var viewModel: PlayerViewModel

    @Before
    fun setUp() {
        application = RuntimeEnvironment.getApplication()
        viewModel = PlayerViewModel(application)
    }

    @Test
    fun testResolveTrackHeight_fromExplicitHeight() {
        val format = Format.Builder()
            .setHeight(1080)
            .setWidth(1920)
            .build()
        val resolved = viewModel.resolveTrackHeight(format, 0)
        assertEquals(1080, resolved)
    }

    @Test
    fun testResolveTrackHeight_fromStandardWidthsWhenHeightMissing() {
        val w4k = Format.Builder().setWidth(3840).build()
        assertEquals(2160, viewModel.resolveTrackHeight(w4k, 0))

        val w2k = Format.Builder().setWidth(2560).build()
        assertEquals(1440, viewModel.resolveTrackHeight(w2k, 0))

        val wFhd = Format.Builder().setWidth(1920).build()
        assertEquals(1080, viewModel.resolveTrackHeight(wFhd, 0))

        val wHd = Format.Builder().setWidth(1280).build()
        assertEquals(720, viewModel.resolveTrackHeight(wHd, 0))

        val wSd = Format.Builder().setWidth(854).build()
        assertEquals(480, viewModel.resolveTrackHeight(wSd, 0))
    }

    @Test
    fun testResolveTrackHeight_fromLabelOrId() {
        val formatWithLabel = Format.Builder()
            .setLabel("1080p High Bitrate")
            .build()
        assertEquals(1080, viewModel.resolveTrackHeight(formatWithLabel, 0))

        val formatWithId = Format.Builder()
            .setId("stream_720p")
            .build()
        assertEquals(720, viewModel.resolveTrackHeight(formatWithId, 0))
    }

    @Test
    fun testSelectServer_resetsSelectedQualityToAuto() {
        val targetQuality = VideoQualityOption(
            id = "video_0_2",
            label = "1080p (5.0 Mbps)",
            height = 1080,
            bitrate = 5_000_000,
            groupIndex = 0,
            trackIndex = 2
        )
        viewModel.selectQuality(targetQuality)
        assertEquals("video_0_2", viewModel.uiState.value.selectedQuality.id)

        val newServer = ServerSourceOption(
            id = "srv_2",
            serverName = "Server 2",
            resolutionLabel = "1080p",
            streamSource = com.euthopiar.core.model.StreamSource(url = "https://cdn.example.com/stream2.m3u8")
        )
        viewModel.selectServer(newServer, isUserExplicit = true)

        // Verifies selectedQuality was reset to Auto on server switch
        assertTrue(viewModel.uiState.value.selectedQuality.isAuto)
        assertEquals("auto", viewModel.uiState.value.selectedQuality.id)
    }

    @Test
    fun testSingleResolutionHls_displaysConcreteResolutionInsteadOfAutoAdaptive() {
        val hlsSingle = ServerSourceOption(
            id = "hls_single_720",
            serverName = "VidSrc › Mirror A",
            resolutionLabel = "720p",
            streamSource = StreamSource(
                url = "https://cdn.example.com/single/index.m3u8",
                serverName = "VidSrc › Mirror A",
                resolutionLabel = "720p",
                isM3u8 = true,
                container = StreamContainer.HLS,
                isAdaptive = false
            )
        )
        viewModel.selectServer(hlsSingle, isUserExplicit = false)

        val singleTrack = Tracks(
            listOf(
                Tracks.Group(
                    TrackGroup("v", Format.Builder().setSampleMimeType("video/mp4").setWidth(1280).setHeight(720).build()),
                    false,
                    intArrayOf(C.FORMAT_HANDLED),
                    booleanArrayOf(true)
                )
            )
        )
        viewModel.rebuildUnifiedQualityOptions(singleTrack)

        val selected = viewModel.uiState.value.selectedQuality
        assertEquals("720p (HD)", selected.label)
        assertEquals(720, selected.height)
        assertEquals("720p HD", resolveQualityFullTitle(selected).second)
        assertEquals("720p", resolveQualityIconAndLabel(selected).second)
        assertFalse(viewModel.uiState.value.availableQualities.any { it.label == "Auto (Adaptive)" })
    }

    @Test
    fun testMultiResolutionHls_displaysAutoAdaptiveAndVariantOptions() {
        val hlsMulti = ServerSourceOption(
            id = "hls_multi",
            serverName = "StreamX › Master",
            resolutionLabel = "Auto",
            streamSource = StreamSource(
                url = "https://cdn.example.com/multi/master.m3u8",
                serverName = "StreamX › Master",
                resolutionLabel = "Auto",
                isM3u8 = true,
                container = StreamContainer.HLS,
                isAdaptive = true
            )
        )
        viewModel.selectServer(hlsMulti, isUserExplicit = false)

        val multiTracks = Tracks(
            listOf(
                Tracks.Group(
                    TrackGroup(
                        "v",
                        Format.Builder().setSampleMimeType("video/mp4").setWidth(3840).setHeight(2160).setPeakBitrate(12_000_000).build(),
                        Format.Builder().setSampleMimeType("video/mp4").setWidth(1920).setHeight(1080).setPeakBitrate(5_000_000).build()
                    ),
                    false,
                    intArrayOf(C.FORMAT_HANDLED, C.FORMAT_HANDLED),
                    booleanArrayOf(true, false)
                )
            )
        )
        viewModel.rebuildUnifiedQualityOptions(multiTracks)

        val qualities = viewModel.uiState.value.availableQualities
        assertTrue(qualities.any { it.label == "Auto (Adaptive)" && it.isAuto })
        assertTrue(qualities.any { it.height == 2160 })
        assertTrue(qualities.any { it.height == 1080 })
        assertEquals("Auto (Adaptive)", resolveQualityFullTitle(viewModel.uiState.value.selectedQuality).second)
    }

    @Test
    fun testResolveTrackHeight_offMainThreadDoesNotThrowIllegalStateException() = runBlocking(Dispatchers.IO) {
        val format = Format.Builder().setHeight(1080).setWidth(1920).build()
        val height = viewModel.resolveTrackHeight(format, 0)
        assertEquals(1080, height)
    }

    @Test
    fun testCreateServerSourceOption_prefersStructuredMetadataAndScansDescription() {
        val structuredSource = StreamSource(
            url = "https://cdn.example.com/movie.mkv",
            serverName = "HubCloud › Pixel",
            resolutionLabel = "1080p FHD",
            container = StreamContainer.MKV,
            description = "English Hindi Multi · 10bit · 6.5 GB",
            primaryServer = "HubCloud",
            subServer = "Pixel",
            streamType = "Direct",
            isAdaptive = false,
            hdrType = "HDR10+",
            codec = "HEVC",
            audioFormat = "Dolby Atmos",
            sourceType = "BluRay",
            tags = listOf("10bit", "IMAX")
        )
        val option = PlayerStreamHelpers.createServerSourceOption(
            s = structuredSource,
            sIndex = 1,
            originalLanguage = "en",
            mediaType = MediaType.MOVIE,
            hasDebrid = false
        )

        assertEquals("HubCloud", option.primaryServer)
        assertEquals("Pixel", option.subServer)
        assertEquals("Direct MKV", option.streamTypeBadge)
        assertEquals("HDR10+", option.hdrType)
        assertEquals("HEVC", option.codec)
        assertEquals("Dolby Atmos", option.audioFormat)
        assertEquals("BluRay", option.sourceType)
        assertEquals(listOf("10bit", "IMAX"), option.technicalTags)
        assertEquals("[MULTI]", option.languageBadge)
        assertEquals("6.5 GB", option.size)
        assertEquals("HubCloud › Pixel", formatTvServerPrimaryTitle(option))
    }
}
