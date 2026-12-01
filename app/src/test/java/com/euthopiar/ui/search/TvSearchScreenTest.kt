package com.euthopiar.ui.search

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTouchInput
import com.euthopiar.core.model.MediaItem
import com.euthopiar.core.model.MediaType
import com.euthopiar.ui.theme.EuthopiarTheme
import com.euthopiar.ui.theme.HeroMoodState
import com.euthopiar.ui.theme.LocalHeroMoodState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w960dp-h540dp-land-television-notouch")
class TvSearchScreenTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private fun sampleItems(): List<MediaItem> = listOf(
        MediaItem(
            id = "m1",
            title = "Dune: Part Two",
            url = "",
            posterUrl = null,
            backdropUrl = null,
            type = MediaType.MOVIE,
            year = 2024,
            rating = "8.8",
            genres = listOf("Sci-Fi", "Adventure"),
            description = "Paul Atreides unites with Chani and the Fremen while on a warpath of revenge."
        ),
        MediaItem(
            id = "m2",
            title = "Severance",
            url = "",
            posterUrl = null,
            backdropUrl = null,
            type = MediaType.TV_SERIES,
            year = 2022,
            rating = "8.7",
            genres = listOf("Sci-Fi", "Thriller"),
            description = "Mark leads a team of office workers whose memories have been surgically divided."
        ),
        MediaItem(
            id = "m3",
            title = "Blade Runner 2049",
            url = "",
            posterUrl = null,
            backdropUrl = null,
            type = MediaType.MOVIE,
            year = 2017,
            rating = "8.0",
            genres = listOf("Sci-Fi", "Drama")
        ),
        MediaItem(
            id = "m4",
            title = "Arrival",
            url = "",
            posterUrl = null,
            backdropUrl = null,
            type = MediaType.MOVIE,
            year = 2016,
            rating = "7.9",
            genres = listOf("Sci-Fi", "Mystery")
        )
    )

    @Test
    fun tvSearch_initialFocusLandsOnSearchCapsuleWithoutOpeningIme() {
        val sample = sampleItems()
        composeTestRule.setContent {
            EuthopiarTheme {
                val mood = remember { HeroMoodState() }
                CompositionLocalProvider(LocalHeroMoodState provides mood) {
                    TvSearchScreen(
                        uiState = SearchUiState.Trending(items = sample, isLoading = false),
                        query = "",
                        recentSearches = listOf("Dune", "Batman"),
                        isResultsActive = false,
                        selectedType = null,
                        selectedGenre = null,
                        selectedYear = null,
                        selectedSort = SearchSortOption.BEST_MATCH,
                        cachedTrending = sample,
                        isRefining = false,
                        onQueryChange = {},
                        onSubmitImmediateSearch = {},
                        onClearQuery = {},
                        onBackToSearch = {},
                        onSetTypeFilter = {},
                        onSetGenreFilter = {},
                        onSetYearFilter = {},
                        onSetSort = {},
                        onClearFilters = {},
                        onRemoveRecentSearch = {},
                        onClearRecentSearches = {},
                        onRetrySearch = {},
                        onMediaClick = {},
                        onPlayMedia = {}
                    )
                }
            }
        }

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("tv_search_input_pill")
            .assertIsDisplayed()
            .assertIsFocused()
        composeTestRule.onNodeWithTag("tv_search_text_field").assertDoesNotExist()

        composeTestRule.onNodeWithTag("tv_search_input_pill").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("tv_search_text_field").assertIsDisplayed()
    }

    @Test
    fun tvSearch_filtersPopupAndActiveStrip_dispatchCallbacksCleanly() {
        val sample = sampleItems()
        var selectedType by mutableStateOf<MediaType?>(null)
        var selectedGenre by mutableStateOf<String?>(null)
        var resetCalls = 0

        composeTestRule.setContent {
            EuthopiarTheme {
                val mood = remember { HeroMoodState() }
                CompositionLocalProvider(LocalHeroMoodState provides mood) {
                    TvSearchScreen(
                        uiState = SearchUiState.Trending(items = sample, isLoading = false),
                        query = "",
                        recentSearches = emptyList(),
                        isResultsActive = false,
                        selectedType = selectedType,
                        selectedGenre = selectedGenre,
                        selectedYear = null,
                        selectedSort = SearchSortOption.BEST_MATCH,
                        cachedTrending = sample,
                        isRefining = false,
                        onQueryChange = {},
                        onSubmitImmediateSearch = {},
                        onClearQuery = {},
                        onBackToSearch = {},
                        onSetTypeFilter = { selectedType = it },
                        onSetGenreFilter = { selectedGenre = if (it == "All genres") null else it },
                        onSetYearFilter = {},
                        onSetSort = {},
                        onClearFilters = {
                            resetCalls++
                            selectedType = null
                            selectedGenre = null
                        },
                        onRemoveRecentSearch = {},
                        onClearRecentSearches = {},
                        onRetrySearch = {},
                        onMediaClick = {},
                        onPlayMedia = {}
                    )
                }
            }
        }

        composeTestRule.waitForIdle()
        // Default canvas stays clean: no inline filter rows or active strip until chosen
        composeTestRule.onNodeWithTag("tv_search_active_filters_row").assertDoesNotExist()
        composeTestRule.onNodeWithTag("tv_search_filters_dialog").assertDoesNotExist()

        // Open the Liquid Glass Filters & Sort popup
        composeTestRule.onNodeWithTag("tv_search_filters_button").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("tv_search_filters_dialog").assertIsDisplayed()

        composeTestRule.onNodeWithTag("tv_search_type_movies").performClick()
        composeTestRule.waitForIdle()
        assertEquals(MediaType.MOVIE, selectedType)

        composeTestRule.onNodeWithTag("tv_search_genre_sci-fi").performClick()
        composeTestRule.waitForIdle()
        assertEquals("Sci-Fi", selectedGenre)

        // Close popup via Done and verify whisper-quiet active summary strip + Reset
        composeTestRule.onNodeWithTag("tv_search_dialog_done").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("tv_search_filters_dialog").assertDoesNotExist()
        composeTestRule.onNodeWithTag("tv_search_active_type").assertIsDisplayed()
        composeTestRule.onNodeWithTag("tv_search_active_genre").assertIsDisplayed()

        composeTestRule.onNodeWithTag("tv_search_reset_filters").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()
        assertEquals(1, resetCalls)
        assertEquals(null, selectedType)
        assertEquals(null, selectedGenre)
        composeTestRule.onNodeWithTag("tv_search_active_filters_row").assertDoesNotExist()
    }

    @Test
    fun tvSearch_recentChips_supportClickRemoveAndClearAll() {
        val sample = sampleItems()
        var submittedQuery: String? = null
        var removedQuery: String? = null
        var clearedAll = false

        composeTestRule.setContent {
            EuthopiarTheme {
                val mood = remember { HeroMoodState() }
                CompositionLocalProvider(LocalHeroMoodState provides mood) {
                    TvSearchScreen(
                        uiState = SearchUiState.Trending(items = sample, isLoading = false),
                        query = "",
                        recentSearches = listOf("Dune", "Severance"),
                        isResultsActive = false,
                        selectedType = null,
                        selectedGenre = null,
                        selectedYear = null,
                        selectedSort = SearchSortOption.BEST_MATCH,
                        cachedTrending = sample,
                        isRefining = false,
                        onQueryChange = {},
                        onSubmitImmediateSearch = { submittedQuery = it },
                        onClearQuery = {},
                        onBackToSearch = {},
                        onSetTypeFilter = {},
                        onSetGenreFilter = {},
                        onSetYearFilter = {},
                        onSetSort = {},
                        onClearFilters = {},
                        onRemoveRecentSearch = { removedQuery = it },
                        onClearRecentSearches = { clearedAll = true },
                        onRetrySearch = {},
                        onMediaClick = {},
                        onPlayMedia = {}
                    )
                }
            }
        }

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("tv_search_recent_chip_Dune").assertIsDisplayed().performClick()
        assertEquals("Dune", submittedQuery)

        composeTestRule.onNodeWithTag("tv_search_recent_chip_Dune").performTouchInput { longClick() }
        assertEquals("Dune", removedQuery)

        composeTestRule.onNodeWithTag("tv_search_clear_recents").performClick()
        assertTrue(clearedAll)
    }

    @Test
    fun tvSearch_resultsMode_rendersBestMatchAndThreeColumnGridCallbacks() {
        val results = sampleItems()
        var playedItem: MediaItem? = null
        var clickedItem: MediaItem? = null

        composeTestRule.setContent {
            EuthopiarTheme {
                val mood = remember { HeroMoodState() }
                CompositionLocalProvider(LocalHeroMoodState provides mood) {
                    TvSearchScreen(
                        uiState = SearchUiState.Results(query = "Dune", items = results),
                        query = "Dune",
                        recentSearches = emptyList(),
                        isResultsActive = true,
                        selectedType = null,
                        selectedGenre = null,
                        selectedYear = null,
                        selectedSort = SearchSortOption.BEST_MATCH,
                        cachedTrending = results,
                        isRefining = false,
                        onQueryChange = {},
                        onSubmitImmediateSearch = {},
                        onClearQuery = {},
                        onBackToSearch = {},
                        onSetTypeFilter = {},
                        onSetGenreFilter = {},
                        onSetYearFilter = {},
                        onSetSort = {},
                        onClearFilters = {},
                        onRemoveRecentSearch = {},
                        onClearRecentSearches = {},
                        onRetrySearch = {},
                        onMediaClick = { clickedItem = it },
                        onPlayMedia = { playedItem = it }
                    )
                }
            }
        }

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("tv_search_lazy_column")
            .performScrollToNode(hasTestTag("tv_search_best_match_play"))
        composeTestRule.onNodeWithTag("tv_search_best_match_card").assertIsDisplayed()
        composeTestRule.onNodeWithTag("tv_search_best_match_play").assertIsDisplayed().performClick()
        assertEquals("m1", playedItem?.id)

        composeTestRule.onNodeWithTag("tv_search_best_match_details").assertIsDisplayed().performClick()
        assertEquals("m1", clickedItem?.id)

        composeTestRule.onNodeWithTag("tv_search_lazy_column")
            .performScrollToNode(hasTestTag("tv_search_grid_card_m2"))
        composeTestRule.onNodeWithTag("tv_search_grid_card_m2").assertIsDisplayed().performClick()
        assertEquals("m2", clickedItem?.id)
    }

    @Test
    fun tvSearch_stabilizeResultsFreezesExistingOrderWhileAppendingNewItems() {
        val sample = sampleItems()
        val m1 = sample[0]
        val m2 = sample[1]
        val m3 = sample[2]
        val m4 = sample[3]
        val addonTop = MediaItem(
            id = "addon-1",
            title = "Dune: Part Two (Addon)",
            url = "addon://1",
            posterUrl = null,
            type = MediaType.MOVIE,
            year = 2024,
            provider = "AddonX"
        )

        val (initialOrdered, pinnedKeys) = stabilizeTvSearchResults(
            incoming = listOf(m1, m2, m3),
            pinnedKeys = emptyList(),
            freezeOrder = false
        )
        assertEquals(listOf("m1", "m2", "m3"), initialOrdered.map { it.id })

        // While TV focus is inside results, late secondary items append strictly at bottom
        val (frozenOrdered, nextPinned) = stabilizeTvSearchResults(
            incoming = listOf(addonTop, m2, m1, m3, m4),
            pinnedKeys = pinnedKeys,
            freezeOrder = true
        )
        assertEquals(listOf("m1", "m2", "m3", "addon-1", "m4"), frozenOrdered.map { it.id })

        // Leaving results to top search dock unfreezes and applies full sorted order
        val (refreshedOrdered, _) = stabilizeTvSearchResults(
            incoming = listOf(addonTop, m2, m1, m3, m4),
            pinnedKeys = nextPinned,
            freezeOrder = false
        )
        assertEquals(listOf("addon-1", "m2", "m1", "m3", "m4"), refreshedOrdered.map { it.id })
    }
}
