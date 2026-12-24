package eu.kanade.tachiyomi.ui.tv

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.tv.material3.Border
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.Surface
import androidx.tv.material3.SurfaceDefaults
import androidx.tv.material3.Text
import animiru.domain.player.model.VideoAspect
import eu.kanade.tachiyomi.R
import eu.kanade.tachiyomi.ui.player.PlayerViewModel
import eu.kanade.tachiyomi.ui.player.components.MpvSurface
import eu.kanade.tachiyomi.ui.player.controls.components.sheets.getTrackTitle
import eu.kanade.tachiyomi.ui.player.mpv.MpvVideoTrack
import kotlinx.coroutines.delay
import mihon.app.di.appGraph
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.presentation.core.util.collectAsState
import java.util.Locale
import androidx.compose.ui.res.stringResource as composeStringResource
import androidx.tv.material3.MaterialTheme as TvMaterialTheme

private enum class TvTrackMenuMode {
    Subtitles,
    Audio,
}

private val TV_SPEED_PRESETS = listOf(0.5f, 0.75f, 1f, 1.25f, 1.5f, 2f)
private const val TV_SEEK_STEP_SECONDS = 10

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
fun TvPlayerScreen(
    viewModel: PlayerViewModel,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val playerPreferences = remember { context.appGraph.playerPreferences }
    val stateData by viewModel.stateData.collectAsStateWithLifecycle()
    val uiData by viewModel.uiData.collectAsStateWithLifecycle()
    val playbackData by viewModel.playbackData.collectAsStateWithLifecycle()
    val speed by viewModel.propFlow<Float>("speed").collectAsStateWithLifecycle()
    val aspect by playerPreferences.aspectState.collectAsState()

    val subtitleTracks = remember(stateData.subtitleTracks, stateData.externalSubtitleTracks) {
        stateData.subtitleTracks.map { MpvVideoTrack.Internal(it) } + stateData.externalSubtitleTracks
    }
    val audioTracks = remember(stateData.audioTracks, stateData.externalAudioTracks) {
        stateData.audioTracks.map { MpvVideoTrack.Internal(it) } + stateData.externalAudioTracks
    }

    val rootFocusRequester = remember { FocusRequester() }
    val playPauseFocusRequester = remember { FocusRequester() }
    val firstTrackFocusRequester = remember { FocusRequester() }

    var controlsVisible by remember { mutableStateOf(true) }
    var autoHideTick by remember { mutableIntStateOf(0) }
    var trackMenuMode by remember { mutableStateOf<TvTrackMenuMode?>(null) }
    var hint by remember { mutableStateOf<String?>(null) }

    val seekBackText = composeStringResource(R.string.tv_player_seek_back)
    val seekForwardText = composeStringResource(R.string.tv_player_seek_forward)
    val speedTemplate = composeStringResource(R.string.tv_player_speed, "@@")

    val currentEpisode = stateData.currentEpisode
    val animeTitle = stateData.currentAnime?.title.orEmpty()
    val episodeTitle = currentEpisode?.let { episode ->
        episode.name.ifBlank {
            if (episode.isRecognizedNumber) {
                composeStringResource(R.string.tv_episode_number, formatNumber(episode.episodeNumber))
            } else {
                ""
            }
        }
    }.orEmpty()

    fun touchControls() {
        autoHideTick++
    }

    fun showHint(text: String) {
        hint = text
        touchControls()
    }

    fun seekBy(deltaSeconds: Int) {
        viewModel.seekBy(deltaSeconds)
        showHint(if (deltaSeconds >= 0) seekForwardText else seekBackText)
    }

    fun selectTrack(track: MpvVideoTrack?, mode: TvTrackMenuMode) {
        val trackId = track?.trackId
        when (mode) {
            TvTrackMenuMode.Subtitles -> {
                viewModel.setPropertyBoolean("secondary-sid", false)
                when {
                    track == null -> viewModel.setPropertyBoolean("sid", false)
                    trackId != null -> viewModel.setPropertyInt("sid", trackId)
                    else -> viewModel.selectSub(track)
                }
            }
            TvTrackMenuMode.Audio -> {
                when {
                    track == null -> viewModel.setPropertyBoolean("aid", false)
                    trackId != null -> viewModel.setPropertyInt("aid", trackId)
                    else -> viewModel.selectAudio(track)
                }
            }
        }
        trackMenuMode = null
        touchControls()
    }

    fun cycleSpeed(currentSpeed: Float) {
        val next = TV_SPEED_PRESETS.firstOrNull { it > currentSpeed + 0.001f } ?: TV_SPEED_PRESETS.first()
        viewModel.setPropertyFloat("speed", next)
        showHint(speedTemplate.replace("@@", formatSpeed(next)))
    }

    BackHandler {
        when {
            trackMenuMode != null -> {
                trackMenuMode = null
            }
            controlsVisible -> {
                controlsVisible = false
            }
            else -> {
                onBack()
            }
        }
    }

    LaunchedEffect(Unit) {
        runCatching { rootFocusRequester.requestFocus() }
    }

    LaunchedEffect(controlsVisible, trackMenuMode) {
        when {
            trackMenuMode != null -> runCatching { firstTrackFocusRequester.requestFocus() }
            controlsVisible -> runCatching { playPauseFocusRequester.requestFocus() }
            else -> runCatching { rootFocusRequester.requestFocus() }
        }
    }

    LaunchedEffect(controlsVisible, trackMenuMode, playbackData.paused, autoHideTick) {
        if (controlsVisible && trackMenuMode == null && !playbackData.paused) {
            delay(4000)
            controlsVisible = false
        }
    }

    LaunchedEffect(hint) {
        if (hint != null) {
            delay(1000)
            hint = null
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .focusRequester(rootFocusRequester)
            .onPreviewKeyEvent { event ->
                if (event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                val key = event.key

                when {
                    trackMenuMode != null -> {
                        if (key == Key.Menu) {
                            trackMenuMode = null
                            true
                        } else {
                            false
                        }
                    }

                    controlsVisible -> {
                        when (key) {
                            Key.Menu -> {
                                controlsVisible = false
                                true
                            }
                            Key.DirectionUp, Key.DirectionDown -> true
                            else -> false
                        }
                    }

                    else -> {
                        when (key) {
                            Key.DirectionCenter, Key.Enter -> {
                                val wasPaused = playbackData.paused
                                viewModel.pauseUnpause()
                                if (!wasPaused) controlsVisible = true
                                touchControls()
                                true
                            }
                            Key.DirectionLeft -> {
                                seekBy(-TV_SEEK_STEP_SECONDS)
                                true
                            }
                            Key.DirectionRight -> {
                                seekBy(TV_SEEK_STEP_SECONDS)
                                true
                            }
                            Key.DirectionUp -> {
                                controlsVisible = true
                                touchControls()
                                true
                            }
                            Key.DirectionDown -> {
                                trackMenuMode = TvTrackMenuMode.Subtitles
                                true
                            }
                            Key.Menu -> {
                                controlsVisible = true
                                touchControls()
                                true
                            }
                            else -> false
                        }
                    }
                }
            }
            .focusable(),
    ) {
        MpvSurface(
            modifier = Modifier.fillMaxSize(),
            mpv = viewModel.mpv,
            videoOutput = viewModel.videoOutput,
        )

        if (trackMenuMode == null && controlsVisible) {
            tvPlayerTopOverlay(
                animeTitle = animeTitle,
                episodeTitle = episodeTitle,
                position = playbackData.position,
                duration = playbackData.duration,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(horizontal = 40.dp, vertical = 28.dp),
            )
            tvPlayerBottomControls(
                viewModel = viewModel,
                playbackData = playbackData,
                speed = speed ?: playerPreferences.playerSpeed.get(),
                aspect = aspect,
                playPauseFocusRequester = playPauseFocusRequester,
                onHint = { hint = it },
                onSeek = ::seekBy,
                onOpenTracks = { mode ->
                    trackMenuMode = mode
                    controlsVisible = false
                },
                onCycleSpeed = ::cycleSpeed,
                onTouch = ::touchControls,
                onBack = onBack,
                modifier = Modifier.align(Alignment.BottomCenter),
            )
        }

        if (uiData.isLoadingEpisode) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center,
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    colors = SurfaceDefaults.colors(
                        containerColor = Color.Black.copy(alpha = 0.7f),
                        contentColor = Color.White,
                    ),
                ) {
                    Text(
                        text = composeStringResource(R.string.tv_player_loading),
                        style = TvMaterialTheme.typography.titleMedium,
                        modifier = Modifier.padding(horizontal = 28.dp, vertical = 16.dp),
                    )
                }
            }
        }

        if (trackMenuMode != null) {
            val mode = trackMenuMode!!
            TvTrackMenuOverlay(
                mode = mode,
                subtitleTracks = subtitleTracks,
                audioTracks = audioTracks,
                firstTrackFocusRequester = firstTrackFocusRequester,
                onModeChange = {
                    trackMenuMode = it
                    touchControls()
                },
                onSelectTrack = { track -> selectTrack(track, mode) },
                modifier = Modifier.fillMaxSize(),
            )
        }

        if (hint != null) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center,
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    colors = SurfaceDefaults.colors(
                        containerColor = Color.Black.copy(alpha = 0.75f),
                        contentColor = Color.White,
                    ),
                ) {
                    Text(
                        text = hint.orEmpty(),
                        style = TvMaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 28.dp, vertical = 16.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun tvPlayerTopOverlay(
    animeTitle: String,
    episodeTitle: String,
    position: Int,
    duration: Int,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier) {
        if (animeTitle.isNotBlank()) {
            Text(
                text = animeTitle,
                style = TvMaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.SemiBold,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (episodeTitle.isNotBlank()) {
            Text(
                text = episodeTitle,
                style = TvMaterialTheme.typography.titleMedium,
                color = Color.White.copy(alpha = 0.85f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Text(
            text = "${formatPlaybackTime(position)} / ${formatPlaybackTime(duration)}",
            style = TvMaterialTheme.typography.titleSmall,
            color = Color.White.copy(alpha = 0.8f),
            modifier = Modifier.padding(top = 6.dp),
        )
    }
}

@Composable
private fun tvPlayerBottomControls(
    viewModel: PlayerViewModel,
    playbackData: PlayerViewModel.PlayerPlaybackData,
    speed: Float,
    aspect: VideoAspect,
    playPauseFocusRequester: FocusRequester,
    onHint: (String) -> Unit,
    onSeek: (Int) -> Unit,
    onOpenTracks: (TvTrackMenuMode) -> Unit,
    onCycleSpeed: (Float) -> Unit,
    onTouch: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val stateData = viewModel.stateData.collectAsStateWithLifecycle().value
    val progress = if (playbackData.duration > 0) {
        (playbackData.position.toFloat() / playbackData.duration).coerceIn(0f, 1f)
    } else {
        0f
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(
                androidx.compose.ui.graphics.Brush.verticalGradient(
                    colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.8f)),
                ),
            )
            .padding(horizontal = 32.dp, vertical = 20.dp),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .background(TvMaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f), RoundedCornerShape(3.dp)),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(progress)
                    .height(6.dp)
                    .background(TvMaterialTheme.colorScheme.primary, RoundedCornerShape(3.dp)),
            )
        }
        Spacer(modifier = Modifier.height(12.dp))
        LazyRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(horizontal = 4.dp, vertical = 8.dp),
        ) {
            item(key = "play_pause") {
                TvPlayerControlButton(
                    text = composeStringResource(
                        if (playbackData.paused) R.string.tv_player_play else R.string.tv_player_pause,
                    ),
                    onClick = {
                        viewModel.pauseUnpause()
                        onTouch()
                    },
                    modifier = Modifier.focusRequester(playPauseFocusRequester),
                )
            }
            item(key = "seek_back") {
                TvPlayerControlButton(
                    text = composeStringResource(R.string.tv_player_seek_back),
                    onClick = {
                        onSeek(-TV_SEEK_STEP_SECONDS)
                    },
                )
            }
            item(key = "seek_forward") {
                TvPlayerControlButton(
                    text = composeStringResource(R.string.tv_player_seek_forward),
                    onClick = {
                        onSeek(TV_SEEK_STEP_SECONDS)
                    },
                )
            }
            item(key = "subtitles") {
                TvPlayerControlButton(
                    text = composeStringResource(R.string.tv_player_subtitles),
                    onClick = {
                        onOpenTracks(TvTrackMenuMode.Subtitles)
                        onTouch()
                    },
                )
            }
            item(key = "audio") {
                TvPlayerControlButton(
                    text = composeStringResource(R.string.tv_player_audio),
                    onClick = {
                        onOpenTracks(TvTrackMenuMode.Audio)
                        onTouch()
                    },
                )
            }
            item(key = "speed") {
                TvPlayerControlButton(
                    text = composeStringResource(R.string.tv_player_speed, formatSpeed(speed)),
                    onClick = {
                        onCycleSpeed(speed)
                    },
                )
            }
            item(key = "aspect") {
                TvPlayerControlButton(
                    text = composeStringResource(
                        R.string.tv_player_aspect,
                        stringResource(aspect.titleRes),
                    ),
                    onClick = {
                        viewModel.handlePlayerEvent(PlayerViewModel.PlayerEvent.ChangeAspect)
                        onTouch()
                    },
                )
            }
            if (stateData.hasNextEpisode) {
                item(key = "next") {
                    TvPlayerControlButton(
                        text = composeStringResource(R.string.tv_player_next),
                        onClick = {
                            viewModel.nextEpisode(next = true)
                            onTouch()
                        },
                    )
                }
            }
            item(key = "close") {
                TvPlayerControlButton(
                    text = composeStringResource(R.string.tv_player_close_controls),
                    onClick = {
                        onBack()
                    },
                )
            }
        }
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun TvPlayerControlButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    selected: Boolean = false,
) {
    val shape = TvRowShape
    val containerColor = if (selected) {
        TvMaterialTheme.colorScheme.primaryContainer
    } else {
        TvMaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
    }
    val contentColor = if (selected) {
        TvMaterialTheme.colorScheme.onPrimaryContainer
    } else {
        TvMaterialTheme.colorScheme.onSurface
    }
    Surface(
        onClick = onClick,
        modifier = modifier,
        shape = ClickableSurfaceDefaults.shape(shape = shape),
        colors = ClickableSurfaceDefaults.colors(
            containerColor = containerColor,
            contentColor = contentColor,
            focusedContainerColor = TvMaterialTheme.colorScheme.primaryContainer,
            focusedContentColor = TvMaterialTheme.colorScheme.onPrimaryContainer,
        ),
        scale = ClickableSurfaceDefaults.scale(
            scale = 1f,
            focusedScale = TvFocus.CARD_SCALE,
            pressedScale = 1f,
        ),
        border = ClickableSurfaceDefaults.border(
            border = if (selected) {
                Border(
                    border = BorderStroke(2.dp, TvMaterialTheme.colorScheme.primary),
                    inset = 0.dp,
                    shape = shape,
                )
            } else {
                tvRestingBorder(shape)
            },
            focusedBorder = tvFocusBorder(shape),
            pressedBorder = tvFocusBorder(shape),
        ),
        glow = ClickableSurfaceDefaults.glow(
            focusedGlow = tvFocusGlow(),
        ),
    ) {
        Text(
            text = text,
            style = TvMaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp),
        )
    }
}

@Composable
private fun TvTrackMenuOverlay(
    mode: TvTrackMenuMode,
    subtitleTracks: List<MpvVideoTrack>,
    audioTracks: List<MpvVideoTrack>,
    firstTrackFocusRequester: FocusRequester,
    onModeChange: (TvTrackMenuMode) -> Unit,
    onSelectTrack: (MpvVideoTrack?) -> Unit,
    modifier: Modifier = Modifier,
) {
    val tracks = if (mode == TvTrackMenuMode.Subtitles) subtitleTracks else audioTracks
    val hasSelection = tracks.any { it.selection > -1 }

    Box(
        modifier = modifier.background(Color.Black.copy(alpha = 0.78f)),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier
                .width(600.dp)
                .fillMaxHeight()
                .padding(vertical = 32.dp),
        ) {
            Text(
                text = composeStringResource(R.string.tv_player_tracks),
                style = TvMaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.SemiBold,
                color = Color.White,
                modifier = Modifier.padding(bottom = 12.dp),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                TvPlayerControlButton(
                    text = composeStringResource(R.string.tv_player_subtitles),
                    onClick = { onModeChange(TvTrackMenuMode.Subtitles) },
                    selected = mode == TvTrackMenuMode.Subtitles,
                )
                TvPlayerControlButton(
                    text = composeStringResource(R.string.tv_player_audio),
                    onClick = { onModeChange(TvTrackMenuMode.Audio) },
                    selected = mode == TvTrackMenuMode.Audio,
                )
            }
            Spacer(modifier = Modifier.height(14.dp))
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(horizontal = 4.dp, vertical = 4.dp),
            ) {
                item(key = "off") {
                    TvTrackRow(
                        title = composeStringResource(R.string.tv_player_off),
                        selected = !hasSelection,
                        onClick = { onSelectTrack(null) },
                        modifier = Modifier.focusRequester(firstTrackFocusRequester),
                    )
                }
                itemsIndexed(
                    items = tracks,
                    key = { index, _ -> "track_$index" },
                ) { _, track ->
                    TvTrackRow(
                        title = getTrackTitle(track),
                        selected = track.selection > -1,
                        onClick = { onSelectTrack(track) },
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun TvTrackRow(
    title: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = TvRowShape
    Surface(
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
        shape = ClickableSurfaceDefaults.shape(shape = shape),
        colors = ClickableSurfaceDefaults.colors(
            containerColor = if (selected) {
                TvMaterialTheme.colorScheme.primaryContainer
            } else {
                TvMaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
            },
            contentColor = if (selected) {
                TvMaterialTheme.colorScheme.onPrimaryContainer
            } else {
                TvMaterialTheme.colorScheme.onSurface
            },
            focusedContainerColor = TvMaterialTheme.colorScheme.primaryContainer,
            focusedContentColor = TvMaterialTheme.colorScheme.onPrimaryContainer,
        ),
        scale = ClickableSurfaceDefaults.scale(
            scale = 1f,
            focusedScale = TvFocus.ROW_SCALE,
            pressedScale = 1f,
        ),
        border = ClickableSurfaceDefaults.border(
            border = tvRestingBorder(shape),
            focusedBorder = tvFocusBorder(shape),
            pressedBorder = tvFocusBorder(shape),
        ),
        glow = ClickableSurfaceDefaults.glow(
            focusedGlow = tvFocusGlow(),
        ),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = title,
                style = TvMaterialTheme.typography.titleMedium,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            if (selected) {
                Spacer(modifier = Modifier.width(16.dp))
                Text(
                    text = composeStringResource(R.string.tv_player_selected),
                    style = TvMaterialTheme.typography.labelMedium,
                )
            }
        }
    }
}

private fun formatPlaybackTime(totalSeconds: Int): String {
    val seconds = totalSeconds.coerceAtLeast(0)
    val hours = seconds / 3600
    val minutes = (seconds % 3600) / 60
    val secs = seconds % 60
    return if (hours > 0) {
        String.format(Locale.US, "%d:%02d:%02d", hours, minutes, secs)
    } else {
        String.format(Locale.US, "%d:%02d", minutes, secs)
    }
}

private fun formatSpeed(speed: Float): String =
    String.format(Locale.US, "%.2f", speed).trimEnd('0').trimEnd('.') + "x"

private fun formatNumber(value: Double): String =
    String.format(Locale.US, "%.3f", value).trimEnd('0').trimEnd('.')
