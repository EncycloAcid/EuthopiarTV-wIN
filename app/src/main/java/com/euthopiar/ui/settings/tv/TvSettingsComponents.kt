package com.euthopiar.ui.settings.tv

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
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
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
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
import com.euthopiar.ui.components.TvModalButtonRow
import com.euthopiar.ui.components.TvModalGlassContainer
import com.euthopiar.ui.components.tvClickable
import com.euthopiar.ui.components.tvToggleable
import com.euthopiar.ui.icons.LucideIcons
import com.euthopiar.ui.theme.AppFontFamily
import com.euthopiar.ui.theme.EuthopiarMotionTokens
import com.euthopiar.ui.theme.HairlineWidth
import com.euthopiar.ui.theme.LocalReduceMotion

enum class TvSettingsCategory(
    val route: String,
    val title: String,
    val subtitle: String,
    val icon: ImageVector
) {
    PLAYBACK("settings/playback", "Playback", "4K quality, passthrough & subtitles", LucideIcons.Play),
    APPEARANCE("settings/appearance", "Appearance", "OLED display, cards & region", LucideIcons.NightMode),
    INTEGRATIONS("settings/integrations", "Integrations", "Google Cloud, Debrid, Trakt & Simkl", LucideIcons.Share),
    PLUGINS("settings/plugins", "Plugins & Addons", "Repos, Stremio addons & scrapers", LucideIcons.Extension),
    PHONE_COMPANION("settings/phone_companion", "Phone Companion", "Mobile remote, handoff & config sync", LucideIcons.Phone),
    STORAGE("settings/storage", "Storage & Cache", "Disk usage, cache & backup", LucideIcons.Download),
    UPDATES("settings/updates", "Updates", "OTA releases & changelog", LucideIcons.Upgrade),
    ABOUT("settings/about", "About", "Version, support QR & privacy", LucideIcons.Info);

    companion object {
        fun fromRoute(route: String?): TvSettingsCategory =
            entries.firstOrNull { route != null && route.startsWith(it.route) } ?: PLAYBACK
    }
}

class TvSettingsDetailFocusMemory {
    private val bucketRequesters = mutableMapOf<String, LinkedHashMap<String, FocusRequester>>()
    private val lastFocusedKeys = mutableMapOf<String, String>()
    private val scrollOffsets = mutableStateMapOf<String, Int>()

    fun register(bucket: String, itemKey: String, requester: FocusRequester) {
        bucketRequesters.getOrPut(bucket) { LinkedHashMap() }[itemKey] = requester
    }

    fun unregister(bucket: String, itemKey: String, requester: FocusRequester) {
        val map = bucketRequesters[bucket] ?: return
        if (map[itemKey] === requester) {
            map.remove(itemKey)
        }
        if (map.isEmpty()) {
            bucketRequesters.remove(bucket)
        }
    }

    fun recordFocus(bucket: String, itemKey: String) {
        lastFocusedKeys[bucket] = itemKey
    }

    fun requesterForBucket(bucket: String): FocusRequester? {
        val map = bucketRequesters[bucket] ?: return null
        val savedKey = lastFocusedKeys[bucket]
        return if (savedKey != null) {
            map[savedKey] ?: map.values.firstOrNull()
        } else {
            map.values.firstOrNull()
        }
    }

    fun scrollOffsetFor(bucket: String): Int = scrollOffsets[bucket] ?: 0

    fun saveScrollOffset(bucket: String, offset: Int) {
        scrollOffsets[bucket] = offset
    }
}

val LocalTvSettingsDetailFocusMemory = compositionLocalOf<TvSettingsDetailFocusMemory?> { null }
val LocalTvSettingsDetailBucket = compositionLocalOf<String?> { null }
val LocalTvSettingsDetailHasFocus = compositionLocalOf<Boolean> { false }
val LocalTvSettingsDetailScrollState = compositionLocalOf<ScrollState?> { null }

@Composable
fun Modifier.trackTvSettingsDetailFocus(itemKey: String): Modifier {
    val memory = LocalTvSettingsDetailFocusMemory.current ?: return this
    val bucket = LocalTvSettingsDetailBucket.current ?: return this
    val requester = remember(bucket, itemKey) { FocusRequester() }
    DisposableEffect(memory, bucket, itemKey, requester) {
        memory.register(bucket, itemKey, requester)
        onDispose {
            memory.unregister(bucket, itemKey, requester)
        }
    }
    return this
        .focusRequester(requester)
        .onFocusChanged { state ->
            if (state.isFocused) {
                memory.recordFocus(bucket, itemKey)
            }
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
                fontWeight = FontWeight.SemiBold,
                fontSize = 16.sp,
                color = Color.White.copy(alpha = 0.68f)
            )
        )
        Spacer(modifier = Modifier.height(8.dp))
        HorizontalDivider(thickness = HairlineWidth, color = Color.White.copy(alpha = 0.08f))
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
    val isDesktop = com.euthopiar.ui.navigation.NavChrome.desktopChrome
    val masterFocus = LocalTvSettingsMasterFocusRequester.current
    val detailScroll = LocalTvSettingsDetailScrollState.current
    val backInteraction = remember { MutableInteractionSource() }
    val backHovered by backInteraction.collectIsHoveredAsState()
    var backFocused by remember { mutableStateOf(false) }
    val backActive = backFocused || (isDesktop && backHovered)
    val backShape = if (isDesktop) com.euthopiar.ui.theme.LauncherStyle.ControlShape else CircleShape
    val backFocusRequester = remember { FocusRequester() }
    val backBg = when {
        isDesktop -> if (backActive) com.euthopiar.ui.theme.LauncherStyle.SurfaceHover else com.euthopiar.ui.theme.LauncherStyle.SurfaceElevated
        backFocused -> Color.White
        else -> Color.White.copy(alpha = 0.08f)
    }
    val backFg = if (!isDesktop && backFocused) Color(0xFF0B0B0F) else Color.White.copy(alpha = 0.90f)

    LaunchedEffect(Unit) {
        detailScroll?.scrollTo(0)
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
                    .defaultMinSize(minHeight = if (isDesktop) 40.dp else 48.dp)
                    .clip(backShape)
                    .background(backBg, backShape)
                    .then(
                        if (isDesktop) {
                            Modifier
                                .border(
                                    1.dp,
                                    if (backActive) com.euthopiar.ui.theme.LauncherStyle.BorderActive else com.euthopiar.ui.theme.LauncherStyle.BorderSubtle,
                                    backShape
                                )
                                .hoverable(backInteraction)
                        } else {
                            Modifier
                        }
                    )
                    .focusRequester(backFocusRequester)
                    .focusProperties {
                        up = FocusRequester.Cancel
                        if (masterFocus != null) left = masterFocus
                    }
                    .tvClickable(
                        shape = backShape,
                        focusedScale = EuthopiarMotionTokens.ControlFocusScale,
                        pressScale = EuthopiarMotionTokens.KeyPressRecoilScale,
                        unfocusedBorderWidth = 0.dp,
                        unfocusedBorderColor = Color.Transparent,
                        focusedBorderWidth = 0.dp,
                        focusedElevation = 0.dp,
                        onFocusChange = { backFocused = it },
                        onClick = onBack
                    )
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = LucideIcons.ArrowBack,
                    contentDescription = "Back to $parentLabel",
                    tint = backFg,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = parentLabel,
                    style = TextStyle(
                        fontFamily = AppFontFamily,
                        fontWeight = FontWeight.Medium,
                        fontSize = if (isDesktop) 14.sp else 16.sp,
                        color = backFg
                    ),
                    maxLines = 1
                )
            }
            trailing?.invoke()
        }
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = title,
                style = TextStyle(fontFamily = AppFontFamily, fontWeight = FontWeight.Medium, fontSize = 22.sp, color = Color.White),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = TextStyle(fontFamily = AppFontFamily, fontSize = if (isDesktop) 14.sp else 16.sp, lineHeight = 20.sp, color = Color.White.copy(alpha = 0.64f)),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        HorizontalDivider(thickness = HairlineWidth, color = Color.White.copy(alpha = 0.10f))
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
    val isDesktop = com.euthopiar.ui.navigation.NavChrome.desktopChrome
    val masterFocus = LocalTvSettingsMasterFocusRequester.current
    val interaction = remember { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()
    var focused by remember { mutableStateOf(false) }
    val active = (focused || (isDesktop && hovered)) && enabled
    val shape = if (isDesktop) com.euthopiar.ui.theme.LauncherStyle.ControlShape else RoundedCornerShape(12.dp)
    val bgColor = when {
        isDesktop && active -> com.euthopiar.ui.theme.LauncherStyle.SurfaceHover
        isDesktop && isSelected -> com.euthopiar.ui.theme.LauncherStyle.SurfaceElevated
        isDesktop -> Color.Transparent
        focused -> Color.White
        isSelected -> Color.White.copy(alpha = 0.08f)
        else -> Color.Transparent
    }
    val invertedColors = !isDesktop && focused
    val titleColor = if (invertedColors) Color(0xFF0B0B0F) else Color.White.copy(alpha = if (enabled) 0.94f else 0.40f)
    val subColor = if (invertedColors) Color(0xFF0B0B0F).copy(alpha = 0.72f) else Color.White.copy(alpha = if (enabled) 0.62f else 0.30f)

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = if (isDesktop) 50.dp else 56.dp)
                .alpha(if (enabled) 1f else 0.50f)
                .clip(shape)
                .background(bgColor, shape)
                .then(
                    if (isDesktop) {
                        Modifier
                            .border(
                                1.dp,
                                if (active) com.euthopiar.ui.theme.LauncherStyle.BorderControl else Color.Transparent,
                                shape
                            )
                            .hoverable(interaction, enabled = enabled)
                    } else {
                        Modifier
                    }
                )
                .trackTvSettingsDetailFocus("action:$title")
                .focusProperties {
                    if (masterFocus != null) left = masterFocus
                }
                .tvClickable(
                    shape = shape,
                    enabled = enabled,
                    focusedScale = EuthopiarMotionTokens.ControlFocusScale,
                    pressScale = EuthopiarMotionTokens.KeyPressRecoilScale,
                    unfocusedBorderWidth = 0.dp,
                    unfocusedBorderColor = Color.Transparent,
                    focusedBorderWidth = 0.dp,
                    focusedElevation = 0.dp,
                    onFocusChange = { focused = it },
                    onClick = onClick
                )
                .padding(horizontal = 16.dp, vertical = if (isDesktop) 12.dp else 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = title,
                    style = TextStyle(fontFamily = AppFontFamily, fontWeight = FontWeight.Medium, fontSize = if (isDesktop) 15.sp else 17.sp, color = titleColor),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        style = TextStyle(fontFamily = AppFontFamily, fontSize = if (isDesktop) 13.sp else 16.sp, lineHeight = if (isDesktop) 18.sp else 22.sp, color = subColor),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            if (trailing != null) {
                trailing(invertedColors)
            } else {
                TvSettingsActionTrailing(
                    valueText = valueText,
                    showChevron = showChevron,
                    isSelected = isSelected,
                    focused = invertedColors
                )
            }
        }
        if (showDivider && !invertedColors) {
            HorizontalDivider(
                thickness = HairlineWidth,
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
                    fontSize = if (com.euthopiar.ui.navigation.NavChrome.desktopChrome) 13.sp else 16.sp,
                    fontFeatureSettings = "tnum",
                    color = if (focused) Color(0xFF0B0B0F) else Color.White.copy(alpha = 0.78f)
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (isSelected) {
            Icon(
                imageVector = LucideIcons.Check,
                contentDescription = "Selected",
                tint = if (focused) Color(0xFF0B0B0F) else Color.White,
                modifier = Modifier.size(20.dp)
            )
        } else if (showChevron) {
            Icon(
                imageVector = LucideIcons.ChevronRight,
                contentDescription = null,
                tint = if (focused) Color(0xFF0B0B0F) else Color.White.copy(alpha = 0.42f),
                modifier = Modifier.size(20.dp)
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
    val isDesktop = com.euthopiar.ui.navigation.NavChrome.desktopChrome
    val masterFocus = LocalTvSettingsMasterFocusRequester.current
    val interaction = remember { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()
    var focused by remember { mutableStateOf(false) }
    val active = (focused || (isDesktop && hovered)) && enabled
    val shape = if (isDesktop) com.euthopiar.ui.theme.LauncherStyle.ControlShape else RoundedCornerShape(12.dp)
    val bgColor = when {
        isDesktop && active -> com.euthopiar.ui.theme.LauncherStyle.SurfaceHover
        isDesktop -> Color.Transparent
        focused -> Color.White
        else -> Color.Transparent
    }
    val invertedColors = !isDesktop && focused
    val titleColor = if (invertedColors) Color(0xFF0B0B0F) else Color.White.copy(alpha = if (enabled) 0.94f else 0.40f)
    val subColor = if (invertedColors) Color(0xFF0B0B0F).copy(alpha = 0.72f) else Color.White.copy(alpha = if (enabled) 0.62f else 0.30f)

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = if (isDesktop) 50.dp else 56.dp)
                .alpha(if (enabled) 1f else 0.50f)
                .clip(shape)
                .background(bgColor, shape)
                .then(
                    if (isDesktop) {
                        Modifier
                            .border(
                                1.dp,
                                if (active) com.euthopiar.ui.theme.LauncherStyle.BorderControl else Color.Transparent,
                                shape
                            )
                            .hoverable(interaction, enabled = enabled)
                    } else {
                        Modifier
                    }
                )
                .trackTvSettingsDetailFocus("toggle:$title")
                .focusProperties {
                    if (masterFocus != null) left = masterFocus
                }
                .tvToggleable(
                    value = checked,
                    onValueChange = onCheckedChange,
                    shape = shape,
                    enabled = enabled,
                    focusedScale = EuthopiarMotionTokens.ControlFocusScale,
                    pressScale = EuthopiarMotionTokens.KeyPressRecoilScale,
                    unfocusedBorderWidth = 0.dp,
                    unfocusedBorderColor = Color.Transparent,
                    focusedBorderWidth = 0.dp,
                    focusedElevation = 0.dp,
                    onFocusChange = { focused = it }
                )
                .padding(horizontal = 16.dp, vertical = if (isDesktop) 12.dp else 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = title,
                    style = TextStyle(fontFamily = AppFontFamily, fontWeight = FontWeight.Medium, fontSize = if (isDesktop) 15.sp else 17.sp, color = titleColor),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        style = TextStyle(fontFamily = AppFontFamily, fontSize = if (isDesktop) 13.sp else 16.sp, lineHeight = if (isDesktop) 18.sp else 22.sp, color = subColor),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            TvVisualSwitchTrack(checked = checked, parentFocused = invertedColors)
        }
        if (showDivider && !invertedColors) {
            HorizontalDivider(
                thickness = HairlineWidth,
                color = Color.White.copy(alpha = 0.08f),
                modifier = Modifier.padding(horizontal = 16.dp)
            )
        }
    }
}

@Composable
private fun TvVisualSwitchTrack(checked: Boolean, parentFocused: Boolean) {
    val reduceMotion = LocalReduceMotion.current
    val density = LocalDensity.current
    val travelPx = remember(density) { with(density) { 20.dp.toPx() } }
    val knobOffsetPx by animateFloatAsState(
        targetValue = if (checked) travelPx else 0f,
        animationSpec = if (reduceMotion) snap() else spring(dampingRatio = 0.88f, stiffness = 480f),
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
        Box(
            modifier = Modifier
                .graphicsLayer { translationX = knobOffsetPx }
                .size(20.dp)
                .clip(CircleShape)
                .background(knobColor)
        )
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
    val clampedValue = value.coerceIn(min, max)
    val canDecrease = enabled && clampedValue > min
    val canIncrease = enabled && clampedValue < max

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 64.dp)
                .alpha(if (enabled) 1f else 0.48f)
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = title,
                    style = TextStyle(fontFamily = AppFontFamily, fontWeight = FontWeight.Medium, fontSize = 17.sp, color = Color.White.copy(alpha = 0.94f)),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        style = TextStyle(fontFamily = AppFontFamily, fontSize = 16.sp, lineHeight = 22.sp, color = Color.White.copy(alpha = 0.62f)),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                TvStepperIconPill(
                    icon = LucideIcons.Remove,
                    contentDescription = "Decrease $title",
                    rowEnabled = enabled,
                    canStep = canDecrease,
                    onClick = { onValueChange((clampedValue - step).coerceIn(min, max)) },
                    modifier = Modifier
                        .trackTvSettingsDetailFocus("stepper:$title:minus")
                        .focusRequester(minusFocus)
                        .focusProperties {
                            if (masterFocus != null) left = masterFocus
                            right = plusFocus
                        }
                )
                Text(
                    text = "$clampedValue$unit",
                    style = TextStyle(fontFamily = AppFontFamily, fontWeight = FontWeight.Medium, fontSize = 17.sp, fontFeatureSettings = "tnum", color = Color.White),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.widthIn(min = 68.dp)
                )
                TvStepperIconPill(
                    icon = LucideIcons.Add,
                    contentDescription = "Increase $title",
                    rowEnabled = enabled,
                    canStep = canIncrease,
                    onClick = { onValueChange((clampedValue + step).coerceIn(min, max)) },
                    modifier = Modifier
                        .trackTvSettingsDetailFocus("stepper:$title:plus")
                        .focusRequester(plusFocus)
                        .focusProperties {
                            left = minusFocus
                            right = FocusRequester.Cancel
                        }
                )
            }
        }
        if (showDivider) {
            HorizontalDivider(thickness = HairlineWidth, color = Color.White.copy(alpha = 0.08f), modifier = Modifier.padding(horizontal = 16.dp))
        }
    }
}

@Composable
private fun TvStepperIconPill(
    icon: ImageVector,
    contentDescription: String,
    rowEnabled: Boolean,
    canStep: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    var focused by remember { mutableStateOf(false) }
    val shape = CircleShape
    val bg = when {
        focused && canStep -> Color.White
        focused && !canStep -> Color.White.copy(alpha = 0.16f)
        canStep -> Color.White.copy(alpha = 0.10f)
        else -> Color.White.copy(alpha = 0.04f)
    }
    val tint = when {
        focused && canStep -> Color(0xFF0B0B0F)
        else -> Color.White
    }
    Box(
        modifier = modifier
            .size(48.dp)
            .clip(shape)
            .background(bg, shape)
            .then(
                when {
                    focused && !canStep -> Modifier.border(1.5.dp, Color.White.copy(alpha = 0.85f), shape)
                    !focused -> Modifier.border(HairlineWidth, Color.White.copy(alpha = if (canStep) 0.16f else 0.08f), shape)
                    else -> Modifier
                }
            )
            .tvClickable(
                shape = shape,
                enabled = rowEnabled,
                focusedScale = EuthopiarMotionTokens.ControlFocusScale,
                pressScale = if (canStep) EuthopiarMotionTokens.KeyPressRecoilScale else 1f,
                unfocusedBorderWidth = 0.dp,
                unfocusedBorderColor = Color.Transparent,
                focusedBorderWidth = 0.dp,
                focusedElevation = 0.dp,
                onFocusChange = { focused = it },
                onClick = { if (canStep) onClick() }
            ),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier
                .size(18.dp)
                .alpha(if (canStep) 1f else 0.38f)
        )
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
    val trackShape = RoundedCornerShape(14.dp)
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
                    style = TextStyle(fontFamily = AppFontFamily, fontWeight = FontWeight.Medium, fontSize = 17.sp, color = Color.White.copy(alpha = 0.94f)),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        style = TextStyle(fontFamily = AppFontFamily, fontSize = 16.sp, lineHeight = 22.sp, color = Color.White.copy(alpha = 0.62f)),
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
                    .border(HairlineWidth, Color.White.copy(alpha = 0.09f), trackShape)
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                options.forEachIndexed { idx, option ->
                    val optionLabel = labelProvider(option)
                    TvSegmentedChipButton(
                        label = optionLabel,
                        isSelected = option == selected,
                        enabled = isAllowed(option),
                        swatch = swatchProvider?.invoke(option),
                        onClick = { onSelected(option) },
                        modifier = Modifier
                            .weight(1f)
                            .then(
                                if (isAllowed(option)) {
                                    Modifier.trackTvSettingsDetailFocus("segment:$title:$idx:$optionLabel")
                                } else Modifier
                            )
                            .focusProperties {
                                if (idx == firstEnabledIdx && masterFocus != null) left = masterFocus
                                if (idx == lastEnabledIdx) right = FocusRequester.Cancel
                            }
                    )
                }
            }
        }
        if (showDivider) {
            HorizontalDivider(thickness = HairlineWidth, color = Color.White.copy(alpha = 0.08f), modifier = Modifier.padding(horizontal = 16.dp))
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
    val shape = RoundedCornerShape(10.dp)
    val bg = when {
        !enabled -> Color.Transparent
        focused -> Color.White
        isSelected -> Color.White.copy(alpha = 0.16f)
        else -> Color.Transparent
    }
    val fg = when {
        !enabled -> Color.White.copy(alpha = 0.34f)
        focused -> Color(0xFF0B0B0F)
        isSelected -> Color.White
        else -> Color.White.copy(alpha = 0.74f)
    }
    Row(
        modifier = modifier
            .defaultMinSize(minHeight = 48.dp)
            .clip(shape)
            .background(bg, shape)
            .then(
                if (isSelected && !focused && enabled) {
                    Modifier.border(HairlineWidth, Color.White.copy(alpha = 0.26f), shape)
                } else Modifier
            )
            .tvClickable(
                shape = shape,
                enabled = enabled,
                focusedScale = EuthopiarMotionTokens.ControlFocusScale,
                pressScale = EuthopiarMotionTokens.KeyPressRecoilScale,
                unfocusedBorderWidth = 0.dp,
                unfocusedBorderColor = Color.Transparent,
                focusedBorderWidth = 0.dp,
                focusedElevation = 0.dp,
                onFocusChange = { focused = it },
                onClick = onClick
            )
            .padding(horizontal = 6.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally)
    ) {
        if (swatch != null) {
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(swatch)
                    .border(HairlineWidth, if (focused) Color(0xFF0B0B0F).copy(alpha = 0.4f) else Color.White.copy(alpha = 0.45f), CircleShape)
            )
        }
        Text(
            text = label,
            style = TextStyle(
                fontFamily = AppFontFamily,
                fontWeight = if (focused || isSelected) FontWeight.Medium else FontWeight.Normal,
                fontSize = 16.sp,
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
    val subFg = if (focused) Color(0xFF0B0B0F).copy(alpha = 0.72f) else Color.White.copy(alpha = 0.64f)

    Row(
        modifier = modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 64.dp)
            .clip(shape)
            .background(bg, shape)
            .border(HairlineWidth, Color.White.copy(alpha = if (focused) 1f else 0.12f), shape)
            .trackTvSettingsDetailFocus("banner:$title")
            .focusProperties {
                if (masterFocus != null) left = masterFocus
                right = FocusRequester.Cancel
            }
            .tvClickable(
                shape = shape,
                focusedScale = EuthopiarMotionTokens.ControlFocusScale,
                pressScale = EuthopiarMotionTokens.KeyPressRecoilScale,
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
                .size(44.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(if (focused) Color(0xFF0B0B0F).copy(alpha = 0.10f) else Color.White.copy(alpha = 0.08f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(imageVector = LucideIcons.QrCode, contentDescription = null, tint = fg, modifier = Modifier.size(22.dp))
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(text = title, style = TextStyle(fontFamily = AppFontFamily, fontWeight = FontWeight.Medium, fontSize = 17.sp, color = fg), maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(text = subtitle, style = TextStyle(fontFamily = AppFontFamily, fontSize = 16.sp, lineHeight = 22.sp, color = subFg), maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
        Box(
            modifier = Modifier
                .clip(CircleShape)
                .background(if (focused) Color(0xFF0B0B0F) else Color.White.copy(alpha = 0.12f))
                .padding(horizontal = 16.dp, vertical = 10.dp)
        ) {
            Text(
                text = buttonText,
                style = TextStyle(fontFamily = AppFontFamily, fontWeight = FontWeight.Medium, fontSize = 16.sp, color = Color.White),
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
    val keyboard = LocalSoftwareKeyboardController.current
    val inputFocus = remember { FocusRequester() }
    val cancelFocus = remember { FocusRequester() }
    val confirmFocus = remember { FocusRequester() }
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

    TvModalGlassContainer(
        onDismissRequest = onDismiss,
        maxWidth = 580.dp,
        contentPadding = PaddingValues(26.dp),
        initialFocusRequester = inputFocus,
        modifier = Modifier.widthIn(min = 480.dp, max = 580.dp)
    ) { dismiss ->
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(text = title, style = TextStyle(fontFamily = AppFontFamily, fontWeight = FontWeight.SemiBold, fontSize = 22.sp, color = Color.White))
            Text(text = subtitle, style = TextStyle(fontFamily = AppFontFamily, fontSize = 16.sp, lineHeight = 22.sp, color = Color.White.copy(alpha = 0.72f)))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 52.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color.White.copy(alpha = 0.08f))
                    .border(HairlineWidth, Color.White.copy(alpha = 0.24f), RoundedCornerShape(12.dp))
                    .padding(horizontal = 14.dp, vertical = 14.dp)
            ) {
                if (text.isEmpty()) {
                    Text(text = placeholder, style = TextStyle(fontFamily = AppFontFamily, fontSize = 16.sp, color = Color.White.copy(alpha = 0.44f)))
                }
                BasicTextField(
                    value = text,
                    onValueChange = { text = it },
                    singleLine = true,
                    cursorBrush = SolidColor(Color.White),
                    visualTransformation = if (isSecret) PasswordVisualTransformation() else VisualTransformation.None,
                    textStyle = TextStyle(fontFamily = AppFontFamily, fontSize = 16.sp, color = Color.White),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { keyboard?.hide(); onConfirm(text.trim()) }),
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(inputFocus)
                        .focusProperties { down = confirmFocus }
                )
            }
            TvModalButtonRow(
                confirmText = confirmText,
                onConfirm = { keyboard?.hide(); onConfirm(text.trim()) },
                dismissText = "Cancel",
                onDismiss = { keyboard?.hide(); dismiss() },
                cancelFocusRequester = cancelFocus,
                confirmFocusRequester = confirmFocus,
                upFocusTarget = inputFocus,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}
