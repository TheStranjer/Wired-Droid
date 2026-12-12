package zone.thewired.droid.protocol.activitypub.admin

import io.ktor.http.HttpMethod
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import zone.thewired.droid.core.model.Visibility
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.testing.FailureDiagnostics
import zone.thewired.droid.core.testing.Fixtures
import zone.thewired.droid.protocol.activitypub.BackendFamily
import zone.thewired.droid.protocol.activitypub.session.MockServer.MockAnswer
import zone.thewired.droid.protocol.activitypub.session.MockServer.MockApi
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

/** The path of the moderated post on the server. */
private const val STATUS = "/api/v1/pleroma/admin/statuses/50"

class ActivityPubAdminPostsTest {
    /** Prints the breadcrumbs when a test fails. */
    @get:Rule
    val diagnostics = FailureDiagnostics()

    /** A server holding one post. */
    private val mock = MockApi(mapOf(STATUS to MockAnswer(Fixtures.read("api/admin/status-moderated.json"))))

    /** The session's post moderation, on a server of the Pleroma family. */
    private val posts =
        ActivityPubAdmin(
            AdminFamilies(
                lookup = { Outcome.Success(BackendFamily.Pleroma) },
                build = { family -> familyAdminFor(family, mock.client, "example.social") },
                log = diagnostics.log,
            ),
        ).posts

    /** The method and path of every request so far. */
    private fun requests() = mock.requests.map { it.method to it.url.encodedPath }

    @Test
    fun `marking sensitive goes to the server`() =
        runTest {
            assertIs<Outcome.Success<*>>(posts.setSensitive("50", true))
            assertEquals(listOf(HttpMethod.Put to STATUS), requests())
        }

    @Test
    fun `changing the visibility goes to the server`() =
        runTest {
            assertIs<Outcome.Success<*>>(posts.setVisibility("50", Visibility.Unlisted))
            assertEquals(listOf(HttpMethod.Put to STATUS), requests())
        }

    @Test
    fun `deleting goes to the server`() =
        runTest {
            assertIs<Outcome.Success<*>>(posts.delete("50"))
            assertEquals(listOf(HttpMethod.Delete to STATUS), requests())
        }
}
