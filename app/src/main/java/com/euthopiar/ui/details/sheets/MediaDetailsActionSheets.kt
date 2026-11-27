package com.euthopiar.ui.details.sheets

import android.os.Build
import android.view.View
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import com.euthopiar.ui.icons.LucideIcons
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import com.euthopiar.ui.theme.pressable
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.zIndex
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import androidx.lifecycle.findViewTreeLifecycleOwner
import androidx.lifecycle.lifecycleScope
import kotlin.math.roundToInt
import coil3.compose.AsyncImage
import com.euthopiar.data.repository.Playlist
import com.euthopiar.data.repository.PlaylistItem
import com.euthopiar.data.repository.PlaylistRepository
import com.euthopiar.ui.components.LocalTvContentFocusMemory
import com.euthopiar.ui.components.LocalTvContentFocusRoute
import com.euthopiar.ui.components.TvModalButtonRow
import com.euthopiar.ui.components.rememberTvGlassFocusColors
import com.euthopiar.ui.components.restoreFocusAfterFrame
import com.euthopiar.ui.components.tvClickable
import com.euthopiar.ui.library.sanitizeTitle
import com.euthopiar.ui.navigation.LocalNavbarVisible
import com.euthopiar.ui.theme.AppFontFamily
import com.euthopiar.ui.theme.Dimens
import com.euthopiar.ui.theme.EuthopiarGlassTokens
import com.euthopiar.ui.theme.EuthopiarMotionTokens
import com.euthopiar.ui.theme.HairlineWidth
import com.euthopiar.ui.theme.HudExitEasing
import com.euthopiar.ui.theme.LocalAmoledMode
import com.euthopiar.ui.theme.LocalReduceMotion
import com.euthopiar.ui.theme.Motion
import com.euthopiar.ui.theme.heroMoodGlassSurface
import com.euthopiar.ui.theme.rememberHeroMoodGlassColor
import com.euthopiar.ui.theme.rememberWindowDimensions
import dev.chrisbanes.haze.HazeState
import kotlinx.coroutines.android.awaitFrame
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

enum class SheetScreen {
    WATCHLIST_CATEGORY,
    ADD_TO_PLAYLIST,
    NEW_PLAYLIST_NAMING
}

/**
 * Unified Frosted Glass Bottom Sheet for Media Details:
 * Handles:
 * 1. Watchlist Category selection
 * 2. Add to Playlist (Empty, Populated)
 * 3. In-sheet "New playlist" creation flow
 *
 * Implements smooth 60fps in-sheet transitions with back stack preservation.
 */
@Composable
fun MediaDetailsActionSheet(
    mediaId: String,
    title: String,
    posterUrl: String? = null,
    backdropUrl: String? = null,
    isTvSeries: Boolean = false,
    year: Int? = null,
    provider: String? = null,
    seasonNumber: Int? = null,
    episodeNumber: Int? = null,
    episodeTitle: String? = null,
    episodeData: String? = null,
    initialScreen: SheetScreen = SheetScreen.WATCHLIST_CATEGORY,
    watchlistStatus: String? = null,
    onSelectWatchlistCategory: ((categoryKey: String, categoryLabel: String) -> Unit)? = null,
    onRemoveFromWatchlist: (() -> Unit)? = null,
    onPlaylistAction: ((message: String) -> Unit)? = null,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    hazeState: HazeState? = null
) {
    val context = LocalContext.current
    val playlistRepository = remember { PlaylistRepository.getInstance(context) }
    val userPlaylists by playlistRepository.userPlaylists.collectAsState()
    val scope = rememberCoroutineScope()
    val reduceMotion = LocalReduceMotion.current
    val configuration = LocalConfiguration.current
    val density = LocalDensity.current
    val navbarVisible = LocalNavbarVisible.current
    val isTv = rememberWindowDimensions().isTV
    val parentFocusMemory = LocalTvContentFocusMemory.current
    val parentFocusRoute = LocalTvContentFocusRoute.current ?: parentFocusMemory?.activeRoute
    val parentView = LocalView.current

    DisposableEffect(navbarVisible) {
        val previousVisible = navbarVisible.value
        navbarVisible.value = false
        onDispose {
            navbarVisible.value = previousVisible
        }
    }

    val sheetProgress = remember { Animatable(0f) }
    var dragOffsetY by remember { mutableFloatStateOf(0f) }
    var isDismissing by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        if (reduceMotion) {
            sheetProgress.snapTo(1f)
        } else {
            sheetProgress.animateTo(
                targetValue = 1f,
                animationSpec = EuthopiarMotionTokens.SpringDialogScale
            )
        }
    }

    val dismissWithAnim: () -> Unit = {
        if (!isDismissing) {
            isDismissing = true
            scope.launch {
                if (reduceMotion) {
                    onDismiss()
                } else {
                    sheetProgress.animateTo(
                        targetValue = 0f,
                        animationSpec = tween(durationMillis = Motion.DurationHudExit, easing = HudExitEasing)
                    )
                    onDismiss()
                }
            }
        }
    }

    val cleanTitle = remember(title) { sanitizeTitle(title) }

    val playlistItem = remember(mediaId, title, posterUrl, backdropUrl, isTvSeries, seasonNumber, episodeNumber, episodeTitle, episodeData) {
        PlaylistItem(
            mediaId = mediaId,
            title = cleanTitle,
            posterUrl = posterUrl,
            backdropUrl = backdropUrl,
            isTvSeries = isTvSeries,
            year = year,
            provider = provider,
            seasonNumber = seasonNumber,
            episodeNumber = episodeNumber,
            episodeTitle = episodeTitle?.let { sanitizeTitle(it) },
            episodeData = episodeData
        )
    }

    var currentScreen by remember { mutableStateOf(initialScreen) }
    var isEditingPlaylistName by remember { mutableStateOf(false) }
    // Track if navigated into playlist from watchlist
    var navigatedFromWatchlist by remember { mutableStateOf(initialScreen == SheetScreen.WATCHLIST_CATEGORY) }

    LaunchedEffect(currentScreen) {
        if (currentScreen != SheetScreen.NEW_PLAYLIST_NAMING) {
            isEditingPlaylistName = false
        }
    }

    // Intercept back key at both the host composition and the TV dialog window so
    // back presses never leak through to pop the underlying MediaDetails route.
    val handleSheetBack: () -> Unit = {
        when (currentScreen) {
            SheetScreen.NEW_PLAYLIST_NAMING -> currentScreen = SheetScreen.ADD_TO_PLAYLIST
            SheetScreen.ADD_TO_PLAYLIST -> {
                if (navigatedFromWatchlist && initialScreen == SheetScreen.WATCHLIST_CATEGORY) {
                    currentScreen = SheetScreen.WATCHLIST_CATEGORY
                } else {
                    dismissWithAnim()
                }
            }
            SheetScreen.WATCHLIST_CATEGORY -> dismissWithAnim()
        }
    }
    if (!isTv) {
        BackHandler(enabled = true, onBack = handleSheetBack)
    }

    val isAmoled = LocalAmoledMode.current
    val maxSheetHeight = (configuration.screenHeightDp * if (isTv) 0.78f else 0.85f).dp
    var sheetHeightPx by remember { mutableFloatStateOf(0f) }

    val sheetShape = if (isTv) {
        RoundedCornerShape(EuthopiarGlassTokens.RadiusDialog)
    } else {
        RoundedCornerShape(topStart = EuthopiarGlassTokens.RadiusSheet, topEnd = EuthopiarGlassTokens.RadiusSheet)
    }
    val heroMoodColor = rememberHeroMoodGlassColor(label = "detailsActionSheetMood")

    @Composable
    fun SheetScreenHost(includeDragHandle: Boolean) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .then(if (isTv) Modifier.padding(top = 20.dp, bottom = 20.dp) else Modifier.navigationBarsPadding().imePadding().padding(bottom = 16.dp))
        ) {
            if (includeDragHandle) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 10.dp, bottom = 6.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(width = 36.dp, height = 4.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.28f))
                    )
                }
            }

            AnimatedContent(
                targetState = currentScreen,
                transitionSpec = {
                    if (reduceMotion) {
                        fadeIn(tween(120)) togetherWith fadeOut(tween(120))
                    } else {
                        val isMovingForward = when {
                            initialState == SheetScreen.WATCHLIST_CATEGORY && targetState == SheetScreen.ADD_TO_PLAYLIST -> true
                            initialState == SheetScreen.ADD_TO_PLAYLIST && targetState == SheetScreen.NEW_PLAYLIST_NAMING -> true
                            else -> false
                        }
                        if (isMovingForward) {
                            (slideInHorizontally(tween(220, easing = FastOutSlowInEasing)) { 24 } + fadeIn(tween(200)))
                                .togetherWith(slideOutHorizontally(tween(160, easing = FastOutSlowInEasing)) { -24 } + fadeOut(tween(150)))
                        } else {
                            (slideInHorizontally(tween(220, easing = FastOutSlowInEasing)) { -24 } + fadeIn(tween(200)))
                                .togetherWith(slideOutHorizontally(tween(160, easing = FastOutSlowInEasing)) { 24 } + fadeOut(tween(150)))
                        }
                    }
                },
                label = "sheetContentTransition"
            ) { screen ->
                when (screen) {
                    SheetScreen.WATCHLIST_CATEGORY -> {
                        WatchlistCategoryContent(
                            title = cleanTitle,
                            currentStatus = watchlistStatus,
                            isTv = isTv,
                            onSelectCategory = { statusKey, label ->
                                onSelectWatchlistCategory?.invoke(statusKey, label)
                                scope.launch {
                                    delay(250)
                                    dismissWithAnim()
                                }
                            },
                            onNavigateToPlaylist = {
                                navigatedFromWatchlist = true
                                currentScreen = SheetScreen.ADD_TO_PLAYLIST
                            },
                            onRemoveFromWatchlist = {
                                onRemoveFromWatchlist?.invoke()
                                scope.launch {
                                    delay(150)
                                    dismissWithAnim()
                                }
                            }
                        )
                    }

                    SheetScreen.ADD_TO_PLAYLIST -> {
                        AddToPlaylistContent(
                            title = cleanTitle,
                            playlists = userPlaylists,
                            playlistItem = playlistItem,
                            hasBackButton = navigatedFromWatchlist && initialScreen == SheetScreen.WATCHLIST_CATEGORY,
                            isTv = isTv,
                            onBack = { currentScreen = SheetScreen.WATCHLIST_CATEGORY },
                            onNewPlaylistClick = { currentScreen = SheetScreen.NEW_PLAYLIST_NAMING },
                            onTogglePlaylist = { pl, isAlreadyIn ->
                                if (isAlreadyIn) {
                                    playlistRepository.removeItemFromPlaylist(pl.id, playlistItem.uniqueKey)
                                    onPlaylistAction?.invoke("Removed from ${pl.title}")
                                } else {
                                    playlistRepository.addItemToPlaylist(pl.id, playlistItem)
                                    onPlaylistAction?.invoke("Added to ${pl.title}")
                                }
                            }
                        )
                    }

                    SheetScreen.NEW_PLAYLIST_NAMING -> {
                        NewPlaylistNamingContent(
                            existingPlaylists = userPlaylists,
                            isTv = isTv,
                            onEditingStateChange = { isEditingPlaylistName = it },
                            onBack = {
                                isEditingPlaylistName = false
                                currentScreen = SheetScreen.ADD_TO_PLAYLIST
                            },
                            onConfirm = { newName ->
                                isEditingPlaylistName = false
                                val created = playlistRepository.createPlaylist(newName)
                                playlistRepository.addItemToPlaylist(created.id, playlistItem)
                                onPlaylistAction?.invoke("Added to ${created.title}")
                                dismissWithAnim()
                            }
                        )
                    }
                }
            }
        }
    }

    if (isTv) {
        DisposableEffect(parentView, parentFocusMemory, parentFocusRoute) {
            onDispose {
                if (parentFocusMemory != null && parentFocusRoute != null) {
                    val lifecycleOwner = parentView.findViewTreeLifecycleOwner()
                    if (lifecycleOwner != null) {
                        lifecycleOwner.lifecycleScope.launch {
                            awaitFrame()
                            var remainingFrames = 6
                            while (parentView.isAttachedToWindow &&
                                !parentView.hasWindowFocus() &&
                                remainingFrames > 0
                            ) {
                                awaitFrame()
                                remainingFrames--
                            }
                            if (parentView.isAttachedToWindow &&
                                parentView.hasWindowFocus() &&
                                parentFocusMemory.activeRoute == parentFocusRoute
                            ) {
                                parentFocusMemory.restoreFocusAfterFrame(parentFocusRoute)
                            }
                        }
                    } else {
                        parentView.postOnAnimation {
                            if (parentView.isAttachedToWindow &&
                                parentView.hasWindowFocus() &&
                                parentFocusMemory.activeRoute == parentFocusRoute
                            ) {
                                parentFocusMemory.tryRestoreExactForRoute(parentFocusRoute) ||
                                    parentFocusMemory.restoreFallbackForRoute(parentFocusRoute)
                            }
                        }
                    }
                }
            }
        }

        Dialog(
            onDismissRequest = dismissWithAnim,
            properties = DialogProperties(
                dismissOnBackPress = !isEditingPlaylistName,
                dismissOnClickOutside = true,
                usePlatformDefaultWidth = false,
                decorFitsSystemWindows = false
            )
        ) {
            val dialogView = LocalView.current
            androidx.compose.runtime.SideEffect {
                val window = (dialogView.parent as? DialogWindowProvider)?.window
                    ?: generateSequence(dialogView.parent) { it.parent }
                        .filterIsInstance<DialogWindowProvider>()
                        .firstOrNull()?.window
                if (window != null) {
                    window.setDimAmount(0f)
                    window.clearFlags(WindowManager.LayoutParams.FLAG_BLUR_BEHIND)
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                        val lp = window.attributes
                        if (lp.blurBehindRadius != 0) {
                            lp.blurBehindRadius = 0
                            window.attributes = lp
                        }
                    }
                }
            }

            var sheetBackArmed by remember { mutableStateOf(false) }
            BackHandler(enabled = !isEditingPlaylistName && !sheetBackArmed, onBack = handleSheetBack)
            CompositionLocalProvider(LocalTvContentFocusMemory provides null) {
                Box(
                    modifier = modifier
                        .fillMaxSize()
                        .drawBehind {
                            val a = if (reduceMotion) 1f else (sheetProgress.value / (250f / 340f)).coerceIn(0f, 1f)
                            drawRect(Color.Black.copy(alpha = (EuthopiarGlassTokens.ScrimAlpha * a).coerceIn(0f, EuthopiarGlassTokens.ScrimAlpha)))
                        }
                        .onPreviewKeyEvent { event ->
                            if (!isEditingPlaylistName && (event.key == Key.Back || event.key == Key.Escape)) {
                                when (event.type) {
                                    KeyEventType.KeyDown -> {
                                        if (event.nativeKeyEvent.repeatCount == 0) {
                                            sheetBackArmed = true
                                        }
                                        true
                                    }
                                    KeyEventType.KeyUp -> {
                                        val wasArmed = sheetBackArmed
                                        sheetBackArmed = false
                                        if (wasArmed && !event.nativeKeyEvent.isCanceled) {
                                            handleSheetBack()
                                        }
                                        true
                                    }
                                    else -> true
                                }
                            } else {
                                false
                            }
                        }
                        .pointerInput(Unit) {
                            detectTapGestures { dismissWithAnim() }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .widthIn(min = 420.dp, max = 520.dp)
                            .heightIn(max = maxSheetHeight)
                            .padding(Dimens.TvOverscanPadding)
                            .graphicsLayer {
                                val v = if (reduceMotion) 1f else sheetProgress.value.coerceIn(0f, 1f)
                                val scale = if (reduceMotion) 1f else 0.94f + 0.06f * v
                                scaleX = scale
                                scaleY = scale
                                alpha = v
                            }
                            .pointerInput(Unit) {
                                detectTapGestures { }
                            }
                            .heroMoodGlassSurface(
                                shape = sheetShape,
                                moodColor = heroMoodColor,
                                isAmoled = isAmoled,
                                hazeState = null,
                                blurRadius = EuthopiarGlassTokens.BlurRadius,
                                borderWidth = HairlineWidth,
                                topLightAlpha = 0.12f,
                                catchlightAlpha = 0.40f,
                                useWindowBlurTranslucentFill = false
                            )
                    ) {
                        SheetScreenHost(includeDragHandle = false)
                    }
                }
            }
        }
    } else {
        Box(
            modifier = modifier
                .fillMaxSize()
                .zIndex(100f)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = dismissWithAnim
                )
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .drawBehind {
                        val a = if (reduceMotion) 1f else (sheetProgress.value / (250f / 340f)).coerceIn(0f, 1f)
                        drawRect(Color.Black.copy(alpha = (EuthopiarGlassTokens.ScrimAlpha * a).coerceIn(0f, EuthopiarGlassTokens.ScrimAlpha)))
                    }
            )

            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .heightIn(max = maxSheetHeight)
                    .onGloballyPositioned { coordinates ->
                        sheetHeightPx = coordinates.size.height.toFloat()
                    }
                    .offset {
                        val v = if (reduceMotion) 1f else sheetProgress.value
                        val slideDistance = if (sheetHeightPx > 0f) sheetHeightPx else with(density) { maxSheetHeight.toPx() }
                        val currentY = (1f - v) * slideDistance + dragOffsetY
                        IntOffset(0, currentY.roundToInt())
                    }
                    .focusProperties { canFocus = false }
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = { /* prevent click through */ }
                    )
                    .draggable(
                        state = rememberDraggableState { delta ->
                            val next = dragOffsetY + if (dragOffsetY + delta < 0f) delta * 0.18f else delta
                            dragOffsetY = next.coerceAtLeast(-24f)
                        },
                        orientation = Orientation.Vertical,
                        onDragStopped = { velocity ->
                            val projected = dragOffsetY + (velocity * 0.15f)
                            if (dragOffsetY > 120f || (dragOffsetY > 24f && velocity > 900f) || projected > 220f) {
                                dismissWithAnim()
                            } else {
                                scope.launch {
                                    Animatable(dragOffsetY).animateTo(
                                        targetValue = 0f,
                                        initialVelocity = velocity,
                                        animationSpec = spring(
                                            dampingRatio = Spring.DampingRatioLowBouncy,
                                            stiffness = Spring.StiffnessMedium
                                        )
                                    ) {
                                        dragOffsetY = value
                                    }
                                }
                            }
                        }
                    )
                    .heroMoodGlassSurface(
                        shape = sheetShape,
                        moodColor = heroMoodColor,
                        isAmoled = isAmoled,
                        hazeState = hazeState,
                        blurRadius = EuthopiarGlassTokens.BlurRadius,
                        borderWidth = EuthopiarGlassTokens.HairlineWidth,
                        topLightAlpha = 0.11f,
                        catchlightAlpha = 0.36f
                    )
            ) {
                SheetScreenHost(includeDragHandle = true)
            }
        }
    }
}

/**
 * Sheet 1: Watchlist Category Content
 */
@Composable
private fun WatchlistCategoryContent(
    title: String,
    currentStatus: String?,
    isTv: Boolean,
    onSelectCategory: (statusKey: String, label: String) -> Unit,
    onNavigateToPlaylist: () -> Unit,
    onRemoveFromWatchlist: () -> Unit
) {
    var selectedCategoryKey by remember(currentStatus) { mutableStateOf(currentStatus) }
    val firstFocusRequester = remember { FocusRequester() }
    LaunchedEffect(isTv) {
        if (isTv) {
            withFrameNanos { }
            runCatching { firstFocusRequester.requestFocus() }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = if (isTv) 28.dp else 18.dp)
    ) {
        Text(
            text = "Add to watchlist",
            style = TextStyle(
                fontFamily = AppFontFamily,
                fontWeight = FontWeight.Medium,
                fontSize = 26.sp,
                lineHeight = (26 * 1.05).sp,
                letterSpacing = (-0.02).sp,
                color = Color.White
            )
        )
        Spacer(modifier = Modifier.height(3.dp))
        Text(
            text = title,
            style = TextStyle(
                fontFamily = AppFontFamily,
                fontWeight = FontWeight.Normal,
                fontSize = if (isTv) 16.sp else 12.sp,
                lineHeight = if (isTv) 22.sp else 16.sp,
                color = Color.White.copy(alpha = 0.68f)
            ),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )

        Spacer(modifier = Modifier.height(12.dp))
        HorizontalDivider(thickness = HairlineWidth, color = Color.White.copy(alpha = 0.14f))
        if (isTv) Spacer(modifier = Modifier.height(10.dp))

        val categories = remember {
            listOf(
                Triple("TO_BE_WATCHED", "To be watched", "Save it for later"),
                Triple("WATCHING", "Watching", "Pick up where you left off"),
                Triple("COMPLETED", "Completed", "Finished it")
            )
        }
        val initialFocusIndex = remember(currentStatus) {
            categories.indexOfFirst { it.first == currentStatus }.coerceAtLeast(0)
        }

        Column(
            verticalArrangement = Arrangement.spacedBy(if (isTv) 8.dp else 0.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            categories.forEachIndexed { index, (key, label, hint) ->
                val icon = when (key) {
                    "TO_BE_WATCHED" -> LucideIcons.Bookmark
                    "WATCHING" -> LucideIcons.Play
                    else -> LucideIcons.CheckCircle
                }
                val isSelected = selectedCategoryKey == key

                SheetActionRow(
                    icon = icon,
                    title = label,
                    hint = hint,
                    isSelected = isSelected,
                    showRadio = true,
                    isTv = isTv,
                    modifier = if (index == initialFocusIndex && isTv) Modifier.focusRequester(firstFocusRequester) else Modifier,
                    onClick = {
                        if (isSelected) {
                            selectedCategoryKey = null
                            onRemoveFromWatchlist()
                        } else {
                            selectedCategoryKey = key
                            onSelectCategory(key, label)
                        }
                    }
                )

                if (!isTv) {
                    HorizontalDivider(thickness = HairlineWidth, color = Color.White.copy(alpha = 0.14f))
                }
            }
        }

        if (isTv) {
            Spacer(modifier = Modifier.height(10.dp))
            HorizontalDivider(thickness = HairlineWidth, color = Color.White.copy(alpha = 0.14f))
            Spacer(modifier = Modifier.height(10.dp))
        }

        SheetActionRow(
            icon = LucideIcons.PlaylistAdd,
            title = "Add to playlist",
            hint = null,
            trailingIcon = LucideIcons.ChevronRight,
            isTv = isTv,
            onClick = onNavigateToPlaylist
        )

        if (!currentStatus.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(if (isTv) 10.dp else 0.dp))
            HorizontalDivider(thickness = HairlineWidth, color = Color.White.copy(alpha = 0.14f))
            Spacer(modifier = Modifier.height(10.dp))
            var removeFocused by remember { mutableStateOf(false) }
            val removeColors = if (isTv) {
                rememberTvGlassFocusColors(
                    isFocused = removeFocused,
                    unfocusedContainer = Color.White.copy(alpha = 0.06f),
                    focusedContainer = Color.White,
                    focusedContentColor = Color(0xFF991B1B),
                    unfocusedContentColor = Color.White.copy(alpha = 0.86f),
                    unselectedContentColor = Color.White.copy(alpha = 0.86f),
                    unfocusedBorderAlpha = 0.14f,
                    reduceMotion = LocalReduceMotion.current
                )
            } else null
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(if (isTv) 48.dp else 44.dp)
                    .zIndex(if (isTv && removeFocused) 2f else 0f)
                    .then(
                        if (isTv && removeColors != null) {
                            Modifier
                                .tvClickable(
                                    shape = RoundedCornerShape(14.dp),
                                    focusedScale = EuthopiarMotionTokens.ControlFocusScale,
                                    pressScale = EuthopiarMotionTokens.KeyPressRecoilScale,
                                    focusedBorderWidth = 0.dp,
                                    focusedElevation = 6.dp,
                                    onFocusChange = { removeFocused = it },
                                    onClickLabel = "Remove from watchlist",
                                    onClick = onRemoveFromWatchlist
                                )
                                .clip(RoundedCornerShape(14.dp))
                                .background(removeColors.containerColor)
                                .border(HairlineWidth, removeColors.borderColor, RoundedCornerShape(14.dp))
                        } else {
                            Modifier.clickable(
                                role = Role.Button,
                                onClick = onRemoveFromWatchlist
                            )
                        }
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Remove from watchlist",
                    style = TextStyle(
                        fontFamily = AppFontFamily,
                        fontWeight = if (isTv && removeFocused) FontWeight.Bold else FontWeight.Medium,
                        fontSize = if (isTv) 16.sp else 13.sp,
                        color = if (isTv && removeColors != null) removeColors.contentColor else Color.White.copy(alpha = 0.65f)
                    )
                )
            }
        }
    }
}

/**
 * Sheet 2: Add to Playlist Content
 */
@Composable
private fun AddToPlaylistContent(
    title: String,
    playlists: List<Playlist>,
    playlistItem: PlaylistItem,
    hasBackButton: Boolean,
    isTv: Boolean,
    onBack: () -> Unit,
    onNewPlaylistClick: () -> Unit,
    onTogglePlaylist: (Playlist, Boolean) -> Unit
) {
    val primaryFocusRequester = remember { FocusRequester() }
    LaunchedEffect(isTv) {
        if (isTv) {
            withFrameNanos { }
            runCatching { primaryFocusRequester.requestFocus() }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = if (isTv) 28.dp else 18.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (hasBackButton) {
                var backFocused by remember { mutableStateOf(false) }
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .then(
                            if (isTv) {
                                Modifier.tvClickable(
                                    shape = RoundedCornerShape(12.dp),
                                    focusedScale = EuthopiarMotionTokens.ControlFocusScale,
                                    pressScale = EuthopiarMotionTokens.KeyPressRecoilScale,
                                    focusedBorderWidth = 0.dp,
                                    onFocusChange = { backFocused = it },
                                    onClickLabel = "Back to categories",
                                    onClick = onBack
                                )
                            } else {
                                Modifier.pressable(onClick = onBack)
                            }
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (isTv && backFocused) Color.White else Color.White.copy(alpha = 0.07f))
                            .border(HairlineWidth, Color.White.copy(alpha = 0.16f), RoundedCornerShape(10.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = LucideIcons.ArrowBack,
                            contentDescription = "Back to categories",
                            tint = if (isTv && backFocused) Color(0xFF0B0B0F) else Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.width(6.dp))
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Add to playlist",
                    style = TextStyle(
                        fontFamily = AppFontFamily,
                        fontWeight = FontWeight.Medium,
                        fontSize = 26.sp,
                        lineHeight = (26 * 1.05).sp,
                        letterSpacing = (-0.02).sp,
                        color = Color.White
                    )
                )
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = title,
                    style = TextStyle(
                        fontFamily = AppFontFamily,
                        fontWeight = FontWeight.Normal,
                        fontSize = if (isTv) 16.sp else 12.sp,
                        lineHeight = if (isTv) 22.sp else 16.sp,
                        color = Color.White.copy(alpha = 0.68f)
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
        HorizontalDivider(thickness = HairlineWidth, color = Color.White.copy(alpha = 0.14f))
        if (isTv) Spacer(modifier = Modifier.height(10.dp))

        SheetActionRow(
            icon = LucideIcons.Add,
            title = "New playlist",
            hint = null,
            trailingIcon = LucideIcons.ChevronRight,
            isTv = isTv,
            modifier = if (isTv) Modifier.focusRequester(primaryFocusRequester) else Modifier,
            onClick = onNewPlaylistClick
        )

        if (isTv) Spacer(modifier = Modifier.height(10.dp))
        HorizontalDivider(thickness = HairlineWidth, color = Color.White.copy(alpha = 0.14f))

        if (playlists.isEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 34.dp, bottom = 26.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(52.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(Color.White.copy(alpha = 0.07f))
                        .border(HairlineWidth, Color.White.copy(alpha = 0.16f), RoundedCornerShape(18.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = LucideIcons.PlaylistAdd,
                        contentDescription = null,
                        tint = Color.White.copy(alpha = 0.70f),
                        modifier = Modifier.size(24.dp)
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                Text(
                    text = "No playlists yet",
                    style = TextStyle(
                        fontFamily = AppFontFamily,
                        fontWeight = FontWeight.Medium,
                        fontSize = if (isTv) 18.sp else 16.sp,
                        color = Color.White
                    )
                )

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = "Create one to group titles you love.",
                    style = TextStyle(
                        fontFamily = AppFontFamily,
                        fontWeight = FontWeight.Normal,
                        fontSize = if (isTv) 16.sp else 12.sp,
                        color = Color.White.copy(alpha = 0.64f)
                    )
                )
            }
            HorizontalDivider(thickness = HairlineWidth, color = Color.White.copy(alpha = 0.14f))
        } else {
            val playlistListState = rememberLazyListState()
            Box(modifier = Modifier.fillMaxWidth()) {
                LazyColumn(
                    state = playlistListState,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 380.dp),
                    contentPadding = if (isTv) PaddingValues(vertical = 8.dp, horizontal = 4.dp) else PaddingValues(0.dp),
                    verticalArrangement = Arrangement.spacedBy(if (isTv) 8.dp else 0.dp)
                ) {
                    items(
                        items = playlists,
                        key = { it.id },
                        contentType = { "sheet_playlist_row" }
                    ) { playlist ->
                        val isAlreadyIn = remember(playlist.items, playlistItem.uniqueKey) {
                            playlist.items.any { it.uniqueKey == playlistItem.uniqueKey }
                        }

                        val firstPoster = remember(playlist.items) {
                            playlist.items.firstNotNullOfOrNull { it.posterUrl ?: it.backdropUrl }
                        }

                        SheetPlaylistRow(
                            playlist = playlist,
                            posterUrl = firstPoster,
                            isSelected = isAlreadyIn,
                            isTv = isTv,
                            onClick = { onTogglePlaylist(playlist, isAlreadyIn) }
                        )

                        if (!isTv) {
                            HorizontalDivider(thickness = HairlineWidth, color = Color.White.copy(alpha = 0.14f))
                        }
                    }
                }

                if (playlistListState.canScrollForward) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .height(36.dp)
                            .background(
                                Brush.verticalGradient(
                                    listOf(Color.Transparent, Color(0xCC0B0B10))
                                )
                            )
                    )
                }
            }
        }
    }
}

/**
 * Sheet 2 - Subpage: New Playlist Naming Step
 */
@Composable
private fun NewPlaylistNamingContent(
    existingPlaylists: List<Playlist>,
    isTv: Boolean,
    onEditingStateChange: (Boolean) -> Unit = {},
    onBack: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    val namePillRequester = remember { FocusRequester() }
    val textInputRequester = remember { FocusRequester() }
    val cancelButtonRequester = remember { FocusRequester() }
    val confirmButtonRequester = remember { FocusRequester() }
    val keyboardController = LocalSoftwareKeyboardController.current
    val reduceMotion = LocalReduceMotion.current
    val shakeOffset = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    var isEditingName by remember { mutableStateOf(false) }

    LaunchedEffect(isTv) {
        onEditingStateChange(false)
        withFrameNanos { }
        if (isTv) {
            runCatching { namePillRequester.requestFocus() }
        } else {
            runCatching { textInputRequester.requestFocus() }
        }
    }

    LaunchedEffect(isTv, isEditingName) {
        if (!isTv) return@LaunchedEffect
        onEditingStateChange(isEditingName)
        if (isEditingName) {
            withFrameNanos { }
            runCatching { textInputRequester.requestFocus() }
            keyboardController?.show()
        }
    }

    fun exitTvEditMode(moveToConfirm: Boolean) {
        if (!isTv) return
        isEditingName = false
        onEditingStateChange(false)
        keyboardController?.hide()
        scope.launch {
            withFrameNanos { }
            val target = if (moveToConfirm) confirmButtonRequester else namePillRequester
            runCatching { target.requestFocus() }
        }
    }

    if (isTv && isEditingName) {
        BackHandler(enabled = true) {
            exitTvEditMode(moveToConfirm = false)
        }
    }

    val trimmed = name.trim()
    val isDuplicate = remember(trimmed, existingPlaylists) {
        trimmed.isNotEmpty() && existingPlaylists.any { it.title.equals(trimmed, ignoreCase = true) }
    }

    fun triggerShake() {
        if (!reduceMotion) {
            scope.launch {
                shakeOffset.animateTo(4f, tween(40))
                shakeOffset.animateTo(-4f, tween(40))
                shakeOffset.animateTo(3f, tween(40))
                shakeOffset.animateTo(-3f, tween(40))
                shakeOffset.animateTo(0f, tween(40))
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = if (isTv) 28.dp else 18.dp)
    ) {
        var backFocused by remember { mutableStateOf(false) }
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .then(
                        if (isTv) {
                            Modifier.tvClickable(
                                shape = RoundedCornerShape(12.dp),
                                focusedScale = EuthopiarMotionTokens.ControlFocusScale,
                                pressScale = EuthopiarMotionTokens.KeyPressRecoilScale,
                                focusedBorderWidth = 0.dp,
                                onFocusChange = { backFocused = it },
                                onClickLabel = "Back",
                                onClick = {
                                    isEditingName = false
                                    onEditingStateChange(false)
                                    keyboardController?.hide()
                                    onBack()
                                }
                            )
                        } else {
                            Modifier.pressable(onClick = onBack)
                        }
                    ),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (isTv && backFocused) Color.White else Color.White.copy(alpha = 0.07f))
                        .border(HairlineWidth, Color.White.copy(alpha = 0.16f), RoundedCornerShape(10.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = LucideIcons.ArrowBack,
                        contentDescription = "Back",
                        tint = if (isTv && backFocused) Color(0xFF0B0B0F) else Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.width(6.dp))

            Text(
                text = "New playlist",
                style = TextStyle(
                    fontFamily = AppFontFamily,
                    fontWeight = FontWeight.Medium,
                    fontSize = 26.sp,
                    lineHeight = (26 * 1.05).sp,
                    letterSpacing = (-0.02).sp,
                    color = Color.White
                )
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Glass Text Field (48dp tall; TV uses explicit OK-to-edit pill so D-pad never traps in IME)
        if (isTv && !isEditingName) {
            var isPillFocused by remember { mutableStateOf(false) }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .offset { IntOffset(shakeOffset.value.roundToInt(), 0) }
                    .height(50.dp)
                    .zIndex(if (isPillFocused) 2f else 0f)
                    .focusRequester(namePillRequester)
                    .tvClickable(
                        shape = RoundedCornerShape(14.dp),
                        focusedScale = EuthopiarMotionTokens.ControlFocusScale,
                        pressScale = EuthopiarMotionTokens.KeyPressRecoilScale,
                        focusedBorderWidth = 0.dp,
                        focusedElevation = 6.dp,
                        onFocusChange = { isPillFocused = it },
                        onClickLabel = "Edit playlist name",
                        onClick = { isEditingName = true }
                    )
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color.White.copy(alpha = if (isPillFocused) 0.15f else 0.08f))
                    .border(
                        width = if (isPillFocused) 1.5.dp else HairlineWidth,
                        color = when {
                            isPillFocused -> Color.White
                            errorMessage != null -> Color.White.copy(alpha = 0.55f)
                            else -> Color.White.copy(alpha = 0.22f)
                        },
                        shape = RoundedCornerShape(14.dp)
                    )
                    .padding(horizontal = 16.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                Text(
                    text = if (name.isEmpty()) "Enter playlist name" else name,
                    style = TextStyle(
                        fontFamily = AppFontFamily,
                        fontWeight = if (name.isNotEmpty()) FontWeight.Medium else FontWeight.Normal,
                        fontSize = 16.sp,
                        color = if (name.isEmpty()) Color.White.copy(alpha = 0.56f) else Color.White
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        } else {
            var isNameFieldFocused by remember { mutableStateOf(false) }
            var editBackArmed by remember { mutableStateOf(false) }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .offset { IntOffset(shakeOffset.value.roundToInt(), 0) }
                    .height(48.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color.White.copy(alpha = if (isTv && isNameFieldFocused) 0.11f else 0.07f))
                    .border(
                        width = if (isTv && isNameFieldFocused) 1.4.dp else HairlineWidth,
                        color = when {
                            isTv && isNameFieldFocused -> Color.White
                            errorMessage != null -> Color.White.copy(alpha = 0.50f)
                            else -> Color.White.copy(alpha = 0.20f)
                        },
                        shape = RoundedCornerShape(14.dp)
                    )
                    .padding(horizontal = 16.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                if (name.isEmpty()) {
                    Text(
                        text = "Playlist name",
                        style = TextStyle(
                            fontFamily = AppFontFamily,
                            fontWeight = FontWeight.Normal,
                            fontSize = if (isTv) 16.sp else 15.sp,
                            color = Color.White.copy(alpha = 0.48f)
                        )
                    )
                }

                BasicTextField(
                    value = name,
                    onValueChange = {
                        if (it.length <= 40) {
                            name = it
                            errorMessage = null
                        }
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(
                        onDone = {
                            if (isTv) exitTvEditMode(moveToConfirm = true)
                        }
                    ),
                    textStyle = TextStyle(
                        fontFamily = AppFontFamily,
                        fontWeight = FontWeight.Normal,
                        fontSize = if (isTv) 16.sp else 15.sp,
                        color = Color.White
                    ),
                    cursorBrush = SolidColor(Color.White),
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(textInputRequester)
                        .onFocusChanged { isNameFieldFocused = it.isFocused }
                        .onPreviewKeyEvent { event ->
                            if (!isTv) return@onPreviewKeyEvent false
                            when (event.key) {
                                Key.Back, Key.Escape -> when (event.type) {
                                    KeyEventType.KeyDown -> {
                                        if (event.nativeKeyEvent.repeatCount == 0) {
                                            editBackArmed = true
                                        }
                                        true
                                    }
                                    KeyEventType.KeyUp -> {
                                        val wasArmed = editBackArmed
                                        editBackArmed = false
                                        if (wasArmed && !event.nativeKeyEvent.isCanceled) {
                                            exitTvEditMode(moveToConfirm = false)
                                        }
                                        true
                                    }
                                    else -> false
                                }
                                Key.Enter, Key.NumPadEnter -> {
                                    if (event.type == KeyEventType.KeyDown && event.nativeKeyEvent.repeatCount == 0) {
                                        exitTvEditMode(moveToConfirm = true)
                                        true
                                    } else {
                                        event.type == KeyEventType.KeyUp
                                    }
                                }
                                else -> false
                            }
                        }
                )
            }
        }

        // Live counter shown near limit (length >= 30) or inline validation error
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 6.dp, start = 4.dp, end = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            if (errorMessage != null) {
                Text(
                    text = errorMessage!!,
                    style = TextStyle(
                        fontFamily = AppFontFamily,
                        fontSize = if (isTv) 16.sp else 12.sp,
                        color = Color.White.copy(alpha = 0.82f)
                    )
                )
            } else {
                Spacer(modifier = Modifier.width(1.dp))
            }

            if (name.length >= 30) {
                Text(
                    text = "${name.length}/40",
                    style = TextStyle(
                        fontFamily = AppFontFamily,
                        fontSize = if (isTv) 14.sp else 11.sp,
                        fontFeatureSettings = "tnum",
                        color = Color.White.copy(alpha = 0.68f)
                    )
                )
            }
        }

        Spacer(modifier = Modifier.height(18.dp))

        val isButtonActive = trimmed.isNotEmpty() && !isDuplicate
        val onSubmitClick = {
            if (trimmed.isEmpty()) {
                errorMessage = "Enter a name"
                triggerShake()
            } else if (isDuplicate) {
                errorMessage = "You already have a playlist with that name"
                triggerShake()
            } else {
                onConfirm(trimmed)
            }
        }
        if (isTv) {
            TvModalButtonRow(
                confirmText = "Create and add",
                onConfirm = onSubmitClick,
                dismissText = "Cancel",
                onDismiss = {
                    isEditingName = false
                    onEditingStateChange(false)
                    keyboardController?.hide()
                    onBack()
                },
                confirmEnabled = isButtonActive,
                cancelFocusRequester = cancelButtonRequester,
                confirmFocusRequester = confirmButtonRequester,
                upFocusTarget = if (!isEditingName) namePillRequester else textInputRequester
            )
        } else {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(if (isButtonActive) Color.White else Color.White.copy(alpha = 0.30f))
                    .clickable(
                        role = Role.Button,
                        onClick = onSubmitClick
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Create and add",
                    style = TextStyle(
                        fontFamily = AppFontFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 16.sp,
                        color = if (isButtonActive) Color(0xFF0B0B0F) else Color.White.copy(alpha = 0.76f)
                    )
                )
            }
        }
    }
}

/**
 * Standard Action Row inside sheets:
 * - >=48dp touch target
 * - 36x36 glass icon tile
 * - Title >=16sp
 * - Selection indicator or chevron
 */
@Composable
private fun SheetActionRow(
    icon: ImageVector,
    title: String,
    hint: String?,
    isSelected: Boolean = false,
    showRadio: Boolean = false,
    trailingIcon: ImageVector? = null,
    isTv: Boolean = false,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val reduceMotion = LocalReduceMotion.current
    var isFocused by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (!isTv && isPressed && !reduceMotion) 0.98f else 1f,
        animationSpec = if (reduceMotion) snap() else EuthopiarMotionTokens.SpringFocus,
        label = "rowScale"
    )
    val rowShape = RoundedCornerShape(14.dp)
    val tvGlassColors = if (isTv) {
        rememberTvGlassFocusColors(
            isFocused = isFocused,
            isSelected = isSelected,
            unfocusedContainer = Color.White.copy(alpha = 0.06f),
            selectedContainer = Color.White.copy(alpha = 0.14f),
            focusedContainer = Color.White,
            focusedContentColor = Color(0xFF0B0B0F),
            unfocusedContentColor = Color.White,
            unselectedContentColor = Color.White,
            unfocusedBorderAlpha = 0.15f,
            selectedBorderAlpha = 0.28f,
            reduceMotion = reduceMotion
        )
    } else null
    val tvHighlighted = isTv && isFocused
    val titleColor = if (isTv && tvGlassColors != null) tvGlassColors.contentColor else Color.White
    val hintColor = if (tvHighlighted) Color(0xFF0B0B0F).copy(alpha = 0.72f) else Color.White.copy(alpha = 0.64f)

    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = if (isTv) 58.dp else 52.dp)
            .zIndex(if (tvHighlighted) 2f else 0f)
            .graphicsLayer {
                if (!isTv) {
                    scaleX = scale
                    scaleY = scale
                }
            }
            .then(
                if (isTv && tvGlassColors != null) {
                    Modifier
                        .tvClickable(
                            shape = rowShape,
                            role = if (showRadio) Role.RadioButton else Role.Button,
                            focusedScale = EuthopiarMotionTokens.ControlFocusScale,
                            pressScale = EuthopiarMotionTokens.KeyPressRecoilScale,
                            focusedBorderWidth = 0.dp,
                            focusedElevation = 6.dp,
                            onFocusChange = { isFocused = it },
                            onClickLabel = title,
                            onClick = onClick
                        )
                        .clip(rowShape)
                        .background(tvGlassColors.containerColor)
                        .border(HairlineWidth, tvGlassColors.borderColor, rowShape)
                        .padding(horizontal = 14.dp, vertical = 10.dp)
                } else {
                    Modifier
                        .clickable(
                            interactionSource = interactionSource,
                            indication = null,
                            role = if (showRadio) Role.RadioButton else Role.Button,
                            onClick = onClick
                        )
                        .padding(vertical = 10.dp)
                }
            ),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(if (isTv) 40.dp else 36.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(if (tvHighlighted) Color(0xFF0B0B0F).copy(alpha = 0.10f) else Color.White.copy(alpha = 0.07f))
                .border(HairlineWidth, if (tvHighlighted) Color(0xFF0B0B0F).copy(alpha = 0.18f) else Color.White.copy(alpha = 0.16f), RoundedCornerShape(12.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (tvHighlighted) Color(0xFF0B0B0F) else Color.White.copy(alpha = 0.85f),
                modifier = Modifier.size(if (isTv) 20.dp else 18.dp)
            )
        }

        Spacer(modifier = Modifier.width(14.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = TextStyle(
                    fontFamily = AppFontFamily,
                    fontWeight = if (tvHighlighted) FontWeight.SemiBold else FontWeight.Normal,
                    fontSize = if (isTv) 17.sp else 16.sp,
                    color = titleColor
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            if (!hint.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = hint,
                    style = TextStyle(
                        fontFamily = AppFontFamily,
                        fontWeight = FontWeight.Normal,
                        fontSize = if (isTv) 16.sp else 12.sp,
                        color = hintColor
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        if (showRadio) {
            Spacer(modifier = Modifier.width(12.dp))
            RoundSelectionIndicator(isSelected = isSelected, invertedColors = tvHighlighted)
        } else if (trailingIcon != null) {
            Spacer(modifier = Modifier.width(12.dp))
            Icon(
                imageVector = trailingIcon,
                contentDescription = null,
                tint = if (tvHighlighted) Color(0xFF0B0B0F).copy(alpha = 0.72f) else Color.White.copy(alpha = 0.45f),
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

/**
 * Playlist row with thumbnail or icon tile and round selection indicator.
 */
@Composable
private fun SheetPlaylistRow(
    playlist: Playlist,
    posterUrl: String?,
    isSelected: Boolean,
    isTv: Boolean = false,
    onClick: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val reduceMotion = LocalReduceMotion.current
    var isFocused by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (!isTv && isPressed && !reduceMotion) 0.98f else 1f,
        animationSpec = if (reduceMotion) snap() else EuthopiarMotionTokens.SpringFocus,
        label = "plRowScale"
    )
    val rowShape = RoundedCornerShape(14.dp)
    val tvGlassColors = if (isTv) {
        rememberTvGlassFocusColors(
            isFocused = isFocused,
            isSelected = isSelected,
            unfocusedContainer = Color.White.copy(alpha = 0.06f),
            selectedContainer = Color.White.copy(alpha = 0.14f),
            focusedContainer = Color.White,
            focusedContentColor = Color(0xFF0B0B0F),
            unfocusedContentColor = Color.White,
            unselectedContentColor = Color.White,
            unfocusedBorderAlpha = 0.15f,
            selectedBorderAlpha = 0.28f,
            reduceMotion = reduceMotion
        )
    } else null
    val tvHighlighted = isTv && isFocused
    val titleColor = if (isTv && tvGlassColors != null) tvGlassColors.contentColor else Color.White
    val subColor = if (tvHighlighted) Color(0xFF0B0B0F).copy(alpha = 0.72f) else Color.White.copy(alpha = 0.64f)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = if (isTv) 58.dp else 52.dp)
            .zIndex(if (tvHighlighted) 2f else 0f)
            .graphicsLayer {
                if (!isTv) {
                    scaleX = scale
                    scaleY = scale
                }
            }
            .then(
                if (isTv && tvGlassColors != null) {
                    Modifier
                        .tvClickable(
                            shape = rowShape,
                            role = Role.Checkbox,
                            focusedScale = EuthopiarMotionTokens.ControlFocusScale,
                            pressScale = EuthopiarMotionTokens.KeyPressRecoilScale,
                            focusedBorderWidth = 0.dp,
                            focusedElevation = 6.dp,
                            onFocusChange = { isFocused = it },
                            onClickLabel = playlist.title,
                            onClick = onClick
                        )
                        .clip(rowShape)
                        .background(tvGlassColors.containerColor)
                        .border(HairlineWidth, tvGlassColors.borderColor, rowShape)
                        .padding(horizontal = 14.dp, vertical = 10.dp)
                } else {
                    Modifier
                        .clickable(
                            interactionSource = interactionSource,
                            indication = null,
                            role = Role.Checkbox,
                            onClick = onClick
                        )
                        .padding(vertical = 10.dp)
                }
            ),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(if (isTv) 40.dp else 36.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(if (tvHighlighted) Color(0xFF0B0B0F).copy(alpha = 0.10f) else Color.White.copy(alpha = 0.07f))
                .border(HairlineWidth, if (tvHighlighted) Color(0xFF0B0B0F).copy(alpha = 0.18f) else Color.White.copy(alpha = 0.16f), RoundedCornerShape(10.dp)),
            contentAlignment = Alignment.Center
        ) {
            if (!posterUrl.isNullOrBlank()) {
                AsyncImage(
                    model = posterUrl,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Icon(
                    imageVector = LucideIcons.Movie,
                    contentDescription = null,
                    tint = if (tvHighlighted) Color(0xFF0B0B0F) else Color.White.copy(alpha = 0.70f),
                    modifier = Modifier.size(18.dp)
                )
            }
        }

        Spacer(modifier = Modifier.width(14.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = sanitizeTitle(playlist.title),
                style = TextStyle(
                    fontFamily = AppFontFamily,
                    fontWeight = if (tvHighlighted) FontWeight.SemiBold else FontWeight.Normal,
                    fontSize = if (isTv) 17.sp else 16.sp,
                    color = titleColor
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(modifier = Modifier.height(2.dp))

            Text(
                text = "${playlist.items.size} titles",
                style = TextStyle(
                    fontFamily = AppFontFamily,
                    fontWeight = FontWeight.Normal,
                    fontSize = if (isTv) 16.sp else 12.sp,
                    fontFeatureSettings = "tnum",
                    color = subColor
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Spacer(modifier = Modifier.width(12.dp))

        RoundSelectionIndicator(isSelected = isSelected, invertedColors = tvHighlighted)
    }
}

/**
 * 22px round selection indicator:
 * - Unselected: hollow circle with 30% white outline
 * - Selected: solid white (92%) circle with dark check mark
 */
@Composable
fun RoundSelectionIndicator(
    isSelected: Boolean,
    modifier: Modifier = Modifier,
    invertedColors: Boolean = false
) {
    val reduceMotion = LocalReduceMotion.current
    val checkScale by animateFloatAsState(
        targetValue = if (isSelected) 1f else 0.92f,
        animationSpec = if (reduceMotion) snap() else EuthopiarMotionTokens.SpringFocus,
        label = "checkScale"
    )

    val selectedBg = if (invertedColors) Color(0xFF0B0B0F) else Color.White.copy(alpha = 0.92f)
    val selectedIconTint = if (invertedColors) Color.White else Color(0xFF0B0B0F)
    val unselectedBorder = if (invertedColors) Color(0xFF0B0B0F).copy(alpha = 0.40f) else Color.White.copy(alpha = 0.30f)

    Box(
        modifier = modifier
            .size(22.dp)
            .clip(CircleShape)
            .then(
                if (isSelected) {
                    Modifier.background(selectedBg)
                } else {
                    Modifier
                        .background(Color.Transparent)
                        .border(1.dp, unselectedBorder, CircleShape)
                }
            ),
        contentAlignment = Alignment.Center
    ) {
        if (isSelected) {
            Icon(
                imageVector = LucideIcons.Check,
                contentDescription = "Selected",
                tint = selectedIconTint,
                modifier = Modifier
                    .size(14.dp)
                    .graphicsLayer {
                        scaleX = checkScale
                        scaleY = checkScale
                    }
            )
        }
    }
}
