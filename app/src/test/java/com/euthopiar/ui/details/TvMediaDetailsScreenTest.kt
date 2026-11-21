package com.euthopiar.ui.details

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.pressKey
import com.euthopiar.core.model.AudioReleaseType
import com.euthopiar.core.model.CastMember
import com.euthopiar.core.model.EpisodeItem
import com.euthopiar.core.model.MediaDetail
import com.euthopiar.core.model.MediaItem
import com.euthopiar.core.model.MediaType
import com.euthopiar.data.local.PlaybackHistoryEntity
import com.euthopiar.ui.details.sheets.MediaDetailsActionSheet
import com.euthopiar.ui.details.sheets.SheetScreen
import com.euthopiar.ui.navigation.LocalNavbarHazeState
import com.euthopiar.ui.navigation.LocalNavbarVisible
import com.euthopiar.ui.theme.EuthopiarTheme
import com.euthopiar.ui.theme.HeroMoodState
import com.euthopiar.ui.theme.LocalHeroMoodState
import com.euthopiar.ui.util.UserError
import dev.chrisbanes.haze.rememberHazeState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@OptIn(ExperimentalTestApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w960dp-h540dp-land-television-notouch")
class TvMediaDetailsScreenTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private fun sampleSeriesDetail(episodeCountPerSeason: Int = 24): MediaDetail {
        val season1 = (1..episodeCountPerSeason).map { ep ->
            EpisodeItem(
                id = "s1_e$ep",
                title = "Sector Episode $ep",
                seasonNumber = 1,
                episodeNumber = ep,
                data = "play_s1_e$ep",
                description = "Detailed synopsis for season 1 episode $ep.",
                duration = "48m",
                audioType = AudioReleaseType.SUB
            )
        }
        val season2 = (1..8).map { ep ->
            EpisodeItem(
                id = "s2_e$ep",
                title = "Season Two Chapter $ep",
                seasonNumber = 2,
                episodeNumber = ep,
                data = "play_s2_e$ep",
                description = "Continuation synopsis for season 2 episode $ep.",
                duration = "52m",
                audioType = AudioReleaseType.DUB
            )
        }
        return MediaDetail(
            id = "95396",
            title = "Severance",
            url = "https://example.com/severance",
            posterUrl = null,
            backdropUrl = null,
            type = MediaType.TV_SERIES,
            year = 2022,
            synopsis = "Mark leads a team of office workers whose memories have been surgically divided between their work and personal lives across two separate floors of Lumon Industries.",
            genres = listOf("Sci-Fi", "Thriller", "Drama"),
            duration = "50m",
            episodes = season1 + season2,
            rating = "8.7",
            contentRating = "TV-MA",
            provider = "TmdbDemo",
            cast = (1..14).map { idx ->
                CastMember(
                    id = "c$idx",
                    name = if (idx == 1) "Adam Scott" else "Cast Actor ${idx.toString().padStart(2, '0')}",
                    character = "Character $idx"
                )
            },
            availableAudioTypes = setOf(AudioReleaseType.SUB, AudioReleaseType.DUB),
            rottenTomatoesRating = "97",
            recommendations = listOf(
                MediaItem(
                    id = "rec_1",
                    title = "Silo",
                    url = "",
                    posterUrl = null,
                    backdropUrl = null,
                    type = MediaType.TV_SERIES,
                    year = 2023,
                    rating = "8.1",
                    description = "In a ruined toxic future a community lives in a giant silo."
                )
            ),
            trailerUrl = "https://youtube.com/watch?v=xEQP4VVuyrY",
            directors = listOf("Ben Stiller"),
            seasonBanners = mapOf(
                1 to "https://image.tmdb.org/t/p/w780/severance_s1.jpg",
                2 to "https://image.tmdb.org/t/p/w780/severance_s2.jpg"
            ),
            seasonYears = mapOf(
                1 to 2022,
                2 to 2025
            )
        )
    }

    @Test
    fun tvDetails_initialFocusLandsOnPrimaryPlayButton_andDisplaysMovieActions() {
        val movie = sampleSeriesDetail(episodeCountPerSeason = 1).copy(
            id = "movie_1",
            title = "Dune: Part Two",
            type = MediaType.MOVIE,
            episodes = emptyList(),
            duration = "2h 46m"
        )
        var playClicked = false
        var trailerOpened = false

        composeTestRule.setContent {
            EuthopiarTheme {
                val haze = rememberHazeState()
                val mood = remember { HeroMoodState() }
                CompositionLocalProvider(
                    LocalNavbarHazeState provides haze,
                    LocalHeroMoodState provides mood
                ) {
                    TvMediaDetailsView(
                        detail = movie,
                        isTv = false,
                        isLiveTv = false,
                        depth = 1,
                        selectedSeason = 1,
                        selectedAudioType = AudioReleaseType.ORIGINAL,
                        isWatchlist = false,
                        watchlistStatus = null,
                        isInPlaylist = false,
                        targetEpisodeForPlay = null,
                        resumePlaybackForPlay = PlaybackHistoryEntity(
                            id = "p1",
                            mediaId = "movie_1",
                            title = "Dune: Part Two",
                            episodeTitle = null,
                            seasonNumber = null,
                            episodeNumber = null,
                            posterUrl = null,
                            backdropUrl = null,
                            currentPositionMs = 1_800_000L,
                            durationMs = 6_000_000L
                        ),
                        episodePlaybackMap = emptyMap(),
                        castMembers = movie.cast,
                        displayedEpisodes = emptyList(),
                        totalEpisodesCount = 0,
                        chunkCount = 1,
                        selectedChunkIndex = 0,
                        chunkSize = 20,
                        canPlayAmbientTrailer = false,
                        isAmbientMuted = true,
                        isTrailerPlaybackActive = false,
                        hasTrailerFailed = false,
                        isAnyExternalOverlayOpen = false,
                        hazeState = haze,
                        onBack = {},
                        onCloseToRoot = null,
                        onPlayPrimary = { playClicked = true },
                        onOpenTrailer = { trailerOpened = true },
                        onToggleAmbientMute = {},
                        onToggleAmbientEnabled = {},
                        onAmbientPlaybackActive = {},
                        onAmbientPlaybackError = {},
                        onOpenWatchlist = {},
                        onOpenPlaylist = {},
                        onOpenSeasonSheet = {},
                        onSelectSeason = {},
                        onSelectAudioType = {},
                        onSelectChunk = {},
                        onPlayEpisode = {},
                        onToggleEpisodeWatched = {},
                        onAddToPlaylistEpisode = {},
                        onNavigateToMedia = {},
                        onAddToPlaylistMedia = {},
                        onShowMessage = {}
                    )
                }
            }
        }

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("tv_details_back_button").assertDoesNotExist()
        composeTestRule.onNodeWithTag("tv_about_section").assertDoesNotExist()
        composeTestRule.onNodeWithTag("tv_details_top_metadata_notch").assertIsDisplayed()
        composeTestRule.onNodeWithText("2022").assertIsDisplayed()
        composeTestRule.onNodeWithText("Movie").assertIsDisplayed()
        composeTestRule.onNodeWithText("2h 46m").assertIsDisplayed()
        composeTestRule.onNodeWithText("8.7").assertIsDisplayed()
        composeTestRule.onNodeWithText("97%").assertIsDisplayed()
        composeTestRule.onNodeWithText("TmdbDemo", substring = true, ignoreCase = true).assertDoesNotExist()
        composeTestRule.onNodeWithTag("tv_details_play_button").assertIsDisplayed().assertIsFocused()
        composeTestRule.onNodeWithTag("tv_details_trailer_button").assertIsDisplayed().performClick()
        assertTrue(trailerOpened)
        composeTestRule.onNodeWithTag("tv_details_watchlist_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("tv_details_playlist_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("tv_details_download_button").assertDoesNotExist()
        composeTestRule.onNodeWithText("Full synopsis").assertDoesNotExist()
        composeTestRule.onNodeWithText("Mark leads a team of office workers", substring = true).assertIsDisplayed()
        composeTestRule.onNodeWithTag("tv_details_info_button").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("tv_full_synopsis_dialog").assertIsDisplayed()
        composeTestRule.onNodeWithTag("tv_full_synopsis_body").assertIsDisplayed()
        composeTestRule.onNodeWithTag("tv_full_synopsis_close").performClick()
        composeTestRule.waitUntil(timeoutMillis = 3000L) {
            composeTestRule.onAllNodesWithTag("tv_full_synopsis_dialog").fetchSemanticsNodes().isEmpty()
        }
        composeTestRule.onNodeWithTag("tv_details_audio_toggle_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("tv_details_play_button").performClick()
        assertTrue(playClicked)
    }

    @Test
    fun tvDetails_seriesSupportsSeasonSwitching_chunkPagination_andEpisodeQuickActions() {
        val series = sampleSeriesDetail(episodeCountPerSeason = 24)
        var watchedEpisode: EpisodeItem? = null

        composeTestRule.setContent {
            EuthopiarTheme {
                val haze = rememberHazeState()
                val mood = remember { HeroMoodState() }
                var selectedSeason by remember { mutableIntStateOf(1) }
                var selectedChunk by remember { mutableIntStateOf(0) }
                val seasonEps = remember(selectedSeason) {
                    series.episodes.filter { it.seasonNumber == selectedSeason }
                }
                val chunkCount = if (seasonEps.size > 20) (seasonEps.size + 19) / 20 else 1
                val safeChunk = selectedChunk.coerceIn(0, (chunkCount - 1).coerceAtLeast(0))
                val displayed = remember(seasonEps, safeChunk) {
                    if (seasonEps.size <= 20) seasonEps
                    else seasonEps.subList(safeChunk * 20, minOf((safeChunk + 1) * 20, seasonEps.size))
                }

                CompositionLocalProvider(
                    LocalNavbarHazeState provides haze,
                    LocalHeroMoodState provides mood
                ) {
                    TvMediaDetailsView(
                        detail = series,
                        isTv = true,
                        isLiveTv = false,
                        depth = 1,
                        selectedSeason = selectedSeason,
                        selectedAudioType = AudioReleaseType.SUB,
                        isWatchlist = true,
                        watchlistStatus = "WATCHING",
                        isInPlaylist = false,
                        targetEpisodeForPlay = displayed.firstOrNull(),
                        resumePlaybackForPlay = null,
                        episodePlaybackMap = emptyMap(),
                        castMembers = series.cast,
                        displayedEpisodes = displayed,
                        totalEpisodesCount = seasonEps.size,
                        chunkCount = chunkCount,
                        selectedChunkIndex = safeChunk,
                        chunkSize = 20,
                        canPlayAmbientTrailer = false,
                        isAmbientMuted = true,
                        isTrailerPlaybackActive = false,
                        hasTrailerFailed = false,
                        isAnyExternalOverlayOpen = false,
                        hazeState = haze,
                        onBack = {},
                        onCloseToRoot = null,
                        onPlayPrimary = {},
                        onOpenTrailer = {},
                        onToggleAmbientMute = {},
                        onToggleAmbientEnabled = {},
                        onAmbientPlaybackActive = {},
                        onAmbientPlaybackError = {},
                        onOpenWatchlist = {},
                        onOpenPlaylist = {},
                        onOpenSeasonSheet = {},
                        onSelectSeason = {
                            selectedSeason = it
                            selectedChunk = 0
                        },
                        onSelectAudioType = {},
                        onSelectChunk = { selectedChunk = it },
                        onPlayEpisode = {},
                        onToggleEpisodeWatched = { watchedEpisode = it },
                        onAddToPlaylistEpisode = {},
                        onNavigateToMedia = {},
                        onAddToPlaylistMedia = {},
                        onShowMessage = {}
                    )
                }
            }
        }

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("tv_details_lazy_column")
            .performScrollToNode(hasTestTag("tv_episodes_section"))
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("SEASON").assertIsDisplayed()
        composeTestRule.onNodeWithText("CHAPTERS").assertIsDisplayed()
        composeTestRule.onNodeWithText("SEASON 01  ·  2022").assertIsDisplayed()
        composeTestRule.onNodeWithTag("tv_season_pill_1").assertIsDisplayed()
        composeTestRule.onNodeWithTag("tv_chunk_pill_0").assertIsDisplayed()
        composeTestRule.onNodeWithTag("tv_chunk_pill_1").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("tv_episode_card_1_21").assertIsDisplayed()
        composeTestRule.onNodeWithText("21").assertIsDisplayed()

        // Switch to Season 2
        composeTestRule.onNodeWithTag("tv_season_pill_2").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("SEASON 02  ·  2025").assertIsDisplayed()
        composeTestRule.onNodeWithTag("tv_episode_card_2_1").assertIsDisplayed()

        // Long-press Season 2 Episode 1 card -> opens Quick Actions modal with episode synopsis (no Download button)
        composeTestRule.onNodeWithTag("tv_episode_card_2_1").performTouchInput { longClick() }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("tv_episode_quick_actions_dialog").assertIsDisplayed()
        composeTestRule.onNodeWithTag("tv_ep_action_download").assertDoesNotExist()
        composeTestRule.onNodeWithTag("tv_ep_action_synopsis")
            .assertIsDisplayed()
            .assertTextEquals("Continuation synopsis for season 2 episode 1.")
        composeTestRule.onNodeWithTag("tv_ep_action_watched").performClick()
        composeTestRule.waitForIdle()
        assertEquals(2, watchedEpisode?.seasonNumber)
        assertEquals(1, watchedEpisode?.episodeNumber)

        // Verify Cast & Crew caps strictly to 10 cards
        composeTestRule.onNodeWithTag("tv_details_lazy_column")
            .performScrollToNode(hasTestTag("tv_cast_section"))
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Adam Scott").assertIsDisplayed()
        composeTestRule.onNodeWithText("Cast Actor 11").assertDoesNotExist()
    }

    @Test
    fun watchlistActionSheet_reClickingSelectedCategory_removesFromWatchlist() {
        var removed = false
        var selectedCalls = 0
        composeTestRule.setContent {
            EuthopiarTheme {
                val haze = rememberHazeState()
                val mood = remember { HeroMoodState() }
                val navbarVisible = remember { mutableStateOf(false) }
                CompositionLocalProvider(
                    LocalNavbarHazeState provides haze,
                    LocalHeroMoodState provides mood,
                    LocalNavbarVisible provides navbarVisible
                ) {
                    MediaDetailsActionSheet(
                        mediaId = "95396",
                        title = "Severance",
                        initialScreen = SheetScreen.WATCHLIST_CATEGORY,
                        watchlistStatus = "WATCHING",
                        onSelectWatchlistCategory = { _, _ -> selectedCalls++ },
                        onRemoveFromWatchlist = { removed = true },
                        onDismiss = {},
                        hazeState = haze
                    )
                }
            }
        }

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Watching").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()
        assertTrue(removed)
        assertEquals(0, selectedCalls)
    }

    @Test
    fun tvDetails_errorAndNoPluginsDialogs_focusAndTriggerCallbacks() {
        var retried = false
        var openedPlugins = false
        var showNoPlugins by mutableStateOf(false)

        composeTestRule.setContent {
            EuthopiarTheme {
                if (!showNoPlugins) {
                    TvMediaDetailsErrorView(
                        error = UserError.Offline,
                        onRetry = {
                            retried = true
                            showNoPlugins = true
                        },
                        onBack = {}
                    )
                } else {
                    NoStreamingEngineDialog(
                        onDismiss = { showNoPlugins = false },
                        onNavigateToPlugins = { openedPlugins = true }
                    )
                }
            }
        }

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("tv_details_error").assertIsDisplayed()
        composeTestRule.onNodeWithText("Try Again").performClick()
        assertTrue(retried)

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Set Up Plugins & Scrapers").performClick()
        assertTrue(openedPlugins)
    }

    @Test
    fun tvDetailsLoadingView_rendersHeroSkeletonWithoutSpinnerText() {
        composeTestRule.setContent {
            TvMediaDetailsLoadingView(
                title = "Dune: Part Two",
                posterUrl = null,
                logoUrl = null,
                onBack = {},
            )
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("tv_details_loading").assertIsDisplayed()
        composeTestRule.onNodeWithText("Preparing cinema details...").assertDoesNotExist()
    }

    @Test
    fun tvDetails_muteButtonTogglesMuteEvenBeforePlaybackActive() {
        val movie = sampleSeriesDetail(episodeCountPerSeason = 1).copy(
            id = "movie_mute",
            title = "Arrival",
            type = MediaType.MOVIE,
            episodes = emptyList()
        )
        var muteToggleCount = 0
        var enabledToggleCount = 0
        var isMuted by mutableStateOf(true)

        composeTestRule.setContent {
            EuthopiarTheme {
                val haze = rememberHazeState()
                val mood = remember { HeroMoodState() }
                CompositionLocalProvider(
                    LocalNavbarHazeState provides haze,
                    LocalHeroMoodState provides mood
                ) {
                    TvMediaDetailsView(
                        detail = movie,
                        isTv = false,
                        isLiveTv = false,
                        depth = 1,
                        selectedSeason = 1,
                        selectedAudioType = AudioReleaseType.ORIGINAL,
                        isWatchlist = false,
                        watchlistStatus = null,
                        isInPlaylist = false,
                        targetEpisodeForPlay = null,
                        resumePlaybackForPlay = null,
                        episodePlaybackMap = emptyMap(),
                        castMembers = movie.cast,
                        displayedEpisodes = emptyList(),
                        totalEpisodesCount = 0,
                        chunkCount = 1,
                        selectedChunkIndex = 0,
                        chunkSize = 20,
                        canPlayAmbientTrailer = true,
                        isAmbientMuted = isMuted,
                        isTrailerPlaybackActive = false,
                        hasTrailerFailed = false,
                        isAnyExternalOverlayOpen = false,
                        hazeState = haze,
                        onBack = {},
                        onCloseToRoot = null,
                        onPlayPrimary = {},
                        onOpenTrailer = {},
                        onToggleAmbientMute = {
                            muteToggleCount++
                            isMuted = !isMuted
                        },
                        onToggleAmbientEnabled = { enabledToggleCount++ },
                        onAmbientPlaybackActive = {},
                        onAmbientPlaybackError = {},
                        onOpenWatchlist = {},
                        onOpenPlaylist = {},
                        onOpenSeasonSheet = {},
                        onSelectSeason = {},
                        onSelectAudioType = {},
                        onSelectChunk = {},
                        onPlayEpisode = {},
                        onToggleEpisodeWatched = {},
                        onAddToPlaylistEpisode = {},
                        onNavigateToMedia = {},
                        onAddToPlaylistMedia = {},
                        onShowMessage = {}
                    )
                }
            }
        }

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("tv_details_audio_toggle_button").performClick()
        composeTestRule.waitForIdle()
        assertEquals(1, muteToggleCount)
        assertEquals(0, enabledToggleCount)
    }

    @Test
    fun tvDetails_splitCourChunkNumbersAndCustomSeasonNames_renderAccurately() {
        val splitEpisodes = (13..36).map { ep ->
            EpisodeItem(
                id = "s2_e$ep",
                title = "Arc Chapter $ep",
                seasonNumber = 2,
                episodeNumber = ep,
                data = "play_s2_e$ep",
                duration = "24m",
                audioType = AudioReleaseType.SUB
            )
        }
        val anime = sampleSeriesDetail(episodeCountPerSeason = 1).copy(
            id = "anime_1",
            title = "Kimetsu Arc",
            type = MediaType.ANIME,
            episodes = splitEpisodes,
            seasonBanners = mapOf(2 to "https://example.com/s2.jpg"),
            seasonYears = mapOf(2 to 2021),
            seasonNames = mapOf(2 to "Entertainment District Arc")
        )
        var selectedChunk by mutableIntStateOf(0)
        val chunkCount = 2

        composeTestRule.setContent {
            EuthopiarTheme {
                val haze = rememberHazeState()
                val mood = remember { HeroMoodState() }
                val displayed = splitEpisodes.subList(selectedChunk * 20, minOf((selectedChunk + 1) * 20, splitEpisodes.size))
                CompositionLocalProvider(
                    LocalNavbarHazeState provides haze,
                    LocalHeroMoodState provides mood
                ) {
                    TvMediaDetailsView(
                        detail = anime,
                        isTv = true,
                        isLiveTv = false,
                        depth = 1,
                        selectedSeason = 2,
                        selectedAudioType = AudioReleaseType.SUB,
                        isWatchlist = false,
                        watchlistStatus = null,
                        isInPlaylist = false,
                        targetEpisodeForPlay = displayed.first(),
                        resumePlaybackForPlay = null,
                        episodePlaybackMap = emptyMap(),
                        castMembers = anime.cast,
                        displayedEpisodes = displayed,
                        totalEpisodesCount = splitEpisodes.size,
                        chunkCount = chunkCount,
                        selectedChunkIndex = selectedChunk,
                        chunkSize = 20,
                        canPlayAmbientTrailer = false,
                        isAmbientMuted = true,
                        isTrailerPlaybackActive = false,
                        hasTrailerFailed = false,
                        isAnyExternalOverlayOpen = false,
                        hazeState = haze,
                        onBack = {},
                        onCloseToRoot = null,
                        onPlayPrimary = {},
                        onOpenTrailer = {},
                        onToggleAmbientMute = {},
                        onToggleAmbientEnabled = {},
                        onAmbientPlaybackActive = {},
                        onAmbientPlaybackError = {},
                        onOpenWatchlist = {},
                        onOpenPlaylist = {},
                        onOpenSeasonSheet = {},
                        onSelectSeason = {},
                        onSelectAudioType = {},
                        onSelectChunk = { selectedChunk = it },
                        onPlayEpisode = {},
                        onToggleEpisodeWatched = {},
                        onAddToPlaylistEpisode = {},
                        onNavigateToMedia = {},
                        onAddToPlaylistMedia = {},
                        onShowMessage = {}
                    )
                }
            }
        }

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("tv_details_lazy_column")
            .performScrollToNode(hasTestTag("tv_episodes_section"))
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Entertainment District Arc").assertIsDisplayed()
        composeTestRule.onNodeWithText("13–32").assertIsDisplayed()
        composeTestRule.onNodeWithText("33–36").assertIsDisplayed()
        composeTestRule.onNodeWithTag("tv_chunk_pill_1").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("tv_episode_card_2_33").assertIsDisplayed()
        composeTestRule.onNodeWithText("EP 33").assertDoesNotExist()
    }

    @Test
    fun seasonSheet_missingSelectedSeason_fallsBackToFirstAndShowsCustomNames() {
        val series = sampleSeriesDetail(episodeCountPerSeason = 4).copy(
            seasonNames = mapOf(
                1 to "Book One: Water",
                2 to "Season 2"
            )
        )
        var pickedSeason = -1

        composeTestRule.setContent {
            EuthopiarTheme {
                val haze = rememberHazeState()
                val mood = remember { HeroMoodState() }
                CompositionLocalProvider(
                    LocalNavbarHazeState provides haze,
                    LocalHeroMoodState provides mood
                ) {
                    SeasonSheet(
                        seriesTitle = "Avatar",
                        availableSeasons = listOf(1, 2),
                        selectedSeason = 99,
                        episodes = series.episodes,
                        seasonNames = series.seasonNames,
                        onSelectSeason = { pickedSeason = it },
                        onDismiss = {},
                        hazeState = haze
                    )
                }
            }
        }

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Book One: Water").assertIsDisplayed().performClick()
        composeTestRule.onNodeWithText("Season 2").assertIsDisplayed()
        assertEquals(1, pickedSeason)
    }

    @Test
    fun resolveSeasonDisplayTitle_handlesGenericAndCustomNames() {
        assertEquals("Specials", resolveSeasonDisplayTitle(0, null))
        assertEquals("Season 1", resolveSeasonDisplayTitle(1, "Season 1"))
        assertEquals("Season 1", resolveSeasonDisplayTitle(1, "Season 01"))
        assertEquals("Book One: Water", resolveSeasonDisplayTitle(1, "  Book One: Water  "))
    }

    @Test
    fun playbackTargetHelper_filterSeasonEpisodesByAudio_filtersWithFallback() {
        val mixedEpisodes = listOf(
            EpisodeItem("1_sub", "S1E1 Sub", 1, 1, "sub1", audioType = AudioReleaseType.SUB),
            EpisodeItem("1_dub", "S1E1 Dub", 1, 1, "dub1", audioType = AudioReleaseType.DUB),
            EpisodeItem("2_sub", "S2E1 Sub Only", 2, 1, "sub2", audioType = AudioReleaseType.SUB)
        )
        val filteredDub = PlaybackTargetHelper.filterSeasonEpisodesByAudio(mixedEpisodes, 1, AudioReleaseType.DUB)
        assertEquals(listOf("1_dub"), filteredDub.map { it.id })

        val fallbackWhenNoDub = PlaybackTargetHelper.filterSeasonEpisodesByAudio(mixedEpisodes, 2, AudioReleaseType.DUB)
        assertEquals(listOf("2_sub"), fallbackWhenNoDub.map { it.id })
    }

    @Test
    fun isEpisodeWatched_enforcesNinetyPercentThresholdAndExplicitFlag() {
        assertFalse(isEpisodeWatched(positionMs = 890L, durationMs = 1000L, explicitWatched = false))
        assertTrue(isEpisodeWatched(positionMs = 900L, durationMs = 1000L, explicitWatched = false))
        assertTrue(isEpisodeWatched(positionMs = 120L, durationMs = 1000L, explicitWatched = true))
        assertFalse(isEpisodeWatched(positionMs = 500L, durationMs = 0L, explicitWatched = false))
    }
}
