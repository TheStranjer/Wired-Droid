package zone.thewired.droid.core.testing.session

import zone.thewired.droid.core.model.Post
import zone.thewired.droid.core.protocol.session.InteractionApi
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.testing.session.FakeDefaults.UNSUPPORTED

/** An [InteractionApi] whose answers a test sets and whose calls it can read back. */
public class FakeInteractionApi : InteractionApi {
    /** Every call so far, e.g. `setFavourite 7 true`. */
    public val calls: MutableList<String> = mutableListOf()

    /** The answer to [setFavourite]. */
    public var setFavourite: suspend (String, Boolean) -> Outcome<Post> = { _, _ -> UNSUPPORTED }

    /** The answer to [setBoost]. */
    public var setBoost: suspend (String, Boolean) -> Outcome<Post> = { _, _ -> UNSUPPORTED }

    /** The answer to [setBookmark]. */
    public var setBookmark: suspend (String, Boolean) -> Outcome<Post> = { _, _ -> UNSUPPORTED }

    /** The answer to [setReaction]. */
    public var setReaction: suspend (String, String, Boolean) -> Outcome<Post> = { _, _, _ -> UNSUPPORTED }

    override suspend fun setFavourite(
        postId: String,
        favourite: Boolean,
    ): Outcome<Post> {
        calls += "setFavourite $postId $favourite"
        return setFavourite.invoke(postId, favourite)
    }

    override suspend fun setBoost(
        postId: String,
        boost: Boolean,
    ): Outcome<Post> {
        calls += "setBoost $postId $boost"
        return setBoost.invoke(postId, boost)
    }

    override suspend fun setBookmark(
        postId: String,
        bookmark: Boolean,
    ): Outcome<Post> {
        calls += "setBookmark $postId $bookmark"
        return setBookmark.invoke(postId, bookmark)
    }

    override suspend fun setReaction(
        postId: String,
        emoji: String,
        react: Boolean,
    ): Outcome<Post> {
        calls += "setReaction $postId $emoji $react"
        return setReaction.invoke(postId, emoji, react)
    }
}
