package zone.thewired.droid.core.protocol.signin

import kotlinx.coroutines.test.runTest
import zone.thewired.droid.core.model.ServerAddress
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.SessionError
import kotlin.test.Test
import kotlin.test.assertEquals

class SignInFlowTest {
    /** A flow that implements only what every protocol must. */
    private val flow =
        object : SignInFlow {
            override suspend fun start(
                server: ServerAddress,
                redirectUri: String,
            ): Outcome<SignInStart> = Outcome.Failure(SessionError.NotFound)

            override suspend fun finish(
                state: SignInState,
                callbackUri: String,
            ): Outcome<SignedIn> = Outcome.Failure(SessionError.NotFound)
        }

    @Test
    fun `a flow without revocation says so`() =
        runTest {
            val outcome = flow.revoke(ServerAddress("x.test"), "t", null)

            assertEquals(Outcome.Failure(SessionError.Unsupported(null)), outcome)
        }
}
