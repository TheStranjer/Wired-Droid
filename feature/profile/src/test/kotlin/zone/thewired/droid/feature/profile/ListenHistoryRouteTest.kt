package zone.thewired.droid.feature.profile

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.UriHandler
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithText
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
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.Page
import zone.thewired.droid.core.testing.FakeAccountSession
import zone.thewired.droid.core.testing.SampleData
import zone.thewired.droid.feature.profile.ProfileTestDoubles.FakeAppSettingsRepository
import kotlin.test.Test
import kotlin.test.assertEquals

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ListenHistoryRouteTest {
    @get:Rule
    val compose = WiredComposeRule()

    private val key = SampleData.accountKey()
    private val session = FakeAccountSession(account = key)
    private val opened = mutableListOf<String>()

    private fun show(isUriOpenable: Boolean = true) {
        val listen = SampleData.scrobble(title = "Duvet").copy(externalLink = LINK)
        session.scrobbles.scrobbles = { _, _ ->
            Outcome.Success(Page(listOf(listen), next = null, previous = null))
        }
        val factory =
            viewModelFactory {
                initializer {
                    ListenHistoryViewModel(
                        account = key.storageKey,
                        accountId = "7",
                        sessions = SessionProvider { session },
                        log = compose.log,
                        appSettings = FakeAppSettingsRepository(),
                    )
                }
            }
        val uriHandler =
            object : UriHandler {
                override fun openUri(uri: String) {
                    opened += uri
                    require(isUriOpenable) { "Nothing opens $uri" }
                }
            }
        compose.setContent {
            CompositionLocalProvider(LocalUriHandler provides uriHandler) {
                WiredTheme {
                    ListenHistoryRoute(
                        account = key.storageKey,
                        accountId = "7",
                        onBack = {},
                        viewModelFactory = factory,
                    )
                }
            }
        }
        compose.waitUntilAtLeastOneExists(hasText("♪ Duvet"), timeoutMillis = WAIT_MILLIS)
    }

    @Test
    fun `shows the listens of the account`() {
        show()
        compose.onNodeWithText("♪ Duvet").assertIsDisplayed()
        assertEquals(listOf("scrobbles 7 null"), session.scrobbles.calls)
    }

    @Test
    fun `opens a link through the uri handler`() {
        show()
        compose.onNodeWithText("♪ Duvet").performClick()
        assertEquals(listOf(LINK), opened)
    }

    @Test
    fun `ignores a link the system cannot open`() {
        show(isUriOpenable = false)
        compose.onNodeWithText("♪ Duvet").performClick()
        compose.waitForIdle()
        assertEquals(listOf(LINK), opened)
        compose.onNodeWithText("♪ Duvet").assertIsDisplayed()
    }
}

/** The address of what the listen played. */
private const val LINK = "https://music.example/duvet"

/** How long a test waits for the listens to show. */
private const val WAIT_MILLIS = 10_000L
