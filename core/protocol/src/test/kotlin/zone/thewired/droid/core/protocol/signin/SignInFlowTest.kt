package zone.thewired.droid.core.protocol.signin

import kotlinx.coroutines.test.runTest
import zone.thewired.droid.core.model.ServerAddress
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.SessionError
import kotlin.test.Test
import kotlin.test.assertEquals

class SignInFlowTest {
    /** What each start of [flow] asked for. */
    private val accesses = mutableListOf<SignInAccess>()

    /** A flow that implements only what every protocol must. */
    private val flow =
        object : SignInFlow {
            override suspend fun start(
                server: ServerAddress,
                redirectUri: String,
                access: SignInAccess,
            ): Outcome<SignInStart> {
                accesses += access
                return Outcome.Failure(SessionError.NotFound)
            }

            override suspend fun finish(
                state: SignInState,
                callbackUri: String,
            ): Outcome<SignedIn> = Outcome.Failure(SessionError.NotFound)
        }

    @Test
    fun `a sign-in started without saying what it needs asks for standard access`() =
        runTest {
            val outcome = flow.start(ServerAddress("x.test"), "app://oauth")

            assertEquals(Outcome.Failure(SessionError.NotFound), outcome)
            assertEquals(listOf(SignInAccess.Standard), accesses)
        }

    @Test
    fun `a flow without revocation says so`() =
        runTest {
            val outcome = flow.revoke(ServerAddress("x.test"), "t", null)

            assertEquals(Outcome.Failure(SessionError.Unsupported(null)), outcome)
        }
}
