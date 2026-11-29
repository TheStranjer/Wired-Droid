package zone.thewired.droid.core.data.signin

import zone.thewired.droid.core.protocol.UnsupportedReason
import zone.thewired.droid.core.protocol.session.SessionError

/** How starting a sign-in ended. */
public sealed interface BeginResult {
    /** The sign-in began: open [url] in the browser. */
    public data class OpenBrowser(
        /** The authorization address to open. */
        val url: String,
    ) : BeginResult

    /** No protocol can sign in to the server. */
    public data class Unsupported(
        /** Why each protocol gave up. */
        val reasons: List<UnsupportedReason>,
    ) : BeginResult

    /** The server was supported but starting the sign-in failed. */
    public data class Failed(
        /** Why it failed. */
        val error: SessionError,
    ) : BeginResult
}
