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
