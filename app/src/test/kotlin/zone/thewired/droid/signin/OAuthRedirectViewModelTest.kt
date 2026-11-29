package zone.thewired.droid.signin

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import zone.thewired.droid.core.data.signin.CompleteResult
import zone.thewired.droid.signin.SignInTestDoubles.RecordingFlow
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull

@OptIn(ExperimentalCoroutinesApi::class)
class OAuthRedirectViewModelTest {
    private val dispatcher = StandardTestDispatcher()
    private val flow = RecordingFlow()

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(dispatcher)
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `has no result before an address arrives`() =
        runTest(dispatcher) {
            assertNull(OAuthRedirectViewModel(SignInTestDoubles.coordinator(flow)).result.value)
        }

    @Test
    fun `completes the sign in with the address and exposes the result`() =
        runTest(dispatcher) {
            val viewModel = OAuthRedirectViewModel(SignInTestDoubles.coordinator(flow))
            viewModel.handle("app://oauth?code=c")
            runCurrent()
            assertEquals(listOf("app://oauth?code=c"), flow.finishedWith)
            assertIs<CompleteResult.Done>(viewModel.result.value)
        }

    @Test
    fun `completes only once however often it is told`() =
        runTest(dispatcher) {
            val viewModel = OAuthRedirectViewModel(SignInTestDoubles.coordinator(flow))
            viewModel.handle("app://oauth?code=first")
            viewModel.handle("app://oauth?code=second")
            runCurrent()
            assertEquals(listOf("app://oauth?code=first"), flow.finishedWith)
        }

    @Test
    fun `reports that nothing was pending`() =
        runTest(dispatcher) {
            val viewModel = OAuthRedirectViewModel(SignInTestDoubles.coordinator(flow, hasPending = false))
            viewModel.handle("app://oauth?code=c")
            runCurrent()
            assertEquals(CompleteResult.NothingPending, viewModel.result.value)
            assertEquals(emptyList(), flow.finishedWith)
        }
}
