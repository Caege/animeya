package eu.kanade.tachiyomi.ui.tv

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.tv.material3.Text
import dev.zacsweers.metrox.viewmodel.assistedMetroViewModel
import eu.kanade.tachiyomi.R
import eu.kanade.tachiyomi.ui.browse.source.globalsearch.GlobalSearchViewModel
import eu.kanade.tachiyomi.ui.browse.source.globalsearch.SearchItemResult
import eu.kanade.tachiyomi.ui.browse.source.globalsearch.SourceFilter
import androidx.compose.material3.Text as M3Text
import androidx.compose.ui.res.stringResource as composeStringResource
import androidx.tv.material3.MaterialTheme as TvMaterialTheme

@Composable
fun TvGlobalSearchScreen(
    initialQuery: String,
    onOpenAnime: (Long) -> Unit,
) {
    val viewModel = assistedMetroViewModel<GlobalSearchViewModel, GlobalSearchViewModel.Factory> {
        create(initialQuery = initialQuery, initialExtensionFilter = null)
    }
    val state by viewModel.state.collectAsStateWithLifecycle()
    val keyboardController = LocalSoftwareKeyboardController.current
    var query by rememberSaveable { mutableStateOf(initialQuery) }
    val searchFocusRequester = remember { FocusRequester() }
    val searchButtonFocusRequester = remember { FocusRequester() }

    fun triggerSearch() {
        viewModel.updateSearchQuery(query)
        viewModel.search()
        keyboardController?.hide()
    }

    LaunchedEffect(Unit) {
        viewModel.setSourceFilter(SourceFilter.All)
        runCatching { searchFocusRequester.requestFocus() }
    }

    val results = remember(state.filteredItems) {
        state.filteredItems.flatMap { (source, result) ->
            if (result is SearchItemResult.Success) {
                result.result.map { anime -> source to anime }
            } else {
                emptyList()
            }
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
            OutlinedTextField(
                value = query,
                onValueChange = {
                    query = it
                    viewModel.updateSearchQuery(it)
                },
                modifier = Modifier
                    .weight(1f)
                    .focusRequester(searchFocusRequester)
                    .onPreviewKeyEvent { event ->
                        if (event.type == KeyEventType.KeyDown && event.key == Key.DirectionRight) {
                            searchButtonFocusRequester.requestFocus()
                            true
                        } else {
                            false
                        }
                    },
                singleLine = true,
                placeholder = {
                    M3Text(text = composeStringResource(R.string.tv_search_hint))
                },
                textStyle = remember { TextStyle(fontSize = 18.sp) },
                shape = RoundedCornerShape(10.dp),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { triggerSearch() }),
            )
            TvActionButton(
                text = composeStringResource(R.string.tv_search_button),
                onClick = { triggerSearch() },
                modifier = Modifier
                    .focusRequester(searchButtonFocusRequester)
                    .onPreviewKeyEvent { event ->
                        if (event.type == KeyEventType.KeyDown && event.key == Key.DirectionLeft) {
                            searchFocusRequester.requestFocus()
                            true
                        } else {
                            false
                        }
                    },
            )
        }
        Spacer(modifier = Modifier.height(12.dp))

        if (state.items.isNotEmpty() && state.progress < state.total) {
            Text(
                text = composeStringResource(
                    R.string.tv_search_progress,
                    state.progress,
                    state.total,
                ),
                style = TvMaterialTheme.typography.bodyMedium,
                color = TvMaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(bottom = 8.dp),
            )
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
        ) {
            when {
                state.items.isEmpty() -> TvEmptyMessage(
                    text = composeStringResource(R.string.tv_search_prompt),
                    modifier = Modifier.fillMaxSize(),
                )

                results.isEmpty() && state.progress < state.total -> TvEmptyMessage(
                    text = composeStringResource(
                        R.string.tv_search_progress,
                        state.progress,
                        state.total,
                    ),
                    modifier = Modifier.fillMaxSize(),
                )

                results.isEmpty() -> TvEmptyMessage(
                    text = composeStringResource(R.string.tv_search_no_results),
                    modifier = Modifier.fillMaxSize(),
                )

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
                        itemsIndexed(
                            items = results,
                            key = { _, item -> "${item.first.id}-${item.second.id}" },
                        ) { _, item ->
                            val (source, anime) = item
                            TvAnimeGridCard(
                                anime = anime,
                                subtitle = source.name,
                                onClick = { onOpenAnime(anime.id) },
                            )
                        }
                    }
                }
            }
        }
    }
}
