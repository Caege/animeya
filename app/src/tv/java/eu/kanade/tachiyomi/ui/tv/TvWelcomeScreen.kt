package eu.kanade.tachiyomi.ui.tv

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Text
import eu.kanade.tachiyomi.R
import androidx.compose.ui.res.stringResource as composeStringResource
import androidx.tv.material3.MaterialTheme as TvMaterialTheme

private data class TvWelcomePage(
    val titleRes: Int,
    val bodyRes: Int,
)

private val TV_WELCOME_PAGES = listOf(
    TvWelcomePage(
        titleRes = R.string.tv_onboarding_welcome_title,
        bodyRes = R.string.tv_onboarding_welcome_body,
    ),
    TvWelcomePage(
        titleRes = R.string.tv_onboarding_content_title,
        bodyRes = R.string.tv_onboarding_content_body,
    ),
    TvWelcomePage(
        titleRes = R.string.tv_onboarding_ready_title,
        bodyRes = R.string.tv_onboarding_ready_body,
    ),
)

@Composable
fun TvWelcomeScreen(
    onFinish: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var page by rememberSaveable { mutableIntStateOf(0) }
    val primaryFocusRequester = remember { FocusRequester() }
    val isLastPage = page == TV_WELCOME_PAGES.lastIndex

    LaunchedEffect(page) {
        runCatching { primaryFocusRequester.requestFocus() }
    }

    BackHandler(enabled = page > 0) {
        page--
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 64.dp, vertical = 40.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Image(
            painter = painterResource(R.drawable.tv_banner),
            contentDescription = null,
            contentScale = ContentScale.Fit,
            modifier = Modifier.height(140.dp),
        )
        Text(
            text = composeStringResource(
                R.string.tv_onboarding_step,
                page + 1,
                TV_WELCOME_PAGES.size,
            ),
            style = TvMaterialTheme.typography.labelLarge,
            color = TvMaterialTheme.colorScheme.primary,
        )
        val current = TV_WELCOME_PAGES[page]
        Text(
            text = composeStringResource(current.titleRes),
            style = TvMaterialTheme.typography.headlineMedium,
            textAlign = TextAlign.Center,
        )
        Text(
            text = composeStringResource(current.bodyRes),
            style = TvMaterialTheme.typography.bodyLarge,
            color = TvMaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .width(820.dp)
                .padding(horizontal = 16.dp),
        )
        Spacer(modifier = Modifier.height(6.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            if (page > 0) {
                TvActionButton(
                    text = composeStringResource(R.string.tv_back),
                    onClick = { page-- },
                )
            }
            TvActionButton(
                text = if (isLastPage) {
                    composeStringResource(R.string.tv_onboarding_get_started)
                } else {
                    composeStringResource(R.string.tv_onboarding_next)
                },
                onClick = {
                    if (isLastPage) {
                        onFinish()
                    } else {
                        page++
                    }
                },
                modifier = Modifier.focusRequester(primaryFocusRequester),
            )
        }
    }
}
