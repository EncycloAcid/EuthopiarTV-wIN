package com.euthopiar.ui.details

import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.Composable
import com.euthopiar.core.model.EpisodeItem
import com.euthopiar.core.model.MediaDetail
import com.euthopiar.ui.details.downloads.DownloadSourcesSheet
import dev.chrisbanes.haze.HazeState

/**
 * Public entry point for DownloadQualitySheet, seamlessly delegating to the redesigned editorial DownloadSourcesSheet.
 * Preserves the exact signature, parameters, and invocation contract.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DownloadQualitySheet(
    detail: MediaDetail,
    episode: EpisodeItem? = null,
    provider: String? = null,
    hazeState: HazeState? = null,
    onDismiss: () -> Unit,
    onDownloadStarted: (message: String) -> Unit
) {
    DownloadSourcesSheet(
        detail = detail,
        episode = episode,
        provider = provider,
        hazeState = hazeState,
        onDismiss = onDismiss,
        onDownloadStarted = onDownloadStarted
    )
}
