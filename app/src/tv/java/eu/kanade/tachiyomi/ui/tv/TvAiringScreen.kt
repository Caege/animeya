package eu.kanade.tachiyomi.ui.tv

import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.tv.material3.Text
import animiru.feature.airing.AiringUIModel
import animiru.feature.airing.AiringViewModel
import dev.zacsweers.metrox.viewmodel.metroViewModel
import eu.kanade.tachiyomi.R
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import java.util.Locale
import androidx.compose.ui.res.stringResource as composeStringResource
import androidx.tv.material3.MaterialTheme as TvMaterialTheme

@Composable
fun TvAiringScreen(
    onOpenAnime: (Long) -> Unit,
    onSearch: (String) -> Unit,
) {
    val viewModel = metroViewModel<AiringViewModel>()
    val state by viewModel.state.collectAsStateWithLifecycle()
    val firstItemFocusRequester = remember { FocusRequester() }
    val messageFocusRequester = remember { FocusRequester() }
    val firstItemIndex = remember(state.items) {
        state.items.indexOfFirst { it is AiringUIModel.Item }
    }

    LaunchedEffect(state.items) {
        runCatching {
            if (firstItemIndex >= 0) {
                firstItemFocusRequester.requestFocus()
            } else {
                messageFocusRequester.requestFocus()
            }
        }
    }

    val timeZone = remember { TimeZone.currentSystemDefault() }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 32.dp, vertical = 24.dp),
    ) {
        Text(
            text = composeStringResource(R.string.tv_airing_title),
            style = TvMaterialTheme.typography.headlineMedium,
            modifier = Modifier.padding(bottom = 16.dp),
        )
        if (state.items.isEmpty()) {
            TvMessageSurface(
                text = composeStringResource(R.string.tv_airing_empty),
                focusRequester = messageFocusRequester,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                itemsIndexed(
                    items = state.items,
                    key = { _, model -> model.key },
                ) { index, model ->
                    when (model) {
                        is AiringUIModel.Header -> {
                            Text(
                                text = model.date.toString(),
                                style = TvMaterialTheme.typography.titleMedium,
                                color = TvMaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(start = 8.dp, top = 8.dp, bottom = 2.dp),
                            )
                        }
                        is AiringUIModel.Item -> {
                            val airing = model.airing
                            val title = airing.anime?.title ?: airing.remoteTitle
                            val localTime = airing.remoteAiringAt.toLocalDateTime(timeZone)
                            val timeText = String.format(
                                Locale.US,
                                "%02d:%02d",
                                localTime.hour,
                                localTime.minute,
                            )
                            val subtitle = composeStringResource(
                                R.string.tv_airing_episode_time,
                                airing.remoteAiringEp,
                                timeText,
                            )
                            TvFocusableRow(
                                title = title,
                                subtitle = subtitle,
                                trailing = airing.remoteType,
                                onClick = {
                                    if (airing.anime != null) {
                                        onOpenAnime(airing.anime.id)
                                    } else {
                                        onSearch(title)
                                    }
                                },
                                modifier = if (index == firstItemIndex) {
                                    Modifier.focusRequester(firstItemFocusRequester)
                                } else {
                                    Modifier
                                },
                            )
                        }
                    }
                }
            }
        }
    }
}
