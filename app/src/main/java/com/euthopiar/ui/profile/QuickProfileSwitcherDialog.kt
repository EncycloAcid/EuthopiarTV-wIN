package com.euthopiar.ui.profile

import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.euthopiar.data.profile.ProfileRepository
import com.euthopiar.data.profile.UserProfile
import com.euthopiar.ui.components.LocalTvContentFocusMemory
import com.euthopiar.ui.components.rememberTvGlassFocusColors
import com.euthopiar.ui.components.tvClickable
import com.euthopiar.ui.theme.AppFontFamily
import com.euthopiar.ui.theme.ApplyDialogWindowBlur
import com.euthopiar.ui.theme.EuthopiarGlassTokens
import com.euthopiar.ui.theme.LocalAmoledMode
import com.euthopiar.ui.theme.LocalReduceMotion
import com.euthopiar.ui.theme.heroMoodGlassSurface
import com.euthopiar.ui.theme.rememberHeroMoodGlassColor
import com.euthopiar.ui.theme.rememberWindowDimensions
import dev.chrisbanes.haze.HazeState
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Quick Profile Switcher Dialog matching Euthopiar frosted glass design language.
 */
@Composable
fun QuickProfileSwitcherDialog(
    onDismissRequest: () -> Unit,
    onManageProfilesClick: (() -> Unit)? = null,
    hazeState: HazeState? = null,
    isAmoled: Boolean = LocalAmoledMode.current,
) {
    val profiles by ProfileRepository.profiles.collectAsState()
    val activeProfileId by ProfileRepository.activeProfileId.collectAsState()

    var pendingUnlockProfile by remember { mutableStateOf<UserProfile?>(null) }
    val reduceMotion = LocalReduceMotion.current
    val coroutineScope = rememberCoroutineScope()
    val dialogAnim = remember { Animatable(0f) }
    var isClosing by remember { mutableStateOf(false) }
    var isDismissArmed by remember { mutableStateOf(false) }
    var sawBackOrEscapeDown by remember { mutableStateOf(false) }
    val activeProfileFocusRequester = remember { FocusRequester() }

    LaunchedEffect(Unit) {
        launch {
            withFrameNanos { }
            withFrameNanos { }
            runCatching { activeProfileFocusRequester.requestFocus() }
        }
        launch {
            delay(180L)
            isDismissArmed = true
        }
        if (!reduceMotion) {
            dialogAnim.animateTo(
                targetValue = 1f,
                animationSpec = spring(dampingRatio = 0.78f, stiffness = 550f)
            )
        } else {
            dialogAnim.snapTo(1f)
        }
    }

    fun animateDismiss(onFinished: () -> Unit) {
        if (isClosing) return
        isClosing = true
        coroutineScope.launch {
            if (!reduceMotion) {
                dialogAnim.animateTo(0f, tween(180))
            }
            onFinished()
        }
    }

    val cardShape = RoundedCornerShape(EuthopiarGlassTokens.RadiusDialog)
    val heroMoodColor = rememberHeroMoodGlassColor(label = "profileSwitcherMood")

    Dialog(
        onDismissRequest = { if (isDismissArmed) animateDismiss { onDismissRequest() } },
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        ApplyDialogWindowBlur(enabled = true)
        BackHandler(enabled = isDismissArmed) {
            animateDismiss { onDismissRequest() }
        }
        CompositionLocalProvider(LocalTvContentFocusMemory provides null) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .drawBehind {
                    val animVal = if (reduceMotion) 1f else dialogAnim.value
                    val scrimAlpha = (EuthopiarGlassTokens.ScrimAlpha * animVal).coerceIn(0f, EuthopiarGlassTokens.ScrimAlpha)
                    drawRect(Color.Black.copy(alpha = scrimAlpha))
                }
                .onPreviewKeyEvent { event ->
                    if (event.key == Key.Back || event.key == Key.Escape) {
                        if (event.type == KeyEventType.KeyDown) {
                            sawBackOrEscapeDown = true
                        } else if (event.type == KeyEventType.KeyUp) {
                            if (sawBackOrEscapeDown || isDismissArmed) {
                                sawBackOrEscapeDown = false
                                animateDismiss { onDismissRequest() }
                            }
                        }
                        true
                    } else {
                        false
                    }
                }
                .pointerInput(Unit) {
                    detectTapGestures { animateDismiss { onDismissRequest() } }
                },
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .widthIn(max = 580.dp)
                    .fillMaxWidth(0.92f)
                    .graphicsLayer {
                        val animVal = if (reduceMotion) 1f else dialogAnim.value
                        val cardScale = if (reduceMotion) 1f else 0.94f + 0.06f * animVal
                        val cardTranslationY = if (reduceMotion) 0f else (1f - animVal) * 30f
                        alpha = animVal
                        scaleX = cardScale
                        scaleY = cardScale
                        translationY = cardTranslationY
                    }
                    .pointerInput(Unit) {
                        detectTapGestures {}
                    }
                    .heroMoodGlassSurface(
                        shape = cardShape,
                        moodColor = heroMoodColor,
                        isAmoled = isAmoled,
                        hazeState = hazeState,
                        blurRadius = EuthopiarGlassTokens.BlurRadius,
                        borderWidth = EuthopiarGlassTokens.HairlineWidth,
                        topLightAlpha = 0.11f,
                        catchlightAlpha = 0.36f,
                        useWindowBlurTranslucentFill = hazeState == null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
                    )
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth()
                ) {
                    // Header Block matching UpdateInfoDialog
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp, vertical = 20.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Who's watching?",
                                style = EuthopiarGlassTokens.HeaderTitle,
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Switch profile to personalize catalog",
                                style = EuthopiarGlassTokens.HeaderSubtitle,
                            )
                        }

                        var closeFocused by remember { mutableStateOf(false) }
                        val closeColors = rememberTvGlassFocusColors(
                            isFocused = closeFocused,
                            unfocusedContainer = Color.White.copy(alpha = 0.08f),
                            unselectedContentColor = Color.White.copy(alpha = 0.78f),
                            unfocusedBorderAlpha = 0.18f,
                        )
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .aspectRatio(1f)
                                .tvClickable(
                                    shape = CircleShape,
                                    focusedScale = 1.08f,
                                    focusedBorderWidth = 0.dp,
                                    focusedElevation = 0.dp,
                                    onFocusChange = { closeFocused = it },
                                    onClickLabel = "Close",
                                    onClick = { animateDismiss { onDismissRequest() } },
                                )
                                .clip(CircleShape)
                                .background(closeColors.containerColor)
                                .then(
                                    if (closeColors.hairlineBorderAlpha > 0.01f) {
                                        Modifier.border(
                                            EuthopiarGlassTokens.HairlineWidth,
                                            Color.White.copy(alpha = closeColors.hairlineBorderAlpha),
                                            CircleShape,
                                        )
                                    } else {
                                        Modifier
                                    }
                                ),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Close,
                                contentDescription = "Close",
                                tint = closeColors.contentColor,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }

                    // Subtle Hairline Divider
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(EuthopiarGlassTokens.HairlineWidth)
                            .background(EuthopiarGlassTokens.HairlineDivider)
                    )

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp, vertical = 20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        // Profile Avatar Row
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(16.dp),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            items(profiles, key = { it.id }) { item ->
                                val isActive = item.id == activeProfileId
                                var isFocused by remember { mutableStateOf(false) }
                                val focusColors = rememberTvGlassFocusColors(
                                    isFocused = isFocused,
                                    isSelected = isActive,
                                    unfocusedContainer = Color.Transparent,
                                    selectedContainer = Color.White.copy(alpha = 0.14f),
                                    unfocusedContentColor = Color.White,
                                    unselectedContentColor = Color.White.copy(alpha = 0.72f),
                                    unfocusedBorderAlpha = 0f,
                                    selectedBorderAlpha = 0.24f
                                )
                                val itemShape = RoundedCornerShape(14.dp)

                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier
                                        .width(96.dp)
                                        .then(
                                            if (isActive) Modifier.focusRequester(activeProfileFocusRequester)
                                            else Modifier
                                        )
                                        .tvClickable(
                                            shape = itemShape,
                                            role = Role.Tab,
                                            focusedScale = 1.06f,
                                            focusedBorderWidth = 0.dp,
                                            focusedElevation = 0.dp,
                                            onFocusChange = { isFocused = it },
                                            onClick = {
                                                if (item.id != activeProfileId) {
                                                    if (item.isPinLocked) {
                                                        pendingUnlockProfile = item
                                                    } else {
                                                        animateDismiss {
                                                            ProfileRepository.unlockProfile(item.id)
                                                            ProfileRepository.selectProfile(item.id)
                                                            onDismissRequest()
                                                        }
                                                    }
                                                } else {
                                                    animateDismiss { onDismissRequest() }
                                                }
                                            }
                                        )
                                        .clip(itemShape)
                                        .background(focusColors.containerColor)
                                        .padding(vertical = 10.dp, horizontal = 6.dp)
                                        .semantics {
                                            this.role = Role.Tab
                                            this.selected = isActive
                                        },
                                ) {
                                    Box(contentAlignment = Alignment.BottomEnd) {
                                        AvatarWithThinRing(
                                            avatarId = item.avatarId,
                                            avatarSize = 56.dp,
                                            ringGap = 2.dp,
                                            ringColor = if (isFocused) Color(0xFF0B0B0F).copy(alpha = 0.35f) else Color.White.copy(alpha = 0.30f),
                                            isSelected = isActive && !isFocused,
                                            showSelectedCheck = false
                                        )
                                        if (item.isPinLocked) {
                                            Box(
                                                modifier = Modifier
                                                    .size(16.dp)
                                                    .aspectRatio(1f)
                                                    .clip(CircleShape)
                                                    .background(ProfileGlassTokens.BaseDarkBackground)
                                                    .border(0.5.dp, Color.White.copy(alpha = 0.25f), CircleShape),
                                                contentAlignment = Alignment.Center,
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Outlined.Lock,
                                                    contentDescription = "PIN",
                                                    tint = Color.White,
                                                    modifier = Modifier.size(9.dp),
                                                )
                                            }
                                        }
                                    }

                                    Spacer(modifier = Modifier.height(8.dp))

                                    Text(
                                        text = item.name,
                                        style = TextStyle(
                                            fontFamily = AppFontFamily,
                                            fontWeight = if (isActive || isFocused) FontWeight.SemiBold else FontWeight.Medium,
                                            fontSize = 14.5.sp,
                                            color = focusColors.contentColor,
                                        ),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        textAlign = TextAlign.Center,
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = item.type.displayName,
                                        style = TextStyle(
                                            fontFamily = AppFontFamily,
                                            fontWeight = FontWeight.Medium,
                                            fontSize = 12.5.sp,
                                            color = focusColors.secondaryContentColor,
                                        ),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        textAlign = TextAlign.Center,
                                    )
                                }
                            }
                        }

                        if (onManageProfilesClick != null) {
                            Spacer(modifier = Modifier.height(20.dp))

                            // Manage Profiles Action Button: Glass-to-White on TV, Solid White on touch
                            val isTv = rememberWindowDimensions().isTV
                            var manageFocused by remember { mutableStateOf(false) }
                            val manageColors = rememberTvGlassFocusColors(
                                isFocused = manageFocused || !isTv,
                                isPrimary = true,
                                primaryUnfocusedContainer = Color.White.copy(alpha = 0.24f)
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .tvClickable(
                                        shape = CircleShape,
                                        focusedScale = 1.04f,
                                        focusedBorderWidth = 0.dp,
                                        focusedElevation = 0.dp,
                                        onFocusChange = { manageFocused = it },
                                        onClick = {
                                            animateDismiss {
                                                onDismissRequest()
                                                onManageProfilesClick()
                                            }
                                        }
                                    )
                                    .clip(CircleShape)
                                    .background(manageColors.containerColor),
                                contentAlignment = Alignment.Center
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Settings,
                                        contentDescription = null,
                                        tint = manageColors.contentColor,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "Manage Profiles",
                                        style = EuthopiarGlassTokens.PrimaryButtonText.copy(color = manageColors.contentColor)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
        }
    }

    pendingUnlockProfile?.let { target ->
        DetroitProfileUnlockDialog(
            profile = target,
            onDismissRequest = { pendingUnlockProfile = null },
            onUnlocked = {
                ProfileRepository.unlockProfile(target.id)
                ProfileRepository.selectProfile(target.id)
                pendingUnlockProfile = null
                onDismissRequest()
            },
            isAmoled = isAmoled,
        )
    }
}
