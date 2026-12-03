package zone.thewired.droid.feature.dms

import zone.thewired.droid.core.protocol.session.SessionError

/** Something the chat's view model asks the screen to do once. */
public sealed interface ChatEvent {
    /** Open a web address outside the app. */
    public data class OpenUrl(
        /** The address to open. */
        val url: String,
    ) : ChatEvent

    /** Open the profile of the account with [accountId]. */
    public data class OpenProfile(
        /** The server's id of the account. */
        val accountId: String,
    ) : ChatEvent

    /** Open the timeline of the hashtag [name], given without its leading `#`. */
    public data class OpenHashtag(
        /** The tag. */
        val name: String,
    ) : ChatEvent

    /** Tell the reader that something failed. */
    public data class ShowError(
        /** Why it failed. */
        val error: SessionError,
    ) : ChatEvent
}
