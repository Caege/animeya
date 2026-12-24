package eu.kanade.tachiyomi.ui.tv

import android.os.Bundle
import androidx.activity.enableEdgeToEdge
import eu.kanade.tachiyomi.ui.base.activity.BaseActivity
import eu.kanade.tachiyomi.util.view.setComposeContent

class TvMainActivity : BaseActivity() {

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
}
