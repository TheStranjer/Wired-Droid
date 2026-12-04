package zone.thewired.droid.core.protocol.session

import kotlinx.coroutines.test.runTest
import zone.thewired.droid.core.model.Author
import zone.thewired.droid.core.model.Post
import kotlin.test.Test
import kotlin.test.assertEquals

class InteractionApiTest {
    private val notFound = Outcome.Failure(SessionError.NotFound)

    /** An implementation of only what the interface makes it implement. */
    private val minimal =
        object : InteractionApi {
            override suspend fun setFavourite(
                postId: String,
                favourite: Boolean,
            ): Outcome<Post> = notFound

            override suspend fun setBoost(
                postId: String,
                boost: Boolean,
            ): Outcome<Post> = notFound

            override suspend fun setBookmark(
                postId: String,
                bookmark: Boolean,
            ): Outcome<Post> = notFound

            override suspend fun setReaction(
                postId: String,
                emoji: String,
                react: Boolean,
            ): Outcome<Post> = notFound

            override suspend fun favouritedBy(
                postId: String,
                cursor: Cursor?,
            ): Outcome<Page<Author>> = notFound

            override suspend fun boostedBy(
                postId: String,
                cursor: Cursor?,
            ): Outcome<Page<Author>> = notFound

            override suspend fun quotedBy(
                postId: String,
                cursor: Cursor?,
            ): Outcome<Page<Author>> = notFound

            override suspend fun reactionAccounts(postId: String): Outcome<List<ReactionAccounts>> = notFound
        }

    @Test
    fun `pinning is unsupported unless implemented`() =
        runTest {
            assertEquals(Outcome.Failure(SessionError.Unsupported(capability = null)), minimal.setPinned("1", true))
        }
}
