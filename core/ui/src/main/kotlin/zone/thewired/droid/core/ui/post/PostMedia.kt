package zone.thewired.droid.core.ui.post

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import zone.thewired.droid.core.designsystem.component.BracketButton
import zone.thewired.droid.core.designsystem.component.MediaThumbnail
import zone.thewired.droid.core.model.Post
import zone.thewired.droid.core.ui.R

/** The most thumbnails one card shows. */
private const val MAX_THUMBNAILS = 4

/** The width-to-height ratio of a thumbnail. */
private const val THUMBNAIL_RATIO = 16f / 9f

/** The gap between thumbnails. */
private val THUMBNAIL_GAP = 4.dp

/** Up to four thumbnails of [post]'s media side by side; a tap sends [PostAction.OpenMedia]. */
@Composable
internal fun PostMedia(
    post: Post,
    onAction: (PostAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(THUMBNAIL_GAP),
    ) {
        post.media.take(MAX_THUMBNAILS).forEachIndexed { index, media ->
            MediaThumbnail(
                previewUrl = media.previewUrl ?: media.url,
                description = media.description,
                isSensitive = post.isSensitive,
                onClick = { onAction(PostAction.OpenMedia(index)) },
                modifier = Modifier.weight(1f).aspectRatio(THUMBNAIL_RATIO),
            )
        }
    }
}

/** The single button that stands in for [post]'s media while media is hidden. */
@Composable
internal fun HiddenMedia(
    post: Post,
    onAction: (PostAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    BracketButton(
        label = stringResource(R.string.post_media_hidden, post.media.size),
        onClick = { onAction(PostAction.OpenMedia(0)) },
        modifier = modifier,
    )
}
