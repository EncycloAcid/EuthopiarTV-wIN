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
    val isDesktop = com.euthopiar.ui.navigation.NavChrome.desktopChrome
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = if (isFirst) 8.dp else 24.dp, bottom = 8.dp)
    ) {
        Text(
            text = if (isDesktop) title.uppercase() else title,
            style = TextStyle(
                fontFamily = AppFontFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = if (isDesktop) 11.sp else 16.sp,
                letterSpacing = if (isDesktop) 0.6.sp else 0.sp,
                color = if (isDesktop) com.euthopiar.ui.theme.LauncherStyle.LabelGrey else Color.White.copy(alpha = 0.68f)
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
    val isDesktop = com.euthopiar.ui.navigation.NavChrome.desktopChrome
    val reduceMotion = LocalReduceMotion.current
    val density = LocalDensity.current
    val travelPx = remember(density, isDesktop) { with(density) { (if (isDesktop) 18.dp else 20.dp).toPx() } }
    val knobOffsetPx by animateFloatAsState(
        targetValue = if (checked) travelPx else 0f,
        animationSpec = if (reduceMotion) snap() else spring(dampingRatio = 0.88f, stiffness = 480f),
        label = "tvSwitchKnob"
    )
    val trackBg by animateColorAsState(
        targetValue = when {
            isDesktop && checked -> Color.White
            isDesktop -> com.euthopiar.ui.theme.LauncherStyle.SurfaceHover
            parentFocused && checked -> Color(0xFF0B0B0F)
            parentFocused -> Color(0xFF0B0B0F).copy(alpha = 0.20f)
            checked -> Color.White.copy(alpha = 0.84f)
            else -> Color.White.copy(alpha = 0.12f)
        },
        animationSpec = if (reduceMotion) snap() else tween(160),
        label = "tvSwitchTrack"
    )
    val knobColor = when {
        isDesktop && checked -> com.euthopiar.ui.theme.LauncherStyle.PrimaryInk
        isDesktop -> Color.White.copy(alpha = 0.65f)
        parentFocused && checked -> Color.White
        parentFocused -> Color(0xFF0B0B0F).copy(alpha = 0.72f)
        checked -> Color(0xFF0B0B0F)
        else -> Color.White.copy(alpha = 0.64f)
    }

    Box(
        modifier = Modifier
            .size(width = if (isDesktop) 40.dp else 46.dp, height = if (isDesktop) 22.dp else 26.dp)
            .clip(CircleShape)
            .background(trackBg, CircleShape)
            .then(
                if (isDesktop && !checked) {
                    Modifier.border(1.dp, com.euthopiar.ui.theme.LauncherStyle.BorderControl, CircleShape)
                } else {
                    Modifier
                }
            )
            .padding(if (isDesktop) 3.dp else 3.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        Box(
            modifier = Modifier
                .graphicsLayer { translationX = knobOffsetPx }
                .size(if (isDesktop) 16.dp else 20.dp)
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
    val isDesktop = com.euthopiar.ui.navigation.NavChrome.desktopChrome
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
                .defaultMinSize(minHeight = if (isDesktop) 54.dp else 64.dp)
                .alpha(if (enabled) 1f else 0.48f)
                .padding(horizontal = 16.dp, vertical = if (isDesktop) 12.dp else 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = title,
                    style = TextStyle(fontFamily = AppFontFamily, fontWeight = FontWeight.Medium, fontSize = if (isDesktop) 15.sp else 17.sp, color = Color.White.copy(alpha = 0.94f)),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        style = TextStyle(fontFamily = AppFontFamily, fontSize = if (isDesktop) 13.sp else 16.sp, lineHeight = if (isDesktop) 18.sp else 22.sp, color = Color.White.copy(alpha = 0.62f)),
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
                    style = TextStyle(fontFamily = AppFontFamily, fontWeight = FontWeight.Medium, fontSize = if (isDesktop) 14.sp else 17.sp, fontFeatureSettings = "tnum", color = Color.White),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.widthIn(min = if (isDesktop) 56.dp else 68.dp)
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
    val isDesktop = com.euthopiar.ui.navigation.NavChrome.desktopChrome
    val interaction = remember { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()
    var focused by remember { mutableStateOf(false) }
    val active = (focused || (isDesktop && hovered)) && canStep
    val shape = if (isDesktop) com.euthopiar.ui.theme.LauncherStyle.ControlShape else CircleShape
    val bg = when {
        isDesktop && active -> com.euthopiar.ui.theme.LauncherStyle.SurfaceHover
        isDesktop && canStep -> com.euthopiar.ui.theme.LauncherStyle.SurfaceElevated
        isDesktop -> Color.White.copy(alpha = 0.03f)
        focused && canStep -> Color.White
        focused && !canStep -> Color.White.copy(alpha = 0.16f)
        canStep -> Color.White.copy(alpha = 0.10f)
        else -> Color.White.copy(alpha = 0.04f)
    }
    val tint = when {
        !isDesktop && focused && canStep -> Color(0xFF0B0B0F)
        else -> Color.White
    }
    Box(
        modifier = modifier
            .size(if (isDesktop) 36.dp else 48.dp)
            .clip(shape)
            .background(bg, shape)
            .then(
                when {
                    isDesktop -> Modifier
                        .border(
                            1.dp,
                            when {
                                active -> com.euthopiar.ui.theme.LauncherStyle.BorderActive
                                canStep -> com.euthopiar.ui.theme.LauncherStyle.BorderControl
                                else -> com.euthopiar.ui.theme.LauncherStyle.BorderSubtle
                            },
                            shape
                        )
                        .hoverable(interaction, enabled = rowEnabled && canStep)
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
                .size(if (isDesktop) 16.dp else 18.dp)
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
    val isDesktop = com.euthopiar.ui.navigation.NavChrome.desktopChrome
    val masterFocus = LocalTvSettingsMasterFocusRequester.current
    val trackShape = if (isDesktop) com.euthopiar.ui.theme.LauncherStyle.ControlShape else RoundedCornerShape(14.dp)
    val firstEnabledIdx = options.indexOfFirst { isAllowed(it) }
    val lastEnabledIdx = options.indexOfLast { isAllowed(it) }
    Column(modifier = modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = if (isDesktop) 12.dp else 14.dp),
            verticalArrangement = Arrangement.spacedBy(if (isDesktop) 10.dp else 12.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = title,
                    style = TextStyle(fontFamily = AppFontFamily, fontWeight = FontWeight.Medium, fontSize = if (isDesktop) 15.sp else 17.sp, color = Color.White.copy(alpha = 0.94f)),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        style = TextStyle(fontFamily = AppFontFamily, fontSize = if (isDesktop) 13.sp else 16.sp, lineHeight = if (isDesktop) 18.sp else 22.sp, color = Color.White.copy(alpha = 0.62f)),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(trackShape)
                    .background(
                        if (isDesktop) com.euthopiar.ui.theme.LauncherStyle.RailBackground else Color.White.copy(alpha = 0.055f),
                        trackShape
                    )
                    .border(
                        if (isDesktop) 1.dp else HairlineWidth,
                        if (isDesktop) com.euthopiar.ui.theme.LauncherStyle.BorderSubtle else Color.White.copy(alpha = 0.09f),
                        trackShape
                    )
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(if (isDesktop) 4.dp else 6.dp)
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
    val isDesktop = com.euthopiar.ui.navigation.NavChrome.desktopChrome
    val interaction = remember { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()
    var focused by remember { mutableStateOf(false) }
    val shape = if (isDesktop) com.euthopiar.ui.theme.LauncherStyle.InnerShape else RoundedCornerShape(10.dp)
    val bg = when {
        !enabled -> Color.Transparent
        isDesktop && isSelected -> Color.White
        isDesktop && (hovered || focused) -> Color.White.copy(alpha = 0.08f)
        isDesktop -> Color.Transparent
        focused -> Color.White
        isSelected -> Color.White.copy(alpha = 0.16f)
        else -> Color.Transparent
    }
    val fg = when {
        !enabled -> Color.White.copy(alpha = 0.34f)
        isDesktop && isSelected -> com.euthopiar.ui.theme.LauncherStyle.PrimaryInk
        isDesktop && (hovered || focused) -> Color.White
        isDesktop -> Color.White.copy(alpha = 0.55f)
        focused -> Color(0xFF0B0B0F)
        isSelected -> Color.White
        else -> Color.White.copy(alpha = 0.74f)
    }
    Row(
        modifier = modifier
            .defaultMinSize(minHeight = if (isDesktop) 36.dp else 48.dp)
            .clip(shape)
            .background(bg, shape)
            .then(
                when {
                    isDesktop -> Modifier.hoverable(interaction, enabled = enabled)
                    isSelected && !focused && enabled -> Modifier.border(HairlineWidth, Color.White.copy(alpha = 0.26f), shape)
                    else -> Modifier
                }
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
            .padding(horizontal = 8.dp, vertical = if (isDesktop) 8.dp else 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally)
    ) {
        if (swatch != null) {
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(swatch)
                    .border(
                        HairlineWidth,
                        if ((isDesktop && isSelected) || (!isDesktop && focused)) Color(0xFF0B0B0F).copy(alpha = 0.4f) else Color.White.copy(alpha = 0.45f),
                        CircleShape
                    )
            )
        }
        Text(
            text = label,
            style = TextStyle(
                fontFamily = AppFontFamily,
                fontWeight = if (isSelected || focused) FontWeight.SemiBold else FontWeight.Medium,
                fontSize = if (isDesktop) 13.sp else 16.sp,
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
    val isDesktop = com.euthopiar.ui.navigation.NavChrome.desktopChrome
    val masterFocus = LocalTvSettingsMasterFocusRequester.current
    val interaction = remember { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()
    var focused by remember { mutableStateOf(false) }
    val active = focused || (isDesktop && hovered)
    val shape = if (isDesktop) RoundedCornerShape(8.dp) else RoundedCornerShape(14.dp)
    val bg = when {
        isDesktop -> if (active) com.euthopiar.ui.theme.LauncherStyle.SurfaceHover else com.euthopiar.ui.theme.LauncherStyle.SurfaceElevated
        focused -> Color.White
        else -> Color.White.copy(alpha = 0.055f)
    }
    val inverted = !isDesktop && focused
    val fg = if (inverted) Color(0xFF0B0B0F) else Color.White.copy(alpha = 0.94f)
    val subFg = if (inverted) Color(0xFF0B0B0F).copy(alpha = 0.72f) else Color.White.copy(alpha = 0.64f)

    Row(
        modifier = modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = if (isDesktop) 58.dp else 64.dp)
            .clip(shape)
            .background(bg, shape)
            .border(
                if (isDesktop) 1.dp else HairlineWidth,
                if (isDesktop) {
                    if (active) com.euthopiar.ui.theme.LauncherStyle.BorderActive else com.euthopiar.ui.theme.LauncherStyle.BorderSubtle
                } else {
                    Color.White.copy(alpha = if (focused) 1f else 0.12f)
                },
                shape
            )
            .then(if (isDesktop) Modifier.hoverable(interaction) else Modifier)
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
                .size(if (isDesktop) 40.dp else 44.dp)
                .clip(if (isDesktop) com.euthopiar.ui.theme.LauncherStyle.ControlShape else RoundedCornerShape(10.dp))
                .background(
                    when {
                        inverted -> Color(0xFF0B0B0F).copy(alpha = 0.10f)
                        isDesktop -> com.euthopiar.ui.theme.LauncherStyle.SurfaceBackground
                        else -> Color.White.copy(alpha = 0.08f)
                    }
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(imageVector = LucideIcons.QrCode, contentDescription = null, tint = fg, modifier = Modifier.size(20.dp))
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(text = title, style = TextStyle(fontFamily = AppFontFamily, fontWeight = FontWeight.Medium, fontSize = if (isDesktop) 15.sp else 17.sp, color = fg), maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(text = subtitle, style = TextStyle(fontFamily = AppFontFamily, fontSize = if (isDesktop) 13.sp else 16.sp, lineHeight = if (isDesktop) 18.sp else 22.sp, color = subFg), maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
        val btnShape = if (isDesktop) com.euthopiar.ui.theme.LauncherStyle.ControlShape else CircleShape
        Box(
            modifier = Modifier
                .clip(btnShape)
                .background(
                    when {
                        isDesktop -> if (active) Color.White else com.euthopiar.ui.theme.LauncherStyle.PrimaryFill
                        focused -> Color(0xFF0B0B0F)
                        else -> Color.White.copy(alpha = 0.12f)
                    }
                )
                .padding(horizontal = 14.dp, vertical = 8.dp)
        ) {
            Text(
                text = buttonText,
                style = TextStyle(
                    fontFamily = AppFontFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = if (isDesktop) 13.sp else 16.sp,
                    color = if (isDesktop) com.euthopiar.ui.theme.LauncherStyle.PrimaryInk else Color.White
                ),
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
    val isDesktop = com.euthopiar.ui.navigation.NavChrome.desktopChrome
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
        val inputShape = if (isDesktop) com.euthopiar.ui.theme.LauncherStyle.ControlShape else RoundedCornerShape(12.dp)
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(text = title, style = TextStyle(fontFamily = AppFontFamily, fontWeight = FontWeight.SemiBold, fontSize = if (isDesktop) 20.sp else 22.sp, color = Color.White))
            Text(text = subtitle, style = TextStyle(fontFamily = AppFontFamily, fontSize = if (isDesktop) 14.sp else 16.sp, lineHeight = 20.sp, color = Color.White.copy(alpha = 0.72f)))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = if (isDesktop) 44.dp else 52.dp)
                    .clip(inputShape)
                    .background(if (isDesktop) com.euthopiar.ui.theme.LauncherStyle.SurfaceElevated else Color.White.copy(alpha = 0.08f))
                    .border(
                        if (isDesktop) 1.dp else HairlineWidth,
                        if (isDesktop) com.euthopiar.ui.theme.LauncherStyle.BorderControl else Color.White.copy(alpha = 0.24f),
                        inputShape
                    )
                    .padding(horizontal = 14.dp, vertical = if (isDesktop) 11.dp else 14.dp)
            ) {
                if (text.isEmpty()) {
                    Text(text = placeholder, style = TextStyle(fontFamily = AppFontFamily, fontSize = if (isDesktop) 14.sp else 16.sp, color = Color.White.copy(alpha = 0.44f)))
                }
                BasicTextField(
                    value = text,
                    onValueChange = { text = it },
                    singleLine = true,
                    cursorBrush = SolidColor(Color.White),
                    visualTransformation = if (isSecret) PasswordVisualTransformation() else VisualTransformation.None,
                    textStyle = TextStyle(fontFamily = AppFontFamily, fontSize = if (isDesktop) 14.sp else 16.sp, color = Color.White),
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
