package zone.thewired.droid.feature.admin.relays

import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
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

/** Tests the relays screen wired to its view model. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class RelaysRouteTest {
    /** The Compose rule, which reports what was on screen when a test fails. */
    @get:Rule
    val compose = WiredComposeRule()

    /** The key of the test account. */
    private val key = SampleData.accountKey()

    /** The session of the test account. */
    private val session = FakeAccountSession(key)

    @Test
    fun `follows a typed relay`() {
        session.admin.relays.relays = { Outcome.Success(emptyList()) }
        session.admin.relays.follow = { Outcome.Success(AdminSamples.relay(isFollowedBack = false)) }
        val viewModel =
            RelaysViewModel(account = key.storageKey, sessions = SessionProvider { session }, log = compose.log)
        compose.setContent {
            WiredTheme {
                RelaysRoute(
                    account = key.storageKey,
                    handle = "@lain@wired.example",
                    onBack = {},
                    viewModelFactory = viewModelFactory { initializer { viewModel } },
                )
            }
        }
        compose.waitUntilAtLeastOneExists(hasText("this server follows no relays."), timeoutMillis = WAIT_MILLIS)
        compose.onNodeWithText("relay address, like https://relay.example/actor").performTextInput("relay.example")
        compose.onNodeWithText("[follow]").performClick()
        compose.waitUntilAtLeastOneExists(hasText("https://relay.example/actor"), timeoutMillis = WAIT_MILLIS)
        compose.waitUntil(timeoutMillis = WAIT_MILLIS) { "follow relay.example" in session.admin.relays.calls }
    }
}
