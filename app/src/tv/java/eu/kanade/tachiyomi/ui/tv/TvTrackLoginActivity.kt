package eu.kanade.tachiyomi.ui.tv

import android.content.Intent
import eu.kanade.tachiyomi.ui.setting.track.TrackLoginActivity

/** Handles custom-scheme OAuth redirects from external browsers and returns to the TV shell. */
class TvTrackLoginActivity : TrackLoginActivity() {

    override fun returnToSettings() {
        finish()
        val intent = Intent(this, TvMainActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        }
        startActivity(intent)
    }
}
