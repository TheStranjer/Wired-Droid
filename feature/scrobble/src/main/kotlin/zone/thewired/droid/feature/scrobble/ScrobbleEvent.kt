package zone.thewired.droid.feature.scrobble

import zone.thewired.droid.core.model.Scrobble
import zone.thewired.droid.core.protocol.session.SessionError

/** Something the scrobble form's view model asks the screen to do once. */
public sealed interface ScrobbleEvent {
    /** The listen was posted; the screen can close. */
    public data class Sent(
        /** The listen the server kept. */
        val scrobble: Scrobble,
    ) : ScrobbleEvent

    /** Tell the reader that something failed. */
    public data class ShowError(
        /** Why it failed. */
        val error: SessionError,
    ) : ScrobbleEvent
}
