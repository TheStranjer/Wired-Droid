package zone.thewired.droid.core.protocol.admin

/** How the server's Connected ranking is doing, for admins. */
public data class ConnectedStatus(
    /** The instance mode as the server names it: `off`, `passive` or `crawl`. */
    val mode: String,
    /** The text model. */
    val text: EmbeddingStatus,
    /** The image model. */
    val image: EmbeddingStatus,
    /** The learned ranking, or null when the server does not report it. */
    val learning: LearningStatus?,
    /** Follows made from the Connected timeline in the last 30 days, or null when the server does not report them. */
    val followsFromConnected: Long?,
)
