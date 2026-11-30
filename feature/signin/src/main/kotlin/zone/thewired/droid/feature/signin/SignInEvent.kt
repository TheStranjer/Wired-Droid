package zone.thewired.droid.feature.signin

/** Something the sign-in view model asks the screen to do once. */
public sealed interface SignInEvent {
    /** Open [url], the server's authorization page, in the browser. */
    public data class OpenBrowser(
        /** The address to open. */
        val url: String,
    ) : SignInEvent
}
