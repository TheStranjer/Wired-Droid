package zone.thewired.droid.shell

import kotlinx.coroutines.test.runTest
import org.junit.Rule
import zone.thewired.droid.TestDoubles.account
import zone.thewired.droid.core.data.SessionProvider
import zone.thewired.droid.core.model.AccountKey
import zone.thewired.droid.core.protocol.Capabilities
import zone.thewired.droid.core.protocol.Capability
import zone.thewired.droid.core.protocol.admin.StaffRole
import zone.thewired.droid.core.protocol.session.AccountSession
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.SessionError
import zone.thewired.droid.core.testing.FailureDiagnostics
import zone.thewired.droid.core.testing.FakeAccountSession
import kotlin.test.Test
import kotlin.test.assertEquals

class AccountStaffRolesTest {
    /** Prints the breadcrumbs of a failing test. */
    @get:Rule
    val diagnostics = FailureDiagnostics()

    /** An account on a server with an admin capability. */
    private val staff = account().copy(capabilities = Capabilities(setOf(Capability.AdminReports)))

    /** The session of [staff]. */
    private val session = FakeAccountSession(staff.key)

    /** The accounts whose session was asked for. */
    private val asked = mutableListOf<AccountKey>()

    /** A loader whose session lookups answer [answer] and are recorded in [asked]. */
    private fun loader(answer: AccountSession? = session): AccountStaffRoles =
        AccountStaffRoles(
            sessions =
                SessionProvider { key ->
                    asked += key
                    answer
                },
            log = diagnostics.log,
        )

    @Test
    fun `an account without admin capabilities is not asked`() =
        runTest {
            assertEquals(StaffRole.NONE, loader().load(account()))
            assertEquals(emptyList(), asked)
        }

    @Test
    fun `loads the role of a staff account`() =
        runTest {
            session.admin.role = { Outcome.Success(StaffRole.ALL) }
            assertEquals(StaffRole.ALL, loader().load(staff))
            assertEquals(listOf("role"), session.admin.calls)
        }

    @Test
    fun `a failed call is no role`() =
        runTest {
            session.admin.role = { Outcome.Failure(SessionError.Forbidden) }
            assertEquals(StaffRole.NONE, loader().load(staff))
        }

    @Test
    fun `an account without a session is no role`() =
        runTest {
            assertEquals(StaffRole.NONE, loader(answer = null).load(staff))
        }
}
