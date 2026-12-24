package eu.kanade.tachiyomi.ui.tv

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.tv.material3.Border
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.Surface
import androidx.tv.material3.Text
import dev.zacsweers.metrox.viewmodel.assistedMetroViewModel
import eu.kanade.presentation.anime.components.AnimeCover
import eu.kanade.presentation.util.formatEpisodeNumber
import eu.kanade.tachiyomi.R
import eu.kanade.tachiyomi.animesource.model.FetchType
import eu.kanade.tachiyomi.ui.anime.AnimeSeasonItem
import eu.kanade.tachiyomi.ui.anime.AnimeViewModel
import eu.kanade.tachiyomi.ui.anime.EpisodeList
import tachiyomi.domain.anime.model.Anime
import tachiyomi.domain.anime.model.asAnimeCover
import tachiyomi.i18n.MR
import tachiyomi.presentation.core.i18n.stringResource
import androidx.compose.ui.res.stringResource as composeStringResource
import androidx.tv.material3.MaterialTheme as TvMaterialTheme

@Composable
fun TvAnimeDetailsScreen(
    animeId: Long,
    fromSource: Boolean,
    onOpenAnime: (Long) -> Unit,
) {
    val viewModel = assistedMetroViewModel<AnimeViewModel, AnimeViewModel.Factory> {
        create(animeId = animeId, isFromSource = fromSource)
    }
    val state by viewModel.state.collectAsStateWithLifecycle()

    val firstItemFocusRequester = remember { FocusRequester() }
    val fallbackFocusRequester = remember { FocusRequester() }
    var initialFocusDone by rememberSaveable(animeId) { mutableStateOf(false) }
    val context = LocalContext.current

    LaunchedEffect(state) {
        if (state is AnimeViewModel.State.Loading) {
            runCatching { fallbackFocusRequester.requestFocus() }
        }
    }

    LaunchedEffect(state, initialFocusDone) {
        val success = state as? AnimeViewModel.State.Success ?: return@LaunchedEffect
        if (initialFocusDone) return@LaunchedEffect
        initialFocusDone = true
        val hasItems = success.anime.fetchType.let { fetchType ->
            if (fetchType == FetchType.Seasons) {
                success.processedSeasons.isNotEmpty()
            } else {
                success.processedEpisodes.isNotEmpty()
            }
        }
        runCatching {
            if (hasItems) {
                firstItemFocusRequester.requestFocus()
            } else {
                fallbackFocusRequester.requestFocus()
            }
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        when (val currentState = state) {
            is AnimeViewModel.State.Loading -> TvMessageSurface(
                text = stringResource(MR.strings.loading),
                focusRequester = fallbackFocusRequester,
                modifier = Modifier.fillMaxSize(),
            )

            is AnimeViewModel.State.Success -> TvAnimeDetailsContent(
                state = currentState,
                firstItemFocusRequester = firstItemFocusRequester,
                fallbackFocusRequester = fallbackFocusRequester,
                onEpisodeClick = { item ->
                    context.startActivity(
                        TvPlayerActivity.newIntent(
                            context = context,
                            animeId = animeId,
                            episodeId = item.episode.id,
                        ),
                    )
                },
                onSeasonClick = { season -> onOpenAnime(season.seasonAnime.anime.id) },
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}

@Composable
private fun TvAnimeDetailsContent(
    state: AnimeViewModel.State.Success,
    firstItemFocusRequester: FocusRequester,
    fallbackFocusRequester: FocusRequester,
    onEpisodeClick: (EpisodeList.Item) -> Unit,
    onSeasonClick: (AnimeSeasonItem) -> Unit,
    modifier: Modifier = Modifier,
) {
    val anime = state.anime
    val isSeasons = anime.fetchType == FetchType.Seasons
    val episodes = state.processedEpisodes
    val seasons = state.processedSeasons
    val hasItems = if (isSeasons) seasons.isNotEmpty() else episodes.isNotEmpty()
    val contentInset = 16.dp

    Column(
        modifier = modifier.padding(horizontal = 32.dp, vertical = 24.dp),
    ) {
        TvAnimeHeader(
            anime = anime,
            state = state,
            modifier = Modifier.padding(horizontal = contentInset),
        )
        Spacer(modifier = Modifier.height(14.dp))
        Text(
            text = composeStringResource(if (isSeasons) R.string.tv_seasons else R.string.tv_episodes),
            style = TvMaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(start = contentInset, end = contentInset, bottom = 14.dp),
        )
        if (!hasItems) {
            TvMessageSurface(
                text = composeStringResource(
                    if (isSeasons) R.string.tv_empty_seasons else R.string.tv_empty_episodes,
                ),
                focusRequester = fallbackFocusRequester,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
            )
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentPadding = PaddingValues(
                    start = contentInset,
                    end = contentInset,
                    top = 6.dp,
                    bottom = 24.dp,
                ),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (isSeasons) {
                    itemsIndexed(seasons, key = { _, item -> item.seasonAnime.anime.id }) { index, item ->
                        TvListItemRow(
                            title = item.seasonAnime.anime.title,
                            trailing = if (item.seasonAnime.seen) {
                                composeStringResource(R.string.tv_episode_seen)
                            } else {
                                null
                            },
                            onClick = { onSeasonClick(item) },
                            modifier = if (index == 0) {
                                Modifier.focusRequester(firstItemFocusRequester)
                            } else {
                                Modifier
                            },
                        )
                    }
                } else {
                    itemsIndexed(episodes, key = { _, item -> item.id }) { index, item ->
                        val episode = item.episode
                        val numberText = if (episode.isRecognizedNumber) {
                            formatEpisodeNumber(episode.episodeNumber)
                        } else {
                            null
                        }
                        val title = episode.name.ifBlank {
                            if (numberText != null) {
                                composeStringResource(R.string.tv_episode_number, numberText)
                            } else {
                                episode.url
                            }
                        }
                        TvListItemRow(
                            title = title,
                            leading = numberText,
                            trailing = if (episode.seen) {
                                composeStringResource(R.string.tv_episode_seen)
                            } else {
                                null
                            },
                            onClick = { onEpisodeClick(item) },
                            modifier = if (index == 0) {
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

@Composable
private fun TvAnimeHeader(
    anime: Anime,
    state: AnimeViewModel.State.Success,
    modifier: Modifier = Modifier,
) {
    val description = remember(anime.description) {
        anime.description
            ?.replace(Regex("<[^>]+>"), "")
            ?.replace(Regex("\\s+"), " ")
            ?.trim()
            .orEmpty()
    }
    val genres = remember(anime.genre) {
        anime.genre.orEmpty().joinToString(" • ")
    }

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(24.dp),
    ) {
        AnimeCover.Book(
            data = anime.asAnimeCover(),
            modifier = Modifier.width(160.dp),
            contentDescription = anime.title,
            shape = RoundedCornerShape(10.dp),
        )
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(
                text = anime.title,
                style = TvMaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.SemiBold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            if (!anime.author.isNullOrBlank()) {
                Text(
                    text = composeStringResource(R.string.tv_author, anime.author!!),
                    style = TvMaterialTheme.typography.bodyMedium,
                    color = TvMaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (!anime.artist.isNullOrBlank() && anime.artist != anime.author) {
                Text(
                    text = composeStringResource(R.string.tv_artist, anime.artist!!),
                    style = TvMaterialTheme.typography.bodyMedium,
                    color = TvMaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (state.sourceName.isNotBlank()) {
                Text(
                    text = composeStringResource(R.string.tv_source, state.sourceName),
                    style = TvMaterialTheme.typography.bodyMedium,
                    color = TvMaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (genres.isNotBlank()) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = genres,
                    style = TvMaterialTheme.typography.labelLarge,
                    color = TvMaterialTheme.colorScheme.primary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (description.isNotBlank()) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = description,
                    style = TvMaterialTheme.typography.bodyMedium,
                    maxLines = 5,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun TvListItemRow(
    title: String,
    leading: String? = null,
    trailing: String? = null,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = TvRowShape
    Surface(
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
        shape = ClickableSurfaceDefaults.shape(shape = shape),
        colors = ClickableSurfaceDefaults.colors(
            containerColor = TvMaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f),
            contentColor = TvMaterialTheme.colorScheme.onSurface,
            focusedContainerColor = TvMaterialTheme.colorScheme.surfaceVariant,
            focusedContentColor = TvMaterialTheme.colorScheme.onSurface,
        ),
        scale = ClickableSurfaceDefaults.scale(
            scale = 1f,
            focusedScale = TvFocus.ROW_SCALE,
            pressedScale = 1f,
        ),
        border = ClickableSurfaceDefaults.border(
            border = tvRestingBorder(shape),
            focusedBorder = tvFocusBorder(shape),
            pressedBorder = tvFocusBorder(shape),
        ),
        glow = ClickableSurfaceDefaults.glow(
            focusedGlow = tvFocusGlow(),
        ),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (leading != null) {
                Text(
                    text = leading,
                    style = TvMaterialTheme.typography.titleMedium,
                    color = TvMaterialTheme.colorScheme.primary,
                    modifier = Modifier.width(56.dp),
                )
            }
            Text(
                text = title,
                style = TvMaterialTheme.typography.titleMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            if (trailing != null) {
                Spacer(modifier = Modifier.width(16.dp))
                Text(
                    text = trailing,
                    style = TvMaterialTheme.typography.labelMedium,
                    color = TvMaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
