package eu.kanade.tachiyomi.ui.tv

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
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
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Text
import eu.kanade.tachiyomi.R
import androidx.compose.ui.res.stringResource as composeStringResource
import androidx.tv.material3.MaterialTheme as TvMaterialTheme

@Composable
fun TvMoreScreen(
    onOpenSettings: () -> Unit,
    onOpenTrackers: () -> Unit,
    onOpenDownloads: () -> Unit,
    onOpenAiring: () -> Unit,
    onOpenAbout: () -> Unit,
    onOpenNotice: (title: String, message: String) -> Unit,
    onNavigateLeft: () -> Unit,
    focusRequest: Int,
    onFocusRequestHandled: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val firstItemFocusRequester = remember { FocusRequester() }
    var pendingFocus by remember { mutableStateOf(false) }

    val settingsLabel = composeStringResource(R.string.tv_more_settings)
    val trackersLabel = composeStringResource(R.string.tv_more_trackers)
    val downloadsLabel = composeStringResource(R.string.tv_more_downloads)
    val airingLabel = composeStringResource(R.string.tv_more_airing)
    val backupLabel = composeStringResource(R.string.tv_more_backup)
    val backupNotice = composeStringResource(R.string.tv_backup_notice)
    val localStorageLabel = composeStringResource(R.string.tv_more_local_storage)
    val localStorageNotice = composeStringResource(R.string.tv_local_storage_notice)
    val aboutLabel = composeStringResource(R.string.tv_more_about)
    val phoneOnlyLabel = composeStringResource(R.string.tv_phone_only)

    LaunchedEffect(focusRequest) {
        if (focusRequest > 0) {
            pendingFocus = true
            onFocusRequestHandled()
        }
    }
    LaunchedEffect(pendingFocus) {
        if (pendingFocus) {
            pendingFocus = false
            runCatching { firstItemFocusRequester.requestFocus() }
        }
    }

    val leftHandler: (androidx.compose.ui.input.key.KeyEvent) -> Boolean = { event ->
        if (event.type == KeyEventType.KeyDown && event.key == Key.DirectionLeft) {
            onNavigateLeft()
            true
        } else {
            false
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        Text(
            text = composeStringResource(R.string.tv_more_title),
            style = TvMaterialTheme.typography.headlineMedium,
            modifier = Modifier.padding(bottom = 16.dp),
        )
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            TvFocusableRow(
                title = settingsLabel,
                onClick = onOpenSettings,
                modifier = Modifier
                    .focusRequester(firstItemFocusRequester)
                    .onPreviewKeyEvent(leftHandler),
            )
            TvFocusableRow(
                title = trackersLabel,
                onClick = onOpenTrackers,
                modifier = Modifier.onPreviewKeyEvent(leftHandler),
            )
            TvFocusableRow(
                title = downloadsLabel,
                onClick = onOpenDownloads,
                modifier = Modifier.onPreviewKeyEvent(leftHandler),
            )
            TvFocusableRow(
                title = airingLabel,
                onClick = onOpenAiring,
                modifier = Modifier.onPreviewKeyEvent(leftHandler),
            )
            TvFocusableRow(
                title = backupLabel,
                trailing = phoneOnlyLabel,
                onClick = { onOpenNotice(backupLabel, backupNotice) },
                modifier = Modifier.onPreviewKeyEvent(leftHandler),
            )
            TvFocusableRow(
                title = localStorageLabel,
                trailing = phoneOnlyLabel,
                onClick = { onOpenNotice(localStorageLabel, localStorageNotice) },
                modifier = Modifier.onPreviewKeyEvent(leftHandler),
            )
            TvFocusableRow(
                title = aboutLabel,
                onClick = onOpenAbout,
                modifier = Modifier.onPreviewKeyEvent(leftHandler),
            )
        }
    }
}
