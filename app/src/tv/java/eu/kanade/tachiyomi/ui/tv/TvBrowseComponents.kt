package eu.kanade.tachiyomi.ui.tv

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.OutlinedTextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Border
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.Surface
import androidx.tv.material3.Text
import eu.kanade.presentation.anime.components.AnimeCover
import tachiyomi.domain.anime.model.Anime
import tachiyomi.domain.anime.model.asAnimeCover
import androidx.compose.material3.Text as M3Text
import androidx.tv.material3.MaterialTheme as TvMaterialTheme

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
internal fun TvActionButton(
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

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
internal fun TvFocusableRow(
    title: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    trailing: String? = null,
) {
    val shape = TvRowShape
    Surface(
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
        shape = ClickableSurfaceDefaults.shape(shape = shape),
        colors = ClickableSurfaceDefaults.colors(
            containerColor = TvMaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f),
            contentColor = TvMaterialTheme.colorScheme.onSurface,
            focusedContainerColor = TvMaterialTheme.colorScheme.surfaceVariant,
            focusedContentColor = TvMaterialTheme.colorScheme.onSurface,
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
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = TvMaterialTheme.typography.titleMedium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        style = TvMaterialTheme.typography.bodySmall,
                        color = TvMaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            if (!trailing.isNullOrBlank()) {
                Spacer(modifier = Modifier.width(16.dp))
                Text(
                    text = trailing,
                    style = TvMaterialTheme.typography.labelMedium,
                    color = TvMaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
internal fun TvAnimeGridCard(
    anime: Anime,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
) {
    val shape = TvCardShape
    Surface(
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
        shape = ClickableSurfaceDefaults.shape(shape = shape),
        colors = ClickableSurfaceDefaults.colors(
            containerColor = TvMaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
            contentColor = TvMaterialTheme.colorScheme.onSurface,
            focusedContainerColor = TvMaterialTheme.colorScheme.surfaceVariant,
            focusedContentColor = TvMaterialTheme.colorScheme.onSurface,
        ),
        scale = ClickableSurfaceDefaults.scale(
            scale = 1f,
            focusedScale = TvFocus.CARD_SCALE,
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
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
        ) {
            AnimeCover.Book(
                data = anime.asAnimeCover(),
                modifier = Modifier.fillMaxWidth(),
                contentDescription = anime.title,
                shape = RoundedCornerShape(8.dp),
            )
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = anime.title,
                style = TvMaterialTheme.typography.titleSmall,
                maxLines = 2,
                minLines = if (subtitle == null) 2 else 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = TvMaterialTheme.typography.bodySmall,
                    color = TvMaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
internal fun TvTextField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier,
        singleLine = true,
        placeholder = { M3Text(text = placeholder, maxLines = 1, overflow = TextOverflow.Ellipsis) },
        textStyle = remember { androidx.compose.ui.text.TextStyle(fontSize = 18.sp) },
    )
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
internal fun TvEmptyMessage(
    text: String,
    modifier: Modifier = Modifier,
    actionText: String? = null,
    onAction: (() -> Unit)? = null,
) {
    val focusRequester = if (actionText != null && onAction != null) {
        remember { FocusRequester() }
    } else {
        null
    }
    if (focusRequester != null) {
        LaunchedEffect(Unit) {
            runCatching { focusRequester.requestFocus() }
        }
    }
    Column(
        modifier = modifier.padding(32.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = text,
            style = TvMaterialTheme.typography.titleMedium,
            color = TvMaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (actionText != null && onAction != null && focusRequester != null) {
            Spacer(modifier = Modifier.height(16.dp))
            TvActionButton(
                text = actionText,
                onClick = onAction,
                modifier = Modifier.focusRequester(focusRequester),
            )
        }
    }
}
