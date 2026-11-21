package com.euthopiar.ui.library

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.hasTestTag
import com.euthopiar.core.model.MediaType
import com.euthopiar.data.local.PlaybackHistoryEntity
import com.euthopiar.data.repository.Playlist
import com.euthopiar.data.repository.PlaylistItem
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
class TvLibraryScreenTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private fun sampleLibraryItems(): List<LibraryItem> = listOf(
        LibraryItem(
            id = "h1",
            mediaId = "m1",
            title = "Dune: Part Two",
            posterUrl = null,
            backdropUrl = null,
            mediaType = MediaType.MOVIE,
            rating = 8.8,
            year = 2024,
            isWatchlist = true,
            isFavorite = true
        ),
        LibraryItem(
            id = "h2",
            mediaId = "m2",
            title = "Severance",
            episodeTitle = "Hello, Ms. Cobel",
            seasonNumber = 2,
            episodeNumber = 1,
            posterUrl = null,
            backdropUrl = null,
            mediaType = MediaType.TV_SERIES,
            rating = 8.7,
            year = 2025,
            currentPositionMs = 1_200_000L,
            durationMs = 3_000_000L,
            isWatchlist = true,
            isHistory = true,
            status = "WATCHING"
        ),
        LibraryItem(
            id = "h3",
            mediaId = "m3",
            title = "Interstellar",
            posterUrl = null,
            backdropUrl = null,
            mediaType = MediaType.MOVIE,
            rating = 8.7,
            year = 2014,
            isWatchlist = true,
            isCompleted = true,
            status = "COMPLETED"
        )
    )

    private fun sampleContinueEntity(): PlaybackHistoryEntity = PlaybackHistoryEntity(
        id = "cw_1",
        mediaId = "m2",
        title = "Severance",
        episodeTitle = "Hello, Ms. Cobel",
        seasonNumber = 2,
        episodeNumber = 1,
        posterUrl = null,
        backdropUrl = null,
        currentPositionMs = 1_200_000L,
        durationMs = 3_000_000L,
        lastWatchedTimestamp = 1_000L,
        isCompleted = false,
        provider = "tmdb",
        mediaType = MediaType.TV_SERIES.name
    )

    private fun samplePlaylists(): List<Playlist> = listOf(
        Playlist(
            id = "pl_1",
            title = "Sci-Fi Classics",
            items = listOf(
                PlaylistItem(mediaId = "m1", title = "Dune: Part Two", isTvSeries = false, year = 2024)
            ),
            isSystem = false
        )
    )

    @Test
    fun tvLibrary_topNotchOmitsDownloadsAndSwitchesTabsCleanly() {
        var activeTab by mutableStateOf(TvLibraryTab.SAVED)

        composeTestRule.setContent {
            EuthopiarTheme {
                val mood = remember { HeroMoodState() }
                CompositionLocalProvider(LocalHeroMoodState provides mood) {
                    TvLibraryScreenContent(
                        activeTab = activeTab,
                        savedFilter = LibraryFilter.ALL,
                        sortOrder = LibrarySortOrder.RECENTLY_ADDED,
                        items = sampleLibraryItems(),
                        continueWatchingItem = sampleContinueEntity(),
                        playlists = samplePlaylists(),
                        onSelectTab = { activeTab = it },
                        onSelectSavedFilter = {},
                        onSelectSortOrder = {},
                        onResetSavedRefine = {},
                        onMediaClick = { _, _, _ -> },
                        onPlayMedia = { _, _, _, _, _, _, _, _ -> },
                        onToggleFavorite = {},
                        onMarkCompleted = {},
                        onMoveToToBeWatched = {},
                        onRemoveItem = {},
                        onClearHistory = {},
                        onCreatePlaylist = {},
                        onDeletePlaylist = {},
                        onRemoveFromPlaylist = { _, _ -> }
                    )
                }
            }
        }

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("tv_library_top_notch").assertIsDisplayed()
        composeTestRule.onNodeWithTag("tv_library_tab_saved").assertIsDisplayed()
        composeTestRule.onNodeWithTag("tv_library_tab_history").assertIsDisplayed()
        composeTestRule.onNodeWithTag("tv_library_tab_playlists").assertIsDisplayed()
        composeTestRule.onNodeWithText("Downloads").assertDoesNotExist()

        composeTestRule.onNodeWithTag("tv_library_tab_history").performClick()
        composeTestRule.waitForIdle()
        assertEquals(TvLibraryTab.HISTORY, activeTab)

        composeTestRule.onNodeWithTag("tv_library_tab_playlists").performClick()
        composeTestRule.waitForIdle()
        assertEquals(TvLibraryTab.PLAYLISTS, activeTab)
    }

    @Test
    fun tvLibrary_refinePopupAndActiveStrip_dispatchFilterSortAndReset() {
        var filter by mutableStateOf(LibraryFilter.ALL)
        var sort by mutableStateOf(LibrarySortOrder.RECENTLY_ADDED)
        var resetCalls = 0

        composeTestRule.setContent {
            EuthopiarTheme {
                val mood = remember { HeroMoodState() }
                CompositionLocalProvider(LocalHeroMoodState provides mood) {
                    TvLibraryScreenContent(
                        activeTab = TvLibraryTab.SAVED,
                        savedFilter = filter,
                        sortOrder = sort,
                        items = sampleLibraryItems(),
                        continueWatchingItem = null,
                        playlists = emptyList(),
                        onSelectTab = {},
                        onSelectSavedFilter = { filter = it },
                        onSelectSortOrder = { sort = it },
                        onResetSavedRefine = {
                            resetCalls++
                            filter = LibraryFilter.ALL
                            sort = LibrarySortOrder.RECENTLY_ADDED
                        },
                        onMediaClick = { _, _, _ -> },
                        onPlayMedia = { _, _, _, _, _, _, _, _ -> },
                        onToggleFavorite = {},
                        onMarkCompleted = {},
                        onMoveToToBeWatched = {},
                        onRemoveItem = {},
                        onClearHistory = {},
                        onCreatePlaylist = {},
                        onDeletePlaylist = {},
                        onRemoveFromPlaylist = { _, _ -> }
                    )
                }
            }
        }

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("tv_library_active_filters_row").assertDoesNotExist()

        composeTestRule.onNodeWithTag("tv_library_refine_button").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("tv_library_refine_dialog").assertIsDisplayed()

        composeTestRule.onNodeWithTag("tv_library_filter_favorites").performClick()
        composeTestRule.onNodeWithTag("tv_library_sort_title").performClick()
        composeTestRule.waitForIdle()
        assertEquals(LibraryFilter.FAVORITES, filter)
        assertEquals(LibrarySortOrder.TITLE, sort)

        composeTestRule.onNodeWithTag("tv_library_dialog_done").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("tv_library_refine_dialog").assertDoesNotExist()
        composeTestRule.onNodeWithTag("tv_library_active_filter_chip").assertIsDisplayed()
        composeTestRule.onNodeWithTag("tv_library_active_sort_chip").assertIsDisplayed()

        composeTestRule.onNodeWithTag("tv_library_reset_refine").performClick()
        composeTestRule.waitForIdle()
        assertEquals(1, resetCalls)
        assertEquals(LibraryFilter.ALL, filter)
        assertEquals(LibrarySortOrder.RECENTLY_ADDED, sort)
    }

    @Test
    fun tvLibrary_continueCardAndGridQuickActions_triggerCallbacks() {
        var resumedId: String? = null
        var openedId: String? = null
        var toggledFavId: String? = null

        composeTestRule.setContent {
            EuthopiarTheme {
                val mood = remember { HeroMoodState() }
                CompositionLocalProvider(LocalHeroMoodState provides mood) {
                    TvLibraryScreenContent(
                        activeTab = TvLibraryTab.SAVED,
                        savedFilter = LibraryFilter.ALL,
                        sortOrder = LibrarySortOrder.RECENTLY_ADDED,
                        items = sampleLibraryItems(),
                        continueWatchingItem = sampleContinueEntity(),
                        playlists = emptyList(),
                        onSelectTab = {},
                        onSelectSavedFilter = {},
                        onSelectSortOrder = {},
                        onResetSavedRefine = {},
                        onMediaClick = { id, _, _ -> openedId = id },
                        onPlayMedia = { id, _, _, _, _, _, _, _ -> resumedId = id },
                        onToggleFavorite = { toggledFavId = it },
                        onMarkCompleted = {},
                        onMoveToToBeWatched = {},
                        onRemoveItem = {},
                        onClearHistory = {},
                        onCreatePlaylist = {},
                        onDeletePlaylist = {},
                        onRemoveFromPlaylist = { _, _ -> }
                    )
                }
            }
        }

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("tv_library_continue_resume").assertIsDisplayed().performClick()
        assertEquals("m2", resumedId)

        composeTestRule.onNodeWithTag("tv_library_lazy_column")
            .performScrollToNode(hasTestTag("tv_library_card_m1"))
        composeTestRule.onNodeWithTag("tv_library_card_m1").performClick()
        assertEquals("m1", openedId)

        composeTestRule.onNodeWithTag("tv_library_card_m1").performTouchInput { longClick() }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("tv_library_actions_dialog").assertIsDisplayed()
        composeTestRule.onNodeWithTag("tv_library_action_favorite").performClick()
        composeTestRule.waitForIdle()
        assertEquals("m1", toggledFavId)
    }

    @Test
    fun tvLibrary_playlistsTab_opensDetailAndCreatesNewPlaylist() {
        var createdName: String? = null

        composeTestRule.setContent {
            EuthopiarTheme {
                val mood = remember { HeroMoodState() }
                CompositionLocalProvider(LocalHeroMoodState provides mood) {
                    TvLibraryScreenContent(
                        activeTab = TvLibraryTab.PLAYLISTS,
                        savedFilter = LibraryFilter.ALL,
                        sortOrder = LibrarySortOrder.RECENTLY_ADDED,
                        items = emptyList(),
                        continueWatchingItem = null,
                        playlists = samplePlaylists(),
                        onSelectTab = {},
                        onSelectSavedFilter = {},
                        onSelectSortOrder = {},
                        onResetSavedRefine = {},
                        onMediaClick = { _, _, _ -> },
                        onPlayMedia = { _, _, _, _, _, _, _, _ -> },
                        onToggleFavorite = {},
                        onMarkCompleted = {},
                        onMoveToToBeWatched = {},
                        onRemoveItem = {},
                        onClearHistory = {},
                        onCreatePlaylist = { createdName = it },
                        onDeletePlaylist = {},
                        onRemoveFromPlaylist = { _, _ -> }
                    )
                }
            }
        }

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("tv_library_new_playlist_button").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("tv_library_create_playlist_dialog").assertIsDisplayed()

        // Explicit edit pill avoids IME trap until activated
        composeTestRule.onNodeWithTag("tv_library_playlist_name_input").assertDoesNotExist()
        composeTestRule.onNodeWithTag("tv_library_playlist_name_pill").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("tv_library_playlist_name_input").performTextInput("Weekend Watch")
        composeTestRule.onNodeWithTag("tv_library_create_playlist_confirm").performClick()
        composeTestRule.waitForIdle()
        assertEquals("Weekend Watch", createdName)

        // Open playlist detail view
        composeTestRule.onNodeWithTag("tv_library_playlist_pl_1").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("tv_library_playlist_detail").assertIsDisplayed()
        composeTestRule.onNodeWithTag("tv_library_pl_item_m1").assertIsDisplayed()
        assertTrue(true)
    }
}
