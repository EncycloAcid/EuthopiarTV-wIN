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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Refresh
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
import com.euthopiar.ui.settings.pages.PlaybackSettingsViewModel
import com.euthopiar.ui.theme.AppFontFamily

private val TV_QUALITY_OPTIONS = listOf("Auto", "2160p", "1080p", "720p", "480p")
private val TV_BUFFER_OPTIONS = listOf(25, 50, 75, 100)
private val TV_SEEK_OPTIONS = listOf(5, 10, 15, 30)
private val TV_SUBTITLE_COLOR_OPTIONS = listOf(
    "White" to Color.White,
    "Yellow" to Color(0xFFFFD60A),
    "Cyan" to Color(0xFF64D2FF),
    "Green" to Color(0xFF4CC38A),
    "Warm" to Color(0xFFFFE5B4)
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
            icon = Icons.Outlined.Refresh,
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
        subtitle = "Preferred resolution selected automatically when sources load",
        options = TV_QUALITY_OPTIONS,
        selected = defaultQuality,
        labelProvider = { if (it == "2160p") "4K UHD" else it },
        onSelected = viewModel::setDefaultQuality
    )
    TvSettingsToggleRow(
        title = "Hardware video acceleration",
        subtitle = "Use TV GPU MediaCodec for smooth 4K HDR playback",
        checked = hardwareAccel,
        onCheckedChange = viewModel::setHardwareAcceleration
    )
    TvSettingsToggleRow(
        title = "Audio passthrough (HDMI ARC / eARC)",
        subtitle = "Send raw Dolby Digital, AC3, and DTS bitstreams to your soundbar or AVR",
        checked = audioPassthrough,
        onCheckedChange = viewModel::setAudioPassthrough
    )
    TvSettingsSegmentedRow(
        title = "Video buffer size",
        subtitle = "Memory pre-buffered ahead of playback (device limit: $maxBufferMb MB)",
        options = TV_BUFFER_OPTIONS,
        selected = bufferSizeMb,
        labelProvider = { "$it MB" },
        isAllowed = { it <= maxBufferMb },
        onSelected = viewModel::setBufferSizeMb
    )
    TvSettingsToggleRow(
        title = "Smart stream failover",
        subtitle = "Automatically switch to the next working source if a stream stalls",
        checked = smartFailover,
        onCheckedChange = viewModel::setSmartFailover
    )
    TvSettingsToggleRow(
        title = "Allow P2P torrent streams",
        subtitle = "Include BitTorrent and magnet swarm sources alongside direct HTTPS streams",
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
        subtitle = "Forward and rewind jump per remote press during playback",
        options = TV_SEEK_OPTIONS,
        selected = seekInterval,
        labelProvider = { "${it}s" },
        onSelected = viewModel::setSeekInterval
    )
    TvSettingsToggleRow(
        title = "Auto-play next episode",
        subtitle = "Queue the next chapter automatically when an episode finishes",
        checked = autoPlayNext,
        onCheckedChange = viewModel::setAutoPlayNext
    )
    if (autoPlayNext) {
        TvSettingsStepperRow(
            title = "Next episode countdown",
            subtitle = "Delay before launching the next episode automatically",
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
        subtitle = "Jump past opening title sequences automatically",
        checked = autoSkipIntro,
        onCheckedChange = viewModel::setAutoSkipIntro
    )
    if (autoSkipIntro) {
        TvSettingsStepperRow(
            title = "Intro skip duration",
            subtitle = "Length to skip when an opening sequence begins",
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
        subtitle = "Trigger end-credits jump before the final seconds of an episode",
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
        subtitle = "Scaled for 10-foot living room legibility",
        value = subtitleSize,
        unit = " sp",
        min = 14,
        max = 36,
        step = 2,
        onValueChange = viewModel::setSubtitleSize
    )
    TvSettingsSegmentedRow(
        title = "Subtitle text color",
        subtitle = "Live preview updates in the cinema frame above",
        options = TV_SUBTITLE_COLOR_OPTIONS.map { it.first },
        selected = subtitleColor,
        labelProvider = { it },
        swatchProvider = { name -> TV_SUBTITLE_COLOR_OPTIONS.firstOrNull { it.first == name }?.second },
        onSelected = viewModel::setSubtitleColor
    )
    TvSettingsToggleRow(
        title = "Subtitle backdrop box",
        subtitle = "Semi-opaque dark backdrop behind captions on bright scenes",
        checked = subtitleBgEnabled,
        onCheckedChange = viewModel::setSubtitleBgEnabled
    )
    TvSettingsToggleRow(
        title = "Subtitle text outline",
        subtitle = "Crisp edge shadow around caption letters",
        checked = subtitleOutline,
        onCheckedChange = viewModel::setSubtitleOutline
    )
    TvSettingsToggleRow(
        title = "External online subtitles",
        subtitle = "Fetch extra subtitle tracks from SubDL and OpenSubtitles",
        checked = externalSubtitles,
        showDivider = false,
        onCheckedChange = viewModel::setExternalSubtitlesEnabled
    )
    Spacer(modifier = Modifier.height(12.dp))
    TvSettingsActionRow(
        title = "Reset playback defaults",
        subtitle = "Restore decoder, buffer, remote skip, and caption settings",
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
    val captionColor = TV_SUBTITLE_COLOR_OPTIONS.firstOrNull { it.first.equals(subtitleColor, true) }?.second ?: Color.White
    val shape = RoundedCornerShape(14.dp)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(132.dp)
            .clip(shape)
            .background(Brush.verticalGradient(listOf(Color(0xFF14151B), Color(0xFF0B0C10))))
            .border(0.5.dp, Color.White.copy(alpha = 0.12f), shape)
            .padding(16.dp)
    ) {
        Row(
            modifier = Modifier.align(Alignment.TopStart),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            TvPreviewMetaChip(if (quality == "2160p") "4K UHD" else quality)
            TvPreviewMetaChip(if (hardwareAccel) "HW MediaCodec" else "Software Decode")
            if (audioPassthrough) TvPreviewMetaChip("Passthrough")
        }
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .clip(RoundedCornerShape(8.dp))
                .background(if (subtitleBgEnabled) Color.Black.copy(alpha = 0.72f) else Color.Transparent)
                .padding(horizontal = 14.dp, vertical = 6.dp)
        ) {
            Text(
                text = "“Dreams are messages from the deep.”",
                textAlign = TextAlign.Center,
                style = TextStyle(
                    fontFamily = AppFontFamily,
                    fontWeight = FontWeight.Medium,
                    fontSize = (subtitleSizeSp.coerceIn(14, 24)).sp,
                    color = captionColor,
                    shadow = if (subtitleOutline) Shadow(Color.Black, Offset(0f, 1.5f), 4f) else null
                )
            )
        }
    }
}

@Composable
private fun TvPreviewMetaChip(label: String) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(Color.White.copy(alpha = 0.08f))
            .border(0.5.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(6.dp))
            .padding(horizontal = 10.dp, vertical = 4.dp)
    ) {
        Text(
            text = label,
            style = TextStyle(fontFamily = AppFontFamily, fontWeight = FontWeight.Medium, fontSize = 11.5.sp, fontFeatureSettings = "tnum", color = Color.White.copy(alpha = 0.84f))
        )
    }
}
