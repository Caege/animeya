package eu.kanade.tachiyomi.ui.tv

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.ColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.tv.material3.Surface
import androidx.tv.material3.SurfaceDefaults
import androidx.tv.material3.darkColorScheme
import androidx.tv.material3.lightColorScheme
import eu.kanade.presentation.theme.TachiyomiTheme
import mihon.app.di.appGraph
import mihon.core.navigation.AboutRoute
import mihon.core.navigation.AiringRoute
import mihon.core.navigation.AnimeRoute
import mihon.core.navigation.BrowseSourceRoute
import mihon.core.navigation.DownloadQueueRoute
import mihon.core.navigation.GlobalSearchRoute
import mihon.core.navigation.HomeRoute
import mihon.core.navigation.LocalNavigator
import mihon.core.navigation.NavigatorDisplay
import mihon.core.navigation.rememberNavigator
import tachiyomi.domain.source.interactor.GetRemoteAnime
import androidx.compose.material3.MaterialTheme as M3MaterialTheme
import androidx.tv.material3.ColorScheme as TvColorScheme
import androidx.tv.material3.MaterialTheme as TvMaterialTheme

@Composable
fun TvApp() {
    TachiyomiTheme {
        val m3ColorScheme = M3MaterialTheme.colorScheme
        val isDark = isSystemInDarkTheme()
        val tvColorScheme = remember(m3ColorScheme, isDark) {
            m3ColorScheme.toTvColorScheme(isDark)
        }
        TvMaterialTheme(colorScheme = tvColorScheme) {
            Surface(
                modifier = Modifier.fillMaxSize(),
                colors = SurfaceDefaults.colors(
                    containerColor = TvMaterialTheme.colorScheme.background,
                    contentColor = TvMaterialTheme.colorScheme.onBackground,
                ),
            ) {
                val context = LocalContext.current
                val basePreferences = remember(context) { context.appGraph.basePreferences }
                var onboardingDone by rememberSaveable {
                    mutableStateOf(basePreferences.shownOnboardingFlow.get())
                }
                if (onboardingDone) {
                    TvNavHost()
                } else {
                    TvWelcomeScreen(
                        onFinish = {
                            basePreferences.shownOnboardingFlow.set(true)
                            onboardingDone = true
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun TvNavHost() {
    val navigator = rememberNavigator(HomeRoute)
    // Hoisted out of the HomeRoute entry so pushed routes (Airing, Downloads, ...) never reset the selected rail tab.
    var selectedIndex by rememberSaveable { mutableIntStateOf(0) }

    CompositionLocalProvider(LocalNavigator provides navigator) {
        NavigatorDisplay(
            navigator = navigator,
            entryDecorators = listOf(
                rememberSaveableStateHolderNavEntryDecorator(),
                rememberViewModelStoreNavEntryDecorator(),
            ),
            entryProvider = entryProvider {
                entry<HomeRoute> {
                    TvShell(
                        selectedIndex = selectedIndex,
                        onSelectedIndexChange = { selectedIndex = it },
                        onOpenAnime = { animeId -> navigator.push(AnimeRoute(animeId)) },
                        onOpenBrowseSource = { sourceId ->
                            navigator.push(
                                BrowseSourceRoute(
                                    sourceId = sourceId,
                                    listingQuery = GetRemoteAnime.QUERY_POPULAR,
                                ),
                            )
                        },
                        onOpenSearch = { navigator.push(GlobalSearchRoute()) },
                        onOpenAiring = { navigator.push(AiringRoute) },
                        onOpenDownloads = { navigator.push(DownloadQueueRoute) },
                        onOpenSettings = { navigator.push(TvSettingsRoute) },
                        onOpenTrackers = { navigator.push(TvTrackersRoute) },
                        onOpenAbout = { navigator.push(AboutRoute) },
                        onOpenNotice = { title, message -> navigator.push(TvNoticeRoute(title, message)) },
                    )
                }
                entry<TvTrackersRoute> {
                    TvTrackersScreen(
                        onOpenOAuth = { trackerId, title, authUrl ->
                            navigator.push(TvOAuthRoute(trackerId = trackerId, title = title, authUrl = authUrl))
                        },
                    )
                }
                entry<TvOAuthRoute> { route ->
                    TvOAuthScreen(
                        trackerId = route.trackerId,
                        title = route.title,
                        authUrl = route.authUrl,
                        onDone = navigator::pop,
                    )
                }
                entry<TvWebPageRoute> { route ->
                    TvWebPageScreen(
                        title = route.title,
                        url = route.url,
                        onBack = navigator::pop,
                    )
                }
                entry<AiringRoute> {
                    TvAiringScreen(
                        onOpenAnime = { animeId -> navigator.push(AnimeRoute(animeId)) },
                        onSearch = { query -> navigator.push(GlobalSearchRoute(searchQuery = query)) },
                    )
                }
                entry<DownloadQueueRoute> {
                    TvDownloadQueueScreen()
                }
                entry<TvSettingsRoute> {
                    TvSettingsScreen()
                }
                entry<AboutRoute> {
                    TvAboutScreen(onBack = navigator::pop)
                }
                entry<TvNoticeRoute> { route ->
                    TvNoticeScreen(
                        title = route.title,
                        message = route.message,
                        onBack = navigator::pop,
                    )
                }
                entry<AnimeRoute> { route ->
                    TvAnimeDetailsScreen(
                        animeId = route.animeId,
                        fromSource = route.fromSource,
                        onOpenAnime = { animeId -> navigator.push(AnimeRoute(animeId)) },
                    )
                }
                entry<GlobalSearchRoute> { route ->
                    TvGlobalSearchScreen(
                        initialQuery = route.searchQuery.orEmpty(),
                        onOpenAnime = { animeId -> navigator.push(AnimeRoute(animeId, fromSource = true)) },
                    )
                }
                entry<BrowseSourceRoute> { route ->
                    TvBrowseSourceScreen(
                        sourceId = route.sourceId,
                        listingQuery = route.listingQuery,
                        onOpenAnime = { animeId -> navigator.push(AnimeRoute(animeId, fromSource = true)) },
                        onOpenPage = { title, url -> navigator.push(TvWebPageRoute(title, url)) },
                    )
                }
            },
        )
    }
}

private fun ColorScheme.toTvColorScheme(isDark: Boolean): TvColorScheme {
    val border = outline
    val borderVariant = outlineVariant
    return if (isDark) {
        darkColorScheme(
            primary = primary,
            onPrimary = onPrimary,
            primaryContainer = primaryContainer,
            onPrimaryContainer = onPrimaryContainer,
            inversePrimary = inversePrimary,
            secondary = secondary,
            onSecondary = onSecondary,
            secondaryContainer = secondaryContainer,
            onSecondaryContainer = onSecondaryContainer,
            tertiary = tertiary,
            onTertiary = onTertiary,
            tertiaryContainer = tertiaryContainer,
            onTertiaryContainer = onTertiaryContainer,
            background = background,
            onBackground = onBackground,
            surface = surface,
            onSurface = onSurface,
            surfaceVariant = surfaceVariant,
            onSurfaceVariant = onSurfaceVariant,
            surfaceTint = surfaceTint,
            inverseSurface = inverseSurface,
            inverseOnSurface = inverseOnSurface,
            error = error,
            onError = onError,
            errorContainer = errorContainer,
            onErrorContainer = onErrorContainer,
            border = border,
            borderVariant = borderVariant,
            scrim = scrim,
        )
    } else {
        lightColorScheme(
            primary = primary,
            onPrimary = onPrimary,
            primaryContainer = primaryContainer,
            onPrimaryContainer = onPrimaryContainer,
            inversePrimary = inversePrimary,
            secondary = secondary,
            onSecondary = onSecondary,
            secondaryContainer = secondaryContainer,
            onSecondaryContainer = onSecondaryContainer,
            tertiary = tertiary,
            onTertiary = onTertiary,
            tertiaryContainer = tertiaryContainer,
            onTertiaryContainer = onTertiaryContainer,
            background = background,
            onBackground = onBackground,
            surface = surface,
            onSurface = onSurface,
            surfaceVariant = surfaceVariant,
            onSurfaceVariant = onSurfaceVariant,
            surfaceTint = surfaceTint,
            inverseSurface = inverseSurface,
            inverseOnSurface = inverseOnSurface,
            error = error,
            onError = onError,
            errorContainer = errorContainer,
            onErrorContainer = onErrorContainer,
            border = border,
            borderVariant = borderVariant,
            scrim = scrim,
        )
    }
}
