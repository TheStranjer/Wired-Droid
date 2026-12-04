package zone.thewired.droid.core.testing.session

import zone.thewired.droid.core.model.Author
import zone.thewired.droid.core.model.Post
import zone.thewired.droid.core.protocol.session.Cursor
import zone.thewired.droid.core.protocol.session.InteractionApi
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.Page
import zone.thewired.droid.core.protocol.session.ReactionAccounts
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

    /** The answer to [setPinned]. */
    public var setPinned: suspend (String, Boolean) -> Outcome<Post> = { _, _ -> UNSUPPORTED }

    /** The answer to [setReaction]. */
    public var setReaction: suspend (String, String, Boolean) -> Outcome<Post> = { _, _, _ -> UNSUPPORTED }

    /** The answer to [favouritedBy]. */
    public var favouritedBy: suspend (String, Cursor?) -> Outcome<Page<Author>> = { _, _ -> UNSUPPORTED }

    /** The answer to [boostedBy]. */
    public var boostedBy: suspend (String, Cursor?) -> Outcome<Page<Author>> = { _, _ -> UNSUPPORTED }

    /** The answer to [quotedBy]. */
    public var quotedBy: suspend (String, Cursor?) -> Outcome<Page<Author>> = { _, _ -> UNSUPPORTED }

    /** The answer to [reactionAccounts]. */
    public var reactionAccounts: suspend (String) -> Outcome<List<ReactionAccounts>> = { UNSUPPORTED }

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

    override suspend fun setPinned(
        postId: String,
        pin: Boolean,
    ): Outcome<Post> {
        calls += "setPinned $postId $pin"
        return setPinned.invoke(postId, pin)
    }

    override suspend fun setReaction(
        postId: String,
        emoji: String,
        react: Boolean,
    ): Outcome<Post> {
        calls += "setReaction $postId $emoji $react"
        return setReaction.invoke(postId, emoji, react)
    }

    override suspend fun favouritedBy(
        postId: String,
        cursor: Cursor?,
    ): Outcome<Page<Author>> {
        calls += "favouritedBy $postId ${FakeDefaults.label(cursor)}"
        return favouritedBy.invoke(postId, cursor)
    }

    override suspend fun boostedBy(
        postId: String,
        cursor: Cursor?,
    ): Outcome<Page<Author>> {
        calls += "boostedBy $postId ${FakeDefaults.label(cursor)}"
        return boostedBy.invoke(postId, cursor)
    }

    override suspend fun quotedBy(
        postId: String,
        cursor: Cursor?,
    ): Outcome<Page<Author>> {
        calls += "quotedBy $postId ${FakeDefaults.label(cursor)}"
        return quotedBy.invoke(postId, cursor)
    }

    override suspend fun reactionAccounts(postId: String): Outcome<List<ReactionAccounts>> {
        calls += "reactionAccounts $postId"
        return reactionAccounts.invoke(postId)
    }
}
