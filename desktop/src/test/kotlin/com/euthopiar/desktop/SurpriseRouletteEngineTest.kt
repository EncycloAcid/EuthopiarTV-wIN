package com.euthopiar.desktop

import com.euthopiar.core.model.CatalogRow
import com.euthopiar.core.model.MediaItem
import com.euthopiar.core.model.MediaType
import com.euthopiar.ui.home.SurpriseMood
import com.euthopiar.ui.home.SurpriseRouletteEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class SurpriseRouletteEngineTest {

    private fun sampleItem(
        id: String,
        title: String,
        type: MediaType = MediaType.MOVIE,
        rating: String? = null,
        genres: List<String> = emptyList()
    ) = MediaItem(
        id = id,
        title = title,
        url = "https://example.com/$id",
        posterUrl = "https://example.com/$id.jpg",
        type = type,
        rating = rating,
        genres = genres
    )

    @Test
    fun filtersByMoodAndRowTitleHints() {
        val dune = sampleItem("dune", "Dune: Part Two", rating = "8.6", genres = listOf("Sci-Fi", "Adventure"))
        val se7en = sampleItem("se7en", "Se7en", rating = "8.6", genres = listOf("Crime", "Thriller"))
        val barbie = sampleItem("barbie", "Barbie", rating = "6.9", genres = listOf("Comedy"))
        val matrix = sampleItem("matrix", "The Matrix", rating = "8.7") // genre inferred from row title
        val arcane = sampleItem("arcane", "Arcane", type = MediaType.TV_SERIES, rating = "9.0", genres = listOf("Animation", "Action"))

        val rows = listOf(
            CatalogRow(title = "Sci-Fi Classics", items = listOf(matrix)),
            CatalogRow(title = "Popular Movies", items = listOf(dune, se7en, barbie)),
            CatalogRow(title = "Trending Series", items = listOf(arcane))
        )

        val sciFi = SurpriseRouletteEngine.buildCandidates(SurpriseMood.SCI_FI, emptyList(), emptyList(), emptyList(), rows)
        assertEquals(setOf("dune", "matrix"), sciFi.map { it.id }.toSet())

        val thrills = SurpriseRouletteEngine.buildCandidates(SurpriseMood.LATE_NIGHT, emptyList(), emptyList(), emptyList(), rows)
        assertEquals(listOf("se7en"), thrills.map { it.id })

        val topRated = SurpriseRouletteEngine.buildCandidates(SurpriseMood.HIGH_RATED, emptyList(), emptyList(), emptyList(), rows)
        assertTrue(topRated.none { it.id == "barbie" })
        assertTrue(topRated.any { it.id == "arcane" })

        val watchlistOnly = SurpriseRouletteEngine.buildCandidates(SurpriseMood.WATCHLIST, listOf(barbie), listOf(dune), emptyList(), rows)
        assertEquals(listOf("barbie"), watchlistOnly.map { it.id })

        val seriesOnly = SurpriseRouletteEngine.buildCandidates(SurpriseMood.SERIES_ONLY, emptyList(), emptyList(), emptyList(), rows)
        assertEquals(listOf("arcane"), seriesOnly.map { it.id })
    }

    @Test
    fun avoidsRecentWinnersAndPlacesWinnerAtTargetSlot() {
        val pool = (1..8).map { sampleItem("m$it", "Movie $it") }
        val rng = Random(42)

        val recent = listOf("m1", "m2", "m3", "m4", "m5", "m6", "m7")
        val picked = SurpriseRouletteEngine.pickNextWinner(pool, recent, rng)
        assertNotNull(picked)
        assertEquals("m8", picked!!.id)

        val reel = SurpriseRouletteEngine.buildReelSequence(pool, picked, totalSlots = 24, winnerSlotIndex = 20, random = rng)
        assertEquals(24, reel.size)
        assertEquals("m8", reel[20].id)
        for (i in 1 until reel.size) {
            assertNotEquals("Adjacent posters should not duplicate", reel[i - 1].id, reel[i].id)
        }
    }
}
