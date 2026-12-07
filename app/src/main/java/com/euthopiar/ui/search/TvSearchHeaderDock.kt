package com.euthopiar.ui.search

import android.app.Activity
import android.content.Intent
import android.graphics.Bitmap
import android.os.Build
import android.speech.RecognizerIntent
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.gestures.BringIntoViewSpec
import androidx.compose.foundation.gestures.LocalBringIntoViewSpec
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.focusRestorer
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInParent
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.bitmapConfig
import coil3.request.transformations
import coil3.size.Precision
import com.euthopiar.R
import com.euthopiar.core.model.MediaItem
import com.euthopiar.core.model.MediaType
import com.euthopiar.data.preferences.PreferencesRepository
import com.euthopiar.data.repository.LibraryRepository
import com.euthopiar.tv.companion.PortalSection
import com.euthopiar.tv.companion.TvCompanionQrDialog
import com.euthopiar.ui.components.CardDimensions
import com.euthopiar.ui.components.LocalCardScaleMode
import com.euthopiar.ui.components.LocalSnackbarController
import com.euthopiar.ui.components.LocalTvContentFocusMemory
import com.euthopiar.ui.components.LocalTvContentFocusRoute
import com.euthopiar.ui.components.LocalTvFocusRowScope
import com.euthopiar.ui.components.OfflineBanner
import com.euthopiar.ui.components.SectionHeader
import com.euthopiar.ui.components.TopTenRow
import com.euthopiar.ui.components.TvCardTopFlushNotchBadge
import com.euthopiar.ui.components.TvFocusRowScope
import com.euthopiar.ui.components.TvHeroGlassPillButton
import com.euthopiar.ui.components.TvHorizontalMediaCard
import com.euthopiar.ui.components.TvModalGlassContainer
import com.euthopiar.ui.components.TvModalPillButton
import com.euthopiar.ui.components.buildBottomRoundedNotchPath
import com.euthopiar.ui.components.deriveDefaultNotchTag
import com.euthopiar.ui.components.drawHorizontalCategoryLens
import com.euthopiar.ui.components.formatImdbScoreValue
import com.euthopiar.ui.components.rememberHeroFrostedGlassModifier
import com.euthopiar.ui.components.rememberPosterTint
import com.euthopiar.ui.components.rememberTvCardMediaEnrichment
import com.euthopiar.ui.components.rememberTvGlassFocusColors
import com.euthopiar.ui.components.rememberTvHorizontalBringIntoViewSpec
import com.euthopiar.ui.components.tvCategoryDockGlassSurface
import com.euthopiar.ui.components.tvClickable
import com.euthopiar.ui.components.tvHorizontalLeftFeatherFade
import com.euthopiar.ui.icons.LucideIcons
import com.euthopiar.ui.library.components.AddToPlaylistSheet
import com.euthopiar.ui.library.sanitizeTitle
import com.euthopiar.ui.longpress.SheetActions
import com.euthopiar.ui.longpress.TvMediaQuickActionsDialog
import com.euthopiar.ui.longpress.UserReaction
import com.euthopiar.ui.longpress.toSheetItem
import com.euthopiar.ui.navigation.LocalTvRailFocusRequester
import com.euthopiar.ui.navigation.LocalTvRailFocused
import com.euthopiar.ui.navigation.NavTab
import com.euthopiar.ui.theme.AppTypography
import com.euthopiar.ui.theme.Dimens
import com.euthopiar.ui.theme.EuthopiarGlassTokens
import com.euthopiar.ui.theme.EuthopiarMotionTokens
import com.euthopiar.ui.theme.HairlineWidth
import com.euthopiar.ui.theme.LocalAmoledMode
import com.euthopiar.ui.theme.LocalHeroMoodState
import com.euthopiar.ui.theme.LocalLowEndDevice
import com.euthopiar.ui.theme.LocalReduceMotion
import com.euthopiar.ui.theme.ShapeFull
import com.euthopiar.ui.theme.SkeletonBase
import com.euthopiar.ui.theme.TextPrimary
import com.euthopiar.ui.theme.TextSecondary
import com.euthopiar.ui.theme.euthopiarAmbientTvCanvas
import com.euthopiar.ui.theme.heroMoodGlassSurface
import com.euthopiar.ui.theme.rememberHeroMoodGlassColorState
import com.euthopiar.ui.theme.rememberWindowDimensions
import com.euthopiar.ui.util.TrimTransparentTransformation
import com.euthopiar.ui.util.UserError
import com.euthopiar.ui.util.getHint
import com.euthopiar.ui.util.getTitle
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@OptIn(ExperimentalComposeUiApi::class)
@Composable
internal fun TvSearchTopNotchDock(
    query: String,
    isResultsActive: Boolean,
    textFieldValue: TextFieldValue,
    isEditingQuery: Boolean,
    isSearchFocused: Boolean,
    isRefining: Boolean,
    activeConfigCount: Int,
    moodColor: Color,
    isAmoled: Boolean,
    hazeState: HazeState?,
    reduceMotion: Boolean,
    searchBarFocusRequester: FocusRequester,
    imeFocusRequester: FocusRequester,
    clearButtonFocusRequester: FocusRequester,
    voiceFocusRequester: FocusRequester,
    phoneQrButtonFocusRequester: FocusRequester,
    filtersButtonFocusRequester: FocusRequester,
    downFocusRequester: FocusRequester,
    railFocusRequester: FocusRequester?,
    onSearchFocusChange: (Boolean) -> Unit,
    onActivateEdit: () -> Unit,
    onExitEdit: () -> Unit,
    onTextChange: (TextFieldValue) -> Unit,
    onSubmit: (String) -> Unit,
    onClearClick: () -> Unit,
    onVoiceClick: () -> Unit,
    onPhoneQrClick: () -> Unit,
    onFiltersClick: () -> Unit,
    onRecordFocusedKey: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    if (com.euthopiar.ui.navigation.NavChrome.desktopChrome) {
        val showNotchClear = query.isNotEmpty() || isResultsActive
        val controlShape = com.euthopiar.ui.theme.LauncherStyle.ControlShape
        val inputInteraction = remember { MutableInteractionSource() }
        val inputHovered by inputInteraction.collectIsHoveredAsState()
        val inputActive = isSearchFocused || isEditingQuery || inputHovered
        val filterInteraction = remember { MutableInteractionSource() }
        val filterHovered by filterInteraction.collectIsHoveredAsState()
        var isFilterFocused by remember { mutableStateOf(false) }
        val filterActive = filterHovered || isFilterFocused

        Row(
            modifier = modifier
                .padding(top = 20.dp)
                .focusGroup()
                .testTag("tv_search_top_notch"),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier
                    .width(440.dp)
                    .height(42.dp)
                    .clip(controlShape)
                    .background(com.euthopiar.ui.theme.LauncherStyle.SurfaceBackground, controlShape)
                    .border(
                        1.dp,
                        if (inputActive) com.euthopiar.ui.theme.LauncherStyle.BorderActive
                        else com.euthopiar.ui.theme.LauncherStyle.BorderSubtle,
                        controlShape
                    )
                    .hoverable(inputInteraction)
                    .padding(horizontal = 14.dp)
                    .testTag("tv_search_input_pill"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = LucideIcons.Search,
                    contentDescription = null,
                    tint = if (inputActive) Color.White else com.euthopiar.ui.theme.LauncherStyle.TextMuted,
                    modifier = Modifier.size(16.dp)
                )
                Box(
                    modifier = Modifier.weight(1f),
                    contentAlignment = Alignment.CenterStart
                ) {
                    if (textFieldValue.text.isEmpty()) {
                        Text(
                            text = "Search movies, series, anime…",
                            style = AppTypography.bodyMedium.copy(
                                fontSize = 14.sp,
                                color = com.euthopiar.ui.theme.LauncherStyle.LabelGrey,
                                platformStyle = PlatformTextStyle(includeFontPadding = false)
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    BasicTextField(
                        value = textFieldValue,
                        onValueChange = { next ->
                            if (!isEditingQuery) onActivateEdit()
                            onTextChange(next)
                        },
                        singleLine = true,
                        textStyle = AppTypography.bodyMedium.copy(
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium,
                            color = Color.White,
                            platformStyle = PlatformTextStyle(includeFontPadding = false)
                        ),
                        cursorBrush = SolidColor(Color.White),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(
                            onSearch = { onSubmit(textFieldValue.text) },
                            onDone = { onSubmit(textFieldValue.text) }
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .focusRequester(searchBarFocusRequester)
                            .focusRequester(imeFocusRequester)
                            .focusProperties {
                                if (railFocusRequester != null) left = railFocusRequester
                                right = if (showNotchClear) clearButtonFocusRequester else filtersButtonFocusRequester
                                up = FocusRequester.Cancel
                                down = downFocusRequester
                            }
                            .onFocusChanged { state ->
                                onSearchFocusChange(state.isFocused)
                            }
                            .onPreviewKeyEvent { event ->
                                if (event.type == KeyEventType.KeyDown) {
                                    when (event.key) {
                                        Key.Enter, Key.NumPadEnter -> {
                                            onSubmit(textFieldValue.text)
                                            true
                                        }
                                        Key.Escape -> {
                                            onExitEdit()
                                            true
                                        }
                                        Key.DirectionDown -> {
                                            runCatching { downFocusRequester.requestFocus() }
                                            true
                                        }
                                        else -> false
                                    }
                                } else {
                                    false
                                }
                            }
                    )
                }
                if (isRefining) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(14.dp),
                        strokeWidth = 1.6.dp,
                        color = Color.White.copy(alpha = 0.8f)
                    )
                }
                if (showNotchClear) {
                    val clearInteraction = remember { MutableInteractionSource() }
                    val clearHovered by clearInteraction.collectIsHoveredAsState()
                    Box(
                        modifier = Modifier
                            .size(26.dp)
                            .clip(com.euthopiar.ui.theme.LauncherStyle.InnerShape)
                            .background(if (clearHovered) Color.White.copy(alpha = 0.12f) else Color.Transparent)
                            .hoverable(clearInteraction)
                            .focusRequester(clearButtonFocusRequester)
                            .tvClickable(
                                shape = com.euthopiar.ui.theme.LauncherStyle.InnerShape,
                                focusedScale = 1f,
                                pressScale = 0.96f,
                                focusedBorderWidth = 0.dp,
                                focusedElevation = 0.dp,
                                focusKey = "search:bar:notch_clear",
                                focusFallbackKey = "search:bar",
                                onFocusChange = { if (it) onRecordFocusedKey("search:bar:notch_clear") },
                                onClickLabel = "Clear search",
                                onClick = onClearClick
                            )
                            .testTag("tv_search_notch_clear_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = LucideIcons.Close,
                            contentDescription = "Clear search",
                            tint = if (clearHovered) Color.White else com.euthopiar.ui.theme.LauncherStyle.TextMuted,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }
            }

            Row(
                modifier = Modifier
                    .height(42.dp)
                    .clip(controlShape)
                    .background(
                        when {
                            filterActive -> com.euthopiar.ui.theme.LauncherStyle.SurfaceHover
                            activeConfigCount > 0 -> com.euthopiar.ui.theme.LauncherStyle.SurfaceElevated
                            else -> com.euthopiar.ui.theme.LauncherStyle.SurfaceBackground
                        },
                        controlShape
                    )
                    .border(
                        1.dp,
                        if (filterActive || activeConfigCount > 0) com.euthopiar.ui.theme.LauncherStyle.BorderActive
                        else com.euthopiar.ui.theme.LauncherStyle.BorderSubtle,
                        controlShape
                    )
                    .hoverable(filterInteraction)
                    .focusRequester(filtersButtonFocusRequester)
                    .focusProperties {
                        left = if (showNotchClear) clearButtonFocusRequester else searchBarFocusRequester
                        right = FocusRequester.Cancel
                        up = FocusRequester.Cancel
                        down = downFocusRequester
                    }
                    .tvClickable(
                        shape = controlShape,
                        focusedScale = 1f,
                        pressScale = 0.985f,
                        focusedBorderWidth = 0.dp,
                        focusedElevation = 0.dp,
                        focusKey = "search:bar:filters",
                        focusFallbackKey = "search:bar",
                        onFocusChange = { focused ->
                            isFilterFocused = focused
                            if (focused) onRecordFocusedKey("search:bar:filters")
                        },
                        onClickLabel = if (activeConfigCount > 0) "Filters and sort, $activeConfigCount active" else "Filters and sort",
                        onClick = onFiltersClick
                    )
                    .padding(horizontal = 14.dp)
                    .testTag("tv_search_filters_button"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                Icon(
                    imageVector = LucideIcons.Tune,
                    contentDescription = "Filters and sort",
                    tint = if (filterActive || activeConfigCount > 0) Color.White else Color.White.copy(alpha = 0.78f),
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = "Filters",
                    style = AppTypography.labelLarge.copy(
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        color = if (filterActive || activeConfigCount > 0) Color.White else Color.White.copy(alpha = 0.78f),
                        platformStyle = PlatformTextStyle(includeFontPadding = false)
                    ),
                    maxLines = 1,
                    softWrap = false
                )
                if (activeConfigCount > 0) {
                    Box(
                        modifier = Modifier
                            .size(19.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(Color.White),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = activeConfigCount.toString(),
                            style = AppTypography.badge.copy(
                                fontSize = 11.sp,
                                color = com.euthopiar.ui.theme.LauncherStyle.PrimaryInk,
                                platformStyle = PlatformTextStyle(includeFontPadding = false)
                            ),
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }
        }
        return
    }

    val notchBottomRadius = 24.dp
    val segmentBottomRadius = 18.dp
    val dockShape = remember {
        RoundedCornerShape(
            topStart = 0.dp,
            topEnd = 0.dp,
            bottomStart = notchBottomRadius,
            bottomEnd = notchBottomRadius
        )
    }
    val segmentShape = remember {
        RoundedCornerShape(
            topStart = 0.dp,
            topEnd = 0.dp,
            bottomStart = segmentBottomRadius,
            bottomEnd = segmentBottomRadius
        )
    }
    val showNotchClear = query.isNotEmpty() || isResultsActive

    Box(
        modifier = modifier
            .height(46.dp)
            .wrapContentWidth()
            .testTag("tv_search_top_notch"),
        contentAlignment = Alignment.CenterStart
    ) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .tvCategoryDockGlassSurface(
                    shape = dockShape,
                    hazeState = hazeState,
                    isAmoled = isAmoled,
                    isTopNotch = true,
                    notchBottomCornerRadius = notchBottomRadius,
                    moodColor = moodColor
                )
        )

        Row(
            modifier = Modifier
                .fillMaxHeight()
                .padding(start = 6.dp, end = 6.dp, top = 0.dp, bottom = 6.dp)
                .focusGroup(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // 1. Primary Search Input Area
            TvSearchNotchInputSegment(
                query = query,
                textFieldValue = textFieldValue,
                isEditingQuery = isEditingQuery,
                isFocused = isSearchFocused,
                isRefining = isRefining,
                segmentShape = segmentShape,
                notchBottomRadius = segmentBottomRadius,
                reduceMotion = reduceMotion,
                capsuleFocusRequester = searchBarFocusRequester,
                imeFocusRequester = imeFocusRequester,
                leftFocusRequester = railFocusRequester,
                rightFocusRequester = if (showNotchClear) clearButtonFocusRequester else voiceFocusRequester,
                downFocusRequester = downFocusRequester,
                onFocusChange = onSearchFocusChange,
                onActivateEdit = onActivateEdit,
                onExitEdit = onExitEdit,
                onTextChange = onTextChange,
                onSubmit = onSubmit,
                modifier = Modifier
                    .width(252.dp)
                    .fillMaxHeight()
            )

            if (showNotchClear) {
                TvSearchNotchActionSegment(
                    shape = segmentShape,
                    notchBottomRadius = segmentBottomRadius,
                    reduceMotion = reduceMotion,
                    focusRequester = clearButtonFocusRequester,
                    leftFocusRequester = searchBarFocusRequester,
                    rightFocusRequester = voiceFocusRequester,
                    downFocusRequester = downFocusRequester,
                    focusKey = "search:bar:notch_clear",
                    onClickLabel = "Clear search",
                    onFocusChange = { focused ->
                        if (focused) onRecordFocusedKey("search:bar:notch_clear")
                    },
                    onClick = onClearClick,
                    modifier = Modifier
                        .width(38.dp)
                        .fillMaxHeight()
                        .testTag("tv_search_notch_clear_button")
                ) { contentTint, _ ->
                    Icon(
                        imageVector = LucideIcons.Close,
                        contentDescription = "Clear search",
                        tint = contentTint,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            Box(
                modifier = Modifier
                    .width(HairlineWidth)
                    .height(14.dp)
                    .background(Color.White.copy(alpha = 0.16f))
            )

            // 2. Compact Voice Search Action
            TvSearchNotchActionSegment(
                shape = segmentShape,
                notchBottomRadius = segmentBottomRadius,
                reduceMotion = reduceMotion,
                focusRequester = voiceFocusRequester,
                leftFocusRequester = if (showNotchClear) clearButtonFocusRequester else searchBarFocusRequester,
                rightFocusRequester = phoneQrButtonFocusRequester,
                downFocusRequester = downFocusRequester,
                focusKey = "search:bar:voice",
                onClickLabel = "Voice search",
                onFocusChange = { focused ->
                    if (focused) onRecordFocusedKey("search:bar:voice")
                },
                onClick = onVoiceClick,
                modifier = Modifier
                    .width(38.dp)
                    .fillMaxHeight()
                    .testTag("tv_search_voice_button")
            ) { contentTint, _ ->
                Icon(
                    imageVector = Icons.Outlined.Mic,
                    contentDescription = "Voice search",
                    tint = contentTint,
                    modifier = Modifier.size(16.dp)
                )
            }

            // 3. Compact Phone Keyboard QR Action
            TvSearchNotchActionSegment(
                shape = segmentShape,
                notchBottomRadius = segmentBottomRadius,
                reduceMotion = reduceMotion,
                focusRequester = phoneQrButtonFocusRequester,
                leftFocusRequester = voiceFocusRequester,
                rightFocusRequester = filtersButtonFocusRequester,
                downFocusRequester = downFocusRequester,
                focusKey = "search:bar:phone_qr",
                onClickLabel = "Type search from phone via QR",
                onFocusChange = { focused ->
                    if (focused) onRecordFocusedKey("search:bar:phone_qr")
                },
                onClick = onPhoneQrClick,
                modifier = Modifier
                    .width(38.dp)
                    .fillMaxHeight()
                    .testTag("tv_search_phone_qr_button")
            ) { contentTint, _ ->
                Icon(
                    imageVector = LucideIcons.QrCode,
                    contentDescription = "Type search from phone",
                    tint = contentTint,
                    modifier = Modifier.size(16.dp)
                )
            }

            // 4. Compact Filters Action
            TvSearchNotchActionSegment(
                shape = segmentShape,
                notchBottomRadius = segmentBottomRadius,
                reduceMotion = reduceMotion,
                focusRequester = filtersButtonFocusRequester,
                leftFocusRequester = phoneQrButtonFocusRequester,
                rightFocusRequester = FocusRequester.Cancel,
                downFocusRequester = downFocusRequester,
                isActive = activeConfigCount > 0,
                focusKey = "search:bar:filters",
                onClickLabel = if (activeConfigCount > 0) {
                    "Filters and sort, $activeConfigCount active"
                } else {
                    "Filters and sort"
                },
                onFocusChange = { focused ->
                    if (focused) onRecordFocusedKey("search:bar:filters")
                },
                onClick = onFiltersClick,
                modifier = Modifier
                    .then(if (activeConfigCount > 0) Modifier.wrapContentWidth() else Modifier.width(38.dp))
                    .fillMaxHeight()
                    .testTag("tv_search_filters_button")
            ) { contentTint, isFocused ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    modifier = if (activeConfigCount > 0) {
                        Modifier.padding(horizontal = 10.dp)
                    } else {
                        Modifier
                    }
                ) {
                    Icon(
                        imageVector = LucideIcons.Tune,
                        contentDescription = "Filters and sort",
                        tint = contentTint,
                        modifier = Modifier.size(16.dp)
                    )
                    if (activeConfigCount > 0) {
                        Box(
                            modifier = Modifier
                                .size(20.dp)
                                .clip(CircleShape)
                                .background(if (isFocused) EuthopiarGlassTokens.TextDark else Color.White),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = activeConfigCount.toString(),
                                style = AppTypography.badge.copy(
                                    color = if (isFocused) Color.White else EuthopiarGlassTokens.TextDark,
                                    platformStyle = PlatformTextStyle(includeFontPadding = false)
                                ),
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
internal fun TvSearchNotchInputSegment(
    query: String,
    textFieldValue: TextFieldValue,
    isEditingQuery: Boolean,
    isFocused: Boolean,
    isRefining: Boolean,
    segmentShape: RoundedCornerShape,
    notchBottomRadius: Dp,
    reduceMotion: Boolean,
    capsuleFocusRequester: FocusRequester,
    imeFocusRequester: FocusRequester,
    leftFocusRequester: FocusRequester?,
    rightFocusRequester: FocusRequester,
    downFocusRequester: FocusRequester,
    onFocusChange: (Boolean) -> Unit,
    onActivateEdit: () -> Unit,
    onExitEdit: () -> Unit,
    onTextChange: (TextFieldValue) -> Unit,
    onSubmit: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val activeState = isFocused || isEditingQuery
    val glassFillAlpha by animateFloatAsState(
        targetValue = when {
            isFocused && !isEditingQuery -> 0.16f
            isEditingQuery -> 0.12f
            else -> 0f
        },
        animationSpec = if (reduceMotion) snap() else tween(130),
        label = "tvSearchNotchInputGlassFill"
    )
    val rimAlpha by animateFloatAsState(
        targetValue = when {
            isFocused && !isEditingQuery -> 0.62f
            isEditingQuery -> 0.46f
            else -> 0f
        },
        animationSpec = if (reduceMotion) snap() else tween(130),
        label = "tvSearchNotchInputRim"
    )
    val iconTint by animateColorAsState(
        targetValue = when {
            activeState -> Color.White
            query.isNotBlank() -> Color.White.copy(alpha = 0.88f)
            else -> Color.White.copy(alpha = 0.72f)
        },
        animationSpec = if (reduceMotion) snap() else tween(120),
        label = "tvSearchNotchInputIconTint"
    )
    val textTint by animateColorAsState(
        targetValue = when {
            activeState -> Color.White
            query.isNotBlank() -> Color.White.copy(alpha = 0.92f)
            else -> Color.White.copy(alpha = 0.64f)
        },
        animationSpec = if (reduceMotion) snap() else tween(120),
        label = "tvSearchNotchInputTextTint"
    )

    var backEscapeArmed by remember { mutableStateOf(false) }
    var enterSubmitArmed by remember { mutableStateOf(false) }
    var downExitArmed by remember { mutableStateOf(false) }
    LaunchedEffect(isEditingQuery) {
        if (!isEditingQuery) {
            backEscapeArmed = false
            enterSubmitArmed = false
            downExitArmed = false
        }
    }

    Box(
        modifier = modifier
            .zIndex(if (activeState) 2f else 0f)
            .focusRequester(capsuleFocusRequester)
            .focusProperties {
                if (leftFocusRequester != null) left = leftFocusRequester
                right = rightFocusRequester
                up = FocusRequester.Cancel
                down = downFocusRequester
            }
            .tvClickable(
                shape = segmentShape,
                focusedScale = 1.0f,
                pressScale = 0.985f,
                focusedBorderWidth = 0.dp,
                focusedElevation = 0.dp,
                focusKey = TV_SEARCH_INPUT_KEY,
                focusFallbackKey = "search:bar",
                onFocusChange = onFocusChange,
                onClickLabel = if (isEditingQuery) "Editing search query" else "Edit search query",
                onClick = {
                    if (!isEditingQuery) {
                        onActivateEdit()
                    }
                }
            )
            .testTag("tv_search_input_pill"),
        contentAlignment = Alignment.CenterStart
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .drawBehind {
                    if (glassFillAlpha > 0.005f || rimAlpha > 0.005f) {
                        val bottomRadiusPx = notchBottomRadius.toPx()
                        if (glassFillAlpha > 0.005f) {
                            val fillPath = buildBottomRoundedNotchPath(
                                left = 0f,
                                top = 0f,
                                width = size.width,
                                height = size.height,
                                bottomCornerRadiusPx = bottomRadiusPx,
                                closedTop = true
                            )
                            drawPath(path = fillPath, color = Color.White.copy(alpha = glassFillAlpha))
                        }
                        if (rimAlpha > 0.005f) {
                            val edgePath = buildBottomRoundedNotchPath(
                                left = 0f,
                                top = 0f,
                                width = size.width,
                                height = size.height,
                                bottomCornerRadiusPx = bottomRadiusPx,
                                closedTop = false
                            )
                            drawPath(
                                path = edgePath,
                                color = Color.White.copy(alpha = rimAlpha),
                                style = androidx.compose.ui.graphics.drawscope.Stroke(
                                    width = if (isFocused && !isEditingQuery) 1.1.dp.toPx() else 0.9.dp.toPx()
                                )
                            )
                        }
                    }
                }
                .padding(start = 13.dp, end = 11.dp),
            contentAlignment = Alignment.CenterStart
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = LucideIcons.Search,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(16.dp)
                )

                Box(
                    modifier = Modifier.weight(1f),
                    contentAlignment = Alignment.CenterStart
                ) {
                    if (isEditingQuery) {
                        if (textFieldValue.text.isEmpty()) {
                            Text(
                                text = "Type a title…",
                                style = AppTypography.bodyMedium.copy(
                                    color = Color.White.copy(alpha = 0.52f),
                                    platformStyle = PlatformTextStyle(includeFontPadding = false)
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        BasicTextField(
                            value = textFieldValue,
                            onValueChange = onTextChange,
                            singleLine = true,
                            textStyle = AppTypography.bodyMedium.copy(
                                fontWeight = FontWeight.Medium,
                                color = Color.White
                            ),
                            cursorBrush = SolidColor(Color.White),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                            keyboardActions = KeyboardActions(
                                onSearch = { onSubmit(textFieldValue.text) }
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .focusRequester(imeFocusRequester)
                                .onPreviewKeyEvent { event ->
                                    when (event.key) {
                                        Key.Back, Key.Escape -> when (event.type) {
                                            KeyEventType.KeyDown -> {
                                                if (event.nativeKeyEvent.repeatCount == 0) {
                                                    backEscapeArmed = true
                                                }
                                                true
                                            }
                                            KeyEventType.KeyUp -> {
                                                val wasArmed = backEscapeArmed
                                                backEscapeArmed = false
                                                if (wasArmed && !event.nativeKeyEvent.isCanceled) {
                                                    onExitEdit()
                                                }
                                                true
                                            }
                                            else -> true
                                        }
                                        Key.DirectionDown -> when (event.type) {
                                            KeyEventType.KeyDown -> {
                                                if (event.nativeKeyEvent.repeatCount == 0) {
                                                    downExitArmed = true
                                                }
                                                true
                                            }
                                            KeyEventType.KeyUp -> {
                                                val wasArmed = downExitArmed
                                                downExitArmed = false
                                                if (wasArmed && !event.nativeKeyEvent.isCanceled) {
                                                    onExitEdit()
                                                }
                                                true
                                            }
                                            else -> true
                                        }
                                        Key.Enter, Key.NumPadEnter -> when (event.type) {
                                            KeyEventType.KeyDown -> {
                                                if (event.nativeKeyEvent.repeatCount == 0) {
                                                    enterSubmitArmed = true
                                                }
                                                true
                                            }
                                            KeyEventType.KeyUp -> {
                                                val wasArmed = enterSubmitArmed
                                                enterSubmitArmed = false
                                                if (wasArmed && !event.nativeKeyEvent.isCanceled) {
                                                    onSubmit(textFieldValue.text)
                                                }
                                                true
                                            }
                                            else -> true
                                        }
                                        else -> false
                                    }
                                }
                                .testTag("tv_search_text_field")
                        )
                    } else {
                        Text(
                            text = if (query.isEmpty()) "Search titles…" else query,
                            style = AppTypography.bodyMedium.copy(
                                fontWeight = if (query.isNotEmpty() || isFocused) FontWeight.Medium else FontWeight.Normal,
                                color = textTint,
                                platformStyle = PlatformTextStyle(includeFontPadding = false)
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                if (isRefining) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        color = Color.White,
                        strokeWidth = 1.8.dp
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
internal fun TvSearchNotchActionSegment(
    shape: RoundedCornerShape,
    notchBottomRadius: Dp,
    reduceMotion: Boolean,
    focusRequester: FocusRequester,
    leftFocusRequester: FocusRequester,
    rightFocusRequester: FocusRequester,
    downFocusRequester: FocusRequester,
    focusKey: String,
    onClickLabel: String,
    onFocusChange: (Boolean) -> Unit,
    onClick: () -> Unit,
    isActive: Boolean = false,
    modifier: Modifier = Modifier,
    content: @Composable (contentTint: Color, isFocused: Boolean) -> Unit
) {
    var isFocused by remember { mutableStateOf(false) }
    val focusFillAlpha by animateFloatAsState(
        targetValue = if (isFocused) 1f else 0f,
        animationSpec = if (reduceMotion || !isFocused) snap() else tween(115),
        label = "tvSearchNotchActionFill"
    )
    val focusScale by animateFloatAsState(
        targetValue = if (isFocused) 1.07f else 1f,
        animationSpec = if (reduceMotion) snap() else spring(dampingRatio = 0.78f, stiffness = 480f),
        label = "tvSearchNotchActionScale"
    )
    val contentTint by animateColorAsState(
        targetValue = when {
            isFocused -> EuthopiarGlassTokens.TextDark
            isActive -> Color.White
            else -> Color.White.copy(alpha = 0.78f)
        },
        animationSpec = if (reduceMotion) snap() else tween(115),
        label = "tvSearchNotchActionTint"
    )

    Box(
        modifier = modifier
            .zIndex(if (isFocused) 2f else 0f)
            .focusRequester(focusRequester)
            .focusProperties {
                left = leftFocusRequester
                right = rightFocusRequester
                up = FocusRequester.Cancel
                down = downFocusRequester
            }
            .tvClickable(
                shape = shape,
                focusedScale = 1.0f,
                pressScale = EuthopiarMotionTokens.KeyPressRecoilScale,
                focusedBorderWidth = 0.dp,
                focusedElevation = 0.dp,
                focusKey = focusKey,
                focusFallbackKey = "search:bar",
                onFocusChange = { focused ->
                    isFocused = focused
                    onFocusChange(focused)
                },
                onClickLabel = onClickLabel,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = focusScale
                    scaleY = focusScale
                    transformOrigin = TransformOrigin(0.5f, 0f)
                    this.shape = shape
                    clip = false
                }
                .drawBehind {
                    val bottomRadiusPx = notchBottomRadius.toPx()
                    if (focusFillAlpha > 0.01f) {
                        val fillPath = buildBottomRoundedNotchPath(
                            left = 0f,
                            top = 0f,
                            width = size.width,
                            height = size.height,
                            bottomCornerRadiusPx = bottomRadiusPx,
                            closedTop = true
                        )
                        drawPath(path = fillPath, color = Color.White.copy(alpha = focusFillAlpha))
                    } else if (isActive) {
                        val fillPath = buildBottomRoundedNotchPath(
                            left = 0f,
                            top = 0f,
                            width = size.width,
                            height = size.height,
                            bottomCornerRadiusPx = bottomRadiusPx,
                            closedTop = true
                        )
                        val edgePath = buildBottomRoundedNotchPath(
                            left = 0f,
                            top = 0f,
                            width = size.width,
                            height = size.height,
                            bottomCornerRadiusPx = bottomRadiusPx,
                            closedTop = false
                        )
                        drawPath(path = fillPath, color = Color.White.copy(alpha = 0.16f))
                        drawPath(
                            path = edgePath,
                            color = Color.White.copy(alpha = 0.26f),
                            style = androidx.compose.ui.graphics.drawscope.Stroke(width = HairlineWidth.toPx())
                        )
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            content(contentTint, isFocused)
        }
    }
}

@Composable
internal fun TvSearchSegmentedDockBar(
    prefixLabel: String,
    options: List<TvSearchSegmentedOption>,
    hazeState: HazeState?,
    moodColor: Color,
    isAmoled: Boolean,
    reduceMotion: Boolean,
    focusFallbackKey: String,
    onOptionFocused: (String) -> Unit,
    firstOptionFocusRequester: FocusRequester? = null,
    modifier: Modifier = Modifier
) {
    if (options.isEmpty()) return

    val boundsById = remember { mutableStateMapOf<String, Pair<Float, Float>>() }
    val selectedOption = options.firstOrNull { it.isSelected } ?: options.firstOrNull()
    val lensLeftAnim = remember { Animatable(0f) }
    val lensWidthAnim = remember { Animatable(0f) }
    var hasSettledLens by remember { mutableStateOf(false) }

    val targetBounds = selectedOption?.let { boundsById[it.id] }
    LaunchedEffect(targetBounds?.first, targetBounds?.second) {
        val bounds = targetBounds ?: return@LaunchedEffect
        val (targetLeft, targetWidth) = bounds
        if (targetWidth <= 0f) return@LaunchedEffect
        if (!hasSettledLens || reduceMotion) {
            lensLeftAnim.snapTo(targetLeft)
            lensWidthAnim.snapTo(targetWidth)
            hasSettledLens = true
        } else {
            val springSpec = spring<Float>(
                dampingRatio = 0.88f,
                stiffness = Spring.StiffnessMediumLow
            )
            launch { lensLeftAnim.animateTo(targetLeft, springSpec) }
            launch { lensWidthAnim.animateTo(targetWidth, springSpec) }
        }
    }

    Box(
        modifier = modifier
            .height(44.dp)
            .tvCategoryDockGlassSurface(
                shape = ShapeFull,
                hazeState = hazeState,
                isAmoled = isAmoled,
                isTopNotch = false,
                notchBottomCornerRadius = 0.dp,
                moodColor = moodColor
            )
            .padding(horizontal = 4.dp, vertical = 4.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            modifier = Modifier
                .fillMaxHeight()
                .drawBehind {
                    val w = lensWidthAnim.value
                    if (hasSettledLens && w > 1f && size.height > 0f) {
                        drawHorizontalCategoryLens(
                            left = lensLeftAnim.value,
                            width = w,
                            height = size.height,
                            isTopNotch = false,
                            notchBottomRadiusPx = 0f
                        )
                    }
                }
        ) {
            Text(
                text = prefixLabel,
                style = AppTypography.labelMedium.copy(
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White.copy(alpha = 0.64f),
                    platformStyle = PlatformTextStyle(includeFontPadding = false)
                ),
                maxLines = 1,
                softWrap = false,
                modifier = Modifier.padding(start = 10.dp, end = 6.dp)
            )
            Box(
                modifier = Modifier
                    .padding(end = 4.dp)
                    .width(HairlineWidth)
                    .height(16.dp)
                    .background(Color.White.copy(alpha = 0.16f))
            )

            options.forEachIndexed { index, option ->
                key(option.id) {
                    var isFocused by remember { mutableStateOf(false) }
                    val focusColors = rememberTvGlassFocusColors(
                        isFocused = isFocused,
                        isSelected = option.isSelected,
                        unfocusedContainer = Color.Transparent,
                        selectedContainer = Color.Transparent,
                        focusedContainer = Color.White,
                        focusedContentColor = EuthopiarGlassTokens.TextDark,
                        unfocusedContentColor = Color.White,
                        unselectedContentColor = Color.White.copy(alpha = 0.78f),
                        reduceMotion = reduceMotion
                    )

                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .zIndex(if (isFocused) 2f else 0f)
                            .then(
                                if (index == 0 && firstOptionFocusRequester != null) {
                                    Modifier.focusRequester(firstOptionFocusRequester)
                                } else {
                                    Modifier
                                }
                            )
                            .onGloballyPositioned { coords ->
                                val b = coords.boundsInParent()
                                val prev = boundsById[option.id]
                                if (prev == null || prev.first != b.left || prev.second != b.width) {
                                    boundsById[option.id] = b.left to b.width
                                }
                            }
                            .testTag(option.testTag)
                            .tvClickable(
                                shape = ShapeFull,
                                focusedScale = EuthopiarMotionTokens.ControlFocusScale,
                                pressScale = EuthopiarMotionTokens.KeyPressRecoilScale,
                                focusedBorderWidth = 0.dp,
                                focusedElevation = 0.dp,
                                focusKey = option.focusKey,
                                focusFallbackKey = focusFallbackKey,
                                onFocusChange = { focused ->
                                    isFocused = focused
                                    if (focused) onOptionFocused(option.focusKey)
                                },
                                onClickLabel = option.onClickLabel,
                                onClick = option.onClick
                            )
                            .clip(ShapeFull)
                            .background(focusColors.containerColor)
                            .padding(horizontal = 12.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = option.label,
                            style = AppTypography.labelLarge.copy(
                                fontSize = 16.sp,
                                lineHeight = 20.sp,
                                fontWeight = if (isFocused || option.isSelected) FontWeight.SemiBold else FontWeight.Medium,
                                fontFeatureSettings = "tnum",
                                color = focusColors.contentColor,
                                platformStyle = PlatformTextStyle(includeFontPadding = false)
                            ),
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
internal fun TvSearchActiveFilterChip(
    label: String,
    reduceMotion: Boolean,
    focusKey: String,
    testTag: String,
    upFocusRequester: FocusRequester? = null,
    leftFocusRequester: FocusRequester? = null,
    onFocusChange: (Boolean) -> Unit,
    onRemove: () -> Unit
) {
    val isDesktop = com.euthopiar.ui.navigation.NavChrome.desktopChrome
    val interaction = remember { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()
    var isFocused by remember { mutableStateOf(false) }
    val active = isFocused || (isDesktop && hovered)
    val chipShape = if (isDesktop) com.euthopiar.ui.theme.LauncherStyle.ControlShape else ShapeFull
    val colors = rememberTvGlassFocusColors(
        isFocused = if (isDesktop) false else isFocused,
        isSelected = true,
        unfocusedContainer = if (isDesktop) {
            if (active) com.euthopiar.ui.theme.LauncherStyle.SurfaceHover else com.euthopiar.ui.theme.LauncherStyle.SurfaceElevated
        } else Color.White.copy(alpha = 0.14f),
        selectedContainer = if (isDesktop) {
            if (active) com.euthopiar.ui.theme.LauncherStyle.SurfaceHover else com.euthopiar.ui.theme.LauncherStyle.SurfaceElevated
        } else Color.White.copy(alpha = 0.14f),
        focusedContainer = Color.White,
        focusedContentColor = EuthopiarGlassTokens.TextDark,
        unfocusedContentColor = Color.White,
        unselectedContentColor = Color.White,
        selectedBorderAlpha = if (isDesktop) (if (active) 0.35f else 0.16f) else 0.28f,
        reduceMotion = reduceMotion
    )

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier
            .height(if (isDesktop) 34.dp else 40.dp)
            .zIndex(if (active) 2f else 0f)
            .then(
                if (upFocusRequester != null || leftFocusRequester != null) {
                    Modifier.focusProperties {
                        if (upFocusRequester != null) up = upFocusRequester
                        if (leftFocusRequester != null) left = leftFocusRequester
                    }
                } else {
                    Modifier
                }
            )
            .testTag(testTag)
            .then(if (isDesktop) Modifier.hoverable(interaction) else Modifier)
            .tvClickable(
                shape = chipShape,
                focusedScale = EuthopiarMotionTokens.ControlFocusScale,
                pressScale = EuthopiarMotionTokens.KeyPressRecoilScale,
                focusedBorderWidth = 0.dp,
                focusedElevation = 0.dp,
                focusKey = focusKey,
                focusFallbackKey = "search:filter:active",
                onFocusChange = { focused ->
                    isFocused = focused
                    onFocusChange(focused)
                },
                onClickLabel = "Remove $label filter",
                onClick = onRemove
            )
            .clip(chipShape)
            .background(colors.containerColor)
            .border(if (isDesktop) 1.dp else HairlineWidth, colors.borderColor, chipShape)
            .padding(start = 12.dp, end = 10.dp)
    ) {
        Text(
            text = label,
            style = AppTypography.labelLarge.copy(
                fontSize = if (isDesktop) 13.sp else 16.sp,
                fontWeight = FontWeight.SemiBold,
                fontFeatureSettings = "tnum",
                color = colors.contentColor,
                platformStyle = PlatformTextStyle(includeFontPadding = false)
            ),
            maxLines = 1,
            softWrap = false
        )
        Icon(
            imageVector = LucideIcons.Close,
            contentDescription = null,
            tint = if (!isDesktop && isFocused) EuthopiarGlassTokens.TextDark else Color.White.copy(alpha = 0.72f),
            modifier = Modifier.size(if (isDesktop) 14.dp else 16.dp)
        )
    }
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
internal fun TvSearchResetFilterPill(
    reduceMotion: Boolean,
    onFocusChange: (Boolean) -> Unit,
    onClick: () -> Unit,
    label: String = "Reset",
    testTag: String = "tv_search_reset_filters",
    focusRequester: FocusRequester? = null,
    upFocusRequester: FocusRequester? = null,
    leftFocusRequester: FocusRequester? = null,
    downFocusRequester: FocusRequester? = null
) {
    val isDesktop = com.euthopiar.ui.navigation.NavChrome.desktopChrome
    val interaction = remember { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()
    var isFocused by remember { mutableStateOf(false) }
    val active = isFocused || (isDesktop && hovered)
    val chipShape = if (isDesktop) com.euthopiar.ui.theme.LauncherStyle.ControlShape else ShapeFull
    val colors = rememberTvGlassFocusColors(
        isFocused = if (isDesktop) false else isFocused,
        unfocusedContainer = if (isDesktop) {
            if (active) com.euthopiar.ui.theme.LauncherStyle.SurfaceHover else com.euthopiar.ui.theme.LauncherStyle.SurfaceBackground
        } else Color.White.copy(alpha = 0.08f),
        focusedContainer = Color.White,
        focusedContentColor = EuthopiarGlassTokens.TextDark,
        unfocusedContentColor = if (isDesktop && active) Color.White else Color.White.copy(alpha = 0.88f),
        unfocusedBorderAlpha = if (isDesktop) (if (active) 0.35f else 0.12f) else 0.20f,
        reduceMotion = reduceMotion
    )

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier
            .height(if (isDesktop) 34.dp else 40.dp)
            .zIndex(if (active) 2f else 0f)
            .then(if (focusRequester != null) Modifier.focusRequester(focusRequester) else Modifier)
            .then(
                if (upFocusRequester != null || leftFocusRequester != null || downFocusRequester != null) {
                    Modifier.focusProperties {
                        if (upFocusRequester != null) up = upFocusRequester
                        if (leftFocusRequester != null) left = leftFocusRequester
                        if (downFocusRequester != null) down = downFocusRequester
                    }
                } else {
                    Modifier
                }
            )
            .testTag(testTag)
            .then(if (isDesktop) Modifier.hoverable(interaction) else Modifier)
            .tvClickable(
                shape = chipShape,
                focusedScale = EuthopiarMotionTokens.ControlFocusScale,
                pressScale = EuthopiarMotionTokens.KeyPressRecoilScale,
                focusedBorderWidth = 0.dp,
                focusedElevation = 0.dp,
                focusKey = "search:filter:${label.lowercase()}",
                focusFallbackKey = "search:filter:active",
                onFocusChange = { focused ->
                    isFocused = focused
                    onFocusChange(focused)
                },
                onClickLabel = label,
                onClick = onClick
            )
            .clip(chipShape)
            .background(colors.containerColor)
            .border(if (isDesktop) 1.dp else HairlineWidth, colors.borderColor, chipShape)
            .padding(horizontal = 12.dp)
    ) {
        Icon(
            imageVector = LucideIcons.Close,
            contentDescription = null,
            tint = colors.contentColor,
            modifier = Modifier.size(if (isDesktop) 14.dp else 16.dp)
        )
        Text(
            text = label,
            style = AppTypography.labelLarge.copy(
                fontSize = if (isDesktop) 13.sp else 16.sp,
                fontWeight = if (isFocused) FontWeight.SemiBold else FontWeight.Medium,
                color = colors.contentColor,
                platformStyle = PlatformTextStyle(includeFontPadding = false)
            ),
            maxLines = 1,
            softWrap = false
        )
    }
}

@Composable
internal fun TvSearchFilterChip(
    label: String,
    isSelected: Boolean,
    reduceMotion: Boolean,
    focusKey: String?,
    testTag: String,
    onFocusChange: (Boolean) -> Unit,
    onClick: () -> Unit
) {
    val isDesktop = com.euthopiar.ui.navigation.NavChrome.desktopChrome
    val interaction = remember { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()
    var isFocused by remember { mutableStateOf(false) }
    val active = isFocused || (isDesktop && hovered)
    val chipShape = if (isDesktop) com.euthopiar.ui.theme.LauncherStyle.ControlShape else ShapeFull
    val desktopContainer = when {
        isSelected -> Color.White
        active -> com.euthopiar.ui.theme.LauncherStyle.SurfaceHover
        else -> com.euthopiar.ui.theme.LauncherStyle.SurfaceElevated
    }
    val desktopContent = when {
        isSelected -> com.euthopiar.ui.theme.LauncherStyle.PrimaryInk
        active -> Color.White
        else -> Color.White.copy(alpha = 0.78f)
    }
    val desktopBorder = when {
        isSelected -> Color.Transparent
        active -> com.euthopiar.ui.theme.LauncherStyle.BorderActive
        else -> com.euthopiar.ui.theme.LauncherStyle.BorderSubtle
    }
    val colors = rememberTvGlassFocusColors(
        isFocused = isFocused,
        isSelected = isSelected,
        unfocusedContainer = Color.White.copy(alpha = 0.07f),
        selectedContainer = Color.White.copy(alpha = 0.22f),
        focusedContainer = Color.White,
        focusedContentColor = EuthopiarGlassTokens.TextDark,
        unfocusedContentColor = Color.White,
        unselectedContentColor = Color.White.copy(alpha = 0.80f),
        unfocusedBorderAlpha = 0.14f,
        selectedBorderAlpha = 0.36f,
        reduceMotion = reduceMotion
    )

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier
            .height(if (isDesktop) 36.dp else 40.dp)
            .zIndex(if (active) 2f else 0f)
            .testTag(testTag)
            .then(if (isDesktop) Modifier.hoverable(interaction) else Modifier)
            .tvClickable(
                shape = chipShape,
                focusedScale = EuthopiarMotionTokens.ControlFocusScale,
                pressScale = EuthopiarMotionTokens.KeyPressRecoilScale,
                focusedBorderWidth = 0.dp,
                focusedElevation = 0.dp,
                focusKey = focusKey,
                focusFallbackKey = "search:filter:chips",
                onFocusChange = { focused ->
                    isFocused = focused
                    onFocusChange(focused)
                },
                onClickLabel = "Filter by $label",
                onClick = onClick
            )
            .clip(chipShape)
            .background(if (isDesktop) desktopContainer else colors.containerColor)
            .border(if (isDesktop) 1.dp else HairlineWidth, if (isDesktop) desktopBorder else colors.borderColor, chipShape)
            .padding(horizontal = 14.dp)
    ) {
        Text(
            text = label,
            style = AppTypography.labelLarge.copy(
                fontSize = if (isDesktop) 13.sp else 16.sp,
                fontWeight = if (isFocused || isSelected) FontWeight.SemiBold else FontWeight.Medium,
                fontFeatureSettings = "tnum",
                color = if (isDesktop) desktopContent else colors.contentColor,
                platformStyle = PlatformTextStyle(includeFontPadding = false)
            ),
            maxLines = 1,
            softWrap = false
        )
    }
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
internal fun TvSearchRecentChip(
    queryText: String,
    reduceMotion: Boolean,
    upFocusRequester: FocusRequester? = null,
    leftFocusRequester: FocusRequester? = null,
    onFocusChange: (Boolean) -> Unit,
    onClick: () -> Unit,
    onLongClick: () -> Unit
) {
    val isDesktop = com.euthopiar.ui.navigation.NavChrome.desktopChrome
    val interaction = remember { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()
    var isFocused by remember { mutableStateOf(false) }
    val active = isFocused || (isDesktop && hovered)
    val chipShape = if (isDesktop) com.euthopiar.ui.theme.LauncherStyle.ControlShape else ShapeFull
    val colors = rememberTvGlassFocusColors(
        isFocused = if (isDesktop) false else isFocused,
        unfocusedContainer = if (isDesktop) {
            if (active) com.euthopiar.ui.theme.LauncherStyle.SurfaceHover else com.euthopiar.ui.theme.LauncherStyle.SurfaceBackground
        } else Color.White.copy(alpha = 0.08f),
        focusedContainer = Color.White,
        focusedContentColor = EuthopiarGlassTokens.TextDark,
        unfocusedContentColor = Color.White,
        unselectedContentColor = if (isDesktop && active) Color.White else Color.White.copy(alpha = 0.85f),
        unfocusedBorderAlpha = if (isDesktop) (if (active) 0.35f else 0.08f) else 0.16f,
        reduceMotion = reduceMotion
    )

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(7.dp),
        modifier = Modifier
            .height(if (isDesktop) 36.dp else 40.dp)
            .zIndex(if (active) 2f else 0f)
            .then(
                if (upFocusRequester != null || leftFocusRequester != null) {
                    Modifier.focusProperties {
                        if (upFocusRequester != null) up = upFocusRequester
                        if (leftFocusRequester != null) left = leftFocusRequester
                    }
                } else {
                    Modifier
                }
            )
            .testTag("tv_search_recent_chip_$queryText")
            .then(if (isDesktop) Modifier.hoverable(interaction) else Modifier)
            .tvClickable(
                shape = chipShape,
                focusedScale = EuthopiarMotionTokens.ControlFocusScale,
                pressScale = EuthopiarMotionTokens.KeyPressRecoilScale,
                focusedBorderWidth = 0.dp,
                focusedElevation = 0.dp,
                focusKey = "search:recent:$queryText",
                focusFallbackKey = "search:recent",
                onFocusChange = { focused ->
                    isFocused = focused
                    onFocusChange(focused)
                },
                onClickLabel = "Search for $queryText",
                onLongClick = onLongClick,
                onClick = onClick
            )
            .clip(chipShape)
            .background(colors.containerColor)
            .border(if (isDesktop) 1.dp else HairlineWidth, colors.borderColor, chipShape)
            .padding(horizontal = 12.dp)
    ) {
        Icon(
            imageVector = LucideIcons.History,
            contentDescription = null,
            tint = if (!isDesktop && isFocused) EuthopiarGlassTokens.TextDark else Color.White.copy(alpha = 0.65f),
            modifier = Modifier.size(if (isDesktop) 14.dp else 16.dp)
        )
        Text(
            text = queryText,
            style = AppTypography.bodyMedium.copy(
                fontSize = if (isDesktop) 13.sp else AppTypography.bodyMedium.fontSize,
                fontWeight = FontWeight.Medium,
                color = colors.contentColor,
                platformStyle = PlatformTextStyle(includeFontPadding = false)
            ),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.widthIn(max = 220.dp)
        )
    }
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
internal fun TvSearchClearRecentsChip(
    reduceMotion: Boolean,
    upFocusRequester: FocusRequester? = null,
    onFocusChange: (Boolean) -> Unit,
    onClick: () -> Unit
) {
    val isDesktop = com.euthopiar.ui.navigation.NavChrome.desktopChrome
    val interaction = remember { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()
    var isFocused by remember { mutableStateOf(false) }
    val active = isFocused || (isDesktop && hovered)
    val chipShape = if (isDesktop) com.euthopiar.ui.theme.LauncherStyle.ControlShape else ShapeFull
    val colors = rememberTvGlassFocusColors(
        isFocused = if (isDesktop) false else isFocused,
        unfocusedContainer = if (isDesktop) {
            if (active) com.euthopiar.ui.theme.LauncherStyle.SurfaceHover else com.euthopiar.ui.theme.LauncherStyle.SurfaceBackground
        } else Color.White.copy(alpha = 0.06f),
        focusedContainer = Color.White,
        focusedContentColor = EuthopiarGlassTokens.TextDark,
        unfocusedContentColor = if (isDesktop && active) Color.White else Color.White.copy(alpha = 0.80f),
        unselectedContentColor = if (isDesktop && active) Color.White else Color.White.copy(alpha = 0.76f),
        unfocusedBorderAlpha = if (isDesktop) (if (active) 0.35f else 0.08f) else 0.14f,
        reduceMotion = reduceMotion
    )

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier
            .height(if (isDesktop) 36.dp else 40.dp)
            .zIndex(if (active) 2f else 0f)
            .then(
                if (upFocusRequester != null) {
                    Modifier.focusProperties { up = upFocusRequester }
                } else {
                    Modifier
                }
            )
            .testTag("tv_search_clear_recents")
            .then(if (isDesktop) Modifier.hoverable(interaction) else Modifier)
            .tvClickable(
                shape = chipShape,
                focusedScale = EuthopiarMotionTokens.ControlFocusScale,
                pressScale = EuthopiarMotionTokens.KeyPressRecoilScale,
                focusedBorderWidth = 0.dp,
                focusedElevation = 0.dp,
                focusKey = "search:recent:clear",
                focusFallbackKey = "search:recent",
                onFocusChange = { focused ->
                    isFocused = focused
                    onFocusChange(focused)
                },
                onClickLabel = "Clear recent searches",
                onClick = onClick
            )
            .clip(chipShape)
            .background(colors.containerColor)
            .border(if (isDesktop) 1.dp else HairlineWidth, colors.borderColor, chipShape)
            .padding(horizontal = 12.dp)
    ) {
        Icon(
            imageVector = LucideIcons.Delete,
            contentDescription = null,
            tint = colors.contentColor,
            modifier = Modifier.size(16.dp)
        )
        Text(
            text = "Clear All",
            style = AppTypography.bodyMedium.copy(
                fontWeight = FontWeight.Medium,
                color = colors.contentColor,
                platformStyle = PlatformTextStyle(includeFontPadding = false)
            ),
            maxLines = 1,
            softWrap = false
        )
    }
}

