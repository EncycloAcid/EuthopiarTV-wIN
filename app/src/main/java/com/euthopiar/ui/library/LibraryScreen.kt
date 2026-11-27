package com.euthopiar.ui.library

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import com.euthopiar.core.model.MediaType
import com.euthopiar.download.DownloadItem
import com.euthopiar.ui.components.LocalTvContentFocusRoute
import com.euthopiar.ui.navigation.NavTab

@Composable
fun LibraryScreen(
    onMediaClick: (mediaId: String, type: MediaType, provider: String?) -> Unit,
    onPlayMedia: (mediaId: String, title: String, epTitle: String?, season: Int?, episode: Int?, type: MediaType) -> Unit,
    onExploreClick: (() -> Unit)? = null,
    initialFilter: LibraryFilter? = null,
    viewModel: LibraryViewModel = viewModel(),
    modifier: Modifier = Modifier
) {
    LibraryScreen(
        onMediaClick = onMediaClick,
        onPlayMedia = { mId, title, epTitle, season, episode, type, _, _ ->
            onPlayMedia(mId, title, epTitle, season, episode, type)
        },
        onPlayDownload = null,
        onExploreClick = onExploreClick,
        initialFilter = initialFilter,
        viewModel = viewModel,
        modifier = modifier
    )
}

@Composable
fun LibraryScreen(
    onMediaClick: (mediaId: String, type: MediaType, provider: String?) -> Unit,
    onPlayMedia: (mediaId: String, title: String, epTitle: String?, season: Int?, episode: Int?, type: MediaType, provider: String?, episodeData: String?) -> Unit,
    @Suppress("UNUSED_PARAMETER") onPlayDownload: ((DownloadItem) -> Unit)? = null,
    onExploreClick: (() -> Unit)? = null,
    initialFilter: LibraryFilter? = null,
    viewModel: LibraryViewModel = viewModel(),
    modifier: Modifier = Modifier
) {
    val activeFocusRoute = LocalTvContentFocusRoute.current
    if (activeFocusRoute == null) {
        CompositionLocalProvider(LocalTvContentFocusRoute provides NavTab.LIBRARY.route) {
            TvLibraryScreen(
                viewModel = viewModel,
                onMediaClick = onMediaClick,
                onPlayMedia = onPlayMedia,
                onExploreClick = onExploreClick,
                initialFilter = initialFilter,
                modifier = modifier
            )
        }
    } else {
        TvLibraryScreen(
            viewModel = viewModel,
            onMediaClick = onMediaClick,
            onPlayMedia = onPlayMedia,
            onExploreClick = onExploreClick,
            initialFilter = initialFilter,
            modifier = modifier
        )
    }
}
