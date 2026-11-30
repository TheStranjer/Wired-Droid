package zone.thewired.droid.feature.dms

import zone.thewired.droid.core.protocol.session.SessionError

/** Something the chat's view model asks the screen to do once. */
public sealed interface ChatEvent {
    /** Open a web address outside the app. */
    public data class OpenUrl(
        /** The address to open. */
        val url: String,
    ) : ChatEvent

    /** Tell the reader that something failed. */
    public data class ShowError(
        /** Why it failed. */
        val error: SessionError,
    ) : ChatEvent
}
