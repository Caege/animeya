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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.Text
import dev.zacsweers.metrox.viewmodel.metroViewModel
import eu.kanade.presentation.browse.SourceUiModel
import eu.kanade.tachiyomi.R
import eu.kanade.tachiyomi.ui.browse.source.SourcesViewModel
import eu.kanade.tachiyomi.util.system.LocaleHelper
import tachiyomi.i18n.MR
import tachiyomi.presentation.core.i18n.stringResource
import androidx.compose.ui.res.stringResource as composeStringResource
import androidx.tv.material3.MaterialTheme as TvMaterialTheme

private enum class TvBrowseTab {
    Sources,
    Extensions,
    Repositories,
}

@Composable
fun TvBrowseScreen(
    onOpenSource: (Long) -> Unit,
    onOpenSearch: () -> Unit,
    onNavigateLeft: () -> Unit,
    focusRequest: Int,
    modifier: Modifier = Modifier,
) {
    var currentTab by rememberSaveable { mutableStateOf(TvBrowseTab.Sources) }
    val tabs = remember { TvBrowseTab.entries }
    val tabFocusRequesters = remember { List(tabs.size) { FocusRequester() } }

    LaunchedEffect(Unit) {
        runCatching { tabFocusRequesters[currentTab.ordinal].requestFocus() }
    }
    LaunchedEffect(focusRequest) {
        if (focusRequest > 0) {
            runCatching { tabFocusRequesters[currentTab.ordinal].requestFocus() }
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            tabs.forEachIndexed { index, tab ->
                TvActionButton(
                    text = tvBrowseTabLabel(tab),
                    onClick = { currentTab = tab },
                    selected = currentTab == tab,
                    modifier = Modifier
                        .focusRequester(tabFocusRequesters[index])
                        .onPreviewKeyEvent { event ->
                            if (index == 0 &&
                                event.type == KeyEventType.KeyDown &&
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
            TvActionButton(
                text = composeStringResource(R.string.tv_browse_tab_search),
                onClick = onOpenSearch,
            )
        }
        Spacer(modifier = Modifier.height(20.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
        ) {
            when (currentTab) {
                TvBrowseTab.Sources -> TvSourcesSection(
                    onOpenSource = onOpenSource,
                    onNavigateLeft = onNavigateLeft,
                    modifier = Modifier.fillMaxSize(),
                )
                TvBrowseTab.Extensions -> TvExtensionsSection(
                    onNavigateLeft = onNavigateLeft,
                    modifier = Modifier.fillMaxSize(),
                )
                TvBrowseTab.Repositories -> TvExtensionStoresSection(
                    onNavigateLeft = onNavigateLeft,
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }
    }
}

@Composable
private fun tvBrowseTabLabel(tab: TvBrowseTab): String = when (tab) {
    TvBrowseTab.Sources -> composeStringResource(R.string.tv_browse_tab_sources)
    TvBrowseTab.Extensions -> composeStringResource(R.string.tv_browse_tab_extensions)
    TvBrowseTab.Repositories -> composeStringResource(R.string.tv_browse_tab_repositories)
}

@Composable
private fun TvSourcesSection(
    onOpenSource: (Long) -> Unit,
    onNavigateLeft: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val viewModel = metroViewModel<SourcesViewModel>()
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val messageFocusRequester = remember { FocusRequester() }

    Box(modifier = modifier) {
        when {
            state.isLoading -> TvMessageSurface(
                text = composeStringResource(R.string.tv_sources_loading),
                focusRequester = messageFocusRequester,
                onNavigateLeft = onNavigateLeft,
                modifier = Modifier.fillMaxSize(),
            )
            state.isEmpty -> TvMessageSurface(
                text = stringResource(MR.strings.source_empty_screen),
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
                    items = state.items,
                    key = { model ->
                        when (model) {
                            is SourceUiModel.Header -> "source-header-${model.language}"
                            is SourceUiModel.Item -> "source-${model.source.id}-${model.source.isUsedLast}"
                        }
                    },
                ) { model ->
                    when (model) {
                        is SourceUiModel.Header -> {
                            Text(
                                text = LocaleHelper.getSourceDisplayName(model.language, context),
                                style = TvMaterialTheme.typography.titleMedium,
                                color = TvMaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(start = 8.dp, top = 8.dp, bottom = 2.dp),
                            )
                        }
                        is SourceUiModel.Item -> {
                            TvFocusableRow(
                                title = model.source.visualName,
                                subtitle = model.extension?.name,
                                onClick = { onOpenSource(model.source.id) },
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
