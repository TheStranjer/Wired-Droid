package zone.thewired.droid.feature.media

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import zone.thewired.droid.core.model.MediaAttachment
import zone.thewired.droid.core.model.MediaType

/**
 * One image shown full screen in the media viewer, straight from its [url], with [description] as its text; it needs
 * no post and no view model. [onClose] leaves it; [accountHandle] is the active account's handle, shown in the header.
 */
@Composable
public fun ImageRoute(
    url: String,
    description: String,
    onClose: () -> Unit,
    accountHandle: String?,
    modifier: Modifier = Modifier,
) {
    val state = remember(key1 = url, key2 = description) { imageState(url = url, description = description) }
    MediaScreen(state = state, onClose = onClose, onRetry = {}, accountHandle = accountHandle, modifier = modifier)
}

/** What the viewer shows for the one image at [url]: loaded, at its only position. */
internal fun imageState(
    url: String,
    description: String,
): MediaUiState =
    MediaUiState.Loaded(
        media =
            listOf(
                MediaAttachment(
                    id = url,
                    type = MediaType.Image,
                    url = url,
                    previewUrl = null,
                    description = description,
                    blurhash = null,
                    width = null,
                    height = null,
                ),
            ),
        initialIndex = 0,
    )
