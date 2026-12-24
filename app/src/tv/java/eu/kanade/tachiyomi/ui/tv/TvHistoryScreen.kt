package eu.kanade.tachiyomi.ui.tv

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.tv.material3.Text
import dev.zacsweers.metrox.viewmodel.metroViewModel
import eu.kanade.presentation.history.HistoryUiModel
import eu.kanade.presentation.util.formatEpisodeNumber
import eu.kanade.tachiyomi.R
import eu.kanade.tachiyomi.ui.history.HistoryViewModel
import tachiyomi.i18n.MR
import tachiyomi.presentation.core.i18n.stringResource
import androidx.compose.ui.res.stringResource as composeStringResource
import androidx.tv.material3.MaterialTheme as TvMaterialTheme

@Composable
fun TvHistoryScreen(
    onNavigateLeft: () -> Unit,
    focusRequest: Int,
    onFocusRequestHandled: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val viewModel = metroViewModel<HistoryViewModel>()
    val state by viewModel.state.collectAsStateWithLifecycle()
    val firstItemFocusRequester = remember { FocusRequester() }
    val messageFocusRequester = remember { FocusRequester() }
    var pendingFocus by remember { mutableStateOf(false) }

    val list = state.list
    val firstItemIndex = remember(list) {
        list?.indexOfFirst { it is HistoryUiModel.Item } ?: -1
    }

    LaunchedEffect(focusRequest) {
        if (focusRequest > 0) {
            pendingFocus = true
            onFocusRequestHandled()
        }
    }
    LaunchedEffect(pendingFocus, list) {
        if (pendingFocus && list != null) {
            pendingFocus = false
            runCatching {
                if (firstItemIndex >= 0) {
                    firstItemFocusRequester.requestFocus()
                } else {
                    messageFocusRequester.requestFocus()
                }
            }
        }
    }

    Column(modifier = modifier) {
        Text(
            text = composeStringResource(R.string.tv_history_title),
            style = TvMaterialTheme.typography.headlineMedium,
            modifier = Modifier.padding(bottom = 16.dp),
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
        ) {
            when {
                list == null -> TvMessageSurface(
                    text = stringResource(MR.strings.loading),
                    focusRequester = messageFocusRequester,
                    onNavigateLeft = onNavigateLeft,
                    modifier = Modifier.fillMaxSize(),
                )
                list.isEmpty() -> TvMessageSurface(
                    text = composeStringResource(R.string.tv_no_history),
                    focusRequester = messageFocusRequester,
                    onNavigateLeft = onNavigateLeft,
                    modifier = Modifier.fillMaxSize(),
                )
                else -> LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    itemsIndexed(
                        items = list,
                        key = { _, model -> model.key },
                    ) { index, model ->
                        when (model) {
                            is HistoryUiModel.Header -> {
                                Text(
                                    text = model.date.toString(),
                                    style = TvMaterialTheme.typography.titleMedium,
                                    color = TvMaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(start = 8.dp, top = 8.dp, bottom = 2.dp),
                                )
                            }
                            is HistoryUiModel.Item -> {
                                val history = model.item
                                val episodeLabel = if (history.episodeNumber > -1) {
                                    composeStringResource(
                                        R.string.tv_episode_number,
                                        formatEpisodeNumber(history.episodeNumber),
                                    )
                                } else {
                                    null
                                }
                                TvFocusableRow(
                                    title = history.title,
                                    subtitle = episodeLabel,
                                    onClick = {
                                        context.startActivity(
                                            TvPlayerActivity.newIntent(
                                                context = context,
                                                animeId = history.animeId,
                                                episodeId = history.episodeId,
                                            ),
                                        )
                                    },
                                    modifier = Modifier
                                        .then(
                                            if (index == firstItemIndex) {
                                                Modifier.focusRequester(firstItemFocusRequester)
                                            } else {
                                                Modifier
                                            },
                                        )
                                        .onPreviewKeyEvent { event ->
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
