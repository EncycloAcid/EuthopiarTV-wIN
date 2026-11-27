package com.euthopiar.ui.components

import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.focusRestorer
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsNotFocused
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.unit.dp
import com.euthopiar.ui.navigation.AdaptiveNavigationRail
import com.euthopiar.core.model.MediaItem
import com.euthopiar.core.model.MediaType
import com.euthopiar.core.model.ReleaseStatus
import com.euthopiar.data.local.PlaybackHistoryEntity
import com.euthopiar.data.preferences.Top10Style
import com.euthopiar.ui.longpress.LongPressHost
import com.euthopiar.ui.longpress.LongPressSheetStyle
import com.euthopiar.ui.longpress.SheetActions
import com.euthopiar.ui.longpress.UserReaction
import com.euthopiar.ui.longpress.toSheetItem
import com.euthopiar.ui.theme.EuthopiarTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@OptIn(ExperimentalTestApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w960dp-h540dp-land-television-notouch")
class TvHorizontalCatalogueRailsTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun tvHorizontalMediaCard_revealsMetadataImdbAndTwoLineSummaryOnFocus() {
        val item = MediaItem(
            id = "95396",
            title = "Severance",
            url = "",
            posterUrl = "https://image.tmdb.org/t/p/w500/poster.jpg",
            backdropUrl = "https://image.tmdb.org/t/p/w780/backdrop.jpg",
            logoUrl = "https://image.tmdb.org/t/p/w500/logo.png",
            description = "Mark leads a team of office workers whose memories have been surgically divided between work and personal lives.",
            rating = "8.72",
            year = 2022,
            type = MediaType.TV_SERIES,
            releaseStatus = ReleaseStatus.IN_CINEMAS
        )

        var cardFocused by mutableStateOf(false)
        composeTestRule.setContent {
            EuthopiarTheme {
                val cardRequester = remember { FocusRequester() }
                val otherRequester = remember { FocusRequester() }

                LaunchedEffect(cardFocused) {
                    withFrameNanos { }
                    runCatching {
                        if (cardFocused) cardRequester.requestFocus() else otherRequester.requestFocus()
                    }
                }

                Column {
                    TvHorizontalMediaCard(
                        item = item,
                        onClick = {},
                        modifier = Modifier.focusRequester(cardRequester)
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "Other",
                        modifier = Modifier
                            .focusRequester(otherRequester)
                            .tvClickable(onClick = {})
                    )
                }
            }
        }
        composeTestRule.waitForIdle()

        // IN CINEMAS top notch is always visible without cluttering card metadata
        composeTestRule.onNodeWithText("IN CINEMAS").assertIsDisplayed()

        // Move focus onto card -> type, year, x.x/10 IMDb score, and summary emerge
        cardFocused = true
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithContentDescription("IMDb").assertIsDisplayed()
        composeTestRule.onNodeWithText("Series · 2022").assertIsDisplayed()
        composeTestRule.onNodeWithText("8.7/10").assertIsDisplayed()
        composeTestRule.onNodeWithText(
            "Mark leads a team of office workers whose memories have been surgically divided between work and personal lives."
        ).assertIsDisplayed()
    }

    @Test
    fun tvContinueWatchingRow_rendersClearAllButtonSeasonEpisodeNotchAndTimeLeftOnFocus() {
        val cwItem = PlaybackHistoryEntity(
            id = "default_user::tmdb::1396::s1e3",
            mediaId = "1396",
            title = "Breaking Bad",
            episodeTitle = "And the Bag's in the River",
            seasonNumber = 1,
            episodeNumber = 3,
            posterUrl = "https://image.tmdb.org/t/p/w500/bb.jpg",
            backdropUrl = "https://image.tmdb.org/t/p/w780/bb_bg.jpg",
            currentPositionMs = 15 * 60_000L,
            durationMs = 45 * 60_000L,
            mediaType = "tv"
        )
        var cleared = false

        composeTestRule.setContent {
            EuthopiarTheme {
                ContinueWatchingRow(
                    items = listOf(cwItem),
                    onItemClick = {},
                    onDeleteItem = {},
                    onClearAll = { cleared = true },
                    onItemLongClick = {}
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("Clear All").assertIsDisplayed()
        composeTestRule.onNodeWithText("Remove 1 item").assertIsDisplayed()
        composeTestRule.onNodeWithText("S1 · E3").assertIsDisplayed()

        // Request focus onto the Continue Watching card to verify focus reveal & time left
        composeTestRule.onNodeWithContentDescription("Breaking Bad")
            .performSemanticsAction(SemanticsActions.RequestFocus)
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("30 min left").assertExists()

        // Clicking the in-rail Clear All utility card opens confirmation dialog and triggers callback
        composeTestRule.onNodeWithContentDescription("Clear All Continue Watching (1 item)")
            .performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("Clear Continue Watching?").assertIsDisplayed()
        composeTestRule.onAllNodesWithText("Clear All").onLast().performClick()
        composeTestRule.waitForIdle()

        assertTrue(cleared)
    }

    @Test
    fun tvTopTenRow_rendersHorizontalRankCardsAndSupportsClickAndLongClick() {
        val topItem = MediaItem(
            id = "550",
            title = "Fight Club",
            url = "",
            posterUrl = "https://image.tmdb.org/t/p/w500/fc.jpg",
            backdropUrl = "https://image.tmdb.org/t/p/w780/fc_bg.jpg",
            logoUrl = "https://image.tmdb.org/t/p/w500/fc_logo.png",
            description = "An insomniac office worker forms an underground fight club.",
            rating = "8.8",
            year = 1999,
            type = MediaType.MOVIE
        )
        var clickedCount = 0
        var longClickedCount = 0

        composeTestRule.setContent {
            EuthopiarTheme {
                TopTenRow(
                    title = "Top 10 today",
                    items = listOf(topItem),
                    style = Top10Style.PosterTinted,
                    onItemClick = { clickedCount++ },
                    onItemLongClick = { longClickedCount++ }
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithContentDescription("Rank 1, Fight Club").assertExists()
        composeTestRule.onNodeWithContentDescription("Fight Club").performClick()
        assertEquals(1, clickedCount)

        composeTestRule.onNodeWithContentDescription("Fight Club").performTouchInput {
            longClick()
        }
        assertEquals(1, longClickedCount)
    }

    @Test
    fun tvQuickActionsDialog_supportsRemoveFromContinueWatchingAction() {
        val cwItem = PlaybackHistoryEntity(
            id = "default_user::tmdb::60059::s2e4",
            mediaId = "60059",
            title = "Better Call Saul",
            episodeTitle = "Talk",
            seasonNumber = 2,
            episodeNumber = 4,
            posterUrl = "https://image.tmdb.org/t/p/w500/bcs.jpg",
            backdropUrl = "https://image.tmdb.org/t/p/w780/bcs_bg.jpg",
            currentPositionMs = 600_000L,
            durationMs = 2_400_000L,
            mediaType = "tv"
        )
        val media = MediaItem(
            id = "60059",
            title = "Better Call Saul",
            url = "",
            posterUrl = cwItem.posterUrl,
            backdropUrl = cwItem.backdropUrl,
            type = MediaType.TV_SERIES
        )
        var removed = false
        var dismissed = false

        composeTestRule.setContent {
            EuthopiarTheme {
                LongPressHost(
                    item = media.toSheetItem(history = cwItem, inWatchlist = false, reaction = UserReaction.NONE),
                    style = LongPressSheetStyle.HERO_PEEK,
                    actions = SheetActions(
                        onPlay = {},
                        onToggleWatchlist = {},
                        onShare = {},
                        onOpenDetails = {},
                        onRemoveContinueWatching = { removed = true }
                    ),
                    onDismiss = { dismissed = true }
                )
            }
        }
        composeTestRule.mainClock.advanceTimeBy(150)
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("25% watched").assertIsDisplayed()
        composeTestRule.onNodeWithText("Details").assertIsDisplayed()
        composeTestRule.onNodeWithText("My List").assertIsDisplayed()
        composeTestRule.onNodeWithText("Resume").assertIsFocused()
        composeTestRule.onNodeWithText("Remove").assertIsDisplayed()
        composeTestRule.onNodeWithText("Remove").performClick()
        composeTestRule.waitForIdle()

        assertTrue(removed)
        assertTrue(dismissed)
    }

    @OptIn(ExperimentalComposeUiApi::class)
    @Test
    fun navigationRailReturnRight_restoresExactCatalogRowItemInsteadOfTopRow() {
        val topItem = MediaItem(
            id = "top_1",
            title = "Trending Lead",
            url = "",
            posterUrl = "",
            backdropUrl = "",
            type = MediaType.MOVIE
        )
        val lowerItem = MediaItem(
            id = "lower_1",
            title = "In Cinemas Hope",
            url = "",
            posterUrl = "",
            backdropUrl = "",
            type = MediaType.MOVIE
        )

        composeTestRule.setContent {
            val contentRootRequester = remember { FocusRequester() }
            val focusMemory = remember { TvRouteFocusMemory().apply { activeRoute = "home" } }
            EuthopiarTheme {
                Box(modifier = Modifier.fillMaxSize()) {
                    CompositionLocalProvider(LocalTvContentFocusMemory provides focusMemory) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(start = 120.dp)
                                .focusRequester(contentRootRequester)
                                .focusRestorer()
                                .focusGroup()
                        ) {
                            TvHorizontalMediaCard(
                                item = topItem,
                                onClick = {}
                            )
                            Spacer(modifier = Modifier.height(24.dp))
                            TvHorizontalMediaCard(
                                item = lowerItem,
                                onClick = {}
                            )
                        }
                    }

                    AdaptiveNavigationRail(
                        currentRoute = "home",
                        onTabSelected = {},
                        isVisible = true,
                        contentFocusRequester = contentRootRequester,
                        contentFocusMemory = focusMemory,
                        modifier = Modifier.align(Alignment.CenterStart)
                    )
                }
            }
        }

        composeTestRule.onNodeWithContentDescription("In Cinemas Hope")
            .performSemanticsAction(SemanticsActions.RequestFocus)
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithContentDescription("In Cinemas Hope").assertIsFocused()

        // Move Left into Left Navigation Rail
        composeTestRule.onRoot().performKeyInput { pressKey(Key.DirectionLeft) }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithContentDescription("In Cinemas Hope").assertIsNotFocused()
        composeTestRule.onNodeWithContentDescription("Trending Lead").assertIsNotFocused()

        // Press Right back into content: must return to lower row item, NOT jump up to top row
        composeTestRule.onRoot().performKeyInput { pressKey(Key.DirectionRight) }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithContentDescription("In Cinemas Hope").assertIsFocused()
        composeTestRule.onNodeWithContentDescription("Trending Lead").assertIsNotFocused()
    }

    @Test
    fun continueWatchingClearAllDialog_backKeyDismissesCleanlyAndRestoresClearAllFocus() {
        val cwItem = PlaybackHistoryEntity(
            id = "cw_back_1",
            mediaId = "cw_back_1",
            title = "House M.D.",
            episodeTitle = "Pilot",
            seasonNumber = 1,
            episodeNumber = 1,
            posterUrl = null,
            backdropUrl = null,
            currentPositionMs = 600_000L,
            durationMs = 2_400_000L
        )
        var cleared = false

        composeTestRule.setContent {
            EuthopiarTheme {
                ContinueWatchingRow(
                    items = listOf(cwItem),
                    onItemClick = {},
                    onClearAll = { cleared = true }
                )
            }
        }
        composeTestRule.waitForIdle()

        val clearAllCard = composeTestRule.onNodeWithContentDescription("Clear All Continue Watching (1 item)")
        clearAllCard.performSemanticsAction(SemanticsActions.RequestFocus)
        composeTestRule.waitForIdle()
        clearAllCard.performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("Clear Continue Watching?").assertIsDisplayed()
        composeTestRule.onNodeWithText("Cancel").assertIsFocused()

        // Pressing Back must dismiss the modal instead of stripping button focus and leaving it stuck
        composeTestRule.onNodeWithText("Cancel").performKeyInput { pressKey(Key.Back) }
        composeTestRule.waitForIdle()

        assertTrue(
            "Clear Continue Watching? dialog should close immediately on Key.Back",
            composeTestRule.onAllNodesWithText("Clear Continue Watching?").fetchSemanticsNodes().isEmpty()
        )
        assertTrue("Back dismiss must not invoke destructive clear callback", !cleared)
        clearAllCard.assertIsFocused()
    }

    @Test
    fun heroMoodSurfacePalette_syncsDialogsToHeroMood() {
        val warmMood = androidx.compose.ui.graphics.Color(0xFF8B1D24)
        val coolMood = androidx.compose.ui.graphics.Color(0xFF1D4ED8)

        val warmDark = com.euthopiar.ui.theme.GlassDefaults.resolveHeroMoodSurfacePalette(
            moodColor = warmMood,
            isAmoled = false
        )
        val coolDark = com.euthopiar.ui.theme.GlassDefaults.resolveHeroMoodSurfacePalette(
            moodColor = coolMood,
            isAmoled = false
        )
        val warmAmoled = com.euthopiar.ui.theme.GlassDefaults.resolveHeroMoodSurfacePalette(
            moodColor = warmMood,
            isAmoled = true
        )

        assertTrue(
            "Hero mood sheen must adapt between warm and cool slides",
            warmDark.sheenColor != coolDark.sheenColor
        )
        assertTrue(
            "Dialog obsidian fill must adapt subtly to active Hero mood",
            warmDark.solidSurfaceColor != coolDark.solidSurfaceColor
        )
        assertTrue(
            "AMOLED glass surface must remain darker than standard obsidian surface",
            warmAmoled.solidSurfaceColor.red <= warmDark.solidSurfaceColor.red &&
                warmAmoled.solidSurfaceColor.blue <= warmDark.solidSurfaceColor.blue
        )
    }

    @Test
    fun heroCarousel_pausesWhileHeroFocusedAndResumesAfterFocusLeavesHero() {
        val slides = listOf(
            MediaItem(
                id = "slide_1",
                title = "Slide One",
                url = "",
                posterUrl = "",
                backdropUrl = "",
                type = MediaType.MOVIE
            ),
            MediaItem(
                id = "slide_2",
                title = "Slide Two",
                url = "",
                posterUrl = "",
                backdropUrl = "",
                type = MediaType.MOVIE
            )
        )
        var initialPage = -1
        var latestPage = -1
        val externalFocusRequester = FocusRequester()

        composeTestRule.mainClock.autoAdvance = false
        try {
            composeTestRule.setContent {
                EuthopiarTheme {
                    Column {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .focusRequester(externalFocusRequester)
                                .focusable()
                        )
                        val pagerState = androidx.compose.foundation.pager.rememberPagerState(
                            initialPage = (1000 / 2) * slides.size,
                            pageCount = { slides.size * 1000 }
                        )
                        if (initialPage < 0) {
                            initialPage = pagerState.currentPage
                        }
                        latestPage = pagerState.currentPage
                        HeroCarousel(
                            items = slides,
                            pagerState = pagerState,
                            onPlayClick = { _, _ -> },
                            onDetailsClick = {},
                            onBookmarkClick = {}
                        )
                    }
                }
            }
            composeTestRule.mainClock.advanceTimeBy(150L)

            // Focus inside Hero must pause auto-advance indefinitely while reading/acting on Hero controls
            composeTestRule.onRoot().performKeyInput { pressKey(Key.DirectionDown) }
            composeTestRule.onRoot().performKeyInput { pressKey(Key.DirectionRight) }
            composeTestRule.mainClock.advanceTimeBy(11_500L)

            assertEquals(
                "Hero carousel must pause auto-advance while Hero controls hold focus",
                initialPage,
                latestPage
            )

            // Once focus moves out of Hero controls, auto-advance resumes normally
            composeTestRule.runOnUiThread { externalFocusRequester.requestFocus() }
            composeTestRule.mainClock.advanceTimeBy(11_500L)

            assertEquals(
                "Hero carousel must resume auto-advance after focus leaves Hero controls",
                initialPage + 1,
                latestPage
            )
        } finally {
            composeTestRule.mainClock.autoAdvance = true
        }
    }

    @Test
    fun homeContent_teardownAndReturnFromDetailsOrPlayer_restoresExactCardInsteadOfNavRail() {
        val topRow = com.euthopiar.core.model.CatalogRow(
            title = "Trending Movies",
            items = listOf(MediaItem(id = "top_1", title = "Trending Lead", url = "", posterUrl = null, type = MediaType.MOVIE))
        )
        val lowerRow = com.euthopiar.core.model.CatalogRow(
            title = "Popular Movies",
            items = listOf(
                MediaItem(id = "low_1", title = "Lower Neighbour", url = "", posterUrl = null, type = MediaType.MOVIE),
                MediaItem(
                    id = "low_2",
                    title = "In Cinemas Hope",
                    url = "",
                    posterUrl = null,
                    type = MediaType.MOVIE,
                    releaseStatus = ReleaseStatus.IN_CINEMAS
                )
            )
        )

        var currentScreen by mutableStateOf("home")
        val focusMemory = TvRouteFocusMemory()
        val fallbackRequester = FocusRequester()

        composeTestRule.setContent {
            EuthopiarTheme {
                val navBarVisible = remember { mutableStateOf(true) }
                CompositionLocalProvider(
                    com.euthopiar.ui.navigation.LocalNavbarVisible provides navBarVisible,
                    LocalTvContentFocusMemory provides focusMemory
                ) {
                    val isFullscreen = currentScreen == "details" || currentScreen == "player"
                    val isReturningHome = !isFullscreen &&
                        focusMemory.hasSavedFocusTarget("home") &&
                        focusMemory.isPendingRestore("home")

                    val pendingVer = focusMemory.pendingRestoreVersion("home")
                    LaunchedEffect(currentScreen, pendingVer) {
                        if (currentScreen == "home" && focusMemory.isPendingRestore("home")) {
                            withFrameNanos { }
                            var restored = focusMemory.tryRestoreExactForRoute("home")
                            var attempts = 6
                            while (!restored && attempts > 0 && focusMemory.isPendingRestore("home")) {
                                withFrameNanos { }
                                restored = focusMemory.tryRestoreExactForRoute("home")
                                attempts--
                            }
                            if (!restored && focusMemory.isPendingRestore("home")) {
                                focusMemory.restoreFallbackForRoute("home")
                            }
                        }
                    }

                    Box(modifier = Modifier.fillMaxSize()) {
                        if (currentScreen == "home") {
                            CompositionLocalProvider(LocalTvContentFocusRoute provides "home") {
                                Column(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(start = 104.dp)
                                        .focusRequester(fallbackRequester)
                                        .focusRestorer()
                                        .focusGroup()
                                ) {
                                    ContentRow(
                                        row = topRow,
                                        rowFocusKey = "row_top",
                                        onItemClick = {}
                                    )
                                    Spacer(modifier = Modifier.height(12.dp))
                                    ContentRow(
                                        row = lowerRow,
                                        rowFocusKey = "row_lower",
                                        onItemClick = { currentScreen = "details" }
                                    )
                                }
                            }
                        } else {
                            Box(modifier = Modifier.fillMaxSize()) {
                                Text(text = "Details Screen")
                            }
                        }

                        if (!isFullscreen) {
                            AdaptiveNavigationRail(
                                currentRoute = "home",
                                onTabSelected = {},
                                isVisible = navBarVisible.value,
                                suppressFocus = isReturningHome,
                                contentFocusRequester = fallbackRequester,
                                contentFocusMemory = focusMemory,
                                modifier = Modifier.align(Alignment.CenterStart)
                            )
                        }
                    }
                }
            }
        }
        composeTestRule.waitForIdle()

        // Focus lower-row second card and open Media Details (fullscreen route drops Home + Rail from composition)
        val targetCard = composeTestRule.onNodeWithContentDescription("In Cinemas Hope")
        targetCard.performSemanticsAction(SemanticsActions.RequestFocus)
        composeTestRule.waitForIdle()
        targetCard.assertIsFocused()

        targetCard.performClick()
        composeTestRule.waitForIdle()
        assertEquals("details", currentScreen)

        // Simulate popping back from Media Details -> Player -> Home
        focusMemory.markPendingRestore("home")
        currentScreen = "home"
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithContentDescription("In Cinemas Hope").assertIsFocused()
        composeTestRule.onNodeWithContentDescription("Trending Lead").assertIsNotFocused()
    }

    @Test
    fun homeContent_holdPopupDismissed_restoresFocusedCardInsteadOfNavRail() {
        val sampleItem = MediaItem(
            id = "cw_hold_target",
            title = "Severance",
            url = "",
            posterUrl = null,
            type = MediaType.TV_SERIES
        )
        val row = com.euthopiar.core.model.CatalogRow(
            title = "Featured Series",
            items = listOf(
                MediaItem(id = "other_1", title = "Other Show", url = "", posterUrl = null, type = MediaType.MOVIE),
                sampleItem
            )
        )
        var quickActionItem by mutableStateOf<MediaItem?>(null)
        val focusMemory = TvRouteFocusMemory()
        val fallbackRequester = FocusRequester()

        composeTestRule.setContent {
            EuthopiarTheme {
                val navBarVisible = remember { mutableStateOf(true) }
                CompositionLocalProvider(
                    com.euthopiar.ui.navigation.LocalNavbarVisible provides navBarVisible,
                    LocalTvContentFocusMemory provides focusMemory,
                    LocalTvContentFocusRoute provides "home"
                ) {
                    var wasOpen by remember { mutableStateOf(false) }
                    val isWindowFocused = androidx.compose.ui.platform.LocalWindowInfo.current.isWindowFocused
                    LaunchedEffect(quickActionItem, isWindowFocused) {
                        if (wasOpen && quickActionItem == null && isWindowFocused) {
                            focusMemory.markPendingRestore("home")
                            withFrameNanos { }
                            if (!focusMemory.tryRestoreExactForRoute("home")) {
                                focusMemory.restoreFallbackForRoute("home")
                            }
                            wasOpen = false
                        } else if (quickActionItem != null) {
                            wasOpen = true
                        }
                    }

                    Box(modifier = Modifier.fillMaxSize()) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(start = 104.dp)
                                .focusRequester(fallbackRequester)
                                .focusRestorer()
                                .focusGroup()
                        ) {
                            ContentRow(
                                row = row,
                                rowFocusKey = "row_featured",
                                onItemClick = {},
                                onItemLongClick = { quickActionItem = it }
                            )
                        }

                        AdaptiveNavigationRail(
                            currentRoute = "home",
                            onTabSelected = {},
                            isVisible = navBarVisible.value,
                            contentFocusRequester = fallbackRequester,
                            contentFocusMemory = focusMemory,
                            modifier = Modifier.align(Alignment.CenterStart)
                        )

                        quickActionItem?.let { item ->
                            val sheetActions = SheetActions(
                                onPlay = { quickActionItem = null },
                                onToggleWatchlist = {},
                                onShare = {},
                                onDownload = {},
                                onOpenDetails = {},
                                onNotInterested = { quickActionItem = null }
                            )
                            LongPressHost(
                                item = item.toSheetItem(null, inWatchlist = false, reaction = UserReaction.NONE),
                                style = LongPressSheetStyle.GLASS_MENU,
                                actions = sheetActions,
                                onDismiss = { quickActionItem = null }
                            )
                        }
                    }
                }
            }
        }
        composeTestRule.waitForIdle()

        val targetCard = composeTestRule.onNodeWithContentDescription("Severance")
        targetCard.performSemanticsAction(SemanticsActions.RequestFocus)
        composeTestRule.waitForIdle()
        targetCard.assertIsFocused()

        targetCard.performKeyInput { pressKey(Key.Menu) }
        composeTestRule.waitForIdle()
        assertTrue("Hold Pop-up should open on Key.Menu", quickActionItem != null)

        // Dismiss Hold Pop-up (simulating Back dismiss from quick actions dialog)
        quickActionItem = null
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithContentDescription("Severance").assertIsFocused()
        composeTestRule.onNodeWithContentDescription("Other Show").assertIsNotFocused()
    }

    @Test
    fun tvRouteFocusMemory_whenExactItemRemovedOnReturn_fallsBackToRowSiblingThenHeroPlay() {
        var cwItems by mutableStateOf(
            listOf(
                PlaybackHistoryEntity(
                    id = "cw_a",
                    mediaId = "cw_a",
                    title = "Removed Show",
                    episodeTitle = null,
                    seasonNumber = null,
                    episodeNumber = null,
                    posterUrl = null,
                    backdropUrl = null,
                    currentPositionMs = 500_000L,
                    durationMs = 2_000_000L
                ),
                PlaybackHistoryEntity(
                    id = "cw_b",
                    mediaId = "cw_b",
                    title = "Surviving Sibling",
                    episodeTitle = null,
                    seasonNumber = null,
                    episodeNumber = null,
                    posterUrl = null,
                    backdropUrl = null,
                    currentPositionMs = 500_000L,
                    durationMs = 2_000_000L
                )
            )
        )
        val focusMemory = TvRouteFocusMemory()
        var pending by mutableStateOf(false)

        composeTestRule.setContent {
            EuthopiarTheme {
                CompositionLocalProvider(
                    LocalTvContentFocusMemory provides focusMemory,
                    LocalTvContentFocusRoute provides "home"
                ) {
                    LaunchedEffect(pending) {
                        if (pending) {
                            withFrameNanos { }
                            if (!focusMemory.tryRestoreExactForRoute("home")) {
                                focusMemory.restoreFallbackForRoute("home")
                            }
                            pending = false
                        }
                    }
                    Column(modifier = Modifier.fillMaxSize()) {
                        Box(
                            modifier = Modifier
                                .height(48.dp)
                                .tvClickable(
                                    focusKey = "hero:play",
                                    focusFallbackKey = "hero:controls",
                                    onClick = {}
                                )
                        ) {
                            Text("Play Hero")
                        }
                        ContinueWatchingRow(
                            items = cwItems,
                            onItemClick = {}
                        )
                    }
                }
            }
        }
        composeTestRule.waitForIdle()

        val removedCard = composeTestRule.onNodeWithContentDescription("Removed Show")
        removedCard.performSemanticsAction(SemanticsActions.RequestFocus)
        composeTestRule.waitForIdle()
        removedCard.assertIsFocused()

        // Removing the focused Continue Watching item should fall back to surviving sibling in CW row
        focusMemory.markPendingRestore("home")
        cwItems = listOf(cwItems[1])
        pending = true
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithContentDescription("Surviving Sibling").assertIsFocused()

        // Removing the entire Continue Watching row should fall back to Hero Play button cleanly
        focusMemory.markPendingRestore("home")
        cwItems = emptyList()
        pending = true
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("Play Hero").assertIsFocused()
    }
}
