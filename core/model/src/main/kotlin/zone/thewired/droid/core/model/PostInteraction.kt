package zone.thewired.droid.core.model

/**
 * Whether the signed-in account has acted on this post in a way the server reports on the post: favourited,
 * boosted or bookmarked it, reacted to it, or voted in its poll. Replies and quotes are not reported on the post.
 */
public fun Post.hasViewerInteracted(): Boolean =
    isFavourited || isBoosted || isBookmarked || reactions.any { it.isMine } || poll?.hasVoted == true
