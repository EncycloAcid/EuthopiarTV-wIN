package com.euthopiar.ui.settings.tv

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.euthopiar.ui.components.EuthopiarGlassDialog
import com.euthopiar.ui.icons.LucideIcons
import com.euthopiar.ui.settings.pages.PlaybackSettingsViewModel
import com.euthopiar.ui.theme.AppFontFamily
import com.euthopiar.ui.theme.HairlineWidth
import com.euthopiar.ui.theme.SubtitleColors
import java.util.Locale

private val TV_QUALITY_OPTIONS = listOf("Auto", "2160p", "1080p", "720p", "480p")
private val TV_BUFFER_OPTIONS = listOf(25, 50, 75, 100)
private val TV_SEEK_OPTIONS = listOf(5, 10, 15, 30)
private val TV_SUBTITLE_COLOR_OPTIONS = listOf(
    "White" to SubtitleColors.White,
    "Yellow" to SubtitleColors.Yellow,
    "Cyan" to SubtitleColors.Cyan,
    "Green" to SubtitleColors.Green,
    "Warm" to SubtitleColors.Warm
)

@Composable
fun TvPlaybackSettingsPane(
    viewModel: PlaybackSettingsViewModel = viewModel()
) {
    val defaultQuality by viewModel.defaultQuality.collectAsState()
    val hardwareAccel by viewModel.hardwareAcceleration.collectAsState()
    val audioPassthrough by viewModel.audioPassthrough.collectAsState()
    val bufferSizeMb by viewModel.bufferSizeMb.collectAsState()
    val smartFailover by viewModel.smartFailover.collectAsState()
    val p2pStreamsEnabled by viewModel.p2pStreamsEnabled.collectAsState()
    val seekInterval by viewModel.seekInterval.collectAsState()
    val autoPlayNext by viewModel.autoPlayNext.collectAsState()
    val countdownDuration by viewModel.countdownDuration.collectAsState()
    val autoSkipIntro by viewModel.autoSkipIntro.collectAsState()
    val skipIntroDuration by viewModel.skipIntroDuration.collectAsState()
    val skipOutroDuration by viewModel.skipOutroDuration.collectAsState()
    val subtitleSize by viewModel.subtitleSize.collectAsState()
    val subtitleColor by viewModel.subtitleColor.collectAsState()
    val subtitleBgEnabled by viewModel.subtitleBgEnabled.collectAsState()
    val subtitleOutline by viewModel.subtitleOutline.collectAsState()
    val externalSubtitles by viewModel.externalSubtitlesEnabled.collectAsState()
    var showResetDialog by remember { mutableStateOf(false) }

    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        TvPlaybackLivePreviewCard(
            quality = defaultQuality,
            hardwareAccel = hardwareAccel,
            audioPassthrough = audioPassthrough,
            subtitleSizeSp = subtitleSize,
            subtitleColor = subtitleColor,
            subtitleBgEnabled = subtitleBgEnabled,
            subtitleOutline = subtitleOutline
        )

        TvPlaybackStreamSection(
            defaultQuality = defaultQuality,
            hardwareAccel = hardwareAccel,
            audioPassthrough = audioPassthrough,
            bufferSizeMb = bufferSizeMb,
            maxBufferMb = viewModel.maxSupportedBufferSizeMb,
            smartFailover = smartFailover,
            p2pStreamsEnabled = p2pStreamsEnabled,
            viewModel = viewModel
        )

        TvPlaybackAutomationSection(
            seekInterval = seekInterval,
            autoPlayNext = autoPlayNext,
            countdownDuration = countdownDuration,
            autoSkipIntro = autoSkipIntro,
            skipIntroDuration = skipIntroDuration,
            skipOutroDuration = skipOutroDuration,
            viewModel = viewModel
        )

        TvPlaybackSubtitlesSection(
            subtitleSize = subtitleSize,
            subtitleColor = subtitleColor,
            subtitleBgEnabled = subtitleBgEnabled,
            subtitleOutline = subtitleOutline,
            externalSubtitles = externalSubtitles,
            onRequestReset = { showResetDialog = true },
            viewModel = viewModel
        )
    }

    if (showResetDialog) {
        EuthopiarGlassDialog(
            title = "Reset Playback Defaults?",
            message = "Restores Auto quality, hardware decoding, 50 MB buffer, 10s D-pad seek step, and default subtitle styling.",
            confirmText = "Reset",
            dismissText = "Cancel",
            icon = LucideIcons.Refresh,
            onConfirm = { viewModel.resetDefaults(); showResetDialog = false },
            onDismiss = { showResetDialog = false }
        )
    }
}

@Composable
private fun TvPlaybackStreamSection(
    defaultQuality: String,
    hardwareAccel: Boolean,
    audioPassthrough: Boolean,
    bufferSizeMb: Int,
    maxBufferMb: Int,
    smartFailover: Boolean,
    p2pStreamsEnabled: Boolean,
    viewModel: PlaybackSettingsViewModel
) {
    TvSettingsSectionHeader("Stream & Decoder")
    TvSettingsSegmentedRow(
        title = "Default stream quality",
        subtitle = "Preferred resolution when sources load",
        options = TV_QUALITY_OPTIONS,
        selected = defaultQuality,
        labelProvider = { if (it == "2160p") "4K UHD" else it },
        onSelected = viewModel::setDefaultQuality
    )
    TvSettingsToggleRow(
        title = "Hardware video acceleration",
        subtitle = "Use hardware MediaCodec decoding",
        checked = hardwareAccel,
        onCheckedChange = viewModel::setHardwareAcceleration
    )
    TvSettingsToggleRow(
        title = "Audio passthrough (HDMI ARC / eARC)",
        subtitle = "Pass raw Dolby Digital, AC3, and DTS bitstreams",
        checked = audioPassthrough,
        onCheckedChange = viewModel::setAudioPassthrough
    )
    TvSettingsSegmentedRow(
        title = "Video buffer size",
        subtitle = "Pre-buffer limit (device max: $maxBufferMb MB)",
        options = TV_BUFFER_OPTIONS,
        selected = bufferSizeMb,
        labelProvider = { "$it MB" },
        isAllowed = { it <= maxBufferMb },
        onSelected = viewModel::setBufferSizeMb
    )
    TvSettingsToggleRow(
        title = "Smart stream failover",
        subtitle = "Switch to next source on stall",
        checked = smartFailover,
        onCheckedChange = viewModel::setSmartFailover
    )
    TvSettingsToggleRow(
        title = "Allow P2P torrent streams",
        subtitle = "Include BitTorrent and magnet sources",
        checked = p2pStreamsEnabled,
        showDivider = false,
        onCheckedChange = viewModel::setP2pStreamsEnabled
    )
}

@Composable
private fun TvPlaybackAutomationSection(
    seekInterval: Int,
    autoPlayNext: Boolean,
    countdownDuration: Int,
    autoSkipIntro: Boolean,
    skipIntroDuration: Int,
    skipOutroDuration: Int,
    viewModel: PlaybackSettingsViewModel
) {
    TvSettingsSectionHeader("Remote Controls & Automation")
    TvSettingsSegmentedRow(
        title = "D-pad seek step",
        subtitle = "Jump duration per Left/Right press",
        options = TV_SEEK_OPTIONS,
        selected = seekInterval,
        labelProvider = { "${it}s" },
        onSelected = viewModel::setSeekInterval
    )
    TvSettingsToggleRow(
        title = "Auto-play next episode",
        subtitle = "Auto-queue next episode on finish",
        checked = autoPlayNext,
        onCheckedChange = viewModel::setAutoPlayNext
    )
    if (autoPlayNext) {
        TvSettingsStepperRow(
            title = "Next episode countdown",
            subtitle = "Countdown before next episode starts",
            value = countdownDuration,
            unit = "s",
            min = 5,
            max = 30,
            step = 5,
            onValueChange = viewModel::setCountdownDuration
        )
    }
    TvSettingsToggleRow(
        title = "Auto-skip intro",
        subtitle = "Skip opening sequences automatically",
        checked = autoSkipIntro,
        onCheckedChange = viewModel::setAutoSkipIntro
    )
    if (autoSkipIntro) {
        TvSettingsStepperRow(
            title = "Intro skip duration",
            subtitle = "Skip length for opening sequences",
            value = skipIntroDuration,
            unit = "s",
            min = 30,
            max = 180,
            step = 5,
            onValueChange = viewModel::setSkipIntroDuration
        )
    }
    TvSettingsStepperRow(
        title = "Outro skip threshold",
        subtitle = "Next prompt threshold before credits end",
        value = skipOutroDuration,
        unit = "s",
        min = 0,
        max = 180,
        step = 10,
        showDivider = false,
        onValueChange = viewModel::setSkipOutroDuration
    )
}

@Composable
private fun TvPlaybackSubtitlesSection(
    subtitleSize: Int,
    subtitleColor: String,
    subtitleBgEnabled: Boolean,
    subtitleOutline: Boolean,
    externalSubtitles: Boolean,
    onRequestReset: () -> Unit,
    viewModel: PlaybackSettingsViewModel
) {
    TvSettingsSectionHeader("Subtitles & Captions")
    TvSettingsStepperRow(
        title = "Subtitle text size",
        value = subtitleSize,
        unit = " sp",
        min = 14,
        max = 36,
        step = 2,
        onValueChange = viewModel::setSubtitleSize
    )
    val selectedColorOption = remember(subtitleColor) {
        TV_SUBTITLE_COLOR_OPTIONS.firstOrNull {
            it.first.equals(subtitleColor.trim(), ignoreCase = true)
        }?.first ?: "White"
    }
    TvSettingsSegmentedRow(
        title = "Subtitle text color",
        options = TV_SUBTITLE_COLOR_OPTIONS.map { it.first },
        selected = selectedColorOption,
        labelProvider = { it },
        swatchProvider = { name -> SubtitleColors.resolve(name) },
        onSelected = { chosen -> viewModel.setSubtitleColor(chosen.uppercase(Locale.US)) }
    )
    TvSettingsToggleRow(
        title = "Subtitle backdrop box",
        subtitle = "Dark background behind captions",
        checked = subtitleBgEnabled,
        onCheckedChange = viewModel::setSubtitleBgEnabled
    )
    TvSettingsToggleRow(
        title = "Subtitle text outline",
        subtitle = "Drop shadow around caption text",
        checked = subtitleOutline,
        onCheckedChange = viewModel::setSubtitleOutline
    )
    TvSettingsToggleRow(
        title = "External online subtitles",
        subtitle = "Fetch subtitles from SubDL and OpenSubtitles",
        checked = externalSubtitles,
        showDivider = false,
        onCheckedChange = viewModel::setExternalSubtitlesEnabled
    )
    Spacer(modifier = Modifier.height(12.dp))
    TvSettingsActionRow(
        title = "Reset playback defaults",
        subtitle = "Restore default playback settings",
        showChevron = false,
        showDivider = false,
        onClick = onRequestReset
    )
}

@Composable
private fun TvPlaybackLivePreviewCard(
    quality: String,
    hardwareAccel: Boolean,
    audioPassthrough: Boolean,
    subtitleSizeSp: Int,
    subtitleColor: String,
    subtitleBgEnabled: Boolean,
    subtitleOutline: Boolean
) {
    val isDesktop = com.euthopiar.ui.navigation.NavChrome.desktopChrome
    val captionColor = SubtitleColors.resolve(subtitleColor)
    val shape = if (isDesktop) RoundedCornerShape(8.dp) else RoundedCornerShape(14.dp)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = if (isDesktop) 116.dp else 132.dp)
            .clip(shape)
            .then(
                if (isDesktop) {
                    Modifier
                        .background(com.euthopiar.ui.theme.LauncherStyle.RailBackground)
                        .border(1.dp, com.euthopiar.ui.theme.LauncherStyle.BorderSubtle, shape)
                } else {
                    Modifier
                        .background(Brush.verticalGradient(listOf(Color(0xFF14151B), Color(0xFF0B0C10))))
                        .border(HairlineWidth, Color.White.copy(alpha = 0.12f), shape)
                }
            )
            .padding(16.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            TvPreviewMetaChip(if (quality == "2160p") "4K UHD" else quality)
            TvPreviewMetaChip(
                if (isDesktop) {
                    if (hardwareAccel) "Hardware Decode" else "Software Decode"
                } else {
                    if (hardwareAccel) "HW MediaCodec" else "Software Decode"
                }
            )
            if (audioPassthrough) TvPreviewMetaChip("Passthrough")
        }
        Spacer(modifier = Modifier.height(14.dp))
        Box(
            modifier = Modifier
                .align(Alignment.CenterHorizontally)
                .clip(RoundedCornerShape(if (isDesktop) 6.dp else 8.dp))
                .background(if (subtitleBgEnabled) Color.Black.copy(alpha = 0.78f) else Color.Transparent)
                .padding(horizontal = 14.dp, vertical = 6.dp)
        ) {
            Text(
                text = "“Dreams are messages from the deep.”",
                textAlign = TextAlign.Center,
                style = TextStyle(
                    fontFamily = AppFontFamily,
                    fontWeight = FontWeight.Medium,
                    fontSize = subtitleSizeSp.coerceIn(14, 36).sp,
                    color = captionColor,
                    shadow = if (subtitleOutline) Shadow(Color.Black, Offset(0f, 1.5f), 4f) else null
                )
            )
        }
    }
}

@Composable
private fun TvPreviewMetaChip(label: String) {
    val isDesktop = com.euthopiar.ui.navigation.NavChrome.desktopChrome
    val chipShape = if (isDesktop) com.euthopiar.ui.theme.LauncherStyle.InnerShape else RoundedCornerShape(6.dp)
    Box(
        modifier = Modifier
            .clip(chipShape)
            .background(if (isDesktop) com.euthopiar.ui.theme.LauncherStyle.SurfaceElevated else Color.White.copy(alpha = 0.08f))
            .border(
                if (isDesktop) 1.dp else HairlineWidth,
                if (isDesktop) com.euthopiar.ui.theme.LauncherStyle.BorderSubtle else Color.White.copy(alpha = 0.12f),
                chipShape
            )
            .padding(horizontal = 10.dp, vertical = 4.dp)
    ) {
        Text(
            text = label,
            style = TextStyle(
                fontFamily = AppFontFamily,
                fontWeight = FontWeight.Medium,
                fontSize = if (isDesktop) 12.sp else 14.sp,
                fontFeatureSettings = "tnum",
                color = Color.White.copy(alpha = 0.84f)
            )
        )
    }
}
