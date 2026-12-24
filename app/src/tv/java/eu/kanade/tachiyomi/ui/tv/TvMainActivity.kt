package eu.kanade.tachiyomi.ui.tv

import android.os.Bundle
import androidx.activity.enableEdgeToEdge
import eu.kanade.tachiyomi.ui.base.activity.BaseActivity
import eu.kanade.tachiyomi.util.view.setComposeContent
import mihon.app.di.AppGraph
import mihon.core.metro.metroGraph

class TvMainActivity : BaseActivity() {

    private val graph: AppGraph by lazy { metroGraph() }

    init {
        registerSecureActivity(this)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        setComposeContent {
            TvApp()
        }
    }

    override fun onResume() {
        super.onResume()
        // Pre-populate files/mpv (cacert.pem, fonts, lua bridge) like the phone MainActivity does.
        // Without cacert.pem, mpv/curl cannot verify HTTPS video streams from extensions.
        graph.mpvConfig.copyFiles()
    }
}
