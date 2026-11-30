package zone.thewired.droid.feature.media

import zone.thewired.droid.core.model.MediaAttachment
import zone.thewired.droid.core.protocol.session.SessionError

/** What the media viewer shows: the post's media being fetched, fetched, or not fetchable. */
public sealed interface MediaUiState {
    /** The post is being fetched. */
    public data object Loading : MediaUiState

    /** The post's [media] are known; the viewer starts at the attachment at [initialIndex]. */
    public data class Loaded(
        /** The attachments of the post, in the order the post lists them. */
        val media: List<MediaAttachment>,
        /** The position of the attachment to show first, within [media]. */
        val initialIndex: Int,
    ) : MediaUiState

    /** The post could not be fetched, or it carries no media, for the reason [error]. */
    public data class Failed(
        /** Why the media is not there. */
        val error: SessionError,
    ) : MediaUiState
}
