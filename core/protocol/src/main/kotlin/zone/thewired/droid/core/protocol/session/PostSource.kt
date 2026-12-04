package zone.thewired.droid.core.protocol.session

/** A post as its author typed it, for editing. */
public data class PostSource(
    /** The text, before the server formatted it. */
    val text: String,
    /** The content warning; empty when there is none. */
    val spoilerText: String,
)
