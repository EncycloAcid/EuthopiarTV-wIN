package com.euthopiar.ui.player

import android.view.KeyEvent as AndroidKeyEvent
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.BringIntoViewSpec
import androidx.compose.foundation.gestures.LocalBringIntoViewSpec
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.HighQuality
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.transformations
import coil3.size.Precision
import com.euthopiar.R
import com.euthopiar.core.debrid.DebridManager
import com.euthopiar.core.js.JsPluginStorage
import com.euthopiar.core.js.PluginScraper
import com.euthopiar.core.model.AudioReleaseType
import com.euthopiar.core.model.EpisodeItem
import com.euthopiar.core.p2p.formatP2pSpeed
import com.euthopiar.core.streams.AddonStreamGroup
import com.euthopiar.core.streams.StreamsUiState
import com.euthopiar.ui.components.TvModalGlassContainer
import com.euthopiar.ui.components.formatImdbScoreValue
import com.euthopiar.ui.components.tvClickable
import com.euthopiar.ui.icons.LucideIcons
import com.euthopiar.ui.player.sequential.SequentialStreamManager
import com.euthopiar.ui.player.subtitles.SubtitlePreset
import com.euthopiar.ui.theme.AppTypography
import com.euthopiar.ui.theme.Dimens
import com.euthopiar.ui.theme.EuthopiarMotionTokens
import com.euthopiar.ui.theme.HairlineWidth
import com.euthopiar.ui.theme.HudEnterEasing
import com.euthopiar.ui.theme.HudExitEasing
import com.euthopiar.ui.theme.LocalAmoledMode
import com.euthopiar.ui.theme.LocalReduceMotion
import com.euthopiar.ui.theme.Motion
import com.euthopiar.ui.theme.RottenTomatoesFresh
import com.euthopiar.ui.theme.RottenTomatoesRotten
import com.euthopiar.ui.theme.ShapeFull
import com.euthopiar.ui.theme.SubtitleColors
import com.euthopiar.ui.theme.TextPrimary
import com.euthopiar.ui.theme.heroMoodGlassSurface
import com.euthopiar.ui.theme.rememberHeroMoodGlassColor
import com.euthopiar.ui.util.TrimTransparentTransformation
import com.euthopiar.ui.util.UserError
import kotlinx.coroutines.delay
import java.net.URI
import java.util.Locale
import kotlin.math.abs

internal enum class TvSubtitleDrawerTab(val label: String) {
    TRACKS("Tracks"),
    SYNC("Sync"),
    STYLE("Style")
}

/**
 * Surface 4: Uncluttered TV Player Panels.
 * - EPISODES opens a full-width TMDB Cinema Theatre Browser along the bottom edge.
 * - AUDIO / SUBTITLES / SOURCES / SETTINGS open a clean dark obsidian right drawer.
 */
@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun TvPlayerFloatingConsole(
    uiState: PlayerUiState,
    isTvSeries: Boolean,
    onDismiss: () -> Unit,
    onInteraction: () -> Unit,
    onSelectAudioTrack: (AudioTrackOption) -> Unit,
    onSelectDialogueBoost: (DialogueBoostLevel) -> Unit,
    onToggleNightModeDrc: (Boolean) -> Unit,
    onSelectSubtitle: (SubtitleOption) -> Unit,
    onAdjustSubtitleOffset: (Long) -> Unit,
    onResetSubtitleOffset: () -> Unit,
    onSearchExternalSubtitles: () -> Unit,
    onApplySubtitlePreset: (SubtitlePreset) -> Unit,
    onSelectSubtitleSize: (Int) -> Unit = {},
    onSelectSubtitleColor: (String) -> Unit = {},
    onToggleSubtitleBackground: (Boolean) -> Unit = {},
    onToggleSubtitleOutline: (Boolean) -> Unit = {},
    onSelectServer: (ServerSourceOption) -> Unit,
    onSelectQuality: (VideoQualityOption) -> Unit,
    onOpenFullSourceBrowser: () -> Unit,
    onSelectSeason: (Int) -> Unit,
    onSelectEpisode: (EpisodeItem) -> Unit,
    onSelectPlaybackSpeed: (Float) -> Unit,
    onSelectAspectRatio: (AspectRatioMode) -> Unit,
    onSelectSeekInterval: (Int) -> Unit,
    onToggleSmartFailover: (Boolean) -> Unit,
    onSelectSleepTimer: (SleepTimerOption) -> Unit,
    videoPictureSettings: VideoPictureSettings = VideoPictureSettings.DEFAULT,
    onUpdateVideoPicture: (VideoPictureSettings) -> Unit = {},
    onResetVideoPicture: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val activePanel = uiState.activeSidePanel
    val isVisible = activePanel != PlayerSidePanelType.NONE && !uiState.isPrePlaySourceSelectionActive
    if (isVisible) {
        BackHandler { onDismiss() }
    }

    if (activePanel == PlayerSidePanelType.EPISODES && !uiState.isPrePlaySourceSelectionActive) {
        TvCinemaEpisodesSheet(
            uiState = uiState,
            onSelectSeason = { onInteraction(); onSelectSeason(it) },
            onSelectEpisode = { onInteraction(); onSelectEpisode(it) },
            onDismiss = onDismiss,
            modifier = modifier
        )
        return
    }

    val reduceMotion = LocalReduceMotion.current
    val contentFocusRequester = remember { FocusRequester() }
    val closeFocusRequester = remember { FocusRequester() }

    LaunchedEffect(activePanel) {
        if (isVisible && activePanel != PlayerSidePanelType.EPISODES) {
            for (frame in 0 until 6) {
                withFrameNanos { }
                val focusedContent = runCatching { contentFocusRequester.requestFocus(); true }.getOrDefault(false)
                if (focusedContent) return@LaunchedEffect
            }
            runCatching { closeFocusRequester.requestFocus() }
        }
    }

    AnimatedVisibility(
        visible = isVisible && activePanel != PlayerSidePanelType.EPISODES,
        enter = if (reduceMotion) fadeIn(snap()) else fadeIn(tween(200, easing = HudEnterEasing)) +
            slideInHorizontally(tween(220, easing = HudEnterEasing)) { it / 2 },
        exit = if (reduceMotion) fadeOut(snap()) else fadeOut(tween(Motion.DurationHudExit, easing = HudExitEasing)) +
            slideOutHorizontally(tween(Motion.DurationHudExit, easing = HudExitEasing)) { it / 2 },
        modifier = modifier
    ) {
        TvFloatingDrawerPanel(
            uiState = uiState,
            activePanel = activePanel,
            contentFocusRequester = contentFocusRequester,
            closeFocusRequester = closeFocusRequester,
            onDismiss = onDismiss,
            onInteraction = onInteraction,
            onSelectAudioTrack = onSelectAudioTrack,
            onSelectDialogueBoost = onSelectDialogueBoost,
            onToggleNightModeDrc = onToggleNightModeDrc,
            onSelectSubtitle = onSelectSubtitle,
            onAdjustSubtitleOffset = onAdjustSubtitleOffset,
            onResetSubtitleOffset = onResetSubtitleOffset,
            onSearchExternalSubtitles = onSearchExternalSubtitles,
            onApplySubtitlePreset = onApplySubtitlePreset,
            onSelectSubtitleSize = onSelectSubtitleSize,
            onSelectSubtitleColor = onSelectSubtitleColor,
            onToggleSubtitleBackground = onToggleSubtitleBackground,
            onToggleSubtitleOutline = onToggleSubtitleOutline,
            onSelectServer = onSelectServer,
            onSelectQuality = onSelectQuality,
            onOpenFullSourceBrowser = onOpenFullSourceBrowser,
            onSelectPlaybackSpeed = onSelectPlaybackSpeed,
            onSelectAspectRatio = onSelectAspectRatio,
            onSelectSeekInterval = onSelectSeekInterval,
            onToggleSmartFailover = onToggleSmartFailover,
            onSelectSleepTimer = onSelectSleepTimer,
            videoPictureSettings = videoPictureSettings,
            onUpdateVideoPicture = onUpdateVideoPicture,
            onResetVideoPicture = onResetVideoPicture
        )
    }
}

@OptIn(ExperimentalComposeUiApi::class, ExperimentalFoundationApi::class)
@Composable
private fun TvFloatingDrawerPanel(
    uiState: PlayerUiState,
    activePanel: PlayerSidePanelType,
    contentFocusRequester: FocusRequester,
    closeFocusRequester: FocusRequester,
    onDismiss: () -> Unit,
    onInteraction: () -> Unit,
    onSelectAudioTrack: (AudioTrackOption) -> Unit,
    onSelectDialogueBoost: (DialogueBoostLevel) -> Unit,
    onToggleNightModeDrc: (Boolean) -> Unit,
    onSelectSubtitle: (SubtitleOption) -> Unit,
    onAdjustSubtitleOffset: (Long) -> Unit,
    onResetSubtitleOffset: () -> Unit,
    onSearchExternalSubtitles: () -> Unit,
    onApplySubtitlePreset: (SubtitlePreset) -> Unit,
    onSelectSubtitleSize: (Int) -> Unit = {},
    onSelectSubtitleColor: (String) -> Unit = {},
    onToggleSubtitleBackground: (Boolean) -> Unit = {},
    onToggleSubtitleOutline: (Boolean) -> Unit = {},
    onSelectServer: (ServerSourceOption) -> Unit,
    onSelectQuality: (VideoQualityOption) -> Unit,
    onOpenFullSourceBrowser: () -> Unit,
    onSelectPlaybackSpeed: (Float) -> Unit,
    onSelectAspectRatio: (AspectRatioMode) -> Unit,
    onSelectSeekInterval: (Int) -> Unit,
    onToggleSmartFailover: (Boolean) -> Unit,
    onSelectSleepTimer: (SleepTimerOption) -> Unit,
    videoPictureSettings: VideoPictureSettings = VideoPictureSettings.DEFAULT,
    onUpdateVideoPicture: (VideoPictureSettings) -> Unit = {},
    onResetVideoPicture: () -> Unit = {}
) {
    val isDesktop = com.euthopiar.ui.navigation.NavChrome.desktopChrome
    val isAmoled = LocalAmoledMode.current
    val moodColor = rememberHeroMoodGlassColor(label = "tvPlayerDrawerMood")
    val drawerShape = remember { RoundedCornerShape(22.dp) }
    val title = when (activePanel) {
        PlayerSidePanelType.AUDIO, PlayerSidePanelType.AUDIO_SUBTITLES -> "Audio"
        PlayerSidePanelType.SUBTITLES -> "Subtitles"
        PlayerSidePanelType.VIDEO -> "Video"
        PlayerSidePanelType.XRAY -> "X-Ray"
        PlayerSidePanelType.SOURCES, PlayerSidePanelType.VIDEO_QUALITY -> "Sources"
        PlayerSidePanelType.SETTINGS, PlayerSidePanelType.SPEED, PlayerSidePanelType.SLEEP_TIMER -> "Settings"
        else -> ""
    }
    // Keep the video clearly visible while adjusting Video filters or browsing X-Ray cast/info.
    val scrimAlpha = when (activePanel) {
        PlayerSidePanelType.VIDEO -> 0.08f
        PlayerSidePanelType.XRAY -> 0.14f
        else -> 0.52f
    }
    var drawerBackArmed by remember(activePanel) { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = scrimAlpha))
            .then(
                if (isDesktop) {
                    Modifier.clickable(
                        interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                        indication = null,
                        onClick = onDismiss
                    )
                } else Modifier
            )
            .onPreviewKeyEvent { event ->
                val isBack = event.key == Key.Back || event.key == Key.Escape ||
                    event.nativeKeyEvent.keyCode == AndroidKeyEvent.KEYCODE_BACK ||
                    event.nativeKeyEvent.keyCode == AndroidKeyEvent.KEYCODE_ESCAPE
                if (isBack) {
                    when (event.type) {
                        KeyEventType.KeyDown -> {
                            if (event.nativeKeyEvent.repeatCount == 0) drawerBackArmed = true
                            true
                        }
                        KeyEventType.KeyUp -> {
                            val armed = drawerBackArmed
                            drawerBackArmed = false
                            if (armed && !event.nativeKeyEvent.isCanceled) onDismiss()
                            true
                        }
                        else -> false
                    }
                } else false
            },
        contentAlignment = Alignment.CenterEnd
    ) {
        Column(
            modifier = Modifier
                .padding(
                    top = Dimens.TvOverscanPadding,
                    bottom = Dimens.TvOverscanPadding,
                    end = Dimens.TvOverscanPadding
                )
                .width(
                    when (activePanel) {
                        PlayerSidePanelType.VIDEO -> 390.dp
                        PlayerSidePanelType.XRAY -> 430.dp
                        else -> 420.dp
                    }
                )
                .fillMaxHeight()
                .heroMoodGlassSurface(
                    shape = drawerShape,
                    moodColor = moodColor,
                    isAmoled = isAmoled,
                    solidAlpha = when (activePanel) {
                        PlayerSidePanelType.VIDEO -> 0.88f
                        PlayerSidePanelType.XRAY -> 0.90f
                        else -> 0.92f
                    }
                )
                .border(HairlineWidth, Color.White.copy(alpha = 0.22f), drawerShape)
                .then(
                    if (isDesktop) {
                        Modifier.clickable(
                            interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                            indication = null,
                            onClick = {}
                        )
                    } else Modifier
                )
                .padding(horizontal = 24.dp, vertical = 22.dp)
                .focusGroup()
                .testTag("tv_player_floating_console")
        ) {
            TvFloatingDrawerHeader(
                title = title,
                closeFocusRequester = closeFocusRequester,
                contentFocusRequester = contentFocusRequester,
                onDismiss = onDismiss
            )
            Box(modifier = Modifier.fillMaxWidth().height(HairlineWidth).background(TvHairline))
            Spacer(modifier = Modifier.height(14.dp))
            Box(
                modifier = Modifier
                    .weight(1f).fillMaxWidth()
                    .focusRequester(contentFocusRequester).focusRestorer().focusGroup()
            ) {
                val density = LocalDensity.current
                val drawerBringSpec = rememberTvCleanListBringIntoViewSpec(topClearancePx = with(density) { 22.dp.toPx() })
                CompositionLocalProvider(LocalBringIntoViewSpec provides drawerBringSpec) {
                    TvFloatingDrawerBody(
                        uiState = uiState, activePanel = activePanel, closeFocusRequester = closeFocusRequester,
                        onDismiss = onDismiss, onInteraction = onInteraction, onSelectAudioTrack = onSelectAudioTrack,
                        onSelectDialogueBoost = onSelectDialogueBoost, onToggleNightModeDrc = onToggleNightModeDrc,
                        onSelectSubtitle = onSelectSubtitle, onAdjustSubtitleOffset = onAdjustSubtitleOffset,
                        onResetSubtitleOffset = onResetSubtitleOffset, onSearchExternalSubtitles = onSearchExternalSubtitles,
                        onApplySubtitlePreset = onApplySubtitlePreset,
                        onSelectSubtitleSize = onSelectSubtitleSize,
                        onSelectSubtitleColor = onSelectSubtitleColor,
                        onToggleSubtitleBackground = onToggleSubtitleBackground,
                        onToggleSubtitleOutline = onToggleSubtitleOutline,
                        onSelectServer = onSelectServer,
                        onSelectQuality = onSelectQuality, onOpenFullSourceBrowser = onOpenFullSourceBrowser,
                        onSelectPlaybackSpeed = onSelectPlaybackSpeed, onSelectAspectRatio = onSelectAspectRatio,
                        onSelectSeekInterval = onSelectSeekInterval, onToggleSmartFailover = onToggleSmartFailover,
                        onSelectSleepTimer = onSelectSleepTimer,
                        videoPictureSettings = videoPictureSettings,
                        onUpdateVideoPicture = onUpdateVideoPicture,
                        onResetVideoPicture = onResetVideoPicture
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
private fun TvFloatingDrawerHeader(
    title: String,
    closeFocusRequester: FocusRequester,
    contentFocusRequester: FocusRequester,
    onDismiss: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier.fillMaxWidth().padding(bottom = 14.dp)
    ) {
        Text(
            text = title,
            style = AppTypography.titleLarge.copy(fontSize = 20.sp, fontWeight = FontWeight.Medium),
            color = TextPrimary
        )
        TvCinemaCircleIconButton(
            icon = LucideIcons.Close,
            contentDescription = "Close",
            size = 34.dp,
            restingAlpha = 0.08f,
            onClick = onDismiss,
            modifier = Modifier
                .focusRequester(closeFocusRequester)
                .focusProperties {
                    up = FocusRequester.Cancel
                    right = FocusRequester.Cancel
                    down = contentFocusRequester
                }
                .testTag("tv_console_close_button")
        )
    }
}

@Composable
private fun TvFloatingDrawerBody(
    uiState: PlayerUiState,
    activePanel: PlayerSidePanelType,
    closeFocusRequester: FocusRequester,
    onDismiss: () -> Unit,
    onInteraction: () -> Unit,
    onSelectAudioTrack: (AudioTrackOption) -> Unit,
    onSelectDialogueBoost: (DialogueBoostLevel) -> Unit,
    onToggleNightModeDrc: (Boolean) -> Unit,
    onSelectSubtitle: (SubtitleOption) -> Unit,
    onAdjustSubtitleOffset: (Long) -> Unit,
    onResetSubtitleOffset: () -> Unit,
    onSearchExternalSubtitles: () -> Unit,
    onApplySubtitlePreset: (SubtitlePreset) -> Unit,
    onSelectSubtitleSize: (Int) -> Unit = {},
    onSelectSubtitleColor: (String) -> Unit = {},
    onToggleSubtitleBackground: (Boolean) -> Unit = {},
    onToggleSubtitleOutline: (Boolean) -> Unit = {},
    onSelectServer: (ServerSourceOption) -> Unit,
    onSelectQuality: (VideoQualityOption) -> Unit,
    onOpenFullSourceBrowser: () -> Unit,
    onSelectPlaybackSpeed: (Float) -> Unit,
    onSelectAspectRatio: (AspectRatioMode) -> Unit,
    onSelectSeekInterval: (Int) -> Unit,
    onToggleSmartFailover: (Boolean) -> Unit,
    onSelectSleepTimer: (SleepTimerOption) -> Unit,
    videoPictureSettings: VideoPictureSettings = VideoPictureSettings.DEFAULT,
    onUpdateVideoPicture: (VideoPictureSettings) -> Unit = {},
    onResetVideoPicture: () -> Unit = {}
) {
    when (activePanel) {
        PlayerSidePanelType.AUDIO, PlayerSidePanelType.AUDIO_SUBTITLES -> TvDrawerAudioContent(
            uiState = uiState, closeFocusRequester = closeFocusRequester, onDismiss = onDismiss,
            onSelectAudioTrack = { onInteraction(); onSelectAudioTrack(it) },
            onSelectDialogueBoost = { onInteraction(); onSelectDialogueBoost(it) },
            onToggleNightModeDrc = { onInteraction(); onToggleNightModeDrc(it) }
        )
        PlayerSidePanelType.SUBTITLES -> TvDrawerSubtitlesContent(
            uiState = uiState, closeFocusRequester = closeFocusRequester, onDismiss = onDismiss,
            onSelectSubtitle = { onInteraction(); onSelectSubtitle(it) },
            onAdjustOffset = { onInteraction(); onAdjustSubtitleOffset(it) },
            onResetOffset = { onInteraction(); onResetSubtitleOffset() },
            onSearchSubtitles = { onInteraction(); onSearchExternalSubtitles() },
            onApplyPreset = { onInteraction(); onApplySubtitlePreset(it) },
            onSelectSize = { onInteraction(); onSelectSubtitleSize(it) },
            onSelectColor = { onInteraction(); onSelectSubtitleColor(it) },
            onToggleBackground = { onInteraction(); onToggleSubtitleBackground(it) },
            onToggleOutline = { onInteraction(); onToggleSubtitleOutline(it) }
        )
        PlayerSidePanelType.VIDEO -> TvDrawerVideoContent(
            settings = videoPictureSettings,
            closeFocusRequester = closeFocusRequester,
            onUpdate = { onInteraction(); onUpdateVideoPicture(it) },
            onReset = { onInteraction(); onResetVideoPicture() }
        )
        PlayerSidePanelType.XRAY -> TvDrawerXRayContent(
            uiState = uiState,
            videoPictureSettings = videoPictureSettings,
            closeFocusRequester = closeFocusRequester,
            onInteraction = onInteraction
        )
        PlayerSidePanelType.SOURCES, PlayerSidePanelType.VIDEO_QUALITY -> TvDrawerSourcesContent(
            uiState = uiState, closeFocusRequester = closeFocusRequester, onDismiss = onDismiss,
            onSelectServer = { onInteraction(); onSelectServer(it) },
            onSelectQuality = { onInteraction(); onSelectQuality(it) },
            onOpenFullSourceBrowser = onOpenFullSourceBrowser
        )
        PlayerSidePanelType.SETTINGS, PlayerSidePanelType.SPEED, PlayerSidePanelType.SLEEP_TIMER -> TvDrawerSettingsContent(
            uiState = uiState, closeFocusRequester = closeFocusRequester, onDismiss = onDismiss,
            onSelectSpeed = { onInteraction(); onSelectPlaybackSpeed(it) },
            onSelectAspectRatio = { onInteraction(); onSelectAspectRatio(it) },
            onSelectSeekInterval = { onInteraction(); onSelectSeekInterval(it) },
            onToggleSmartFailover = { onInteraction(); onToggleSmartFailover(it) },
            onSelectSleepTimer = { onInteraction(); onSelectSleepTimer(it) }
        )
        else -> Unit
    }
}

@Composable
private fun TvDrawerAudioContent(
    uiState: PlayerUiState,
    closeFocusRequester: FocusRequester,
    onDismiss: () -> Unit,
    onSelectAudioTrack: (AudioTrackOption) -> Unit,
    onSelectDialogueBoost: (DialogueBoostLevel) -> Unit,
    onToggleNightModeDrc: (Boolean) -> Unit
) {
    val listState = rememberLazyListState()
    val boostLevels = DialogueBoostLevel.entries
    val boostIdx = boostLevels.indexOf(uiState.dialogueBoostLevel).coerceAtLeast(0)

    LazyColumn(
        state = listState,
        contentPadding = PaddingValues(bottom = 16.dp),
        modifier = Modifier.fillMaxWidth().tvVerticalScrollFeather(listState)
    ) {
        item(key = "header_audio", contentType = "section_title") { TvDrawerSectionTitle("Audio track", isFirst = true) }
        itemsIndexed(
            items = uiState.availableAudioTracks,
            key = { _, it -> "audio_${it.id}" },
            contentType = { _, _ -> "audio_track" }
        ) { index, track ->
            TvDrawerOptionRow(
                title = track.displayName,
                subtitle = track.language?.uppercase(Locale.US),
                isSelected = track.id == uiState.selectedAudioTrack.id,
                showDivider = index < uiState.availableAudioTracks.lastIndex,
                onClick = { onSelectAudioTrack(track) },
                onDismiss = onDismiss,
                modifier = if (index == 0) Modifier.focusProperties { up = closeFocusRequester } else Modifier
            )
        }
        item(key = "header_enhancement", contentType = "section_title") { TvDrawerSectionTitle("Enhancement") }
        item(key = "dialogue_boost", contentType = "stepper_row") {
            TvDrawerStepperRow(
                title = "Dialogue Boost",
                valueLabel = uiState.dialogueBoostLevel.label,
                showDivider = true,
                onStepPrev = {
                    val prev = boostLevels[(boostIdx - 1 + boostLevels.size) % boostLevels.size]
                    onSelectDialogueBoost(prev)
                },
                onStepNext = {
                    val next = boostLevels[(boostIdx + 1) % boostLevels.size]
                    onSelectDialogueBoost(next)
                }
            )
        }
        item(key = "night_mode_drc", contentType = "toggle_row") {
            TvDrawerToggleRow(
                title = "Night Mode (DRC)",
                subtitle = "Balance loud effects and dialogue",
                checked = uiState.isNightModeDrcEnabled,
                showDivider = false,
                onToggle = { onToggleNightModeDrc(!uiState.isNightModeDrcEnabled) },
                onDismiss = onDismiss,
                modifier = Modifier.focusProperties { down = FocusRequester.Cancel }
            )
        }
    }
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
private fun TvDrawerSubtitlesContent(
    uiState: PlayerUiState,
    closeFocusRequester: FocusRequester,
    onDismiss: () -> Unit,
    onSelectSubtitle: (SubtitleOption) -> Unit,
    onAdjustOffset: (Long) -> Unit,
    onResetOffset: () -> Unit,
    onSearchSubtitles: () -> Unit,
    onApplyPreset: (SubtitlePreset) -> Unit,
    onSelectSize: (Int) -> Unit,
    onSelectColor: (String) -> Unit,
    onToggleBackground: (Boolean) -> Unit,
    onToggleOutline: (Boolean) -> Unit
) {
    var activeTab by remember { mutableStateOf(TvSubtitleDrawerTab.TRACKS) }
    val tabBarFocusRequester = remember { FocusRequester() }
    val tabRequesters = remember { TvSubtitleDrawerTab.entries.associateWith { FocusRequester() } }
    val activeTabRequester = tabRequesters[activeTab] ?: tabBarFocusRequester
    val bodyFocusRequester = remember { FocusRequester() }
    val trackShape = remember { RoundedCornerShape(12.dp) }

    Column(
        verticalArrangement = Arrangement.spacedBy(16.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier
                .fillMaxWidth()
                .clip(trackShape)
                .background(Color.White.copy(alpha = 0.05f), trackShape)
                .border(HairlineWidth, Color.White.copy(alpha = 0.09f), trackShape)
                .padding(4.dp)
                .focusRequester(tabBarFocusRequester)
                .focusProperties { enter = { activeTabRequester } }
                .focusRestorer(onRestoreFailed = { activeTabRequester })
                .focusGroup()
        ) {
            TvSubtitleDrawerTab.entries.forEachIndexed { index, tab ->
                val tabReq = tabRequesters[tab] ?: FocusRequester()
                TvDrawerSegmentTab(
                    label = tab.label,
                    isSelected = tab == activeTab,
                    onClick = { activeTab = tab },
                    modifier = Modifier
                        .weight(1f)
                        .focusRequester(tabReq)
                        .focusProperties {
                            up = closeFocusRequester
                            down = bodyFocusRequester
                            if (index == 0) left = FocusRequester.Cancel
                            if (index == TvSubtitleDrawerTab.entries.lastIndex) right = FocusRequester.Cancel
                        }
                )
            }
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .focusRequester(bodyFocusRequester)
                .focusRestorer()
                .focusGroup()
        ) {
            when (activeTab) {
                TvSubtitleDrawerTab.TRACKS -> TvDrawerSubtitleTracksTab(
                    uiState = uiState,
                    upFocusRequester = activeTabRequester,
                    closeFocusRequester = closeFocusRequester,
                    onDismiss = onDismiss,
                    onSearchSubtitles = onSearchSubtitles,
                    onSelectSubtitle = onSelectSubtitle
                )
                TvSubtitleDrawerTab.SYNC -> TvDrawerSubtitleSyncTab(
                    offsetMs = uiState.subtitleOffsetMs,
                    upFocusRequester = activeTabRequester,
                    closeFocusRequester = closeFocusRequester,
                    onDismiss = onDismiss,
                    onAdjustOffset = onAdjustOffset,
                    onResetOffset = onResetOffset
                )
                TvSubtitleDrawerTab.STYLE -> TvDrawerSubtitleStyleTab(
                    uiState = uiState,
                    upFocusRequester = activeTabRequester,
                    closeFocusRequester = closeFocusRequester,
                    onDismiss = onDismiss,
                    onApplyPreset = onApplyPreset,
                    onSelectSize = onSelectSize,
                    onSelectColor = onSelectColor,
                    onToggleBackground = onToggleBackground,
                    onToggleOutline = onToggleOutline
                )
            }
        }
    }
}

@Composable
private fun TvDrawerSubtitleTracksTab(
    uiState: PlayerUiState,
    upFocusRequester: FocusRequester,
    closeFocusRequester: FocusRequester,
    onDismiss: () -> Unit,
    onSearchSubtitles: () -> Unit,
    onSelectSubtitle: (SubtitleOption) -> Unit
) {
    val listState = rememberLazyListState()
    LazyColumn(
        state = listState,
        contentPadding = PaddingValues(top = 4.dp, bottom = 24.dp),
        modifier = Modifier.fillMaxWidth().tvVerticalScrollFeather(listState)
    ) {
        item(key = "search_external_subs", contentType = "action_row") {
            TvDrawerOptionRow(
                title = if (uiState.isSearchingExternalSubtitles) "Searching SubDL…" else "Search Online Subtitles",
                subtitle = "SubDL catalog",
                isSelected = false,
                showDivider = false,
                onClick = onSearchSubtitles,
                onDismiss = onDismiss,
                modifier = Modifier.focusProperties { up = upFocusRequester }
            )
        }
        item(key = "header_available_subs", contentType = "section_title") { TvDrawerSectionTitle("Available tracks") }
        itemsIndexed(
            items = uiState.availableSubtitles,
            key = { _, it -> "sub_${it.id}" },
            contentType = { _, _ -> "subtitle_track" }
        ) { index, sub ->
            TvDrawerOptionRow(
                title = sub.label,
                subtitle = sub.language?.uppercase(Locale.US),
                isSelected = sub.id == uiState.selectedSubtitle.id,
                showDivider = index < uiState.availableSubtitles.lastIndex,
                onClick = { onSelectSubtitle(sub) },
                onDismiss = onDismiss,
                modifier = if (index == uiState.availableSubtitles.lastIndex) {
                    Modifier.focusProperties { down = FocusRequester.Cancel }
                } else Modifier
            )
        }
    }
}

@Composable
private fun TvDrawerSubtitleSyncTab(
    offsetMs: Long,
    upFocusRequester: FocusRequester,
    closeFocusRequester: FocusRequester,
    onDismiss: () -> Unit,
    onAdjustOffset: (Long) -> Unit,
    onResetOffset: () -> Unit
) {
    val sign = if (offsetMs > 0L) "+" else ""
    val readoutShape = remember { RoundedCornerShape(14.dp) }
    val topLeftReq = remember { FocusRequester() }
    val topRightReq = remember { FocusRequester() }
    val bottomLeftReq = remember { FocusRequester() }
    val bottomRightReq = remember { FocusRequester() }
    val resetReq = remember { FocusRequester() }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier
                .fillMaxWidth()
                .clip(readoutShape)
                .background(Color.White.copy(alpha = 0.05f), readoutShape)
                .border(HairlineWidth, Color.White.copy(alpha = 0.10f), readoutShape)
                .padding(vertical = 20.dp)
        ) {
            Text(
                text = "Timing offset",
                style = AppTypography.labelMedium.copy(fontSize = 14.sp, fontWeight = FontWeight.Medium, letterSpacing = 0.sp),
                color = Color.White.copy(alpha = 0.56f)
            )
            Text(
                text = "$sign$offsetMs ms",
                style = AppTypography.titleLarge.copy(
                    fontSize = 28.sp,
                    fontWeight = FontWeight.SemiBold,
                    fontFeatureSettings = "tnum"
                ),
                color = TextPrimary
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            TvDrawerSyncStepButton(
                label = "-250 ms",
                caption = "Earlier",
                onClick = { onAdjustOffset(-250L) },
                onDismiss = onDismiss,
                modifier = Modifier
                    .weight(1f)
                    .focusRequester(topLeftReq)
                    .focusProperties { up = upFocusRequester; right = topRightReq; down = bottomLeftReq }
            )
            TvDrawerSyncStepButton(
                label = "-50 ms",
                caption = "Earlier",
                onClick = { onAdjustOffset(-50L) },
                onDismiss = null,
                modifier = Modifier
                    .weight(1f)
                    .focusRequester(topRightReq)
                    .focusProperties { up = upFocusRequester; left = topLeftReq; right = FocusRequester.Cancel; down = bottomRightReq }
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            TvDrawerSyncStepButton(
                label = "+50 ms",
                caption = "Later",
                onClick = { onAdjustOffset(50L) },
                onDismiss = onDismiss,
                modifier = Modifier
                    .weight(1f)
                    .focusRequester(bottomLeftReq)
                    .focusProperties { up = topLeftReq; right = bottomRightReq; down = resetReq }
            )
            TvDrawerSyncStepButton(
                label = "+250 ms",
                caption = "Later",
                onClick = { onAdjustOffset(250L) },
                onDismiss = null,
                modifier = Modifier
                    .weight(1f)
                    .focusRequester(bottomRightReq)
                    .focusProperties { up = topRightReq; left = bottomLeftReq; right = FocusRequester.Cancel; down = resetReq }
            )
        }
        Box(modifier = Modifier.fillMaxWidth().height(HairlineWidth).background(TvHairline))
        TvDrawerOptionRow(
            title = "Reset Sync (0 ms)",
            subtitle = null,
            isSelected = offsetMs == 0L,
            showDivider = false,
            onClick = onResetOffset,
            onDismiss = onDismiss,
            modifier = Modifier
                .focusRequester(resetReq)
                .focusProperties { up = bottomLeftReq; down = FocusRequester.Cancel }
        )
    }
}

@Composable
private fun TvDrawerSyncStepButton(
    label: String,
    caption: String,
    onClick: () -> Unit,
    onDismiss: (() -> Unit)?,
    modifier: Modifier = Modifier
) {
    val reduceMotion = LocalReduceMotion.current
    var isFocused by remember { mutableStateOf(false) }
    val shape = remember { RoundedCornerShape(10.dp) }
    val bgColor by animateColorAsState(
        targetValue = if (isFocused) Color.White else Color.White.copy(alpha = 0.06f),
        animationSpec = if (reduceMotion || !isFocused) snap() else tween(110),
        label = "tvSyncBtnBg"
    )

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = modifier
            .height(60.dp)
            .clip(shape)
            .background(bgColor, shape)
            .then(
                if (!isFocused) Modifier.border(HairlineWidth, Color.White.copy(alpha = 0.10f), shape) else Modifier
            )
            .then(
                if (onDismiss != null) {
                    Modifier.onPreviewKeyEvent { event ->
                        if (event.type == KeyEventType.KeyDown &&
                            (event.key == Key.DirectionLeft || event.nativeKeyEvent.keyCode == AndroidKeyEvent.KEYCODE_DPAD_LEFT)
                        ) {
                            onDismiss()
                            true
                        } else false
                    }
                } else Modifier
            )
            .tvClickable(
                shape = shape,
                focusedScale = 1.02f,
                pressScale = 0.98f,
                unfocusedBorderWidth = 0.dp,
                unfocusedBorderColor = Color.Transparent,
                focusedBorderWidth = 0.dp,
                focusedBorderColor = Color.Transparent,
                focusedElevation = 0.dp,
                onFocusChange = { isFocused = it },
                onClick = onClick
            )
            .padding(horizontal = 12.dp)
    ) {
        Text(
            text = label,
            style = AppTypography.labelLarge.copy(
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
                fontFeatureSettings = "tnum"
            ),
            color = if (isFocused) TvFocusInk else TextPrimary,
            maxLines = 1
        )
        Text(
            text = caption,
            style = AppTypography.labelSmall.copy(fontSize = 14.sp),
            color = if (isFocused) TvFocusMutedInk else Color.White.copy(alpha = 0.50f),
            maxLines = 1
        )
    }
}

private data class TvSubtitleColorOption(
    val key: String,
    val label: String,
    val color: Color
)

@Composable
private fun TvDrawerSubtitleStyleTab(
    uiState: PlayerUiState,
    upFocusRequester: FocusRequester,
    closeFocusRequester: FocusRequester,
    onDismiss: () -> Unit,
    onApplyPreset: (SubtitlePreset) -> Unit,
    onSelectSize: (Int) -> Unit,
    onSelectColor: (String) -> Unit,
    onToggleBackground: (Boolean) -> Unit,
    onToggleOutline: (Boolean) -> Unit
) {
    val listState = rememberLazyListState()
    val clampedSize = uiState.subtitleSizeSp.coerceIn(14, 36)
    val activePreset = SubtitlePreset.matchingPreset(
        sizeSp = uiState.subtitleSizeSp,
        color = uiState.subtitleColor,
        backgroundEnabled = uiState.subtitleBackgroundEnabled,
        outline = uiState.subtitleOutline
    )
    val previewColor = SubtitleColors.resolve(uiState.subtitleColor)
    val colorOptions = remember {
        listOf(
            TvSubtitleColorOption("WHITE", "White", SubtitleColors.White),
            TvSubtitleColorOption("YELLOW", "Yellow", SubtitleColors.Yellow),
            TvSubtitleColorOption("CYAN", "Cyan", SubtitleColors.Cyan),
            TvSubtitleColorOption("GREEN", "Green", SubtitleColors.Green),
            TvSubtitleColorOption("WARM", "Warm", SubtitleColors.Warm)
        )
    }

    LazyColumn(
        state = listState,
        contentPadding = PaddingValues(bottom = 16.dp),
        modifier = Modifier.fillMaxWidth().tvVerticalScrollFeather(listState)
    ) {
        item(key = "style_preview", contentType = "subtitle_preview") {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 74.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0xFF040406))
                    .border(HairlineWidth, Color.White.copy(alpha = 0.12f), RoundedCornerShape(12.dp))
                    .padding(horizontal = 14.dp, vertical = 12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .then(
                            if (uiState.subtitleBackgroundEnabled) {
                                Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(Color.Black.copy(alpha = 0.72f))
                                    .padding(horizontal = 10.dp, vertical = 4.dp)
                            } else Modifier
                        )
                ) {
                    Text(
                        text = "The future is already here.",
                        color = previewColor,
                        fontSize = clampedSize.sp,
                        lineHeight = (clampedSize * 1.25f).sp,
                        fontWeight = FontWeight.SemiBold,
                        textAlign = TextAlign.Center,
                        style = TextStyle(
                            shadow = if (uiState.subtitleOutline) {
                                Shadow(Color.Black, Offset(0f, 1.5f), 5f)
                            } else Shadow.None
                        )
                    )
                }
            }
        }
        item(key = "header_customize", contentType = "section_title") { TvDrawerSectionTitle("Customize") }
        item(key = "sub_size_stepper", contentType = "stepper_row") {
            TvDrawerStepperRow(
                title = "Text size",
                valueLabel = "$clampedSize sp",
                showDivider = true,
                onStepPrev = { onSelectSize((clampedSize - 2).coerceAtLeast(14)) },
                onStepNext = { onSelectSize((clampedSize + 2).coerceAtMost(36)) },
                modifier = Modifier
                    .testTag("tv_sub_size_stepper")
                    .focusProperties { up = upFocusRequester }
            )
        }
        item(key = "sub_color_row", contentType = "color_row") {
            TvDrawerSubtitleColorRow(
                options = colorOptions,
                selectedColorKey = uiState.subtitleColor,
                onSelectColor = onSelectColor,
                onDismiss = onDismiss
            )
        }
        item(key = "sub_backdrop_toggle", contentType = "toggle_row") {
            TvDrawerToggleRow(
                title = "Backdrop box",
                subtitle = "Dark box behind captions",
                checked = uiState.subtitleBackgroundEnabled,
                showDivider = true,
                onToggle = { onToggleBackground(!uiState.subtitleBackgroundEnabled) },
                onDismiss = onDismiss,
                modifier = Modifier.testTag("tv_sub_backdrop_toggle")
            )
        }
        item(key = "sub_outline_toggle", contentType = "toggle_row") {
            TvDrawerToggleRow(
                title = "Text outline",
                subtitle = "Edge shadow for readability",
                checked = uiState.subtitleOutline,
                showDivider = false,
                onToggle = { onToggleOutline(!uiState.subtitleOutline) },
                onDismiss = onDismiss,
                modifier = Modifier.testTag("tv_sub_outline_toggle")
            )
        }
        item(key = "header_presets", contentType = "section_title") { TvDrawerSectionTitle("Presets") }
        itemsIndexed(
            items = SubtitlePreset.entries,
            key = { _, preset -> preset.name },
            contentType = { _, _ -> "subtitle_preset" }
        ) { index, preset ->
            TvDrawerOptionRow(
                title = preset.label,
                subtitle = "${preset.sizeSp} sp",
                isSelected = preset == activePreset,
                showDivider = index < SubtitlePreset.entries.lastIndex,
                onClick = { onApplyPreset(preset) },
                onDismiss = onDismiss,
                modifier = if (index == SubtitlePreset.entries.lastIndex) {
                    Modifier.focusProperties { down = FocusRequester.Cancel }
                } else Modifier
            )
        }
    }
}

@Composable
private fun TvDrawerSubtitleColorRow(
    options: List<TvSubtitleColorOption>,
    selectedColorKey: String,
    onSelectColor: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val activeOption = options.firstOrNull { it.key.equals(selectedColorKey, ignoreCase = true) } ?: options.first()
    val swatchRequesters = remember(options.size) { List(options.size) { FocusRequester() } }
    val pillShape = remember { RoundedCornerShape(10.dp) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 12.dp, bottom = 2.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp)
        ) {
            Text(
                text = "Text color",
                style = AppTypography.labelLarge.copy(fontSize = 16.sp, fontWeight = FontWeight.Medium),
                color = TextPrimary,
                maxLines = 1
            )
            Text(
                text = activeOption.label,
                style = AppTypography.labelMedium.copy(fontSize = 14.sp, fontWeight = FontWeight.Medium),
                color = Color.White.copy(alpha = 0.72f),
                maxLines = 1
            )
        }
        Spacer(modifier = Modifier.height(10.dp))
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp)
        ) {
            options.forEachIndexed { index, option ->
                val isSelected = option.key.equals(activeOption.key, ignoreCase = true)
                var isFocused by remember { mutableStateOf(false) }
                val reduceMotion = LocalReduceMotion.current
                val bgColor by animateColorAsState(
                    targetValue = when {
                        isFocused -> Color.White
                        isSelected -> Color.White.copy(alpha = 0.14f)
                        else -> Color.White.copy(alpha = 0.05f)
                    },
                    animationSpec = if (reduceMotion || !isFocused) snap() else tween(110),
                    label = "tvSubColorPillBg"
                )
                val borderColor = when {
                    isFocused -> Color.White
                    isSelected -> Color.White.copy(alpha = 0.72f)
                    else -> Color.White.copy(alpha = 0.10f)
                }
                val swatchBorderColor = if (isFocused) {
                    Color.Black.copy(alpha = 0.28f)
                } else {
                    Color.White.copy(alpha = 0.24f)
                }

                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp)
                        .clip(pillShape)
                        .background(bgColor, pillShape)
                        .border(if (isSelected && !isFocused) 1.dp else HairlineWidth, borderColor, pillShape)
                        .focusRequester(swatchRequesters[index])
                        .focusProperties {
                            if (index > 0) left = swatchRequesters[index - 1]
                            if (index < options.lastIndex) {
                                right = swatchRequesters[index + 1]
                            } else {
                                right = FocusRequester.Cancel
                            }
                        }
                        .then(
                            if (index == 0) {
                                Modifier.onPreviewKeyEvent { event ->
                                    if (event.type == KeyEventType.KeyDown &&
                                        (event.key == Key.DirectionLeft ||
                                            event.nativeKeyEvent.keyCode == AndroidKeyEvent.KEYCODE_DPAD_LEFT)
                                    ) {
                                        onDismiss()
                                        true
                                    } else false
                                }
                            } else Modifier
                        )
                        .tvClickable(
                            shape = pillShape,
                            focusedScale = 1.04f,
                            pressScale = 0.96f,
                            unfocusedBorderWidth = 0.dp,
                            unfocusedBorderColor = Color.Transparent,
                            focusedBorderWidth = 0.dp,
                            focusedBorderColor = Color.Transparent,
                            focusedElevation = 0.dp,
                            onFocusChange = { isFocused = it },
                            onClick = { onSelectColor(option.key) }
                        )
                        .testTag("tv_sub_color_${option.key.lowercase(Locale.US)}")
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(20.dp)
                            .clip(CircleShape)
                            .background(option.color, CircleShape)
                            .border(1.dp, swatchBorderColor, CircleShape)
                    ) {
                        if (isSelected) {
                            Icon(
                                imageVector = LucideIcons.Check,
                                contentDescription = "${option.label} selected",
                                tint = TvFocusInk,
                                modifier = Modifier.size(12.dp)
                            )
                        }
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(12.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp)
                .height(HairlineWidth)
                .background(Color.White.copy(alpha = 0.08f))
        )
    }
}

@Composable
private fun TvDrawerSourcesContent(
    uiState: PlayerUiState,
    closeFocusRequester: FocusRequester,
    onDismiss: () -> Unit,
    onSelectServer: (ServerSourceOption) -> Unit,
    onSelectQuality: (VideoQualityOption) -> Unit,
    onOpenFullSourceBrowser: () -> Unit
) {
    val listState = rememberLazyListState()
    val quickServers = remember(uiState.availableServers) { uiState.availableServers.take(15) }
    LazyColumn(
        state = listState,
        contentPadding = PaddingValues(bottom = 16.dp),
        modifier = Modifier.fillMaxWidth().tvVerticalScrollFeather(listState)
    ) {
        item(key = "open_full_sources", contentType = "action_row") {
            TvDrawerOptionRow(
                title = "Open Full Source Browser",
                subtitle = "All ${uiState.availableServers.size} sources by provider",
                isSelected = false,
                showDivider = false,
                onClick = onOpenFullSourceBrowser,
                onDismiss = onDismiss,
                modifier = Modifier
                    .focusProperties { up = closeFocusRequester }
                    .testTag("tv_console_open_full_source_browser")
            )
        }

        if (uiState.availableQualities.size > 1) {
            item(key = "header_quality", contentType = "section_title") { TvDrawerSectionTitle("Stream quality") }
            itemsIndexed(
                items = uiState.availableQualities,
                key = { _, it -> "quality_${it.id}" },
                contentType = { _, _ -> "quality_option" }
            ) { index, quality ->
                TvDrawerOptionRow(
                    title = quality.label,
                    subtitle = null,
                    isSelected = quality.id == uiState.selectedQuality.id,
                    showDivider = index < uiState.availableQualities.lastIndex,
                    onClick = { onSelectQuality(quality) },
                    onDismiss = onDismiss
                )
            }
        }

        item(key = "header_quick_switch", contentType = "section_title") { TvDrawerSectionTitle("Quick switch") }
        itemsIndexed(
            items = quickServers,
            key = { index, it -> "quick_${it.id}_$index" },
            contentType = { _, _ -> "quick_source" }
        ) { index, server ->
            val res = formatResolutionBadge(server)
            val ping = server.latencyMs?.takeIf { it > 0 }?.let { "${it} ms" }
            val primarySpecs = listOfNotNull(
                res,
                resolveServerTransportBadge(server),
                server.languageBadge
            ).joinToString(" · ").takeIf { it.isNotBlank() }
            val techSpecs = listOfNotNull(
                server.sourceType,
                server.hdrType,
                server.codec,
                ping,
                server.size
            ).joinToString(" · ").takeIf { it.isNotBlank() }
            val sub = listOfNotNull(primarySpecs, techSpecs).joinToString(" · ")
            TvDrawerOptionRow(
                title = formatTvServerPrimaryTitle(server),
                subtitle = sub,
                isSelected = server.id == uiState.selectedServer?.id,
                showDivider = index < quickServers.lastIndex,
                onClick = { onSelectServer(server) },
                onDismiss = onDismiss,
                modifier = if (index == quickServers.lastIndex) {
                    Modifier.focusProperties { down = FocusRequester.Cancel }
                } else Modifier
            )
        }
    }
}

@Composable
private fun TvDrawerSettingsContent(
    uiState: PlayerUiState,
    closeFocusRequester: FocusRequester,
    onDismiss: () -> Unit,
    onSelectSpeed: (Float) -> Unit,
    onSelectAspectRatio: (AspectRatioMode) -> Unit,
    onSelectSeekInterval: (Int) -> Unit,
    onToggleSmartFailover: (Boolean) -> Unit,
    onSelectSleepTimer: (SleepTimerOption) -> Unit
) {
    val listState = rememberLazyListState()
    val speedOptions = remember { listOf(0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 2.0f) }
    val seekOptions = remember { listOf(5, 10, 15, 30) }
    val aspectOptions = AspectRatioMode.entries
    val sleepOptions = SleepTimerOption.entries

    val speedIdx = speedOptions.indexOfFirst { abs(it - uiState.playbackSpeed) < 0.01f }.coerceAtLeast(2)
    val seekIdx = seekOptions.indexOf(uiState.seekIntervalSeconds).coerceAtLeast(1)
    val aspectIdx = aspectOptions.indexOf(uiState.aspectRatioMode).coerceAtLeast(0)
    val sleepIdx = sleepOptions.indexOf(uiState.selectedSleepTimer).coerceAtLeast(0)

    LazyColumn(
        state = listState,
        contentPadding = PaddingValues(bottom = 16.dp),
        modifier = Modifier.fillMaxWidth().tvVerticalScrollFeather(listState)
    ) {
        item(key = "header_playback", contentType = "section_title") { TvDrawerSectionTitle("Playback", isFirst = true) }
        item(key = "setting_speed", contentType = "stepper_row") {
            TvDrawerStepperRow(
                title = "Playback Speed",
                valueLabel = "${speedOptions[speedIdx]}x",
                showDivider = true,
                onStepPrev = { onSelectSpeed(speedOptions[(speedIdx - 1 + speedOptions.size) % speedOptions.size]) },
                onStepNext = { onSelectSpeed(speedOptions[(speedIdx + 1) % speedOptions.size]) },
                modifier = Modifier.focusProperties { up = closeFocusRequester }
            )
        }
        item(key = "setting_aspect", contentType = "stepper_row") {
            TvDrawerStepperRow(
                title = "Aspect Ratio",
                valueLabel = uiState.aspectRatioMode.label,
                showDivider = true,
                onStepPrev = { onSelectAspectRatio(aspectOptions[(aspectIdx - 1 + aspectOptions.size) % aspectOptions.size]) },
                onStepNext = { onSelectAspectRatio(aspectOptions[(aspectIdx + 1) % aspectOptions.size]) }
            )
        }
        item(key = "setting_seek", contentType = "stepper_row") {
            TvDrawerStepperRow(
                title = "D-Pad Seek Step",
                valueLabel = "${uiState.seekIntervalSeconds}s",
                showDivider = true,
                onStepPrev = { onSelectSeekInterval(seekOptions[(seekIdx - 1 + seekOptions.size) % seekOptions.size]) },
                onStepNext = { onSelectSeekInterval(seekOptions[(seekIdx + 1) % seekOptions.size]) }
            )
        }
        item(key = "setting_sleep", contentType = "stepper_row") {
            TvDrawerStepperRow(
                title = "Sleep Timer",
                valueLabel = uiState.selectedSleepTimer.label,
                showDivider = false,
                onStepPrev = { onSelectSleepTimer(sleepOptions[(sleepIdx - 1 + sleepOptions.size) % sleepOptions.size]) },
                onStepNext = { onSelectSleepTimer(sleepOptions[(sleepIdx + 1) % sleepOptions.size]) }
            )
        }
        item(key = "header_reliability", contentType = "section_title") { TvDrawerSectionTitle("Reliability") }
        item(key = "setting_failover", contentType = "toggle_row") {
            TvDrawerToggleRow(
                title = "Smart Auto-Failover",
                subtitle = "Switch mirror on stall",
                checked = uiState.smartFailoverEnabled,
                showDivider = false,
                onToggle = { onToggleSmartFailover(!uiState.smartFailoverEnabled) },
                onDismiss = onDismiss,
                modifier = Modifier.focusProperties { down = FocusRequester.Cancel }
            )
        }
    }
}

internal fun Modifier.tvVerticalScrollFeather(
    listState: androidx.compose.foundation.lazy.LazyListState,
    fadeHeight: Dp = 14.dp
): Modifier = this
    .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
    .drawWithCache {
        val fadePx = fadeHeight.toPx()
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
            if (listState.canScrollBackward && size.height > fadePx * 2) {
                drawRect(brush = topMask, blendMode = BlendMode.DstIn)
            }
            if (listState.canScrollForward && size.height > fadePx * 2) {
                drawRect(brush = bottomMask, blendMode = BlendMode.DstIn)
            }
        }
    }

@Composable
internal fun TvDrawerSectionTitle(text: String, isFirst: Boolean = false) {
    Text(
        text = text,
        style = AppTypography.labelMedium.copy(
            fontSize = 14.sp,
            letterSpacing = 0.sp,
            fontWeight = FontWeight.Medium
        ),
        color = Color.White.copy(alpha = 0.54f),
        modifier = Modifier.padding(
            start = 14.dp,
            top = if (isFirst) 2.dp else 18.dp,
            bottom = 6.dp
        )
    )
}

@Composable
private fun TvDrawerSegmentTab(
    label: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val reduceMotion = LocalReduceMotion.current
    var isFocused by remember { mutableStateOf(false) }
    val segmentShape = remember { RoundedCornerShape(8.dp) }

    val bgColor by animateColorAsState(
        targetValue = when {
            isFocused -> Color.White
            isSelected -> Color.White.copy(alpha = 0.14f)
            else -> Color.Transparent
        },
        animationSpec = if (reduceMotion || !isFocused) snap() else tween(110),
        label = "tvSubSegBg"
    )
    val inkColor = when {
        isFocused -> TvFocusInk
        isSelected -> Color.White
        else -> Color.White.copy(alpha = 0.66f)
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .height(40.dp)
            .clip(segmentShape)
            .background(bgColor, segmentShape)
            .tvClickable(
                shape = segmentShape,
                focusedScale = 1.02f,
                pressScale = 0.98f,
                unfocusedBorderWidth = 0.dp,
                unfocusedBorderColor = Color.Transparent,
                focusedBorderWidth = 0.dp,
                focusedBorderColor = Color.Transparent,
                focusedElevation = 0.dp,
                onFocusChange = { isFocused = it },
                onClick = onClick
            )
    ) {
        Text(
            text = label,
            style = AppTypography.labelMedium.copy(
                fontSize = 16.sp,
                fontWeight = if (isFocused || isSelected) FontWeight.SemiBold else FontWeight.Medium
            ),
            color = inkColor,
            maxLines = 1
        )
    }
}

@Composable
private fun TvDrawerStepperRow(
    title: String,
    valueLabel: String,
    showDivider: Boolean = true,
    onStepPrev: () -> Unit,
    onStepNext: () -> Unit,
    modifier: Modifier = Modifier
) {
    val reduceMotion = LocalReduceMotion.current
    var isFocused by remember { mutableStateOf(false) }
    val rowShape = remember { RoundedCornerShape(12.dp) }
    val bgColor by animateColorAsState(
        targetValue = if (isFocused) Color.White else Color.Transparent,
        animationSpec = if (reduceMotion || !isFocused) snap() else tween(110),
        label = "tvStepperBg"
    )
    val primaryColor = if (isFocused) TvFocusInk else TextPrimary
    val valueColor = if (isFocused) TvFocusInk else Color.White.copy(alpha = 0.86f)

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxWidth()
                .clip(rowShape)
                .background(bgColor, rowShape)
                .onPreviewKeyEvent { event ->
                    if (event.type == KeyEventType.KeyDown) {
                        val code = event.nativeKeyEvent.keyCode
                        when {
                            event.key == Key.DirectionLeft || code == AndroidKeyEvent.KEYCODE_DPAD_LEFT -> {
                                onStepPrev()
                                true
                            }
                            event.key == Key.DirectionRight || code == AndroidKeyEvent.KEYCODE_DPAD_RIGHT -> {
                                onStepNext()
                                true
                            }
                            else -> false
                        }
                    } else false
                }
                .tvClickable(
                    shape = rowShape,
                    focusedScale = 1.01f,
                    pressScale = 0.985f,
                    unfocusedBorderWidth = 0.dp,
                    unfocusedBorderColor = Color.Transparent,
                    focusedBorderWidth = 0.dp,
                    focusedBorderColor = Color.Transparent,
                    focusedElevation = 0.dp,
                    onFocusChange = { isFocused = it },
                    onClick = onStepNext
                )
                .padding(horizontal = 14.dp, vertical = 14.dp)
        ) {
            Text(
                text = title,
                style = AppTypography.labelLarge.copy(fontSize = 16.sp, fontWeight = if (isFocused) FontWeight.SemiBold else FontWeight.Medium),
                color = primaryColor,
                maxLines = 1
            )
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TvStepperChevronBox(icon = LucideIcons.ChevronLeft, contentDescription = "Previous", isRowFocused = isFocused)
                Text(
                    text = valueLabel,
                    style = AppTypography.labelMedium.copy(fontSize = 14.sp, fontWeight = FontWeight.Medium, fontFeatureSettings = "tnum"),
                    color = valueColor,
                    maxLines = 1,
                    modifier = Modifier.padding(horizontal = 2.dp)
                )
                TvStepperChevronBox(icon = LucideIcons.ChevronRight, contentDescription = "Next", isRowFocused = isFocused)
            }
        }
        if (showDivider && !isFocused) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp)
                    .height(HairlineWidth)
                    .background(Color.White.copy(alpha = 0.08f))
            )
        }
    }
}

@Composable
private fun TvStepperChevronBox(
    icon: ImageVector,
    contentDescription: String,
    isRowFocused: Boolean
) {
    val chevronShape = remember { RoundedCornerShape(6.dp) }
    val chevronBg = if (isRowFocused) Color.Black.copy(alpha = 0.08f) else Color.White.copy(alpha = 0.08f)
    val chevronBorder = if (isRowFocused) Color.Black.copy(alpha = 0.12f) else Color.White.copy(alpha = 0.10f)
    val chevronTint = if (isRowFocused) TvFocusInk else Color.White.copy(alpha = 0.72f)
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier.size(22.dp).clip(chevronShape).background(chevronBg).border(HairlineWidth, chevronBorder, chevronShape)
    ) {
        Icon(imageVector = icon, contentDescription = contentDescription, tint = chevronTint, modifier = Modifier.size(14.dp))
    }
}

@Composable
private fun TvDrawerToggleRow(
    title: String,
    subtitle: String?,
    checked: Boolean,
    showDivider: Boolean = true,
    onToggle: () -> Unit,
    onDismiss: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val reduceMotion = LocalReduceMotion.current
    var isFocused by remember { mutableStateOf(false) }
    val rowShape = remember { RoundedCornerShape(12.dp) }

    val bgColor by animateColorAsState(
        targetValue = if (isFocused) Color.White else Color.Transparent,
        animationSpec = if (reduceMotion || !isFocused) snap() else tween(110),
        label = "tvToggleBg"
    )
    val primaryColor = if (isFocused) TvFocusInk else TextPrimary
    val secondaryColor = if (isFocused) TvFocusMutedInk else Color.White.copy(alpha = 0.56f)

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .clip(rowShape)
                .background(bgColor, rowShape)
                .focusProperties { right = FocusRequester.Cancel }
                .then(
                    if (onDismiss != null) {
                        Modifier.onPreviewKeyEvent { event ->
                            if (event.type == KeyEventType.KeyDown &&
                                (event.key == Key.DirectionLeft ||
                                    event.nativeKeyEvent.keyCode == AndroidKeyEvent.KEYCODE_DPAD_LEFT)
                            ) {
                                onDismiss()
                                true
                            } else false
                        }
                    } else Modifier
                )
                .tvClickable(
                    shape = rowShape,
                    focusedScale = 1.01f,
                    pressScale = 0.985f,
                    unfocusedBorderWidth = 0.dp,
                    unfocusedBorderColor = Color.Transparent,
                    focusedBorderWidth = 0.dp,
                    focusedBorderColor = Color.Transparent,
                    focusedElevation = 0.dp,
                    onFocusChange = { isFocused = it },
                    onClick = onToggle
                )
                .padding(horizontal = 14.dp, vertical = 14.dp)
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = title,
                    style = AppTypography.labelLarge.copy(
                        fontSize = 16.sp,
                        fontWeight = if (isFocused) FontWeight.SemiBold else FontWeight.Medium
                    ),
                    color = primaryColor,
                    maxLines = 1
                )
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        style = AppTypography.labelSmall.copy(fontSize = 14.sp, lineHeight = 19.sp),
                        color = secondaryColor,
                        maxLines = 2
                    )
                }
            }
            TvPlayerSwitchTrack(checked = checked, parentFocused = isFocused)
        }
        if (showDivider && !isFocused) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp)
                    .height(HairlineWidth)
                    .background(Color.White.copy(alpha = 0.08f))
            )
        }
    }
}

@Composable
private fun TvPlayerSwitchTrack(checked: Boolean, parentFocused: Boolean) {
    val reduceMotion = LocalReduceMotion.current
    val knobTravelPx = with(LocalDensity.current) { 20.dp.toPx() }
    val knobOffsetPx by animateFloatAsState(
        targetValue = if (checked) knobTravelPx else 0f,
        animationSpec = if (reduceMotion) snap() else EuthopiarMotionTokens.SpringFocus,
        label = "tvPlayerSwitchKnob"
    )
    val trackBg by animateColorAsState(
        targetValue = when {
            parentFocused && checked -> TvFocusInk
            parentFocused -> TvFocusInk.copy(alpha = 0.20f)
            checked -> Color.White.copy(alpha = 0.84f)
            else -> Color.White.copy(alpha = 0.14f)
        },
        animationSpec = if (reduceMotion) snap() else tween(160),
        label = "tvPlayerSwitchTrack"
    )
    val knobColor = when {
        parentFocused && checked -> Color.White
        parentFocused -> TvFocusInk.copy(alpha = 0.72f)
        checked -> TvFocusInk
        else -> Color.White.copy(alpha = 0.64f)
    }

    Box(
        modifier = Modifier
            .size(width = 44.dp, height = 24.dp)
            .clip(CircleShape)
            .background(trackBg, CircleShape)
            .padding(2.5.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        Box(
            modifier = Modifier
                .graphicsLayer { translationX = knobOffsetPx }
                .size(19.dp)
                .clip(CircleShape)
                .background(knobColor)
        )
    }
}

@Composable
internal fun TvDrawerOptionRow(
    title: String,
    subtitle: String?,
    isSelected: Boolean,
    showDivider: Boolean = true,
    onClick: () -> Unit,
    onDismiss: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val reduceMotion = LocalReduceMotion.current
    var isFocused by remember { mutableStateOf(false) }
    val rowShape = remember { RoundedCornerShape(12.dp) }

    val bgColor by animateColorAsState(
        targetValue = when {
            isFocused -> Color.White
            isSelected -> Color.White.copy(alpha = 0.08f)
            else -> Color.Transparent
        },
        animationSpec = if (reduceMotion || !isFocused) snap() else tween(110),
        label = "tvDrawerRowBg"
    )
    val primaryColor = if (isFocused) TvFocusInk else TextPrimary
    val secondaryColor = if (isFocused) TvFocusMutedInk else Color.White.copy(alpha = 0.56f)

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .clip(rowShape)
                .background(bgColor, rowShape)
                .focusProperties { right = FocusRequester.Cancel }
                .then(
                    if (onDismiss != null) {
                        Modifier.onPreviewKeyEvent { event ->
                            if (event.type == KeyEventType.KeyDown &&
                                (event.key == Key.DirectionLeft ||
                                    event.nativeKeyEvent.keyCode == AndroidKeyEvent.KEYCODE_DPAD_LEFT)
                            ) {
                                onDismiss()
                                true
                            } else false
                        }
                    } else Modifier
                )
                .tvClickable(
                    shape = rowShape,
                    focusedScale = 1.01f,
                    pressScale = 0.985f,
                    unfocusedBorderWidth = 0.dp,
                    unfocusedBorderColor = Color.Transparent,
                    focusedBorderWidth = 0.dp,
                    focusedBorderColor = Color.Transparent,
                    focusedElevation = 0.dp,
                    onFocusChange = { isFocused = it },
                    onClick = onClick
                )
                .padding(horizontal = 14.dp, vertical = 13.dp)
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = title,
                    style = AppTypography.labelLarge.copy(
                        fontSize = 16.sp,
                        fontWeight = if (isFocused || isSelected) FontWeight.SemiBold else FontWeight.Medium
                    ),
                    color = primaryColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        style = AppTypography.labelSmall.copy(fontSize = 14.sp, lineHeight = 18.sp, fontFeatureSettings = "tnum"),
                        color = secondaryColor,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            if (isSelected) {
                Icon(
                    imageVector = LucideIcons.Check,
                    contentDescription = "Selected",
                    tint = if (isFocused) TvFocusInk else Color.White,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
        if (showDivider && !isFocused) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp)
                    .height(HairlineWidth)
                    .background(Color.White.copy(alpha = 0.08f))
            )
        }
    }
}
