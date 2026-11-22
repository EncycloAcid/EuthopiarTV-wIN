package com.euthopiar.ui.search

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import com.euthopiar.core.model.MediaItem

@Composable
fun SearchScreen(
    onMediaClick: (MediaItem) -> Unit,
    onPlayMedia: ((MediaItem) -> Unit)? = null,
    @Suppress("UNUSED_PARAMETER") onNavigateToPluginManager: (() -> Unit)? = null,
    viewModel: SearchViewModel = viewModel(),
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsState()
    val query by viewModel.currentQuery.collectAsState()
    val recentSearches by viewModel.recentSearches.collectAsState()
    val isResultsActive by viewModel.isResultsActive.collectAsState()
    val selectedType by viewModel.selectedTypeFilter.collectAsState()
    val selectedGenre by viewModel.selectedGenreFilter.collectAsState()
    val selectedYear by viewModel.selectedYearFilter.collectAsState()
    val selectedSort by viewModel.selectedSort.collectAsState()
    val cachedTrending by viewModel.cachedTrendingItems.collectAsState()
    val isRefining by viewModel.isRefining.collectAsState()

    TvSearchScreen(
        uiState = uiState,
        query = query,
        recentSearches = recentSearches,
        isResultsActive = isResultsActive,
        selectedType = selectedType,
        selectedGenre = selectedGenre,
        selectedYear = selectedYear,
        selectedSort = selectedSort,
        cachedTrending = cachedTrending,
        isRefining = isRefining,
        onQueryChange = viewModel::onQueryChange,
        onSubmitImmediateSearch = viewModel::submitImmediateSearch,
        onClearQuery = viewModel::clearQuery,
        onBackToSearch = viewModel::backToSearch,
        onSetTypeFilter = viewModel::setTypeFilter,
        onSetGenreFilter = viewModel::setGenreFilter,
        onSetYearFilter = viewModel::setYearFilter,
        onSetSort = viewModel::setSort,
        onClearFilters = viewModel::clearFilters,
        onRemoveRecentSearch = viewModel::removeRecentSearch,
        onClearRecentSearches = viewModel::clearRecentSearches,
        onRetrySearch = viewModel::retrySearch,
        onMediaClick = onMediaClick,
        onPlayMedia = onPlayMedia,
        modifier = modifier
    )
}
