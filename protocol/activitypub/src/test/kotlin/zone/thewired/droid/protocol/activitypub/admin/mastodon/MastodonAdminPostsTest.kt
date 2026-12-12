package zone.thewired.droid.protocol.activitypub.admin.mastodon

import kotlinx.coroutines.test.runTest
import zone.thewired.droid.core.model.Visibility
import zone.thewired.droid.core.protocol.Capability
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.SessionError
import kotlin.test.Test
import kotlin.test.assertEquals

class MastodonAdminPostsTest {
    /** The refusal every call answers. */
    private val refused = Outcome.Failure(SessionError.Unsupported(Capability.AdminPosts))

    @Test
    fun `marking a post sensitive is unsupported`() =
        runTest {
            assertEquals(refused, MastodonAdminPosts.setSensitive("50", true))
        }

    @Test
    fun `changing a post's visibility is unsupported`() =
        runTest {
            assertEquals(refused, MastodonAdminPosts.setVisibility("50", Visibility.Unlisted))
        }

    @Test
    fun `deleting a post is unsupported`() =
        runTest {
            assertEquals(refused, MastodonAdminPosts.delete("50"))
        }
}
