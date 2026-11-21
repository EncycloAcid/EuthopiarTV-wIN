package com.euthopiar.core.util

import com.euthopiar.core.model.CatalogRow
import com.euthopiar.core.model.ContentRegionPreset
import com.euthopiar.core.model.MediaItem
import com.euthopiar.core.model.MediaType
import com.euthopiar.core.network.DohDns
import com.euthopiar.core.repository.ProviderRepository
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class GlobalHomeCatalogCapTest {

    @Test
    fun globalRegionFeeds_areCappedAtFifteenAndCoverKeyCategories() {
        val feeds = TmdbBridge.buildRegionalCoreFeeds(
            preset = ContentRegionPreset.GLOBAL,
            todayStr = "2026-11-13",
            apiKey = TmdbBridge.DEFAULT_API_KEY
        )

        assertEquals(15, TmdbBridge.MAX_GLOBAL_HOME_RAILS)
        assertEquals(15, feeds.size)

        val titles = feeds.map { it.title }
        assertTrue(titles.contains("Trending Today"))
        assertTrue(titles.contains("In Cinemas Now"))
        assertTrue(titles.contains("Popular Movies"))
        assertTrue(titles.contains("Popular TV Shows"))
        assertTrue(titles.contains("Anime Series"))
        assertEquals(15, titles.distinct().size)
    }

    @Test
    fun fetchProgressiveRails_returnsEmptyToKeepGlobalConsistent() = runBlocking {
        val progressive = TmdbBridge.fetchProgressiveRails(
            client = DohDns.metadataClient,
            offset = 0,
            limit = 10
        )
        assertTrue(progressive.isEmpty())
    }

    @Test
    fun capGlobalHomeRows_mergesStremioRowsWithoutExceedingFifteenOrDroppingPinnedCore() {
        val tmdbRows = (1..15).map { idx ->
            CatalogRow(
                title = "TMDB $idx",
                items = listOf(MediaItem(id = "$idx", title = "Title $idx", url = "", posterUrl = null, type = MediaType.MOVIE))
            )
        }
        val stremioRows = (1..6).map { idx ->
            CatalogRow(
                title = "Addon $idx",
                items = listOf(MediaItem(id = "a$idx", title = "Addon Title $idx", url = "", posterUrl = null, type = MediaType.MOVIE))
            )
        }

        val capped = ProviderRepository.capGlobalHomeRows(
            tmdbRows = tmdbRows,
            stremioRows = stremioRows,
            limit = TmdbBridge.MAX_GLOBAL_HOME_RAILS,
            pinnedCount = 5
        )

        assertEquals(15, capped.size)
        // Top 5 curated TMDB rails remain intact
        assertEquals(listOf("TMDB 1", "TMDB 2", "TMDB 3", "TMDB 4", "TMDB 5"), capped.take(5).map { it.title })
        // Stremio addon rails remain represented cleanly inside the 15-rail cap
        assertTrue(capped.any { it.title.startsWith("Addon ") })
        assertTrue(capped.count { it.title.startsWith("Addon ") } <= 6)
    }
}
