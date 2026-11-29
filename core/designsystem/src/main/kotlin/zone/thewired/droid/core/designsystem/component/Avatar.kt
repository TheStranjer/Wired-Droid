package zone.thewired.droid.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import zone.thewired.droid.core.designsystem.theme.WiredTheme

/** The corner radius of the square. */
private val AVATAR_CORNER = 4.dp

/** The width of the idle border. */
private val AVATAR_BORDER = 1.dp

/** The side length used when the caller gives none. */
private val DEFAULT_AVATAR_SIZE = 40.dp

/**
 * A square profile picture with small rounded corners and an idle border.
 * Loads [url]; without one it shows a plain bar-coloured square. Pass a
 * [contentDescription] when the picture carries meaning, `null` when it only
 * decorates a name shown next to it.
 */
@Composable
public fun Avatar(
    url: String?,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    size: Dp = DEFAULT_AVATAR_SIZE,
) {
    val shape = RoundedCornerShape(AVATAR_CORNER)
    val fill = if (url == null) WiredTheme.colors.barBackground else Color.Transparent
    Box(
        modifier =
            modifier
                .size(size)
                .clip(shape)
                .background(fill)
                .border(width = AVATAR_BORDER, color = WiredTheme.colors.borderIdle, shape = shape),
    ) {
        AsyncImage(
            model = url,
            contentDescription = contentDescription,
            modifier = Modifier.size(size),
            contentScale = ContentScale.Crop,
        )
    }
}
