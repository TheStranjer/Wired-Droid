package zone.thewired.droid.feature.compose

import zone.thewired.droid.core.model.Post
import zone.thewired.droid.core.protocol.session.SessionError

/** Something the composer's view model asks the screen to do once. */
public sealed interface ComposeEvent {
    /** The post was published; the composer can close. */
    public data class Sent(
        /** The post the server created. */
        val post: Post,
    ) : ComposeEvent

    /** The edit was saved; the composer closes. */
    public data class Edited(
        /** The post as the server has it now. */
        val post: Post,
    ) : ComposeEvent

    /** Tell the reader that something failed. */
    public data class ShowError(
        /** Why it failed. */
        val error: SessionError,
    ) : ComposeEvent

    /** The reader discarded the draft; the composer closes without sending. */
    public data object Discarded : ComposeEvent
}
