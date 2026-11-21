package com.euthopiar.ui.profile

import android.graphics.Bitmap
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.euthopiar.ui.components.LocalTvContentFocusMemory
import com.euthopiar.ui.components.rememberTvGlassFocusColors
import com.euthopiar.ui.components.tvClickable
import com.euthopiar.ui.theme.AppFontFamily
import com.euthopiar.ui.theme.ApplyDialogWindowBlur
import com.euthopiar.ui.theme.EuthopiarGlassTokens
import com.euthopiar.ui.theme.LocalAmoledMode
import com.euthopiar.ui.theme.heroMoodGlassSurface
import com.euthopiar.ui.theme.rememberHeroMoodGlassColor
import com.euthopiar.ui.theme.rememberWindowDimensions
import kotlin.math.min

/**
 * Interactive Circular Crop Dialog ported with Euthopiar frosted glass design.
 */
@Composable
fun DetroitCircleCropDialog(
    sourceBitmap: Bitmap,
    onDismissRequest: () -> Unit,
    onCropConfirmed: (Bitmap) -> Unit,
    isAmoled: Boolean = LocalAmoledMode.current,
) {
    val windowDims = rememberWindowDimensions()
    val useTvLandscape = windowDims.isTV || windowDims.widthDp > windowDims.heightDp
    val cardShape = RoundedCornerShape(EuthopiarGlassTokens.RadiusDialog)
    val heroMoodColor = rememberHeroMoodGlassColor(label = "circleCropDialogMood")
    val sourceImageBitmap = remember(sourceBitmap) { sourceBitmap.asImageBitmap() }

    var zoomFactor by remember { mutableFloatStateOf(1.0f) }
    var panOffsetX by remember { mutableFloatStateOf(0f) }
    var panOffsetY by remember { mutableFloatStateOf(0f) }
    var viewportSizePx by remember { mutableStateOf(Size.Zero) }
    var isDismissArmed by remember { mutableStateOf(false) }
    var sawBackOrEscapeDown by remember { mutableStateOf(false) }
    val primaryFocusRequester = remember { FocusRequester() }

    val maskPath = remember { Path().apply { fillType = PathFillType.EvenOdd } }
    val srcW = sourceBitmap.width.toFloat()
    val srcH = sourceBitmap.height.toFloat()
    val cropCanvasBg = if (isAmoled) Color.Black else Color(0xFF0B0B0F)

    LaunchedEffect(Unit) {
        withFrameNanos { }
        withFrameNanos { }
        if (useTvLandscape) {
            runCatching { primaryFocusRequester.requestFocus() }
        }
        kotlinx.coroutines.delay(180L)
        isDismissArmed = true
    }

    fun confirmCrop() {
        val vw = if (viewportSizePx.width > 0) viewportSizePx.width else 512f
        val vh = if (viewportSizePx.height > 0) viewportSizePx.height else 512f
        val circleRadius = min(vw, vh) * 0.39f
        val circleCenterX = vw / 2f
        val circleCenterY = vh / 2f

        val baseScale = maxOf(vw / srcW, vh / srcH)
        val currentScale = baseScale * zoomFactor
        val drawW = srcW * currentScale
        val drawH = srcH * currentScale

        val maxPanX = maxOf(0f, (drawW / 2f) - circleRadius)
        val maxPanY = maxOf(0f, (drawH / 2f) - circleRadius)

        val clampedPanX = panOffsetX.coerceIn(-maxPanX, maxPanX)
        val clampedPanY = panOffsetY.coerceIn(-maxPanY, maxPanY)

        val imgLeft = circleCenterX - (drawW / 2f) + clampedPanX
        val imgTop = circleCenterY - (drawH / 2f) + clampedPanY

        val srcCenterX = (circleCenterX - imgLeft) / currentScale
        val srcCenterY = (circleCenterY - imgTop) / currentScale
        val srcRadius = circleRadius / currentScale

        val cropped = ImageCropUtils.cropCircularBitmap(
            sourceBitmap = sourceBitmap,
            cropCenterX = srcCenterX,
            cropCenterY = srcCenterY,
            cropRadius = srcRadius,
            targetOutputSize = 512,
        )
        onCropConfirmed(cropped)
    }

    @Composable
    fun CropViewport(modifier: Modifier) {
        Box(
            modifier = modifier
                .clip(RoundedCornerShape(14.dp))
                .background(cropCanvasBg)
                .border(EuthopiarGlassTokens.HairlineWidth, EuthopiarGlassTokens.HairlineBorder, RoundedCornerShape(14.dp))
                .pointerInput(Unit) {
                    detectDragGestures { change, dragAmount ->
                        change.consume()
                        panOffsetX += dragAmount.x
                        panOffsetY += dragAmount.y
                    }
                },
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                viewportSizePx = size
                val vw = size.width
                val vh = size.height

                val circleRadius = min(vw, vh) * 0.39f
                val circleCenterX = vw / 2f
                val circleCenterY = vh / 2f

                val baseScale = maxOf(vw / srcW, vh / srcH)
                val currentScale = baseScale * zoomFactor
                val drawW = srcW * currentScale
                val drawH = srcH * currentScale

                val maxPanX = maxOf(0f, (drawW / 2f) - circleRadius)
                val maxPanY = maxOf(0f, (drawH / 2f) - circleRadius)

                val clampedPanX = panOffsetX.coerceIn(-maxPanX, maxPanX)
                val clampedPanY = panOffsetY.coerceIn(-maxPanY, maxPanY)

                val imgLeft = circleCenterX - (drawW / 2f) + clampedPanX
                val imgTop = circleCenterY - (drawH / 2f) + clampedPanY

                drawImage(
                    image = sourceImageBitmap,
                    dstOffset = IntOffset(imgLeft.toInt(), imgTop.toInt()),
                    dstSize = IntSize(drawW.toInt(), drawH.toInt()),
                )

                maskPath.reset()
                maskPath.addRect(Rect(0f, 0f, vw, vh))
                maskPath.addOval(
                    Rect(
                        circleCenterX - circleRadius,
                        circleCenterY - circleRadius,
                        circleCenterX + circleRadius,
                        circleCenterY + circleRadius,
                    )
                )
                drawPath(maskPath, color = Color(0x99000000))

                drawCircle(
                    color = Color.White.copy(alpha = 0.84f),
                    radius = circleRadius,
                    center = Offset(circleCenterX, circleCenterY),
                    style = Stroke(width = 1.5.dp.toPx()),
                )
            }
        }
    }

    Dialog(
        onDismissRequest = { if (isDismissArmed) onDismissRequest() },
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        ApplyDialogWindowBlur(enabled = true)
        BackHandler(enabled = isDismissArmed) {
            onDismissRequest()
        }
        CompositionLocalProvider(LocalTvContentFocusMemory provides null) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = EuthopiarGlassTokens.ScrimAlpha))
                .onPreviewKeyEvent { event ->
                    if (event.key == Key.Back || event.key == Key.Escape) {
                        if (event.type == KeyEventType.KeyDown) {
                            sawBackOrEscapeDown = true
                        } else if (event.type == KeyEventType.KeyUp) {
                            if (sawBackOrEscapeDown || isDismissArmed) {
                                sawBackOrEscapeDown = false
                                onDismissRequest()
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
                    onClick = onDismissRequest
                ),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .widthIn(max = if (useTvLandscape) 720.dp else 460.dp)
                    .fillMaxWidth(0.92f)
                    .heroMoodGlassSurface(
                        shape = cardShape,
                        moodColor = heroMoodColor,
                        isAmoled = isAmoled,
                        hazeState = null,
                        blurRadius = EuthopiarGlassTokens.BlurRadius,
                        borderWidth = EuthopiarGlassTokens.HairlineWidth,
                        topLightAlpha = 0.11f,
                        catchlightAlpha = 0.36f,
                        useWindowBlurTranslucentFill = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
                    )
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {}
                    )
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp, vertical = 18.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Crop Avatar",
                                style = EuthopiarGlassTokens.HeaderTitle,
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = if (useTvLandscape) "Adjust framing & zoom with D-pad" else "Drag image to frame • Adjust zoom below",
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
                                .tvClickable(
                                    shape = CircleShape,
                                    focusedScale = 1.08f,
                                    focusedBorderWidth = 0.dp,
                                    focusedElevation = 0.dp,
                                    onFocusChange = { closeFocused = it },
                                    onClickLabel = "Close",
                                    onClick = onDismissRequest,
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

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(EuthopiarGlassTokens.HairlineWidth)
                            .background(EuthopiarGlassTokens.HairlineDivider)
                    )

                    if (useTvLandscape) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 24.dp, vertical = 20.dp),
                            horizontalArrangement = Arrangement.spacedBy(24.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            CropViewport(
                                modifier = Modifier
                                    .size(210.dp)
                                    .aspectRatio(1f)
                            )

                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(14.dp),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = "Zoom & framing",
                                        style = TextStyle(
                                            fontFamily = AppFontFamily,
                                            fontWeight = FontWeight.Medium,
                                            fontSize = 14.sp,
                                            color = Color.White.copy(alpha = 0.78f),
                                        ),
                                    )
                                    Text(
                                        text = "${(zoomFactor * 100).toInt()}%",
                                        style = TextStyle(
                                            fontFamily = AppFontFamily,
                                            fontWeight = FontWeight.SemiBold,
                                            fontSize = 14.sp,
                                            fontFeatureSettings = "tnum",
                                            color = Color.White,
                                        ),
                                    )
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    CropTvControlPill(
                                        label = "−",
                                        contentDescription = "Zoom out",
                                        onClick = { zoomFactor = (zoomFactor - 0.20f).coerceIn(1.0f, 3.0f) },
                                        modifier = Modifier.weight(1f),
                                    )
                                    CropTvControlPill(
                                        label = "+",
                                        contentDescription = "Zoom in",
                                        onClick = { zoomFactor = (zoomFactor + 0.20f).coerceIn(1.0f, 3.0f) },
                                        modifier = Modifier.weight(1f),
                                    )
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    CropTvControlPill(
                                        label = "←",
                                        contentDescription = "Pan left",
                                        onClick = { panOffsetX += 24f },
                                        modifier = Modifier.weight(1f),
                                    )
                                    CropTvControlPill(
                                        label = "↑",
                                        contentDescription = "Pan up",
                                        onClick = { panOffsetY += 24f },
                                        modifier = Modifier.weight(1f),
                                    )
                                    CropTvControlPill(
                                        label = "↓",
                                        contentDescription = "Pan down",
                                        onClick = { panOffsetY -= 24f },
                                        modifier = Modifier.weight(1f),
                                    )
                                    CropTvControlPill(
                                        label = "→",
                                        contentDescription = "Pan right",
                                        onClick = { panOffsetX -= 24f },
                                        modifier = Modifier.weight(1f),
                                    )
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    ProfileGlassPill(
                                        text = "Reset",
                                        onClick = {
                                            panOffsetX = 0f
                                            panOffsetY = 0f
                                            zoomFactor = 1.0f
                                        },
                                        visualHeight = 44.dp,
                                        fontSize = 14,
                                        modifier = Modifier.weight(1f),
                                    )

                                    ProfileWhitePillButton(
                                        text = "Apply Crop",
                                        onClick = ::confirmCrop,
                                        modifier = Modifier
                                            .weight(1.2f)
                                            .focusRequester(primaryFocusRequester),
                                    )
                                }
                            }
                        }
                    } else {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .verticalScroll(rememberScrollState())
                                .padding(horizontal = 20.dp, vertical = 16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            val dynamicAspectRatio = remember(srcW, srcH) {
                                if (srcH > 0) (srcW / srcH).coerceIn(0.68f, 1.48f) else 1f
                            }

                            CropViewport(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .aspectRatio(dynamicAspectRatio),
                            )

                            Spacer(modifier = Modifier.height(14.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    text = "Zoom Level",
                                    style = TextStyle(
                                        fontFamily = AppFontFamily,
                                        fontWeight = FontWeight.Normal,
                                        fontSize = 14.sp,
                                        color = Color.White.copy(alpha = 0.72f),
                                    ),
                                )
                                Text(
                                    text = "${(zoomFactor * 100).toInt()}%",
                                    style = TextStyle(
                                        fontFamily = AppFontFamily,
                                        fontWeight = FontWeight.Medium,
                                        fontSize = 14.sp,
                                        fontFeatureSettings = "tnum",
                                        color = Color.White,
                                    ),
                                )
                            }

                            Slider(
                                value = zoomFactor,
                                onValueChange = { zoomFactor = it },
                                valueRange = 1.0f..3.0f,
                                colors = SliderDefaults.colors(
                                    thumbColor = Color.White,
                                    activeTrackColor = Color.White,
                                    inactiveTrackColor = Color.White.copy(alpha = 0.15f),
                                ),
                                modifier = Modifier.fillMaxWidth(),
                            )

                            Spacer(modifier = Modifier.height(14.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                ProfileGlassPill(
                                    text = "Reset",
                                    onClick = {
                                        panOffsetX = 0f
                                        panOffsetY = 0f
                                        zoomFactor = 1.0f
                                    },
                                    visualHeight = 44.dp,
                                    fontSize = 14,
                                    modifier = Modifier.weight(1f),
                                )

                                ProfileWhitePillButton(
                                    text = "Apply Crop",
                                    onClick = ::confirmCrop,
                                    modifier = Modifier.weight(1f),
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

@Composable
private fun CropTvControlPill(
    label: String,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var isFocused by remember { mutableStateOf(false) }
    val colors = rememberTvGlassFocusColors(
        isFocused = isFocused,
        unfocusedContainer = Color.White.copy(alpha = 0.08f),
        unselectedContentColor = Color.White,
        unfocusedBorderAlpha = 0.16f,
    )
    Box(
        modifier = modifier
            .height(40.dp)
            .semantics { this.contentDescription = contentDescription }
            .tvClickable(
                shape = RoundedCornerShape(10.dp),
                focusedScale = 1.05f,
                focusedBorderWidth = 0.dp,
                focusedElevation = 0.dp,
                onFocusChange = { isFocused = it },
                onClick = onClick,
            )
            .clip(RoundedCornerShape(10.dp))
            .background(colors.containerColor)
            .then(
                if (colors.hairlineBorderAlpha > 0.01f) {
                    Modifier.border(
                        EuthopiarGlassTokens.HairlineWidth,
                        Color.White.copy(alpha = colors.hairlineBorderAlpha),
                        RoundedCornerShape(10.dp),
                    )
                } else {
                    Modifier
                }
            ),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = TextStyle(
                fontFamily = AppFontFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 16.sp,
                color = colors.contentColor,
            ),
        )
    }
}
