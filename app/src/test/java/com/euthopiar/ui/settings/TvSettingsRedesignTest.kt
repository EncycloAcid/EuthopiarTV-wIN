package com.euthopiar.ui.settings

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.euthopiar.core.model.MediaItem
import com.euthopiar.core.model.MediaType
import com.euthopiar.tv.companion.QrCodeBitmapGenerator
import com.euthopiar.ui.search.SearchSortOption
import com.euthopiar.ui.search.SearchUiState
import com.euthopiar.ui.search.TvSearchScreen
import com.euthopiar.ui.settings.search.getTvSettingsSearchEntries
import com.euthopiar.ui.settings.search.searchTvSettings
import com.euthopiar.ui.settings.tv.TvSettingsCategory
import com.euthopiar.ui.settings.tv.TvSettingsMasterDetailScreen
import com.euthopiar.ui.theme.EuthopiarTheme
import com.euthopiar.ui.theme.HeroMoodState
import com.euthopiar.ui.theme.LocalHeroMoodState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w960dp-h540dp-land-television-notouch")
class TvSettingsRedesignTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun tvSettingsSearch_prunesMobileOnlySettingsAndMatchesTvKeywords() {
        val allTvEntries = getTvSettingsSearchEntries()
        val ids = allTvEntries.map { it.id }.toSet()

        assertFalse("Long-press card style must be removed on TV", "long_press_style" in ids)
        assertFalse("Wi-Fi only downloads must be removed on TV", "wifi_only_downloads" in ids)
        assertFalse("Download directory must be removed on TV", "download_directory" in ids)

        assertTrue(searchTvSettings("4K").any { it.id == "stream_quality" })
        assertTrue(searchTvSettings("D-pad").any { it.id == "seek_interval" })
        assertTrue(searchTvSettings("OLED").any { it.id == "amoled_black" })
        assertTrue(searchTvSettings("QR").any { it.id == "phone_companion_qr" })
        assertTrue(searchTvSettings("Trakt").any { it.id == "trakt" })
        assertTrue(searchTvSettings("Simkl").any { it.id == "simkl" })
    }

    @Test
    fun qrCodeBitmapGenerator_createsSquareBitmapForPortalUrl() {
        val qr = QrCodeBitmapGenerator.generate("http://192.168.1.40:8765/?token=abc&section=plugins", sizePx = 256)
        assertNotNull(qr)
        assertEquals(256, qr!!.width)
        assertEquals(256, qr.height)
    }

    @Test
    fun tvSettingsMasterDetail_rendersCategoriesAndPrunesMobileOnlyControls() {
        composeTestRule.setContent {
            EuthopiarTheme {
                val mood = remember { HeroMoodState() }
                CompositionLocalProvider(LocalHeroMoodState provides mood) {
                    TvSettingsMasterDetailScreen(
                        initialCategory = TvSettingsCategory.PLAYBACK,
                        isEmbeddedInTab = true
                    )
                }
            }
        }

        composeTestRule.onNodeWithTag("tv_settings_master_detail").assertIsDisplayed()
        composeTestRule.onNodeWithTag("tv_settings_profile_card").assertIsDisplayed()
        composeTestRule.onNodeWithTag("tv_settings_search_tab").assertIsDisplayed()
        composeTestRule.onNodeWithTag("tv_settings_phone_qr_shortcut").performScrollTo().assertIsDisplayed()

        // Switch to Appearance -> OLED Pure Black present, mobile Long-press card style absent
        composeTestRule.onNodeWithTag("tv_settings_cat_appearance").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("OLED Pure Black").performScrollTo().assertIsDisplayed()
        assertEquals(0, composeTestRule.onAllNodesWithText("Long-press", substring = true).fetchSemanticsNodes().size)

        // Switch to Storage -> mobile Wi-Fi downloads / Download directory absent
        composeTestRule.onNodeWithTag("tv_settings_cat_storage").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        assertEquals(0, composeTestRule.onAllNodesWithText("Download over Wi-Fi", substring = true).fetchSemanticsNodes().size)
        assertEquals(0, composeTestRule.onAllNodesWithText("Download directory", substring = true).fetchSemanticsNodes().size)

        // Switch to Search Settings -> TV search trigger displayed
        composeTestRule.onNodeWithTag("tv_settings_search_tab").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("tv_settings_search_trigger").assertIsDisplayed()
    }

    @Test
    fun tvSearchScreen_displaysPhoneKeyboardQrButtonInTopNotch() {
        val sample = listOf(
            MediaItem(
                id = "m1",
                title = "Dune: Part Two",
                url = "",
                posterUrl = null,
                backdropUrl = null,
                type = MediaType.MOVIE,
                year = 2024,
                rating = "8.8"
            )
        )
        composeTestRule.setContent {
            EuthopiarTheme {
                val mood = remember { HeroMoodState() }
                CompositionLocalProvider(LocalHeroMoodState provides mood) {
                    TvSearchScreen(
                        uiState = SearchUiState.Trending(items = sample, isLoading = false),
                        query = "",
                        recentSearches = emptyList(),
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

        composeTestRule.onNodeWithTag("tv_search_input_pill").assertIsDisplayed()
        composeTestRule.onNodeWithTag("tv_search_voice_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("tv_search_phone_qr_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("tv_search_filters_button").assertIsDisplayed()
    }

    @Test
    fun tvSettings_phoneCompanionCategory_rendersPairingPinAndMatchesSearch() {
        assertTrue(searchTvSettings("handoff").any { it.id == "phone_ecosystem_companion" })

        composeTestRule.setContent {
            EuthopiarTheme {
                val mood = remember { HeroMoodState() }
                CompositionLocalProvider(LocalHeroMoodState provides mood) {
                    TvSettingsMasterDetailScreen(
                        initialCategory = TvSettingsCategory.PHONE_COMPANION,
                        isEmbeddedInTab = true
                    )
                }
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("Phone Companion Mode").assertIsDisplayed()
        composeTestRule.onNodeWithText("Pairing PIN").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText("Regenerate PIN").performScrollTo().assertIsDisplayed()
    }
}
