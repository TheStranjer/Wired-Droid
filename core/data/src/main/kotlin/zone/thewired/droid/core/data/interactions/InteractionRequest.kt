package zone.thewired.droid.core.data.interactions

import zone.thewired.droid.core.model.Post
import zone.thewired.droid.core.protocol.session.InteractionApi
import zone.thewired.droid.core.protocol.session.Outcome

/** One request that moves the server's copy of a post toward what the reader wants. */
internal sealed interface InteractionRequest {
    /** Favourite the post when [isOn], take the favourite back otherwise. */
    data class Favourite(
        /** Whether the reader wants it on. */
        val isOn: Boolean,
    ) : InteractionRequest

    /** Boost the post when [isOn], take the boost back otherwise. */
    data class Boost(
        /** Whether the reader wants it on. */
        val isOn: Boolean,
    ) : InteractionRequest

    /** Bookmark the post when [isOn], remove the bookmark otherwise. */
    data class Bookmark(
        /** Whether the reader wants it on. */
        val isOn: Boolean,
    ) : InteractionRequest

    /** React with [emoji] when [isOn], take the reaction back otherwise. */
    data class Reaction(
        /** The emoji of the reaction. */
        val emoji: String,
        /** Whether the reader wants it on. */
        val isOn: Boolean,
    ) : InteractionRequest
}

/**
 * The requests that turn [sent], the post as the requests so far asked for it, into this post as the reader
 * wants it now: favourite, boost and bookmark first, then one per emoji whose own reaction differs, in the
 * order the emoji first appear in this post's reactions and then in [sent]'s. Empty when nothing differs.
 */
internal fun Post.requestsSince(sent: Post): List<InteractionRequest> =
    buildList {
        if (isFavourited != sent.isFavourited) add(InteractionRequest.Favourite(isOn = isFavourited))
        if (isBoosted != sent.isBoosted) add(InteractionRequest.Boost(isOn = isBoosted))
        if (isBookmarked != sent.isBookmarked) add(InteractionRequest.Bookmark(isOn = isBookmarked))
        addAll(reactionRequestsSince(sent))
    }

/** One request per emoji whose own reaction differs between this post and [sent]. */
private fun Post.reactionRequestsSince(sent: Post): List<InteractionRequest> =
    (reactions + sent.reactions)
        .asSequence()
        .map { it.emoji }
        .distinct()
        .filter { reactions.hasMine(it) != sent.reactions.hasMine(it) }
        .map { InteractionRequest.Reaction(emoji = it, isOn = reactions.hasMine(it)) }
        .toList()

/** Sends [request] for the post [postId] and returns the post as the server answered. */
internal suspend fun InteractionApi.send(
    postId: String,
    request: InteractionRequest,
): Outcome<Post> =
    when (request) {
        is InteractionRequest.Favourite -> setFavourite(postId = postId, favourite = request.isOn)
        is InteractionRequest.Boost -> setBoost(postId = postId, boost = request.isOn)
        is InteractionRequest.Bookmark -> setBookmark(postId = postId, bookmark = request.isOn)
        is InteractionRequest.Reaction -> setReaction(postId = postId, emoji = request.emoji, react = request.isOn)
    }
