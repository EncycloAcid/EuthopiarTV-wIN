package com.euthopiar.ui.settings.tv

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Extension
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Phonelink
import androidx.compose.material.icons.outlined.PlayCircleOutline
import androidx.compose.material.icons.outlined.QrCode2
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material.icons.outlined.SystemUpdateAlt
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.euthopiar.tv.companion.TvDialogPillButton
import com.euthopiar.ui.components.LocalTvContentFocusMemory
import com.euthopiar.ui.components.tvClickable
import com.euthopiar.ui.components.tvToggleable
import com.euthopiar.ui.theme.AppFontFamily
import com.euthopiar.ui.theme.ApplyDialogWindowBlur
import com.euthopiar.ui.theme.EuthopiarMotionTokens
import com.euthopiar.ui.theme.LocalAmoledMode
import com.euthopiar.ui.theme.LocalReduceMotion
import com.euthopiar.ui.theme.heroMoodGlassSurface
import com.euthopiar.ui.theme.rememberHeroMoodGlassColor

enum class TvSettingsCategory(
    val route: String,
    val title: String,
    val subtitle: String,
    val icon: ImageVector
) {
    PLAYBACK("settings/playback", "Playback", "4K quality, passthrough & subtitles", Icons.Outlined.PlayCircleOutline),
    APPEARANCE("settings/appearance", "Appearance", "OLED display, cards & region", Icons.Outlined.Palette),
    INTEGRATIONS("settings/integrations", "Integrations", "Google Cloud, Debrid & Simkl", Icons.Outlined.Link),
    PLUGINS("settings/plugins", "Plugins & Addons", "Repos, Stremio addons & scrapers", Icons.Outlined.Extension),
    PHONE_COMPANION("settings/phone_companion", "Phone Companion", "Mobile remote, handoff & config sync", Icons.Outlined.Phonelink),
    STORAGE("settings/storage", "Storage & Cache", "Disk usage, cache & backup", Icons.Outlined.Storage),
    UPDATES("settings/updates", "Updates", "OTA releases & changelog", Icons.Outlined.SystemUpdateAlt),
    ABOUT("settings/about", "About", "Version, support QR & privacy", Icons.Outlined.Info);

    companion object {
        fun fromRoute(route: String?): TvSettingsCategory =
            entries.firstOrNull { route != null && route.startsWith(it.route) } ?: PLAYBACK
    }
}

data class TvPickerOption<T>(
    val value: T,
    val title: String,
    val description: String? = null,
    val swatch: Color? = null
)

@Composable
fun TvSettingsSectionHeader(
    title: String,
    isFirst: Boolean = false,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = if (isFirst) 8.dp else 28.dp, bottom = 8.dp)
    ) {
        Text(
            text = title,
            style = TextStyle(
                fontFamily = AppFontFamily,
                fontWeight = FontWeight.Medium,
                fontSize = 13.5.sp,
                color = Color.White.copy(alpha = 0.56f)
            )
        )
        Spacer(modifier = Modifier.height(8.dp))
        HorizontalDivider(thickness = 0.5.dp, color = Color.White.copy(alpha = 0.08f))
    }
}

val LocalTvSettingsMasterFocusRequester = compositionLocalOf<FocusRequester?> { null }

@Composable
fun TvSettingsInlineBackHeader(
    parentLabel: String,
    title: String,
    subtitle: String? = null,
    onBack: () -> Unit,
    trailing: (@Composable () -> Unit)? = null
) {
    val masterFocus = LocalTvSettingsMasterFocusRequester.current
    var backFocused by remember { mutableStateOf(false) }
    val backShape = RoundedCornerShape(10.dp)
    val backFocusRequester = remember { FocusRequester() }

    LaunchedEffect(title) {
        withFrameNanos { }
        withFrameNanos { }
        runCatching { backFocusRequester.requestFocus() }
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier
                    .clip(backShape)
                    .background(if (backFocused) Color.White else Color.White.copy(alpha = 0.07f), backShape)
                    .focusRequester(backFocusRequester)
                    .focusProperties {
                        up = FocusRequester.Cancel
                        if (masterFocus != null) left = masterFocus
                    }
                    .tvClickable(
                        shape = backShape,
                        focusedScale = 1.02f,
                        pressScale = 0.98f,
                        unfocusedBorderWidth = 0.dp,
                        unfocusedBorderColor = Color.Transparent,
                        focusedBorderWidth = 0.dp,
                        focusedElevation = 0.dp,
                        onFocusChange = { backFocused = it },
                        onClick = onBack
                    )
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                    contentDescription = "Back to $parentLabel",
                    tint = if (backFocused) Color(0xFF0B0B0F) else Color.White.copy(alpha = 0.88f),
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = parentLabel,
                    style = TextStyle(
                        fontFamily = AppFontFamily,
                        fontWeight = FontWeight.Medium,
                        fontSize = 13.5.sp,
                        color = if (backFocused) Color(0xFF0B0B0F) else Color.White.copy(alpha = 0.88f)
                    ),
                    maxLines = 1
                )
            }
            trailing?.invoke()
        }
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = title,
                style = TextStyle(fontFamily = AppFontFamily, fontWeight = FontWeight.Medium, fontSize = 20.sp, color = Color.White),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = TextStyle(fontFamily = AppFontFamily, fontSize = 13.5.sp, lineHeight = 19.sp, color = Color.White.copy(alpha = 0.58f)),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        HorizontalDivider(thickness = 0.5.dp, color = Color.White.copy(alpha = 0.10f))
    }
}

@Composable
fun TvSettingsActionRow(
    title: String,
    subtitle: String? = null,
    valueText: String? = null,
    showChevron: Boolean = true,
    showDivider: Boolean = true,
    isSelected: Boolean = false,
    enabled: Boolean = true,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    trailing: (@Composable (isFocused: Boolean) -> Unit)? = null
) {
    val masterFocus = LocalTvSettingsMasterFocusRequester.current
    var focused by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(12.dp)
    val bgColor = when {
        focused -> Color.White
        isSelected -> Color.White.copy(alpha = 0.08f)
        else -> Color.Transparent
    }
    val titleColor = if (focused) Color(0xFF0B0B0F) else Color.White.copy(alpha = if (enabled) 0.94f else 0.40f)
    val subColor = if (focused) Color(0xFF0B0B0F).copy(alpha = 0.68f) else Color.White.copy(alpha = if (enabled) 0.56f else 0.28f)

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .alpha(if (enabled) 1f else 0.50f)
                .clip(shape)
                .background(bgColor, shape)
                .focusProperties {
                    if (masterFocus != null) left = masterFocus
                }
                .tvClickable(
                    shape = shape,
                    enabled = enabled,
                    focusedScale = 1.01f,
                    pressScale = 0.985f,
                    unfocusedBorderWidth = 0.dp,
                    unfocusedBorderColor = Color.Transparent,
                    focusedBorderWidth = 0.dp,
                    focusedElevation = 0.dp,
                    onFocusChange = { focused = it },
                    onClick = onClick
                )
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = title,
                    style = TextStyle(fontFamily = AppFontFamily, fontWeight = FontWeight.Medium, fontSize = 15.5.sp, color = titleColor),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        style = TextStyle(fontFamily = AppFontFamily, fontSize = 13.sp, lineHeight = 18.sp, color = subColor),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            if (trailing != null) {
                trailing(focused)
            } else {
                TvSettingsActionTrailing(
                    valueText = valueText,
                    showChevron = showChevron,
                    isSelected = isSelected,
                    focused = focused
                )
            }
        }
        if (showDivider && !focused) {
            HorizontalDivider(
                thickness = 0.5.dp,
                color = Color.White.copy(alpha = 0.08f),
                modifier = Modifier.padding(horizontal = 16.dp)
            )
        }
    }
}

@Composable
private fun TvSettingsActionTrailing(
    valueText: String?,
    showChevron: Boolean,
    isSelected: Boolean,
    focused: Boolean
) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        if (!valueText.isNullOrBlank()) {
            Text(
                text = valueText,
                style = TextStyle(
                    fontFamily = AppFontFamily,
                    fontWeight = FontWeight.Medium,
                    fontSize = 14.sp,
                    fontFeatureSettings = "tnum",
                    color = if (focused) Color(0xFF0B0B0F) else Color.White.copy(alpha = 0.72f)
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (isSelected) {
            Icon(
                imageVector = Icons.Outlined.Check,
                contentDescription = "Selected",
                tint = if (focused) Color(0xFF0B0B0F) else Color.White,
                modifier = Modifier.size(18.dp)
            )
        } else if (showChevron) {
            Icon(
                imageVector = Icons.Outlined.ChevronRight,
                contentDescription = null,
                tint = if (focused) Color(0xFF0B0B0F) else Color.White.copy(alpha = 0.36f),
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
fun TvSettingsToggleRow(
    title: String,
    subtitle: String? = null,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    showDivider: Boolean = true,
    enabled: Boolean = true,
    modifier: Modifier = Modifier
) {
    val masterFocus = LocalTvSettingsMasterFocusRequester.current
    var focused by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(12.dp)
    val bgColor = if (focused) Color.White else Color.Transparent
    val titleColor = if (focused) Color(0xFF0B0B0F) else Color.White.copy(alpha = if (enabled) 0.94f else 0.40f)
    val subColor = if (focused) Color(0xFF0B0B0F).copy(alpha = 0.68f) else Color.White.copy(alpha = if (enabled) 0.56f else 0.28f)

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .alpha(if (enabled) 1f else 0.50f)
                .clip(shape)
                .background(bgColor, shape)
                .focusProperties {
                    if (masterFocus != null) left = masterFocus
                }
                .tvToggleable(
                    value = checked,
                    onValueChange = onCheckedChange,
                    shape = shape,
                    enabled = enabled,
                    focusedScale = 1.01f,
                    pressScale = 0.985f,
                    unfocusedBorderWidth = 0.dp,
                    unfocusedBorderColor = Color.Transparent,
                    focusedBorderWidth = 0.dp,
                    focusedElevation = 0.dp,
                    onFocusChange = { focused = it }
                )
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = title,
                    style = TextStyle(fontFamily = AppFontFamily, fontWeight = FontWeight.Medium, fontSize = 15.5.sp, color = titleColor),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        style = TextStyle(fontFamily = AppFontFamily, fontSize = 13.sp, lineHeight = 18.sp, color = subColor),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            TvVisualSwitchTrack(checked = checked, parentFocused = focused)
        }
        if (showDivider && !focused) {
            HorizontalDivider(
                thickness = 0.5.dp,
                color = Color.White.copy(alpha = 0.08f),
                modifier = Modifier.padding(horizontal = 16.dp)
            )
        }
    }
}

@Composable
private fun TvVisualSwitchTrack(checked: Boolean, parentFocused: Boolean) {
    val reduceMotion = LocalReduceMotion.current
    val knobOffset by animateDpAsState(
        targetValue = if (checked) 20.dp else 0.dp,
        animationSpec = if (reduceMotion) snap() else EuthopiarMotionTokens.SpringToggleKnob,
        label = "tvSwitchKnob"
    )
    val trackBg by animateColorAsState(
        targetValue = when {
            parentFocused && checked -> Color(0xFF0B0B0F)
            parentFocused -> Color(0xFF0B0B0F).copy(alpha = 0.20f)
            checked -> Color.White.copy(alpha = 0.84f)
            else -> Color.White.copy(alpha = 0.12f)
        },
        animationSpec = if (reduceMotion) snap() else tween(160),
        label = "tvSwitchTrack"
    )
    val knobColor = when {
        parentFocused && checked -> Color.White
        parentFocused -> Color(0xFF0B0B0F).copy(alpha = 0.72f)
        checked -> Color(0xFF0B0B0F)
        else -> Color.White.copy(alpha = 0.64f)
    }

    Box(
        modifier = Modifier
            .size(width = 46.dp, height = 26.dp)
            .clip(CircleShape)
            .background(trackBg, CircleShape)
            .padding(3.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        Box(modifier = Modifier.offset(x = knobOffset).size(20.dp).clip(CircleShape).background(knobColor))
    }
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun TvSettingsStepperRow(
    title: String,
    subtitle: String? = null,
    value: Int,
    unit: String,
    min: Int,
    max: Int,
    step: Int = 1,
    showDivider: Boolean = true,
    enabled: Boolean = true,
    onValueChange: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val masterFocus = LocalTvSettingsMasterFocusRequester.current
    val minusFocus = remember { FocusRequester() }
    val plusFocus = remember { FocusRequester() }
    val canDecrease = enabled && value > min
    val canIncrease = enabled && value < max

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .alpha(if (enabled) 1f else 0.48f)
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = title,
                    style = TextStyle(fontFamily = AppFontFamily, fontWeight = FontWeight.Medium, fontSize = 15.5.sp, color = Color.White.copy(alpha = 0.94f)),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        style = TextStyle(fontFamily = AppFontFamily, fontSize = 13.sp, lineHeight = 18.sp, color = Color.White.copy(alpha = 0.56f)),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TvStepperIconPill(
                    icon = Icons.Outlined.Remove,
                    contentDescription = "Decrease $title",
                    enabled = canDecrease,
                    onClick = { if (canDecrease) onValueChange((value - step).coerceAtLeast(min)) },
                    modifier = Modifier.focusRequester(minusFocus).focusProperties {
                        if (masterFocus != null) left = masterFocus
                        right = if (canIncrease) plusFocus else FocusRequester.Cancel
                    }
                )
                Text(
                    text = "$value$unit",
                    style = TextStyle(fontFamily = AppFontFamily, fontWeight = FontWeight.Medium, fontSize = 14.5.sp, fontFeatureSettings = "tnum", color = Color.White),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.widthIn(min = 60.dp)
                )
                TvStepperIconPill(
                    icon = Icons.Outlined.Add,
                    contentDescription = "Increase $title",
                    enabled = canIncrease,
                    onClick = { if (canIncrease) onValueChange((value + step).coerceAtMost(max)) },
                    modifier = Modifier.focusRequester(plusFocus).focusProperties {
                        left = if (canDecrease) minusFocus else (masterFocus ?: FocusRequester.Default)
                        right = FocusRequester.Cancel
                    }
                )
            }
        }
        if (showDivider) {
            HorizontalDivider(thickness = 0.5.dp, color = Color.White.copy(alpha = 0.08f), modifier = Modifier.padding(horizontal = 16.dp))
        }
    }
}

@Composable
private fun TvStepperIconPill(
    icon: ImageVector,
    contentDescription: String,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    var focused by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(10.dp)
    val bg = when {
        focused -> Color.White
        enabled -> Color.White.copy(alpha = 0.09f)
        else -> Color.White.copy(alpha = 0.04f)
    }
    val tint = when {
        focused -> Color(0xFF0B0B0F)
        enabled -> Color.White
        else -> Color.White.copy(alpha = 0.30f)
    }
    Box(
        modifier = modifier
            .size(36.dp)
            .clip(shape)
            .background(bg, shape)
            .tvClickable(
                shape = shape,
                enabled = enabled,
                focusedScale = 1.04f,
                pressScale = 0.96f,
                unfocusedBorderWidth = 0.dp,
                unfocusedBorderColor = Color.Transparent,
                focusedBorderWidth = 0.dp,
                focusedElevation = 0.dp,
                onFocusChange = { focused = it },
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Icon(imageVector = icon, contentDescription = contentDescription, tint = tint, modifier = Modifier.size(16.dp))
    }
}

@Composable
fun <T> TvSettingsSegmentedRow(
    title: String,
    subtitle: String? = null,
    options: List<T>,
    selected: T,
    labelProvider: (T) -> String,
    swatchProvider: ((T) -> Color?)? = null,
    showDivider: Boolean = true,
    onSelected: (T) -> Unit,
    isAllowed: (T) -> Boolean = { true },
    modifier: Modifier = Modifier
) {
    val masterFocus = LocalTvSettingsMasterFocusRequester.current
    val trackShape = RoundedCornerShape(12.dp)
    val firstEnabledIdx = options.indexOfFirst { isAllowed(it) }
    val lastEnabledIdx = options.indexOfLast { isAllowed(it) }
    Column(modifier = modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = title,
                    style = TextStyle(fontFamily = AppFontFamily, fontWeight = FontWeight.Medium, fontSize = 15.5.sp, color = Color.White.copy(alpha = 0.94f)),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        style = TextStyle(fontFamily = AppFontFamily, fontSize = 13.sp, lineHeight = 18.sp, color = Color.White.copy(alpha = 0.56f)),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(trackShape)
                    .background(Color.White.copy(alpha = 0.055f), trackShape)
                    .border(0.5.dp, Color.White.copy(alpha = 0.09f), trackShape)
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                options.forEachIndexed { idx, option ->
                    TvSegmentedChipButton(
                        label = labelProvider(option),
                        isSelected = option == selected,
                        enabled = isAllowed(option),
                        swatch = swatchProvider?.invoke(option),
                        onClick = { onSelected(option) },
                        modifier = Modifier
                            .weight(1f)
                            .focusProperties {
                                if (idx == firstEnabledIdx && masterFocus != null) left = masterFocus
                                if (idx == lastEnabledIdx) right = FocusRequester.Cancel
                            }
                    )
                }
            }
        }
        if (showDivider) {
            HorizontalDivider(thickness = 0.5.dp, color = Color.White.copy(alpha = 0.08f), modifier = Modifier.padding(horizontal = 16.dp))
        }
    }
}

@Composable
fun TvSegmentedChipButton(
    label: String,
    isSelected: Boolean,
    enabled: Boolean = true,
    swatch: Color? = null,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    var focused by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(8.dp)
    val bg = when {
        !enabled -> Color.Transparent
        focused -> Color.White
        isSelected -> Color.White.copy(alpha = 0.16f)
        else -> Color.Transparent
    }
    val fg = when {
        !enabled -> Color.White.copy(alpha = 0.28f)
        focused -> Color(0xFF0B0B0F)
        isSelected -> Color.White
        else -> Color.White.copy(alpha = 0.68f)
    }
    Row(
        modifier = modifier
            .height(38.dp)
            .clip(shape)
            .background(bg, shape)
            .then(
                if (isSelected && !focused && enabled) {
                    Modifier.border(0.75.dp, Color.White.copy(alpha = 0.26f), shape)
                } else Modifier
            )
            .tvClickable(
                shape = shape,
                enabled = enabled,
                focusedScale = 1.015f,
                pressScale = 0.98f,
                unfocusedBorderWidth = 0.dp,
                unfocusedBorderColor = Color.Transparent,
                focusedBorderWidth = 0.dp,
                focusedElevation = 0.dp,
                onFocusChange = { focused = it },
                onClick = onClick
            )
            .padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally)
    ) {
        if (swatch != null) {
            Box(
                modifier = Modifier
                    .size(9.dp)
                    .clip(CircleShape)
                    .background(swatch)
                    .border(0.5.dp, if (focused) Color(0xFF0B0B0F).copy(alpha = 0.4f) else Color.White.copy(alpha = 0.45f), CircleShape)
            )
        }
        Text(
            text = label,
            style = TextStyle(
                fontFamily = AppFontFamily,
                fontWeight = if (focused || isSelected) FontWeight.Medium else FontWeight.Normal,
                fontSize = 13.5.sp,
                fontFeatureSettings = "tnum",
                color = fg
            ),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun TvSettingsPhoneBannerCard(
    title: String,
    subtitle: String,
    buttonText: String = "Open QR",
    onOpenQr: () -> Unit,
    modifier: Modifier = Modifier
) {
    val masterFocus = LocalTvSettingsMasterFocusRequester.current
    var focused by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(14.dp)
    val bg = if (focused) Color.White else Color.White.copy(alpha = 0.055f)
    val fg = if (focused) Color(0xFF0B0B0F) else Color.White.copy(alpha = 0.94f)
    val subFg = if (focused) Color(0xFF0B0B0F).copy(alpha = 0.68f) else Color.White.copy(alpha = 0.58f)

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(bg, shape)
            .border(0.5.dp, Color.White.copy(alpha = if (focused) 1f else 0.12f), shape)
            .focusProperties {
                if (masterFocus != null) left = masterFocus
                right = FocusRequester.Cancel
            }
            .tvClickable(
                shape = shape,
                focusedScale = 1.01f,
                pressScale = 0.985f,
                unfocusedBorderWidth = 0.dp,
                unfocusedBorderColor = Color.Transparent,
                focusedBorderWidth = 0.dp,
                focusedElevation = 0.dp,
                onFocusChange = { focused = it },
                onClick = onOpenQr
            )
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(if (focused) Color(0xFF0B0B0F).copy(alpha = 0.10f) else Color.White.copy(alpha = 0.08f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(imageVector = Icons.Outlined.QrCode2, contentDescription = null, tint = fg, modifier = Modifier.size(20.dp))
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(text = title, style = TextStyle(fontFamily = AppFontFamily, fontWeight = FontWeight.Medium, fontSize = 15.sp, color = fg), maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(text = subtitle, style = TextStyle(fontFamily = AppFontFamily, fontSize = 13.sp, lineHeight = 18.sp, color = subFg), maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(8.dp))
                .background(if (focused) Color(0xFF0B0B0F) else Color.White.copy(alpha = 0.12f))
                .padding(horizontal = 12.dp, vertical = 7.dp)
        ) {
            Text(
                text = buttonText,
                style = TextStyle(fontFamily = AppFontFamily, fontWeight = FontWeight.Medium, fontSize = 13.sp, color = Color.White),
                maxLines = 1
            )
        }
    }
}

@Composable
fun TvSettingsTextInputDialog(
    title: String,
    subtitle: String,
    initialValue: String = "",
    placeholder: String,
    confirmText: String = "Save",
    isSecret: Boolean = false,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val isAmoled = LocalAmoledMode.current
    val moodColor = rememberHeroMoodGlassColor(label = "tvTextInputMood")
    val keyboard = LocalSoftwareKeyboardController.current
    val inputFocus = remember { FocusRequester() }
    var text by remember { mutableStateOf(initialValue) }

    LaunchedEffect(Unit) {
        withFrameNanos { }
        runCatching { inputFocus.requestFocus(); keyboard?.show() }
    }

    DisposableEffect(title) {
        val token = com.euthopiar.tv.ecosystem.TvEcosystemBridge.registerInputTarget(hint = title) { incoming ->
            text = incoming
        }
        onDispose { com.euthopiar.tv.ecosystem.TvEcosystemBridge.unregisterInputTarget(token) }
    }

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false, dismissOnBackPress = true)) {
        ApplyDialogWindowBlur()
        CompositionLocalProvider(LocalTvContentFocusMemory provides null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.72f))
                    .onPreviewKeyEvent { ev ->
                        if (ev.type == KeyEventType.KeyUp && (ev.key == Key.Back || ev.key == Key.Escape)) {
                            onDismiss(); true
                        } else false
                    }
                    .focusGroup(),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    modifier = Modifier
                        .widthIn(min = 480.dp, max = 580.dp)
                        .heroMoodGlassSurface(shape = RoundedCornerShape(24.dp), moodColor = moodColor, isAmoled = isAmoled, solidAlpha = 0.94f, useWindowBlurTranslucentFill = true)
                        .padding(26.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Text(text = title, style = TextStyle(fontFamily = AppFontFamily, fontWeight = FontWeight.Medium, fontSize = 20.sp, color = Color.White))
                    Text(text = subtitle, style = TextStyle(fontFamily = AppFontFamily, fontSize = 13.5.sp, lineHeight = 19.sp, color = Color.White.copy(alpha = 0.64f)))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color.White.copy(alpha = 0.08f))
                            .border(0.75.dp, Color.White.copy(alpha = 0.24f), RoundedCornerShape(10.dp))
                            .padding(horizontal = 14.dp, vertical = 12.dp)
                    ) {
                        if (text.isEmpty()) {
                            Text(text = placeholder, style = TextStyle(fontFamily = AppFontFamily, fontSize = 15.sp, color = Color.White.copy(alpha = 0.40f)))
                        }
                        BasicTextField(
                            value = text,
                            onValueChange = { text = it },
                            singleLine = true,
                            cursorBrush = SolidColor(Color.White),
                            visualTransformation = if (isSecret) PasswordVisualTransformation() else VisualTransformation.None,
                            textStyle = TextStyle(fontFamily = AppFontFamily, fontSize = 15.sp, color = Color.White),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                            keyboardActions = KeyboardActions(onDone = { keyboard?.hide(); onConfirm(text.trim()) }),
                            modifier = Modifier.fillMaxWidth().focusRequester(inputFocus)
                        )
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                        TvDialogPillButton(text = "Cancel", isPrimary = false, onClick = onDismiss)
                        Spacer(modifier = Modifier.width(10.dp))
                        TvDialogPillButton(text = confirmText, isPrimary = true, onClick = { keyboard?.hide(); onConfirm(text.trim()) })
                    }
                }
            }
        }
    }
}
