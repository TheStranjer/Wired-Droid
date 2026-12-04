package zone.thewired.droid.core.data.signin

import kotlinx.coroutines.test.runTest
import zone.thewired.droid.core.data.TestDoubles.MemoryAccountRepository
import zone.thewired.droid.core.data.TestDoubles.RecordingTokenStore
import zone.thewired.droid.core.data.signin.SignInDoubles.MemoryPendingStore
import zone.thewired.droid.core.data.signin.SignInDoubles.ScriptedAdapter
import zone.thewired.droid.core.data.signin.SignInDoubles.ScriptedFlow
import zone.thewired.droid.core.protocol.ProtocolRegistry
import zone.thewired.droid.core.protocol.session.Outcome
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class SignInCoordinatorModuleTest {
    @Test
    fun `the module stores credentials in the token store`() =
        runTest {
            val flow =
                ScriptedFlow(finished = Outcome.Success(SignInDoubles.signedIn.copy(clientCredentials = "creds")))
            val tokens = RecordingTokenStore()
            val coordinator =
                SignInCoordinatorModule.signInCoordinator(
                    registry = ProtocolRegistry(setOf(ScriptedAdapter(signIn = flow))),
                    accounts = MemoryAccountRepository(),
                    pending = MemoryPendingStore(SignInDoubles.pending),
                    redirectUri = "app://oauth",
                    tokens = tokens,
                )
            assertTrue(coordinator.complete("app://oauth?code=c") is CompleteResult.Done)
            assertEquals("creds", tokens.loadClientCredentials(SignInDoubles.signedIn.account))
        }
}
