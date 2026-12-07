package com.euthopiar.ui.player

import android.view.KeyEvent as AndroidKeyEvent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.euthopiar.ui.components.tvClickable
import com.euthopiar.ui.icons.LucideIcons
import com.euthopiar.ui.theme.AppTypography
import com.euthopiar.ui.theme.HairlineWidth
import com.euthopiar.ui.theme.LocalReduceMotion
import com.euthopiar.ui.theme.TextPrimary
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Real-time GPU Video Picture & Filter drawer: lets desktop users pick curated color filter
 * presets and fine-tune Brightness, Contrast, Saturation, and Warmth live during playback.
 */
@Composable
internal fun TvDrawerVideoContent(
    settings: VideoPictureSettings,
    closeFocusRequester: FocusRequester,
    onUpdate: (VideoPictureSettings) -> Unit,
    onReset: () -> Unit
) {
    val listState = rememberLazyListState()
    val presetRows = remember { VideoFilterPreset.entries.chunked(2) }

    LazyColumn(
        state = listState,
        contentPadding = PaddingValues(bottom = 18.dp),
        modifier = Modifier
            .fillMaxWidth()
            .tvVerticalScrollFeather(listState)
    ) {
        item(key = "header_ambient", contentType = "section_title") {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 4.dp, end = 4.dp, top = 2.dp, bottom = 8.dp)
            ) {
                Text(
                    text = "AMBIENT CINEMA GLOW",
                    style = AppTypography.labelSmall.copy(
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 0.8.sp
                    ),
                    color = Color.White.copy(alpha = 0.56f)
                )
                if (!settings.isDefault) {
                    val resetInteraction = remember { MutableInteractionSource() }
                    val resetHovered by resetInteraction.collectIsHoveredAsState()
                    val resetShape = remember { RoundedCornerShape(8.dp) }
                    Text(
                        text = "Reset all",
                        style = AppTypography.labelSmall.copy(
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = if (resetHovered) Color.White else Color.White.copy(alpha = 0.78f),
                        modifier = Modifier
                            .clip(resetShape)
                            .background(Color.White.copy(alpha = if (resetHovered) 0.16f else 0.08f), resetShape)
                            .hoverable(resetInteraction)
                            .clickable(onClick = onReset)
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }
        }

        item(key = "ambient_glow_card", contentType = "ambient_card") {
            AmbientGlowControlCard(
                enabled = settings.ambientGlowEnabled,
                cinemaFrame = settings.ambientGlowCinemaFrame,
                onToggleEnabled = {
                    onUpdate(settings.copy(ambientGlowEnabled = !settings.ambientGlowEnabled).clamped())
                },
                onToggleCinemaFrame = {
                    onUpdate(settings.copy(ambientGlowCinemaFrame = !settings.ambientGlowCinemaFrame).clamped())
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .focusProperties { up = closeFocusRequester }
            )
        }

        if (settings.ambientGlowEnabled) {
            item(key = "slider_ambient_intensity", contentType = "slider") {
                VideoPictureSliderRow(
                    title = "Glow Intensity",
                    value = settings.ambientGlowIntensity,
                    min = VideoPictureSettings.MIN_AMBIENT_INTENSITY,
                    max = VideoPictureSettings.MAX_AMBIENT_INTENSITY,
                    defaultValue = VideoPictureSettings.DEFAULT_AMBIENT_GLOW_INTENSITY,
                    step = 0.05f,
                    valueLabel = "${(settings.ambientGlowIntensity * 100f).roundToInt()}%",
                    trackBrush = Brush.horizontalGradient(
                        listOf(
                            Color(0xFF38BDF8),
                            Color(0xFFA855F7),
                            Color(0xFFF59E0B)
                        )
                    ),
                    onValueChange = { onUpdate(settings.copy(ambientGlowIntensity = it).clamped()) }
                )
            }
        }

        item(key = "header_filters", contentType = "section_title") {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp)
                    .height(HairlineWidth)
                    .background(TvHairline)
            )
            Text(
                text = "FILTER PRESETS",
                style = AppTypography.labelSmall.copy(
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 0.8.sp
                ),
                color = Color.White.copy(alpha = 0.50f),
                modifier = Modifier.padding(start = 4.dp, top = 4.dp, bottom = 10.dp)
            )
        }

        items(
            count = presetRows.size,
            key = { rowIdx -> "preset_row_$rowIdx" },
            contentType = { "preset_row" }
        ) { rowIdx ->
            val rowPresets = presetRows[rowIdx]
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp)
            ) {
                rowPresets.forEach { preset ->
                    VideoFilterPresetChip(
                        preset = preset,
                        isSelected = settings.preset == preset,
                        onClick = { onUpdate(settings.copy(preset = preset)) },
                        modifier = Modifier.weight(1f)
                    )
                }
                if (rowPresets.size == 1) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }

        item(key = "preset_subtitle", contentType = "caption") {
            Text(
                text = "${settings.preset.label}: ${settings.preset.subtitle}",
                style = AppTypography.labelSmall.copy(fontSize = 12.sp),
                color = Color.White.copy(alpha = 0.56f),
                modifier = Modifier.padding(start = 4.dp, top = 2.dp, bottom = 10.dp)
            )
        }

        item(key = "header_adjustments", contentType = "section_title") {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 6.dp)
                    .height(HairlineWidth)
                    .background(TvHairline)
            )
            Text(
                text = "PICTURE ADJUSTMENTS",
                style = AppTypography.labelSmall.copy(
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 0.8.sp
                ),
                color = Color.White.copy(alpha = 0.50f),
                modifier = Modifier.padding(start = 4.dp, top = 8.dp, bottom = 8.dp)
            )
        }

        item(key = "slider_brightness", contentType = "slider") {
            VideoPictureSliderRow(
                title = "Brightness",
                value = settings.brightness,
                min = VideoPictureSettings.MIN_BRIGHTNESS,
                max = VideoPictureSettings.MAX_BRIGHTNESS,
                defaultValue = VideoPictureSettings.DEFAULT_BRIGHTNESS,
                step = 0.05f,
                valueLabel = "${(settings.brightness * 100f).roundToInt()}%",
                onValueChange = { onUpdate(settings.copy(brightness = it).clamped()) }
            )
        }

        item(key = "slider_contrast", contentType = "slider") {
            VideoPictureSliderRow(
                title = "Contrast",
                value = settings.contrast,
                min = VideoPictureSettings.MIN_CONTRAST,
                max = VideoPictureSettings.MAX_CONTRAST,
                defaultValue = VideoPictureSettings.DEFAULT_CONTRAST,
                step = 0.05f,
                valueLabel = "${(settings.contrast * 100f).roundToInt()}%",
                onValueChange = { onUpdate(settings.copy(contrast = it).clamped()) }
            )
        }

        item(key = "slider_saturation", contentType = "slider") {
            VideoPictureSliderRow(
                title = "Saturation",
                value = settings.saturation,
                min = VideoPictureSettings.MIN_SATURATION,
                max = VideoPictureSettings.MAX_SATURATION,
                defaultValue = VideoPictureSettings.DEFAULT_SATURATION,
                step = 0.05f,
                valueLabel = "${(settings.saturation * 100f).roundToInt()}%",
                onValueChange = { onUpdate(settings.copy(saturation = it).clamped()) }
            )
        }

        item(key = "slider_warmth", contentType = "slider") {
            val warmthInt = (settings.warmth * 100f).roundToInt()
            val warmthLabel = when {
                warmthInt > 0 -> "+$warmthInt Warm"
                warmthInt < 0 -> "$warmthInt Cool"
                else -> "Neutral"
            }
            VideoPictureSliderRow(
                title = "Color Temp",
                value = settings.warmth,
                min = VideoPictureSettings.MIN_WARMTH,
                max = VideoPictureSettings.MAX_WARMTH,
                defaultValue = VideoPictureSettings.DEFAULT_WARMTH,
                step = 0.05f,
                valueLabel = warmthLabel,
                trackBrush = Brush.horizontalGradient(
                    listOf(Color(0xFF38BDF8), Color.White.copy(alpha = 0.45f), Color(0xFFF59E0B))
                ),
                onValueChange = { onUpdate(settings.copy(warmth = it).clamped()) }
            )
        }

        item(key = "video_shortcut_hint", contentType = "caption") {
            Text(
                text = "Click any value to reset · V for Video controls · A to toggle Ambient Glow",
                style = AppTypography.labelSmall.copy(fontSize = 11.5.sp),
                color = Color.White.copy(alpha = 0.44f),
                modifier = Modifier.padding(start = 4.dp, top = 12.dp)
            )
        }
    }
}

@Composable
private fun AmbientGlowControlCard(
    enabled: Boolean,
    cinemaFrame: Boolean,
    onToggleEnabled: () -> Unit,
    onToggleCinemaFrame: () -> Unit,
    modifier: Modifier = Modifier
) {
    val cardShape = remember { RoundedCornerShape(12.dp) }
    Column(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = modifier
            .padding(bottom = 8.dp)
            .clip(cardShape)
            .background(Color.White.copy(alpha = if (enabled) 0.08f else 0.04f), cardShape)
            .border(
                1.dp,
                Color.White.copy(alpha = if (enabled) 0.16f else 0.08f),
                cardShape
            )
            .padding(12.dp)
    ) {
        // Live real-time Ambilight color ribbon (reads sampled edge colors inside Canvas draw scope).
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(CircleShape)
        ) {
            val glow = VideoPictureBridge.ambientColors.value
            val ribbonBrush = if (enabled && !glow.isEmpty) {
                Brush.horizontalGradient(
                    listOf(
                        glow.leftCenter,
                        glow.topCenter,
                        glow.rightCenter,
                        glow.bottomCenter
                    )
                )
            } else if (enabled) {
                Brush.horizontalGradient(
                    listOf(Color(0xFF38BDF8), Color(0xFFA855F7), Color(0xFFF59E0B))
                )
            } else {
                Brush.horizontalGradient(
                    listOf(Color.White.copy(alpha = 0.10f), Color.White.copy(alpha = 0.06f))
                )
            }
            drawRoundRect(
                brush = ribbonBrush,
                cornerRadius = CornerRadius(size.height / 2f, size.height / 2f)
            )
        }

        AmbientToggleRow(
            title = "Real-Time Ambilight",
            subtitle = "Soft color glow sampled live from video edges (A)",
            checked = enabled,
            onToggle = onToggleEnabled
        )

        if (enabled) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(HairlineWidth)
                    .background(Color.White.copy(alpha = 0.08f))
            )
            AmbientToggleRow(
                title = "Cinema Frame",
                subtitle = "Floating rounded bezel so 16:9 movies glow on all 4 sides",
                checked = cinemaFrame,
                onToggle = onToggleCinemaFrame
            )
        }
    }
}

@Composable
private fun AmbientToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onToggle: () -> Unit
) {
    val interaction = remember { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()
    val pillShape = remember { CircleShape }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(if (hovered) Color.White.copy(alpha = 0.06f) else Color.Transparent)
            .hoverable(interaction)
            .clickable(interactionSource = interaction, indication = null, onClick = onToggle)
            .padding(horizontal = 4.dp, vertical = 4.dp)
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(2.dp),
            modifier = Modifier.weight(1f)
        ) {
            Text(
                text = title,
                style = AppTypography.labelLarge.copy(
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.SemiBold
                ),
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                style = AppTypography.labelSmall.copy(fontSize = 11.5.sp, lineHeight = 15.sp),
                color = Color.White.copy(alpha = 0.56f),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }

        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .clip(pillShape)
                .background(if (checked) Color.White else Color.White.copy(alpha = 0.10f), pillShape)
                .padding(horizontal = 10.dp, vertical = 4.dp)
        ) {
            Text(
                text = if (checked) "ON" else "OFF",
                style = AppTypography.labelSmall.copy(
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.4.sp
                ),
                color = if (checked) Color(0xFF0A0A0E) else Color.White.copy(alpha = 0.72f)
            )
        }
    }
}

@Composable
private fun VideoFilterPresetChip(
    preset: VideoFilterPreset,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val reduceMotion = LocalReduceMotion.current
    val interaction = remember { MutableInteractionSource() }
    val isHovered by interaction.collectIsHoveredAsState()
    var isFocused by remember { mutableStateOf(false) }
    val shape = remember { RoundedCornerShape(10.dp) }

    val bgColor by animateColorAsState(
        targetValue = when {
            isSelected -> Color.White
            isFocused || isHovered -> Color.White.copy(alpha = 0.14f)
            else -> Color.White.copy(alpha = 0.06f)
        },
        animationSpec = if (reduceMotion) snap() else tween(110),
        label = "videoPresetBg"
    )
    val inkColor = if (isSelected) TvFocusInk else TextPrimary
    val borderColor = when {
        isSelected -> Color.White
        isFocused || isHovered -> Color.White.copy(alpha = 0.34f)
        else -> Color.White.copy(alpha = 0.10f)
    }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(9.dp),
        modifier = modifier
            .height(42.dp)
            .clip(shape)
            .background(bgColor, shape)
            .border(HairlineWidth, borderColor, shape)
            .hoverable(interaction)
            .tvClickable(
                shape = shape,
                focusedScale = 1.015f,
                pressScale = 0.985f,
                unfocusedBorderWidth = 0.dp,
                unfocusedBorderColor = Color.Transparent,
                focusedBorderWidth = 0.dp,
                focusedBorderColor = Color.Transparent,
                focusedElevation = 0.dp,
                onFocusChange = { isFocused = it },
                onClick = onClick
            )
            .padding(horizontal = 11.dp)
    ) {
        Box(
            modifier = Modifier
                .size(16.dp)
                .clip(CircleShape)
                .background(Brush.linearGradient(listOf(preset.swatchStart, preset.swatchEnd)))
                .border(
                    width = HairlineWidth,
                    color = if (isSelected) Color.Black.copy(alpha = 0.25f) else Color.White.copy(alpha = 0.35f),
                    shape = CircleShape
                )
        )
        Text(
            text = preset.label,
            style = AppTypography.labelMedium.copy(
                fontSize = 13.5.sp,
                fontWeight = if (isSelected || isFocused) FontWeight.SemiBold else FontWeight.Medium
            ),
            color = inkColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        if (isSelected) {
            Icon(
                imageVector = LucideIcons.Check,
                contentDescription = null,
                tint = TvFocusInk,
                modifier = Modifier.size(14.dp)
            )
        }
    }
}

@Composable
private fun VideoPictureSliderRow(
    title: String,
    value: Float,
    min: Float,
    max: Float,
    defaultValue: Float,
    step: Float,
    valueLabel: String,
    trackBrush: Brush? = null,
    onValueChange: (Float) -> Unit
) {
    val isModified = abs(value - defaultValue) >= 0.005f
    val fraction = ((value - min) / (max - min)).coerceIn(0f, 1f)
    val defaultFraction = ((defaultValue - min) / (max - min)).coerceIn(0f, 1f)
    var trackWidthPx by remember { mutableIntStateOf(1) }
    val rowShape = remember { RoundedCornerShape(12.dp) }
    var isFocused by remember { mutableStateOf(false) }

    fun snapAndEmit(rawFraction: Float) {
        val raw = min + rawFraction.coerceIn(0f, 1f) * (max - min)
        val snapped = (raw * 100f).roundToInt() / 100f
        // Magnetic snap to default when dragged within 1.5%
        val finalVal = if (abs(snapped - defaultValue) <= 0.015f) defaultValue else snapped
        onValueChange(finalVal.coerceIn(min, max))
    }

    Column(
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .clip(rowShape)
            .background(Color.White.copy(alpha = if (isFocused) 0.10f else 0.04f), rowShape)
            .border(
                width = HairlineWidth,
                color = Color.White.copy(alpha = if (isFocused) 0.28f else 0.08f),
                shape = rowShape
            )
            .onPreviewKeyEvent { event ->
                if (event.type == KeyEventType.KeyDown) {
                    val code = event.nativeKeyEvent.keyCode
                    when {
                        event.key == Key.DirectionLeft || code == AndroidKeyEvent.KEYCODE_DPAD_LEFT -> {
                            onValueChange((value - step).coerceIn(min, max))
                            true
                        }
                        event.key == Key.DirectionRight || code == AndroidKeyEvent.KEYCODE_DPAD_RIGHT -> {
                            onValueChange((value + step).coerceIn(min, max))
                            true
                        }
                        else -> false
                    }
                } else false
            }
            .tvClickable(
                shape = rowShape,
                focusedScale = 1.0f,
                pressScale = 1.0f,
                unfocusedBorderWidth = 0.dp,
                unfocusedBorderColor = Color.Transparent,
                focusedBorderWidth = 0.dp,
                focusedBorderColor = Color.Transparent,
                focusedElevation = 0.dp,
                onFocusChange = { isFocused = it },
                onClick = {}
            )
            .padding(horizontal = 12.dp, vertical = 10.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = title,
                style = AppTypography.labelLarge.copy(fontSize = 14.sp, fontWeight = FontWeight.Medium),
                color = TextPrimary
            )
            val pillShape = remember { RoundedCornerShape(6.dp) }
            Text(
                text = valueLabel,
                style = AppTypography.labelSmall.copy(
                    fontSize = 12.5.sp,
                    fontWeight = if (isModified) FontWeight.SemiBold else FontWeight.Normal,
                    fontFeatureSettings = "tnum"
                ),
                color = if (isModified) Color.White else Color.White.copy(alpha = 0.64f),
                modifier = Modifier
                    .clip(pillShape)
                    .background(Color.White.copy(alpha = if (isModified) 0.14f else 0.05f), pillShape)
                    .clickable(enabled = isModified) { onValueChange(defaultValue) }
                    .padding(horizontal = 8.dp, vertical = 2.dp)
            )
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            SliderStepMiniButton(
                symbol = "−",
                onClick = { onValueChange((value - step).coerceIn(min, max)) }
            )

            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .weight(1f)
                    .height(26.dp)
                    .onSizeChanged { trackWidthPx = it.width.coerceAtLeast(1) }
                    .pointerInput(min, max, defaultValue) {
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false)
                            down.consume()
                            snapAndEmit(down.position.x / trackWidthPx.toFloat())
                            while (true) {
                                val ev = awaitPointerEvent(PointerEventPass.Main)
                                val change = ev.changes.firstOrNull() ?: break
                                if (!change.pressed) {
                                    change.consume()
                                    break
                                }
                                change.consume()
                                snapAndEmit(change.position.x / trackWidthPx.toFloat())
                            }
                        }
                    }
            ) {
                Canvas(modifier = Modifier.fillMaxWidth().height(20.dp)) {
                    val trackH = 5.dp.toPx()
                    val cy = size.height / 2f
                    val radius = CornerRadius(trackH / 2f, trackH / 2f)

                    if (trackBrush != null) {
                        drawRoundRect(
                            brush = trackBrush,
                            topLeft = Offset(0f, cy - trackH / 2f),
                            size = Size(size.width, trackH),
                            cornerRadius = radius,
                            alpha = 0.55f
                        )
                    } else {
                        drawRoundRect(
                            color = Color.White.copy(alpha = 0.16f),
                            topLeft = Offset(0f, cy - trackH / 2f),
                            size = Size(size.width, trackH),
                            cornerRadius = radius
                        )
                        val fillW = (size.width * fraction).coerceIn(0f, size.width)
                        if (fillW > 0f) {
                            drawRoundRect(
                                color = Color.White.copy(alpha = 0.90f),
                                topLeft = Offset(0f, cy - trackH / 2f),
                                size = Size(fillW, trackH),
                                cornerRadius = radius
                            )
                        }
                    }

                    // Default value notch
                    val defaultX = size.width * defaultFraction
                    drawLine(
                        color = Color.White.copy(alpha = 0.50f),
                        start = Offset(defaultX, cy - 6.dp.toPx()),
                        end = Offset(defaultX, cy + 6.dp.toPx()),
                        strokeWidth = 1.5.dp.toPx()
                    )

                    // Thumb
                    val thumbX = (size.width * fraction).coerceIn(7.dp.toPx(), size.width - 7.dp.toPx())
                    drawCircle(
                        color = Color.Black.copy(alpha = 0.40f),
                        radius = 8.dp.toPx(),
                        center = Offset(thumbX, cy + 1.dp.toPx())
                    )
                    drawCircle(
                        color = Color.White,
                        radius = 6.5.dp.toPx(),
                        center = Offset(thumbX, cy)
                    )
                }
            }

            SliderStepMiniButton(
                symbol = "+",
                onClick = { onValueChange((value + step).coerceIn(min, max)) }
            )
        }
    }
}

@Composable
private fun SliderStepMiniButton(
    symbol: String,
    onClick: () -> Unit
) {
    val interaction = remember { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()
    val shape = remember { RoundedCornerShape(6.dp) }
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(24.dp)
            .clip(shape)
            .background(Color.White.copy(alpha = if (hovered) 0.18f else 0.08f), shape)
            .border(HairlineWidth, Color.White.copy(alpha = 0.14f), shape)
            .hoverable(interaction)
            .clickable(onClick = onClick)
    ) {
        Text(
            text = symbol,
            style = AppTypography.labelMedium.copy(fontSize = 14.sp, fontWeight = FontWeight.SemiBold),
            color = Color.White
        )
    }
}
