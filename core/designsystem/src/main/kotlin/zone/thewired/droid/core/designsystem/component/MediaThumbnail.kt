package zone.thewired.droid.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import zone.thewired.droid.core.designsystem.R
import zone.thewired.droid.core.designsystem.theme.WiredTheme

/** The corner radius of the thumbnail. */
private val THUMBNAIL_CORNER = 4.dp

/** The width of the idle border. */
private val THUMBNAIL_BORDER = 1.dp

/** Padding around the cover text. */
private val COVER_PADDING = 8.dp

/**
 * A cropped preview of a media attachment with an idle border. When
 * [isSensitive], a cover hides the picture and its [description] until the
 * first tap reveals it (the choice survives rotation); every later tap calls
 * [onClick]. A long press calls [onLongClick], announced as [onLongClickLabel]; a covered thumbnail ignores
 * it until it is revealed. The size comes from [modifier].
 */
@Composable
public fun MediaThumbnail(
    previewUrl: String?,
    description: String?,
    isSensitive: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    onLongClick: (() -> Unit)? = null,
    onLongClickLabel: String? = null,
) {
    var isRevealed by rememberSaveable { mutableStateOf(false) }
    val isCovered = isSensitive && !isRevealed
    val shape = RoundedCornerShape(THUMBNAIL_CORNER)
    Box(
        modifier =
            modifier
                .clip(shape)
                .border(width = THUMBNAIL_BORDER, color = WiredTheme.colors.borderIdle, shape = shape)
                .combinedClickable(
                    role = Role.Button,
                    onLongClickLabel = onLongClickLabel,
                    onLongClick = onLongClick?.takeIf { !isCovered },
                    onClick = { if (isCovered) isRevealed = true else onClick() },
                ),
    ) {
        if (isCovered) {
            Cover()
        } else {
            AsyncImage(
                model = previewUrl,
                contentDescription = description ?: stringResource(R.string.media_no_description),
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop,
            )
        }
    }
}

/** The opaque panel that hides a sensitive picture and says how to reveal it. */
@Composable
private fun Cover() {
    Box(
        modifier = Modifier.fillMaxSize().background(WiredTheme.colors.barBackground),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = stringResource(R.string.media_sensitive),
            modifier = Modifier.padding(COVER_PADDING),
            color = WiredTheme.colors.barForeground,
            style = MaterialTheme.typography.labelMedium,
            textAlign = TextAlign.Center,
        )
    }
}
