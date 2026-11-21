package com.euthopiar.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.OpenInNew
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.euthopiar.R
import com.euthopiar.data.common.DonationConfig
import com.euthopiar.ui.settings.components.settingsPressable
import com.euthopiar.ui.theme.Accent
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
 * 24-Hour Home Donation Reminder Popup.
 *
 * Designed with frosted glassmorphism strictly matching [UpdateInfoDialog]:
 * - Tonal depth: Obsidian 85% alpha (92% AMOLED) with 24dp Haze background blur
 * - Specular border: 0.5dp at 16% white alpha
 * - Corner geometry: 28dp radius
 * - Header block: 20sp Bold title, 4dp gap, 13sp Normal subtitle (54% white)
 * - Subtle hairline divider: 0.5dp at 10% white alpha
 * - Primary action: 48dp solid white pill button with dark text
 * - Secondary action: Quiet text button with tactile touch feedback
 * - Organic spring entrance & dismiss physics
 */
@Composable
fun DonationReminderDialog(
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    hazeState: HazeState? = null
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val reduceMotion = LocalReduceMotion.current
    val isAmoled = LocalAmoledMode.current
    val isTv = rememberWindowDimensions().isTV
    val configuration = LocalConfiguration.current
    val scrollState = rememberScrollState()
    val focusRequester = remember { FocusRequester() }

    val dialogProgress = remember { Animatable(0f) }
    var isDismissing by remember { mutableStateOf(false) }
    var isDismissArmed by remember { mutableStateOf(false) }
    var sawBackOrEscapeDown by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        launch {
            withFrameNanos { }
            withFrameNanos { }
            runCatching { focusRequester.requestFocus() }
        }
        launch {
            delay(180L)
            isDismissArmed = true
        }
        if (reduceMotion) {
            dialogProgress.snapTo(1f)
        } else {
            dialogProgress.animateTo(
                targetValue = 1f,
                animationSpec = spring(dampingRatio = 0.78f, stiffness = 550f)
            )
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

    val maxDialogHeight = (configuration.screenHeightDp - 32).coerceAtLeast(200).dp
    val cardShape = RoundedCornerShape(EuthopiarGlassTokens.RadiusDialog)
    val heroMoodColor = rememberHeroMoodGlassColor(label = "donationDialogMood")

    val openDonationLink = {
        try {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(DonationConfig.BUY_ME_A_COFFEE_URL)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        } catch (_: Exception) {
            try {
                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                val clip = ClipData.newPlainText("Buy Me a Coffee Link", DonationConfig.BUY_ME_A_COFFEE_URL)
                clipboard.setPrimaryClip(clip)
                Toast.makeText(context, "No browser found. Link copied to clipboard", Toast.LENGTH_LONG).show()
            } catch (_: Exception) {
                Toast.makeText(context, "Unable to open link", Toast.LENGTH_SHORT).show()
            }
        }
        dismissWithAnim()
    }

    Dialog(
        onDismissRequest = { if (isDismissArmed) dismissWithAnim() },
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        ApplyDialogWindowBlur(enabled = hazeState == null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S)
        BackHandler(enabled = isDismissArmed) { dismissWithAnim() }
        CompositionLocalProvider(LocalTvContentFocusMemory provides null) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .drawBehind {
                    val animValue = if (reduceMotion) 1f else dialogProgress.value
                    val scrimAlpha = (EuthopiarGlassTokens.ScrimAlpha * animValue).coerceIn(0f, EuthopiarGlassTokens.ScrimAlpha)
                    drawRect(Color.Black.copy(alpha = scrimAlpha))
                }
                .onPreviewKeyEvent { event ->
                    if (event.key == Key.Back || event.key == Key.Escape) {
                        if (event.type == KeyEventType.KeyDown) {
                            sawBackOrEscapeDown = true
                        } else if (event.type == KeyEventType.KeyUp) {
                            if (sawBackOrEscapeDown || isDismissArmed) {
                                sawBackOrEscapeDown = false
                                dismissWithAnim()
                            }
                        }
                        true
                    } else {
                        false
                    }
                }
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = dismissWithAnim
                ),
            contentAlignment = Alignment.Center
        ) {
            // Modal Dialog Card
            Box(
                modifier = Modifier
                    .graphicsLayer {
                        val animValue = if (reduceMotion) 1f else dialogProgress.value
                        val cardScale = if (reduceMotion) 1f else 0.94f + 0.06f * animValue
                        val cardTranslationY = if (reduceMotion) 0f else (1f - animValue) * 30f
                        val cardAlpha = if (reduceMotion) 1f else animValue.coerceIn(0f, 1f)
                        scaleX = cardScale
                        scaleY = cardScale
                        translationY = cardTranslationY
                        alpha = cardAlpha
                    }
                    .widthIn(max = if (isTv) 420.dp else 380.dp)
                    .fillMaxWidth()
                    .heightIn(max = maxDialogHeight)
                    .padding(horizontal = 20.dp, vertical = 16.dp)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = { /* prevent modal dismiss on card click */ }
                    )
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
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp, vertical = 20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "Enjoying Euthopiar?",
                            style = EuthopiarGlassTokens.HeaderTitle,
                            textAlign = TextAlign.Center
                        )

                        Spacer(modifier = Modifier.height(4.dp))

                        Text(
                            text = if (isTv) {
                                "Scan QR code with your phone to support Euthopiar."
                            } else {
                                "Your contribution keeps the app free & open source."
                            },
                            style = if (isTv) EuthopiarGlassTokens.HeaderSubtitle.copy(fontSize = 14.sp) else EuthopiarGlassTokens.HeaderSubtitle,
                            textAlign = TextAlign.Center
                        )
                    }

                    // Subtle Hairline Divider
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(EuthopiarGlassTokens.HairlineWidth)
                            .background(EuthopiarGlassTokens.HairlineDivider)
                    )

                    // Scrollable Body Content
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .verticalScroll(scrollState)
                            .padding(horizontal = 24.dp, vertical = 20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        // 160dp Rounded QR Card with Hairline
                        Box(
                            modifier = Modifier
                                .size(160.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(Color.White)
                                .border(
                                    width = 0.5.dp,
                                    color = Color.White.copy(alpha = 0.20f),
                                    shape = RoundedCornerShape(16.dp)
                                )
                                .padding(8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.qr_donation),
                                contentDescription = "Buy Me a Coffee QR Code",
                                modifier = Modifier.size(144.dp)
                            )
                        }

                        Spacer(modifier = Modifier.height(22.dp))

                        if (isTv) {
                            var closeFocused by remember { mutableStateOf(false) }
                            val closeColors = rememberTvGlassFocusColors(
                                isFocused = closeFocused,
                                isPrimary = true,
                                primaryUnfocusedContainer = Color.White.copy(alpha = 0.24f),
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .focusRequester(focusRequester)
                                    .tvClickable(
                                        shape = CircleShape,
                                        focusedScale = 1.04f,
                                        pressScale = 0.965f,
                                        focusedBorderWidth = 0.dp,
                                        focusedElevation = 0.dp,
                                        onFocusChange = { closeFocused = it },
                                        onClick = dismissWithAnim,
                                    )
                                    .clip(CircleShape)
                                    .background(closeColors.containerColor),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "Maybe Later",
                                    style = EuthopiarGlassTokens.PrimaryButtonText.copy(
                                        fontSize = 15.5.sp,
                                        color = closeColors.contentColor,
                                    ),
                                )
                            }
                        } else {
                            // Primary Action: 48dp Solid White Pill
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .clip(CircleShape)
                                    .background(Color.White)
                                    .focusRequester(focusRequester)
                                    .settingsPressable(onClick = openDonationLink),
                                contentAlignment = Alignment.Center
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    Text(
                                        text = "Donate",
                                        style = EuthopiarGlassTokens.PrimaryButtonText
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Icon(
                                        imageVector = Icons.Outlined.OpenInNew,
                                        contentDescription = null,
                                        tint = EuthopiarGlassTokens.TextDark,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(8.dp))

                            // Secondary Action: Quiet Text Button
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .settingsPressable(onClick = dismissWithAnim)
                                    .padding(horizontal = 16.dp, vertical = 6.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "Maybe Later",
                                    style = EuthopiarGlassTokens.SecondaryButtonText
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
