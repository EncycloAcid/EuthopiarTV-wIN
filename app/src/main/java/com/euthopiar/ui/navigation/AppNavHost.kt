package com.euthopiar.ui.navigation

import androidx.compose.animation.*
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.focusRestorer
import androidx.compose.ui.graphics.graphicsLayer
import kotlinx.coroutines.delay
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavController
import androidx.navigation.NavHostController
import androidx.navigation.NavOptionsBuilder
import androidx.navigation.NavType
import androidx.navigation.compose.*
import androidx.navigation.navArgument
import androidx.lifecycle.Lifecycle
import android.os.SystemClock
import com.euthopiar.core.model.MediaItem
import com.euthopiar.core.registry.PluginRegistry
import com.euthopiar.ui.details.MediaDetailsScreen
import com.euthopiar.ui.home.HomeScreen
import com.euthopiar.ui.player.PlayerScreen
import com.euthopiar.ui.search.SearchScreen
import com.euthopiar.ui.walkthrough.WalkthroughCoordinator
import com.euthopiar.ui.components.AppSnackbarController
import com.euthopiar.ui.components.AppSnackbarHost
import com.euthopiar.ui.components.AppSnackbarHostState
import com.euthopiar.ui.components.LocalSnackbarController
import com.euthopiar.ui.components.LocalTvContentFocusMemory
import com.euthopiar.ui.components.LocalTvContentFocusRoute
import com.euthopiar.ui.components.TvRouteFocusMemory
import com.euthopiar.ui.profile.DetroitProfileUnlockDialog
import com.euthopiar.ui.profile.TvProfileSwitcherDialog
import com.euthopiar.ui.theme.*
import com.euthopiar.ui.util.findActivity
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import java.net.URLDecoder
import java.net.URLEncoder
import dev.chrisbanes.haze.rememberHazeState
import dev.chrisbanes.haze.hazeSource
import androidx.compose.ui.platform.LocalWindowInfo
import com.euthopiar.ui.icons.LucideIcons
import com.euthopiar.ui.components.EuthopiarGlassDialog

val LocalNavbarVisible = compositionLocalOf { mutableStateOf(true) }

private var lastNavigationEventTime = -100000L
private const val NAVIGATION_DEBOUNCE_MS = 500L

/**
 * Safely navigates to a target route, preventing duplicate backstack entries and multi-click spam.
 * 1. Checks if the current screen lifecycle is RESUMED (if it is transitioning away or paused, navigation is blocked).
 * 2. Applies a 500ms time-window debounce across the application.
 * 3. Enforces launchSingleTop = true so identical destinations cannot be pushed on top of each other.
 */
internal fun NavController.navigateSafely(
    route: String,
    builder: (NavOptionsBuilder.() -> Unit)? = null
) {
    val currentEntry = currentBackStackEntry
    if (currentEntry != null && currentEntry.lifecycle.currentState != Lifecycle.State.RESUMED) {
        return
    }

    val now = SystemClock.elapsedRealtime()
    if (now - lastNavigationEventTime < NAVIGATION_DEBOUNCE_MS) {
        return
    }
    lastNavigationEventTime = now

    navigate(route) {
        launchSingleTop = true
        builder?.invoke(this)
    }
}

/**
 * Computes directional scroll delta handling item boundary transitions and heterogeneous item sizes.
 * If currentIndex > previousIndex, user scrolled DOWN (content moved UP) past at least one item boundary,
 * so the delta is guaranteed positive and clamped to at least [thresholdPx].
 * If currentIndex < previousIndex, user scrolled UP (content moved DOWN) past at least one item boundary,
 * so the delta is guaranteed negative and clamped to at most -[thresholdPx].
 */
internal fun computeScrollDelta(
    currentIndex: Int,
    currentOffset: Int,
    previousIndex: Int,
    previousOffset: Int,
    itemDimension: Int,
    thresholdPx: Float
): Float {
    return if (currentIndex > previousIndex) {
        val estimatedPassed = (currentIndex - previousIndex) * itemDimension - previousOffset + currentOffset
        maxOf(thresholdPx, estimatedPassed.toFloat())
    } else if (currentIndex < previousIndex) {
        val estimatedPassed = (currentIndex - previousIndex) * itemDimension - previousOffset + currentOffset
        minOf(-thresholdPx, estimatedPassed.toFloat())
    } else {
        (currentOffset - previousOffset).toFloat()
    }
}

/**
 * Accumulates directional scroll deltas against a threshold before requesting navbar visibility changes.
 * Direction reversals immediately reset opposing accumulation, preventing flutter and jitter.
 */
internal class ScrollDirectionAccumulator(val thresholdPx: Float) {
    var accumulatedScroll = 0f
        private set

    /**
     * Updates the accumulator with [delta].
     * Returns true if navbar should show, false if navbar should hide, or null if threshold not reached.
     */
    fun onDelta(delta: Float): Boolean? {
        if (delta > 0f) {
            if (accumulatedScroll < 0f) {
                accumulatedScroll = 0f
            }
            accumulatedScroll += delta
            if (accumulatedScroll >= thresholdPx) {
                accumulatedScroll = 0f
                return false
            }
        } else if (delta < 0f) {
            if (accumulatedScroll > 0f) {
                accumulatedScroll = 0f
            }
            accumulatedScroll += delta
            if (accumulatedScroll <= -thresholdPx) {
                accumulatedScroll = 0f
                return true
            }
        }
        return null
    }

    fun reset() {
        accumulatedScroll = 0f
    }
}

@Composable
fun ObserveScrollForNavbar(lazyListState: androidx.compose.foundation.lazy.LazyListState) {
    val windowDimensions = rememberWindowDimensions()
    if (!windowDimensions.isPhone) return
    val navbarVisible = LocalNavbarVisible.current
    val thresholdPx = with(LocalDensity.current) { 28.dp.toPx() }

    LaunchedEffect(lazyListState, thresholdPx) {
        var previousIndex = lazyListState.firstVisibleItemIndex
        var previousOffset = lazyListState.firstVisibleItemScrollOffset
        val accumulator = ScrollDirectionAccumulator(thresholdPx)

        snapshotFlow {
            Pair(lazyListState.firstVisibleItemIndex, lazyListState.firstVisibleItemScrollOffset)
        }
            .distinctUntilChanged()
            .collect { (currentIndex, currentOffset) ->
                val isNearTop = currentIndex == 0 && currentOffset < thresholdPx
                if (isNearTop) {
                    navbarVisible.value = true
                    accumulator.reset()
                    previousIndex = currentIndex
                    previousOffset = currentOffset
                    return@collect
                }

                val itemSize = lazyListState.layoutInfo.visibleItemsInfo.firstOrNull()?.size ?: thresholdPx.toInt()
                val delta = computeScrollDelta(
                    currentIndex = currentIndex,
                    currentOffset = currentOffset,
                    previousIndex = previousIndex,
                    previousOffset = previousOffset,
                    itemDimension = itemSize,
                    thresholdPx = thresholdPx
                )

                previousIndex = currentIndex
                previousOffset = currentOffset

                val visibilityChange = accumulator.onDelta(delta)
                if (visibilityChange != null) {
                    navbarVisible.value = visibilityChange
                }
            }
    }
}

@Composable
fun ObserveScrollForNavbar(gridState: androidx.compose.foundation.lazy.grid.LazyGridState) {
    val windowDimensions = rememberWindowDimensions()
    if (!windowDimensions.isPhone) return
    val navbarVisible = LocalNavbarVisible.current
    val thresholdPx = with(LocalDensity.current) { 28.dp.toPx() }

    LaunchedEffect(gridState, thresholdPx) {
        var previousIndex = gridState.firstVisibleItemIndex
        var previousOffset = gridState.firstVisibleItemScrollOffset
        val accumulator = ScrollDirectionAccumulator(thresholdPx)

        snapshotFlow {
            Pair(gridState.firstVisibleItemIndex, gridState.firstVisibleItemScrollOffset)
        }
            .distinctUntilChanged()
            .collect { (currentIndex, currentOffset) ->
                val isNearTop = currentIndex == 0 && currentOffset < thresholdPx
                if (isNearTop) {
                    navbarVisible.value = true
                    accumulator.reset()
                    previousIndex = currentIndex
                    previousOffset = currentOffset
                    return@collect
                }

                val itemHeight = gridState.layoutInfo.visibleItemsInfo.firstOrNull()?.size?.height ?: thresholdPx.toInt()
                val delta = computeScrollDelta(
                    currentIndex = currentIndex,
                    currentOffset = currentOffset,
                    previousIndex = previousIndex,
                    previousOffset = previousOffset,
                    itemDimension = itemHeight,
                    thresholdPx = thresholdPx
                )

                previousIndex = currentIndex
                previousOffset = currentOffset

                val visibilityChange = accumulator.onDelta(delta)
                if (visibilityChange != null) {
                    navbarVisible.value = visibilityChange
                }
            }
    }
}

internal fun isFullscreenDestinationRoute(route: String?): Boolean {
    if (route.isNullOrBlank()) return false
    return route.startsWith("details") ||
        route.startsWith("player") ||
        route.startsWith("plugin_manager") ||
        route.startsWith("settings/")
}

@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
fun AppNavHost(
    navController: NavHostController = rememberNavController(),
    registry: PluginRegistry = PluginRegistry.Default
) {
    val reduceMotion = LocalReduceMotion.current
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val visibleEntries by navController.visibleEntries.collectAsState()
    val currentRoute = navBackStackEntry?.destination?.route ?: NavTab.HOME.route
    val isFullscreen = isFullscreenDestinationRoute(currentRoute) ||
        visibleEntries.any { isFullscreenDestinationRoute(it.destination.route) }

    val navbarVisible = remember { mutableStateOf(true) }
    val tvRailFocused = remember { mutableStateOf(false) }
    val context = androidx.compose.ui.platform.LocalContext.current
    val activity = remember(context) { context.findActivity() }
    val preferencesRepository = remember { com.euthopiar.data.preferences.PreferencesRepository.getInstance(context) }
    val cardScaleMode by preferencesRepository.cardScaleMode.collectAsState(initial = com.euthopiar.data.preferences.CardScaleMode.FLAGSHIP)
    val navbarStyle by preferencesRepository.navbarStyle.collectAsState(initial = com.euthopiar.data.preferences.NavbarStyle.FLOATING)
    val firstRunCompleted by preferencesRepository.firstRunCompleted.collectAsState(initial = null)
    val isAmoledMode = com.euthopiar.ui.theme.LocalAmoledMode.current

    val windowDimensions = com.euthopiar.ui.theme.rememberWindowDimensions()

    val snackbarHostState = remember { AppSnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()
    val snackbarController = remember(snackbarHostState, coroutineScope) {
        AppSnackbarController(snackbarHostState, coroutineScope)
    }

    val tabReselectionEvents = remember { kotlinx.coroutines.flow.MutableSharedFlow<NavTab>(extraBufferCapacity = 1) }
    val navbarHazeState = rememberHazeState()
    val heroMoodState = remember { HeroMoodState() }
    val tvRailFocusRequester = remember { FocusRequester() }

    CompositionLocalProvider(
        LocalNavbarVisible provides navbarVisible,
        LocalTvRailFocused provides tvRailFocused,
        LocalTvRailFocusRequester provides if (windowDimensions.isTV) tvRailFocusRequester else null,
        LocalNavbarHazeState provides navbarHazeState,
        LocalHeroMoodState provides heroMoodState,
        com.euthopiar.ui.components.LocalCardScaleMode provides cardScaleMode,
        LocalSnackbarController provides snackbarController,
        LocalTabReselection provides tabReselectionEvents
    ) {
        val profileManager = remember { com.euthopiar.data.profile.ProfileManager.getInstance(context) }
        val activeProfile by profileManager.activeProfile.collectAsState()
        val unlockedProfileIds by profileManager.unlockedProfileIds.collectAsState()
        val isCurrentProfileUnlocked = !activeProfile.isPinLocked || unlockedProfileIds.contains(activeProfile.id)
        var showColdStartSwitcher by remember { mutableStateOf(false) }

        LaunchedEffect(firstRunCompleted, isCurrentProfileUnlocked) {
            when {
                firstRunCompleted == false -> com.euthopiar.ui.splash.AppLaunchCoordinator.notifyDestinationMode(
                    com.euthopiar.ui.splash.LaunchDestinationMode.ONBOARDING
                )
                firstRunCompleted == true && !isCurrentProfileUnlocked -> com.euthopiar.ui.splash.AppLaunchCoordinator.notifyDestinationMode(
                    com.euthopiar.ui.splash.LaunchDestinationMode.PIN_LOCK
                )
                firstRunCompleted == true && isCurrentProfileUnlocked -> com.euthopiar.ui.splash.AppLaunchCoordinator.notifyDestinationMode(
                    com.euthopiar.ui.splash.LaunchDestinationMode.HOME
                )
            }
        }

        if (firstRunCompleted == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .euthopiarAmbientTvCanvas(isAmoled = isAmoledMode)
            )
            return@CompositionLocalProvider
        }

        var isOnboardingExiting by remember { mutableStateOf(false) }
        val onboardingAlpha by animateFloatAsState(
            targetValue = if (isOnboardingExiting) 0f else 1f,
            animationSpec = if (reduceMotion) snap() else tween<Float>(durationMillis = 300),
            label = "onboardingExitAlpha"
        )

        if (firstRunCompleted == false) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        alpha = onboardingAlpha; val s = 1f + (1f - onboardingAlpha) * 0.02f; scaleX = s; scaleY = s
                    }
            ) {
                com.euthopiar.ui.onboarding.OnboardingScreen(
                    onComplete = {
                        coroutineScope.launch {
                            isOnboardingExiting = true
                            if (!reduceMotion) {
                                delay(300L)
                            }
                            preferencesRepository.setFirstRunCompleted(true)
                        }
                    }
                )
            }
            return@CompositionLocalProvider
        }

        if (!isCurrentProfileUnlocked) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .euthopiarAmbientTvCanvas(
                        isAmoled = isAmoledMode,
                        accentTint = Color(0xFF28282E)
                    )
            ) {
                DetroitProfileUnlockDialog(
                    profile = activeProfile,
                    onDismissRequest = {
                        activity?.finish()
                    },
                    onUnlocked = {
                        profileManager.unlockProfile(activeProfile.id)
                    },
                    onSwitchProfileClick = {
                        showColdStartSwitcher = true
                    },
                    isAmoled = isAmoledMode,
                )

                if (showColdStartSwitcher) {
                    TvProfileSwitcherDialog(
                        onDismiss = { showColdStartSwitcher = false },
                        onManageProfilesClick = null,
                        allowInlineManagement = false,
                        dismissOnProfileSelect = true,
                        isAmoled = isAmoledMode,
                    )
                }
            }
            return@CompositionLocalProvider
        }

        val showNavRail = !isFullscreen

        val currentAppVersion = remember(context) {
            com.euthopiar.data.update.AppUpdateManager.getInstance(context).getCurrentVersionName()
        }
        val lastSavedVersion by preferencesRepository.lastAppVersion.collectAsState(initial = null)
        val walkthroughCompletedVersion by preferencesRepository.walkthroughCompletedVersion.collectAsState(initial = null)

        DisposableEffect(navController) {
            WalkthroughCoordinator.instance.navigationHandler = { route ->
                if (route == "home" || route == NavTab.HOME.route) {
                    navController.popBackStack(NavTab.HOME.route, inclusive = false)
                } else {
                    navController.navigateSafely(route)
                }
            }
            onDispose {
                WalkthroughCoordinator.instance.navigationHandler = null
            }
        }

        LaunchedEffect(navController, profileManager, snackbarController) {
            launch {
                com.euthopiar.tv.ecosystem.TvEcosystemBridge.handoffEvents.collect { event ->
                    val p = event.payload
                    val requestedProfileId = p.profileId?.trim()?.takeIf { it.isNotEmpty() }
                    if (requestedProfileId != null) {
                        val targetProfile = profileManager.profiles.value.firstOrNull { it.id == requestedProfileId }
                        if (targetProfile != null && (!targetProfile.isPinLocked || targetProfile.id == profileManager.activeProfile.value.id)) {
                            profileManager.switchProfile(targetProfile.id)
                        }
                    }

                    val normalizedType = com.euthopiar.tv.ecosystem.normalizeHandoffMediaType(p.mediaType)
                    val isTvMedia = normalizedType == com.euthopiar.core.model.MediaType.TV_SERIES ||
                        normalizedType == com.euthopiar.core.model.MediaType.ANIME
                    val s = if (isTvMedia) (p.seasonNumber ?: 1) else 0
                    val ep = if (isTvMedia) (p.episodeNumber ?: 1) else 0
                    val epData = p.episodeData?.takeIf { it.isNotBlank() }
                        ?: if (isTvMedia) "${p.mediaId}:$s:$ep" else p.mediaId
                    val cleanStreamUrl = p.streamUrl?.takeUnless { com.euthopiar.tv.ecosystem.isLoopbackOrLocalUrl(it) }
                    val cleanSubUrl = p.subtitleUrl?.takeUnless { com.euthopiar.tv.ecosystem.isLoopbackOrLocalUrl(it) }
                    val handoffId = com.euthopiar.tv.ecosystem.TvCompanionHandoffStore.put(
                        com.euthopiar.tv.ecosystem.TvHandoffLaunchArgs(
                            initialPositionMs = p.positionMs.coerceAtLeast(0L),
                            directStreamUrl = cleanStreamUrl,
                            directStreamHeaders = p.streamHeaders,
                            directIsM3u8 = p.isM3u8,
                            directSubtitleUrl = cleanSubUrl,
                            directSubtitleLabel = p.subtitleLabel,
                            posterUrl = p.posterUrl,
                            backdropUrl = p.backdropUrl
                        )
                    )
                    val route = buildPlayerRoute(
                        mediaId = p.mediaId,
                        provider = p.provider,
                        type = normalizedType.name,
                        episodeData = epData,
                        mediaTitle = p.title,
                        episodeTitle = if (isTvMedia) p.episodeTitle else null,
                        season = s,
                        episode = ep,
                        handoffId = handoffId
                    )
                    navController.navigate(route) {
                        val curRoute = navController.currentBackStackEntry?.destination?.route
                        if (curRoute != null && curRoute.startsWith("player/")) {
                            popUpTo(curRoute) { inclusive = true }
                        }
                        launchSingleTop = false
                    }
                    snackbarController.show("Queued from ${event.deviceName}")
                }
            }
            launch {
                com.euthopiar.tv.ecosystem.TvEcosystemBridge.navEvents.collect { navEvent ->
                    when (navEvent) {
                        com.euthopiar.tv.ecosystem.TvNavRemoteEvent.BACK -> {
                            if (navController.previousBackStackEntry != null) {
                                navController.popBackStack()
                            }
                        }
                        com.euthopiar.tv.ecosystem.TvNavRemoteEvent.HOME -> {
                            navController.popBackStack(NavTab.HOME.route, inclusive = false)
                        }
                    }
                }
            }
            launch {
                com.euthopiar.tv.ecosystem.TvEcosystemBridge.toastEvents.collect { msg ->
                    snackbarController.show(msg)
                }
            }
        }

        val pendingPairApproval by com.euthopiar.tv.ecosystem.TvEcosystemBridge.pendingPairApproval.collectAsState()
        pendingPairApproval?.let { pairRequest ->
            val cleanRemote = pairRequest.remoteAddress.takeIf { it.isNotBlank() && it != "unknown" }
            val requesterLabel = if (cleanRemote != null) {
                "${pairRequest.deviceName} ($cleanRemote)"
            } else {
                pairRequest.deviceName
            }
            EuthopiarGlassDialog(
                title = "Allow device pairing?",
                message = "$requesterLabel wants to pair with this TV to control playback and sync settings.",
                confirmText = "Allow",
                dismissText = "Decline",
                icon = LucideIcons.Phone,
                onConfirm = {
                    com.euthopiar.tv.ecosystem.TvEcosystemBridge.resolvePairApproval(pairRequest.id, true)
                },
                onDismiss = {
                    com.euthopiar.tv.ecosystem.TvEcosystemBridge.resolvePairApproval(pairRequest.id, false)
                }
            )
        }

        LaunchedEffect(firstRunCompleted, lastSavedVersion, walkthroughCompletedVersion, activeProfile.isKids, windowDimensions.isTV) {
            if (firstRunCompleted != true) return@LaunchedEffect
            if (windowDimensions.isTV) {
                if (walkthroughCompletedVersion.isNullOrBlank()) {
                    preferencesRepository.setWalkthroughCompletedVersion(currentAppVersion)
                }
                return@LaunchedEffect
            }
            if (activeProfile.isKids) return@LaunchedEffect
            val lastVer = lastSavedVersion ?: return@LaunchedEffect
            val completedVer = walkthroughCompletedVersion ?: return@LaunchedEffect

            if (completedVer.isNotBlank()) return@LaunchedEffect

            val coordinator = WalkthroughCoordinator.instance
            if (!coordinator.isActive) {
                val isFreshInstall = lastVer.isBlank()
                if (isFreshInstall) {
                    coordinator.start(isFreshInstall = true)
                } else {
                    // Existing installation updated to a newer version: do not show the walkthrough
                    preferencesRepository.setWalkthroughCompletedVersion(currentAppVersion)
                }
            }
        }

        Scaffold(
            modifier = Modifier
                .fillMaxSize()
                .onKeyEvent { event ->
                    if (event.type == KeyEventType.KeyDown && event.key == Key.Escape) {
                        if (navController.previousBackStackEntry != null) {
                            navController.popBackStack()
                            true
                        } else {
                            false
                        }
                    } else {
                        false
                    }
                },
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = WindowInsets(0, 0, 0, 0)
        ) { innerPadding ->
            val tvRailTabStartPadding = if (showNavRail) (Dimens.tvRailClearanceStart - 16.dp).coerceAtLeast(0.dp) else 0.dp
            val mainContentFocusRequester = remember { FocusRequester() }
            val tvContentFocusMemory = remember(!windowDimensions.isPhone) {
                if (!windowDimensions.isPhone) TvRouteFocusMemory() else null
            }
            val normalizedRoute = normalizeNavTabRoute(currentRoute)
            val isWindowFocused = LocalWindowInfo.current.isWindowFocused
            val isImeVisible = WindowInsets.isImeVisible
            if (tvContentFocusMemory != null) {
                tvContentFocusMemory.activeRoute = normalizedRoute
            }
            var previousNavRoute by remember { mutableStateOf(currentRoute) }
            val prevWasFullscreen = isFullscreenDestinationRoute(previousNavRoute)
            val isRestorableNormalizedRoute = normalizedRoute == NavTab.HOME.route ||
                normalizedRoute == NavTab.SEARCH.route ||
                normalizedRoute == NavTab.LIBRARY.route
            val isReturningFromFullscreen = normalizeNavTabRoute(previousNavRoute) != normalizedRoute &&
                isRestorableNormalizedRoute &&
                prevWasFullscreen &&
                tvContentFocusMemory?.hasSavedFocusTarget(normalizedRoute) == true
            val isRailOverlaySuppressed = !navbarVisible.value ||
                pendingPairApproval != null ||
                isImeVisible ||
                !isWindowFocused
            LaunchedEffect(currentRoute, normalizedRoute, tvContentFocusMemory) {
                val prev = previousNavRoute
                if (prev != currentRoute) {
                    previousNavRoute = currentRoute
                    val mem = tvContentFocusMemory ?: return@LaunchedEffect
                    if (isRestorableNormalizedRoute && mem.hasSavedFocusTarget(normalizedRoute)) {
                        mem.markPendingRestore(normalizedRoute)
                    } else if (!isRestorableNormalizedRoute) {
                        mem.clearPendingRestore(NavTab.HOME.route)
                        mem.clearPendingRestore(NavTab.SEARCH.route)
                        mem.clearPendingRestore(NavTab.LIBRARY.route)
                    }
                }
            }
            @OptIn(ExperimentalComposeUiApi::class)
            Box(modifier = Modifier.fillMaxSize()) {
                CompositionLocalProvider(LocalTvContentFocusMemory provides tvContentFocusMemory) {
                    NavHost(
                        navController = navController,
                        startDestination = NavTab.HOME.route,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(
                                start = if (NavChrome.useLauncherRail && showNavRail) DesktopChromeState.railWidth else 0.dp,
                                top = if (NavChrome.useTopBar && showNavRail && normalizedRoute != NavTab.HOME.route) {
                                    DesktopChromeState.height
                                } else {
                                    0.dp
                                }
                            )
                            .focusRequester(mainContentFocusRequester)
                            .focusRestorer()
                            .focusGroup(),
                        enterTransition = {
                            if (reduceMotion) EnterTransition.None else fadeIn(animationSpec = tween(150))
                        },
                        exitTransition = {
                            if (reduceMotion) ExitTransition.None else fadeOut(animationSpec = tween(150))
                        },
                        popEnterTransition = {
                            if (reduceMotion) EnterTransition.None else fadeIn(animationSpec = tween(150))
                        },
                        popExitTransition = {
                            if (reduceMotion) ExitTransition.None else fadeOut(animationSpec = tween(150))
                        }
                    ) {
            composable(NavTab.HOME.route) {
                CompositionLocalProvider(LocalTvContentFocusRoute provides NavTab.HOME.route) {
                HomeScreen(
                    registry = registry,
                    modifier = Modifier
                        .fillMaxSize()
                        .then(
                            if (!NavChrome.desktopChrome && NavChrome.useLiveBlur) {
                                Modifier.hazeSource(state = navbarHazeState)
                            } else {
                                Modifier
                            }
                        ),
                    onMediaClick = { item: MediaItem ->
                        navController.navigateSafely(
                            buildDetailsRoute(
                                mediaId = item.id,
                                provider = item.provider,
                                type = item.type.name,
                                title = item.title,
                                posterUrl = if (windowDimensions.isTV) {
                                    item.backdropUrl ?: item.posterUrl
                                } else {
                                    item.posterUrl ?: item.backdropUrl
                                },
                                logoUrl = item.logoUrl
                            )
                        )
                    },
                    onContinueWatchingClick = { item ->
                        val isTv = item.mediaType != "LIVE_TV" && (item.mediaType == "TV_SERIES" || item.mediaType == "ANIME" || (item.mediaType == null && item.seasonNumber != null && item.seasonNumber > 0 && item.episodeNumber != null))
                        val typeStr = if (isTv) (item.mediaType ?: "TV_SERIES") else (item.mediaType ?: "MOVIE")
                        val epData = item.episodeData ?: if (isTv) "${item.mediaId}:${item.seasonNumber ?: 1}:${item.episodeNumber ?: 1}" else item.mediaId
                        val season = if (isTv) (item.seasonNumber ?: 1) else 0
                        val episode = if (isTv) (item.episodeNumber ?: 1) else 0
                        navController.navigateSafely(
                            buildPlayerRoute(
                                mediaId = item.mediaId,
                                provider = item.provider,
                                type = typeStr,
                                episodeData = epData,
                                mediaTitle = item.title,
                                episodeTitle = if (isTv) item.episodeTitle else null,
                                season = season,
                                episode = episode
                            )
                        )
                    },
                    onPlayHero = { item, history ->
                        val isTv = item.type != com.euthopiar.core.model.MediaType.LIVE_TV &&
                            history?.mediaType != "LIVE_TV" &&
                            (item.type == com.euthopiar.core.model.MediaType.TV_SERIES ||
                            item.type == com.euthopiar.core.model.MediaType.ANIME ||
                            history?.mediaType == "TV_SERIES" ||
                            history?.mediaType == "ANIME" ||
                            (history?.seasonNumber != null && history.seasonNumber > 0))
                        val typeStr = if (isTv) (history?.mediaType ?: item.type.name) else "MOVIE"
                        val epData = history?.episodeData ?: if (isTv) "${item.id}:${history?.seasonNumber ?: 1}:${history?.episodeNumber ?: 1}" else item.id
                        val season = if (isTv) (history?.seasonNumber ?: 1) else 0
                        val episode = if (isTv) (history?.episodeNumber ?: 1) else 0
                        val title = history?.title?.ifBlank { item.title } ?: item.title
                        navController.navigateSafely(
                            buildPlayerRoute(
                                mediaId = item.id,
                                provider = history?.provider ?: item.provider,
                                type = typeStr,
                                episodeData = epData,
                                mediaTitle = title,
                                episodeTitle = if (isTv) history?.episodeTitle else null,
                                season = season,
                                episode = episode
                            )
                        )
                    },
                    onNavigateToPluginManager = {
                        navController.navigateSafely("settings/plugins")
                    }
                )
                }
            }

            composable(NavTab.SEARCH.route) {
                CompositionLocalProvider(LocalTvContentFocusRoute provides NavTab.SEARCH.route) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(MaterialTheme.colorScheme.background)
                        .then(
                            if (!NavChrome.desktopChrome && NavChrome.useLiveBlur) {
                                Modifier.hazeSource(state = navbarHazeState)
                            } else {
                                Modifier
                            }
                        )
                ) {
                    SearchScreen(
                        modifier = if (windowDimensions.isTV) {
                            Modifier.fillMaxSize()
                        } else {
                            Modifier
                                .fillMaxSize()
                                .padding(start = tvRailTabStartPadding)
                        },
                    onMediaClick = { item: MediaItem ->
                        navController.navigateSafely(
                            buildDetailsRoute(
                                mediaId = item.id,
                                provider = item.provider,
                                type = item.type.name,
                                title = item.title,
                                posterUrl = if (windowDimensions.isTV) {
                                    item.backdropUrl ?: item.posterUrl
                                } else {
                                    item.posterUrl ?: item.backdropUrl
                                },
                                logoUrl = item.logoUrl
                            )
                        )
                    },
                    onPlayMedia = { item: MediaItem ->
                        val isTv = item.type != com.euthopiar.core.model.MediaType.LIVE_TV &&
                            (item.type == com.euthopiar.core.model.MediaType.TV_SERIES || item.type == com.euthopiar.core.model.MediaType.ANIME)
                        val typeStr = item.type.name
                        val epData = if (isTv) "${item.id}:1:1" else item.id
                        navController.navigateSafely(
                            buildPlayerRoute(
                                mediaId = item.id,
                                provider = item.provider,
                                type = typeStr,
                                episodeData = epData,
                                mediaTitle = item.title,
                                episodeTitle = null,
                                season = if (isTv) 1 else -1,
                                episode = if (isTv) 1 else -1
                            )
                        )
                    },
                    onNavigateToPluginManager = {
                        navController.navigateSafely("settings/plugins")
                    }
                    )
                }
                }
            }

            composable(
                route = "details/{mediaId}?provider={provider}&type={type}&depth={depth}&title={title}&posterUrl={posterUrl}&logoUrl={logoUrl}",
                arguments = listOf(
                    navArgument("mediaId") { type = NavType.StringType },
                    navArgument("provider") { type = NavType.StringType; nullable = true; defaultValue = null },
                    navArgument("type") { type = NavType.StringType; nullable = true; defaultValue = null },
                    navArgument("depth") { type = NavType.IntType; defaultValue = 1 },
                    navArgument("title") { type = NavType.StringType; nullable = true; defaultValue = null },
                    navArgument("posterUrl") { type = NavType.StringType; nullable = true; defaultValue = null },
                    navArgument("logoUrl") { type = NavType.StringType; nullable = true; defaultValue = null }
                ),
                enterTransition = {
                    when {
                        reduceMotion -> fadeIn(animationSpec = tween(180))
                        windowDimensions.isTV ->
                            fadeIn(animationSpec = tween(250, easing = FastOutSlowInEasing)) +
                                scaleIn(
                                    initialScale = 0.965f,
                                    animationSpec = tween(260, easing = FastOutSlowInEasing)
                                )
                        else ->
                            slideInHorizontally(
                                initialOffsetX = { it },
                                animationSpec = tween(280, easing = FastOutSlowInEasing)
                            ) + fadeIn(animationSpec = tween(200))
                    }
                },
                exitTransition = {
                    when {
                        reduceMotion -> fadeOut(animationSpec = tween(180))
                        windowDimensions.isTV ->
                            fadeOut(animationSpec = tween(190, easing = FastOutSlowInEasing)) +
                                scaleOut(
                                    targetScale = 0.98f,
                                    animationSpec = tween(190, easing = FastOutSlowInEasing)
                                )
                        else ->
                            slideOutHorizontally(
                                targetOffsetX = { -it / 4 },
                                animationSpec = tween(280, easing = FastOutSlowInEasing)
                            ) + fadeOut(animationSpec = tween(200))
                    }
                },
                popEnterTransition = {
                    when {
                        reduceMotion -> fadeIn(animationSpec = tween(180))
                        windowDimensions.isTV ->
                            fadeIn(animationSpec = tween(220, easing = FastOutSlowInEasing)) +
                                scaleIn(
                                    initialScale = 0.975f,
                                    animationSpec = tween(230, easing = FastOutSlowInEasing)
                                )
                        else ->
                            slideInHorizontally(
                                initialOffsetX = { -it / 4 },
                                animationSpec = tween(250, easing = FastOutSlowInEasing)
                            ) + fadeIn(animationSpec = tween(200))
                    }
                },
                popExitTransition = {
                    when {
                        reduceMotion -> fadeOut(animationSpec = tween(180))
                        windowDimensions.isTV ->
                            fadeOut(animationSpec = tween(190, easing = FastOutSlowInEasing)) +
                                scaleOut(
                                    targetScale = 0.965f,
                                    animationSpec = tween(200, easing = FastOutSlowInEasing)
                                )
                        else ->
                            slideOutHorizontally(
                                targetOffsetX = { it },
                                animationSpec = tween(250, easing = FastOutSlowInEasing)
                            ) + fadeOut(animationSpec = tween(200))
                    }
                }
            ) { backStackEntry ->
                val rawMediaId = backStackEntry.arguments?.getString("mediaId") ?: return@composable
                val mediaId = safeDecode(rawMediaId)
                val provider = backStackEntry.arguments?.getString("provider")
                val type = backStackEntry.arguments?.getString("type")
                val depth = backStackEntry.arguments?.getInt("depth") ?: 1
                val rawTitle = backStackEntry.arguments?.getString("title")
                val initialTitle = rawTitle?.takeIf { it.isNotBlank() }
                val rawPosterUrl = backStackEntry.arguments?.getString("posterUrl")
                val initialPosterUrl = rawPosterUrl?.takeIf { it.isNotBlank() }
                val rawLogoUrl = backStackEntry.arguments?.getString("logoUrl")
                val initialLogoUrl = rawLogoUrl?.takeIf { it.isNotBlank() }
                MediaDetailsScreen(
                    mediaId = mediaId,
                    provider = provider,
                    type = type,
                    initialTitle = initialTitle,
                    initialPosterUrl = initialPosterUrl,
                    initialLogoUrl = initialLogoUrl,
                    depth = depth,
                    onBack = {
                        val currentEntry = navController.currentBackStackEntry
                        if (currentEntry != null && currentEntry.lifecycle.currentState != Lifecycle.State.RESUMED) {
                            return@MediaDetailsScreen
                        }
                        if (!navController.popBackStack()) {
                            navController.navigateSafely("home") {
                                popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        }
                    },
                    onCloseToRoot = {
                        navController.popBackStack(navController.graph.startDestinationId, inclusive = false)
                    },
                    onNavigateToMedia = { rec ->
                        val p = rec.provider ?: provider ?: "tmdb"
                        navController.navigateSafely(
                            buildDetailsRoute(
                                mediaId = rec.id,
                                provider = p,
                                type = rec.type.name,
                                depth = depth + 1,
                                title = rec.title,
                                posterUrl = if (windowDimensions.isTV) {
                                    rec.backdropUrl ?: rec.posterUrl
                                } else {
                                    rec.posterUrl ?: rec.backdropUrl
                                },
                                logoUrl = rec.logoUrl
                            )
                        ) {
                            // Preserve parent Details entries on the back stack (depth 1 -> depth 2 -> depth 3)
                            // so pressing Back returns one title at a time instead of jumping straight to Home.
                            launchSingleTop = false
                        }
                    },
                    onPlayMedia = { detail, episode ->
                        val prov = detail.provider ?: provider ?: "tmdb"
                        val firstEp = detail.episodes.firstOrNull()
                        val isTv = detail.type != com.euthopiar.core.model.MediaType.LIVE_TV &&
                            (firstEp == null || firstEp.seasonNumber > 0) &&
                            (detail.type == com.euthopiar.core.model.MediaType.TV_SERIES || detail.type == com.euthopiar.core.model.MediaType.ANIME)
                        val season = if (isTv) (episode?.seasonNumber ?: 1) else -1
                        val epNum = if (isTv) (episode?.episodeNumber ?: 1) else -1
                        val rawEpData = if (isTv) episode?.data else (firstEp?.data ?: episode?.data)
                        val epData = if (isTv) {
                            if (!rawEpData.isNullOrBlank() && rawEpData.contains(":")) rawEpData else "${detail.id}:$season:$epNum"
                        } else {
                            rawEpData ?: detail.id
                        }
                        val epTitle = if (isTv) (episode?.title ?: "") else ""
                        navController.navigateSafely(
                            buildPlayerRoute(
                                mediaId = detail.id,
                                provider = prov,
                                type = detail.type.name,
                                episodeData = epData,
                                mediaTitle = detail.title,
                                episodeTitle = epTitle,
                                season = season,
                                episode = epNum
                            )
                        )
                    },
                    onNavigateToPluginManager = {
                        navController.navigateSafely("settings/plugins")
                    }
                )
            }

            composable(
                route = "player/{mediaId}?provider={provider}&type={type}&episodeData={episodeData}&mediaTitle={mediaTitle}&episodeTitle={episodeTitle}&season={season}&episode={episode}&handoffId={handoffId}",
                arguments = listOf(
                    navArgument("mediaId") { type = NavType.StringType },
                    navArgument("provider") { type = NavType.StringType; nullable = true; defaultValue = null },
                    navArgument("type") { type = NavType.StringType; nullable = true; defaultValue = null },
                    navArgument("episodeData") { type = NavType.StringType; nullable = true; defaultValue = null },
                    navArgument("mediaTitle") { type = NavType.StringType; nullable = true; defaultValue = null },
                    navArgument("episodeTitle") { type = NavType.StringType; nullable = true; defaultValue = null },
                    navArgument("season") { type = NavType.IntType; defaultValue = 0 },
                    navArgument("episode") { type = NavType.IntType; defaultValue = 0 },
                    navArgument("handoffId") { type = NavType.StringType; nullable = true; defaultValue = null }
                ),
                enterTransition = { fadeIn(animationSpec = tween(200)) },
                exitTransition = { fadeOut(animationSpec = tween(200)) },
                popEnterTransition = { fadeIn(animationSpec = tween(200)) },
                popExitTransition = { fadeOut(animationSpec = tween(200)) }
            ) { backStackEntry ->
                val rawMediaId = backStackEntry.arguments?.getString("mediaId") ?: return@composable
                val mediaId = safeDecode(rawMediaId)
                val provider = backStackEntry.arguments?.getString("provider")
                val type = backStackEntry.arguments?.getString("type")
                val rawEpData = backStackEntry.arguments?.getString("episodeData")
                val episodeData = rawEpData?.takeIf { it.isNotBlank() }
                val rawTitle = backStackEntry.arguments?.getString("mediaTitle")
                val mediaTitle = rawTitle?.takeIf { it.isNotBlank() }
                val isTv = type == "TV_SERIES" || type == "ANIME"
                val rawEpTitle = backStackEntry.arguments?.getString("episodeTitle")
                val episodeTitle = if (isTv) rawEpTitle?.takeIf { it.isNotBlank() } else null
                val rawSeason = backStackEntry.arguments?.getInt("season") ?: 0
                val rawEpisode = backStackEntry.arguments?.getInt("episode") ?: 0
                val season = if (isTv && rawSeason > 0) rawSeason else null
                val episode = if (isTv && rawEpisode > 0) rawEpisode else null
                val handoffId = backStackEntry.arguments?.getString("handoffId")?.takeIf { it.isNotBlank() }

                PlayerScreen(
                    mediaId = mediaId,
                    provider = provider,
                    type = type,
                    episodeData = episodeData,
                    mediaTitle = mediaTitle,
                    episodeTitle = episodeTitle,
                    initialSeason = season,
                    initialEpisode = episode,
                    handoffId = handoffId,
                    onBack = {
                        val currentEntry = navController.currentBackStackEntry
                        if (currentEntry != null && currentEntry.lifecycle.currentState != Lifecycle.State.RESUMED) {
                            return@PlayerScreen
                        }
                        val popped = navController.popBackStack()
                        if (!popped) {
                            navController.navigateSafely(NavTab.HOME.route) {
                                popUpTo(0) { inclusive = true }
                            }
                        }
                    },
                    onNavigateToPluginManager = { navController.navigateSafely("settings/plugins") }
                )
            }

            composable(NavTab.LIBRARY.route) {
                CompositionLocalProvider(LocalTvContentFocusRoute provides NavTab.LIBRARY.route) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(MaterialTheme.colorScheme.background)
                        .then(
                            if (!NavChrome.desktopChrome && NavChrome.useLiveBlur) {
                                Modifier.hazeSource(state = navbarHazeState)
                            } else {
                                Modifier
                            }
                        )
                ) {
                    com.euthopiar.ui.library.LibraryScreen(
                        modifier = Modifier
                            .fillMaxSize()
                            .then(
                                if (windowDimensions.isTV) Modifier else Modifier.padding(start = tvRailTabStartPadding)
                            ),
                    onMediaClick = { mediaId, type, prov ->
                        val providerName = prov ?: registry.activePlugin.value.name
                        navController.navigateSafely(
                            buildDetailsRoute(
                                mediaId = mediaId,
                                provider = providerName,
                                type = type.name
                            )
                        )
                    },
                    onPlayMedia = { mediaId, title, epTitle, season, episode, type, prov, epData ->
                        val providerName = prov ?: registry.activePlugin.value.name
                        val isTv = type == com.euthopiar.core.model.MediaType.TV_SERIES || type == com.euthopiar.core.model.MediaType.ANIME
                        val streamEpData = if (isTv) {
                            if (!epData.isNullOrBlank() && epData.contains(":")) epData else "$mediaId:${season ?: 1}:${episode ?: 1}"
                        } else {
                            epData ?: mediaId
                        }
                        val s = if (isTv) (season ?: 1) else 0
                        val ep = if (isTv) (episode ?: 1) else 0
                        navController.navigateSafely(
                            buildPlayerRoute(
                                mediaId = mediaId,
                                provider = providerName,
                                type = type.name,
                                episodeData = streamEpData,
                                mediaTitle = title,
                                episodeTitle = if (isTv) epTitle else null,
                                season = s,
                                episode = ep
                            )
                        )
                    },
                    onPlayDownload = { downloadItem ->
                        val epData = downloadItem.episodeId ?: downloadItem.id
                        val typeStr = if (downloadItem.isTvSeries) "TV_SERIES" else "MOVIE"
                        val prov = downloadItem.provider ?: "Offline"
                        val s = if (downloadItem.isTvSeries) (downloadItem.seasonNumber ?: 1) else 0
                        val ep = if (downloadItem.isTvSeries) (downloadItem.episodeNumber ?: 1) else 0
                        navController.navigateSafely(
                            buildPlayerRoute(
                                mediaId = downloadItem.mediaId,
                                provider = prov,
                                type = typeStr,
                                episodeData = epData,
                                mediaTitle = downloadItem.title,
                                episodeTitle = downloadItem.subtitle,
                                season = s,
                                episode = ep
                            )
                        )
                    },
                    onExploreClick = {
                        navController.navigateSafely(NavTab.HOME.route) {
                            popUpTo(navController.graph.startDestinationId) { saveState = true }
                            launchSingleTop = true
                            restoreState = true
                        }
                    }
                    )
                }
                }
            }

            composable(
                route = "${NavTab.LIBRARY.route}?filter={filter}",
                arguments = listOf(
                    navArgument("filter") { type = NavType.StringType; nullable = true; defaultValue = null }
                )
            ) { backStackEntry ->
                val filterArg = backStackEntry.arguments?.getString("filter")
                val initialFilter = when (filterArg?.lowercase()) {
                    "downloads" -> com.euthopiar.ui.library.LibraryFilter.DOWNLOADS
                    "watchlist" -> com.euthopiar.ui.library.LibraryFilter.WATCHLIST
                    "history" -> com.euthopiar.ui.library.LibraryFilter.HISTORY
                    "favorites" -> com.euthopiar.ui.library.LibraryFilter.FAVORITES
                    else -> null
                }
                CompositionLocalProvider(LocalTvContentFocusRoute provides NavTab.LIBRARY.route) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(MaterialTheme.colorScheme.background)
                        .then(
                            if (!NavChrome.desktopChrome && NavChrome.useLiveBlur) {
                                Modifier.hazeSource(state = navbarHazeState)
                            } else {
                                Modifier
                            }
                        )
                ) {
                    com.euthopiar.ui.library.LibraryScreen(
                        modifier = Modifier
                            .fillMaxSize()
                            .then(
                                if (windowDimensions.isTV) Modifier else Modifier.padding(start = tvRailTabStartPadding)
                            ),
                    onMediaClick = { mediaId, type, prov ->
                        val providerName = prov ?: registry.activePlugin.value.name
                        navController.navigateSafely(
                            buildDetailsRoute(
                                mediaId = mediaId,
                                provider = providerName,
                                type = type.name
                            )
                        )
                    },
                    onPlayMedia = { mediaId, title, epTitle, season, episode, type, prov, epData ->
                        val providerName = prov ?: registry.activePlugin.value.name
                        val isTv = type == com.euthopiar.core.model.MediaType.TV_SERIES || type == com.euthopiar.core.model.MediaType.ANIME
                        val streamEpData = if (isTv) {
                            if (!epData.isNullOrBlank() && epData.contains(":")) epData else "$mediaId:${season ?: 1}:${episode ?: 1}"
                        } else {
                            epData ?: mediaId
                        }
                        val s = if (isTv) (season ?: 1) else 0
                        val ep = if (isTv) (episode ?: 1) else 0
                        navController.navigateSafely(
                            buildPlayerRoute(
                                mediaId = mediaId,
                                provider = providerName,
                                type = type.name,
                                episodeData = streamEpData,
                                mediaTitle = title,
                                episodeTitle = if (isTv) epTitle else null,
                                season = s,
                                episode = ep
                            )
                        )
                    },
                    onPlayDownload = { downloadItem ->
                        val epData = downloadItem.episodeId ?: downloadItem.id
                        val typeStr = if (downloadItem.isTvSeries) "TV_SERIES" else "MOVIE"
                        val prov = downloadItem.provider ?: "Offline"
                        val s = if (downloadItem.isTvSeries) (downloadItem.seasonNumber ?: 1) else 0
                        val ep = if (downloadItem.isTvSeries) (downloadItem.episodeNumber ?: 1) else 0
                        navController.navigateSafely(
                            buildPlayerRoute(
                                mediaId = downloadItem.mediaId,
                                provider = prov,
                                type = typeStr,
                                episodeData = epData,
                                mediaTitle = downloadItem.title,
                                episodeTitle = downloadItem.subtitle,
                                season = s,
                                episode = ep
                            )
                        )
                    },
                    onExploreClick = {
                        navController.navigateSafely(NavTab.HOME.route) {
                            popUpTo(navController.graph.startDestinationId) { saveState = true }
                            launchSingleTop = true
                            restoreState = true
                        }
                    },
                    initialFilter = initialFilter
                    )
                }
                }
            }

            composable("downloads") {
                LaunchedEffect(Unit) {
                    navController.navigate("${NavTab.LIBRARY.route}?filter=downloads") {
                        popUpTo("downloads") { inclusive = true }
                        launchSingleTop = true
                    }
                }
            }

            composable(NavTab.PROFILE.route) {
                CompositionLocalProvider(LocalTvContentFocusRoute provides NavTab.PROFILE.route) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(MaterialTheme.colorScheme.background)
                        .then(
                            if (!NavChrome.desktopChrome && NavChrome.useLiveBlur) {
                                Modifier.hazeSource(state = navbarHazeState)
                            } else {
                                Modifier
                            }
                        )
                ) {
                    com.euthopiar.ui.profile.ProfileScreen(
                        modifier = Modifier
                            .fillMaxSize()
                            .then(
                                if (windowDimensions.isTV) Modifier
                                else Modifier.padding(start = tvRailTabStartPadding)
                            ),
                        onNavigateToPage = { route -> navController.navigateSafely(route) }
                    )
                }
                }
            }

            composable("settings") {
                CompositionLocalProvider(LocalTvContentFocusRoute provides NavTab.PROFILE.route) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(MaterialTheme.colorScheme.background)
                        .then(
                            if (!NavChrome.desktopChrome && NavChrome.useLiveBlur) {
                                Modifier.hazeSource(state = navbarHazeState)
                            } else {
                                Modifier
                            }
                        )
                ) {
                    com.euthopiar.ui.profile.ProfileScreen(
                        modifier = Modifier
                            .fillMaxSize()
                            .then(
                                if (windowDimensions.isTV) Modifier
                                else Modifier.padding(start = tvRailTabStartPadding)
                            ),
                        onNavigateToPage = { route -> navController.navigateSafely(route) }
                    )
                }
                }
            }

            composable(
                route = "settings/playback",
                enterTransition = {
                    if (reduceMotion) fadeIn(animationSpec = tween(180)) else slideInHorizontally(
                        initialOffsetX = { it },
                        animationSpec = tween(280, easing = FastOutSlowInEasing)
                    ) + fadeIn(animationSpec = tween(200))
                },
                exitTransition = {
                    if (reduceMotion) {
                        fadeOut(animationSpec = tween(180))
                    } else {
                        slideOutHorizontally(
                            targetOffsetX = { -it / 4 },
                            animationSpec = tween(280, easing = FastOutSlowInEasing)
                        ) + fadeOut(animationSpec = tween(200))
                    }
                },
                popEnterTransition = {
                    if (reduceMotion) {
                        fadeIn(animationSpec = tween(180))
                    } else {
                        slideInHorizontally(
                            initialOffsetX = { -it / 4 },
                            animationSpec = tween(250, easing = FastOutSlowInEasing)
                        ) + fadeIn(animationSpec = tween(200))
                    }
                },
                popExitTransition = {
                    if (reduceMotion) fadeOut(animationSpec = tween(140)) else slideOutHorizontally(
                        targetOffsetX = { it },
                        animationSpec = tween(Motion.DurationHudExit, easing = HudExitEasing)
                    ) + fadeOut(animationSpec = tween(140))
                }
            ) {
                com.euthopiar.ui.settings.tv.TvSettingsMasterDetailScreen(
                    initialCategory = com.euthopiar.ui.settings.tv.TvSettingsCategory.PLAYBACK,
                    isEmbeddedInTab = false,
                    onBack = { navController.popBackStack() }
                )
            }

            composable(
                route = "settings/appearance",
                enterTransition = {
                    if (reduceMotion) fadeIn(animationSpec = tween(180)) else slideInHorizontally(
                        initialOffsetX = { it },
                        animationSpec = tween(280, easing = FastOutSlowInEasing)
                    ) + fadeIn(animationSpec = tween(200))
                },
                exitTransition = {
                    if (reduceMotion) {
                        fadeOut(animationSpec = tween(180))
                    } else {
                        slideOutHorizontally(
                            targetOffsetX = { -it / 4 },
                            animationSpec = tween(280, easing = FastOutSlowInEasing)
                        ) + fadeOut(animationSpec = tween(200))
                    }
                },
                popEnterTransition = {
                    if (reduceMotion) {
                        fadeIn(animationSpec = tween(180))
                    } else {
                        slideInHorizontally(
                            initialOffsetX = { -it / 4 },
                            animationSpec = tween(250, easing = FastOutSlowInEasing)
                        ) + fadeIn(animationSpec = tween(200))
                    }
                },
                popExitTransition = {
                    if (reduceMotion) fadeOut(animationSpec = tween(140)) else slideOutHorizontally(
                        targetOffsetX = { it },
                        animationSpec = tween(Motion.DurationHudExit, easing = HudExitEasing)
                    ) + fadeOut(animationSpec = tween(140))
                }
            ) {
                com.euthopiar.ui.settings.tv.TvSettingsMasterDetailScreen(
                    initialCategory = com.euthopiar.ui.settings.tv.TvSettingsCategory.APPEARANCE,
                    isEmbeddedInTab = false,
                    onBack = { navController.popBackStack() }
                )
            }

            composable(
                route = "settings/integrations",
                enterTransition = {
                    if (reduceMotion) fadeIn(animationSpec = tween(180)) else slideInHorizontally(
                        initialOffsetX = { it },
                        animationSpec = tween(280, easing = FastOutSlowInEasing)
                    ) + fadeIn(animationSpec = tween(200))
                },
                exitTransition = {
                    if (reduceMotion) {
                        fadeOut(animationSpec = tween(180))
                    } else {
                        slideOutHorizontally(
                            targetOffsetX = { -it / 4 },
                            animationSpec = tween(280, easing = FastOutSlowInEasing)
                        ) + fadeOut(animationSpec = tween(200))
                    }
                },
                popEnterTransition = {
                    if (reduceMotion) {
                        fadeIn(animationSpec = tween(180))
                    } else {
                        slideInHorizontally(
                            initialOffsetX = { -it / 4 },
                            animationSpec = tween(250, easing = FastOutSlowInEasing)
                        ) + fadeIn(animationSpec = tween(200))
                    }
                },
                popExitTransition = {
                    if (reduceMotion) fadeOut(animationSpec = tween(140)) else slideOutHorizontally(
                        targetOffsetX = { it },
                        animationSpec = tween(Motion.DurationHudExit, easing = HudExitEasing)
                    ) + fadeOut(animationSpec = tween(140))
                }
            ) {
                com.euthopiar.ui.settings.tv.TvSettingsMasterDetailScreen(
                    initialCategory = com.euthopiar.ui.settings.tv.TvSettingsCategory.INTEGRATIONS,
                    isEmbeddedInTab = false,
                    onBack = { navController.popBackStack() }
                )
            }

            composable(
                route = "settings/plugins",
                enterTransition = {
                    if (reduceMotion) fadeIn(animationSpec = tween(180)) else slideInHorizontally(
                        initialOffsetX = { it },
                        animationSpec = tween(280, easing = FastOutSlowInEasing)
                    ) + fadeIn(animationSpec = tween(200))
                },
                exitTransition = {
                    if (reduceMotion) {
                        fadeOut(animationSpec = tween(180))
                    } else {
                        slideOutHorizontally(
                            targetOffsetX = { -it / 4 },
                            animationSpec = tween(280, easing = FastOutSlowInEasing)
                        ) + fadeOut(animationSpec = tween(200))
                    }
                },
                popEnterTransition = {
                    if (reduceMotion) {
                        fadeIn(animationSpec = tween(180))
                    } else {
                        slideInHorizontally(
                            initialOffsetX = { -it / 4 },
                            animationSpec = tween(250, easing = FastOutSlowInEasing)
                        ) + fadeIn(animationSpec = tween(200))
                    }
                },
                popExitTransition = {
                    if (reduceMotion) fadeOut(animationSpec = tween(140)) else slideOutHorizontally(
                        targetOffsetX = { it },
                        animationSpec = tween(Motion.DurationHudExit, easing = HudExitEasing)
                    ) + fadeOut(animationSpec = tween(140))
                }
            ) {
                com.euthopiar.ui.settings.tv.TvSettingsMasterDetailScreen(
                    initialCategory = com.euthopiar.ui.settings.tv.TvSettingsCategory.PLUGINS,
                    isEmbeddedInTab = false,
                    onBack = { navController.popBackStack() }
                )
            }

            composable(
                route = "settings/plugins/repo/{encodedRepoUrl}",
                arguments = listOf(
                    androidx.navigation.navArgument("encodedRepoUrl") {
                        type = androidx.navigation.NavType.StringType
                    }
                ),
                enterTransition = {
                    if (reduceMotion) fadeIn(animationSpec = tween(180)) else slideInHorizontally(
                        initialOffsetX = { it },
                        animationSpec = tween(280, easing = FastOutSlowInEasing)
                    ) + fadeIn(animationSpec = tween(200))
                },
                exitTransition = {
                    if (reduceMotion) {
                        fadeOut(animationSpec = tween(180))
                    } else {
                        slideOutHorizontally(
                            targetOffsetX = { -it / 4 },
                            animationSpec = tween(280, easing = FastOutSlowInEasing)
                        ) + fadeOut(animationSpec = tween(200))
                    }
                },
                popEnterTransition = {
                    if (reduceMotion) {
                        fadeIn(animationSpec = tween(180))
                    } else {
                        slideInHorizontally(
                            initialOffsetX = { -it / 4 },
                            animationSpec = tween(250, easing = FastOutSlowInEasing)
                        ) + fadeIn(animationSpec = tween(200))
                    }
                },
                popExitTransition = {
                    if (reduceMotion) fadeOut(animationSpec = tween(140)) else slideOutHorizontally(
                        targetOffsetX = { it },
                        animationSpec = tween(Motion.DurationHudExit, easing = HudExitEasing)
                    ) + fadeOut(animationSpec = tween(140))
                }
            ) { backStackEntry ->
                val encodedUrl = backStackEntry.arguments?.getString("encodedRepoUrl") ?: ""
                val decodedUrl = try {
                    java.net.URLDecoder.decode(encodedUrl, "UTF-8")
                } catch (_: Exception) {
                    encodedUrl
                }
                val pluginViewModel: com.euthopiar.ui.settings.PluginManagerViewModel =
                    androidx.lifecycle.viewmodel.compose.viewModel()
                com.euthopiar.ui.settings.tv.TvSettingsMasterDetailScreen(
                    initialCategory = com.euthopiar.ui.settings.tv.TvSettingsCategory.PLUGINS,
                    isEmbeddedInTab = false,
                    onBack = { navController.popBackStack() }
                )
                com.euthopiar.ui.settings.tv.TvRepoPluginsOverlay(
                    repoUrl = decodedUrl,
                    viewModel = pluginViewModel,
                    onDismiss = { navController.popBackStack() }
                )
            }

            composable(
                route = "settings/phone_companion",
                enterTransition = {
                    if (reduceMotion) fadeIn(animationSpec = tween(180)) else slideInHorizontally(
                        initialOffsetX = { it },
                        animationSpec = tween(280, easing = FastOutSlowInEasing)
                    ) + fadeIn(animationSpec = tween(200))
                },
                exitTransition = {
                    if (reduceMotion) fadeOut(animationSpec = tween(180)) else slideOutHorizontally(
                        targetOffsetX = { -it / 4 },
                        animationSpec = tween(280, easing = FastOutSlowInEasing)
                    ) + fadeOut(animationSpec = tween(200))
                },
                popEnterTransition = {
                    if (reduceMotion) fadeIn(animationSpec = tween(180)) else slideInHorizontally(
                        initialOffsetX = { -it / 4 },
                        animationSpec = tween(250, easing = FastOutSlowInEasing)
                    ) + fadeIn(animationSpec = tween(200))
                },
                popExitTransition = {
                    if (reduceMotion) fadeOut(animationSpec = tween(140)) else slideOutHorizontally(
                        targetOffsetX = { it },
                        animationSpec = tween(Motion.DurationHudExit, easing = HudExitEasing)
                    ) + fadeOut(animationSpec = tween(140))
                }
            ) {
                com.euthopiar.ui.settings.tv.TvSettingsMasterDetailScreen(
                    initialCategory = com.euthopiar.ui.settings.tv.TvSettingsCategory.PHONE_COMPANION,
                    isEmbeddedInTab = false,
                    onBack = { navController.popBackStack() }
                )
            }

            composable(
                route = "settings/storage",
                enterTransition = {
                    if (reduceMotion) fadeIn(animationSpec = tween(180)) else slideInHorizontally(
                        initialOffsetX = { it },
                        animationSpec = tween(280, easing = FastOutSlowInEasing)
                    ) + fadeIn(animationSpec = tween(200))
                },
                exitTransition = {
                    if (reduceMotion) {
                        fadeOut(animationSpec = tween(180))
                    } else {
                        slideOutHorizontally(
                            targetOffsetX = { -it / 4 },
                            animationSpec = tween(280, easing = FastOutSlowInEasing)
                        ) + fadeOut(animationSpec = tween(200))
                    }
                },
                popEnterTransition = {
                    if (reduceMotion) {
                        fadeIn(animationSpec = tween(180))
                    } else {
                        slideInHorizontally(
                            initialOffsetX = { -it / 4 },
                            animationSpec = tween(250, easing = FastOutSlowInEasing)
                        ) + fadeIn(animationSpec = tween(200))
                    }
                },
                popExitTransition = {
                    if (reduceMotion) fadeOut(animationSpec = tween(140)) else slideOutHorizontally(
                        targetOffsetX = { it },
                        animationSpec = tween(Motion.DurationHudExit, easing = HudExitEasing)
                    ) + fadeOut(animationSpec = tween(140))
                }
            ) {
                com.euthopiar.ui.settings.tv.TvSettingsMasterDetailScreen(
                    initialCategory = com.euthopiar.ui.settings.tv.TvSettingsCategory.STORAGE,
                    isEmbeddedInTab = false,
                    onBack = { navController.popBackStack() }
                )
            }

            composable(
                route = "settings/updates",
                enterTransition = {
                    if (reduceMotion) fadeIn(animationSpec = tween(180)) else slideInHorizontally(
                        initialOffsetX = { it },
                        animationSpec = tween(280, easing = FastOutSlowInEasing)
                    ) + fadeIn(animationSpec = tween(200))
                },
                exitTransition = {
                    if (reduceMotion) {
                        fadeOut(animationSpec = tween(180))
                    } else {
                        slideOutHorizontally(
                            targetOffsetX = { -it / 4 },
                            animationSpec = tween(280, easing = FastOutSlowInEasing)
                        ) + fadeOut(animationSpec = tween(200))
                    }
                },
                popEnterTransition = {
                    if (reduceMotion) {
                        fadeIn(animationSpec = tween(180))
                    } else {
                        slideInHorizontally(
                            initialOffsetX = { -it / 4 },
                            animationSpec = tween(250, easing = FastOutSlowInEasing)
                        ) + fadeIn(animationSpec = tween(200))
                    }
                },
                popExitTransition = {
                    if (reduceMotion) fadeOut(animationSpec = tween(140)) else slideOutHorizontally(
                        targetOffsetX = { it },
                        animationSpec = tween(Motion.DurationHudExit, easing = HudExitEasing)
                    ) + fadeOut(animationSpec = tween(140))
                }
            ) {
                com.euthopiar.ui.settings.tv.TvSettingsMasterDetailScreen(
                    initialCategory = com.euthopiar.ui.settings.tv.TvSettingsCategory.UPDATES,
                    isEmbeddedInTab = false,
                    onBack = { navController.popBackStack() }
                )
            }

            composable(
                route = "settings/about",
                enterTransition = {
                    if (reduceMotion) fadeIn(animationSpec = tween(180)) else slideInHorizontally(
                        initialOffsetX = { it },
                        animationSpec = tween(280, easing = FastOutSlowInEasing)
                    ) + fadeIn(animationSpec = tween(200))
                },
                exitTransition = {
                    if (reduceMotion) {
                        fadeOut(animationSpec = tween(180))
                    } else {
                        slideOutHorizontally(
                            targetOffsetX = { -it / 4 },
                            animationSpec = tween(280, easing = FastOutSlowInEasing)
                        ) + fadeOut(animationSpec = tween(200))
                    }
                },
                popEnterTransition = {
                    if (reduceMotion) {
                        fadeIn(animationSpec = tween(180))
                    } else {
                        slideInHorizontally(
                            initialOffsetX = { -it / 4 },
                            animationSpec = tween(250, easing = FastOutSlowInEasing)
                        ) + fadeIn(animationSpec = tween(200))
                    }
                },
                popExitTransition = {
                    if (reduceMotion) fadeOut(animationSpec = tween(140)) else slideOutHorizontally(
                        targetOffsetX = { it },
                        animationSpec = tween(Motion.DurationHudExit, easing = HudExitEasing)
                    ) + fadeOut(animationSpec = tween(140))
                }
            ) {
                com.euthopiar.ui.settings.tv.TvSettingsMasterDetailScreen(
                    initialCategory = com.euthopiar.ui.settings.tv.TvSettingsCategory.ABOUT,
                    isEmbeddedInTab = false,
                    onBack = { navController.popBackStack() }
                )
            }

            composable(
                route = "plugin_manager",
                enterTransition = {
                    when {
                        reduceMotion -> fadeIn(animationSpec = tween(180))
                        windowDimensions.isTV ->
                            fadeIn(animationSpec = tween(250, easing = FastOutSlowInEasing)) +
                                scaleIn(
                                    initialScale = 0.965f,
                                    animationSpec = tween(260, easing = FastOutSlowInEasing)
                                )
                        else ->
                            slideInHorizontally(
                                initialOffsetX = { it },
                                animationSpec = tween(280, easing = FastOutSlowInEasing)
                            ) + fadeIn(animationSpec = tween(200))
                    }
                },
                exitTransition = {
                    when {
                        reduceMotion -> fadeOut(animationSpec = tween(180))
                        windowDimensions.isTV ->
                            fadeOut(animationSpec = tween(190, easing = FastOutSlowInEasing)) +
                                scaleOut(
                                    targetScale = 0.98f,
                                    animationSpec = tween(190, easing = FastOutSlowInEasing)
                                )
                        else ->
                            slideOutHorizontally(
                                targetOffsetX = { -it / 4 },
                                animationSpec = tween(280, easing = FastOutSlowInEasing)
                            ) + fadeOut(animationSpec = tween(200))
                    }
                },
                popEnterTransition = {
                    when {
                        reduceMotion -> fadeIn(animationSpec = tween(180))
                        windowDimensions.isTV ->
                            fadeIn(animationSpec = tween(220, easing = FastOutSlowInEasing)) +
                                scaleIn(
                                    initialScale = 0.975f,
                                    animationSpec = tween(230, easing = FastOutSlowInEasing)
                                )
                        else ->
                            slideInHorizontally(
                                initialOffsetX = { -it / 4 },
                                animationSpec = tween(250, easing = FastOutSlowInEasing)
                            ) + fadeIn(animationSpec = tween(200))
                    }
                },
                popExitTransition = {
                    when {
                        reduceMotion -> fadeOut(animationSpec = tween(180))
                        windowDimensions.isTV ->
                            fadeOut(animationSpec = tween(190, easing = FastOutSlowInEasing)) +
                                scaleOut(
                                    targetScale = 0.965f,
                                    animationSpec = tween(200, easing = FastOutSlowInEasing)
                                )
                        else ->
                            slideOutHorizontally(
                                targetOffsetX = { it },
                                animationSpec = tween(250, easing = FastOutSlowInEasing)
                            ) + fadeOut(animationSpec = tween(200))
                    }
                }
            ) {
                com.euthopiar.ui.settings.tv.TvSettingsMasterDetailScreen(
                    initialCategory = com.euthopiar.ui.settings.tv.TvSettingsCategory.PLUGINS,
                    isEmbeddedInTab = false,
                    onBack = { navController.popBackStack() }
                )
            }
        }
                }

            val onNavTabSelected: (NavTab) -> Unit = { tab ->
                    if (tab == NavTab.HOME) {
                        tvContentFocusMemory?.let { mem ->
                            if (mem.hasSavedFocusTarget(NavTab.HOME.route)) {
                                mem.markPendingRestore(NavTab.HOME.route)
                            }
                        }
                        navController.popBackStack(NavTab.HOME.route, inclusive = false)
                    } else {
                        if (tab == NavTab.SEARCH || tab == NavTab.LIBRARY) {
                            tvContentFocusMemory?.let { mem ->
                                if (mem.hasSavedFocusTarget(tab.route)) {
                                    mem.markPendingRestore(tab.route)
                                }
                            }
                        }
                        navController.navigate(tab.route) {
                            popUpTo(navController.graph.startDestinationId) {
                                saveState = true
                            }
                            launchSingleTop = true
                            restoreState = true
                        }
                    }
                }
            if (showNavRail && NavChrome.useLauncherRail) {
                LauncherRail(
                    currentRoute = currentRoute,
                    onTabSelected = onNavTabSelected,
                    modifier = Modifier.align(Alignment.CenterStart)
                )
            } else if (showNavRail && NavChrome.useTopBar) {
                TopNavBar(
                    currentRoute = currentRoute,
                    onTabSelected = onNavTabSelected,
                    modifier = Modifier.align(Alignment.TopCenter)
                )
            } else if (showNavRail) {
                AdaptiveNavigationRail(
                    currentRoute = currentRoute,
                    onTabSelected = onNavTabSelected,
                    onTabReselected = { tab ->
                        val currentDest = navController.currentDestination?.route
                        if (currentDest != null && normalizeNavTabRoute(currentDest) != tab.route) {
                            if (tab == NavTab.HOME || tab == NavTab.SEARCH || tab == NavTab.LIBRARY) {
                                tvContentFocusMemory?.let { mem ->
                                    if (mem.hasSavedFocusTarget(tab.route)) {
                                        mem.markPendingRestore(tab.route)
                                    }
                                }
                            }
                            val popped = navController.popBackStack(tab.route, inclusive = false)
                            if (!popped) {
                                navController.navigate(tab.route) {
                                    popUpTo(navController.graph.startDestinationId) {
                                        saveState = true
                                    }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            }
                        } else {
                            coroutineScope.launch {
                                tabReselectionEvents.emit(tab)
                            }
                        }
                    },
                    isVisible = navbarVisible.value,
                    suppressFocus = isReturningFromFullscreen || isRailOverlaySuppressed,
                    contentFocusRequester = mainContentFocusRequester,
                    contentFocusMemory = tvContentFocusMemory,
                    modifier = Modifier.align(Alignment.CenterStart)
                )
            }

            val snackbarBottomPadding by animateDpAsState(
                targetValue = Dimens.spacing16,
                animationSpec = if (reduceMotion) {
                    snap()
                } else {
                    tween(durationMillis = 140, easing = HudExitEasing)
                },
                label = "snackbarBottomPadding"
            )
            AppSnackbarHost(
                hostState = snackbarHostState,
                bottomPadding = snackbarBottomPadding
            )
        }
    }
}
}

@Composable
fun PlaceholderScreen(
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.statusBars)
            .padding(horizontal = Dimens.spacing24, vertical = Dimens.spacing24)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.Center),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = title,
                style = AppTypography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = TextPrimary
            )
            Spacer(modifier = Modifier.height(Dimens.spacing8))
            Text(
                text = subtitle,
                style = AppTypography.bodyMedium,
                color = TextTertiary
            )
        }
    }
}

internal fun rfc3986Encode(value: String): String =
    URLEncoder.encode(value, "UTF-8").replace("+", "%20")

internal fun safeDoubleEncode(value: String): String {
    return rfc3986Encode(rfc3986Encode(value))
}

internal fun safeDecode(value: String): String {
    return try {
        val sanitized = value.replace("+", "%2B")
        URLDecoder.decode(sanitized, "UTF-8")
    } catch (_: Exception) {
        value
    }
}

internal fun buildDetailsRoute(
    mediaId: String,
    provider: String? = null,
    type: String? = null,
    depth: Int = 1,
    title: String? = null,
    posterUrl: String? = null,
    logoUrl: String? = null
): String {
    val safeId = mediaId.trim().ifBlank { "unknown" }
    val encodedId = safeDoubleEncode(safeId)
    val prov = if (provider.isNullOrBlank()) "tmdb" else provider
    val encodedProv = rfc3986Encode(prov)
    val typeStr = type ?: "MOVIE"
    val encodedTitle = title?.let { rfc3986Encode(it) } ?: ""
    val posterQuery = if (!posterUrl.isNullOrBlank()) "&posterUrl=${rfc3986Encode(posterUrl)}" else ""
    val logoQuery = if (!logoUrl.isNullOrBlank()) "&logoUrl=${rfc3986Encode(logoUrl)}" else ""
    return "details/$encodedId?provider=$encodedProv&type=$typeStr&depth=$depth&title=$encodedTitle$posterQuery$logoQuery"
}

internal fun buildPlayerRoute(
    mediaId: String,
    provider: String? = null,
    type: String? = null,
    episodeData: String? = null,
    mediaTitle: String? = null,
    episodeTitle: String? = null,
    season: Int = 0,
    episode: Int = 0,
    handoffId: String? = null
): String {
    val safeId = mediaId.trim().ifBlank { "unknown" }
    val encodedMediaId = safeDoubleEncode(safeId)
    val prov = if (provider.isNullOrBlank()) "tmdb" else provider
    val encodedProv = rfc3986Encode(prov)
    val typeStr = type ?: "MOVIE"
    val encodedEpData = episodeData?.let { rfc3986Encode(it) } ?: ""
    val encodedTitle = mediaTitle?.let { rfc3986Encode(it) } ?: ""
    val encodedEpTitle = episodeTitle?.let { rfc3986Encode(it) } ?: ""
    val handoffParam = handoffId?.takeIf { it.isNotBlank() }?.let { "&handoffId=${rfc3986Encode(it)}" } ?: ""
    return "player/$encodedMediaId?provider=$encodedProv&type=$typeStr&episodeData=$encodedEpData&mediaTitle=$encodedTitle&episodeTitle=$encodedEpTitle&season=$season&episode=$episode$handoffParam"
}
