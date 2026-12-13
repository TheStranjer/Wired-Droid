package zone.thewired.droid.core.data.timeline

import zone.thewired.droid.core.protocol.session.TimelineKind

/** A timeline the app can open an account on, with the word the settings document keeps for it. */
public enum class DefaultTimeline(
    /** The word in the `wired` settings document. */
    public val wireName: String,
    /** The timeline it opens. */
    public val kind: TimelineKind,
) {
    /** The posts of the accounts the reader follows. */
    Home("home", TimelineKind.Home),

    /** The public posts of the reader's own server. */
    Local("local", TimelineKind.Local),

    /** The public posts the reader's server knows of. */
    Federated("federated", TimelineKind.Federated),

    /** The server's ranked discovery timeline. */
    Connected("connected", TimelineKind.Connected),

    /** The posts trending on the reader's server. */
    Trending("trending", TimelineKind.Trending),
    ;

    /** Finds choices by their words. */
    public companion object {
        /** The choice [word] names, or null when it names none. */
        public fun fromWire(word: String?): DefaultTimeline? = entries.firstOrNull { it.wireName == word }
    }
}
