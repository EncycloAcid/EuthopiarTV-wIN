package com.euthopiar.ui.player

import android.app.Application
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.pressKey
import androidx.test.core.app.ApplicationProvider
import com.euthopiar.core.js.PluginScraper
import com.euthopiar.core.model.EpisodeItem
import com.euthopiar.core.model.MediaType
import com.euthopiar.core.model.StreamSource
import com.euthopiar.core.network.QualityConflict
import com.euthopiar.core.streams.AddonStreamGroup
import com.euthopiar.core.streams.StreamItem
import com.euthopiar.core.streams.StreamsUiState
import com.euthopiar.ui.theme.EuthopiarTheme
import com.euthopiar.ui.theme.HeroMoodState
import com.euthopiar.ui.theme.LocalHeroMoodState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w960dp-h540dp-land-television-notouch")
class TvPlayerScreenTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private fun makeServer(
        id: String,
        serverName: String,
        url: String = "https://cdn.example.com/$id/master.m3u8",
        resolution: String = "1080p",
        latencyMs: Long? = 120L,
        matchScore: Double = 90.0,
        size: String? = "4.2 GB",
        audioBadge: String? = "5.1 · EN",
        hdrType: String? = null,
        codec: String? = "H.264",
        isTorrent: Boolean = false,
        infoHash: String? = null,
        seeders: Int? = null,
        addonId: String? = null,
        addonNames: List<String> = emptyList()
    ): ServerSourceOption {
        return ServerSourceOption(
            id = id,
            serverName = serverName,
            resolutionLabel = resolution,
            streamSource = StreamSource(
                url = url,
                serverName = serverName,
                resolutionLabel = resolution,
                isM3u8 = url.endsWith(".m3u8"),
                infoHash = infoHash,
                seeders = seeders,
                addonId = addonId,
                matchScore = matchScore,
                size = size
            ),
            latencyMs = latencyMs,
            audioBadge = audioBadge,
            size = size,
            seeders = seeders,
            isTorrent = isTorrent,
            hdrType = hdrType,
            codec = codec,
            addonNames = addonNames
        )
    }

    @Test
    fun `cloud and torrent streams are excluded from best-source auto-play eligibility`() {
        val viewModel = PlayerViewModel(ApplicationProvider.getApplicationContext<Application>())

        val hubCloud = makeServer(
            id = "cloud_hub",
            serverName = "Fast Cloud [FSL]",
            url = "https://hubcloud.dad/video/abc123.mkv"
        )
        val gdrive = makeServer(
            id = "cloud_gdrive",
            serverName = "Google Drive 4K",
            url = "https://lh3.googleusercontent.com/xyz/video.mp4"
        )
        val workers = makeServer(
            id = "cloud_workers",
            serverName = "CF Worker Proxy",
            url = "https://stream-proxy.user.workers.dev/movie.mp4"
        )
        val torrent = makeServer(
            id = "p2p_1",
            serverName = "Torrentio · Dune 4K BluRay",
            url = "magnet:?xt=urn:btih:0123456789abcdef0123456789abcdef01234567",
            isTorrent = true,
            infoHash = "0123456789abcdef0123456789abcdef01234567",
            seeders = 128
        )
        val upCloudHls = makeServer(
            id = "direct_upcloud",
            serverName = "UpCloud · 1080p",
            url = "https://edge-hls.example.net/master.m3u8",
            resolution = "1080p",
            latencyMs = 95L,
            matchScore = 92.0
        )
        val vidSrcHls = makeServer(
            id = "direct_vidsrc",
            serverName = "Vidsrc · 1080p",
            url = "https://vid-cdn.example.net/playlist.m3u8",
            resolution = "1080p",
            latencyMs = 45L,
            matchScore = 96.0
        )

        assertTrue(viewModel.isCloudStreamSource(hubCloud))
        assertTrue(viewModel.isCloudStreamSource(gdrive))
        assertTrue(viewModel.isCloudStreamSource(workers))
        assertFalse(viewModel.isCloudStreamSource(upCloudHls))

        assertTrue(viewModel.isTorrentStreamSource(torrent))
        assertFalse(viewModel.isTorrentStreamSource(vidSrcHls))

        assertFalse(viewModel.isEligibleForBestMatchAutoPlay(hubCloud))
        assertFalse(viewModel.isEligibleForBestMatchAutoPlay(torrent))
        assertTrue(viewModel.isEligibleForBestMatchAutoPlay(upCloudHls))
        assertTrue(viewModel.isEligibleForBestMatchAutoPlay(vidSrcHls))

        assertNull(
            viewModel.computeBestAutoPlayCandidate(
                servers = listOf(hubCloud, gdrive, torrent),
                hasDebrid = false
            )
        )

        val chosen = viewModel.computeBestAutoPlayCandidate(
            servers = listOf(hubCloud, torrent, upCloudHls, vidSrcHls),
            hasDebrid = false,
            prefHeight = 1080
        )
        assertNotNull(chosen)
        assertEquals("direct_vidsrc", chosen?.id)
    }

    @Test
    fun `pre-play displays poster imdb metadata omits back button and combines scrapers by repository`() {
        val euthopiarRepoUrl = "https://raw.githubusercontent.com/TheARCreactorGUY/Plugins/main/manifest.json"
        val installedScrapers = listOf(
            PluginScraper(
                id = "repo_euth:showbox",
                repositoryUrl = euthopiarRepoUrl,
                name = "ShowBox",
                repoId = "repo_euth"
            ),
            PluginScraper(
                id = "repo_euth:hdhub4u",
                repositoryUrl = euthopiarRepoUrl,
                name = "HDHub4u",
                repoId = "repo_euth"
            )
        )

        val showbox1080 = makeServer(
            id = "srv_sb1080",
            serverName = "Dune.Part.Two.2024.1080p.WEB-DL.DDP5.1",
            resolution = "1080p",
            latencyMs = 60L,
            addonNames = listOf("ShowBox"),
            addonId = "plugin:repo_euth:showbox"
        )
        val hdhub720 = makeServer(
            id = "srv_hd720",
            serverName = "Dune.Part.Two.2024.720p.HEVC",
            resolution = "720p",
            latencyMs = 110L,
            addonNames = listOf("HDHub4u"),
            addonId = "plugin:repo_euth:hdhub4u"
        )
        val torrentio4k = makeServer(
            id = "srv_t4k",
            serverName = "Dune.Part.Two.2024.2160p.DV.Atmos.mkv",
            resolution = "2160p",
            latencyMs = 80L,
            hdrType = "DOLBY VISION",
            addonNames = listOf("Torrentio"),
            addonId = "torrentio"
        )

        var confirmedServer: ServerSourceOption? = null
        var pausedAutoPlay = false

        val uiState = PlayerUiState(
            mediaTitle = "Dune: Part Two",
            mediaType = MediaType.MOVIE,
            posterUrl = "https://image.tmdb.org/t/p/w500/dune.jpg",
            rating = "8.5",
            releaseYear = 2024,
            contentRating = "PG-13",
            runtimeLabel = "2h 46m",
            isPrePlaySourceSelectionActive = true,
            availableServers = listOf(torrentio4k, showbox1080, hdhub720),
            prePlayBestServer = showbox1080,
            prePlayCountdownRemainingSeconds = 11,
            prePlayElapsedSeconds = 6,
            isSearchingStreams = false
        )
        val streamsState = StreamsUiState(
            groups = listOf(
                AddonStreamGroup("ShowBox", "plugin:repo_euth:showbox", streams = listOf(StreamItem(name = "1080p", title = "Dune", url = "https://a", addonName = "ShowBox", addonId = "plugin:repo_euth:showbox")), isLoading = false),
                AddonStreamGroup("HDHub4u", "plugin:repo_euth:hdhub4u", streams = listOf(StreamItem(name = "720p", title = "Dune", url = "https://b", addonName = "HDHub4u", addonId = "plugin:repo_euth:hdhub4u")), isLoading = false),
                AddonStreamGroup("Torrentio", "torrentio", streams = listOf(StreamItem(name = "4K", title = "Dune 4K", url = "https://c", addonName = "Torrentio", addonId = "torrentio")), isLoading = false)
            ),
            isAnyLoading = false
        )

        composeTestRule.setContent {
            CompositionLocalProvider(LocalHeroMoodState provides remember { HeroMoodState() }) {
                EuthopiarTheme {
                    TvPrePlaySourceSelectionScreen(
                        uiState = uiState,
                        streamsUiState = streamsState,
                        onSelectServer = { confirmedServer = it },
                        onPauseAutoPlay = { pausedAutoPlay = true },
                        onRetrySearch = {},
                        onBack = {},
                        installedScrapersOverride = installedScrapers
                    )
                }
            }
        }

        composeTestRule.onNodeWithTag("tv_pre_play_screen").assertIsDisplayed()
        composeTestRule.onNodeWithTag("tv_pre_play_poster").assertIsDisplayed()
        composeTestRule.onNodeWithTag("tv_imdb_badge_row").assertIsDisplayed()
        composeTestRule.onNodeWithTag("tv_pre_play_back_button").assertDoesNotExist()
        composeTestRule.onNodeWithTag("tv_repo_tab_All").assertIsDisplayed()
        composeTestRule.onNodeWithTag("tv_repo_tab_Euthopiar Plugins").assertIsDisplayed()
        composeTestRule.onNodeWithTag("tv_repo_tab_Torrentio").assertIsDisplayed()
        composeTestRule.onNodeWithTag("tv_repo_tab_ShowBox").assertDoesNotExist()
        composeTestRule.onNodeWithTag("tv_repo_tab_HDHub4u").assertDoesNotExist()

        composeTestRule.onNodeWithTag("tv_repo_tab_Euthopiar Plugins").performClick()
        composeTestRule.onNodeWithTag("tv_source_row_srv_sb1080").assertIsDisplayed()
        composeTestRule.onNodeWithTag("tv_source_row_srv_hd720").assertIsDisplayed()
        composeTestRule.onNodeWithTag("tv_source_row_srv_t4k").assertDoesNotExist()

        composeTestRule.onNodeWithTag("tv_repo_tab_All").performClick()
        composeTestRule.onNodeWithTag("tv_quality_tab_4K").performClick()
        composeTestRule.onNodeWithTag("tv_source_row_srv_t4k").assertIsDisplayed()
        composeTestRule.onNodeWithTag("tv_source_row_srv_sb1080").assertDoesNotExist()

        composeTestRule.onNodeWithTag("tv_source_row_srv_t4k").performClick()
        assertEquals("srv_t4k", confirmedServer?.id)

        composeTestRule.onNodeWithTag("tv_pre_play_skip_timer_button").performClick()
        assertTrue(pausedAutoPlay)
    }

    @OptIn(ExperimentalTestApi::class)
    @Test
    fun `pre-play focus navigation mesh routes symmetrically across controls repository bar filters and source rows`() {
        val euthopiarRepoUrl = "https://raw.githubusercontent.com/TheARCreactorGUY/Plugins/main/manifest.json"
        val installedScrapers = listOf(
            PluginScraper(
                id = "repo_euth:showbox",
                repositoryUrl = euthopiarRepoUrl,
                name = "ShowBox",
                repoId = "repo_euth"
            )
        )

        val showbox1080 = makeServer(
            id = "srv_sb1080",
            serverName = "Dune.Part.Two.2024.1080p.WEB-DL.DDP5.1",
            resolution = "1080p",
            latencyMs = 60L,
            addonNames = listOf("ShowBox"),
            addonId = "plugin:repo_euth:showbox"
        )
        val hdhub720 = makeServer(
            id = "srv_hd720",
            serverName = "Dune.Part.Two.2024.720p.HEVC",
            resolution = "720p",
            latencyMs = 110L,
            addonNames = listOf("ShowBox"),
            addonId = "plugin:repo_euth:showbox"
        )
        val torrentio4k = makeServer(
            id = "srv_t4k",
            serverName = "Dune.Part.Two.2024.2160p.DV.Atmos.mkv",
            resolution = "2160p",
            latencyMs = 80L,
            hdrType = "DOLBY VISION",
            addonNames = listOf("Torrentio"),
            addonId = "torrentio"
        )

        val uiState = PlayerUiState(
            mediaTitle = "Dune: Part Two",
            mediaType = MediaType.MOVIE,
            posterUrl = "https://image.tmdb.org/t/p/w500/dune.jpg",
            rating = "8.5",
            releaseYear = 2024,
            contentRating = "PG-13",
            runtimeLabel = "2h 46m",
            isPrePlaySourceSelectionActive = true,
            availableServers = listOf(torrentio4k, showbox1080, hdhub720),
            prePlayBestServer = torrentio4k,
            prePlayCountdownRemainingSeconds = 12,
            isPrePlayAutoPlayPaused = false,
            isSearchingStreams = false
        )
        val streamsState = StreamsUiState(
            groups = listOf(
                AddonStreamGroup("ShowBox", "plugin:repo_euth:showbox", streams = listOf(StreamItem(name = "1080p", title = "Dune", url = "https://a", addonName = "ShowBox", addonId = "plugin:repo_euth:showbox")), isLoading = false),
                AddonStreamGroup("Torrentio", "torrentio", streams = listOf(StreamItem(name = "4K", title = "Dune 4K", url = "https://c", addonName = "Torrentio", addonId = "torrentio")), isLoading = false)
            ),
            isAnyLoading = false
        )

        composeTestRule.setContent {
            CompositionLocalProvider(LocalHeroMoodState provides remember { HeroMoodState() }) {
                EuthopiarTheme {
                    TvPrePlaySourceSelectionScreen(
                        uiState = uiState,
                        streamsUiState = streamsState,
                        onSelectServer = {},
                        onPauseAutoPlay = {},
                        onRetrySearch = {},
                        onBack = {},
                        installedScrapersOverride = installedScrapers
                    )
                }
            }
        }

        // Wait for initial focus request on Play Now (delay 80ms)
        composeTestRule.mainClock.advanceTimeBy(150L)
        composeTestRule.waitForIdle()

        // 1. Initial focus lands on Play Now
        composeTestRule.onNodeWithTag("tv_pre_play_play_now_button").assertIsFocused()

        // 2. Play Now -> Right moves to Pause button
        composeTestRule.onNodeWithTag("tv_pre_play_play_now_button").performKeyInput {
            pressKey(Key.DirectionRight)
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("tv_pre_play_skip_timer_button").assertIsFocused()

        // 3. Pause button -> Left moves back to Play Now
        composeTestRule.onNodeWithTag("tv_pre_play_skip_timer_button").performKeyInput {
            pressKey(Key.DirectionLeft)
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("tv_pre_play_play_now_button").assertIsFocused()

        // 4. Play Now -> Up moves to Repository Bar (Tab 0 'All')
        composeTestRule.onNodeWithTag("tv_pre_play_play_now_button").performKeyInput {
            pressKey(Key.DirectionUp)
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("tv_repo_tab_All").assertIsFocused()

        // 5. Repository Bar Tab 0 -> Left returns to Play Now
        composeTestRule.onNodeWithTag("tv_repo_tab_All").performKeyInput {
            pressKey(Key.DirectionLeft)
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("tv_pre_play_play_now_button").assertIsFocused()

        // 6. Play Now -> Down moves to Source List (first visible row: srv_sb1080)
        composeTestRule.onNodeWithTag("tv_pre_play_play_now_button").performKeyInput {
            pressKey(Key.DirectionDown)
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("tv_source_row_srv_sb1080").assertIsFocused()

        // 7. Source List row 0 -> Left returns symmetrically to Play Now
        composeTestRule.onNodeWithTag("tv_source_row_srv_sb1080").performKeyInput {
            pressKey(Key.DirectionLeft)
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("tv_pre_play_play_now_button").assertIsFocused()

        // 8. Play Now -> Down to row 0, then Down to row 1 (srv_t4k)
        composeTestRule.onNodeWithTag("tv_pre_play_play_now_button").performKeyInput {
            pressKey(Key.DirectionDown)
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("tv_source_row_srv_sb1080").performKeyInput {
            pressKey(Key.DirectionDown)
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("tv_source_row_srv_t4k").assertIsFocused()

        // 9. Source List row 1 -> Left returns symmetrically to Play Now (no dead key on row 1!)
        composeTestRule.onNodeWithTag("tv_source_row_srv_t4k").performKeyInput {
            pressKey(Key.DirectionLeft)
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("tv_pre_play_play_now_button").assertIsFocused()

        // 10. Play Now -> Right to Pause, then Right from Pause to Filter Strip ('All')
        composeTestRule.onNodeWithTag("tv_pre_play_play_now_button").performKeyInput {
            pressKey(Key.DirectionRight)
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("tv_pre_play_skip_timer_button").performKeyInput {
            pressKey(Key.DirectionRight)
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("tv_quality_tab_All").assertIsFocused()

        // 11. Filter Strip Tab 0 -> Left returns to Pause button, and Left from Pause returns to Play Now
        composeTestRule.onNodeWithTag("tv_quality_tab_All").performKeyInput {
            pressKey(Key.DirectionLeft)
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("tv_pre_play_skip_timer_button").assertIsFocused()

        composeTestRule.onNodeWithTag("tv_pre_play_skip_timer_button").performKeyInput {
            pressKey(Key.DirectionLeft)
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("tv_pre_play_play_now_button").assertIsFocused()

        // 12. Play Now -> Down to row 0, then Up from row 0 moves to Filter Strip
        composeTestRule.onNodeWithTag("tv_pre_play_play_now_button").performKeyInput {
            pressKey(Key.DirectionDown)
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("tv_source_row_srv_sb1080").performKeyInput {
            pressKey(Key.DirectionUp)
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("tv_quality_tab_All").assertIsFocused()

        // 13. Filter Strip -> Up moves to Repository Bar
        composeTestRule.onNodeWithTag("tv_quality_tab_All").performKeyInput {
            pressKey(Key.DirectionUp)
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("tv_repo_tab_All").assertIsFocused()

        // 14. Repository Bar -> Down moves to Filter Strip
        composeTestRule.onNodeWithTag("tv_repo_tab_All").performKeyInput {
            pressKey(Key.DirectionDown)
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("tv_quality_tab_All").assertIsFocused()

        // 15. Filter Strip -> Down moves to Source List
        composeTestRule.onNodeWithTag("tv_quality_tab_All").performKeyInput {
            pressKey(Key.DirectionDown)
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("tv_source_row_srv_sb1080").assertIsFocused()
    }

    @OptIn(ExperimentalTestApi::class)
    @Test
    fun `pre-play focus navigation routes directly between Play Now and Filter Strip when auto-play is paused`() {
        val showbox1080 = makeServer(
            id = "srv_sb1080",
            serverName = "Dune.Part.Two.2024.1080p.WEB-DL.DDP5.1",
            resolution = "1080p"
        )

        val uiState = PlayerUiState(
            mediaTitle = "Dune: Part Two",
            mediaType = MediaType.MOVIE,
            isPrePlaySourceSelectionActive = true,
            availableServers = listOf(showbox1080),
            prePlayBestServer = showbox1080,
            isPrePlayAutoPlayPaused = true,
            isSearchingStreams = false
        )
        val streamsState = StreamsUiState(groups = emptyList(), isAnyLoading = false)

        composeTestRule.setContent {
            CompositionLocalProvider(LocalHeroMoodState provides remember { HeroMoodState() }) {
                EuthopiarTheme {
                    TvPrePlaySourceSelectionScreen(
                        uiState = uiState,
                        streamsUiState = streamsState,
                        onSelectServer = {},
                        onPauseAutoPlay = {},
                        onRetrySearch = {},
                        onBack = {},
                        installedScrapersOverride = emptyList()
                    )
                }
            }
        }

        composeTestRule.mainClock.advanceTimeBy(150L)
        composeTestRule.waitForIdle()

        // Play Now is focused and Pause button is absent
        composeTestRule.onNodeWithTag("tv_pre_play_play_now_button").assertIsFocused()
        composeTestRule.onNodeWithTag("tv_pre_play_skip_timer_button").assertDoesNotExist()

        // Play Now -> Right goes directly to Filter Strip 'All'
        composeTestRule.onNodeWithTag("tv_pre_play_play_now_button").performKeyInput {
            pressKey(Key.DirectionRight)
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("tv_quality_tab_All").assertIsFocused()

        // Filter Strip Tab 0 -> Left returns directly to Play Now
        composeTestRule.onNodeWithTag("tv_quality_tab_All").performKeyInput {
            pressKey(Key.DirectionLeft)
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("tv_pre_play_play_now_button").assertIsFocused()
    }

    @Test
    fun `two-tier buffering displays poster and imdb metadata on startup slate`() {
        composeTestRule.setContent {
            CompositionLocalProvider(LocalHeroMoodState provides remember { HeroMoodState() }) {
                EuthopiarTheme {
                    TvPlayerBufferingOverlay(
                        uiState = PlayerUiState(
                            mediaTitle = "Interstellar",
                            posterUrl = "https://image.tmdb.org/t/p/w500/interstellar.jpg",
                            rating = "8.7",
                            releaseYear = 2014,
                            contentRating = "PG-13",
                            runtimeLabel = "2h 49m",
                            synopsis = "A team of explorers travel through a wormhole in space.",
                            isLoading = true,
                            isBuffering = true,
                            hasRenderedFirstFrame = false,
                            isPrePlaySourceSelectionActive = false
                        ),
                        hasActiveError = false,
                        onSwitchSource = {}
                    )
                }
            }
        }
        composeTestRule.onNodeWithTag("tv_buffering_tier_1").assertIsDisplayed()
        composeTestRule.onNodeWithTag("tv_buffering_poster").assertIsDisplayed()
        composeTestRule.onNodeWithTag("tv_imdb_badge_row").assertIsDisplayed()
        composeTestRule.onNodeWithTag("tv_buffering_tier_2").assertDoesNotExist()
    }

    @Test
    fun `two-tier buffering renders compact capsule after first frame is rendered`() {
        composeTestRule.setContent {
            CompositionLocalProvider(LocalHeroMoodState provides remember { HeroMoodState() }) {
                EuthopiarTheme {
                    TvPlayerBufferingOverlay(
                        uiState = PlayerUiState(
                            mediaTitle = "Interstellar",
                            isLoading = false,
                            isBuffering = true,
                            hasRenderedFirstFrame = true,
                            isPrePlaySourceSelectionActive = false
                        ),
                        hasActiveError = false,
                        onSwitchSource = {}
                    )
                }
            }
        }
        composeTestRule.onNodeWithTag("tv_buffering_tier_2").assertIsDisplayed()
        composeTestRule.onNodeWithTag("tv_buffering_tier_1").assertDoesNotExist()
    }

    @Test
    fun `tv player hud omits back button renders obsidian drawer and episodes theatre sheet`() {
        var openedFullBrowser = false
        var openedSettings = false
        var selectedEpisodeId: String? = null

        val ep1 = EpisodeItem(
            id = "e1",
            title = "Hello, Ms. Cobel",
            seasonNumber = 2,
            episodeNumber = 1,
            data = "ep1",
            thumbnail = "https://image.tmdb.org/t/p/w500/still1.jpg",
            description = "Mark returns to Lumon under startling new circumstances.",
            duration = "48m"
        )
        val ep2 = EpisodeItem(
            id = "e2",
            title = "Goodbye, Mrs. Selvig",
            seasonNumber = 2,
            episodeNumber = 2,
            data = "ep2",
            thumbnail = "https://image.tmdb.org/t/p/w500/still2.jpg",
            description = "Outie Mark contemplates the meaning of a message.",
            duration = "51m"
        )

        val uiState = PlayerUiState(
            mediaTitle = "Severance",
            episodeTitle = "Hello, Ms. Cobel",
            seasonNumber = 2,
            episodeNumber = 1,
            selectedSeasonForSelector = 2,
            mediaType = MediaType.TV_SERIES,
            isPlaying = true,
            controlsVisible = true,
            hasNextEpisode = true,
            currentPositionMs = 45_000L,
            durationMs = 2_400_000L,
            activeSidePanel = PlayerSidePanelType.SOURCES,
            availableSeasons = listOf(1, 2),
            availableEpisodes = listOf(ep1, ep2),
            availableServers = listOf(
                makeServer(id = "s1", serverName = "Comet · 1080p", resolution = "1080p")
            ),
            selectedServer = makeServer(id = "s1", serverName = "Comet · 1080p", resolution = "1080p")
        )

        composeTestRule.setContent {
            CompositionLocalProvider(LocalHeroMoodState provides remember { HeroMoodState() }) {
                EuthopiarTheme {
                    TvPlayerHudOverlay(
                        uiState = uiState,
                        isTvSeries = true,
                        showRemainingTime = false,
                        onToggleRemainingTime = {},
                        onTogglePlayPause = {},
                        onNextEpisode = {},
                        onOpenAudio = {},
                        onOpenSubtitles = {},
                        onOpenSources = {},
                        onOpenEpisodes = {},
                        onOpenSettings = { openedSettings = true },
                        onScrubStart = {},
                        onScrubProgress = {},
                        onScrubEnd = {},
                        onInteraction = {},
                        playPauseFocusRequester = FocusRequester(),
                        scrubberFocusRequester = FocusRequester()
                    )
                    TvPlayerFloatingConsole(
                        uiState = uiState,
                        isTvSeries = true,
                        onDismiss = {},
                        onInteraction = {},
                        onSelectAudioTrack = {},
                        onSelectDialogueBoost = {},
                        onToggleNightModeDrc = {},
                        onSelectSubtitle = {},
                        onAdjustSubtitleOffset = {},
                        onResetSubtitleOffset = {},
                        onSearchExternalSubtitles = {},
                        onApplySubtitlePreset = {},
                        onSelectServer = {},
                        onSelectQuality = {},
                        onOpenFullSourceBrowser = { openedFullBrowser = true },
                        onSelectSeason = {},
                        onSelectEpisode = { selectedEpisodeId = it.id },
                        onSelectPlaybackSpeed = {},
                        onSelectAspectRatio = {},
                        onSelectSeekInterval = {},
                        onToggleSmartFailover = {},
                        onSelectSleepTimer = {}
                    )
                }
            }
        }

        composeTestRule.onNodeWithTag("tv_player_top_header").assertIsDisplayed()
        composeTestRule.onNodeWithTag("tv_hud_back_button").assertDoesNotExist()
        composeTestRule.onNodeWithTag("tv_player_bottom_hud").assertIsDisplayed()
        composeTestRule.onNodeWithTag("tv_player_scrubber").assertIsDisplayed()
        composeTestRule.onNodeWithTag("tv_hud_play_pause_pill").assertIsDisplayed()
        composeTestRule.onNodeWithTag("tv_hud_audio_pill").assertIsDisplayed()
        composeTestRule.onNodeWithTag("tv_hud_subtitles_pill").assertIsDisplayed()
        composeTestRule.onNodeWithTag("tv_hud_sources_pill").assertIsDisplayed()
        composeTestRule.onNodeWithTag("tv_hud_episodes_pill").assertIsDisplayed()
        composeTestRule.onNodeWithTag("tv_hud_settings_pill").assertIsDisplayed()

        composeTestRule.onNodeWithText("Cast").assertDoesNotExist()
        composeTestRule.onNodeWithText("Lock").assertDoesNotExist()

        composeTestRule.onNodeWithTag("tv_hud_settings_pill").performClick()
        assertTrue(openedSettings)

        composeTestRule.onNodeWithTag("tv_player_floating_console").assertIsDisplayed()
        composeTestRule.onNodeWithTag("tv_console_open_full_source_browser").performClick()
        assertTrue(openedFullBrowser)
        assertNull(selectedEpisodeId)
    }

    @Test
    fun `episodes theatre sheet renders tmdb cards inspector and selects episode`() {
        var pickedEpId: String? = null
        val ep1 = EpisodeItem(
            id = "e1",
            title = "Pilot",
            seasonNumber = 1,
            episodeNumber = 1,
            data = "ep1",
            description = "The mystery begins.",
            duration = "54m"
        )
        val ep2 = EpisodeItem(
            id = "e2",
            title = "Chapter Two",
            seasonNumber = 1,
            episodeNumber = 2,
            data = "ep2",
            description = "Deeper into the maze.",
            duration = "49m"
        )

        composeTestRule.setContent {
            CompositionLocalProvider(LocalHeroMoodState provides remember { HeroMoodState() }) {
                EuthopiarTheme {
                    TvCinemaEpisodesSheet(
                        uiState = PlayerUiState(
                            mediaTitle = "Dark",
                            seasonNumber = 1,
                            episodeNumber = 1,
                            selectedSeasonForSelector = 1,
                            availableSeasons = listOf(1, 2),
                            availableEpisodes = listOf(ep1, ep2)
                        ),
                        onSelectSeason = {},
                        onSelectEpisode = { pickedEpId = it.id },
                        onDismiss = {}
                    )
                }
            }
        }

        composeTestRule.onNodeWithTag("tv_player_episodes_sheet").assertIsDisplayed()
        composeTestRule.onNodeWithTag("tv_episode_inspector").assertIsDisplayed()
        composeTestRule.onNodeWithTag("tv_episode_card_s1_e2").assertIsDisplayed()
        composeTestRule.onNodeWithTag("tv_episode_card_s1_e2").performClick()
        assertEquals("e2", pickedEpId)
    }

    @Test
    fun `skip intro up next resume notice and bandwidth dialog render timers and actions`() {
        var skippedIntro = false
        var playedNext = false
        var startedOver = false
        val ep2 = EpisodeItem(
            id = "e2",
            title = "Chapter Two",
            seasonNumber = 1,
            episodeNumber = 2,
            data = "ep2",
            duration = "49m"
        )

        composeTestRule.setContent {
            CompositionLocalProvider(LocalHeroMoodState provides remember { HeroMoodState() }) {
                EuthopiarTheme {
                    androidx.compose.foundation.layout.Column {
                        TvSkipIntroOverlay(
                            visible = true,
                            isOutro = false,
                            skipLabel = "Skip Intro",
                            controlsVisible = true,
                            onSkip = { skippedIntro = true },
                            onDismiss = {}
                        )
                        TvUpNextCountdownCard(
                            visible = true,
                            nextEpisode = ep2,
                            countdownSeconds = 7,
                            totalSeconds = 10,
                            controlsVisible = true,
                            onPlayNow = { playedNext = true },
                            onDismiss = {}
                        )
                        TvResumeNoticeOverlay(
                            resumeNotice = "Resumed from 12:34",
                            controlsVisible = true,
                            onStartOver = { startedOver = true }
                        )
                    }
                }
            }
        }

        composeTestRule.onNodeWithTag("tv_skip_intro_pill").assertIsDisplayed()
        composeTestRule.onNodeWithTag("tv_skip_countdown_badge", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithTag("tv_up_next_card").assertIsDisplayed()
        composeTestRule.onNodeWithTag("tv_up_next_progress_bar").assertIsDisplayed()
        composeTestRule.onNodeWithTag("tv_resume_notice_overlay").assertIsDisplayed()

        composeTestRule.onNodeWithTag("tv_skip_intro_pill").performClick()
        composeTestRule.onNodeWithTag("tv_up_next_play_button").performClick()
        composeTestRule.onNodeWithTag("tv_resume_start_over_button").performClick()
        assertTrue(skippedIntro)
        assertTrue(playedNext)
        assertTrue(startedOver)
    }

    @Test
    fun `tv quality conflict dialog renders obsidian actions and confirms switch`() {
        var switchedQuality = false
        composeTestRule.setContent {
            CompositionLocalProvider(LocalHeroMoodState provides remember { HeroMoodState() }) {
                EuthopiarTheme {
                    TvQualityConflictDialog(
                        conflict = QualityConflict(
                            requestedQuality = "4K",
                            recommendedQuality = "1080p",
                            requiredBitrateBps = 25_000_000L,
                            estimatedBitrateBps = 12_000_000L
                        ),
                        onSwitchRecommended = { switchedQuality = true },
                        onContinueAnyway = {},
                        onDismiss = {}
                    )
                }
            }
        }

        composeTestRule.onNodeWithTag("tv_quality_conflict_dialog").assertIsDisplayed()
        composeTestRule.onNodeWithTag("tv_conflict_switch_button").performClick()
        assertTrue(switchedQuality)
    }

    @Test
    fun `tv hud timecode pill toggles between elapsed and remaining time on click`() {
        var remainingMode by mutableStateOf(false)
        val uiState = PlayerUiState(
            mediaTitle = "Severance",
            mediaType = MediaType.TV_SERIES,
            isPlaying = true,
            controlsVisible = true,
            currentPositionMs = 45_000L,
            durationMs = 2_400_000L
        )

        composeTestRule.setContent {
            CompositionLocalProvider(LocalHeroMoodState provides remember { HeroMoodState() }) {
                EuthopiarTheme {
                    TvPlayerHudOverlay(
                        uiState = uiState,
                        isTvSeries = true,
                        showRemainingTime = remainingMode,
                        onToggleRemainingTime = { remainingMode = !remainingMode },
                        onTogglePlayPause = {},
                        onNextEpisode = {},
                        onOpenAudio = {},
                        onOpenSubtitles = {},
                        onOpenSources = {},
                        onOpenEpisodes = {},
                        onOpenSettings = {},
                        onScrubStart = {},
                        onScrubProgress = {},
                        onScrubEnd = {},
                        onInteraction = {},
                        playPauseFocusRequester = FocusRequester(),
                        scrubberFocusRequester = FocusRequester()
                    )
                }
            }
        }

        composeTestRule.onNodeWithTag("tv_hud_timecode_pill").assertIsDisplayed()
        composeTestRule.onNodeWithText("00:45 / 40:00").assertIsDisplayed()

        composeTestRule.onNodeWithTag("tv_hud_timecode_pill").performClick()
        composeTestRule.waitForIdle()

        assertTrue(remainingMode)
        composeTestRule.onNodeWithText("-39:15").assertIsDisplayed()
    }

    @OptIn(ExperimentalTestApi::class)
    @Test
    fun `side drawer option row dismisses drawer on dpad left`() {
        var dismissed = false
        val rowFocusRequester = FocusRequester()

        composeTestRule.setContent {
            CompositionLocalProvider(LocalHeroMoodState provides remember { HeroMoodState() }) {
                EuthopiarTheme {
                    TvDrawerOptionRow(
                        title = "Test Option",
                        subtitle = "Subtitle",
                        isSelected = false,
                        onClick = {},
                        onDismiss = { dismissed = true },
                        modifier = Modifier
                            .testTag("tv_test_drawer_row")
                            .focusRequester(rowFocusRequester)
                    )
                }
            }
        }

        composeTestRule.runOnIdle {
            rowFocusRequester.requestFocus()
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("tv_test_drawer_row").assertIsDisplayed()
        composeTestRule.onNodeWithTag("tv_test_drawer_row").performKeyInput {
            pressKey(Key.DirectionLeft)
        }
        assertTrue(dismissed)
    }

    @Test
    fun `episodes sheet horizontal season navigation updates season without error`() {
        var activeSeason by mutableStateOf(1)
        val ep1 = EpisodeItem(
            id = "e1",
            title = "Pilot",
            seasonNumber = 1,
            episodeNumber = 1,
            data = "ep1",
            description = "The mystery begins.",
            duration = "54m"
        )
        val ep2 = EpisodeItem(
            id = "e2",
            title = "The Return",
            seasonNumber = 2,
            episodeNumber = 1,
            data = "ep2",
            description = "Season two begins.",
            duration = "58m"
        )

        composeTestRule.setContent {
            CompositionLocalProvider(LocalHeroMoodState provides remember { HeroMoodState() }) {
                EuthopiarTheme {
                    TvCinemaEpisodesSheet(
                        uiState = PlayerUiState(
                            mediaTitle = "Dark",
                            seasonNumber = 1,
                            episodeNumber = 1,
                            selectedSeasonForSelector = activeSeason,
                            availableSeasons = listOf(1, 2),
                            availableEpisodes = listOf(ep1, ep2)
                        ),
                        onSelectSeason = { activeSeason = it },
                        onSelectEpisode = {},
                        onDismiss = {}
                    )
                }
            }
        }

        composeTestRule.onNodeWithTag("tv_player_episodes_sheet").assertIsDisplayed()
        composeTestRule.onNodeWithText("Season 2").performClick()
        composeTestRule.waitForIdle()

        assertEquals(2, activeSeason)
        composeTestRule.onNodeWithTag("tv_episode_card_s2_e1").assertIsDisplayed()
    }

    @Test
    fun `single-season show omits season bar and displays episode cards directly`() {
        val ep1 = EpisodeItem(
            id = "e1",
            title = "Pilot",
            seasonNumber = 1,
            episodeNumber = 1,
            data = "ep1",
            description = "The single season story begins.",
            duration = "54m"
        )
        composeTestRule.setContent {
            CompositionLocalProvider(LocalHeroMoodState provides remember { HeroMoodState() }) {
                EuthopiarTheme {
                    TvCinemaEpisodesSheet(
                        uiState = PlayerUiState(
                            mediaTitle = "Chernobyl",
                            seasonNumber = 1,
                            episodeNumber = 1,
                            selectedSeasonForSelector = 1,
                            availableSeasons = listOf(1),
                            availableEpisodes = listOf(ep1)
                        ),
                        onSelectSeason = {},
                        onSelectEpisode = {},
                        onDismiss = {}
                    )
                }
            }
        }

        composeTestRule.onNodeWithTag("tv_player_episodes_sheet").assertIsDisplayed()
        composeTestRule.onNodeWithText("Season 1").assertDoesNotExist()
        composeTestRule.onNodeWithTag("tv_episode_card_s1_e1").assertIsDisplayed()
    }

    @Test
    fun `pre-play filter strip displays Any Quality label and immediate poster`() {
        composeTestRule.setContent {
            CompositionLocalProvider(LocalHeroMoodState provides remember { HeroMoodState() }) {
                EuthopiarTheme {
                    TvPrePlaySourceSelectionScreen(
                        uiState = PlayerUiState(
                            mediaTitle = "Interstellar",
                            releaseYear = 2014,
                            availableServers = listOf(
                                makeServer(id = "s1", serverName = "Direct Stream 4K", resolution = "4K")
                            )
                        ),
                        streamsUiState = StreamsUiState(),
                        onSelectServer = {},
                        onPauseAutoPlay = {},
                        onRetrySearch = {},
                        onBack = {},
                        installedScrapersOverride = emptyList()
                    )
                }
            }
        }

        composeTestRule.onNodeWithText("Any Quality").assertIsDisplayed()
        composeTestRule.onNodeWithTag("tv_source_row_s1").assertIsDisplayed()
        composeTestRule.onNodeWithTag("tv_pre_play_poster").assertIsDisplayed()
    }

    @Test
    fun `tv player focusable scrubber displays seek tooltip when scrubbing`() {
        composeTestRule.setContent {
            CompositionLocalProvider(LocalHeroMoodState provides remember { HeroMoodState() }) {
                EuthopiarTheme {
                    TvPlayerHudOverlay(
                        uiState = PlayerUiState(
                            mediaTitle = "Interstellar",
                            currentPositionMs = 60_000L,
                            durationMs = 3_600_000L,
                            isScrubbing = true,
                            scrubPositionMs = 90_000L,
                            controlsVisible = true
                        ),
                        isTvSeries = false,
                        showRemainingTime = false,
                        onToggleRemainingTime = {},
                        onTogglePlayPause = {},
                        onNextEpisode = {},
                        onOpenAudio = {},
                        onOpenSubtitles = {},
                        onOpenSources = {},
                        onOpenEpisodes = {},
                        onOpenSettings = {},
                        onScrubStart = {},
                        onScrubProgress = {},
                        onScrubEnd = {},
                        onInteraction = {},
                        playPauseFocusRequester = FocusRequester(),
                        scrubberFocusRequester = FocusRequester()
                    )
                }
            }
        }

        composeTestRule.onNodeWithTag("tv_scrubber_seek_tooltip").assertIsDisplayed()
    }

    @OptIn(ExperimentalTestApi::class)
    @Test
    fun `scrubber previews seek on dpad right without immediate commit and commits on dpad center`() {
        var timeline by mutableStateOf(
            TvPlaybackTimeline(
                currentPositionMs = 60_000L,
                durationMs = 3_600_000L,
                isScrubbing = false,
                scrubPositionMs = 60_000L
            )
        )
        var settleCalledWith: Long? = null
        var endCalledWith: Long? = null
        val scrubberFocusRequester = FocusRequester()

        composeTestRule.setContent {
            CompositionLocalProvider(LocalHeroMoodState provides remember { HeroMoodState() }) {
                EuthopiarTheme {
                    TvPlayerHudOverlay(
                        uiState = PlayerUiState(
                            mediaTitle = "Interstellar",
                            durationMs = 3_600_000L,
                            controlsVisible = true
                        ),
                        isTvSeries = false,
                        showRemainingTime = false,
                        onToggleRemainingTime = {},
                        onTogglePlayPause = {},
                        onNextEpisode = {},
                        onOpenAudio = {},
                        onOpenSubtitles = {},
                        onOpenSources = {},
                        onOpenEpisodes = {},
                        onOpenSettings = {},
                        onScrubStart = { pos ->
                            timeline = timeline.copy(isScrubbing = true, scrubPositionMs = pos)
                        },
                        onScrubProgress = { pos ->
                            timeline = timeline.copy(isScrubbing = true, scrubPositionMs = pos)
                        },
                        onScrubSettle = { pos ->
                            settleCalledWith = pos
                        },
                        onScrubEnd = { pos ->
                            endCalledWith = pos
                            timeline = timeline.copy(currentPositionMs = pos, isScrubbing = false, scrubPositionMs = pos)
                        },
                        onInteraction = {},
                        playPauseFocusRequester = FocusRequester(),
                        scrubberFocusRequester = scrubberFocusRequester,
                        timelineProvider = { timeline }
                    )
                }
            }
        }

        composeTestRule.runOnIdle { scrubberFocusRequester.requestFocus() }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("tv_player_scrubber").performKeyInput {
            pressKey(Key.DirectionRight)
        }
        composeTestRule.waitForIdle()

        assertTrue(timeline.isScrubbing)
        assertEquals(70_000L, timeline.scrubPositionMs)
        assertEquals(70_000L, settleCalledWith)
        assertNull("KeyUp must use debounced settle rather than immediate seek", endCalledWith)

        composeTestRule.onNodeWithTag("tv_player_scrubber").performKeyInput {
            pressKey(Key.DirectionCenter)
        }
        composeTestRule.waitForIdle()

        assertEquals(70_000L, endCalledWith)
        assertFalse(timeline.isScrubbing)
    }

    @OptIn(ExperimentalTestApi::class)
    @Test
    fun `timecode pill traps horizontal and upward focus and routes down back to scrubber`() {
        val scrubberFocusRequester = FocusRequester()
        composeTestRule.setContent {
            CompositionLocalProvider(LocalHeroMoodState provides remember { HeroMoodState() }) {
                EuthopiarTheme {
                    TvPlayerHudOverlay(
                        uiState = PlayerUiState(
                            mediaTitle = "Interstellar",
                            currentPositionMs = 60_000L,
                            durationMs = 3_600_000L,
                            controlsVisible = true
                        ),
                        isTvSeries = false,
                        showRemainingTime = false,
                        onToggleRemainingTime = {},
                        onTogglePlayPause = {},
                        onNextEpisode = {},
                        onOpenAudio = {},
                        onOpenSubtitles = {},
                        onOpenSources = {},
                        onOpenEpisodes = {},
                        onOpenSettings = {},
                        onScrubStart = {},
                        onScrubProgress = {},
                        onScrubEnd = {},
                        onInteraction = {},
                        playPauseFocusRequester = FocusRequester(),
                        scrubberFocusRequester = scrubberFocusRequester
                    )
                }
            }
        }

        composeTestRule.runOnIdle { scrubberFocusRequester.requestFocus() }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("tv_player_scrubber").performKeyInput { pressKey(Key.DirectionUp) }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("tv_hud_timecode_pill").assertIsFocused()

        composeTestRule.onNodeWithTag("tv_hud_timecode_pill").performKeyInput { pressKey(Key.DirectionLeft) }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("tv_hud_timecode_pill").assertIsFocused()

        composeTestRule.onNodeWithTag("tv_hud_timecode_pill").performKeyInput { pressKey(Key.DirectionRight) }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("tv_hud_timecode_pill").assertIsFocused()

        composeTestRule.onNodeWithTag("tv_hud_timecode_pill").performKeyInput { pressKey(Key.DirectionUp) }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("tv_hud_timecode_pill").assertIsFocused()

        composeTestRule.onNodeWithTag("tv_hud_timecode_pill").performKeyInput { pressKey(Key.DirectionDown) }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("tv_player_scrubber").assertIsFocused()
    }

    @OptIn(ExperimentalTestApi::class)
    @Test
    fun `pre-play empty filtered list routes play now down safely to reset filters cta`() {
        val server1080 = makeServer(id = "srv_1080", serverName = "Movie 1080p", resolution = "1080p")
        val uiState = PlayerUiState(
            mediaTitle = "Interstellar",
            mediaType = MediaType.MOVIE,
            isPrePlaySourceSelectionActive = true,
            availableServers = listOf(server1080),
            prePlayBestServer = server1080,
            isPrePlayAutoPlayPaused = false,
            isSearchingStreams = false
        )

        composeTestRule.setContent {
            CompositionLocalProvider(LocalHeroMoodState provides remember { HeroMoodState() }) {
                EuthopiarTheme {
                    TvPrePlaySourceSelectionScreen(
                        uiState = uiState,
                        streamsUiState = StreamsUiState(),
                        onSelectServer = {},
                        onPauseAutoPlay = {},
                        onRetrySearch = {},
                        onBack = {},
                        installedScrapersOverride = emptyList()
                    )
                }
            }
        }

        composeTestRule.mainClock.advanceTimeBy(150L)
        composeTestRule.waitForIdle()
        // Filter to 4K (0 matching results while 1080p exists)
        composeTestRule.onNodeWithTag("tv_quality_tab_4K").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("tv_pre_play_empty_state").assertIsDisplayed()

        // Navigate back to Play Now and press Down: must focus Reset Filters without crashing
        composeTestRule.onNodeWithTag("tv_quality_tab_All").performKeyInput { pressKey(Key.DirectionLeft) }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("tv_pre_play_play_now_button").assertIsFocused()
        composeTestRule.onNodeWithTag("tv_pre_play_play_now_button").performKeyInput { pressKey(Key.DirectionDown) }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Reset Filters").assertIsFocused()
    }
}
