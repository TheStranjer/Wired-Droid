package zone.thewired.droid.feature.scrobble

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import zone.thewired.droid.core.composetesting.WiredComposeRule
import zone.thewired.droid.core.data.SessionProvider
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import zone.thewired.droid.core.protocol.Capability
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.SessionError
import zone.thewired.droid.core.testing.FakeAccountSession
import zone.thewired.droid.core.testing.SampleData
import zone.thewired.droid.core.trackinfo.TrackLookupChain
import zone.thewired.droid.feature.scrobble.ScrobbleTestDoubles.account
import kotlin.test.Test
import kotlin.test.assertEquals

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h900dp")
class ScrobbleRouteTest {
    @get:Rule
    val compose = WiredComposeRule()

    private val key = SampleData.accountKey()
    private val session = FakeAccountSession(account = key)
    private var finished = 0
    private var closes = 0

    private fun show() {
        session.scrobbles.scrobble = { Outcome.Success(SampleData.scrobble()) }
        val viewModel =
            ScrobbleViewModel(
                account = key.storageKey,
                link = null,
                sessions = SessionProvider { session },
                accounts =
                    ScrobbleTestDoubles.FakeAccountRepository(
                        listOf(account(features = setOf(Capability.Scrobbles))),
                    ),
                lookups = TrackLookupChain(lookups = emptySet(), log = compose.log),
                log = compose.log,
            )
        compose.setContent {
            WiredTheme {
                ScrobbleRoute(
                    account = key.storageKey,
                    link = null,
                    onFinish = { finished++ },
                    onClose = { closes++ },
                    accountHandle = "@me@example.social",
                    viewModelFactory = viewModelFactory { initializer { viewModel } },
                )
            }
        }
    }

    @Test
    fun `posts what was typed and finishes`() {
        show()
        compose.onNodeWithText("title").performTextInput("Duvet")
        compose.onNodeWithContentDescription("post").assertIsEnabled().performClick()
        compose.waitUntil(timeoutMillis = WAIT_MILLIS) { finished > 0 }
        assertEquals(1, finished)
        assertEquals(listOf("scrobble Duvet"), session.scrobbles.calls)
    }

    @Test
    fun `says so when posting fails`() {
        show()
        session.scrobbles.scrobble = { Outcome.Failure(SessionError.NotFound) }
        compose.onNodeWithText("title").performTextInput("Duvet")
        compose.onNodeWithContentDescription("post").performClick()
        compose.waitUntilAtLeastOneExists(hasText("that did not work"), timeoutMillis = WAIT_MILLIS)
        compose.onNodeWithText("Duvet").assertIsDisplayed()
        assertEquals(0, finished)
    }

    @Test
    fun `closes without posting`() {
        show()
        compose.onNodeWithContentDescription("back").performClick()
        assertEquals(1, closes)
        assertEquals(emptyList(), session.scrobbles.calls)
    }
}

/** How long a test lets the view model do its work on its own threads before it gives up. */
private const val WAIT_MILLIS = 10_000L
