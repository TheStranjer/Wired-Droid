package zone.thewired.droid.feature.settings.connected

import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.annotation.GraphicsMode
import zone.thewired.droid.core.composetesting.WiredComposeRule
import zone.thewired.droid.core.data.SessionProvider
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import zone.thewired.droid.core.protocol.Capabilities
import zone.thewired.droid.core.protocol.Capability
import zone.thewired.droid.core.protocol.session.ConnectedWeights
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.testing.FakeAccountSession
import zone.thewired.droid.core.testing.SampleData
import kotlin.test.Test
import kotlin.test.assertEquals

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ConnectedWeightsRouteTest {
    @get:Rule
    val compose = WiredComposeRule()

    private val key = SampleData.accountKey()
    private val session = FakeAccountSession(key, Capabilities(setOf(Capability.ConnectedTimeline)))
    private val factory =
        viewModelFactory {
            initializer {
                ConnectedWeightsViewModel(
                    account = key.storageKey,
                    sessions = SessionProvider { session },
                    log = compose.log,
                )
            }
        }

    @Test
    fun `shows the account's weights and goes back`() {
        session.discovery.connectedWeights = { Outcome.Success(ConnectedWeights(affinity = 1.5)) }
        var backs = 0
        compose.setContent {
            WiredTheme {
                ConnectedWeightsRoute(account = key.storageKey, onBack = { backs++ }, viewModelFactory = factory)
            }
        }
        compose.waitUntilAtLeastOneExists(hasText("×1.5"), timeoutMillis = WAIT_MILLIS)
        compose.onNodeWithContentDescription("back").performClick()
        assertEquals(1, backs)
    }
}

/** How long a test lets the view model do its work before it gives up. */
private const val WAIT_MILLIS = 10_000L
