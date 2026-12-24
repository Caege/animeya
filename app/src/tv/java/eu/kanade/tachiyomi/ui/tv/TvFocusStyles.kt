package eu.kanade.tachiyomi.ui.tv

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Border
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.Glow
import androidx.tv.material3.MaterialTheme

/**
 * Shared TV focus styling: subtle scale (never the tv-material 1.1x default) with a crisp primary
 * focus border and a soft shadow/glow so focused cards never jump into headers.
 */
internal object TvFocus {
    const val CARD_SCALE = 1.04f
    const val ROW_SCALE = 1.03f
    val BORDER_WIDTH = 3.dp
    val SHADOW_ELEVATION = 14.dp
}

internal val TvCardShape = RoundedCornerShape(10.dp)
internal val TvRowShape = RoundedCornerShape(8.dp)
internal val TvPillShape = RoundedCornerShape(50)
internal val TvMessageShape = RoundedCornerShape(12.dp)

@Composable
internal fun tvRestingBorder(shape: Shape, width: Dp = 1.dp): Border = Border(
    border = BorderStroke(width, MaterialTheme.colorScheme.borderVariant),
    inset = 0.dp,
    shape = shape,
)

@Composable
internal fun tvFocusBorder(shape: Shape, width: Dp = TvFocus.BORDER_WIDTH): Border = Border(
    border = BorderStroke(width, MaterialTheme.colorScheme.primary),
    inset = 0.dp,
    shape = shape,
)

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
internal fun tvFocusGlow(): Glow {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val shadowColor = if (isDark) {
        MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
    } else {
        Color.Black.copy(alpha = 0.55f)
    }
    return Glow(elevationColor = shadowColor, elevation = TvFocus.SHADOW_ELEVATION)
}
