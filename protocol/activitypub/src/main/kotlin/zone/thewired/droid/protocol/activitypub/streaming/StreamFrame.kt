package zone.thewired.droid.protocol.activitypub.streaming

/** What the streaming connection hands out. */
internal sealed interface StreamFrame {
    /** A text frame from the server. */
    data class Text(
        /** The frame's text. */
        val text: String,
    ) : StreamFrame

    /** The connection was opened again after an earlier one of the same collection ended. */
    data object Reopened : StreamFrame
}
