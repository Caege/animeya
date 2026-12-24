package eu.kanade.tachiyomi.ui.tv

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.tv.material3.Text
import dev.zacsweers.metrox.viewmodel.metroViewModel
import eu.kanade.tachiyomi.R
import eu.kanade.tachiyomi.ui.updates.UpdatesItem
import eu.kanade.tachiyomi.ui.updates.UpdatesViewModel
import eu.kanade.tachiyomi.util.lang.toLocalDate
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate
import tachiyomi.i18n.MR
import tachiyomi.presentation.core.i18n.stringResource
import androidx.compose.ui.res.stringResource as composeStringResource
import androidx.tv.material3.MaterialTheme as TvMaterialTheme

private sealed interface TvUpdateRow {
    data class Header(val date: LocalDate) : TvUpdateRow
    data class Item(val item: UpdatesItem) : TvUpdateRow
}

@Composable
fun TvUpdatesScreen(
    onOpenAnime: (Long) -> Unit,
    onOpenAiring: () -> Unit,
    onNavigateLeft: () -> Unit,
    focusRequest: Int,
    onFocusRequestHandled: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val viewModel = metroViewModel<UpdatesViewModel>()
    val state by viewModel.state.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    val refreshFocusRequester = remember { FocusRequester() }
    val messageFocusRequester = remember { FocusRequester() }
    var pendingFocus by remember { mutableStateOf(false) }

    LaunchedEffect(focusRequest) {
        if (focusRequest > 0) {
            pendingFocus = true
            onFocusRequestHandled()
        }
    }
    LaunchedEffect(pendingFocus, state.isLoading) {
        if (pendingFocus && !state.isLoading) {
            pendingFocus = false
            runCatching { refreshFocusRequester.requestFocus() }
        }
    }

    Column(modifier = modifier) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = composeStringResource(R.string.tv_updates_title),
                style = TvMaterialTheme.typography.headlineMedium,
                modifier = Modifier.weight(1f),
            )
            TvActionButton(
                text = composeStringResource(R.string.tv_refresh),
                onClick = { scope.launch { viewModel.updateLibrary() } },
                modifier = Modifier
                    .focusRequester(refreshFocusRequester)
                    .onPreviewKeyEvent { event ->
                        if (event.type == KeyEventType.KeyDown && event.key == Key.DirectionLeft) {
                            onNavigateLeft()
                            true
                        } else {
                            false
                        }
                    },
            )
            TvActionButton(
                text = composeStringResource(R.string.tv_open_airing),
                onClick = onOpenAiring,
            )
        }
        Spacer(modifier = Modifier.height(16.dp))

        val rows = buildList {
            var lastDate: LocalDate? = null
            state.items.forEach { item ->
                val date = item.update.dateFetch.toLocalDate()
                if (date != lastDate) {
                    add(TvUpdateRow.Header(date))
                    lastDate = date
                }
                add(TvUpdateRow.Item(item))
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
        ) {
            when {
                state.isLoading -> TvMessageSurface(
                    text = stringResource(MR.strings.loading),
                    focusRequester = messageFocusRequester,
                    onNavigateLeft = onNavigateLeft,
                    modifier = Modifier.fillMaxSize(),
                )
                state.items.isEmpty() -> TvMessageSurface(
                    text = composeStringResource(R.string.tv_no_updates),
                    focusRequester = messageFocusRequester,
                    onNavigateLeft = onNavigateLeft,
                    modifier = Modifier.fillMaxSize(),
                )
                else -> LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    items(
                        items = rows,
                        key = { row ->
                            when (row) {
                                is TvUpdateRow.Header -> "updates-header-${row.date}"
                                is TvUpdateRow.Item -> "updates-item-${row.item.update.episodeId}"
                            }
                        },
                    ) { row ->
                        when (row) {
                            is TvUpdateRow.Header -> {
                                Text(
                                    text = row.date.toString(),
                                    style = TvMaterialTheme.typography.titleMedium,
                                    color = TvMaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(start = 8.dp, top = 8.dp, bottom = 2.dp),
                                )
                            }
                            is TvUpdateRow.Item -> {
                                val update = row.item.update
                                TvFocusableRow(
                                    title = update.animeTitle,
                                    subtitle = update.episodeName.ifBlank { update.episodeUrl },
                                    trailing = if (update.seen) {
                                        composeStringResource(R.string.tv_episode_seen)
                                    } else {
                                        null
                                    },
                                    onClick = { onOpenAnime(update.animeId) },
                                    modifier = Modifier.onPreviewKeyEvent { event ->
                                        if (event.type == KeyEventType.KeyDown &&
                                            event.key == Key.DirectionLeft
                                        ) {
                                            onNavigateLeft()
                                            true
                                        } else {
                                            false
                                        }
                                    },
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
