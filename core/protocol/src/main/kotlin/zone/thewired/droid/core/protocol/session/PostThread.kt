package zone.thewired.droid.core.protocol.session

import zone.thewired.droid.core.model.Post

/**
 * A post with the conversation around it.
 */
public data class PostThread(
    /** The posts it answers, oldest first. */
    val ancestors: List<Post>,
    /** The post the thread was asked for. */
    val focus: Post,
    /** The posts that answer it, in reading order. */
    val descendants: List<Post>,
)
