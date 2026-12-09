package zone.thewired.droid.feature.media

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import me.saket.telephoto.zoomable.coil3.ZoomableAsyncImage
import zone.thewired.droid.core.model.MediaAttachment
import zone.thewired.droid.core.designsystem.R as DesignR

/**
 * The picture at [url] that stands for [media], which can be pinched and double-tapped to zoom; a long press
 * runs [onLongPress].
 */
@Composable
internal fun MediaPicture(
    media: MediaAttachment,
    url: String,
    modifier: Modifier = Modifier,
    onLongPress: () -> Unit = {},
) {
    ZoomableAsyncImage(
        model = url,
        contentDescription = media.description ?: stringResource(DesignR.string.media_no_description),
        modifier = modifier.fillMaxSize(),
        onLongClick = { onLongPress() },
    )
}
