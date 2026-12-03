package zone.thewired.droid.core.protocol.session

import zone.thewired.droid.core.model.Author
import zone.thewired.droid.core.model.Post

/**
 * Reacting to posts and reading who did. Each call that changes a post returns it as it is afterwards.
 */
public interface InteractionApi {
    /** Favourites the post [postId] when [favourite] is true, removes the favourite otherwise. */
    public suspend fun setFavourite(
        postId: String,
        favourite: Boolean,
    ): Outcome<Post>

    /** Boosts the post [postId] when [boost] is true, removes the boost otherwise. */
    public suspend fun setBoost(
        postId: String,
        boost: Boolean,
    ): Outcome<Post>

    /** Bookmarks the post [postId] when [bookmark] is true, removes the bookmark otherwise. */
    public suspend fun setBookmark(
        postId: String,
        bookmark: Boolean,
    ): Outcome<Post>

    /** Reacts to the post [postId] with [emoji] when [react] is true, removes the reaction otherwise. */
    public suspend fun setReaction(
        postId: String,
        emoji: String,
        react: Boolean,
    ): Outcome<Post>

    /** One page of the accounts that favourited the post [postId], starting at [cursor] or at the newest. */
    public suspend fun favouritedBy(
        postId: String,
        cursor: Cursor?,
    ): Outcome<Page<Author>>

    /** One page of the accounts that boosted the post [postId], starting at [cursor] or at the newest. */
    public suspend fun boostedBy(
        postId: String,
        cursor: Cursor?,
    ): Outcome<Page<Author>>

    /** One page of the authors of the posts that quote the post [postId], starting at [cursor] or at the newest. */
    public suspend fun quotedBy(
        postId: String,
        cursor: Cursor?,
    ): Outcome<Page<Author>>

    /** Every emoji reaction on the post [postId] with the accounts behind it. */
    public suspend fun reactionAccounts(postId: String): Outcome<List<ReactionAccounts>>
}
