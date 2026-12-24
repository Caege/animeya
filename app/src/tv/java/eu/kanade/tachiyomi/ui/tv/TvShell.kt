package eu.kanade.tachiyomi.ui.tv

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Border
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.Icon
import androidx.tv.material3.SelectableSurfaceDefaults
import androidx.tv.material3.Surface
import androidx.tv.material3.Text
import eu.kanade.presentation.theme.TachiyomiTheme
import eu.kanade.tachiyomi.R
import eu.kanade.tachiyomi.ui.home.TABS
import eu.kanade.tachiyomi.ui.home.TopLevelRoute
import androidx.tv.material3.MaterialTheme as TvMaterialTheme

private val TvNavRailWidth = 240.dp

@Composable
fun TvShell(
    selectedIndex: Int,
    onSelectedIndexChange: (Int) -> Unit,
    onOpenAnime: (Long) -> Unit,
    onOpenBrowseSource: (Long) -> Unit,
    onOpenSearch: () -> Unit,
    onOpenAiring: () -> Unit,
    onOpenDownloads: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenTrackers: () -> Unit,
    onOpenAbout: () -> Unit,
    onOpenNotice: (title: String, message: String) -> Unit,
) {
    val tabs = TABS
    var contentFocusRequest by remember { mutableIntStateOf(0) }
    val onContentFocusRequestHandled = { contentFocusRequest = 0 }
    val railFocusRequesters = remember { List(tabs.size) { FocusRequester() } }

    LaunchedEffect(Unit) {
        runCatching { railFocusRequesters.getOrNull(selectedIndex)?.requestFocus() }
    }

    Row(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxHeight()
                .width(TvNavRailWidth)
                .padding(horizontal = 16.dp, vertical = 24.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = stringResource(R.string.tv_app_name),
                style = TvMaterialTheme.typography.headlineSmall,
                color = TvMaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
            )
            Spacer(modifier = Modifier.height(12.dp))
            tabs.forEachIndexed { index, tab ->
                val options = tab.options(index == selectedIndex)
                TvNavRailItem(
                    selected = index == selectedIndex,
                    title = options.title,
                    icon = options.icon,
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(railFocusRequesters[index])
                        .onPreviewKeyEvent { event ->
                            if (event.type != KeyEventType.KeyDown) {
                                false
                            } else {
                                when (event.key) {
                                    Key.DirectionUp -> {
                                        val target = (index - 1).coerceAtLeast(0)
                                        if (target != index) {
                                            onSelectedIndexChange(target)
                                            runCatching { railFocusRequesters[target].requestFocus() }
                                        }
                                        true
                                    }
                                    Key.DirectionDown -> {
                                        val target = (index + 1).coerceAtMost(tabs.lastIndex)
                                        if (target != index) {
                                            onSelectedIndexChange(target)
                                            runCatching { railFocusRequesters[target].requestFocus() }
                                        }
                                        true
                                    }
                                    Key.DirectionRight -> {
                                        contentFocusRequest++
                                        true
                                    }
                                    else -> false
                                }
                            }
                        },
                    onClick = {
                        onSelectedIndexChange(index)
                        contentFocusRequest++
                    },
                )
            }
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .padding(32.dp),
        ) {
            val tab = tabs[selectedIndex]
            when (tab) {
                is TopLevelRoute.Library -> TvLibraryScreen(
                    onOpenAnime = onOpenAnime,
                    onNavigateLeft = { railFocusRequesters.getOrNull(selectedIndex)?.requestFocus() },
                    focusRequest = contentFocusRequest,
                    onFocusRequestHandled = onContentFocusRequestHandled,
                    modifier = Modifier.fillMaxSize(),
                )

                is TopLevelRoute.Browse -> TvBrowseScreen(
                    onOpenSource = onOpenBrowseSource,
                    onOpenSearch = onOpenSearch,
                    onNavigateLeft = { railFocusRequesters.getOrNull(selectedIndex)?.requestFocus() },
                    focusRequest = contentFocusRequest,
                    onFocusRequestHandled = onContentFocusRequestHandled,
                    modifier = Modifier.fillMaxSize(),
                )

                is TopLevelRoute.Updates -> TvUpdatesScreen(
                    onOpenAnime = onOpenAnime,
                    onOpenAiring = onOpenAiring,
                    onNavigateLeft = { railFocusRequesters.getOrNull(selectedIndex)?.requestFocus() },
                    focusRequest = contentFocusRequest,
                    onFocusRequestHandled = onContentFocusRequestHandled,
                    modifier = Modifier.fillMaxSize(),
                )

                is TopLevelRoute.History -> TvHistoryScreen(
                    onNavigateLeft = { railFocusRequesters.getOrNull(selectedIndex)?.requestFocus() },
                    focusRequest = contentFocusRequest,
                    onFocusRequestHandled = onContentFocusRequestHandled,
                    modifier = Modifier.fillMaxSize(),
                )

                is TopLevelRoute.More -> TvMoreScreen(
                    onOpenSettings = onOpenSettings,
                    onOpenTrackers = onOpenTrackers,
                    onOpenDownloads = onOpenDownloads,
                    onOpenAiring = onOpenAiring,
                    onOpenAbout = onOpenAbout,
                    onOpenNotice = onOpenNotice,
                    onNavigateLeft = { railFocusRequesters.getOrNull(selectedIndex)?.requestFocus() },
                    focusRequest = contentFocusRequest,
                    onFocusRequestHandled = onContentFocusRequestHandled,
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun TvNavRailItem(
    selected: Boolean,
    title: String,
    icon: Painter,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = TvCardShape
    Surface(
        selected = selected,
        onClick = onClick,
        modifier = modifier,
        shape = SelectableSurfaceDefaults.shape(shape = shape),
        scale = SelectableSurfaceDefaults.scale(
            scale = 1f,
            focusedScale = TvFocus.ROW_SCALE,
            pressedScale = 1f,
            selectedScale = 1f,
            focusedSelectedScale = TvFocus.ROW_SCALE,
            pressedSelectedScale = 1f,
        ),
        border = SelectableSurfaceDefaults.border(
            border = Border.None,
            focusedBorder = tvFocusBorder(shape),
            selectedBorder = Border.None,
            focusedSelectedBorder = tvFocusBorder(shape),
        ),
        glow = SelectableSurfaceDefaults.glow(
            focusedGlow = tvFocusGlow(),
            focusedSelectedGlow = tvFocusGlow(),
        ),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                painter = icon,
                contentDescription = null,
                modifier = Modifier.size(24.dp),
                tint = TvMaterialTheme.colorScheme.onSurface,
            )
            Spacer(modifier = Modifier.width(16.dp))
            Text(
                text = title,
                style = TvMaterialTheme.typography.titleMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
