package zone.thewired.droid.signin

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.Rule
import zone.thewired.droid.core.data.AccountAuthState
import zone.thewired.droid.core.data.signin.CompleteResult
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.SessionError
import zone.thewired.droid.core.protocol.signin.SignInFlow
import zone.thewired.droid.core.protocol.signin.SignInState
import zone.thewired.droid.core.protocol.signin.SignedIn
import zone.thewired.droid.core.testing.FailureDiagnostics
import zone.thewired.droid.signin.SignInTestDoubles.RecordingFlow
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull

@OptIn(ExperimentalCoroutinesApi::class)
class OAuthRedirectViewModelTest {
    @get:Rule
    val diagnostics = FailureDiagnostics()

    private val dispatcher = StandardTestDispatcher()
    private val flow = RecordingFlow()
    private val authState = AccountAuthState(diagnostics.log)

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(dispatcher)
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    /** A view model that signs in through [signIn] and reports to [authState]. */
    private fun viewModel(
        signIn: SignInFlow = flow,
        hasPending: Boolean = true,
    ) = OAuthRedirectViewModel(SignInTestDoubles.coordinator(signIn, hasPending), authState)

    @Test
    fun `has no result before an address arrives`() =
        runTest(dispatcher) {
            assertNull(viewModel().result.value)
        }

    @Test
    fun `completes the sign in with the address and exposes the result`() =
        runTest(dispatcher) {
            val viewModel = viewModel()
            viewModel.handle("app://oauth?code=c")
            runCurrent()
            assertEquals(listOf("app://oauth?code=c"), flow.finishedWith)
            assertIs<CompleteResult.Done>(viewModel.result.value)
        }

    @Test
    fun `completes only once however often it is told`() =
        runTest(dispatcher) {
            val viewModel = viewModel()
            viewModel.handle("app://oauth?code=first")
            viewModel.handle("app://oauth?code=second")
            runCurrent()
            assertEquals(listOf("app://oauth?code=first"), flow.finishedWith)
        }

    @Test
    fun `reports that nothing was pending`() =
        runTest(dispatcher) {
            val viewModel = viewModel(hasPending = false)
            viewModel.handle("app://oauth?code=c")
            runCurrent()
            assertEquals(CompleteResult.NothingPending, viewModel.result.value)
            assertEquals(emptyList(), flow.finishedWith)
        }

    @Test
    fun `a completed sign-in clears the account's flag`() =
        runTest(dispatcher) {
            authState.onUnauthorized(SignInTestDoubles.signedIn.account)
            val viewModel = viewModel()
            viewModel.handle("app://oauth?code=c")
            runCurrent()
            val done = assertIs<CompleteResult.Done>(viewModel.result.value)
            assertEquals(SignInTestDoubles.signedIn.account, done.account.key)
            assertEquals(emptySet(), authState.needsSignIn.value)
        }

    @Test
    fun `a failed sign-in keeps the flag`() =
        runTest(dispatcher) {
            val failing =
                object : SignInFlow by flow {
                    override suspend fun finish(
                        state: SignInState,
                        callbackUri: String,
                    ): Outcome<SignedIn> = Outcome.Failure(SessionError.Unauthorized)
                }
            authState.onUnauthorized(SignInTestDoubles.signedIn.account)
            val viewModel = viewModel(signIn = failing)
            viewModel.handle("app://oauth?code=c")
            runCurrent()
            assertIs<CompleteResult.Failed>(viewModel.result.value)
            assertEquals(setOf(SignInTestDoubles.signedIn.account), authState.needsSignIn.value)
        }
}
