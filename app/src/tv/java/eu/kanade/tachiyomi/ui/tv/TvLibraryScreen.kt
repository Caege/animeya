package eu.kanade.tachiyomi.ui.tv

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.SelectableSurfaceDefaults
import androidx.tv.material3.Surface
import androidx.tv.material3.Text
import dev.zacsweers.metrox.viewmodel.metroViewModel
import eu.kanade.presentation.anime.components.AnimeCover
import eu.kanade.tachiyomi.ui.library.LibraryItem
import eu.kanade.tachiyomi.ui.library.LibraryViewModel
import tachiyomi.domain.anime.model.asAnimeCover
import tachiyomi.domain.category.model.Category
import tachiyomi.i18n.MR
import tachiyomi.presentation.core.i18n.stringResource
import androidx.tv.material3.MaterialTheme as TvMaterialTheme

@Composable
private fun categoryLabel(category: Category): String = if (category.isSystemCategory) {
    stringResource(MR.strings.label_default)
} else {
    category.name
}

@Composable
fun TvLibraryScreen(
    onOpenAnime: (Long) -> Unit,
    onNavigateLeft: () -> Unit,
    focusRequest: Int,
    onFocusRequestHandled: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val viewModel = metroViewModel<LibraryViewModel>()
    val state by viewModel.state.collectAsStateWithLifecycle()

    val firstItemFocusRequester = remember { FocusRequester() }
    var pendingFocus by remember { mutableStateOf(false) }

    val activeCategory = state.activeCategory
    val items = activeCategory?.let { state.getItemsForCategory(it) }.orEmpty()
    val contentInset = 16.dp

    LaunchedEffect(focusRequest) {
        if (focusRequest > 0) {
            pendingFocus = true
            onFocusRequestHandled()
        }
    }
    LaunchedEffect(pendingFocus, state.isLoading, items) {
        if (pendingFocus && !state.isLoading) {
            pendingFocus = false
            runCatching { firstItemFocusRequester.requestFocus() }
        }
    }

    Box(modifier = modifier) {
        when {
            state.isLoading -> TvMessageSurface(
                text = stringResource(MR.strings.loading),
                focusRequester = firstItemFocusRequester,
                onNavigateLeft = onNavigateLeft,
                modifier = Modifier.fillMaxSize(),
            )

            state.isLibraryEmpty -> TvMessageSurface(
                text = stringResource(MR.strings.information_empty_library),
                focusRequester = firstItemFocusRequester,
                onNavigateLeft = onNavigateLeft,
                modifier = Modifier.fillMaxSize(),
            )

            else -> Column(modifier = Modifier.fillMaxSize()) {
                Text(
                    text = stringResource(MR.strings.label_library),
                    style = TvMaterialTheme.typography.headlineMedium,
                    modifier = Modifier.padding(start = contentInset, bottom = 20.dp),
                )

                val categories = state.displayedCategories
                if (categories.size > 1) {
                    LazyRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        contentPadding = PaddingValues(
                            start = contentInset,
                            end = contentInset,
                            bottom = 20.dp,
                        ),
                    ) {
                        items(count = categories.size, key = { index -> categories[index].id }) { index ->
                            val category = categories[index]
                            val selected = index == state.coercedActiveCategoryIndex
                            Surface(
                                selected = selected,
                                onClick = { viewModel.updateActiveCategoryIndex(index) },
                                shape = SelectableSurfaceDefaults.shape(shape = TvPillShape),
                                scale = SelectableSurfaceDefaults.scale(
                                    scale = 1f,
                                    focusedScale = TvFocus.CARD_SCALE,
                                    pressedScale = 1f,
                                    selectedScale = 1f,
                                    focusedSelectedScale = TvFocus.CARD_SCALE,
                                    pressedSelectedScale = 1f,
                                ),
                                border = SelectableSurfaceDefaults.border(
                                    border = tvRestingBorder(TvPillShape),
                                    focusedBorder = tvFocusBorder(TvPillShape),
                                    selectedBorder = tvRestingBorder(TvPillShape),
                                    focusedSelectedBorder = tvFocusBorder(TvPillShape),
                                ),
                                colors = SelectableSurfaceDefaults.colors(
                                    containerColor = TvMaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                                    contentColor = TvMaterialTheme.colorScheme.onSurface,
                                    focusedContainerColor = TvMaterialTheme.colorScheme.surfaceVariant,
                                    focusedContentColor = TvMaterialTheme.colorScheme.onSurface,
                                    selectedContainerColor = TvMaterialTheme.colorScheme.primaryContainer,
                                    selectedContentColor = TvMaterialTheme.colorScheme.onPrimaryContainer,
                                    focusedSelectedContainerColor = TvMaterialTheme.colorScheme.primaryContainer,
                                    focusedSelectedContentColor = TvMaterialTheme.colorScheme.onPrimaryContainer,
                                ),
                                glow = SelectableSurfaceDefaults.glow(
                                    focusedGlow = tvFocusGlow(),
                                    focusedSelectedGlow = tvFocusGlow(),
                                ),
                            ) {
                                Text(
                                    text = categoryLabel(category),
                                    style = TvMaterialTheme.typography.labelLarge,
                                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp),
                                )
                            }
                        }
                    }
                } else if (activeCategory != null && !activeCategory.isSystemCategory) {
                    Text(
                        text = categoryLabel(activeCategory),
                        style = TvMaterialTheme.typography.titleMedium,
                        color = TvMaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(start = contentInset, bottom = 20.dp),
                    )
                }

                when {
                    items.isEmpty() -> TvMessageSurface(
                        text = stringResource(MR.strings.information_no_entries_found),
                        focusRequester = firstItemFocusRequester,
                        onNavigateLeft = onNavigateLeft,
                        modifier = Modifier.fillMaxSize(),
                    )

                    else -> BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                        val gridHorizontalSpacing = 20.dp
                        val gridVerticalSpacing = 20.dp
                        val gridMinCellWidth = 190.dp
                        val gridAvailableWidth = (maxWidth - (contentInset + contentInset))
                            .coerceAtLeast(0.dp)
                        val columnCount = (
                            (gridAvailableWidth + gridHorizontalSpacing) /
                                (gridMinCellWidth + gridHorizontalSpacing)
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
                            horizontalArrangement = Arrangement.spacedBy(gridHorizontalSpacing),
                            verticalArrangement = Arrangement.spacedBy(gridVerticalSpacing),
                        ) {
                            itemsIndexed(items, key = { _, item -> item.id }) { index, item ->
                                val modifier = Modifier
                                    .then(
                                        if (index == 0) {
                                            Modifier.focusRequester(firstItemFocusRequester)
                                        } else {
                                            Modifier
                                        },
                                    )
                                    .then(
                                        if (index % columnCount == 0) {
                                            Modifier.onPreviewKeyEvent { event ->
                                                if (event.type == KeyEventType.KeyDown &&
                                                    event.key == Key.DirectionLeft
                                                ) {
                                                    onNavigateLeft()
                                                    true
                                                } else {
                                                    false
                                                }
                                            }
                                        } else {
                                            Modifier
                                        },
                                    )
                                TvLibraryCard(
                                    item = item,
                                    onClick = { onOpenAnime(item.libraryAnime.anime.id) },
                                    modifier = modifier,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun TvLibraryCard(
    item: LibraryItem,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val anime = item.libraryAnime.anime
    val shape = TvCardShape
    Surface(
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
        shape = ClickableSurfaceDefaults.shape(shape = shape),
        colors = ClickableSurfaceDefaults.colors(
            containerColor = TvMaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
            contentColor = TvMaterialTheme.colorScheme.onSurface,
            focusedContainerColor = TvMaterialTheme.colorScheme.surfaceVariant,
            focusedContentColor = TvMaterialTheme.colorScheme.onSurface,
        ),
        scale = ClickableSurfaceDefaults.scale(
            scale = 1f,
            focusedScale = TvFocus.CARD_SCALE,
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
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
        ) {
            AnimeCover.Book(
                data = anime.asAnimeCover(),
                modifier = Modifier.fillMaxWidth(),
                contentDescription = anime.title,
                shape = RoundedCornerShape(8.dp),
            )
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = anime.title,
                style = TvMaterialTheme.typography.titleSmall,
                maxLines = 2,
                minLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
internal fun TvMessageSurface(
    text: String,
    focusRequester: FocusRequester,
    modifier: Modifier = Modifier,
    onNavigateLeft: (() -> Unit)? = null,
) {
    Surface(
        selected = false,
        onClick = { },
        modifier = modifier
            .then(
                if (onNavigateLeft != null) {
                    Modifier.onPreviewKeyEvent { event ->
                        if (event.type == KeyEventType.KeyDown && event.key == Key.DirectionLeft) {
                            onNavigateLeft()
                            true
                        } else {
                            false
                        }
                    }
                } else {
                    Modifier
                },
            )
            .focusRequester(focusRequester),
        shape = SelectableSurfaceDefaults.shape(shape = TvMessageShape),
        scale = SelectableSurfaceDefaults.scale(
            scale = 1f,
            focusedScale = 1f,
            pressedScale = 1f,
            selectedScale = 1f,
            focusedSelectedScale = 1f,
            pressedSelectedScale = 1f,
        ),
        border = SelectableSurfaceDefaults.border(
            border = tvRestingBorder(TvMessageShape),
            focusedBorder = tvFocusBorder(TvMessageShape),
        ),
        glow = SelectableSurfaceDefaults.glow(
            focusedGlow = tvFocusGlow(),
        ),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(32.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = text,
                style = TvMaterialTheme.typography.titleMedium,
                textAlign = TextAlign.Center,
                lineHeight = 24.sp,
                color = TvMaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
