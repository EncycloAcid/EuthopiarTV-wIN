package com.euthopiar.ui.player

import androidx.compose.runtime.Immutable
import com.euthopiar.core.model.EpisodeItem
import com.euthopiar.core.model.MediaType
import com.euthopiar.core.model.StreamSource
import com.euthopiar.data.local.PlaybackHistoryEntity

enum class AspectRatioMode(val label: String) {
    FIT("Fit"),
    ZOOM("Zoom (Fill)"),
    FIXED_16_9("16:9 Standard"),
    STRETCH("Stretch")
}

enum class DialogueBoostLevel(val label: String, val gainMb: Int) {
    OFF("Off", 0),
    LOW("Low (+3 dB)", 300),
    MEDIUM("Medium (+6 dB)", 600),
    HIGH("High (+9 dB)", 900)
}

enum class SleepTimerOption(val minutes: Int, val label: String) {
    OFF(0, "Off"),
    MIN_15(15, "15 Minutes"),
    MIN_30(30, "30 Minutes"),
    MIN_45(45, "45 Minutes"),
    MIN_60(60, "60 Minutes"),
    END_OF_EPISODE(-1, "End of Episode")
}

enum class ServerHealthCategory(val label: String, val colorHex: Long) {
    EXCELLENT("Excellent", 0xFF4CAF50),
    AVERAGE("Average", 0xFFFFC107),
    POOR("Poor", 0xFFFF9800),
    UNWATCHABLE("Unwatchable", 0xFFF44336)
}

data class ServerSourceOption(
    val id: String,
    val serverName: String,
    val resolutionLabel: String = "Auto",
    val label: String = if (serverName.isNotBlank() && resolutionLabel.isNotBlank()) "$serverName ($resolutionLabel)" else serverName,
    val streamSource: StreamSource,
    val latencyMs: Long? = null,
    val healthCategory: ServerHealthCategory? = null,
    val audioBadge: String? = null,
    val size: String? = null,
    val seeders: Int? = null,
    val isCached: Boolean = false,
    val isTorrent: Boolean = false,
    val hdrType: String? = null,
    val codec: String? = null,
    val addonNames: List<String> = emptyList(),
    val primaryServer: String? = null,
    val subServer: String? = null,
    val streamTypeBadge: String? = null,
    val audioFormat: String? = null,
    val sourceType: String? = null,
    val technicalTags: List<String> = emptyList(),
    val languageBadge: String? = null,
    val description: String? = null
)

data class VideoQualityOption(
    val id: String,
    val label: String,
    val height: Int? = null,
    val bitrate: Int? = null,
    val groupIndex: Int = -1,
    val trackIndex: Int = -1,
    val isAuto: Boolean = false,
    val latencyMs: Long? = null,
    val healthCategory: ServerHealthCategory? = null,
    val linkedServerId: String? = null,
    val isServerSwitch: Boolean = false
)

data class SubtitleOption(
    val id: String,
    val label: String,
    val language: String? = null,
    val url: String? = null,
    val headers: Map<String, String> = emptyMap()
)

data class AudioTrackOption(
    val id: String = "",
    val label: String = "",
    val language: String? = null,
    val isoCode: String = language ?: "en",
    val displayName: String = label.ifBlank { language ?: "Default" },
    val isSelected: Boolean = false,
    val trackIndex: Int = -1,
    val groupIndex: Int = -1,
    val isAuto: Boolean = false
)

data class PlayerUiState(
    val isLoading: Boolean = true,
    val isBuffering: Boolean = false,
    val errorMessage: String? = null,
    val userError: com.euthopiar.ui.util.UserError? = null,
    val mediaId: String = "",
    val mediaType: MediaType = MediaType.MOVIE,
    val mediaTitle: String = "",
    val episodeTitle: String? = null,
    val providerName: String = "Universal",
    val seasonNumber: Int? = null,
    val episodeNumber: Int? = null,
    val isPlaying: Boolean = false,
    val hasRenderedFirstFrame: Boolean = false,
    val isOfflinePlayback: Boolean = false,
    val currentPositionMs: Long = 0L,
    val durationMs: Long = 0L,
    val bufferedPositionMs: Long = 0L,
    val availableServers: List<ServerSourceOption> = emptyList(),
    val selectedServer: ServerSourceOption? = null,
    val availableQualities: List<VideoQualityOption> = listOf(VideoQualityOption("auto", "Auto (Adaptive)", isAuto = true)),
    val selectedQuality: VideoQualityOption = VideoQualityOption("auto", "Auto (Adaptive)", isAuto = true),
    val availableSubtitles: List<SubtitleOption> = listOf(SubtitleOption("off", "Off")),
    val selectedSubtitle: SubtitleOption = SubtitleOption("off", "Off"),
    val availableAudioTracks: List<AudioTrackOption> = listOf(AudioTrackOption("auto", "Auto (Default)", isAuto = true)),
    val selectedAudioTrack: AudioTrackOption = AudioTrackOption("auto", "Auto (Default)", isAuto = true),
    val dialogueBoostLevel: DialogueBoostLevel = DialogueBoostLevel.OFF,
    val isNightModeDrcEnabled: Boolean = false,
    val selectedSleepTimer: SleepTimerOption = SleepTimerOption.OFF,
    val sleepTimerRemainingSeconds: Int? = null,
    val playbackSpeed: Float = 1.0f,
    val isFastForwarding2x: Boolean = false,
    val aspectRatioMode: AspectRatioMode = AspectRatioMode.FIT,
    val controlsVisible: Boolean = true,
    val hasPrevEpisode: Boolean = false,
    val hasNextEpisode: Boolean = false,
    val toastMessage: String? = null,
    val isScrubbing: Boolean = false,
    val scrubPositionMs: Long = 0L,
    val resumeNotice: String? = null,
    val subtitleOffsetMs: Long = 0L,
    val subtitleSizeSp: Int = 18,
    val subtitleBackgroundEnabled: Boolean = false,
    val subtitleColor: String = "WHITE",
    val subtitleOutline: Boolean = true,
    val seekIntervalSeconds: Int = 10,
    val availableEpisodes: List<EpisodeItem> = emptyList(),
    val availableSeasons: List<Int> = emptyList(),
    val isEpisodeSelectorOpen: Boolean = false,
    val selectedSeasonForSelector: Int = 1,
    val episodePlaybackMap: Map<Pair<Int, Int>, PlaybackHistoryEntity> = emptyMap(),
    val isEpisodesLoading: Boolean = false,
    val activeSidePanel: PlayerSidePanelType = PlayerSidePanelType.NONE,
    val smartFailoverEnabled: Boolean = false,
    val isScreenLocked: Boolean = false,
    val pinchAspectToast: String? = null,
    val qualityIndicatorToast: String? = null,
    val showUpNextCard: Boolean = false,
    val upNextCountdownSeconds: Int = 10,
    val upNextTotalSeconds: Int = 10,
    val upNextEpisode: EpisodeItem? = null,
    val isSearchingExternalSubtitles: Boolean = false,
    val showSkipIntro: Boolean = false,
    val showSkipOutro: Boolean = false,
    val skipIntroSeconds: Int = 85,
    val skipOutroSeconds: Int = 90,
    val skipIntroLabel: String = "Skip Intro",
    val backdropUrl: String? = null,
    val posterUrl: String? = null,
    val mediaFormatInfo: MediaFormatInfo = MediaFormatInfo(),
    val failoverNotice: FailoverNotice? = null,
    val qualityConflictNotice: com.euthopiar.core.network.QualityConflict? = null,
    val isP2pStream: Boolean = false,
    val p2pPeers: Int = 0,
    val p2pSeeds: Int = 0,
    val p2pDownloadSpeed: Long = 0L,
    val p2pBufferProgress: Float = 0f,
    val p2pPhaseLabel: String? = null,
    val isSearchingStreams: Boolean = false,
    val isLiveStream: Boolean = false,
    val logoUrl: String? = null,
    val genres: List<String> = emptyList(),
    val cast: List<com.euthopiar.core.model.CastMember> = emptyList(),
    val directors: List<String> = emptyList(),
    val rating: String? = null,
    val rottenTomatoesRating: String? = null,
    val contentRating: String? = null,
    val releaseYear: Int? = null,
    val runtimeLabel: String? = null,
    val synopsis: String? = null,
    val seasonNames: Map<Int, String> = emptyMap(),
    val seasonYears: Map<Int, Int> = emptyMap(),
    val isPrePlaySourceSelectionActive: Boolean = false,
    val prePlayElapsedSeconds: Int = 0,
    val prePlayCountdownRemainingSeconds: Int = 15,
    val isPrePlayAutoPlayPaused: Boolean = false,
    val prePlayBestServer: ServerSourceOption? = null,
    val isPrePlayBestServerLocked: Boolean = false
)

@Immutable
data class TvPlaybackTimeline(
    val currentPositionMs: Long = 0L,
    val bufferedPositionMs: Long = 0L,
    val durationMs: Long = 0L,
    val isScrubbing: Boolean = false,
    val scrubPositionMs: Long = 0L
)

data class MediaFormatInfo(
    val resolutionBadge: String? = null,
    val dynamicRangeBadge: String? = null,
    val audioBadge: String? = null,
    val hasDolbyVision: Boolean = false,
    val hasDolbyAudio: Boolean = false,
    val hasAtmos: Boolean = false,
    val hasHdr: Boolean = false
) {
    val hasAnyBadge: Boolean
        get() = !resolutionBadge.isNullOrBlank() || !dynamicRangeBadge.isNullOrBlank() || !audioBadge.isNullOrBlank()
}
