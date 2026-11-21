package com.euthopiar.ui.details

import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Extension
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.zIndex
import com.euthopiar.ui.components.LocalTvContentFocusMemory
import com.euthopiar.ui.components.tvClickable
import com.euthopiar.ui.settings.components.settingsPressable
import com.euthopiar.ui.theme.ApplyDialogWindowBlur
import com.euthopiar.ui.theme.EuthopiarGlassTokens
import com.euthopiar.ui.theme.LocalAmoledMode
import com.euthopiar.ui.theme.LocalReduceMotion
import com.euthopiar.ui.theme.heroMoodGlassSurface
import com.euthopiar.ui.theme.rememberHeroMoodGlassColor
import com.euthopiar.ui.theme.rememberWindowDimensions
import dev.chrisbanes.haze.HazeState
import kotlinx.coroutines.launch

/**
 * Frosted Glass Guide Modal displayed when tapping the faded Play button
 * without any streaming provider plugins installed.
 *
 * Designed with the exact same visual luxury, glassmorphism, and Emil Kowalski
 * spring physics as [com.euthopiar.ui.components.UpdateInfoDialog].
 */
@Composable
fun NoStreamingEngineDialog(
    onDismiss: () -> Unit,
    onNavigateToPlugins: () -> Unit,
    modifier: Modifier = Modifier,
    hazeState: HazeState? = null
) {
    val coroutineScope = rememberCoroutineScope()
    val reduceMotion = LocalReduceMotion.current
    val isAmoled = LocalAmoledMode.current
    val isTv = rememberWindowDimensions().isTV
    val primaryFocusRequester = remember { FocusRequester() }

    val dialogProgress = remember { Animatable(0f) }
    var isDismissing by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        if (reduceMotion) {
            dialogProgress.snapTo(1f)
        } else {
            dialogProgress.animateTo(
                targetValue = 1f,
                animationSpec = spring(dampingRatio = 0.78f, stiffness = 550f)
            )
        }
    }

    LaunchedEffect(isTv) {
        if (isTv) {
            kotlinx.coroutines.yield()
            runCatching { primaryFocusRequester.requestFocus() }
        }
    }

    val dismissWithAnim: () -> Unit = {
        if (!isDismissing) {
            isDismissing = true
            coroutineScope.launch {
                if (reduceMotion) {
                    onDismiss()
                } else {
                    dialogProgress.animateTo(
                        targetValue = 0f,
                        animationSpec = tween(durationMillis = 180)
                    )
                    onDismiss()
                }
            }
        }
    }

    BackHandler(enabled = true) { dismissWithAnim() }

    val cardShape = RoundedCornerShape(EuthopiarGlassTokens.RadiusDialog)
    val heroMoodColor = rememberHeroMoodGlassColor(label = "noStreamingDialogMood")

    @Composable
    fun DialogCardBody() {
        Box(
            modifier = Modifier
                .graphicsLayer {
                    val v = if (reduceMotion) 1f else dialogProgress.value.coerceIn(0f, 1f)
                    val scale = if (reduceMotion) 1f else 0.94f + 0.06f * v
                    scaleX = scale
                    scaleY = scale
                    translationY = if (reduceMotion) 0f else (1f - v) * 30f
                    alpha = v
                }
                .widthIn(max = if (isTv) 440.dp else 390.dp)
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .focusProperties { canFocus = false }
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = { }
                )
                .heroMoodGlassSurface(
                    shape = cardShape,
                    moodColor = heroMoodColor,
                    isAmoled = isAmoled,
                    hazeState = if (isTv) null else hazeState,
                    blurRadius = EuthopiarGlassTokens.BlurRadius,
                    borderWidth = EuthopiarGlassTokens.HairlineWidth,
                    topLightAlpha = 0.11f,
                    catchlightAlpha = 0.36f,
                    useWindowBlurTranslucentFill = isTv && !isAmoled
                )
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.08f))
                        .border(
                            width = EuthopiarGlassTokens.HairlineWidth,
                            color = EuthopiarGlassTokens.HairlineBorder,
                            shape = CircleShape
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Extension,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(28.dp)
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    text = "Streaming Engine Needed",
                    style = EuthopiarGlassTokens.HeaderTitle.let {
                        if (isTv) it.copy(fontSize = 22.sp, lineHeight = 26.sp) else it
                    },
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = "Movies and series require a streaming provider plugin from the repository section to play. Let's add your first repository so you can stream seamlessly!",
                    style = EuthopiarGlassTokens.BodyText.let {
                        if (isTv) it.copy(fontSize = 16.sp, lineHeight = 22.sp) else it
                    },
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(24.dp))

                var primaryFocused by remember { mutableStateOf(false) }
                var secondaryFocused by remember { mutableStateOf(false) }

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .then(
                                if (isTv) {
                                    Modifier
                                        .focusRequester(primaryFocusRequester)
                                        .tvClickable(
                                            shape = CircleShape,
                                            focusedScale = 1.04f,
                                            focusedBorderWidth = 0.dp,
                                            focusedElevation = 10.dp,
                                            onFocusChange = { primaryFocused = it },
                                            onClickLabel = "Set Up Plugins & Scrapers",
                                            onClick = {
                                                if (!isDismissing) {
                                                    isDismissing = true
                                                    onDismiss()
                                                    onNavigateToPlugins()
                                                }
                                            }
                                        )
                                        .background(
                                            color = if (primaryFocused) Color.White else Color.White.copy(alpha = 0.14f),
                                            shape = CircleShape
                                        )
                                        .then(
                                            if (primaryFocused) Modifier
                                            else Modifier.border(0.6.dp, Color.White.copy(alpha = 0.22f), CircleShape)
                                        )
                                } else {
                                    Modifier
                                        .clip(CircleShape)
                                        .background(Color.White)
                                        .settingsPressable(
                                            onClick = {
                                                if (!isDismissing) {
                                                    isDismissing = true
                                                    onDismiss()
                                                    onNavigateToPlugins()
                                                }
                                            }
                                        )
                                }
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Set Up Plugins & Scrapers",
                            style = EuthopiarGlassTokens.PrimaryButtonText.let {
                                if (isTv) {
                                    it.copy(
                                        fontSize = 16.sp,
                                        color = if (primaryFocused) Color(0xFF0B0B0F) else Color.White.copy(alpha = 0.92f)
                                    )
                                } else it
                            }
                        )
                    }

                    Box(
                        modifier = Modifier
                            .then(
                                if (isTv) {
                                    Modifier
                                        .fillMaxWidth()
                                        .height(44.dp)
                                        .tvClickable(
                                            shape = CircleShape,
                                            focusedScale = 1.04f,
                                            focusedBorderWidth = 0.dp,
                                            focusedElevation = 8.dp,
                                            onFocusChange = { secondaryFocused = it },
                                            onClickLabel = "Maybe Later",
                                            onClick = dismissWithAnim
                                        )
                                        .background(
                                            color = if (secondaryFocused) Color.White else Color.White.copy(alpha = 0.08f),
                                            shape = CircleShape
                                        )
                                } else {
                                    Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .settingsPressable(onClick = dismissWithAnim)
                                        .padding(horizontal = 16.dp, vertical = 6.dp)
                                }
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Maybe Later",
                            style = EuthopiarGlassTokens.SecondaryButtonText.let {
                                if (isTv) {
                                    it.copy(
                                        fontSize = 16.sp,
                                        color = if (secondaryFocused) Color(0xFF0B0B0F) else Color.White.copy(alpha = 0.84f)
                                    )
                                } else it
                            }
                        )
                    }
                }
            }
        }
    }

    if (isTv) {
        Dialog(
            onDismissRequest = dismissWithAnim,
            properties = DialogProperties(
                dismissOnBackPress = false,
                dismissOnClickOutside = true,
                usePlatformDefaultWidth = false,
                decorFitsSystemWindows = false
            )
        ) {
            ApplyDialogWindowBlur(enabled = !isAmoled)
            BackHandler(enabled = true) { dismissWithAnim() }
            var dialogBackArmed by remember { mutableStateOf(false) }
            CompositionLocalProvider(LocalTvContentFocusMemory provides null) {
                Box(
                    modifier = modifier
                        .fillMaxSize()
                        .onPreviewKeyEvent { event ->
                            if (event.key == Key.Back || event.key == Key.Escape) {
                                when (event.type) {
                                    KeyEventType.KeyDown -> {
                                        if (event.nativeKeyEvent.repeatCount == 0) {
                                            dialogBackArmed = true
                                        }
                                        true
                                    }
                                    KeyEventType.KeyUp -> {
                                        val wasArmed = dialogBackArmed
                                        dialogBackArmed = false
                                        if (wasArmed && !event.nativeKeyEvent.isCanceled) {
                                            dismissWithAnim()
                                        }
                                        true
                                    }
                                    else -> false
                                }
                            } else {
                                false
                            }
                        }
                        .drawBehind {
                            val v = if (reduceMotion) 1f else dialogProgress.value.coerceIn(0f, 1f)
                            drawRect(Color.Black.copy(alpha = (EuthopiarGlassTokens.ScrimAlpha * v).coerceIn(0f, EuthopiarGlassTokens.ScrimAlpha)))
                        }
                        .focusProperties { canFocus = false }
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = dismissWithAnim
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    DialogCardBody()
                }
            }
        }
    } else {
        Box(
            modifier = modifier
                .fillMaxSize()
                .zIndex(200f)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = dismissWithAnim
                ),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .drawBehind {
                        val v = if (reduceMotion) 1f else dialogProgress.value.coerceIn(0f, 1f)
                        drawRect(Color.Black.copy(alpha = (EuthopiarGlassTokens.ScrimAlpha * v).coerceIn(0f, EuthopiarGlassTokens.ScrimAlpha)))
                    }
            )

            DialogCardBody()
        }
    }
}
