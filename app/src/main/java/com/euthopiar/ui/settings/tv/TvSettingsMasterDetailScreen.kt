package com.euthopiar.ui.settings.tv

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.gestures.BringIntoViewSpec
import androidx.compose.foundation.gestures.LocalBringIntoViewSpec
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.QrCode2
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.focusRestorer
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.euthopiar.data.profile.ProfileManager
import com.euthopiar.data.profile.UserProfile
import com.euthopiar.tv.companion.PortalSection
import com.euthopiar.tv.companion.TvCompanionQrDialog
import com.euthopiar.ui.components.tvClickable
import com.euthopiar.ui.navigation.LocalTvRailFocusRequester
import com.euthopiar.ui.navigation.LocalTvRailFocused
import com.euthopiar.ui.profile.ProfileAvatarImage
import com.euthopiar.ui.profile.TvProfileSwitcherDialog
import com.euthopiar.ui.settings.PluginManagerViewModel
import com.euthopiar.ui.settings.pages.StorageSettingsViewModel
import com.euthopiar.ui.theme.AppFontFamily
import com.euthopiar.ui.theme.Dimens
import com.euthopiar.ui.theme.LocalAmoledMode
import com.euthopiar.ui.theme.LocalReduceMotion
import com.euthopiar.ui.theme.euthopiarAmbientTvCanvas
import com.euthopiar.ui.theme.heroMoodGlassSurface
import com.euthopiar.ui.theme.rememberHeroMoodGlassColor
import com.euthopiar.ui.theme.rememberHeroMoodGlassColorState
import kotlinx.coroutines.launch

private enum class TvSettingsFocusPane { RAIL, SIDEBAR, DETAIL }

@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun TvSettingsMasterDetailScreen(
    initialCategory: TvSettingsCategory = TvSettingsCategory.PLAYBACK,
    isEmbeddedInTab: Boolean = true,
    onBack: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val isAmoled = LocalAmoledMode.current
    val moodColorState = rememberHeroMoodGlassColorState(label = "tvSettingsMood")
    val railFocusRequester = if (isEmbeddedInTab) LocalTvRailFocusRequester.current else null
    val isRailFocused = LocalTvRailFocused.current.value

    val profileManager = remember(context) { ProfileManager.getInstance(context) }
    val activeProfile by profileManager.activeProfile.collectAsState()
    val pluginViewModel: PluginManagerViewModel = viewModel()
    val storageViewModel: StorageSettingsViewModel = viewModel()

    var selectedCategory by rememberSaveable { mutableStateOf(initialCategory) }
    var isSearchMode by rememberSaveable { mutableStateOf(false) }
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var activeQrSection by remember { mutableStateOf<PortalSection?>(null) }
    var qrOpenedFromSidebar by remember { mutableStateOf(false) }
    var showProfileSwitcher by remember { mutableStateOf(false) }
    var activePane by remember { mutableStateOf(TvSettingsFocusPane.SIDEBAR) }

    val focusScope = rememberCoroutineScope()
    val masterFocusRequester = remember { FocusRequester() }
    val detailFocusRequester = remember { FocusRequester() }
    val profileFocusRequester = remember { FocusRequester() }
    val phoneQrFocusRequester = remember { FocusRequester() }

    LaunchedEffect(isRailFocused) {
        if (isRailFocused) activePane = TvSettingsFocusPane.RAIL
    }

    LaunchedEffect(Unit) {
        if (!isRailFocused) {
            withFrameNanos { }
            runCatching { masterFocusRequester.requestFocus() }
        }
    }

    BackHandler(enabled = !isEmbeddedInTab && onBack != null) { onBack?.invoke() }

    val startPadding = if (isEmbeddedInTab) Dimens.tvRailShowcaseStartInset else 32.dp

    Box(
        modifier = modifier
            .fillMaxSize()
            .euthopiarAmbientTvCanvas(isAmoled = isAmoled, accentTintProvider = { moodColorState.value })
            .testTag("tv_settings_master_detail")
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(start = startPadding, end = 28.dp, top = 20.dp, bottom = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(24.dp)
        ) {
            TvSettingsMasterPane(
                activeProfile = activeProfile, selectedCategory = selectedCategory, isSearchMode = isSearchMode,
                isPaneActive = activePane == TvSettingsFocusPane.SIDEBAR, isDetailActive = activePane == TvSettingsFocusPane.DETAIL,
                showBackButton = !isEmbeddedInTab && onBack != null, railFocusRequester = railFocusRequester,
                rightPaneFocusRequester = detailFocusRequester, masterFocusRequester = masterFocusRequester,
                profileFocusRequester = profileFocusRequester, phoneQrFocusRequester = phoneQrFocusRequester,
                onPaneFocused = { activePane = TvSettingsFocusPane.SIDEBAR }, onBack = { onBack?.invoke() },
                onOpenProfileSwitcher = { showProfileSwitcher = true }, onOpenSearch = { isSearchMode = true },
                onSelectCategory = { cat -> isSearchMode = false; selectedCategory = cat },
                onOpenPhoneSetup = { qrOpenedFromSidebar = true; activeQrSection = PortalSection.PLUGINS },
                modifier = Modifier.width(232.dp).fillMaxHeight()
            )
            TvSettingsDetailStage(
                selectedCategory = selectedCategory, isSearchMode = isSearchMode,
                isPaneActive = activePane == TvSettingsFocusPane.DETAIL, searchQuery = searchQuery,
                onSearchQueryChange = { searchQuery = it },
                onSelectCategory = { cat ->
                    isSearchMode = false
                    selectedCategory = cat
                    focusScope.launch { withFrameNanos { }; withFrameNanos { }; runCatching { detailFocusRequester.requestFocus() } }
                },
                onOpenQrPortal = { section -> qrOpenedFromSidebar = false; activeQrSection = section },
                onPaneFocused = { activePane = TvSettingsFocusPane.DETAIL },
                masterFocusRequester = masterFocusRequester, detailFocusRequester = detailFocusRequester,
                pluginViewModel = pluginViewModel, storageViewModel = storageViewModel,
                modifier = Modifier.weight(1f).fillMaxHeight()
            )
        }
    }

    TvSettingsMasterDialogsHost(
        activeQrSection = activeQrSection, qrOpenedFromSidebar = qrOpenedFromSidebar,
        showProfileSwitcher = showProfileSwitcher, phoneQrFocusRequester = phoneQrFocusRequester,
        detailFocusRequester = detailFocusRequester, profileFocusRequester = profileFocusRequester,
        pluginViewModel = pluginViewModel, storageViewModel = storageViewModel,
        onDismissQr = { activeQrSection = null }, onDismissProfileSwitcher = { showProfileSwitcher = false }
    )
}

@Composable
private fun TvSettingsMasterDialogsHost(
    activeQrSection: PortalSection?,
    qrOpenedFromSidebar: Boolean,
    showProfileSwitcher: Boolean,
    phoneQrFocusRequester: FocusRequester,
    detailFocusRequester: FocusRequester,
    profileFocusRequester: FocusRequester,
    pluginViewModel: PluginManagerViewModel,
    storageViewModel: StorageSettingsViewModel,
    onDismissQr: () -> Unit,
    onDismissProfileSwitcher: () -> Unit
) {
    val focusScope = rememberCoroutineScope()
    activeQrSection?.let { section ->
        TvCompanionQrDialog(
            initialSection = section,
            onDismiss = {
                val returnToSidebar = qrOpenedFromSidebar
                onDismissQr()
                focusScope.launch {
                    withFrameNanos { }
                    withFrameNanos { }
                    runCatching {
                        if (returnToSidebar) phoneQrFocusRequester.requestFocus() else detailFocusRequester.requestFocus()
                    }
                }
            },
            onChangesApplied = {
                pluginViewModel.loadPlugins()
                storageViewModel.refreshAllStorageTelemetry()
            }
        )
    }

    if (showProfileSwitcher) {
        TvProfileSwitcherDialog(
            onDismiss = {
                onDismissProfileSwitcher()
                focusScope.launch {
                    withFrameNanos { }
                    withFrameNanos { }
                    runCatching { profileFocusRequester.requestFocus() }
                }
            }
        )
    }
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
private fun TvSettingsMasterPane(
    activeProfile: UserProfile,
    selectedCategory: TvSettingsCategory,
    isSearchMode: Boolean,
    isPaneActive: Boolean,
    isDetailActive: Boolean,
    showBackButton: Boolean,
    railFocusRequester: FocusRequester?,
    rightPaneFocusRequester: FocusRequester,
    masterFocusRequester: FocusRequester,
    profileFocusRequester: FocusRequester,
    phoneQrFocusRequester: FocusRequester,
    onPaneFocused: () -> Unit,
    onBack: () -> Unit,
    onOpenProfileSwitcher: () -> Unit,
    onOpenSearch: () -> Unit,
    onSelectCategory: (TvSettingsCategory) -> Unit,
    onOpenPhoneSetup: () -> Unit,
    modifier: Modifier = Modifier
) {
    val reduceMotion = LocalReduceMotion.current
    val paneAlphaState = animateFloatAsState(
        targetValue = when {
            isPaneActive -> 1f
            isDetailActive -> 0.54f
            else -> 0.64f
        },
        animationSpec = if (reduceMotion) snap() else tween(180),
        label = "tvSettingsSidebarAlpha"
    )

    Column(
        modifier = modifier
            .graphicsLayer {
                alpha = paneAlphaState.value
                compositingStrategy = CompositingStrategy.ModulateAlpha
            }
            .onFocusChanged { if (it.hasFocus) onPaneFocused() }
            .focusRestorer()
            .focusGroup()
            .verticalScroll(rememberScrollState())
            .padding(vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        if (showBackButton) {
            TvSettingsBackHeader(onBack = onBack)
            Spacer(modifier = Modifier.height(4.dp))
        }

        TvMasterProfileHeroCard(
            profile = activeProfile,
            leftFocus = railFocusRequester,
            rightFocus = rightPaneFocusRequester,
            blockUp = !showBackButton,
            onClick = onOpenProfileSwitcher,
            modifier = Modifier.focusRequester(profileFocusRequester)
        )

        Spacer(modifier = Modifier.height(6.dp))
        TvMasterActionTile(
            title = "Search Settings", icon = Icons.Outlined.Search, isSelected = isSearchMode,
            showSelectionBar = isSearchMode && !isPaneActive, leftFocus = railFocusRequester,
            rightFocus = rightPaneFocusRequester, onClick = onOpenSearch,
            modifier = Modifier.then(if (isSearchMode) Modifier.focusRequester(masterFocusRequester) else Modifier).testTag("tv_settings_search_tab")
        )
        HorizontalDivider(thickness = 0.5.dp, color = Color.White.copy(alpha = 0.08f), modifier = Modifier.padding(vertical = 8.dp, horizontal = 8.dp))
        TvSettingsCategory.entries.forEach { cat ->
            val isSelected = !isSearchMode && selectedCategory == cat
            TvMasterActionTile(
                title = cat.title, icon = cat.icon, isSelected = isSelected,
                showSelectionBar = isSelected && !isPaneActive, leftFocus = railFocusRequester,
                rightFocus = rightPaneFocusRequester, onClick = { onSelectCategory(cat) },
                modifier = Modifier.then(if (isSelected) Modifier.focusRequester(masterFocusRequester) else Modifier).testTag("tv_settings_cat_${cat.name.lowercase()}")
            )
        }
        HorizontalDivider(thickness = 0.5.dp, color = Color.White.copy(alpha = 0.08f), modifier = Modifier.padding(vertical = 8.dp, horizontal = 8.dp))
        TvMasterActionTile(
            title = "Phone Setup (QR)", icon = Icons.Outlined.QrCode2, isSelected = false,
            showSelectionBar = false, leftFocus = railFocusRequester, rightFocus = rightPaneFocusRequester,
            blockDown = true, onClick = onOpenPhoneSetup,
            modifier = Modifier.focusRequester(phoneQrFocusRequester).testTag("tv_settings_phone_qr_shortcut")
        )
    }
}

@Composable
private fun TvSettingsBackHeader(onBack: () -> Unit) {
    var focused by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(10.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(38.dp)
            .clip(shape)
            .background(if (focused) Color.White else Color.White.copy(alpha = 0.06f), shape)
            .tvClickable(
                shape = shape,
                focusedScale = 1.015f,
                unfocusedBorderWidth = 0.dp,
                unfocusedBorderColor = Color.Transparent,
                focusedBorderWidth = 0.dp,
                focusedElevation = 0.dp,
                onFocusChange = { focused = it },
                onClick = onBack
            )
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Icon(imageVector = Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back", tint = if (focused) Color(0xFF0B0B0F) else Color.White, modifier = Modifier.size(16.dp))
        Text(text = "Back", style = TextStyle(fontFamily = AppFontFamily, fontWeight = FontWeight.Medium, fontSize = 14.sp, color = if (focused) Color(0xFF0B0B0F) else Color.White))
    }
}

@Composable
private fun TvMasterProfileHeroCard(
    profile: UserProfile,
    leftFocus: FocusRequester?,
    rightFocus: FocusRequester,
    blockUp: Boolean = false,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    var focused by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(12.dp)
    val bg = if (focused) Color.White else Color.White.copy(alpha = 0.055f)
    val fg = if (focused) Color(0xFF0B0B0F) else Color.White
    val subFg = if (focused) Color(0xFF0B0B0F).copy(alpha = 0.66f) else Color.White.copy(alpha = 0.54f)

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(bg, shape)
            .focusProperties {
                if (blockUp) up = FocusRequester.Cancel
                if (leftFocus != null) left = leftFocus
                right = rightFocus
            }
            .tvClickable(
                shape = shape,
                focusedScale = 1.015f,
                pressScale = 0.985f,
                unfocusedBorderWidth = 0.dp,
                unfocusedBorderColor = Color.Transparent,
                focusedBorderWidth = 0.dp,
                focusedElevation = 0.dp,
                onFocusChange = { focused = it },
                onClick = onClick
            )
            .padding(horizontal = 12.dp, vertical = 10.dp)
            .testTag("tv_settings_profile_card"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        ProfileAvatarImage(avatarId = profile.avatarId, size = 34.dp, modifier = Modifier.clip(CircleShape))
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
            Text(text = profile.name, style = TextStyle(fontFamily = AppFontFamily, fontWeight = FontWeight.Medium, fontSize = 14.5.sp, color = fg), maxLines = 1, overflow = TextOverflow.Ellipsis)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = if (profile.isKids) "Kids · Switch" else "${profile.type.displayName} · Switch",
                    style = TextStyle(fontFamily = AppFontFamily, fontSize = 12.sp, color = subFg),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (profile.isPinLocked) {
                    Icon(imageVector = Icons.Outlined.Lock, contentDescription = "PIN locked", tint = subFg, modifier = Modifier.size(11.dp))
                }
            }
        }
    }
}

@Composable
private fun TvMasterActionTile(
    title: String,
    icon: ImageVector,
    isSelected: Boolean,
    showSelectionBar: Boolean,
    leftFocus: FocusRequester?,
    rightFocus: FocusRequester,
    blockDown: Boolean = false,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    var focused by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(10.dp)
    val bg = when {
        focused -> Color.White
        isSelected -> Color.White.copy(alpha = 0.11f)
        else -> Color.Transparent
    }
    val fg = when {
        focused -> Color(0xFF0B0B0F)
        isSelected -> Color.White
        else -> Color.White.copy(alpha = 0.68f)
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(38.dp)
            .clip(shape)
            .background(bg, shape)
            .focusProperties {
                if (leftFocus != null) left = leftFocus
                right = rightFocus
                if (blockDown) down = FocusRequester.Cancel
            }
            .tvClickable(
                shape = shape,
                focusedScale = 1.015f,
                pressScale = 0.985f,
                unfocusedBorderWidth = 0.dp,
                unfocusedBorderColor = Color.Transparent,
                focusedBorderWidth = 0.dp,
                focusedElevation = 0.dp,
                onFocusChange = { focused = it },
                onClick = onClick
            )
            .padding(start = if (showSelectionBar) 6.dp else 12.dp, end = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (showSelectionBar) {
            Box(
                modifier = Modifier
                    .width(3.dp)
                    .height(18.dp)
                    .clip(CircleShape)
                    .background(Color.White)
            )
        }
        Icon(imageVector = icon, contentDescription = null, tint = fg, modifier = Modifier.size(18.dp))
        Text(
            text = title,
            style = TextStyle(
                fontFamily = AppFontFamily,
                fontWeight = if (focused || isSelected) FontWeight.Medium else FontWeight.Normal,
                fontSize = 14.5.sp,
                color = fg
            ),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
    }
}

@OptIn(ExperimentalComposeUiApi::class, ExperimentalFoundationApi::class)
@Composable
private fun TvSettingsDetailStage(
    selectedCategory: TvSettingsCategory,
    isSearchMode: Boolean,
    isPaneActive: Boolean,
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    onSelectCategory: (TvSettingsCategory) -> Unit,
    onOpenQrPortal: (PortalSection) -> Unit,
    onPaneFocused: () -> Unit,
    masterFocusRequester: FocusRequester,
    detailFocusRequester: FocusRequester,
    pluginViewModel: PluginManagerViewModel,
    storageViewModel: StorageSettingsViewModel,
    modifier: Modifier = Modifier
) {
    val isAmoled = LocalAmoledMode.current
    val reduceMotion = LocalReduceMotion.current
    val moodColor = rememberHeroMoodGlassColor(label = "tvSettingsDetailMood")
    val detailScroll = rememberScrollState()
    LaunchedEffect(selectedCategory, isSearchMode) { detailScroll.scrollTo(0) }

    val stageAlphaState = animateFloatAsState(
        targetValue = if (isPaneActive) 1f else 0.78f,
        animationSpec = if (reduceMotion) snap() else tween(180),
        label = "tvSettingsDetailAlpha"
    )
    val borderAlpha by animateFloatAsState(
        targetValue = if (isPaneActive) 0.24f else 0.08f,
        animationSpec = if (reduceMotion) snap() else tween(180),
        label = "tvSettingsDetailBorder"
    )
    val stageShape = RoundedCornerShape(22.dp)

    Column(
        modifier = modifier
            .heroMoodGlassSurface(shape = stageShape, moodColor = moodColor, isAmoled = isAmoled, solidAlpha = if (isPaneActive) 0.90f else 0.80f)
            .border(if (isPaneActive) 1.dp else 0.5.dp, Color.White.copy(alpha = borderAlpha), stageShape)
            .drawWithContent {
                drawContent()
                val dimAlpha = ((1f - stageAlphaState.value) * 0.65f).coerceIn(0f, 0.55f)
                if (dimAlpha > 0.005f) {
                    drawRect(Color.Black.copy(alpha = dimAlpha))
                }
            }
            .padding(horizontal = 28.dp, vertical = 24.dp)
            .onFocusChanged { if (it.hasFocus) onPaneFocused() }
            .focusRequester(detailFocusRequester)
            .focusRestorer()
            .focusProperties { left = masterFocusRequester }
            .focusGroup()
    ) {
        TvSettingsDetailHeader(
            title = if (isSearchMode) "Search Settings" else selectedCategory.title,
            subtitle = if (isSearchMode) "Find any active Euthopiar TV option" else selectedCategory.subtitle,
            isPaneActive = isPaneActive
        )
        TvSettingsDetailScrollArea(
            detailScroll = detailScroll,
            masterFocusRequester = masterFocusRequester,
            modifier = Modifier.weight(1f).fillMaxWidth()
        ) {
            AnimatedContent(
                targetState = isSearchMode to selectedCategory,
                transitionSpec = {
                    if (reduceMotion) fadeIn(snap()) togetherWith fadeOut(snap())
                    else fadeIn(tween(150, easing = LinearOutSlowInEasing)) togetherWith fadeOut(tween(100))
                },
                label = "tvSettingsCategoryCrossfade"
            ) { (searchActive, category) ->
                TvSettingsDetailBody(
                    selectedCategory = category, isSearchMode = searchActive, searchQuery = searchQuery,
                    onSearchQueryChange = onSearchQueryChange, onSelectCategory = onSelectCategory,
                    onOpenQrPortal = onOpenQrPortal, pluginViewModel = pluginViewModel, storageViewModel = storageViewModel
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun TvSettingsDetailScrollArea(
    detailScroll: androidx.compose.foundation.ScrollState,
    masterFocusRequester: FocusRequester,
    modifier: Modifier = Modifier,
    content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit
) {
    val density = LocalDensity.current
    val defaultBringSpec = LocalBringIntoViewSpec.current
    val topClearancePx = with(density) { 28.dp.toPx() }
    val bottomClearancePx = with(density) { 32.dp.toPx() }
    val detailBringSpec = remember(defaultBringSpec, topClearancePx, bottomClearancePx) {
        object : BringIntoViewSpec {
            override fun calculateScrollDistance(offset: Float, size: Float, containerSize: Float): Float {
                if (size > 0f && containerSize > 0f && size <= containerSize) {
                    val bottomEdge = containerSize - bottomClearancePx
                    return when {
                        offset < topClearancePx -> offset - topClearancePx
                        offset + size > bottomEdge -> (offset + size) - bottomEdge
                        else -> 0f
                    }
                }
                return defaultBringSpec.calculateScrollDistance(offset, size, containerSize)
            }
        }
    }
    CompositionLocalProvider(
        LocalTvSettingsMasterFocusRequester provides masterFocusRequester,
        LocalBringIntoViewSpec provides detailBringSpec
    ) {
        Column(
            modifier = modifier
                .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
                .drawWithCache {
                    val fadePx = 16.dp.toPx()
                    val topMask = Brush.verticalGradient(
                        0f to Color.Transparent,
                        1f to Color.Black,
                        startY = 0f,
                        endY = fadePx
                    )
                    val bottomMask = Brush.verticalGradient(
                        0f to Color.Black,
                        1f to Color.Transparent,
                        startY = (size.height - fadePx).coerceAtLeast(0f),
                        endY = size.height
                    )
                    onDrawWithContent {
                        drawContent()
                        if (detailScroll.value > 0 && size.height > fadePx * 2) {
                            drawRect(brush = topMask, blendMode = BlendMode.DstIn)
                        }
                        if (detailScroll.value < detailScroll.maxValue && size.height > fadePx * 2) {
                            drawRect(brush = bottomMask, blendMode = BlendMode.DstIn)
                        }
                    }
                }
                .verticalScroll(detailScroll)
                .padding(top = 14.dp, bottom = 28.dp),
            content = content
        )
    }
}

@Composable
private fun TvSettingsDetailHeader(
    title: String,
    subtitle: String,
    isPaneActive: Boolean
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(bottom = 14.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(
                text = title,
                style = TextStyle(fontFamily = AppFontFamily, fontWeight = FontWeight.Medium, fontSize = 24.sp, letterSpacing = (-0.4).sp, color = Color.White),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                style = TextStyle(fontFamily = AppFontFamily, fontSize = 14.sp, color = Color.White.copy(alpha = 0.56f)),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(8.dp))
                .background(Color.White.copy(alpha = if (isPaneActive) 0.12f else 0.05f))
                .padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (isPaneActive) {
                Box(modifier = Modifier.size(6.dp).clip(CircleShape).background(Color.White))
                Text(text = "Active", style = TextStyle(fontFamily = AppFontFamily, fontWeight = FontWeight.Medium, fontSize = 12.sp, color = Color.White.copy(alpha = 0.90f)))
            } else {
                Text(text = "Press → to edit", style = TextStyle(fontFamily = AppFontFamily, fontSize = 12.sp, color = Color.White.copy(alpha = 0.56f)))
                Icon(imageVector = Icons.Outlined.ChevronRight, contentDescription = null, tint = Color.White.copy(alpha = 0.56f), modifier = Modifier.size(14.dp))
            }
        }
    }
    HorizontalDivider(thickness = 0.5.dp, color = Color.White.copy(alpha = if (isPaneActive) 0.14f else 0.08f))
}

@Composable
private fun TvSettingsDetailBody(
    selectedCategory: TvSettingsCategory,
    isSearchMode: Boolean,
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    onSelectCategory: (TvSettingsCategory) -> Unit,
    onOpenQrPortal: (PortalSection) -> Unit,
    pluginViewModel: PluginManagerViewModel,
    storageViewModel: StorageSettingsViewModel
) {
    when {
        isSearchMode -> TvSettingsSearchPane(query = searchQuery, onQueryChange = onSearchQueryChange, onSelectCategory = onSelectCategory)
        selectedCategory == TvSettingsCategory.PLAYBACK -> TvPlaybackSettingsPane()
        selectedCategory == TvSettingsCategory.APPEARANCE -> TvAppearanceSettingsPane()
        selectedCategory == TvSettingsCategory.INTEGRATIONS -> TvIntegrationsSettingsPane(onOpenQrPortal = onOpenQrPortal)
        selectedCategory == TvSettingsCategory.PLUGINS -> TvPluginsSettingsPane(onOpenQrPortal = onOpenQrPortal, viewModel = pluginViewModel)
        selectedCategory == TvSettingsCategory.PHONE_COMPANION -> TvPhoneCompanionSettingsPane()
        selectedCategory == TvSettingsCategory.STORAGE -> TvStorageSettingsPane(onOpenQrPortal = onOpenQrPortal, viewModel = storageViewModel)
        selectedCategory == TvSettingsCategory.UPDATES -> TvUpdatesSettingsPane()
        selectedCategory == TvSettingsCategory.ABOUT -> TvAboutSettingsPane(onOpenUpdates = { onSelectCategory(TvSettingsCategory.UPDATES) })
    }
}
