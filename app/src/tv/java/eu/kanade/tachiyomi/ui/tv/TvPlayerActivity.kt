package eu.kanade.tachiyomi.ui.tv

import android.content.Context
import android.content.Intent
import android.media.AudioManager
import android.os.Bundle
import android.view.KeyEvent
import android.view.WindowManager
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.lifecycleScope
import eu.kanade.tachiyomi.ui.base.activity.BaseActivity
import eu.kanade.tachiyomi.ui.player.PlayerViewModel
import eu.kanade.tachiyomi.util.system.toast
import eu.kanade.tachiyomi.util.view.setComposeContent
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import mihon.app.di.AppGraph
import mihon.core.metro.metroGraph

class TvPlayerActivity : BaseActivity() {

    private val graph: AppGraph by lazy { metroGraph() }
    private val viewModel by viewModels<PlayerViewModel> { graph.viewModelFactory }
    private val windowInsetsController by lazy { WindowCompat.getInsetsController(window, window.decorView) }
    private val audioManager by lazy { getSystemService(AUDIO_SERVICE) as AudioManager }

    companion object {
        private const val EXTRA_ANIME_ID = "animeId"
        private const val EXTRA_EPISODE_ID = "episodeId"

        fun newIntent(context: Context, animeId: Long, episodeId: Long): Intent =
            Intent(context, TvPlayerActivity::class.java).apply {
                putExtra(EXTRA_ANIME_ID, animeId)
                putExtra(EXTRA_EPISODE_ID, episodeId)
                addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP)
            }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        registerSecureActivity(this)
        super.onCreate(savedInstanceState)

        // Ensure mpv assets (cacert.pem, fonts, scripts) exist before the player starts; TV does not
        // go through the phone MainActivity.onResume hook.
        graph.mpvConfig.copyFiles()

        val animeId = intent.getLongExtra(EXTRA_ANIME_ID, -1L)
        val episodeId = intent.getLongExtra(EXTRA_EPISODE_ID, -1L)
        if (animeId == -1L || episodeId == -1L) {
            finish()
            return
        }

        viewModel.eventFlow
            .onEach { event ->
                when (event) {
                    PlayerViewModel.Event.Finish -> finish()
                    is PlayerViewModel.Event.InitialEpisodeError -> {
                        runOnUiThread {
                            toast(event.error.message ?: "Unable to start playback")
                            finish()
                        }
                    }
                    is PlayerViewModel.Event.ToastResource -> {
                        runOnUiThread { toast(event.stringRes) }
                    }
                    is PlayerViewModel.Event.ToastString -> {
                        runOnUiThread { toast(event.string) }
                    }
                    else -> Unit
                }
            }
            .launchIn(lifecycleScope)

        setComposeContent {
            TvPlayerScreen(
                viewModel = viewModel,
                onBack = { finish() },
            )
        }

        lifecycleScope.launch {
            viewModel.updateIsLoadingEpisode(true)
            viewModel.updateIsLoadingHosters(true)
            viewModel.updateHasPip(false)

            val initResult = viewModel.init(
                animeId = animeId,
                initialEpisodeId = episodeId,
                hostList = "",
                hostIndex = -1,
                vidIndex = -1,
            )
            if (!initResult.second.getOrDefault(false)) {
                val exception = initResult.second.exceptionOrNull()
                    ?: IllegalStateException("Unknown error")
                withContext(Dispatchers.Main) {
                    toast(exception.message ?: "Unable to load episode")
                    finish()
                }
                return@launch
            }

            viewModel.updateIsLoadingHosters(false)
            lifecycleScope.launch {
                viewModel.loadHosters(
                    hosterList = initResult.first.hosterList ?: emptyList(),
                    hosterIndex = initResult.first.videoIndex.first,
                    videoIndex = initResult.first.videoIndex.second,
                )
            }
        }
    }

    override fun onStart() {
        super.onStart()
        WindowCompat.setDecorFitsSystemWindows(window, false)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        windowInsetsController.hide(WindowInsetsCompat.Type.systemBars())
        windowInsetsController.systemBarsBehavior =
            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
    }

    override fun onResume() {
        if (!viewModel.isPlayerExiting()) {
            super.onResume()
            return
        }

        viewModel.setPlayerExiting(false)
        super.onResume()

        viewModel.setVolumeTo(
            audioManager.getStreamVolume(AudioManager.STREAM_MUSIC).also {
                if (it < viewModel.stateData.value.maxVolume) viewModel.changeMPVVolumeTo(100)
            },
        )
    }

    override fun onPause() {
        viewModel.saveHistory()
        viewModel.setPlayerExiting(true)
        if (isFinishing) {
            viewModel.deletePendingEpisodes()
            viewModel.mpvCommand("stop")
        } else {
            viewModel.pause()
        }
        super.onPause()
    }

    override fun onDestroy() {
        viewModel.player.release()
        viewModel.stopHttpServer()
        super.onDestroy()
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent?): Boolean = when (keyCode) {
        KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE -> {
            viewModel.pauseUnpause()
            true
        }
        KeyEvent.KEYCODE_MEDIA_PLAY -> {
            viewModel.unpause()
            true
        }
        KeyEvent.KEYCODE_MEDIA_PAUSE -> {
            viewModel.pause()
            true
        }
        KeyEvent.KEYCODE_MEDIA_STOP -> {
            finish()
            true
        }
        KeyEvent.KEYCODE_SPACE -> {
            viewModel.pauseUnpause()
            true
        }
        else -> super.onKeyDown(keyCode, event)
    }
}
