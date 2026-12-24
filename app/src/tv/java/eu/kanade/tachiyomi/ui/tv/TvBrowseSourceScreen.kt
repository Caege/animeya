package eu.kanade.tachiyomi.ui.tv

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.paging.LoadState
import androidx.tv.material3.Text
import dev.zacsweers.metrox.viewmodel.assistedMetroViewModel
import eu.kanade.tachiyomi.R
import eu.kanade.tachiyomi.animesource.online.AnimeHttpSource
import eu.kanade.tachiyomi.ui.browse.source.browse.BrowseSourceViewModel
import eu.kanade.tachiyomi.ui.browse.source.browse.BrowseSourceViewModel.Listing
import mihon.presentation.core.util.collectAsLazyPagingItems
import tachiyomi.domain.source.interactor.GetRemoteAnime
import tachiyomi.domain.source.model.StubSource
import tachiyomi.i18n.MR
import tachiyomi.presentation.core.i18n.stringResource
import androidx.compose.ui.res.stringResource as composeStringResource
import androidx.tv.material3.MaterialTheme as TvMaterialTheme

@Composable
fun TvBrowseSourceScreen(
    sourceId: Long,
    listingQuery: String?,
    onOpenAnime: (Long) -> Unit,
    onOpenPage: (title: String, url: String) -> Unit,
) {
    val viewModel = assistedMetroViewModel<BrowseSourceViewModel, BrowseSourceViewModel.Factory> {
        create(
            sourceId = sourceId,
            listingQuery = listingQuery ?: GetRemoteAnime.QUERY_POPULAR,
        )
    }
    val state by viewModel.state.collectAsStateWithLifecycle()
    val source = state.source

    if (source == null) {
        TvEmptyMessage(
            text = stringResource(MR.strings.loading),
            modifier = Modifier.fillMaxSize(),
        )
        return
    }

    if (source is StubSource) {
        TvEmptyMessage(
            text = stringResource(MR.strings.source_not_installed, source.toString()),
            modifier = Modifier.fillMaxSize(),
        )
        return
    }

    val animeList = viewModel.animePagerFlowFlow.collectAsLazyPagingItems()
    val popularFocusRequester = remember { FocusRequester() }
    val homeUrl = remember(source) {
        (source as? AnimeHttpSource)?.let { runCatching { it.getHomeUrl() }.getOrNull() }
    }
    var initialFocusDone by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(source) {
        if (!initialFocusDone) {
            initialFocusDone = true
            runCatching { popularFocusRequester.requestFocus() }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 32.dp, vertical = 24.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = source.name,
                style = TvMaterialTheme.typography.headlineMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            TvActionButton(
                text = stringResource(MR.strings.popular),
                onClick = {
                    viewModel.resetFilters()
                    viewModel.setListing(Listing.Popular)
                },
                selected = state.listing == Listing.Popular,
                modifier = Modifier.focusRequester(popularFocusRequester),
            )
            if (source.supportsLatest) {
                TvActionButton(
                    text = stringResource(MR.strings.latest),
                    onClick = {
                        viewModel.resetFilters()
                        viewModel.setListing(Listing.Latest)
                    },
                    selected = state.listing == Listing.Latest,
                )
            }
            if (!homeUrl.isNullOrBlank()) {
                TvActionButton(
                    text = composeStringResource(R.string.tv_source_page),
                    onClick = { onOpenPage(source.name, homeUrl) },
                )
            }
        }
        Spacer(modifier = Modifier.height(12.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
        ) {
            val errorState = animeList.loadState.refresh as? LoadState.Error
                ?: animeList.loadState.append as? LoadState.Error

            when {
                animeList.itemCount == 0 && animeList.loadState.refresh is LoadState.Loading -> {
                    TvEmptyMessage(
                        text = stringResource(MR.strings.loading),
                        modifier = Modifier.fillMaxSize(),
                    )
                }
                animeList.itemCount == 0 && errorState != null -> {
                    TvEmptyMessage(
                        text = errorState.error.message ?: stringResource(MR.strings.no_results_found),
                        actionText = composeStringResource(R.string.tv_retry),
                        onAction = { animeList.retry() },
                        modifier = Modifier.fillMaxSize(),
                    )
                }
                animeList.itemCount == 0 -> {
                    TvEmptyMessage(
                        text = stringResource(MR.strings.no_results_found),
                        modifier = Modifier.fillMaxSize(),
                    )
                }
                else -> BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                    val contentInset = 16.dp
                    val horizontalSpacing = 20.dp
                    val verticalSpacing = 20.dp
                    val minCellWidth = 190.dp
                    val availableWidth = (maxWidth - (contentInset + contentInset))
                        .coerceAtLeast(0.dp)
                    val columnCount = (
                        (availableWidth + horizontalSpacing) /
                            (minCellWidth + horizontalSpacing)
                        )
                        .toInt()
                        .coerceAtLeast(1)
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(columnCount),
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(
                            start = contentInset,
                            end = contentInset,
                            top = 8.dp,
                            bottom = 28.dp,
                        ),
                        horizontalArrangement = Arrangement.spacedBy(horizontalSpacing),
                        verticalArrangement = Arrangement.spacedBy(verticalSpacing),
                    ) {
                        items(count = animeList.itemCount) { index ->
                            val anime = animeList[index]?.value
                            if (anime != null) {
                                TvAnimeGridCard(
                                    anime = anime,
                                    onClick = { onOpenAnime(anime.id) },
                                    modifier = Modifier.padding(0.dp),
                                )
                            } else {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .aspectRatio(2f / 3f),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
