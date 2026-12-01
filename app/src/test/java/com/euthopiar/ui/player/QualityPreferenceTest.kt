package com.euthopiar.ui.player

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class QualityPreferenceTest {

    @Test
    fun qualityPreferenceHeight_mapsAllSupportedResolutions() {
        assertEquals(360, qualityPreferenceHeight("360p"))
        assertEquals(480, qualityPreferenceHeight("480p"))
        assertEquals(720, qualityPreferenceHeight("720p"))
        assertEquals(1080, qualityPreferenceHeight("1080p"))
        assertEquals(1440, qualityPreferenceHeight("1440p"))
        assertEquals(1440, qualityPreferenceHeight("2K"))
        assertEquals(2160, qualityPreferenceHeight("4K"))
        assertEquals(2160, qualityPreferenceHeight("2160p"))
        assertEquals(1080, qualityPreferenceHeight("Auto"))

        assertNull(explicitQualityPreferenceHeight("Auto"))
        assertNull(explicitQualityPreferenceHeight(""))
        assertEquals(480, explicitQualityPreferenceHeight("480p"))
    }

    @Test
    fun streamHeightFromMetadata_respectsExplicitNumbersOverNoiseTags() {
        assertEquals(480, streamHeightFromMetadata("480p HDTV"))
        assertEquals(480, streamHeightFromMetadata("480p HDRip"))
        assertEquals(480, streamHeightFromMetadata("480p HDR"))
        assertEquals(480, streamHeightFromMetadata("HDR", fallbackName = "Show.S01E01.480p.WEB"))
        assertEquals(1080, streamHeightFromMetadata("1080p SDR"))
        assertEquals(1080, streamHeightFromMetadata(null, fallbackName = "4KHDHub.1080p.WEB-DL"))
        assertEquals(0, streamHeightFromMetadata(null, fallbackName = "Movie.1440MB.2kbps.AAC"))
        assertEquals(720, streamHeightFromMetadata("HD"))
        assertEquals(480, streamHeightFromMetadata("SD"))
        assertEquals(2160, streamHeightFromMetadata("4K HDR"))
    }
}
