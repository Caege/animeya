package eu.kanade.tachiyomi.ui.tv

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.Text
import dev.zacsweers.metrox.viewmodel.metroViewModel
import eu.kanade.presentation.more.settings.screen.browse.ExtensionStoreDialog
import eu.kanade.presentation.more.settings.screen.browse.ExtensionStoreScreenState
import eu.kanade.presentation.more.settings.screen.browse.ExtensionStoresViewModel
import eu.kanade.tachiyomi.R
import eu.kanade.tachiyomi.extension.model.Extension
import eu.kanade.tachiyomi.extension.model.InstallStep
import eu.kanade.tachiyomi.ui.browse.extension.ExtensionUiModel
import eu.kanade.tachiyomi.ui.browse.extension.ExtensionsViewModel
import eu.kanade.tachiyomi.util.system.LocaleHelper
import tachiyomi.i18n.MR
import tachiyomi.presentation.core.i18n.stringResource
import androidx.compose.ui.res.stringResource as composeStringResource
import androidx.tv.material3.MaterialTheme as TvMaterialTheme

private sealed interface TvExtensionRow {
    data class Header(val key: String, val text: String) : TvExtensionRow
    data class Item(val item: ExtensionUiModel.Item) : TvExtensionRow
}

@Composable
internal fun TvExtensionsSection(
    onNavigateLeft: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val viewModel = metroViewModel<ExtensionsViewModel>()
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val messageFocusRequester = remember { FocusRequester() }
    var actionDialog by remember { mutableStateOf<Extension?>(null) }

    Box(modifier = modifier) {
        val selected = actionDialog
        if (selected != null) {
            TvExtensionActionDialog(
                extension = selected,
                viewModel = viewModel,
                onDismiss = { actionDialog = null },
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            Column(modifier = Modifier.fillMaxSize()) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    TvActionButton(
                        text = composeStringResource(R.string.tv_refresh),
                        onClick = { viewModel.findAvailableExtensions() },
                        modifier = Modifier.onPreviewKeyEvent { event ->
                            if (event.type == KeyEventType.KeyDown && event.key == Key.DirectionLeft) {
                                onNavigateLeft()
                                true
                            } else {
                                false
                            }
                        },
                    )
                    if (state.updates > 0) {
                        TvActionButton(
                            text = composeStringResource(R.string.tv_update_all),
                            onClick = { viewModel.updateAllExtensions() },
                        )
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))

                val rows = state.items.flatMap { (header, items) ->
                    val headerText = when (header) {
                        is ExtensionUiModel.Header.Resource -> stringResource(header.textRes)
                        is ExtensionUiModel.Header.Text -> header.text
                    }
                    listOf(TvExtensionRow.Header(header.key, headerText)) +
                        items.map { TvExtensionRow.Item(it) }
                }

                when {
                    state.isLoading -> Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                    ) {
                        TvMessageSurface(
                            text = stringResource(MR.strings.loading),
                            focusRequester = messageFocusRequester,
                            onNavigateLeft = onNavigateLeft,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                    state.isEmpty -> Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                    ) {
                        TvMessageSurface(
                            text = stringResource(MR.strings.empty_screen),
                            focusRequester = messageFocusRequester,
                            onNavigateLeft = onNavigateLeft,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                    else -> LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 24.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        items(
                            items = rows,
                            key = { row ->
                                when (row) {
                                    is TvExtensionRow.Header -> row.key
                                    is TvExtensionRow.Item -> row.item.key
                                }
                            },
                        ) { row ->
                            when (row) {
                                is TvExtensionRow.Header -> {
                                    Text(
                                        text = row.text,
                                        style = TvMaterialTheme.typography.titleMedium,
                                        color = TvMaterialTheme.colorScheme.primary,
                                        modifier = Modifier.padding(start = 8.dp, top = 8.dp, bottom = 2.dp),
                                    )
                                }
                                is TvExtensionRow.Item -> {
                                    val extension = row.item.extension
                                    val installStep = row.item.installStep
                                    val metadata = extensionMetadata(extension, context)
                                    TvFocusableRow(
                                        title = extension.name,
                                        subtitle = metadata,
                                        trailing = installStepLabel(
                                            extension = extension,
                                            installStep = installStep,
                                        ),
                                        onClick = {
                                            when {
                                                !installStep.isCompleted() -> {
                                                    viewModel.cancelInstallUpdateExtension(extension)
                                                }
                                                extension is Extension.Available -> {
                                                    viewModel.installExtension(extension)
                                                }
                                                extension is Extension.Installed -> {
                                                    actionDialog = extension
                                                }
                                            }
                                        },
                                        modifier = Modifier.onPreviewKeyEvent { event ->
                                            if (event.type == KeyEventType.KeyDown &&
                                                event.key == Key.DirectionLeft
                                            ) {
                                                onNavigateLeft()
                                                true
                                            } else {
                                                false
                                            }
                                        },
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun extensionMetadata(
    extension: Extension,
    context: android.content.Context,
): String {
    val facts = listOfNotNull(
        extension.lang?.takeIf { it.isNotBlank() }?.let { LocaleHelper.getSourceDisplayName(it, context) },
        extension.versionName.takeIf { it.isNotBlank() },
        extension.pkgName.takeIf { it.isNotBlank() },
    )
    return facts.joinToString(" • ")
}

@Composable
private fun installStepLabel(
    extension: Extension,
    installStep: InstallStep,
): String = when (installStep) {
    InstallStep.Pending -> stringResource(MR.strings.ext_pending)
    InstallStep.Downloading -> stringResource(MR.strings.ext_downloading)
    InstallStep.Installing -> stringResource(MR.strings.ext_installing)
    InstallStep.Error -> stringResource(MR.strings.action_retry)
    else -> when {
        extension is Extension.Available -> stringResource(MR.strings.ext_install)
        extension is Extension.Installed && extension.hasUpdate -> stringResource(MR.strings.ext_update)
        extension is Extension.NotLoaded &&
            extension.reason is Extension.NotLoaded.Reason.Untrusted -> stringResource(MR.strings.ext_trust)
        else -> composeStringResource(R.string.tv_manage)
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun TvExtensionActionDialog(
    extension: Extension,
    viewModel: ExtensionsViewModel,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onDismiss)

    val firstActionFocusRequester = remember { FocusRequester() }
    LaunchedEffect(extension) {
        runCatching { firstActionFocusRequester.requestFocus() }
    }

    val actions = mutableListOf<Pair<String, () -> Unit>>()
    if (extension is Extension.NotLoaded &&
        extension.reason is Extension.NotLoaded.Reason.Untrusted
    ) {
        actions += stringResource(MR.strings.ext_trust) to { viewModel.trustExtension(extension) }
    }
    if (extension is Extension.Installed) {
        if (extension.hasUpdate) {
            actions += stringResource(MR.strings.ext_update) to { viewModel.updateExtension(extension) }
        }
        actions += stringResource(MR.strings.ext_uninstall) to { viewModel.uninstallExtension(extension) }
    }
    val cancelLabel = composeStringResource(R.string.tv_cancel)
    actions += cancelLabel to {}

    Box(
        modifier = modifier
            .background(Color.Black.copy(alpha = 0.78f))
            .onPreviewKeyEvent { event ->
                event.type == KeyEventType.KeyDown &&
                    (event.key == Key.DirectionLeft || event.key == Key.DirectionRight)
            },
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier.width(520.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = extension.name,
                style = TvMaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.SemiBold,
                color = Color.White,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            if (extension.versionName.isNotBlank()) {
                Text(
                    text = extension.versionName,
                    style = TvMaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.8f),
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
            actions.forEachIndexed { index, (label, action) ->
                TvActionButton(
                    text = label,
                    onClick = {
                        action()
                        onDismiss()
                    },
                    modifier = if (index == 0) {
                        Modifier.focusRequester(firstActionFocusRequester)
                    } else {
                        Modifier
                    },
                )
            }
        }
    }
}

@Composable
internal fun TvExtensionStoresSection(
    onNavigateLeft: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val viewModel = metroViewModel<ExtensionStoresViewModel>()
    val state by viewModel.state.collectAsStateWithLifecycle()
    val messageFocusRequester = remember { FocusRequester() }
    var repoUrl by remember { mutableStateOf("") }

    val dialog = (state as? ExtensionStoreScreenState.Success)?.dialog
    LaunchedEffect(dialog?.javaClass) {
        if (dialog is ExtensionStoreDialog.Create) repoUrl = ""
    }

    Box(modifier = modifier) {
        when (val storeState = state) {
            ExtensionStoreScreenState.Loading -> TvMessageSurface(
                text = stringResource(MR.strings.loading),
                focusRequester = messageFocusRequester,
                onNavigateLeft = onNavigateLeft,
                modifier = Modifier.fillMaxSize(),
            )

            is ExtensionStoreScreenState.Success -> {
                if (storeState.dialog != null) {
                    TvStoreDialog(
                        dialog = storeState.dialog,
                        repoUrl = repoUrl,
                        onRepoUrlChange = { repoUrl = it },
                        onCreate = { url -> viewModel.createRepo(url) },
                        onDelete = { url -> viewModel.deleteRepo(url) },
                        onDismiss = viewModel::dismissDialog,
                        modifier = Modifier.fillMaxSize(),
                    )
                } else {
                    Column(modifier = Modifier.fillMaxSize()) {
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            TvActionButton(
                                text = composeStringResource(R.string.tv_refresh),
                                onClick = viewModel::refreshRepos,
                                modifier = Modifier.onPreviewKeyEvent { event ->
                                    if (event.type == KeyEventType.KeyDown &&
                                        event.key == Key.DirectionLeft
                                    ) {
                                        onNavigateLeft()
                                        true
                                    } else {
                                        false
                                    }
                                },
                            )
                            TvActionButton(
                                text = composeStringResource(R.string.tv_add_repository),
                                onClick = { viewModel.showDialog(ExtensionStoreDialog.Create()) },
                            )
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        if (storeState.isEmpty) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f),
                            ) {
                                TvMessageSurface(
                                    text = composeStringResource(R.string.tv_no_repositories),
                                    focusRequester = messageFocusRequester,
                                    onNavigateLeft = onNavigateLeft,
                                    modifier = Modifier.fillMaxSize(),
                                )
                            }
                        } else {
                            LazyColumn(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f),
                                contentPadding = PaddingValues(
                                    start = 16.dp,
                                    end = 16.dp,
                                    top = 4.dp,
                                    bottom = 24.dp,
                                ),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                items(storeState.stores, key = { it.indexUrl }) { store ->
                                    TvFocusableRow(
                                        title = store.name,
                                        subtitle = store.indexUrl,
                                        trailing = composeStringResource(R.string.tv_delete),
                                        onClick = {
                                            viewModel.showDialog(ExtensionStoreDialog.Delete(store))
                                        },
                                        modifier = Modifier.onPreviewKeyEvent { event ->
                                            if (event.type == KeyEventType.KeyDown &&
                                                event.key == Key.DirectionLeft
                                            ) {
                                                onNavigateLeft()
                                                true
                                            } else {
                                                false
                                            }
                                        },
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun TvStoreDialog(
    dialog: ExtensionStoreDialog,
    repoUrl: String,
    onRepoUrlChange: (String) -> Unit,
    onCreate: (String) -> Unit,
    onDelete: (String) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onDismiss)

    val fieldFocusRequester = remember { FocusRequester() }
    val firstButtonFocusRequester = remember { FocusRequester() }
    val cancelButtonFocusRequester = remember { FocusRequester() }
    LaunchedEffect(dialog::class) {
        runCatching {
            if (dialog is ExtensionStoreDialog.Create) {
                fieldFocusRequester.requestFocus()
            } else {
                firstButtonFocusRequester.requestFocus()
            }
        }
    }

    Box(
        modifier = modifier.background(Color.Black.copy(alpha = 0.78f)),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier.width(640.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            when (dialog) {
                is ExtensionStoreDialog.Create -> {
                    Text(
                        text = composeStringResource(R.string.tv_add_repository),
                        style = TvMaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White,
                    )
                    TvTextField(
                        value = repoUrl,
                        onValueChange = onRepoUrlChange,
                        placeholder = composeStringResource(R.string.tv_repository_url_hint),
                        modifier = Modifier
                            .fillMaxWidth()
                            .focusRequester(fieldFocusRequester)
                            .tvDialogFieldKeys(down = firstButtonFocusRequester),
                    )
                    if (dialog.processing) {
                        Text(
                            text = composeStringResource(R.string.tv_processing),
                            style = TvMaterialTheme.typography.bodyMedium,
                            color = Color.White.copy(alpha = 0.8f),
                        )
                    }
                    if (!dialog.errorMessage.isNullOrBlank()) {
                        Text(
                            text = dialog.errorMessage,
                            style = TvMaterialTheme.typography.bodyMedium,
                            color = TvMaterialTheme.colorScheme.error,
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        TvActionButton(
                            text = composeStringResource(R.string.tv_add),
                            onClick = {
                                if (repoUrl.isNotBlank() && !dialog.processing) {
                                    onCreate(repoUrl)
                                }
                            },
                            modifier = Modifier.tvDialogButtonKeys(
                                focusRequester = firstButtonFocusRequester,
                                right = cancelButtonFocusRequester,
                                up = fieldFocusRequester,
                            ),
                        )
                        TvActionButton(
                            text = composeStringResource(R.string.tv_cancel),
                            onClick = onDismiss,
                            modifier = Modifier.tvDialogButtonKeys(
                                focusRequester = cancelButtonFocusRequester,
                                left = firstButtonFocusRequester,
                                up = fieldFocusRequester,
                            ),
                        )
                    }
                }

                is ExtensionStoreDialog.Confirm -> {
                    Text(
                        text = composeStringResource(R.string.tv_add_repository),
                        style = TvMaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White,
                    )
                    Text(
                        text = dialog.url,
                        style = TvMaterialTheme.typography.bodyMedium,
                        color = Color.White.copy(alpha = 0.85f),
                    )
                    if (dialog.processing) {
                        Text(
                            text = composeStringResource(R.string.tv_processing),
                            style = TvMaterialTheme.typography.bodyMedium,
                            color = Color.White.copy(alpha = 0.8f),
                        )
                    }
                    if (!dialog.errorMessage.isNullOrBlank()) {
                        Text(
                            text = dialog.errorMessage,
                            style = TvMaterialTheme.typography.bodyMedium,
                            color = TvMaterialTheme.colorScheme.error,
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        TvActionButton(
                            text = composeStringResource(R.string.tv_add),
                            onClick = {
                                if (!dialog.processing) onCreate(dialog.url)
                            },
                            modifier = Modifier.tvDialogButtonKeys(
                                focusRequester = firstButtonFocusRequester,
                                right = cancelButtonFocusRequester,
                            ),
                        )
                        TvActionButton(
                            text = composeStringResource(R.string.tv_cancel),
                            onClick = onDismiss,
                            modifier = Modifier.tvDialogButtonKeys(
                                focusRequester = cancelButtonFocusRequester,
                                left = firstButtonFocusRequester,
                            ),
                        )
                    }
                }

                is ExtensionStoreDialog.Delete -> {
                    Text(
                        text = composeStringResource(R.string.tv_delete_repository),
                        style = TvMaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White,
                    )
                    Text(
                        text = dialog.store.name,
                        style = TvMaterialTheme.typography.titleMedium,
                        color = Color.White,
                    )
                    Text(
                        text = dialog.store.indexUrl,
                        style = TvMaterialTheme.typography.bodyMedium,
                        color = Color.White.copy(alpha = 0.8f),
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        TvActionButton(
                            text = composeStringResource(R.string.tv_delete),
                            onClick = {
                                onDelete(dialog.store.indexUrl)
                                onDismiss()
                            },
                            modifier = Modifier.tvDialogButtonKeys(
                                focusRequester = firstButtonFocusRequester,
                                right = cancelButtonFocusRequester,
                            ),
                        )
                        TvActionButton(
                            text = composeStringResource(R.string.tv_cancel),
                            onClick = onDismiss,
                            modifier = Modifier.tvDialogButtonKeys(
                                focusRequester = cancelButtonFocusRequester,
                                left = firstButtonFocusRequester,
                            ),
                        )
                    }
                }
            }
        }
    }
}

private fun Modifier.tvDialogButtonKeys(
    focusRequester: FocusRequester,
    left: FocusRequester? = null,
    right: FocusRequester? = null,
    up: FocusRequester? = null,
    down: FocusRequester? = null,
): Modifier = focusRequester(focusRequester).onPreviewKeyEvent { event ->
    if (event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
    val target = when (event.key) {
        Key.DirectionLeft -> left
        Key.DirectionRight -> right
        Key.DirectionUp -> up
        Key.DirectionDown -> down
        else -> return@onPreviewKeyEvent false
    }
    if (target != null) {
        runCatching { target.requestFocus() }
    }
    true
}

private fun Modifier.tvDialogFieldKeys(down: FocusRequester): Modifier = onPreviewKeyEvent { event ->
    if (event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
    when (event.key) {
        Key.DirectionDown -> {
            runCatching { down.requestFocus() }
            true
        }
        Key.DirectionUp -> true
        else -> false
    }
}
