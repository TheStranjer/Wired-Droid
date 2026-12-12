package zone.thewired.droid.core.testing.session

import kotlinx.coroutines.test.runTest
import zone.thewired.droid.core.protocol.admin.StaffRole
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.SessionError
import zone.thewired.droid.core.testing.FakeAccountSession
import zone.thewired.droid.core.testing.SampleData
import kotlin.test.Test
import kotlin.test.assertEquals

class FakeAdminApiTest {
    private val session = FakeAccountSession(SampleData.accountKey())

    @Test
    fun `the staff role is unsupported and recorded by default and a test can answer it`() =
        runTest {
            assertEquals(Outcome.Failure(SessionError.Unsupported(capability = null)), session.admin.role())
            assertEquals(listOf("role"), session.admin.calls)
            session.admin.role = { Outcome.Success(StaffRole.ALL) }

            assertEquals(Outcome.Success(StaffRole.ALL), session.admin.role())
        }
}
