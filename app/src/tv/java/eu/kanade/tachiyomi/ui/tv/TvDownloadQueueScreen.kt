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
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.tv.material3.Text
import dev.zacsweers.metrox.viewmodel.metroViewModel
import eu.kanade.tachiyomi.R
import eu.kanade.tachiyomi.data.download.model.Download
import eu.kanade.tachiyomi.ui.download.DownloadQueueViewModel
import tachiyomi.presentation.core.i18n.stringResource
import androidx.compose.ui.res.stringResource as composeStringResource
import androidx.tv.material3.MaterialTheme as TvMaterialTheme

@Composable
fun TvDownloadQueueScreen() {
    val viewModel = metroViewModel<DownloadQueueViewModel>()
    val sections by viewModel.state.collectAsStateWithLifecycle()
    val isRunning by viewModel.isDownloaderRunning.collectAsStateWithLifecycle()
    val startPauseFocusRequester = remember { FocusRequester() }

    LaunchedEffect(Unit) {
        runCatching { startPauseFocusRequester.requestFocus() }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 32.dp, vertical = 24.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = composeStringResource(R.string.tv_downloads_title),
                style = TvMaterialTheme.typography.headlineMedium,
                modifier = Modifier.weight(1f),
            )
            TvActionButton(
                text = composeStringResource(
                    if (isRunning) R.string.tv_downloads_pause else R.string.tv_downloads_start,
                ),
                onClick = {
                    if (isRunning) viewModel.pauseDownloads() else viewModel.startDownloads()
                },
                modifier = Modifier.focusRequester(startPauseFocusRequester),
            )
        }
        Spacer(modifier = Modifier.height(16.dp))

        if (sections.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
            ) {
                TvEmptyMessage(
                    text = composeStringResource(R.string.tv_downloads_empty),
                    modifier = Modifier.fillMaxSize(),
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                sections.forEach { section ->
                    item(key = "download-section-${section.id}") {
                        Text(
                            text = section.name,
                            style = TvMaterialTheme.typography.titleMedium,
                            color = TvMaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(start = 8.dp, top = 8.dp, bottom = 2.dp),
                        )
                    }
                    items(
                        items = section.downloads,
                        key = { download -> "download-${section.id}-${download.episode.id}" },
                    ) { download ->
                        val status by download.statusFlow.collectAsStateWithLifecycle()
                        val progress by download.progressFlow.collectAsStateWithLifecycle(initialValue = 0)
                        val statusText = when (status) {
                            Download.State.QUEUE -> composeStringResource(R.string.tv_download_queued)
                            Download.State.DOWNLOADING -> composeStringResource(
                                R.string.tv_download_downloading,
                                progress,
                            )
                            Download.State.ERROR -> composeStringResource(R.string.tv_download_error)
                            Download.State.DOWNLOADED -> composeStringResource(R.string.tv_download_done)
                            else -> ""
                        }
                        TvFocusableRow(
                            title = download.anime.title,
                            subtitle = "${download.episode.name} • $statusText",
                            trailing = composeStringResource(R.string.tv_download_cancel),
                            onClick = { viewModel.cancel(listOf(download)) },
                        )
                    }
                }
            }
        }
    }
}
