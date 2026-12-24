package eu.kanade.tachiyomi.ui.tv

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Text
import eu.kanade.tachiyomi.R
import mihon.app.di.appGraph
import tachiyomi.presentation.core.util.collectAsState
import androidx.compose.ui.res.stringResource as composeStringResource
import androidx.tv.material3.MaterialTheme as TvMaterialTheme

private data class TvSettingRow(
    val label: String,
    val checked: Boolean,
    val onToggle: () -> Unit,
)

@Composable
fun TvSettingsScreen() {
    val context = LocalContext.current
    val appGraph = remember { context.appGraph }
    val basePreferences = appGraph.basePreferences
    val uiPreferences = appGraph.uiPreferences
    val playerPreferences = appGraph.playerPreferences
    val firstRowFocusRequester = remember { FocusRequester() }

    val downloadedOnly by basePreferences.downloadedOnly.collectAsState()
    val incognito by basePreferences.incognitoMode.collectAsState()
    val amoled by uiPreferences.themeDarkAmoled.collectAsState()
    val autoplay by playerPreferences.autoplayEnabled.collectAsState()
    val showLoadingCircle by playerPreferences.showLoadingCircle.collectAsState()
    val rememberVolume by playerPreferences.rememberPlayerVolume.collectAsState()
    val showChapter by playerPreferences.showCurrentChapter.collectAsState()
    val reduceMotion by playerPreferences.reduceMotion.collectAsState()

    val onLabel = composeStringResource(R.string.tv_settings_on)
    val offLabel = composeStringResource(R.string.tv_settings_off)
    val notice = composeStringResource(R.string.tv_settings_notice)

    val rows = listOf(
        TvSettingRow(
            label = composeStringResource(R.string.tv_settings_downloaded_only),
            checked = downloadedOnly,
            onToggle = { basePreferences.downloadedOnly.set(!downloadedOnly) },
        ),
        TvSettingRow(
            label = composeStringResource(R.string.tv_settings_incognito),
            checked = incognito,
            onToggle = { basePreferences.incognitoMode.set(!incognito) },
        ),
        TvSettingRow(
            label = composeStringResource(R.string.tv_settings_amoled),
            checked = amoled,
            onToggle = { uiPreferences.themeDarkAmoled.set(!amoled) },
        ),
        TvSettingRow(
            label = composeStringResource(R.string.tv_settings_autoplay),
            checked = autoplay,
            onToggle = { playerPreferences.autoplayEnabled.set(!autoplay) },
        ),
        TvSettingRow(
            label = composeStringResource(R.string.tv_settings_loading_circle),
            checked = showLoadingCircle,
            onToggle = { playerPreferences.showLoadingCircle.set(!showLoadingCircle) },
        ),
        TvSettingRow(
            label = composeStringResource(R.string.tv_settings_remember_volume),
            checked = rememberVolume,
            onToggle = { playerPreferences.rememberPlayerVolume.set(!rememberVolume) },
        ),
        TvSettingRow(
            label = composeStringResource(R.string.tv_settings_show_chapter),
            checked = showChapter,
            onToggle = { playerPreferences.showCurrentChapter.set(!showChapter) },
        ),
        TvSettingRow(
            label = composeStringResource(R.string.tv_settings_reduce_motion),
            checked = reduceMotion,
            onToggle = { playerPreferences.reduceMotion.set(!reduceMotion) },
        ),
    )

    LaunchedEffect(Unit) {
        runCatching { firstRowFocusRequester.requestFocus() }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 32.dp, vertical = 24.dp),
    ) {
        Text(
            text = composeStringResource(R.string.tv_settings_title),
            style = TvMaterialTheme.typography.headlineMedium,
            modifier = Modifier.padding(bottom = 16.dp),
        )
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            items(
                count = rows.size,
                key = { index -> "tv-setting-${rows[index].label}" },
            ) { index ->
                val row = rows[index]
                TvFocusableRow(
                    title = row.label,
                    trailing = if (row.checked) onLabel else offLabel,
                    onClick = row.onToggle,
                    modifier = if (index == 0) {
                        Modifier.focusRequester(firstRowFocusRequester)
                    } else {
                        Modifier
                    },
                )
            }
            item(key = "tv-settings-notice") {
                Text(
                    text = notice,
                    style = TvMaterialTheme.typography.bodySmall,
                    color = TvMaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 12.dp, start = 8.dp, end = 8.dp),
                )
            }
        }
    }
}
