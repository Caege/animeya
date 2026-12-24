package eu.kanade.tachiyomi.ui.tv

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Text
import eu.kanade.tachiyomi.BuildConfig
import eu.kanade.tachiyomi.R
import androidx.compose.ui.res.stringResource as composeStringResource
import androidx.tv.material3.MaterialTheme as TvMaterialTheme

@Composable
fun TvAboutScreen(onBack: () -> Unit) {
    val backFocusRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) {
        runCatching { backFocusRequester.requestFocus() }
    }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = composeStringResource(R.string.tv_about_title),
            style = TvMaterialTheme.typography.headlineMedium,
        )
        Text(
            text = composeStringResource(R.string.tv_about_version, BuildConfig.VERSION_NAME),
            style = TvMaterialTheme.typography.titleMedium,
        )
        Text(
            text = composeStringResource(R.string.tv_about_note),
            style = TvMaterialTheme.typography.bodyMedium,
            color = TvMaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        TvActionButton(
            text = composeStringResource(R.string.tv_back),
            onClick = onBack,
            modifier = Modifier.focusRequester(backFocusRequester),
        )
    }
}

@Composable
fun TvNoticeScreen(
    title: String,
    message: String,
    onBack: () -> Unit,
) {
    val backFocusRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) {
        runCatching { backFocusRequester.requestFocus() }
    }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = title,
            style = TvMaterialTheme.typography.headlineMedium,
        )
        Text(
            text = message,
            style = TvMaterialTheme.typography.bodyLarge,
            color = TvMaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 64.dp),
        )
        TvActionButton(
            text = composeStringResource(R.string.tv_back),
            onClick = onBack,
            modifier = Modifier.focusRequester(backFocusRequester),
        )
    }
}
