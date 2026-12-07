package com.euthopiar.ui.onboarding

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.gestures.BringIntoViewSpec
import androidx.compose.foundation.gestures.LocalBringIntoViewSpec
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.crossfade
import coil3.request.error
import coil3.request.fallback
import com.euthopiar.R
import com.euthopiar.core.model.ContentRegionPreset
import com.euthopiar.data.preferences.CardScaleMode
import com.euthopiar.data.profile.ProfileAvatarPreset
import com.euthopiar.data.profile.ProfileType
import com.euthopiar.data.profile.defaultAvatarPresets
import com.euthopiar.tv.ecosystem.TvEcosystemBridge
import com.euthopiar.ui.components.tvClickable
import com.euthopiar.ui.components.tvToggleable
import com.euthopiar.ui.icons.LucideIcons
import com.euthopiar.ui.profile.ProfileAvatarImage
import com.euthopiar.ui.theme.AppFontFamily
import com.euthopiar.ui.theme.AppTypography
import com.euthopiar.ui.theme.Background
import com.euthopiar.ui.theme.Dimens
import com.euthopiar.ui.theme.EuthopiarMotionTokens
import com.euthopiar.ui.theme.HairlineWidth
import com.euthopiar.ui.theme.LocalReduceMotion
import com.euthopiar.ui.theme.SurfaceLow
import com.euthopiar.ui.theme.TextSecondary
import com.euthopiar.ui.theme.heroMoodGlassSurface
import com.euthopiar.ui.theme.rememberHeroMoodGlassColor
import dev.chrisbanes.haze.HazeState

private val OnboardingFocusInk = Color(0xFF0B0B0F)
private val OnboardingControlShape = RoundedCornerShape(10.dp)
private val OnboardingTrackShape = RoundedCornerShape(12.dp)
private val OnboardingSegmentShape = RoundedCornerShape(8.dp)
private val OnboardingStageShape = RoundedCornerShape(22.dp)
private val OnboardingHairline = Color.White.copy(alpha = 0.08f)

/**
 * Architectural TV header bar with clean wordmark / 10 dp Back control and tabular 3-step rail.
 */
@Composable
fun OnboardingTvTopHeader(
    currentStep: Int,
    totalSteps: Int,
    showBackButton: Boolean,
    onBack: () -> Unit,
    hazeState: HazeState?,
    isAmoled: Boolean,
    horizontalMargin: Dp,
    modifier: Modifier = Modifier,
    backFocusRequester: FocusRequester? = null,
    backDownFocusRequester: FocusRequester? = null,
) {
    val reduceMotion = LocalReduceMotion.current

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(
                start = horizontalMargin,
                end = horizontalMargin,
                top = 12.dp,
                bottom = 6.dp,
            ),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier.heightIn(min = Dimens.minTouchTarget),
            contentAlignment = Alignment.CenterStart,
        ) {
            AnimatedContent(
                targetState = showBackButton,
                transitionSpec = {
                    if (reduceMotion) fadeIn(snap()) togetherWith fadeOut(snap())
                    else fadeIn(tween(160)) togetherWith fadeOut(tween(120))
                },
                label = "tvHeaderLeft",
            ) { hasBack ->
                if (hasBack) {
                    TvHeaderBackButton(
                        onBack = onBack,
                        backFocusRequester = backFocusRequester,
                        downFocusRequester = backDownFocusRequester,
                    )
                } else {
                    TvHeaderWordmark()
                }
            }
        }

        TvHeaderStepRail(
            currentStep = currentStep,
            totalSteps = totalSteps,
            reduceMotion = reduceMotion,
        )
    }
}

@Composable
private fun TvHeaderBackButton(
    onBack: () -> Unit,
    backFocusRequester: FocusRequester?,
    downFocusRequester: FocusRequester?,
) {
    var isFocused by remember { mutableStateOf(false) }
    val bg = if (isFocused) Color.White else Color.White.copy(alpha = 0.08f)
    val fg = if (isFocused) OnboardingFocusInk else Color.White

    Row(
        modifier = Modifier
            .defaultMinSize(minHeight = Dimens.buttonHeight)
            .height(Dimens.buttonHeight)
            .then(if (backFocusRequester != null) Modifier.focusRequester(backFocusRequester) else Modifier)
            .focusProperties {
                up = FocusRequester.Cancel
                left = FocusRequester.Cancel
                right = FocusRequester.Cancel
                if (downFocusRequester != null) down = downFocusRequester
            }
            .tvClickable(
                shape = OnboardingControlShape,
                focusedScale = EuthopiarMotionTokens.ControlFocusScale,
                pressScale = EuthopiarMotionTokens.KeyPressRecoilScale,
                unfocusedBorderWidth = 0.dp,
                unfocusedBorderColor = Color.Transparent,
                focusedBorderWidth = 0.dp,
                focusedElevation = 0.dp,
                onFocusChange = { isFocused = it },
                onClickLabel = "Back",
                onClick = onBack,
            )
            .clip(OnboardingControlShape)
            .background(bg)
            .then(
                if (!isFocused) Modifier.border(HairlineWidth, Color.White.copy(alpha = 0.16f), OnboardingControlShape)
                else Modifier
            )
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Icon(
            imageVector = LucideIcons.ArrowBack,
            contentDescription = "Back",
            tint = fg,
            modifier = Modifier.size(18.dp),
        )
        Text(
            text = "Back",
            style = AppTypography.labelLarge.copy(
                fontWeight = if (isFocused) FontWeight.SemiBold else FontWeight.Medium,
                fontSize = 16.sp,
                color = fg,
            ),
        )
    }
}

@Composable
private fun TvHeaderWordmark() {
    val isDesktop = com.euthopiar.ui.navigation.NavChrome.desktopChrome
    Row(
        modifier = Modifier.height(Dimens.buttonHeight),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Image(
            painter = painterResource(id = R.drawable.euthopiar_logo_e),
            contentDescription = if (isDesktop) "Lumi" else "Euthopiar",
            modifier = Modifier.size(22.dp),
        )
        Text(
            text = if (isDesktop) "Lumi" else "Euthopiar",
            style = TextStyle(
                fontFamily = AppFontFamily,
                fontWeight = FontWeight.Medium,
                fontSize = 18.sp,
                color = Color.White,
            ),
        )
        if (!isDesktop) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(Color.White.copy(alpha = 0.12f))
                    .border(HairlineWidth, Color.White.copy(alpha = 0.18f), RoundedCornerShape(6.dp))
                    .padding(horizontal = 7.dp, vertical = 2.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "TV",
                    style = TextStyle(
                        fontFamily = AppFontFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 16.sp,
                        color = Color.White.copy(alpha = 0.88f),
                    ),
                )
            }
        }
    }
}

@Composable
private fun TvHeaderStepRail(
    currentStep: Int,
    totalSteps: Int,
    reduceMotion: Boolean,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = "$currentStep / $totalSteps",
            style = TextStyle(
                fontFamily = AppFontFamily,
                fontWeight = FontWeight.Medium,
                fontSize = 16.sp,
                fontFeatureSettings = "tnum",
                color = Color.White.copy(alpha = 0.72f),
            ),
        )
        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            for (step in 1..totalSteps) {
                val isActive = step == currentStep
                val isDone = step < currentStep
                val width by animateDpAsState(
                    targetValue = if (isActive) 32.dp else 16.dp,
                    animationSpec = if (reduceMotion) snap() else spring(dampingRatio = 0.90f, stiffness = 420f),
                    label = "tvStepSegmentW_$step",
                )
                val alpha by animateFloatAsState(
                    targetValue = when {
                        isActive -> 0.96f
                        isDone -> 0.50f
                        else -> 0.18f
                    },
                    animationSpec = if (reduceMotion) snap() else tween(200),
                    label = "tvStepSegmentA_$step",
                )
                Box(
                    modifier = Modifier
                        .width(width)
                        .height(3.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = alpha))
                )
            }
        }
    }
}

/**
 * Crisp 48 dp 10-foot action button adhering to the Single-White-Focus law.
 */
@Composable
fun OnboardingTvWhitePillButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    isLoading: Boolean = false,
    isSecondary: Boolean = false,
    icon: ImageVector? = null,
) {
    var isFocused by remember { mutableStateOf(false) }
    val bg = when {
        !enabled -> Color.White.copy(alpha = 0.08f)
        isFocused -> Color.White
        isSecondary -> Color.White.copy(alpha = 0.08f)
        else -> Color.White.copy(alpha = 0.18f)
    }
    val fg = when {
        !enabled -> Color.White.copy(alpha = 0.40f)
        isFocused -> OnboardingFocusInk
        else -> Color.White
    }
    val borderAlpha = when {
        !enabled || isFocused -> 0f
        isSecondary -> 0.16f
        else -> 0.26f
    }

    Box(
        modifier = modifier
            .defaultMinSize(
                minWidth = if (isSecondary) 128.dp else 184.dp,
                minHeight = Dimens.buttonHeight
            )
            .height(Dimens.buttonHeight)
            .tvClickable(
                shape = OnboardingControlShape,
                enabled = enabled && !isLoading,
                focusedScale = EuthopiarMotionTokens.ControlFocusScale,
                pressScale = EuthopiarMotionTokens.KeyPressRecoilScale,
                unfocusedBorderWidth = 0.dp,
                unfocusedBorderColor = Color.Transparent,
                focusedBorderWidth = 0.dp,
                focusedElevation = 0.dp,
                onFocusChange = { isFocused = it },
                onClickLabel = text,
                onClick = onClick,
            )
            .clip(OnboardingControlShape)
            .background(bg)
            .then(
                if (borderAlpha > 0f) {
                    Modifier.border(HairlineWidth, Color.White.copy(alpha = borderAlpha), OnboardingControlShape)
                } else {
                    Modifier
                }
            )
            .padding(horizontal = 20.dp),
        contentAlignment = Alignment.Center,
    ) {
        if (isLoading) {
            CircularProgressIndicator(
                modifier = Modifier.size(18.dp),
                color = fg,
                strokeWidth = 2.dp,
            )
        } else {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (icon != null) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = fg,
                        modifier = Modifier.size(18.dp),
                    )
                }
                Text(
                    text = text,
                    style = AppTypography.labelLarge.copy(
                        fontWeight = if (isFocused || !isSecondary) FontWeight.SemiBold else FontWeight.Medium,
                        fontSize = 16.sp,
                        color = fg,
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

/**
 * Frosted Google Sign-In 48 dp button aligned with TV Settings action geometry.
 */
@Composable
fun OnboardingTvGoogleButton(
    onClick: () -> Unit,
    isLoading: Boolean,
    modifier: Modifier = Modifier,
    hazeState: HazeState? = null,
    isAmoled: Boolean = false,
) {
    var isFocused by remember { mutableStateOf(false) }
    val bg = if (isFocused) Color.White else Color.White.copy(alpha = 0.08f)
    val fg = if (isFocused) OnboardingFocusInk else Color.White

    Box(
        modifier = modifier
            .defaultMinSize(minHeight = Dimens.buttonHeight)
            .height(Dimens.buttonHeight)
            .tvClickable(
                shape = OnboardingControlShape,
                enabled = !isLoading,
                focusedScale = EuthopiarMotionTokens.ControlFocusScale,
                pressScale = EuthopiarMotionTokens.KeyPressRecoilScale,
                unfocusedBorderWidth = 0.dp,
                unfocusedBorderColor = Color.Transparent,
                focusedBorderWidth = 0.dp,
                focusedElevation = 0.dp,
                onFocusChange = { isFocused = it },
                onClickLabel = "Sign in with Google",
                onClick = onClick,
            )
            .clip(OnboardingControlShape)
            .background(bg)
            .then(
                if (!isFocused) Modifier.border(HairlineWidth, Color.White.copy(alpha = 0.16f), OnboardingControlShape)
                else Modifier
            )
            .padding(horizontal = 20.dp),
        contentAlignment = Alignment.Center,
    ) {
        if (isLoading) {
            CircularProgressIndicator(
                modifier = Modifier.size(18.dp),
                color = fg,
                strokeWidth = 2.dp,
            )
        } else {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Image(
                    painter = painterResource(id = R.drawable.ic_google_logo),
                    contentDescription = "Google",
                    modifier = Modifier.size(18.dp),
                )
                Text(
                    text = "Sign in with Google",
                    style = AppTypography.labelLarge.copy(
                        fontWeight = if (isFocused) FontWeight.SemiBold else FontWeight.Medium,
                        fontSize = 16.sp,
                        color = fg,
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

/**
 * Recessed 12 dp -> 8 dp nested-radii D-pad segmented control matching Settings & Player controls.
 */
@Composable
fun <T> OnboardingTvSegmentedControl(
    options: List<Pair<T, String>>,
    selected: T,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    firstItemFocusRequester: FocusRequester? = null,
    focusSelectedItem: Boolean = false,
    leftFocus: FocusRequester? = null,
    rightFocus: FocusRequester? = null,
    upFocus: FocusRequester? = null,
    downFocus: FocusRequester? = null,
    startEdgeRequester: FocusRequester? = null,
    endEdgeRequester: FocusRequester? = null,
    blockLeftEdge: Boolean = false,
    blockRightEdge: Boolean = false,
    role: Role = Role.RadioButton,
    onItemFocused: ((FocusRequester) -> Unit)? = null,
) {
    val itemRequesters = remember(options.size) { List(options.size) { FocusRequester() } }
    val focusTargetIndex = if (focusSelectedItem) {
        options.indexOfFirst { it.first == selected }.coerceAtLeast(0)
    } else {
        0
    }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(OnboardingTrackShape)
            .background(Color.White.copy(alpha = 0.055f))
            .border(HairlineWidth, Color.White.copy(alpha = 0.12f), OnboardingTrackShape)
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        options.forEachIndexed { index, (value, label) ->
            val itemRequester = itemRequesters[index]
            OnboardingTvSegmentCell(
                label = label,
                isSelected = value == selected,
                role = role,
                modifier = Modifier
                    .weight(1f)
                    .focusRequester(itemRequester)
                    .then(
                        if (index == focusTargetIndex && firstItemFocusRequester != null) {
                            Modifier.focusRequester(firstItemFocusRequester)
                        } else {
                            Modifier
                        }
                    )
                    .then(if (index == 0 && startEdgeRequester != null) Modifier.focusRequester(startEdgeRequester) else Modifier)
                    .then(if (index == options.lastIndex && endEdgeRequester != null) Modifier.focusRequester(endEdgeRequester) else Modifier)
                    .focusProperties {
                        if (upFocus != null) up = upFocus
                        if (downFocus != null) down = downFocus
                        if (index == 0) {
                            if (leftFocus != null) left = leftFocus
                            else if (blockLeftEdge) left = FocusRequester.Cancel
                        }
                        if (index == options.lastIndex) {
                            if (rightFocus != null) right = rightFocus
                            else if (blockRightEdge) right = FocusRequester.Cancel
                        }
                    },
                onFocused = { onItemFocused?.invoke(itemRequester) },
                onClick = { onSelect(value) },
            )
        }
    }
}

@Composable
private fun OnboardingTvSegmentCell(
    label: String,
    isSelected: Boolean,
    role: Role,
    onFocused: () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var isFocused by remember { mutableStateOf(false) }
    val bg = when {
        isFocused -> Color.White
        isSelected -> Color.White.copy(alpha = 0.16f)
        else -> Color.Transparent
    }
    val fg = when {
        isFocused -> OnboardingFocusInk
        isSelected -> Color.White
        else -> Color.White.copy(alpha = 0.72f)
    }

    Box(
        modifier = modifier
            .defaultMinSize(minHeight = Dimens.minTouchTarget)
            .height(Dimens.minTouchTarget)
            .tvClickable(
                shape = OnboardingSegmentShape,
                role = role,
                focusedScale = 1.02f,
                pressScale = EuthopiarMotionTokens.KeyPressRecoilScale,
                unfocusedBorderWidth = 0.dp,
                unfocusedBorderColor = Color.Transparent,
                focusedBorderWidth = 0.dp,
                focusedElevation = 0.dp,
                onFocusChange = { focused ->
                    isFocused = focused
                    if (focused) onFocused()
                },
                onClickLabel = label,
                onClick = onClick,
            )
            .clip(OnboardingSegmentShape)
            .background(bg)
            .then(
                if (isSelected && !isFocused) {
                    Modifier.border(HairlineWidth, Color.White.copy(alpha = 0.24f), OnboardingSegmentShape)
                } else {
                    Modifier
                }
            )
            .padding(horizontal = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = AppTypography.labelLarge.copy(
                fontWeight = if (isSelected || isFocused) FontWeight.SemiBold else FontWeight.Medium,
                fontSize = 16.sp,
                color = fg,
            ),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/**
 * TV Stage 1: Widescreen Cinema Split Hero + Drifting 3-Column Poster Wall + Skip CTA.
 */
@Composable
fun OnboardingTvWelcomeStage(
    postersState: OnboardingPostersState,
    isAmoled: Boolean,
    hazeState: HazeState?,
    isActive: Boolean,
    isSigningIn: Boolean,
    authErrorMessage: String?,
    onGoogleSignIn: () -> Unit,
    onContinueAsGuest: () -> Unit,
    horizontalMargin: Dp,
    onSkip: () -> Unit = {},
) {
    val primaryFocusRequester = remember { FocusRequester() }

    LaunchedEffect(isActive) {
        if (isActive) {
            withFrameNanos { }
            withFrameNanos { }
            runCatching { primaryFocusRequester.requestFocus() }
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        OnboardingTvPosterWall(
            topRowItems = postersState.topRowPosters,
            bottomRowItems = postersState.bottomRowPosters,
            isAmoled = isAmoled,
            isActive = isActive,
            modifier = Modifier
                .fillMaxHeight()
                .fillMaxWidth(0.58f)
                .align(Alignment.CenterEnd),
        )

        TvWelcomeHeroColumn(
            primaryFocusRequester = primaryFocusRequester,
            isSigningIn = isSigningIn,
            authErrorMessage = authErrorMessage,
            hazeState = hazeState,
            isAmoled = isAmoled,
            horizontalMargin = horizontalMargin,
            onContinueAsGuest = onContinueAsGuest,
            onGoogleSignIn = onGoogleSignIn,
            onSkip = onSkip,
            modifier = Modifier
                .fillMaxHeight()
                .fillMaxWidth(0.52f)
                .align(Alignment.CenterStart),
        )
    }
}

@Composable
private fun TvWelcomeHeroColumn(
    primaryFocusRequester: FocusRequester,
    isSigningIn: Boolean,
    authErrorMessage: String?,
    hazeState: HazeState?,
    isAmoled: Boolean,
    horizontalMargin: Dp,
    onContinueAsGuest: () -> Unit,
    onGoogleSignIn: () -> Unit,
    onSkip: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val googleFocus = remember { FocusRequester() }
    val skipFocus = remember { FocusRequester() }

    Column(
        modifier = modifier
            .padding(start = horizontalMargin, end = 24.dp, bottom = 20.dp)
            .focusGroup(),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.Start,
    ) {
        Text(
            text = "Your private\ncinema.",
            style = TextStyle(
                fontFamily = AppFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 48.sp,
                lineHeight = 54.sp,
                letterSpacing = (-1.2).sp,
                color = Color.White,
            ),
            modifier = Modifier.semantics { heading() },
        )

        Spacer(modifier = Modifier.height(14.dp))

        Text(
            text = "Movies, series, and anime from all your sources, with automatic fallback when one goes down.",
            style = AppTypography.bodyLarge.copy(
                fontWeight = FontWeight.Normal,
                fontSize = 17.sp,
                lineHeight = 25.sp,
                color = Color.White.copy(alpha = 0.72f),
            ),
            modifier = Modifier.widthIn(max = 440.dp),
        )

        Spacer(modifier = Modifier.height(26.dp))

        Column(
            modifier = Modifier.width(340.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            OnboardingTvWhitePillButton(
                text = "Continue as Guest",
                onClick = onContinueAsGuest,
                enabled = !isSigningIn,
                modifier = Modifier
                    .fillMaxWidth()
                    .focusRequester(primaryFocusRequester)
                    .focusProperties {
                        up = FocusRequester.Cancel
                        left = FocusRequester.Cancel
                        right = FocusRequester.Cancel
                        down = googleFocus
                    },
            )

            OnboardingTvGoogleButton(
                onClick = onGoogleSignIn,
                isLoading = isSigningIn,
                hazeState = hazeState,
                isAmoled = isAmoled,
                modifier = Modifier
                    .fillMaxWidth()
                    .focusRequester(googleFocus)
                    .focusProperties {
                        up = primaryFocusRequester
                        left = FocusRequester.Cancel
                        right = FocusRequester.Cancel
                        down = skipFocus
                    },
            )

            OnboardingTvWhitePillButton(
                text = "Skip",
                onClick = onSkip,
                isSecondary = true,
                enabled = !isSigningIn,
                modifier = Modifier
                    .fillMaxWidth()
                    .focusRequester(skipFocus)
                    .focusProperties {
                        up = googleFocus
                        left = FocusRequester.Cancel
                        right = FocusRequester.Cancel
                        down = FocusRequester.Cancel
                    },
            )
        }

        AnimatedVisibility(visible = !authErrorMessage.isNullOrBlank()) {
            Box(
                modifier = Modifier
                    .padding(top = 14.dp)
                    .widthIn(max = 420.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color.White.copy(alpha = 0.08f))
                    .border(HairlineWidth, Color.White.copy(alpha = 0.18f), RoundedCornerShape(12.dp))
                    .padding(horizontal = 14.dp, vertical = 10.dp),
            ) {
                Text(
                    text = authErrorMessage.orEmpty(),
                    style = AppTypography.bodyMedium.copy(
                        fontSize = 16.sp,
                        lineHeight = 22.sp,
                        color = Color.White.copy(alpha = 0.88f),
                    ),
                )
            }
        }
    }
}

private data class TvProfileFocusHandles(
    val nameRow: FocusRequester,
    val nameField: FocusRequester,
    val role: FocusRequester,
    val pinRow: FocusRequester,
    val changePin: FocusRequester,
    val continueBtn: FocusRequester,
    val qrAvatarBtn: FocusRequester,
    val headerBack: FocusRequester?,
    val lastAvatar: FocusRequester,
    val lastForm: FocusRequester,
)

/**
 * TV Stage 2: Settings-Aligned Two-Pane Frosted Profile Studio (zero scrolling inside 540 dp TV viewport).
 */
@Composable
fun OnboardingTvProfileStage(
    avatarId: String,
    onAvatarChange: (String) -> Unit,
    onPickCustomAvatar: () -> Unit = {},
    profileName: String,
    onNameChange: (String) -> Unit,
    role: ProfileType,
    onRoleChange: (ProfileType) -> Unit,
    pinHash: String?,
    onOpenPinCreator: () -> Unit,
    onRemovePin: () -> Unit,
    validationError: String?,
    validationErrorTick: Int = 0,
    customAvatarHint: String? = null,
    onContinue: () -> Unit,
    hazeState: HazeState?,
    isAmoled: Boolean,
    isActive: Boolean,
    horizontalMargin: Dp,
    entryFocusRequester: FocusRequester = remember { FocusRequester() },
    pinDialogDismissTick: Int = 0,
    headerBackFocus: FocusRequester? = null,
    onUpdateBackReturnFocus: (FocusRequester) -> Unit = {},
    onCustomizeViaPhoneQr: (() -> Unit)? = null,
    avatarQrDismissTick: Int = 0,
) {
    val keyboardController = LocalSoftwareKeyboardController.current
    val moodColor = rememberHeroMoodGlassColor(label = "tvOnboardingProfileMood")
    val avatarRequesters = remember { List(8) { FocusRequester() } }
    val selectedAvatarIndex = remember(avatarId) {
        defaultAvatarPresets.take(8).indexOfFirst { it.id == avatarId }.coerceAtLeast(0)
    }
    var lastAvatarFocus by remember { mutableStateOf(avatarRequesters[selectedAvatarIndex]) }
    var lastFormFocus by remember { mutableStateOf(entryFocusRequester) }
    var pinLaunchFromChangeButton by remember { mutableStateOf(false) }
    var isEditingName by remember { mutableStateOf(false) }
    var pendingReturnToNameRow by remember { mutableStateOf(false) }
    var isAvatarPaneFocused by remember { mutableStateOf(false) }
    var armedEditEscapeDown by remember { mutableStateOf(false) }

    val focusHandles = TvProfileFocusHandles(
        nameRow = entryFocusRequester,
        nameField = remember { FocusRequester() },
        role = remember { FocusRequester() },
        pinRow = remember { FocusRequester() },
        changePin = remember { FocusRequester() },
        continueBtn = remember { FocusRequester() },
        qrAvatarBtn = remember { FocusRequester() },
        headerBack = headerBackFocus,
        lastAvatar = lastAvatarFocus,
        lastForm = lastFormFocus,
    )

    fun exitNameEditing(returnFocusToRow: Boolean = true) {
        isEditingName = false
        armedEditEscapeDown = false
        keyboardController?.hide()
        if (returnFocusToRow) pendingReturnToNameRow = true
    }

    TvOnboardingProfileFocusEffects(
        isActive = isActive,
        isEditingName = isEditingName,
        pendingReturnToNameRow = pendingReturnToNameRow,
        validationErrorTick = validationErrorTick,
        pinDialogDismissTick = pinDialogDismissTick,
        avatarQrDismissTick = avatarQrDismissTick,
        pinLaunchFromChangeButton = pinLaunchFromChangeButton,
        hasPin = pinHash != null,
        focusHandles = focusHandles,
        onClearPendingReturn = { pendingReturnToNameRow = false },
        onStopEditing = {
            isEditingName = false
            armedEditEscapeDown = false
        },
        onClearPinLaunchSource = { pinLaunchFromChangeButton = false },
    )

    BackHandler(enabled = isEditingName && !armedEditEscapeDown) {
        exitNameEditing(returnFocusToRow = true)
    }

    TvOnboardingProfileSplitContent(
        avatarId = avatarId,
        profileName = profileName,
        role = role,
        pinHash = pinHash,
        isEditingName = isEditingName,
        armedEditEscapeDown = armedEditEscapeDown,
        onArmedEditEscapeChange = { armedEditEscapeDown = it },
        isAvatarPaneFocused = isAvatarPaneFocused,
        validationError = validationError,
        moodColor = moodColor,
        isAmoled = isAmoled,
        hazeState = hazeState,
        horizontalMargin = horizontalMargin,
        avatarRequesters = avatarRequesters,
        focusHandles = focusHandles,
        onAvatarChange = onAvatarChange,
        onCustomizeViaPhoneQr = onCustomizeViaPhoneQr,
        onNameChange = onNameChange,
        onRoleChange = onRoleChange,
        onRemovePin = onRemovePin,
        onContinue = onContinue,
        onStartEditingName = { isEditingName = true },
        onExitEditingName = { exitNameEditing(returnFocusToRow = true) },
        onClearName = {
            onNameChange("")
            isEditingName = false
            armedEditEscapeDown = false
            keyboardController?.hide()
            pendingReturnToNameRow = true
        },
        onFieldLostFocus = {
            isEditingName = false
            armedEditEscapeDown = false
            keyboardController?.hide()
        },
        onOpenPinFromToggle = {
            pinLaunchFromChangeButton = false
            onOpenPinCreator()
        },
        onOpenPinFromChangeButton = {
            pinLaunchFromChangeButton = true
            onOpenPinCreator()
        },
        onAvatarItemFocused = { req ->
            lastAvatarFocus = req
            onUpdateBackReturnFocus(req)
        },
        onFormItemFocused = { req ->
            lastFormFocus = req
            onUpdateBackReturnFocus(req)
        },
        onPaneFocusChange = { isAvatarPaneFocused = it },
    )
}

@Composable
private fun TvOnboardingProfileSplitContent(
    avatarId: String,
    profileName: String,
    role: ProfileType,
    pinHash: String?,
    isEditingName: Boolean,
    armedEditEscapeDown: Boolean,
    onArmedEditEscapeChange: (Boolean) -> Unit,
    isAvatarPaneFocused: Boolean,
    validationError: String?,
    moodColor: Color,
    isAmoled: Boolean,
    hazeState: HazeState?,
    horizontalMargin: Dp,
    avatarRequesters: List<FocusRequester>,
    focusHandles: TvProfileFocusHandles,
    onAvatarChange: (String) -> Unit,
    onCustomizeViaPhoneQr: (() -> Unit)?,
    onNameChange: (String) -> Unit,
    onRoleChange: (ProfileType) -> Unit,
    onRemovePin: () -> Unit,
    onContinue: () -> Unit,
    onStartEditingName: () -> Unit,
    onExitEditingName: () -> Unit,
    onClearName: () -> Unit,
    onFieldLostFocus: () -> Unit,
    onOpenPinFromToggle: () -> Unit,
    onOpenPinFromChangeButton: () -> Unit,
    onAvatarItemFocused: (FocusRequester) -> Unit,
    onFormItemFocused: (FocusRequester) -> Unit,
    onPaneFocusChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = horizontalMargin)
            .padding(top = 4.dp, bottom = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(24.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        TvOnboardingAvatarPane(
            avatarId = avatarId,
            profileName = profileName,
            role = role,
            hasPin = pinHash != null,
            isActivePane = isAvatarPaneFocused,
            moodColor = moodColor,
            isAmoled = isAmoled,
            hazeState = hazeState,
            avatarRequesters = avatarRequesters,
            qrButtonFocus = focusHandles.qrAvatarBtn,
            headerBackFocus = focusHandles.headerBack,
            lastFormFocus = focusHandles.lastForm,
            onAvatarItemFocused = onAvatarItemFocused,
            onPaneFocusChange = onPaneFocusChange,
            onAvatarChange = onAvatarChange,
            onCustomizeViaPhoneQr = onCustomizeViaPhoneQr,
            modifier = Modifier.weight(0.37f),
        )

        TvOnboardingProfileFormPane(
            profileName = profileName,
            onNameChange = onNameChange,
            isEditingName = isEditingName,
            armedEditEscapeDown = armedEditEscapeDown,
            onArmedEditEscapeChange = onArmedEditEscapeChange,
            onStartEditingName = onStartEditingName,
            onExitEditingName = onExitEditingName,
            onClearName = onClearName,
            onFieldLostFocus = onFieldLostFocus,
            role = role,
            onRoleChange = onRoleChange,
            pinHash = pinHash,
            onOpenPinFromToggle = onOpenPinFromToggle,
            onOpenPinFromChangeButton = onOpenPinFromChangeButton,
            onRemovePin = onRemovePin,
            validationError = validationError,
            onContinue = onContinue,
            isActivePane = !isAvatarPaneFocused,
            moodColor = moodColor,
            isAmoled = isAmoled,
            hazeState = hazeState,
            focusHandles = focusHandles,
            onFormItemFocused = onFormItemFocused,
            modifier = Modifier.weight(0.63f),
        )
    }
}

@Composable
private fun TvOnboardingProfileFocusEffects(
    isActive: Boolean,
    isEditingName: Boolean,
    pendingReturnToNameRow: Boolean,
    validationErrorTick: Int,
    pinDialogDismissTick: Int,
    avatarQrDismissTick: Int,
    pinLaunchFromChangeButton: Boolean,
    hasPin: Boolean,
    focusHandles: TvProfileFocusHandles,
    onClearPendingReturn: () -> Unit,
    onStopEditing: () -> Unit,
    onClearPinLaunchSource: () -> Unit,
) {
    val keyboardController = LocalSoftwareKeyboardController.current

    LaunchedEffect(isActive) {
        if (isActive) {
            withFrameNanos { }
            withFrameNanos { }
            runCatching { focusHandles.nameRow.requestFocus() }
        }
    }

    LaunchedEffect(isEditingName, pendingReturnToNameRow) {
        if (isEditingName) {
            onClearPendingReturn()
            withFrameNanos { }
            runCatching { focusHandles.nameField.requestFocus() }
            keyboardController?.show()
        } else if (pendingReturnToNameRow) {
            withFrameNanos { }
            withFrameNanos { }
            onClearPendingReturn()
            runCatching { focusHandles.nameRow.requestFocus() }
        }
    }

    LaunchedEffect(validationErrorTick) {
        if (validationErrorTick > 0) {
            onStopEditing()
            withFrameNanos { }
            runCatching { focusHandles.nameRow.requestFocus() }
        }
    }

    LaunchedEffect(pinDialogDismissTick) {
        if (pinDialogDismissTick > 0) {
            withFrameNanos { }
            withFrameNanos { }
            val restoreTarget = if (pinLaunchFromChangeButton && hasPin) {
                focusHandles.changePin
            } else {
                focusHandles.pinRow
            }
            onClearPinLaunchSource()
            runCatching { restoreTarget.requestFocus() }
        }
    }

    LaunchedEffect(avatarQrDismissTick) {
        if (avatarQrDismissTick > 0) {
            withFrameNanos { }
            withFrameNanos { }
            runCatching { focusHandles.qrAvatarBtn.requestFocus() }
        }
    }
}

@Composable
private fun TvOnboardingAvatarPane(
    avatarId: String,
    profileName: String,
    role: ProfileType,
    hasPin: Boolean,
    isActivePane: Boolean,
    moodColor: Color,
    isAmoled: Boolean,
    hazeState: HazeState?,
    avatarRequesters: List<FocusRequester>,
    qrButtonFocus: FocusRequester,
    headerBackFocus: FocusRequester?,
    lastFormFocus: FocusRequester,
    onAvatarItemFocused: (FocusRequester) -> Unit,
    onPaneFocusChange: (Boolean) -> Unit,
    onAvatarChange: (String) -> Unit,
    onCustomizeViaPhoneQr: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val reduceMotion = LocalReduceMotion.current
    val rows = remember { defaultAvatarPresets.take(8).chunked(4) }
    val paneAlpha by animateFloatAsState(
        targetValue = if (isActivePane) 1f else 0.78f,
        animationSpec = if (reduceMotion) snap() else tween(180),
        label = "tvAvatarPaneAlpha",
    )
    val borderWidth = if (isActivePane) 1.dp else HairlineWidth
    val borderColor = Color.White.copy(alpha = if (isActivePane) 0.24f else 0.10f)

    Column(
        modifier = modifier
            .heroMoodGlassSurface(
                shape = OnboardingStageShape,
                moodColor = moodColor,
                isAmoled = isAmoled,
                hazeState = hazeState,
                solidAlpha = 0.88f,
            )
            .graphicsLayer { alpha = paneAlpha }
            .border(borderWidth, borderColor, OnboardingStageShape)
            .onFocusChanged { onPaneFocusChange(it.hasFocus) }
            .focusGroup()
            .padding(horizontal = 18.dp, vertical = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "Avatar",
                style = AppTypography.labelLarge.copy(
                    fontWeight = FontWeight.Medium,
                    fontSize = 16.sp,
                    color = Color.White.copy(alpha = 0.78f),
                ),
            )
            Text(
                text = if (isActivePane) "Active" else "Choose",
                style = AppTypography.labelMedium.copy(
                    fontWeight = FontWeight.Medium,
                    fontSize = 16.sp,
                    color = Color.White.copy(alpha = if (isActivePane) 0.90f else 0.48f),
                ),
            )
        }

        TvOnboardingAvatarIdentitySummary(
            avatarId = avatarId,
            profileName = profileName,
            role = role,
            hasPin = hasPin,
        )

        HorizontalDivider(thickness = HairlineWidth, color = OnboardingHairline)

        TvOnboardingAvatarPresetGrid(
            rows = rows,
            selectedAvatarId = avatarId,
            avatarRequesters = avatarRequesters,
            qrButtonFocus = if (onCustomizeViaPhoneQr != null) qrButtonFocus else null,
            headerBackFocus = headerBackFocus,
            lastFormFocus = lastFormFocus,
            onAvatarItemFocused = onAvatarItemFocused,
            onAvatarChange = onAvatarChange,
        )

        if (onCustomizeViaPhoneQr != null) {
            OnboardingTvWhitePillButton(
                text = "Customize via Phone QR",
                icon = LucideIcons.QrCode,
                isSecondary = true,
                onClick = onCustomizeViaPhoneQr,
                modifier = Modifier
                    .fillMaxWidth()
                    .focusRequester(qrButtonFocus)
                    .onFocusChanged { if (it.isFocused) onAvatarItemFocused(qrButtonFocus) }
                    .focusProperties {
                        up = avatarRequesters[4]
                        left = FocusRequester.Cancel
                        right = lastFormFocus
                        down = FocusRequester.Cancel
                    },
            )
        }
    }
}

@Composable
private fun TvOnboardingAvatarIdentitySummary(
    avatarId: String,
    profileName: String,
    role: ProfileType,
    hasPin: Boolean,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        ProfileAvatarImage(
            avatarId = avatarId,
            size = 64.dp,
            modifier = Modifier
                .clip(CircleShape)
                .border(1.dp, Color.White.copy(alpha = 0.24f), CircleShape),
        )
        Text(
            text = profileName.trim().ifBlank { "Living Room" },
            style = TextStyle(
                fontFamily = AppFontFamily,
                fontWeight = FontWeight.Medium,
                fontSize = 18.sp,
                color = if (profileName.isBlank()) Color.White.copy(alpha = 0.56f) else Color.White,
            ),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TvOnboardingIdentityChip(text = role.displayName)
            if (hasPin) {
                TvOnboardingIdentityChip(text = "PIN", showLock = true)
            }
        }
    }
}

@Composable
private fun TvOnboardingIdentityChip(
    text: String,
    showLock: Boolean = false,
) {
    val chipShape = RoundedCornerShape(8.dp)
    Row(
        modifier = Modifier
            .clip(chipShape)
            .background(Color.White.copy(alpha = 0.10f))
            .border(HairlineWidth, Color.White.copy(alpha = 0.18f), chipShape)
            .padding(horizontal = 10.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        if (showLock) {
            Icon(
                imageVector = LucideIcons.Lock,
                contentDescription = null,
                tint = Color.White.copy(alpha = 0.84f),
                modifier = Modifier.size(13.dp),
            )
        }
        Text(
            text = text,
            style = AppTypography.labelMedium.copy(
                fontWeight = FontWeight.Medium,
                fontSize = 16.sp,
                color = Color.White.copy(alpha = 0.88f),
            ),
        )
    }
}

@Composable
private fun TvOnboardingAvatarPresetGrid(
    rows: List<List<ProfileAvatarPreset>>,
    selectedAvatarId: String,
    avatarRequesters: List<FocusRequester>,
    qrButtonFocus: FocusRequester?,
    headerBackFocus: FocusRequester?,
    lastFormFocus: FocusRequester,
    onAvatarItemFocused: (FocusRequester) -> Unit,
    onAvatarChange: (String) -> Unit,
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        rows.forEachIndexed { rowIndex, rowPresets ->
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                rowPresets.forEachIndexed { colIndex, preset ->
                    val flatIndex = rowIndex * 4 + colIndex
                    val requester = avatarRequesters[flatIndex]
                    val isSelected = selectedAvatarId == preset.id
                    var focused by remember { mutableStateOf(false) }

                    Box(
                        modifier = Modifier
                            .defaultMinSize(minWidth = Dimens.minTouchTarget, minHeight = Dimens.minTouchTarget)
                            .size(48.dp)
                            .focusRequester(requester)
                            .focusProperties {
                                if (rowIndex == 0 && headerBackFocus != null) up = headerBackFocus
                                if (colIndex == 0) left = FocusRequester.Cancel
                                if (colIndex == rowPresets.lastIndex) right = lastFormFocus
                                if (rowIndex == rows.lastIndex) {
                                    down = qrButtonFocus ?: FocusRequester.Cancel
                                }
                            }
                            .clip(CircleShape)
                            .border(
                                width = if (focused) 2.5.dp else if (isSelected) 1.5.dp else 0.dp,
                                color = if (focused) Color.White else if (isSelected) Color.White.copy(alpha = 0.62f) else Color.Transparent,
                                shape = CircleShape,
                            )
                            .tvClickable(
                                shape = CircleShape,
                                focusedScale = 1.08f,
                                pressScale = EuthopiarMotionTokens.KeyPressRecoilScale,
                                unfocusedBorderWidth = 0.dp,
                                unfocusedBorderColor = Color.Transparent,
                                focusedBorderWidth = 0.dp,
                                focusedElevation = 0.dp,
                                onFocusChange = { isNowFocused ->
                                    focused = isNowFocused
                                    if (isNowFocused) onAvatarItemFocused(requester)
                                },
                                onClickLabel = preset.label,
                                onClick = { onAvatarChange(preset.id) },
                            )
                            .padding(3.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        ProfileAvatarImage(
                            avatarId = preset.id,
                            size = 40.dp,
                            modifier = Modifier.clip(CircleShape),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TvOnboardingProfileFormPane(
    profileName: String,
    onNameChange: (String) -> Unit,
    isEditingName: Boolean,
    armedEditEscapeDown: Boolean,
    onArmedEditEscapeChange: (Boolean) -> Unit,
    onStartEditingName: () -> Unit,
    onExitEditingName: () -> Unit,
    onClearName: () -> Unit,
    onFieldLostFocus: () -> Unit,
    role: ProfileType,
    onRoleChange: (ProfileType) -> Unit,
    pinHash: String?,
    onOpenPinFromToggle: () -> Unit,
    onOpenPinFromChangeButton: () -> Unit,
    onRemovePin: () -> Unit,
    validationError: String?,
    onContinue: () -> Unit,
    isActivePane: Boolean,
    moodColor: Color,
    isAmoled: Boolean,
    hazeState: HazeState?,
    focusHandles: TvProfileFocusHandles,
    onFormItemFocused: (FocusRequester) -> Unit,
    modifier: Modifier = Modifier,
) {
    val reduceMotion = LocalReduceMotion.current
    val paneAlpha by animateFloatAsState(
        targetValue = if (isActivePane) 1f else 0.80f,
        animationSpec = if (reduceMotion) snap() else tween(180),
        label = "tvFormPaneAlpha",
    )
    val borderWidth = if (isActivePane) 1.dp else HairlineWidth
    val borderColor = Color.White.copy(alpha = if (isActivePane) 0.24f else 0.10f)
    val hasPin = pinHash != null

    Column(
        modifier = modifier
            .heroMoodGlassSurface(
                shape = OnboardingStageShape,
                moodColor = moodColor,
                isAmoled = isAmoled,
                hazeState = hazeState,
                solidAlpha = 0.90f,
            )
            .graphicsLayer { alpha = paneAlpha }
            .border(borderWidth, borderColor, OnboardingStageShape)
            .focusGroup()
            .padding(horizontal = 24.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        TvOnboardingFormHeader()
        HorizontalDivider(thickness = HairlineWidth, color = OnboardingHairline)
        TvOnboardingNameRow(
            profileName = profileName,
            onNameChange = onNameChange,
            isEditingName = isEditingName,
            armedEditEscapeDown = armedEditEscapeDown,
            onArmedEditEscapeChange = onArmedEditEscapeChange,
            validationError = validationError,
            focusHandles = focusHandles,
            onStartEditing = onStartEditingName,
            onExitEditing = onExitEditingName,
            onClearName = onClearName,
            onFieldLostFocus = onFieldLostFocus,
            onRowFocused = { onFormItemFocused(focusHandles.nameRow) },
        )
        HorizontalDivider(thickness = HairlineWidth, color = OnboardingHairline)
        TvOnboardingRoleSection(
            role = role,
            onRoleChange = onRoleChange,
            focusHandles = focusHandles,
            onRoleFocused = onFormItemFocused,
        )
        HorizontalDivider(thickness = HairlineWidth, color = OnboardingHairline)
        TvOnboardingPinRow(
            checked = hasPin,
            onCheckedChange = { enabled -> if (enabled) onOpenPinFromToggle() else onRemovePin() },
            leftFocus = focusHandles.lastAvatar,
            upFocus = focusHandles.role,
            downFocus = if (hasPin) focusHandles.changePin else focusHandles.continueBtn,
            onFocused = { onFormItemFocused(focusHandles.pinRow) },
            modifier = Modifier.focusRequester(focusHandles.pinRow),
        )
        HorizontalDivider(thickness = HairlineWidth, color = OnboardingHairline)
        TvOnboardingFormFooter(
            hasPin = hasPin,
            focusHandles = focusHandles,
            onOpenPinCreator = onOpenPinFromChangeButton,
            onContinue = onContinue,
            onButtonFocused = onFormItemFocused,
        )
    }
}

@Composable
private fun TvOnboardingFormHeader() {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = "Your profile.",
            style = TextStyle(
                fontFamily = AppFontFamily,
                fontWeight = FontWeight.Medium,
                fontSize = 26.sp,
                letterSpacing = (-0.4).sp,
                color = Color.White,
            ),
            modifier = Modifier.semantics { heading() },
        )
        Text(
            text = "Pick an avatar and a name for your personal watchlists.",
            style = AppTypography.bodyMedium.copy(
                fontWeight = FontWeight.Normal,
                fontSize = 16.sp,
                color = Color.White.copy(alpha = 0.64f),
            ),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun TvOnboardingRoleSection(
    role: ProfileType,
    onRoleChange: (ProfileType) -> Unit,
    focusHandles: TvProfileFocusHandles,
    onRoleFocused: (FocusRequester) -> Unit,
) {
    val roleOptions = remember { ProfileType.entries.map { it to it.displayName } }
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "Profile role",
                style = AppTypography.labelLarge.copy(
                    fontWeight = FontWeight.Medium,
                    fontSize = 16.sp,
                    color = Color.White.copy(alpha = 0.90f),
                ),
            )
            Text(
                text = role.description,
                style = AppTypography.bodySmall.copy(
                    fontWeight = FontWeight.Normal,
                    fontSize = 16.sp,
                    color = Color.White.copy(alpha = 0.58f),
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(start = 12.dp),
            )
        }
        OnboardingTvSegmentedControl(
            options = roleOptions,
            selected = role,
            onSelect = onRoleChange,
            firstItemFocusRequester = focusHandles.role,
            focusSelectedItem = true,
            leftFocus = focusHandles.lastAvatar,
            upFocus = focusHandles.nameRow,
            downFocus = focusHandles.pinRow,
            blockRightEdge = true,
            onItemFocused = onRoleFocused,
        )
    }
}

@Composable
private fun TvOnboardingFormFooter(
    hasPin: Boolean,
    focusHandles: TvProfileFocusHandles,
    onOpenPinCreator: () -> Unit,
    onContinue: () -> Unit,
    onButtonFocused: (FocusRequester) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 2.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.End),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (hasPin) {
            OnboardingTvWhitePillButton(
                text = "Change PIN",
                onClick = onOpenPinCreator,
                isSecondary = true,
                modifier = Modifier
                    .focusRequester(focusHandles.changePin)
                    .onFocusChanged { if (it.isFocused) onButtonFocused(focusHandles.changePin) }
                    .focusProperties {
                        up = focusHandles.pinRow
                        left = focusHandles.lastAvatar
                        right = focusHandles.continueBtn
                        down = FocusRequester.Cancel
                    },
            )
        }
        OnboardingTvWhitePillButton(
            text = "Continue",
            onClick = onContinue,
            modifier = Modifier
                .widthIn(min = 192.dp)
                .focusRequester(focusHandles.continueBtn)
                .onFocusChanged { if (it.isFocused) onButtonFocused(focusHandles.continueBtn) }
                .focusProperties {
                    up = focusHandles.pinRow
                    left = if (hasPin) focusHandles.changePin else focusHandles.lastAvatar
                    right = FocusRequester.Cancel
                    down = FocusRequester.Cancel
                },
        )
    }
}

@Composable
private fun TvOnboardingNameRow(
    profileName: String,
    onNameChange: (String) -> Unit,
    isEditingName: Boolean,
    armedEditEscapeDown: Boolean,
    onArmedEditEscapeChange: (Boolean) -> Unit,
    validationError: String?,
    focusHandles: TvProfileFocusHandles,
    onStartEditing: () -> Unit,
    onExitEditing: () -> Unit,
    onClearName: () -> Unit,
    onFieldLostFocus: () -> Unit,
    onRowFocused: () -> Unit,
) {
    val clearFocus = remember { FocusRequester() }
    var isRowFocused by remember { mutableStateOf(false) }
    val isHovered = isRowFocused && !isEditingName
    val rowBg = when {
        isHovered -> Color.White
        isEditingName -> Color.White.copy(alpha = 0.11f)
        else -> Color.Transparent
    }
    val titleColor = if (isHovered) OnboardingFocusInk else Color.White
    TvOnboardingNameInputEffect(
        isActive = isEditingName || isRowFocused,
        isEditingName = isEditingName,
        onNameChange = onNameChange,
        onExitEditing = onExitEditing,
    )
    val subtitleColor = when {
        isHovered -> OnboardingFocusInk.copy(alpha = 0.68f)
        validationError != null -> Color.White
        else -> Color.White.copy(alpha = 0.56f)
    }
    val valueColor = if (isHovered) OnboardingFocusInk else Color.White
    val placeholderColor = if (isHovered) OnboardingFocusInk.copy(alpha = 0.50f) else Color.White.copy(alpha = 0.44f)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .clip(OnboardingControlShape)
            .background(rowBg)
            .then(
                if (isEditingName) Modifier.border(1.dp, Color.White.copy(alpha = 0.42f), OnboardingControlShape)
                else Modifier
            )
            .padding(horizontal = 12.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Box(modifier = Modifier.weight(1f)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                TvOnboardingNameRowLabels(
                    profileNameLength = profileName.length,
                    validationError = validationError,
                    isHovered = isHovered,
                    titleColor = titleColor,
                    subtitleColor = subtitleColor,
                    modifier = Modifier.weight(0.48f),
                )

                TvOnboardingInlineNameField(
                    profileName = profileName,
                    isEditingName = isEditingName,
                    armedEditEscapeDown = armedEditEscapeDown,
                    onArmedEditEscapeChange = onArmedEditEscapeChange,
                    valueColor = valueColor,
                    placeholderColor = placeholderColor,
                    isHovered = isHovered,
                    nameFieldFocus = focusHandles.nameField,
                    onNameChange = onNameChange,
                    onExitEditing = onExitEditing,
                    onFieldLostFocus = onFieldLostFocus,
                    modifier = Modifier.weight(0.52f),
                )
            }

            if (!isEditingName) {
                TvOnboardingNameClickOverlay(
                    hasText = profileName.isNotEmpty(),
                    focusHandles = focusHandles,
                    clearFocus = clearFocus,
                    onFocusChange = { focused ->
                        isRowFocused = focused
                        if (focused) onRowFocused()
                    },
                    onClick = onStartEditing,
                    modifier = Modifier.matchParentSize(),
                )
            }
        }

        if (profileName.isNotEmpty()) {
            TvOnboardingClearNameButton(
                isRowHovered = isHovered,
                clearFocus = clearFocus,
                leftFocus = focusHandles.nameRow,
                upFocus = focusHandles.headerBack,
                downFocus = focusHandles.role,
                onClear = onClearName,
            )
        }
    }
}

@Composable
private fun TvOnboardingNameInputEffect(
    isActive: Boolean,
    isEditingName: Boolean,
    onNameChange: (String) -> Unit,
    onExitEditing: () -> Unit,
) {
    DisposableEffect(isActive, isEditingName) {
        if (isActive) {
            val token = TvEcosystemBridge.registerInputTarget(
                hint = "Enter profile name"
            ) { incoming ->
                onNameChange(incoming.take(20))
                if (isEditingName) onExitEditing()
            }
            onDispose { TvEcosystemBridge.unregisterInputTarget(token) }
        } else {
            onDispose { }
        }
    }
}

@Composable
private fun TvOnboardingNameClickOverlay(
    hasText: Boolean,
    focusHandles: TvProfileFocusHandles,
    clearFocus: FocusRequester,
    onFocusChange: (Boolean) -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .defaultMinSize(minHeight = Dimens.minTouchTarget)
            .focusRequester(focusHandles.nameRow)
            .focusProperties {
                if (focusHandles.headerBack != null) up = focusHandles.headerBack
                down = focusHandles.role
                left = focusHandles.lastAvatar
                right = if (hasText) clearFocus else FocusRequester.Cancel
            }
            .semantics { contentDescription = "Edit profile name" }
            .tvClickable(
                shape = OnboardingControlShape,
                focusedScale = 1.0f,
                pressScale = EuthopiarMotionTokens.KeyPressRecoilScale,
                unfocusedBorderWidth = 0.dp,
                unfocusedBorderColor = Color.Transparent,
                focusedBorderWidth = 0.dp,
                focusedElevation = 0.dp,
                onFocusChange = onFocusChange,
                onClickLabel = "Edit profile name",
                onClick = onClick,
            ),
    )
}

@Composable
private fun TvOnboardingNameRowLabels(
    profileNameLength: Int,
    validationError: String?,
    isHovered: Boolean,
    titleColor: Color,
    subtitleColor: Color,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = "Profile name",
            style = AppTypography.labelLarge.copy(
                fontWeight = if (isHovered) FontWeight.SemiBold else FontWeight.Medium,
                fontSize = 16.sp,
                color = titleColor,
            ),
        )
        Text(
            text = validationError ?: "$profileNameLength/20 characters",
            style = AppTypography.bodySmall.copy(
                fontWeight = if (validationError != null) FontWeight.Medium else FontWeight.Normal,
                fontSize = 16.sp,
                fontFeatureSettings = "tnum",
                color = subtitleColor,
            ),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun TvOnboardingInlineNameField(
    profileName: String,
    isEditingName: Boolean,
    armedEditEscapeDown: Boolean,
    onArmedEditEscapeChange: (Boolean) -> Unit,
    valueColor: Color,
    placeholderColor: Color,
    isHovered: Boolean,
    nameFieldFocus: FocusRequester,
    onNameChange: (String) -> Unit,
    onExitEditing: () -> Unit,
    onFieldLostFocus: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BasicTextField(
        value = profileName,
        onValueChange = { if (it.length <= 20) onNameChange(it) },
        singleLine = true,
        textStyle = TextStyle(
            fontFamily = AppFontFamily,
            fontWeight = if (isHovered || isEditingName) FontWeight.SemiBold else FontWeight.Medium,
            fontSize = 16.sp,
            color = valueColor,
        ),
        cursorBrush = SolidColor(valueColor),
        keyboardOptions = KeyboardOptions(
            capitalization = KeyboardCapitalization.Words,
            imeAction = ImeAction.Done,
        ),
        keyboardActions = KeyboardActions(onDone = { onExitEditing() }),
        modifier = modifier
            .focusRequester(nameFieldFocus)
            .focusProperties { canFocus = isEditingName }
            .onFocusChanged { focusState ->
                if (!focusState.isFocused && isEditingName) onFieldLostFocus()
            }
            .onPreviewKeyEvent { event ->
                if (isEditingName && (event.key == Key.Escape || event.key == Key.Back)) {
                    when (event.type) {
                        KeyEventType.KeyDown -> {
                            if (event.nativeKeyEvent.repeatCount == 0) {
                                onArmedEditEscapeChange(true)
                            }
                            true
                        }
                        KeyEventType.KeyUp -> {
                            if (armedEditEscapeDown) {
                                onArmedEditEscapeChange(false)
                                if (!event.nativeKeyEvent.isCanceled) {
                                    onExitEditing()
                                }
                            }
                            true
                        }
                        else -> true
                    }
                } else {
                    false
                }
            },
        decorationBox = { innerTextField ->
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(
                        if (isHovered) OnboardingFocusInk.copy(alpha = 0.08f)
                        else Color.White.copy(alpha = 0.06f)
                    )
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                contentAlignment = Alignment.CenterStart,
            ) {
                if (profileName.isEmpty()) {
                    Text(
                        text = "Living Room",
                        style = TextStyle(
                            fontFamily = AppFontFamily,
                            fontWeight = FontWeight.Normal,
                            fontSize = 16.sp,
                            color = placeholderColor,
                        ),
                    )
                }
                innerTextField()
            }
        },
    )
}

@Composable
private fun TvOnboardingClearNameButton(
    isRowHovered: Boolean,
    clearFocus: FocusRequester,
    leftFocus: FocusRequester,
    upFocus: FocusRequester?,
    downFocus: FocusRequester,
    onClear: () -> Unit,
) {
    var clearFocused by remember { mutableStateOf(false) }
    val bg = when {
        clearFocused -> Color.White
        isRowHovered -> OnboardingFocusInk.copy(alpha = 0.14f)
        else -> Color.White.copy(alpha = 0.10f)
    }
    val fg = when {
        clearFocused -> OnboardingFocusInk
        isRowHovered -> OnboardingFocusInk
        else -> Color.White
    }

    Box(
        modifier = Modifier
            .defaultMinSize(minWidth = Dimens.minTouchTarget, minHeight = Dimens.minTouchTarget)
            .size(Dimens.minTouchTarget)
            .focusRequester(clearFocus)
            .focusProperties {
                left = leftFocus
                if (upFocus != null) up = upFocus
                down = downFocus
                right = FocusRequester.Cancel
            }
            .tvClickable(
                shape = CircleShape,
                focusedScale = EuthopiarMotionTokens.ControlFocusScale,
                pressScale = EuthopiarMotionTokens.KeyPressRecoilScale,
                unfocusedBorderWidth = 0.dp,
                unfocusedBorderColor = Color.Transparent,
                focusedBorderWidth = 0.dp,
                focusedElevation = 0.dp,
                onFocusChange = { clearFocused = it },
                onClickLabel = "Clear name",
                onClick = onClear,
            )
            .clip(CircleShape)
            .background(bg),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = LucideIcons.Close,
            contentDescription = "Clear name",
            tint = fg,
            modifier = Modifier.size(18.dp),
        )
    }
}

@Composable
private fun TvOnboardingPinRow(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    leftFocus: FocusRequester,
    upFocus: FocusRequester,
    downFocus: FocusRequester,
    onFocused: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val reduceMotion = LocalReduceMotion.current
    var isFocused by remember { mutableStateOf(false) }
    val bg = if (isFocused) Color.White else Color.Transparent
    val fg = if (isFocused) OnboardingFocusInk else Color.White
    val subFg = if (isFocused) OnboardingFocusInk.copy(alpha = 0.68f) else Color.White.copy(alpha = 0.56f)
    val trackColor by animateColorAsState(
        targetValue = when {
            isFocused && checked -> OnboardingFocusInk
            isFocused -> OnboardingFocusInk.copy(alpha = 0.22f)
            checked -> Color.White.copy(alpha = 0.34f)
            else -> Color.White.copy(alpha = 0.14f)
        },
        animationSpec = if (reduceMotion) snap() else tween(160),
        label = "tvPinToggleTrack",
    )
    val knobColor = when {
        isFocused && checked -> Color.White
        isFocused -> OnboardingFocusInk.copy(alpha = 0.72f)
        checked -> Color.White
        else -> Color.White.copy(alpha = 0.65f)
    }
    val knobOffsetX by animateDpAsState(
        targetValue = if (checked) 20.dp else 0.dp,
        animationSpec = if (reduceMotion) snap() else EuthopiarMotionTokens.SpringToggleKnob,
        label = "tvPinToggleKnobX",
    )

    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .focusProperties {
                up = upFocus
                down = downFocus
                left = leftFocus
                right = FocusRequester.Cancel
            }
            .tvToggleable(
                value = checked,
                onValueChange = onCheckedChange,
                shape = OnboardingControlShape,
                focusedScale = 1.015f,
                pressScale = EuthopiarMotionTokens.KeyPressRecoilScale,
                unfocusedBorderWidth = 0.dp,
                unfocusedBorderColor = Color.Transparent,
                focusedBorderWidth = 0.dp,
                focusedElevation = 0.dp,
                onFocusChange = { focused ->
                    isFocused = focused
                    if (focused) onFocused()
                },
            )
            .clip(OnboardingControlShape)
            .background(bg)
            .padding(horizontal = 12.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = "PIN lock",
                style = AppTypography.labelLarge.copy(
                    fontWeight = if (isFocused) FontWeight.SemiBold else FontWeight.Medium,
                    fontSize = 16.sp,
                    color = fg,
                ),
            )
            Text(
                text = if (checked) "4-digit PIN active" else "Protect switching with a 4-digit PIN",
                style = AppTypography.bodySmall.copy(
                    fontWeight = FontWeight.Normal,
                    fontSize = 16.sp,
                    color = subFg,
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        Box(
            modifier = Modifier
                .size(width = 44.dp, height = 24.dp)
                .clip(CircleShape)
                .background(trackColor)
                .padding(3.dp),
            contentAlignment = Alignment.CenterStart,
        ) {
            Box(
                modifier = Modifier
                    .graphicsLayer { translationX = knobOffsetX.toPx() }
                    .size(18.dp)
                    .clip(CircleShape)
                    .background(knobColor),
            )
        }
    }
}

private data class TvCustomizeFocusHandles(
    val appearanceEntry: FocusRequester,
    val scaleEntry: FocusRequester,
    val categoryEntry: FocusRequester,
    val regionGridEntry: FocusRequester,
    val enterButton: FocusRequester,
    val headerBack: FocusRequester?,
    val lastTopControl: FocusRequester,
    val lastRegion: FocusRequester?,
)

/**
 * TV Stage 3: Split Customization Studio with Live 16:9 TV Preview & Frosted Controls Stage.
 */
@Composable
fun OnboardingTvCustomizeStage(
    selectedRegionPreset: ContentRegionPreset,
    onRegionSelect: (ContentRegionPreset) -> Unit,
    selectedCardScale: CardScaleMode,
    onCardScaleSelect: (CardScaleMode) -> Unit,
    isAmoled: Boolean,
    onAmoledChange: (Boolean) -> Unit,
    previewPosters: List<ShowcasePosterItem>,
    profileAvatarId: String = "avatar_1",
    isSubmitting: Boolean = false,
    isActive: Boolean = true,
    onFinish: () -> Unit,
    horizontalMargin: Dp,
    regionCodeResolver: (ContentRegionPreset) -> String,
    entryFocusRequester: FocusRequester = remember { FocusRequester() },
    headerBackFocus: FocusRequester? = null,
    onUpdateBackReturnFocus: (FocusRequester) -> Unit = {},
) {
    val moodColor = rememberHeroMoodGlassColor(label = "tvOnboardingCustomizeMood")
    var selectedCategory by remember { mutableStateOf("Popular") }

    LaunchedEffect(isActive) {
        if (isActive) {
            withFrameNanos { }
            withFrameNanos { }
            runCatching { entryFocusRequester.requestFocus() }
        }
    }

    val displayedPresets = remember(selectedCategory) {
        when (selectedCategory) {
            "Popular" -> listOf(
                ContentRegionPreset.GLOBAL,
                ContentRegionPreset.INDIA_ALL,
                ContentRegionPreset.UNITED_STATES,
                ContentRegionPreset.UNITED_KINGDOM,
                ContentRegionPreset.SOUTH_KOREA,
                ContentRegionPreset.JAPAN,
            )
            "India" -> ContentRegionPreset.entries.filter { it.isIndianRegion }
            "World" -> listOf(
                ContentRegionPreset.GLOBAL,
                ContentRegionPreset.UNITED_STATES,
                ContentRegionPreset.UNITED_KINGDOM,
                ContentRegionPreset.SOUTH_KOREA,
                ContentRegionPreset.JAPAN,
            )
            else -> ContentRegionPreset.entries.toList()
        }
    }

    Row(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = horizontalMargin)
            .padding(top = 4.dp, bottom = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(26.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        TvCustomizePreviewColumn(
            selectedRegionPreset = selectedRegionPreset,
            selectedCardScale = selectedCardScale,
            isAmoled = isAmoled,
            previewPosters = previewPosters,
            profileAvatarId = profileAvatarId,
            regionCodeResolver = regionCodeResolver,
            modifier = Modifier.weight(0.43f),
        )

        TvCustomizeControlsStage(
            selectedRegionPreset = selectedRegionPreset,
            onRegionSelect = onRegionSelect,
            selectedCategory = selectedCategory,
            onCategorySelect = { selectedCategory = it },
            displayedPresets = displayedPresets,
            selectedCardScale = selectedCardScale,
            onCardScaleSelect = onCardScaleSelect,
            isAmoled = isAmoled,
            onAmoledChange = onAmoledChange,
            isSubmitting = isSubmitting,
            onFinish = onFinish,
            moodColor = moodColor,
            entryFocusRequester = entryFocusRequester,
            headerBackFocus = headerBackFocus,
            onUpdateBackReturnFocus = onUpdateBackReturnFocus,
            regionCodeResolver = regionCodeResolver,
            modifier = Modifier.weight(0.57f),
        )
    }
}

@Composable
private fun TvCustomizePreviewColumn(
    selectedRegionPreset: ContentRegionPreset,
    selectedCardScale: CardScaleMode,
    isAmoled: Boolean,
    previewPosters: List<ShowcasePosterItem>,
    profileAvatarId: String,
    regionCodeResolver: (ContentRegionPreset) -> String,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.Center,
    ) {
        OnboardingTvLivePreviewCard(
            selectedRegionPreset = selectedRegionPreset,
            cardScaleMode = selectedCardScale,
            isAmoled = isAmoled,
            previewPosters = previewPosters,
            profileAvatarId = profileAvatarId,
            regionCodeResolver = regionCodeResolver,
        )
        Spacer(modifier = Modifier.height(14.dp))
        Text(
            text = "Make it yours.",
            style = TextStyle(
                fontFamily = AppFontFamily,
                fontWeight = FontWeight.Medium,
                fontSize = 28.sp,
                letterSpacing = (-0.5).sp,
                color = Color.White,
            ),
            modifier = Modifier.semantics { heading() },
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = "Change appearance, poster density, or regional catalog anytime in Settings.",
            style = AppTypography.bodyMedium.copy(
                fontWeight = FontWeight.Normal,
                fontSize = 16.sp,
                lineHeight = 22.sp,
                color = Color.White.copy(alpha = 0.66f),
            ),
        )
    }
}

@Composable
private fun TvCustomizeControlsStage(
    selectedRegionPreset: ContentRegionPreset,
    onRegionSelect: (ContentRegionPreset) -> Unit,
    selectedCategory: String,
    onCategorySelect: (String) -> Unit,
    displayedPresets: List<ContentRegionPreset>,
    selectedCardScale: CardScaleMode,
    onCardScaleSelect: (CardScaleMode) -> Unit,
    isAmoled: Boolean,
    onAmoledChange: (Boolean) -> Unit,
    isSubmitting: Boolean,
    onFinish: () -> Unit,
    moodColor: Color,
    entryFocusRequester: FocusRequester,
    headerBackFocus: FocusRequester?,
    onUpdateBackReturnFocus: (FocusRequester) -> Unit,
    regionCodeResolver: (ContentRegionPreset) -> String,
    modifier: Modifier = Modifier,
) {
    val categoryOptions = remember { listOf("Popular", "India", "World", "All").map { it to it } }
    var lastTopControlFocus by remember { mutableStateOf(entryFocusRequester) }
    var lastRegionFocus by remember(selectedCategory) { mutableStateOf<FocusRequester?>(null) }

    val focusHandles = TvCustomizeFocusHandles(
        appearanceEntry = entryFocusRequester,
        scaleEntry = remember { FocusRequester() },
        categoryEntry = remember { FocusRequester() },
        regionGridEntry = remember { FocusRequester() },
        enterButton = remember { FocusRequester() },
        headerBack = headerBackFocus,
        lastTopControl = lastTopControlFocus,
        lastRegion = lastRegionFocus,
    )

    Column(
        modifier = modifier
            .heroMoodGlassSurface(
                shape = OnboardingStageShape,
                moodColor = moodColor,
                isAmoled = isAmoled,
                solidAlpha = 0.90f,
            )
            .border(1.dp, Color.White.copy(alpha = 0.22f), OnboardingStageShape)
            .focusGroup()
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        TvCustomizeTopControlsRow(
            isAmoled = isAmoled,
            onAmoledChange = onAmoledChange,
            selectedCardScale = selectedCardScale,
            onCardScaleSelect = onCardScaleSelect,
            focusHandles = focusHandles,
            onTopControlFocused = { req ->
                lastTopControlFocus = req
                onUpdateBackReturnFocus(req)
            },
        )
        HorizontalDivider(thickness = HairlineWidth, color = OnboardingHairline)
        TvCustomizeRegionHeader(
            selectedRegionPreset = selectedRegionPreset,
            regionCodeResolver = regionCodeResolver,
        )
        OnboardingTvSegmentedControl(
            options = categoryOptions,
            selected = selectedCategory,
            onSelect = onCategorySelect,
            firstItemFocusRequester = focusHandles.categoryEntry,
            focusSelectedItem = true,
            upFocus = focusHandles.scaleEntry,
            downFocus = focusHandles.lastRegion ?: focusHandles.regionGridEntry,
            blockLeftEdge = true,
            blockRightEdge = true,
            role = Role.Tab,
        )
        TvCustomizeRegionGrid(
            selectedCategory = selectedCategory,
            presets = displayedPresets,
            selectedPreset = selectedRegionPreset,
            regionCodeResolver = regionCodeResolver,
            focusHandles = focusHandles,
            onRegionCellFocused = { lastRegionFocus = it },
            onRegionSelect = onRegionSelect,
        )
        HorizontalDivider(thickness = HairlineWidth, color = OnboardingHairline)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End,
        ) {
            OnboardingTvWhitePillButton(
                text = if (com.euthopiar.ui.navigation.NavChrome.desktopChrome) "Enter Lumi" else "Enter Euthopiar",
                onClick = onFinish,
                isLoading = isSubmitting,
                modifier = Modifier
                    .widthIn(min = 216.dp)
                    .focusRequester(focusHandles.enterButton)
                    .focusProperties {
                        up = focusHandles.lastRegion ?: focusHandles.regionGridEntry
                        left = FocusRequester.Cancel
                        right = FocusRequester.Cancel
                        down = FocusRequester.Cancel
                    },
            )
        }
    }
}

@Composable
private fun TvCustomizeTopControlsRow(
    isAmoled: Boolean,
    onAmoledChange: (Boolean) -> Unit,
    selectedCardScale: CardScaleMode,
    onCardScaleSelect: (CardScaleMode) -> Unit,
    focusHandles: TvCustomizeFocusHandles,
    onTopControlFocused: (FocusRequester) -> Unit,
) {
    val scaleOptions = remember {
        listOf(
            CardScaleMode.COMPACT to "Compact",
            CardScaleMode.BALANCED to "Balanced",
            CardScaleMode.FLAGSHIP to "Large",
        )
    }
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = "Display theme",
                style = AppTypography.labelLarge.copy(
                    fontWeight = FontWeight.Medium,
                    fontSize = 16.sp,
                    color = Color.White.copy(alpha = 0.84f),
                ),
            )
            OnboardingTvSegmentedControl(
                options = listOf(true to "OLED Pure Black", false to "Ambient Dark"),
                selected = isAmoled,
                onSelect = onAmoledChange,
                firstItemFocusRequester = focusHandles.appearanceEntry,
                focusSelectedItem = true,
                upFocus = focusHandles.headerBack,
                downFocus = focusHandles.scaleEntry,
                blockLeftEdge = true,
                blockRightEdge = true,
                onItemFocused = onTopControlFocused,
            )
        }
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = "Poster scale",
                style = AppTypography.labelLarge.copy(
                    fontWeight = FontWeight.Medium,
                    fontSize = 16.sp,
                    color = Color.White.copy(alpha = 0.84f),
                ),
            )
            OnboardingTvSegmentedControl(
                options = scaleOptions,
                selected = selectedCardScale,
                onSelect = onCardScaleSelect,
                firstItemFocusRequester = focusHandles.scaleEntry,
                focusSelectedItem = true,
                upFocus = focusHandles.appearanceEntry,
                downFocus = focusHandles.categoryEntry,
                blockLeftEdge = true,
                blockRightEdge = true,
                onItemFocused = onTopControlFocused,
            )
        }
    }
}

@Composable
private fun TvCustomizeRegionHeader(
    selectedRegionPreset: ContentRegionPreset,
    regionCodeResolver: (ContentRegionPreset) -> String,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = "Content region",
            style = AppTypography.labelLarge.copy(
                fontWeight = FontWeight.Medium,
                fontSize = 16.sp,
                color = Color.White.copy(alpha = 0.84f),
            ),
        )
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(Color.White.copy(alpha = 0.14f))
                    .padding(horizontal = 8.dp, vertical = 2.dp),
            ) {
                Text(
                    text = regionCodeResolver(selectedRegionPreset),
                    style = AppTypography.labelMedium.copy(
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 16.sp,
                        color = Color.White,
                    ),
                )
            }
            Text(
                text = selectedRegionPreset.cleanName,
                style = AppTypography.labelLarge.copy(
                    fontWeight = FontWeight.Medium,
                    fontSize = 16.sp,
                    color = Color.White.copy(alpha = 0.94f),
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun TvCustomizeRegionGrid(
    selectedCategory: String,
    presets: List<ContentRegionPreset>,
    selectedPreset: ContentRegionPreset,
    regionCodeResolver: (ContentRegionPreset) -> String,
    focusHandles: TvCustomizeFocusHandles,
    onRegionCellFocused: (FocusRequester) -> Unit,
    onRegionSelect: (ContentRegionPreset) -> Unit,
) {
    val gridState = rememberLazyGridState()
    val density = LocalDensity.current
    val clearancePx = with(density) { 18.dp.toPx() }
    val cellRequesters = remember(selectedCategory, presets.size) { List(presets.size) { FocusRequester() } }
    val entryIndex = remember(presets, selectedPreset) {
        val selectedIdx = presets.indexOf(selectedPreset)
        if (selectedIdx in 0..3) selectedIdx else 0
    }
    val regionBringIntoViewSpec = remember(clearancePx) {
        object : BringIntoViewSpec {
            override fun calculateScrollDistance(offset: Float, size: Float, containerSize: Float): Float {
                val topLimit = clearancePx
                val bottomLimit = (containerSize - clearancePx).coerceAtLeast(topLimit + size)
                return when {
                    offset < topLimit -> offset - topLimit
                    offset + size > bottomLimit -> (offset + size) - bottomLimit
                    else -> 0f
                }
            }
        }
    }

    LaunchedEffect(selectedCategory) {
        gridState.scrollToItem(0)
    }

    CompositionLocalProvider(LocalBringIntoViewSpec provides regionBringIntoViewSpec) {
        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            state = gridState,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 104.dp, max = 108.dp)
                .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                .drawWithContent {
                    drawContent()
                    val fadePx = 14.dp.toPx()
                    if (gridState.canScrollBackward && size.height > fadePx) {
                        drawRect(
                            brush = Brush.verticalGradient(
                                colors = listOf(Color.Transparent, Color.Black),
                                startY = 0f,
                                endY = fadePx,
                            ),
                            blendMode = BlendMode.DstIn,
                        )
                    }
                    if (gridState.canScrollForward && size.height > fadePx) {
                        drawRect(
                            brush = Brush.verticalGradient(
                                colors = listOf(Color.Black, Color.Transparent),
                                startY = size.height - fadePx,
                                endY = size.height,
                            ),
                            blendMode = BlendMode.DstIn,
                        )
                    }
                },
            verticalArrangement = Arrangement.spacedBy(6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(horizontal = 4.dp, vertical = 4.dp),
        ) {
            itemsIndexed(presets, key = { _, item -> item.id }) { index, preset ->
                val isOddCount = presets.size % 2 == 1
                val isLastOddSolo = isOddCount && index == presets.lastIndex
                val isBeforeOddSolo = isOddCount && index == presets.lastIndex - 1
                val isBottomRow = if (isOddCount) index == presets.lastIndex else index >= presets.size - 2
                val cellRequester = cellRequesters[index]

                TvCustomizeRegionCell(
                    preset = preset,
                    code = regionCodeResolver(preset),
                    isSelected = preset == selectedPreset,
                    isLeftColumn = index % 2 == 0,
                    blockRightEdge = index % 2 == 1 || isLastOddSolo,
                    upFocus = if (index < 2) focusHandles.categoryEntry else null,
                    downFocus = when {
                        isBottomRow -> focusHandles.enterButton
                        isBeforeOddSolo -> cellRequesters.last()
                        else -> null
                    },
                    modifier = Modifier
                        .focusRequester(cellRequester)
                        .then(if (index == entryIndex) Modifier.focusRequester(focusHandles.regionGridEntry) else Modifier),
                    onFocused = { onRegionCellFocused(cellRequester) },
                    onClick = { onRegionSelect(preset) },
                )
            }
        }
    }
}

@Composable
private fun TvCustomizeRegionCell(
    preset: ContentRegionPreset,
    code: String,
    isSelected: Boolean,
    isLeftColumn: Boolean,
    blockRightEdge: Boolean,
    upFocus: FocusRequester?,
    downFocus: FocusRequester?,
    onFocused: () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var isFocused by remember { mutableStateOf(false) }
    val bg = when {
        isFocused -> Color.White
        isSelected -> Color.White.copy(alpha = 0.13f)
        else -> Color.White.copy(alpha = 0.045f)
    }
    val fg = if (isFocused) OnboardingFocusInk else Color.White
    val badgeBg = when {
        isFocused && isSelected -> OnboardingFocusInk
        isFocused -> OnboardingFocusInk.copy(alpha = 0.12f)
        isSelected -> Color.White.copy(alpha = 0.16f)
        else -> Color.White.copy(alpha = 0.07f)
    }
    val badgeFg = when {
        isFocused && isSelected -> Color.White
        isFocused -> OnboardingFocusInk
        else -> Color.White.copy(alpha = if (isSelected) 0.96f else 0.78f)
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = Dimens.minTouchTarget)
            .height(Dimens.minTouchTarget)
            .focusProperties {
                if (isLeftColumn) left = FocusRequester.Cancel
                if (blockRightEdge) right = FocusRequester.Cancel
                if (upFocus != null) up = upFocus
                if (downFocus != null) down = downFocus
            }
            .tvClickable(
                shape = OnboardingControlShape,
                role = Role.RadioButton,
                focusedScale = 1.02f,
                pressScale = EuthopiarMotionTokens.KeyPressRecoilScale,
                unfocusedBorderWidth = 0.dp,
                unfocusedBorderColor = Color.Transparent,
                focusedBorderWidth = 0.dp,
                focusedElevation = 0.dp,
                onFocusChange = { focused ->
                    isFocused = focused
                    if (focused) onFocused()
                },
                onClickLabel = preset.cleanName,
                onClick = onClick,
            )
            .clip(OnboardingControlShape)
            .background(bg)
            .then(
                if (isSelected && !isFocused) {
                    Modifier.border(HairlineWidth, Color.White.copy(alpha = 0.24f), OnboardingControlShape)
                } else {
                    Modifier
                }
            )
            .padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Box(
            modifier = Modifier
                .size(width = 34.dp, height = 28.dp)
                .clip(RoundedCornerShape(7.dp))
                .background(badgeBg),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = code,
                style = AppTypography.labelMedium.copy(
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 16.sp,
                    color = badgeFg,
                ),
            )
        }
        Text(
            text = preset.cleanName,
            style = AppTypography.labelLarge.copy(
                fontWeight = if (isSelected || isFocused) FontWeight.SemiBold else FontWeight.Medium,
                fontSize = 16.sp,
                color = fg,
            ),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        if (isSelected) {
            Icon(
                imageVector = LucideIcons.Check,
                contentDescription = "Selected",
                tint = fg,
                modifier = Modifier.size(16.dp),
            )
        }
    }
}

/**
 * Live 16:9 TV theme & card-density preview comparing OLED Pure Black vs Ambient Dark contrast
 * and showcase card counts (Large 2 / Balanced 3 / Compact 4) without decorative plumes.
 */
@Composable
fun OnboardingTvLivePreviewCard(
    selectedRegionPreset: ContentRegionPreset,
    cardScaleMode: CardScaleMode,
    isAmoled: Boolean,
    previewPosters: List<ShowcasePosterItem>,
    regionCodeResolver: (ContentRegionPreset) -> String,
    modifier: Modifier = Modifier,
    profileAvatarId: String = "avatar_1",
) {
    val reduceMotion = LocalReduceMotion.current
    val previewShape = RoundedCornerShape(20.dp)
    val bgTarget = if (isAmoled) Color.Black else Background
    val bgColor by animateColorAsState(
        targetValue = bgTarget,
        animationSpec = if (reduceMotion) snap() else tween(200),
        label = "tvPreviewBg",
    )
    val surfaceTarget = if (isAmoled) Color(0xFF0A0A0C) else SurfaceLow
    val surfaceColor by animateColorAsState(
        targetValue = surfaceTarget,
        animationSpec = if (reduceMotion) snap() else tween(200),
        label = "tvPreviewSurface",
    )
    val visibleCardCount = when (cardScaleMode) {
        CardScaleMode.FLAGSHIP -> 2
        CardScaleMode.BALANCED -> 3
        CardScaleMode.COMPACT -> 4
    }
    val densityLabel = when (cardScaleMode) {
        CardScaleMode.FLAGSHIP -> "Large"
        CardScaleMode.BALANCED -> "Balanced"
        CardScaleMode.COMPACT -> "Compact"
    }
    val orderedCards = remember(previewPosters, selectedRegionPreset, visibleCardCount) {
        val base = (if (previewPosters.isNotEmpty()) previewPosters else ShowcaseRowTop) + ShowcaseRowBottom
        val distinct = base.distinctBy { it.title }
        if (distinct.isEmpty()) emptyList()
        else {
            val shift = (selectedRegionPreset.ordinal * 2) % distinct.size
            (distinct.drop(shift) + distinct.take(shift)).take(visibleCardCount)
        }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(16f / 9f)
            .clip(previewShape)
            .background(bgColor)
            .border(
                HairlineWidth,
                Color.White.copy(alpha = if (isAmoled) 0.22f else 0.14f),
                previewShape
            )
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = if (isAmoled) "OLED Pure Black" else "Ambient Dark",
                    style = AppTypography.labelLarge.copy(
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 16.sp,
                        color = Color.White,
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "${regionCodeResolver(selectedRegionPreset)} ${selectedRegionPreset.cleanName}",
                    style = AppTypography.bodySmall.copy(
                        fontSize = 16.sp,
                        color = TextSecondary,
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(surfaceColor)
                    .border(HairlineWidth, Color.White.copy(alpha = 0.16f), RoundedCornerShape(8.dp))
                    .padding(horizontal = 10.dp, vertical = 4.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = densityLabel,
                    style = AppTypography.labelMedium.copy(
                        fontWeight = FontWeight.Medium,
                        fontSize = 16.sp,
                        color = Color.White.copy(alpha = 0.90f),
                    ),
                    maxLines = 1,
                )
            }
        }

        HorizontalDivider(thickness = HairlineWidth, color = OnboardingHairline)

        TvLivePreviewPosterRow(
            orderedCards = orderedCards,
            cardScaleMode = cardScaleMode,
            selectedRegionPreset = selectedRegionPreset,
            surfaceColor = surfaceColor,
            reduceMotion = reduceMotion,
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
        )
    }
}

@Composable
private fun TvLivePreviewPosterRow(
    orderedCards: List<ShowcasePosterItem>,
    cardScaleMode: CardScaleMode,
    selectedRegionPreset: ContentRegionPreset,
    surfaceColor: Color,
    reduceMotion: Boolean,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    AnimatedContent(
        targetState = Triple(cardScaleMode, selectedRegionPreset, orderedCards.firstOrNull()?.title),
        transitionSpec = {
            if (reduceMotion) fadeIn(snap()) togetherWith fadeOut(snap())
            else fadeIn(tween(180)) togetherWith fadeOut(tween(120))
        },
        modifier = modifier,
        label = "tvPreviewScaleMode",
    ) { _ ->
        Row(
            modifier = Modifier.fillMaxSize(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            orderedCards.forEach { card ->
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .aspectRatio(16f / 9f)
                        .clip(RoundedCornerShape(10.dp))
                        .background(surfaceColor)
                        .border(HairlineWidth, Color.White.copy(alpha = 0.16f), RoundedCornerShape(10.dp)),
                ) {
                    AsyncImage(
                        model = ImageRequest.Builder(context)
                            .data(card.backdropUrl ?: card.posterUrl)
                            .size(320, 180)
                            .crossfade(if (reduceMotion) 0 else 180)
                            .error(card.fallbackDrawableRes)
                            .fallback(card.fallbackDrawableRes)
                            .build(),
                        contentDescription = card.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                    if (cardScaleMode == CardScaleMode.FLAGSHIP) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        0.35f to Color.Transparent,
                                        1.0f to Color.Black.copy(alpha = 0.80f),
                                    )
                                ),
                            contentAlignment = Alignment.BottomStart,
                        ) {
                            Text(
                                text = card.title,
                                style = AppTypography.labelMedium.copy(
                                    fontWeight = FontWeight.Medium,
                                    fontSize = 16.sp,
                                    color = Color.White,
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}
