package eu.kanade.tachiyomi.ui.tv

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

@Serializable
data object TvSettingsRoute : NavKey

@Serializable
data class TvNoticeRoute(
    val title: String,
    val message: String,
) : NavKey

@Serializable
data object TvTrackersRoute : NavKey

@Serializable
data class TvOAuthRoute(
    val trackerId: Long,
    val title: String,
    val authUrl: String,
) : NavKey

@Serializable
data class TvWebPageRoute(
    val title: String,
    val url: String,
) : NavKey
