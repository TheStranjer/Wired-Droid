package zone.thewired.droid.feature.admin.config

import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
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
import zone.thewired.droid.core.protocol.admin.ConfigField
import zone.thewired.droid.core.protocol.admin.ConfigKind
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.testing.ConfigSamples
import zone.thewired.droid.core.testing.FakeAccountSession
import zone.thewired.droid.core.testing.SampleData
import kotlin.test.Test
import kotlin.test.assertEquals

/** How long a test lets the view model do its work before it gives up. */
private const val WAIT_MILLIS = 10_000L

/** What the screen says while there is no tab to show. */
private const val NOTHING = "nothing to configure here."

/** Tests the config screen wired to its view model. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h900dp")
class ConfigRouteTest {
    /** A field the server answers. */
    private enum class Field(
        override val kind: ConfigKind,
    ) : ConfigField {
        Name(ConfigKind.Text),
    }

    /** The Compose rule, which reports what was on screen when a test fails. */
    @get:Rule
    val compose = WiredComposeRule()

    /** The key of the test account. */
    private val key = SampleData.accountKey()

    /** The session of the test account. */
    private val session = FakeAccountSession(key)

    @Test
    fun `the route loads through its view model`() {
        session.admin.config.config = { Outcome.Success(ConfigSamples.snapshot(Field.entries)) }
        val viewModel =
            ConfigViewModel(
                account = key.storageKey,
                sessions = SessionProvider { session },
                log = compose.log,
            )
        var backs = 0
        compose.setContent {
            WiredTheme {
                ConfigRoute(
                    account = key.storageKey,
                    handle = "@lain@wired.example",
                    onBack = { backs++ },
                    viewModelFactory = viewModelFactory { initializer { viewModel } },
                )
            }
        }
        compose.waitUntilAtLeastOneExists(hasText(NOTHING), timeoutMillis = WAIT_MILLIS)
        compose.onNodeWithText(NOTHING).assertExists()
        assertEquals(
            "config",
            session.admin.config.calls
                .first(),
        )
        compose.onNodeWithContentDescription("back").performClick()
        assertEquals(1, backs)
    }
}
