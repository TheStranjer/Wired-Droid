package zone.thewired.droid.feature.admin.stats

import androidx.compose.ui.test.hasText
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.annotation.GraphicsMode
import zone.thewired.droid.core.composetesting.WiredComposeRule
import zone.thewired.droid.core.data.SessionProvider
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.testing.AdminSamples
import zone.thewired.droid.core.testing.FakeAccountSession
import zone.thewired.droid.core.testing.SampleData
import kotlin.test.Test

/** How long a test lets the view model do its work before it gives up. */
private const val WAIT_MILLIS = 10_000L

/** Tests the stats screen wired to its view model. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class StatsRouteTest {
    /** The Compose rule, which reports what was on screen when a test fails. */
    @get:Rule
    val compose = WiredComposeRule()

    /** The key of the test account. */
    private val key = SampleData.accountKey()

    /** The session of the test account. */
    private val session = FakeAccountSession(key)

    @Test
    fun `shows the server's numbers`() {
        session.admin.stats.stats = { _, _ -> Outcome.Success(AdminSamples.stats()) }
        val viewModel =
            StatsViewModel(
                account = key.storageKey,
                sessions = SessionProvider { session },
                clock = StatsFixtures.clock,
                log = compose.log,
            )
        compose.setContent {
            WiredTheme {
                StatsRoute(
                    account = key.storageKey,
                    handle = "@lain@wired.example",
                    onBack = {},
                    viewModelFactory = viewModelFactory { initializer { viewModel } },
                )
            }
        }
        compose.waitUntilAtLeastOneExists(hasText("active users"), timeoutMillis = WAIT_MILLIS)
    }
}
