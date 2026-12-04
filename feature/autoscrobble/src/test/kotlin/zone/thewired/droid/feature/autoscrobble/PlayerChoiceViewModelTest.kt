package zone.thewired.droid.feature.autoscrobble

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.Rule
import zone.thewired.droid.core.testing.FailureDiagnostics
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

private const val SPOTIFY = "com.spotify.music"
private const val YOUTUBE = "com.google.android.youtube"
private const val NEWPIPE = "org.schabi.newpipe"

/** Which players the pick offers, and what each answer does. */
@OptIn(ExperimentalCoroutinesApi::class)
class PlayerChoiceViewModelTest {
    @get:Rule
    val diagnostics = FailureDiagnostics()

    private val dispatcher = StandardTestDispatcher()
    private val contest = AutoScrobbleTestDoubles.FakePlayerContest(listOf(SPOTIFY, YOUTUBE))
    private val names = mapOf(SPOTIFY to "Spotify", YOUTUBE to "YouTube", NEWPIPE to "NewPipe")
    private val offered =
        PlayerChoiceUiState(listOf(PlayerOption(SPOTIFY, "Spotify"), PlayerOption(YOUTUBE, "YouTube")))

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(dispatcher)
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    /** A view model whose state is collected, as the pop-up would. */
    private fun TestScope.subscribed(): PlayerChoiceViewModel {
        val viewModel =
            PlayerChoiceViewModel(contest = contest, labels = PlayerLabels(names::getValue), log = diagnostics.log)
        backgroundScope.launch { viewModel.state.collect {} }
        runCurrent()
        return viewModel
    }

    /** Sets who competes and lets the view model see it. */
    private fun TestScope.compete(vararg players: String) {
        contest.contested.value = players.toList()
        runCurrent()
    }

    /** Whether a breadcrumb reading [message] was written. */
    private fun isLogged(message: String): Boolean = diagnostics.log.entries.any { it.message == message }

    @Test
    fun `offers the contested players by name`() =
        runTest(dispatcher) {
            val viewModel = subscribed()

            assertEquals(offered, viewModel.state.value)
        }

    @Test
    fun `offers nothing without a contest`() =
        runTest(dispatcher) {
            contest.contested.value = emptyList()

            val viewModel = subscribed()

            assertEquals(PlayerChoiceUiState(), viewModel.state.value)
        }

    @Test
    fun `passes the pick on`() =
        runTest(dispatcher) {
            val viewModel = subscribed()

            viewModel.choose(YOUTUBE)

            assertEquals(listOf(YOUTUBE), contest.chosen)
            assertTrue(isLogged("chose $YOUTUBE"))
        }

    @Test
    fun `not now hides this contest only`() =
        runTest(dispatcher) {
            val viewModel = subscribed()

            viewModel.notNow()
            runCurrent()
            assertEquals(PlayerChoiceUiState(), viewModel.state.value)
            assertTrue(isLogged("not now"))

            compete(SPOTIFY, NEWPIPE)
            assertEquals(
                listOf(SPOTIFY, NEWPIPE),
                viewModel.state.value.options
                    .map { it.packageName },
            )

            compete()
            compete(SPOTIFY, YOUTUBE)
            assertEquals(PlayerChoiceUiState(), viewModel.state.value)
        }
}
