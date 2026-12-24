package eu.kanade.tachiyomi.ui.tv

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.OutlinedTextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Text
import eu.kanade.tachiyomi.R
import eu.kanade.tachiyomi.data.track.Tracker
import eu.kanade.tachiyomi.data.track.TrackerManager
import eu.kanade.tachiyomi.data.track.anilist.AnilistApi
import eu.kanade.tachiyomi.data.track.bangumi.BangumiApi
import eu.kanade.tachiyomi.data.track.hikka.HikkaApi
import eu.kanade.tachiyomi.data.track.myanimelist.MyAnimeListApi
import eu.kanade.tachiyomi.data.track.shikimori.ShikimoriApi
import eu.kanade.tachiyomi.data.track.simkl.SimklApi
import kotlinx.coroutines.launch
import mihon.app.di.appGraph
import androidx.compose.material3.Text as M3Text
import androidx.compose.ui.res.stringResource as composeStringResource
import androidx.tv.material3.MaterialTheme as TvMaterialTheme

internal fun trackerOAuthUrl(trackerManager: TrackerManager, tracker: Tracker): String? = when (tracker) {
    trackerManager.myAnimeList -> MyAnimeListApi.authUrl().toString()
    trackerManager.aniList -> AnilistApi.authUrl().toString()
    trackerManager.shikimori -> ShikimoriApi.authUrl().toString()
    trackerManager.simkl -> SimklApi.authUrl().toString()
    trackerManager.bangumi -> BangumiApi.authUrl().toString()
    trackerManager.hikka -> HikkaApi.authUrl().toString()
    else -> null
}

@Composable
fun TvTrackersScreen(
    onOpenOAuth: (trackerId: Long, title: String, authUrl: String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val trackerManager = remember { context.appGraph.trackerManager }
    val trackers = remember(trackerManager) {
        listOf(
            trackerManager.myAnimeList,
            trackerManager.aniList,
            trackerManager.kitsu,
            trackerManager.shikimori,
            trackerManager.simkl,
            trackerManager.bangumi,
            trackerManager.hikka,
        )
    }
    var kitsuDialog by remember { mutableStateOf(false) }
    var logoutTracker by remember { mutableStateOf<Tracker?>(null) }
    val firstRowFocusRequester = remember { FocusRequester() }
    val signInLabel = composeStringResource(R.string.tv_trackers_sign_in)
    val signOutLabel = composeStringResource(R.string.tv_trackers_sign_out)

    LaunchedEffect(Unit) {
        runCatching { firstRowFocusRequester.requestFocus() }
    }

    Box(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 32.dp, vertical = 24.dp),
        ) {
            Text(
                text = composeStringResource(R.string.tv_trackers_title),
                style = TvMaterialTheme.typography.headlineMedium,
            )
            Text(
                text = composeStringResource(R.string.tv_trackers_hint),
                style = TvMaterialTheme.typography.bodyMedium,
                color = TvMaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 6.dp, bottom = 16.dp),
            )
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                itemsIndexed(
                    items = trackers,
                    key = { _, tracker -> tracker.id },
                ) { index, tracker ->
                    val isLoggedIn by tracker.isLoggedInFlow.collectAsState(initial = tracker.isLoggedIn)
                    val subtitle = if (isLoggedIn) {
                        val name = tracker.getDisplayUsername().ifBlank { tracker.getUsername() }
                        composeStringResource(R.string.tv_trackers_signed_in_as, name)
                    } else {
                        composeStringResource(R.string.tv_trackers_not_signed_in)
                    }
                    TvFocusableRow(
                        title = tracker.name,
                        subtitle = subtitle,
                        trailing = if (isLoggedIn) signOutLabel else signInLabel,
                        onClick = {
                            if (isLoggedIn) {
                                logoutTracker = tracker
                            } else if (tracker === trackerManager.kitsu) {
                                kitsuDialog = true
                            } else {
                                trackerOAuthUrl(trackerManager, tracker)?.let { url ->
                                    onOpenOAuth(tracker.id, tracker.name, url)
                                }
                            }
                        },
                        modifier = if (index == 0) {
                            Modifier.focusRequester(firstRowFocusRequester)
                        } else {
                            Modifier
                        },
                    )
                }
                item(key = "trackers-footer") {
                    Text(
                        text = composeStringResource(R.string.tv_trackers_footer),
                        style = TvMaterialTheme.typography.bodySmall,
                        color = TvMaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(start = 8.dp, end = 8.dp, top = 8.dp),
                    )
                }
            }
        }

        if (kitsuDialog) {
            TvKitsuLoginDialog(
                tracker = trackerManager.kitsu,
                onDismiss = { kitsuDialog = false },
                onSignedIn = { kitsuDialog = false },
            )
        }
        logoutTracker?.let { tracker ->
            TvTrackerLogoutDialog(
                tracker = tracker,
                onDismiss = { logoutTracker = null },
                onSignedOut = { logoutTracker = null },
            )
        }
    }
}

@Composable
private fun TvKitsuLoginDialog(
    tracker: Tracker,
    onDismiss: () -> Unit,
    onSignedIn: () -> Unit,
) {
    BackHandler(onBack = onDismiss)

    val scope = rememberCoroutineScope()
    var username by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var processing by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    val usernameFocusRequester = remember { FocusRequester() }
    val passwordFocusRequester = remember { FocusRequester() }
    val signInFocusRequester = remember { FocusRequester() }
    val cancelFocusRequester = remember { FocusRequester() }
    val missingCredentialsMessage = composeStringResource(R.string.tv_trackers_missing_credentials)
    val loginFailedMessage = composeStringResource(R.string.tv_trackers_login_failed)
    val signInLabel = composeStringResource(R.string.tv_trackers_sign_in)
    val signingInLabel = composeStringResource(R.string.tv_trackers_signing_in)
    val cancelLabel = composeStringResource(R.string.tv_cancel)

    LaunchedEffect(Unit) {
        runCatching { usernameFocusRequester.requestFocus() }
    }

    fun submit() {
        if (processing) return
        val user = username.trim()
        if (user.isBlank() || password.isBlank()) {
            errorMessage = missingCredentialsMessage
            return
        }
        processing = true
        errorMessage = null
        scope.launch {
            val result = runCatching { tracker.login(user, password) }
            processing = false
            if (result.isSuccess && tracker.isLoggedIn) {
                onSignedIn()
            } else {
                val detail = result.exceptionOrNull()?.message?.takeIf { it.isNotBlank() }
                errorMessage = detail?.let { "$loginFailedMessage $it" } ?: loginFailedMessage
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.78f)),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier.width(680.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text(
                text = composeStringResource(R.string.tv_trackers_kitsu_title),
                style = TvMaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.SemiBold,
                color = Color.White,
            )
            Text(
                text = composeStringResource(R.string.tv_trackers_kitsu_help),
                style = TvMaterialTheme.typography.bodySmall,
                color = Color.White.copy(alpha = 0.8f),
            )
            OutlinedTextField(
                value = username,
                onValueChange = {
                    username = it
                    errorMessage = null
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .focusRequester(usernameFocusRequester)
                    .onPreviewKeyEvent { event ->
                        if (event.type == KeyEventType.KeyDown && event.key == Key.DirectionDown) {
                            passwordFocusRequester.requestFocus()
                            true
                        } else {
                            false
                        }
                    },
                singleLine = true,
                placeholder = {
                    M3Text(text = composeStringResource(R.string.tv_trackers_username_hint))
                },
                textStyle = remember { TextStyle(fontSize = 18.sp) },
                shape = RoundedCornerShape(10.dp),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
            )
            OutlinedTextField(
                value = password,
                onValueChange = {
                    password = it
                    errorMessage = null
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .focusRequester(passwordFocusRequester)
                    .onPreviewKeyEvent { event ->
                        when {
                            event.type == KeyEventType.KeyDown && event.key == Key.DirectionUp -> {
                                usernameFocusRequester.requestFocus()
                                true
                            }
                            event.type == KeyEventType.KeyDown && event.key == Key.DirectionDown -> {
                                signInFocusRequester.requestFocus()
                                true
                            }
                            else -> false
                        }
                    },
                singleLine = true,
                placeholder = {
                    M3Text(text = composeStringResource(R.string.tv_trackers_password_hint))
                },
                textStyle = remember { TextStyle(fontSize = 18.sp) },
                shape = RoundedCornerShape(10.dp),
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Password,
                    imeAction = ImeAction.Done,
                ),
                keyboardActions = KeyboardActions(onDone = { submit() }),
            )
            if (!errorMessage.isNullOrBlank()) {
                Text(
                    text = errorMessage.orEmpty(),
                    style = TvMaterialTheme.typography.bodyMedium,
                    color = TvMaterialTheme.colorScheme.error,
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                TvActionButton(
                    text = if (processing) signingInLabel else signInLabel,
                    onClick = { submit() },
                    modifier = Modifier
                        .focusRequester(signInFocusRequester)
                        .onPreviewKeyEvent { event ->
                            when {
                                event.type == KeyEventType.KeyDown && event.key == Key.DirectionUp -> {
                                    passwordFocusRequester.requestFocus()
                                    true
                                }
                                event.type == KeyEventType.KeyDown && event.key == Key.DirectionRight -> {
                                    cancelFocusRequester.requestFocus()
                                    true
                                }
                                else -> false
                            }
                        },
                )
                TvActionButton(
                    text = cancelLabel,
                    onClick = onDismiss,
                    modifier = Modifier
                        .focusRequester(cancelFocusRequester)
                        .onPreviewKeyEvent { event ->
                            when {
                                event.type == KeyEventType.KeyDown && event.key == Key.DirectionUp -> {
                                    passwordFocusRequester.requestFocus()
                                    true
                                }
                                event.type == KeyEventType.KeyDown && event.key == Key.DirectionLeft -> {
                                    signInFocusRequester.requestFocus()
                                    true
                                }
                                else -> false
                            }
                        },
                )
            }
        }
    }
}

@Composable
private fun TvTrackerLogoutDialog(
    tracker: Tracker,
    onDismiss: () -> Unit,
    onSignedOut: () -> Unit,
) {
    BackHandler(onBack = onDismiss)
    val cancelFocusRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) {
        runCatching { cancelFocusRequester.requestFocus() }
    }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.78f)),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier.width(560.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = composeStringResource(R.string.tv_trackers_logout_title, tracker.name),
                style = TvMaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.SemiBold,
                color = Color.White,
                textAlign = TextAlign.Center,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                TvActionButton(
                    text = composeStringResource(R.string.tv_cancel),
                    onClick = onDismiss,
                    modifier = Modifier.focusRequester(cancelFocusRequester),
                )
                TvActionButton(
                    text = composeStringResource(R.string.tv_trackers_sign_out),
                    onClick = {
                        tracker.logout()
                        onSignedOut()
                    },
                )
            }
        }
    }
}
