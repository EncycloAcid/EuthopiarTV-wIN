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
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.gestures.BringIntoViewSpec
import androidx.compose.foundation.gestures.LocalBringIntoViewSpec
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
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
import com.euthopiar.ui.icons.LucideIcons
import com.euthopiar.ui.navigation.LocalTvRailFocusRequester
import com.euthopiar.ui.navigation.LocalTvRailFocused
import com.euthopiar.ui.profile.ProfileAvatarImage
import com.euthopiar.ui.profile.TvProfileSwitcherDialog
import com.euthopiar.ui.settings.PluginManagerViewModel
import com.euthopiar.ui.settings.models.isVisibleFor
import com.euthopiar.ui.settings.pages.StorageSettingsViewModel
import com.euthopiar.ui.theme.AppFontFamily
import com.euthopiar.ui.theme.Dimens
import com.euthopiar.ui.theme.EuthopiarMotionTokens
import com.euthopiar.ui.theme.HairlineWidth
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
    val isKidsProfile = activeProfile.isKidsProfile
    val visibleCategories = remember(activeProfile) {
        TvSettingsCategory.entries.filter { it.isVisibleFor(activeProfile) }
    }
    val pluginViewModel: PluginManagerViewModel = viewModel()
    val storageViewModel: StorageSettingsViewModel = viewModel()

    var selectedCategory by rememberSaveable {
        mutableStateOf(
            if (initialCategory.isVisibleFor(activeProfile)) initialCategory else TvSettingsCategory.PLAYBACK
        )
    }
    val effectiveCategory = if (selectedCategory.isVisibleFor(activeProfile)) {
        selectedCategory
    } else {
        TvSettingsCategory.PLAYBACK
    }
    var isSearchMode by rememberSaveable { mutableStateOf(false) }
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var activeQrSection by remember { mutableStateOf<PortalSection?>(null) }
    var qrOpenedFromSidebar by remember { mutableStateOf(false) }
    var showProfileSwitcher by remember { mutableStateOf(false) }
    var activePane by remember { mutableStateOf(TvSettingsFocusPane.SIDEBAR) }

    val focusScope = rememberCoroutineScope()
    val searchFocusRequester = remember { FocusRequester() }
    val categoryFocusRequesters = remember {
        TvSettingsCategory.entries.associateWith { FocusRequester() }
    }
    val detailFocusRequester = remember { FocusRequester() }
    val profileFocusRequester = remember { FocusRequester() }
    val phoneQrFocusRequester = remember { FocusRequester() }
    val detailFocusMemory = remember { TvSettingsDetailFocusMemory() }
    var lastSidebarFocusRequester by remember {
        mutableStateOf(categoryFocusRequesters.getValue(effectiveCategory))
    }
    var hasDoneInitialFocus by rememberSaveable { mutableStateOf(false) }

    val activeBucketKey = if (isSearchMode) "SEARCH" else "cat_${effectiveCategory.name}"

    LaunchedEffect(activeProfile) {
        if (!selectedCategory.isVisibleFor(activeProfile)) {
            selectedCategory = TvSettingsCategory.PLAYBACK
            lastSidebarFocusRequester = categoryFocusRequesters.getValue(TvSettingsCategory.PLAYBACK)
        }
        if (activeProfile.isKidsProfile && activeQrSection != null) {
            activeQrSection = null
        }
    }

    LaunchedEffect(isRailFocused) {
        if (isRailFocused) activePane = TvSettingsFocusPane.RAIL
    }

    LaunchedEffect(Unit) {
        if (!hasDoneInitialFocus && !isRailFocused && activePane == TvSettingsFocusPane.SIDEBAR) {
            hasDoneInitialFocus = true
            withFrameNanos { }
            if (!isRailFocused && activePane != TvSettingsFocusPane.DETAIL) {
                runCatching { lastSidebarFocusRequester.requestFocus() }
            }
        }
    }

    BackHandler(enabled = !isEmbeddedInTab && onBack != null) { onBack?.invoke() }

    val isDesktop = com.euthopiar.ui.navigation.NavChrome.desktopChrome
    val startPadding = when {
        isDesktop -> 32.dp
        isEmbeddedInTab -> Dimens.tvRailClearanceStart
        else -> Dimens.TvOverscanPadding
    }
    val edgePadding = if (isDesktop) 24.dp else Dimens.TvOverscanPadding
    val endPadding = if (isDesktop) 32.dp else Dimens.TvOverscanPadding

    Box(
        modifier = modifier
            .fillMaxSize()
            .euthopiarAmbientTvCanvas(isAmoled = isAmoled, accentTintProvider = { moodColorState.value })
            .testTag("tv_settings_master_detail")
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(
                    start = startPadding,
                    top = edgePadding,
                    end = endPadding,
                    bottom = edgePadding
                ),
            horizontalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            TvSettingsMasterPane(
                activeProfile = activeProfile,
                visibleCategories = visibleCategories,
                selectedCategory = effectiveCategory,
                isSearchMode = isSearchMode,
                isPaneActive = activePane == TvSettingsFocusPane.SIDEBAR,
                isDetailActive = activePane == TvSettingsFocusPane.DETAIL,
                showBackButton = !isEmbeddedInTab && onBack != null,
                railFocusRequester = railFocusRequester,
                rightPaneFocusRequester = detailFocusRequester,
                searchFocusRequester = searchFocusRequester,
                categoryFocusRequesters = categoryFocusRequesters,
                profileFocusRequester = profileFocusRequester,
                phoneQrFocusRequester = phoneQrFocusRequester,
                onTileFocused = { requester -> lastSidebarFocusRequester = requester },
                onPaneFocused = { activePane = TvSettingsFocusPane.SIDEBAR },
                onBack = { onBack?.invoke() },
                onOpenProfileSwitcher = {
                    lastSidebarFocusRequester = profileFocusRequester
                    showProfileSwitcher = true
                },
                onOpenSearch = {
                    isSearchMode = true
                    lastSidebarFocusRequester = searchFocusRequester
                },
                onSelectCategory = { cat ->
                    val targetCat = if (cat.isVisibleFor(activeProfile)) cat else TvSettingsCategory.PLAYBACK
                    isSearchMode = false
                    selectedCategory = targetCat
                    lastSidebarFocusRequester = categoryFocusRequesters.getValue(targetCat)
                },
                onOpenPhoneSetup = {
                    if (!isKidsProfile) {
                        lastSidebarFocusRequester = phoneQrFocusRequester
                        qrOpenedFromSidebar = true
                        activeQrSection = PortalSection.PLUGINS
                    }
                },
                modifier = Modifier.width(264.dp).fillMaxHeight()
            )
            TvSettingsDetailStage(
                selectedCategory = effectiveCategory,
                isKids = isKidsProfile,
                isSearchMode = isSearchMode,
                activeBucketKey = activeBucketKey,
                isPaneActive = activePane == TvSettingsFocusPane.DETAIL,
                searchQuery = searchQuery,
                onSearchQueryChange = { searchQuery = it },
                onSelectCategory = { cat ->
                    val targetCat = if (cat.isVisibleFor(activeProfile)) cat else TvSettingsCategory.PLAYBACK
                    isSearchMode = false
                    selectedCategory = targetCat
                    lastSidebarFocusRequester = categoryFocusRequesters.getValue(targetCat)
                    val targetBucket = "cat_${targetCat.name}"
                    focusScope.launch {
                        withFrameNanos { }
                        withFrameNanos { }
                        val targetRequester = detailFocusMemory.requesterForBucket(targetBucket) ?: detailFocusRequester
                        runCatching { targetRequester.requestFocus() }
                    }
                },
                onOpenQrPortal = { section ->
                    if (!isKidsProfile) {
                        qrOpenedFromSidebar = false
                        activeQrSection = section
                    }
                },
                onPaneFocused = { activePane = TvSettingsFocusPane.DETAIL },
                masterFocusRequester = lastSidebarFocusRequester,
                detailFocusRequester = detailFocusRequester,
                detailFocusMemory = detailFocusMemory,
                pluginViewModel = pluginViewModel,
                storageViewModel = storageViewModel,
                modifier = Modifier.weight(1f).fillMaxHeight()
            )
        }
    }

    TvSettingsMasterDialogsHost(
        activeQrSection = if (isKidsProfile) null else activeQrSection,
        qrOpenedFromSidebar = qrOpenedFromSidebar,
        activeBucketKey = activeBucketKey,
        showProfileSwitcher = showProfileSwitcher,
        phoneQrFocusRequester = phoneQrFocusRequester,
        detailFocusRequester = detailFocusRequester,
        detailFocusMemory = detailFocusMemory,
        profileFocusRequester = profileFocusRequester,
        pluginViewModel = pluginViewModel,
        storageViewModel = storageViewModel,
        onDismissQr = { activeQrSection = null },
        onDismissProfileSwitcher = { showProfileSwitcher = false }
    )
}

@Composable
private fun TvSettingsMasterDialogsHost(
    activeQrSection: PortalSection?,
    qrOpenedFromSidebar: Boolean,
    activeBucketKey: String,
    showProfileSwitcher: Boolean,
    phoneQrFocusRequester: FocusRequester,
    detailFocusRequester: FocusRequester,
    detailFocusMemory: TvSettingsDetailFocusMemory,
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
                        if (returnToSidebar) {
                            phoneQrFocusRequester.requestFocus()
                        } else {
                            (detailFocusMemory.requesterForBucket(activeBucketKey) ?: detailFocusRequester).requestFocus()
                        }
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
    visibleCategories: List<TvSettingsCategory>,
    selectedCategory: TvSettingsCategory,
    isSearchMode: Boolean,
    isPaneActive: Boolean,
    isDetailActive: Boolean,
    showBackButton: Boolean,
    railFocusRequester: FocusRequester?,
    rightPaneFocusRequester: FocusRequester,
    searchFocusRequester: FocusRequester,
    categoryFocusRequesters: Map<TvSettingsCategory, FocusRequester>,
    profileFocusRequester: FocusRequester,
    phoneQrFocusRequester: FocusRequester,
    onTileFocused: (FocusRequester) -> Unit,
    onPaneFocused: () -> Unit,
    onBack: () -> Unit,
    onOpenProfileSwitcher: () -> Unit,
    onOpenSearch: () -> Unit,
    onSelectCategory: (TvSettingsCategory) -> Unit,
    onOpenPhoneSetup: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isDesktop = com.euthopiar.ui.navigation.NavChrome.desktopChrome
    val reduceMotion = LocalReduceMotion.current
    val paneAlphaState = animateFloatAsState(
        targetValue = when {
            isDesktop -> 1f
            isPaneActive -> 1f
            isDetailActive -> 0.54f
            else -> 0.64f
        },
        animationSpec = if (reduceMotion) snap() else tween(180),
        label = "tvSettingsSidebarAlpha"
    )
    val panelShape = com.euthopiar.ui.theme.LauncherStyle.PanelShape

    Column(
        modifier = modifier
            .then(
                if (isDesktop) {
                    Modifier
                        .clip(panelShape)
                        .background(com.euthopiar.ui.theme.LauncherStyle.SurfaceBackground, panelShape)
                        .border(1.dp, com.euthopiar.ui.theme.LauncherStyle.BorderSubtle, panelShape)
                } else {
                    Modifier.graphicsLayer {
                        alpha = paneAlphaState.value
                        compositingStrategy = CompositingStrategy.ModulateAlpha
                    }
                }
            )
            .onFocusChanged { if (it.hasFocus) onPaneFocused() }
            .focusRestorer()
            .focusGroup()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = if (isDesktop) 10.dp else 6.dp, vertical = if (isDesktop) 10.dp else 6.dp),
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
            onFocused = { onTileFocused(profileFocusRequester) },
            onClick = onOpenProfileSwitcher,
            modifier = Modifier.focusRequester(profileFocusRequester)
        )

        Spacer(modifier = Modifier.height(6.dp))
        TvMasterActionTile(
            title = "Search Settings",
            icon = LucideIcons.Search,
            isSelected = isSearchMode,
            leftFocus = railFocusRequester,
            rightFocus = rightPaneFocusRequester,
            onFocused = { onTileFocused(searchFocusRequester) },
            onClick = onOpenSearch,
            modifier = Modifier
                .focusRequester(searchFocusRequester)
                .testTag("tv_settings_search_tab")
        )
        HorizontalDivider(thickness = HairlineWidth, color = Color.White.copy(alpha = 0.08f), modifier = Modifier.padding(vertical = 8.dp, horizontal = 8.dp))
        val showPhoneSetup = !activeProfile.isKidsProfile
        visibleCategories.forEachIndexed { idx, cat ->
            val isSelected = !isSearchMode && selectedCategory == cat
            val catRequester = categoryFocusRequesters.getValue(cat)
            TvMasterActionTile(
                title = cat.title,
                icon = cat.icon,
                isSelected = isSelected,
                leftFocus = railFocusRequester,
                rightFocus = rightPaneFocusRequester,
                blockDown = !showPhoneSetup && idx == visibleCategories.lastIndex,
                onFocused = { onTileFocused(catRequester) },
                onClick = { onSelectCategory(cat) },
                modifier = Modifier
                    .focusRequester(catRequester)
                    .testTag("tv_settings_cat_${cat.name.lowercase()}")
            )
        }
        if (showPhoneSetup) {
            HorizontalDivider(thickness = HairlineWidth, color = Color.White.copy(alpha = 0.08f), modifier = Modifier.padding(vertical = 8.dp, horizontal = 8.dp))
            TvMasterActionTile(
                title = "Phone Setup (QR)",
                icon = LucideIcons.QrCode,
                isSelected = false,
                leftFocus = railFocusRequester,
                rightFocus = rightPaneFocusRequester,
                blockDown = true,
                onFocused = { onTileFocused(phoneQrFocusRequester) },
                onClick = onOpenPhoneSetup,
                modifier = Modifier
                    .focusRequester(phoneQrFocusRequester)
                    .testTag("tv_settings_phone_qr_shortcut")
            )
        }
    }
}

@Composable
private fun TvSettingsBackHeader(onBack: () -> Unit) {
    val isDesktop = com.euthopiar.ui.navigation.NavChrome.desktopChrome
    val interaction = remember { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()
    var focused by remember { mutableStateOf(false) }
    val active = focused || (isDesktop && hovered)
    val shape = if (isDesktop) com.euthopiar.ui.theme.LauncherStyle.ControlShape else RoundedCornerShape(10.dp)
    val bg = when {
        isDesktop -> if (active) com.euthopiar.ui.theme.LauncherStyle.SurfaceHover else com.euthopiar.ui.theme.LauncherStyle.SurfaceElevated
        focused -> Color.White
        else -> Color.White.copy(alpha = 0.06f)
    }
    val fg = if (!isDesktop && focused) Color(0xFF0B0B0F) else Color.White
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = if (isDesktop) 42.dp else 48.dp)
            .clip(shape)
            .background(bg, shape)
            .then(
                if (isDesktop) {
                    Modifier
                        .border(
                            1.dp,
                            if (active) com.euthopiar.ui.theme.LauncherStyle.BorderActive else com.euthopiar.ui.theme.LauncherStyle.BorderSubtle,
                            shape
                        )
                        .hoverable(interaction)
                } else {
                    Modifier
                }
            )
            .tvClickable(
                shape = shape,
                focusedScale = EuthopiarMotionTokens.ControlFocusScale,
                pressScale = EuthopiarMotionTokens.KeyPressRecoilScale,
                unfocusedBorderWidth = 0.dp,
                unfocusedBorderColor = Color.Transparent,
                focusedBorderWidth = 0.dp,
                focusedElevation = 0.dp,
                onFocusChange = { focused = it },
                onClick = onBack
            )
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Icon(imageVector = LucideIcons.ArrowBack, contentDescription = "Back", tint = fg, modifier = Modifier.size(18.dp))
        Text(text = "Back", style = TextStyle(fontFamily = AppFontFamily, fontWeight = FontWeight.Medium, fontSize = if (isDesktop) 14.sp else 16.sp, color = fg))
    }
}

@Composable
private fun TvMasterProfileHeroCard(
    profile: UserProfile,
    leftFocus: FocusRequester?,
    rightFocus: FocusRequester,
    blockUp: Boolean = false,
    onFocused: () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isDesktop = com.euthopiar.ui.navigation.NavChrome.desktopChrome
    val interaction = remember { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()
    var focused by remember { mutableStateOf(false) }
    val active = focused || (isDesktop && hovered)
    val shape = if (isDesktop) com.euthopiar.ui.theme.LauncherStyle.ControlShape else RoundedCornerShape(12.dp)
    val bg = when {
        isDesktop -> if (active) com.euthopiar.ui.theme.LauncherStyle.SurfaceHover else com.euthopiar.ui.theme.LauncherStyle.SurfaceElevated
        focused -> Color.White
        else -> Color.White.copy(alpha = 0.055f)
    }
    val fg = if (!isDesktop && focused) Color(0xFF0B0B0F) else Color.White
    val subFg = if (!isDesktop && focused) Color(0xFF0B0B0F).copy(alpha = 0.72f) else Color.White.copy(alpha = 0.62f)

    Row(
        modifier = modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 60.dp)
            .clip(shape)
            .background(bg, shape)
            .then(
                if (isDesktop) {
                    Modifier
                        .border(
                            1.dp,
                            if (active) com.euthopiar.ui.theme.LauncherStyle.BorderActive else com.euthopiar.ui.theme.LauncherStyle.BorderSubtle,
                            shape
                        )
                        .hoverable(interaction)
                } else {
                    Modifier
                }
            )
            .focusProperties {
                if (blockUp) up = FocusRequester.Cancel
                if (leftFocus != null) left = leftFocus
                right = rightFocus
            }
            .tvClickable(
                shape = shape,
                focusedScale = EuthopiarMotionTokens.ControlFocusScale,
                pressScale = EuthopiarMotionTokens.KeyPressRecoilScale,
                unfocusedBorderWidth = 0.dp,
                unfocusedBorderColor = Color.Transparent,
                focusedBorderWidth = 0.dp,
                focusedElevation = 0.dp,
                onFocusChange = {
                    focused = it
                    if (it) onFocused()
                },
                onClick = onClick
            )
            .padding(horizontal = 12.dp, vertical = 10.dp)
            .testTag("tv_settings_profile_card"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        ProfileAvatarImage(avatarId = profile.avatarId, size = 40.dp, modifier = Modifier.clip(CircleShape))
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(text = profile.name, style = TextStyle(fontFamily = AppFontFamily, fontWeight = FontWeight.Medium, fontSize = if (isDesktop) 14.sp else 16.sp, color = fg), maxLines = 1, overflow = TextOverflow.Ellipsis)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = if (profile.isKidsProfile) "Kids · Switch" else "${profile.type.displayName} · Switch",
                    style = TextStyle(fontFamily = AppFontFamily, fontSize = if (isDesktop) 12.sp else 16.sp, color = subFg),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (profile.isPinLocked) {
                    Icon(imageVector = LucideIcons.Lock, contentDescription = "PIN locked", tint = subFg, modifier = Modifier.size(14.dp))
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
    leftFocus: FocusRequester?,
    rightFocus: FocusRequester,
    blockDown: Boolean = false,
    onFocused: () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isDesktop = com.euthopiar.ui.navigation.NavChrome.desktopChrome
    val interaction = remember { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()
    var focused by remember { mutableStateOf(false) }
    val shape = if (isDesktop) com.euthopiar.ui.theme.LauncherStyle.ControlShape else RoundedCornerShape(10.dp)
    val bg = when {
        isDesktop && isSelected -> Color.White
        isDesktop && (hovered || focused) -> Color.White.copy(alpha = 0.08f)
        isDesktop -> Color.Transparent
        focused -> Color.White
        isSelected -> Color.White.copy(alpha = 0.11f)
        else -> Color.Transparent
    }
    val fg = when {
        isDesktop && isSelected -> com.euthopiar.ui.theme.LauncherStyle.PrimaryInk
        isDesktop && (hovered || focused) -> Color.White
        isDesktop -> Color.White.copy(alpha = 0.68f)
        focused -> Color(0xFF0B0B0F)
        isSelected -> Color.White
        else -> Color.White.copy(alpha = 0.72f)
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = if (isDesktop) 42.dp else 48.dp)
            .clip(shape)
            .background(bg, shape)
            .then(if (isDesktop) Modifier.hoverable(interaction) else Modifier)
            .focusProperties {
                if (leftFocus != null) left = leftFocus
                right = rightFocus
                if (blockDown) down = FocusRequester.Cancel
            }
            .tvClickable(
                shape = shape,
                focusedScale = EuthopiarMotionTokens.ControlFocusScale,
                pressScale = EuthopiarMotionTokens.KeyPressRecoilScale,
                unfocusedBorderWidth = 0.dp,
                unfocusedBorderColor = Color.Transparent,
                focusedBorderWidth = 0.dp,
                focusedElevation = 0.dp,
                onFocusChange = {
                    focused = it
                    if (it) onFocused()
                },
                onClick = onClick
            )
            .padding(
                start = 12.dp,
                top = 9.dp,
                end = 12.dp,
                bottom = 9.dp
            ),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Icon(imageVector = icon, contentDescription = null, tint = fg, modifier = Modifier.size(18.dp))
        Text(
            text = title,
            style = TextStyle(
                fontFamily = AppFontFamily,
                fontWeight = if (focused || isSelected) FontWeight.SemiBold else FontWeight.Normal,
                fontSize = if (isDesktop) 14.sp else 16.sp,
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
    isKids: Boolean,
    isSearchMode: Boolean,
    activeBucketKey: String,
    isPaneActive: Boolean,
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    onSelectCategory: (TvSettingsCategory) -> Unit,
    onOpenQrPortal: (PortalSection) -> Unit,
    onPaneFocused: () -> Unit,
    masterFocusRequester: FocusRequester,
    detailFocusRequester: FocusRequester,
    detailFocusMemory: TvSettingsDetailFocusMemory,
    pluginViewModel: PluginManagerViewModel,
    storageViewModel: StorageSettingsViewModel,
    modifier: Modifier = Modifier
) {
    val isDesktop = com.euthopiar.ui.navigation.NavChrome.desktopChrome
    val isAmoled = LocalAmoledMode.current
    val reduceMotion = LocalReduceMotion.current
    val moodColor = rememberHeroMoodGlassColor(label = "tvSettingsDetailMood")
    val bucketScrollStates = remember { mutableMapOf<String, ScrollState>() }
    val detailScroll = bucketScrollStates.getOrPut(activeBucketKey) {
        ScrollState(initial = detailFocusMemory.scrollOffsetFor(activeBucketKey))
    }
    var detailHasFocus by remember { mutableStateOf(false) }

    val stageAlphaState = animateFloatAsState(
        targetValue = if (isDesktop || isPaneActive) 1f else 0.78f,
        animationSpec = if (reduceMotion) snap() else tween(180),
        label = "tvSettingsDetailAlpha"
    )
    val borderAlpha by animateFloatAsState(
        targetValue = if (isDesktop) 0.08f else if (isPaneActive) 0.24f else 0.08f,
        animationSpec = if (reduceMotion) snap() else tween(180),
        label = "tvSettingsDetailBorder"
    )
    val stageShape = if (isDesktop) com.euthopiar.ui.theme.LauncherStyle.PanelShape else RoundedCornerShape(22.dp)

    Column(
        modifier = modifier
            .heroMoodGlassSurface(shape = stageShape, moodColor = moodColor, isAmoled = isAmoled, solidAlpha = if (isPaneActive) 0.90f else 0.80f)
            .then(
                if (isDesktop) {
                    Modifier
                } else {
                    Modifier
                        .border(if (isPaneActive) 1.dp else HairlineWidth, Color.White.copy(alpha = borderAlpha), stageShape)
                        .drawWithContent {
                            drawContent()
                            val dimAlpha = ((1f - stageAlphaState.value) * 0.65f).coerceIn(0f, 0.55f)
                            if (dimAlpha > 0.005f) {
                                drawRect(Color.Black.copy(alpha = dimAlpha))
                            }
                        }
                }
            )
            .padding(horizontal = 16.dp, vertical = 22.dp)
            .onFocusChanged {
                detailHasFocus = it.hasFocus
                if (it.hasFocus) onPaneFocused()
            }
            .focusRequester(detailFocusRequester)
            .focusProperties {
                left = masterFocusRequester
                enter = { detailFocusMemory.requesterForBucket(activeBucketKey) ?: FocusRequester.Default }
            }
            .focusRestorer()
            .focusGroup()
    ) {
        TvSettingsDetailHeader(
            title = if (isSearchMode) "Search Settings" else selectedCategory.title,
            subtitle = if (isSearchMode) {
                if (isDesktop) "Find any active Lumi option" else "Find any active Euthopiar option"
            } else selectedCategory.subtitle,
            isPaneActive = isDesktop || isPaneActive,
            modifier = Modifier.padding(horizontal = 12.dp)
        )
        CompositionLocalProvider(
            LocalTvSettingsDetailFocusMemory provides detailFocusMemory,
            LocalTvSettingsDetailHasFocus provides detailHasFocus
        ) {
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
                    val itemBucketKey = if (searchActive) "SEARCH" else "cat_${category.name}"
                    CompositionLocalProvider(LocalTvSettingsDetailBucket provides itemBucketKey) {
                        TvSettingsDetailBody(
                            selectedCategory = category,
                            isKids = isKids,
                            isSearchMode = searchActive,
                            searchQuery = searchQuery,
                            onSearchQueryChange = onSearchQueryChange,
                            onSelectCategory = onSelectCategory,
                            onOpenQrPortal = onOpenQrPortal,
                            pluginViewModel = pluginViewModel,
                            storageViewModel = storageViewModel
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun TvSettingsDetailScrollArea(
    detailScroll: ScrollState,
    masterFocusRequester: FocusRequester,
    modifier: Modifier = Modifier,
    content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit
) {
    val isDesktop = com.euthopiar.ui.navigation.NavChrome.desktopChrome
    val density = LocalDensity.current
    val defaultBringSpec = LocalBringIntoViewSpec.current
    val topClearancePx = with(density) { 28.dp.toPx() }
    val bottomClearancePx = with(density) { 32.dp.toPx() }
    val topRevealZonePx = with(density) { 296.dp.toPx() }
    val detailBringSpec = remember(defaultBringSpec, topClearancePx, bottomClearancePx, topRevealZonePx, detailScroll) {
        object : BringIntoViewSpec {
            override fun calculateScrollDistance(offset: Float, size: Float, containerSize: Float): Float {
                if (size > 0f && containerSize > 0f && size <= containerSize) {
                    val bottomEdge = containerSize - bottomClearancePx
                    return when {
                        offset < topClearancePx -> {
                            val absoluteTopPx = offset + detailScroll.value
                            if (absoluteTopPx <= topRevealZonePx && detailScroll.value > 0) {
                                -detailScroll.value.toFloat()
                            } else {
                                offset - topClearancePx
                            }
                        }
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
        LocalTvSettingsDetailScrollState provides detailScroll,
        LocalBringIntoViewSpec provides detailBringSpec
    ) {
        Column(
            modifier = modifier
                .then(
                    if (isDesktop) {
                        Modifier
                    } else {
                        Modifier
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
                    }
                )
                .verticalScroll(detailScroll)
                .padding(start = 14.dp, end = 14.dp, top = 14.dp, bottom = 28.dp),
            content = content
        )
    }
}

@Composable
private fun TvSettingsDetailHeader(
    title: String,
    subtitle: String,
    isPaneActive: Boolean,
    modifier: Modifier = Modifier
) {
    val isDesktop = com.euthopiar.ui.navigation.NavChrome.desktopChrome
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(bottom = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = title,
                    style = TextStyle(
                        fontFamily = AppFontFamily,
                        fontWeight = if (isDesktop) FontWeight.SemiBold else FontWeight.Medium,
                        fontSize = if (isDesktop) 21.sp else 24.sp,
                        letterSpacing = (-0.4).sp,
                        color = Color.White
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = TextStyle(
                        fontFamily = AppFontFamily,
                        fontSize = if (isDesktop) 13.sp else 16.sp,
                        color = if (isDesktop) com.euthopiar.ui.theme.LauncherStyle.TextMuted else Color.White.copy(alpha = 0.62f)
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (!isDesktop) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color.White.copy(alpha = if (isPaneActive) 0.12f else 0.05f))
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (isPaneActive) {
                        Text(text = "Active", style = TextStyle(fontFamily = AppFontFamily, fontWeight = FontWeight.Medium, fontSize = 16.sp, color = Color.White.copy(alpha = 0.90f)))
                    } else {
                        Text(text = "Edit", style = TextStyle(fontFamily = AppFontFamily, fontSize = 16.sp, color = Color.White.copy(alpha = 0.62f)))
                        Icon(imageVector = LucideIcons.ChevronRight, contentDescription = null, tint = Color.White.copy(alpha = 0.62f), modifier = Modifier.size(16.dp))
                    }
                }
            }
        }
        HorizontalDivider(thickness = HairlineWidth, color = Color.White.copy(alpha = if (isDesktop) 0.08f else if (isPaneActive) 0.14f else 0.08f))
    }
}

@Composable
private fun TvSettingsDetailBody(
    selectedCategory: TvSettingsCategory,
    isKids: Boolean,
    isSearchMode: Boolean,
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    onSelectCategory: (TvSettingsCategory) -> Unit,
    onOpenQrPortal: (PortalSection) -> Unit,
    pluginViewModel: PluginManagerViewModel,
    storageViewModel: StorageSettingsViewModel
) {
    when {
        isSearchMode -> TvSettingsSearchPane(
            query = searchQuery,
            onQueryChange = onSearchQueryChange,
            onSelectCategory = onSelectCategory,
            isKids = isKids
        )
        selectedCategory == TvSettingsCategory.PLAYBACK -> TvPlaybackSettingsPane()
        selectedCategory == TvSettingsCategory.APPEARANCE -> TvAppearanceSettingsPane()
        selectedCategory == TvSettingsCategory.INTEGRATIONS -> {
            if (!isKids) TvIntegrationsSettingsPane(onOpenQrPortal = onOpenQrPortal)
            else TvPlaybackSettingsPane()
        }
        selectedCategory == TvSettingsCategory.PLUGINS -> {
            if (!isKids) TvPluginsSettingsPane(onOpenQrPortal = onOpenQrPortal, viewModel = pluginViewModel)
            else TvPlaybackSettingsPane()
        }
        selectedCategory == TvSettingsCategory.PHONE_COMPANION -> {
            if (!isKids) TvPhoneCompanionSettingsPane()
            else TvPlaybackSettingsPane()
        }
        selectedCategory == TvSettingsCategory.STORAGE -> TvStorageSettingsPane(onOpenQrPortal = onOpenQrPortal, viewModel = storageViewModel)
        selectedCategory == TvSettingsCategory.UPDATES -> TvUpdatesSettingsPane()
        selectedCategory == TvSettingsCategory.ABOUT -> TvAboutSettingsPane(onOpenUpdates = { onSelectCategory(TvSettingsCategory.UPDATES) })
    }
}
