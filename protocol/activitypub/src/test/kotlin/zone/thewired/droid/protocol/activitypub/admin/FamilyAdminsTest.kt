package zone.thewired.droid.protocol.activitypub.admin

import kotlinx.coroutines.test.runTest
import zone.thewired.droid.core.protocol.admin.StaffRole
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.testing.Fixtures
import zone.thewired.droid.protocol.activitypub.BackendFamily
import zone.thewired.droid.protocol.activitypub.admin.mastodon.MastodonAdmin
import zone.thewired.droid.protocol.activitypub.admin.pleroma.PleromaAdmin
import zone.thewired.droid.protocol.activitypub.admin.wired.WiredAdmin
import zone.thewired.droid.protocol.activitypub.session.MockServer.MockAnswer
import zone.thewired.droid.protocol.activitypub.session.MockServer.MockApi
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

class FamilyAdminsTest {
    @Test
    fun `each family gets its admin api`() {
        val api = MockApi(emptyMap()).client

        assertIs<WiredAdmin>(familyAdminFor(BackendFamily.Wired, api))
        assertIs<PleromaAdmin>(familyAdminFor(BackendFamily.Pleroma, api))
        assertIs<PleromaAdmin>(familyAdminFor(BackendFamily.Akkoma, api))
        assertIs<MastodonAdmin>(familyAdminFor(BackendFamily.Mastodon, api))
    }

    @Test
    fun `wired answers as the pleroma dialect does`() =
        runTest {
            val answer = MockAnswer(Fixtures.read("api/admin/own-pleroma-admin.json"))
            val mock = MockApi(mapOf(VERIFY_CREDENTIALS_PATH to answer))

            assertEquals(Outcome.Success(StaffRole.ALL), WiredAdmin(PleromaAdmin(mock.client)).role())
        }
}
