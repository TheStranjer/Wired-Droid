package zone.thewired.droid.feature.thread

import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeDown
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
import zone.thewired.droid.core.model.Author
import zone.thewired.droid.core.model.EngagementKind
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.Page
import zone.thewired.droid.core.testing.FakeAccountSession
import zone.thewired.droid.core.testing.SampleData
import kotlin.test.Test
import kotlin.test.assertEquals

@RunWith(AndroidJUnit4::class)
@Config(qualifiers = "w360dp-h1200dp")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class EngagementRouteTest {
    @get:Rule
    val compose = WiredComposeRule()

    private val key = SampleData.accountKey()
    private val session = FakeAccountSession(account = key)
    private val opened = mutableListOf<String>()

    private fun account(
        id: String,
        name: String,
    ): Author = SampleData.author(id).copy(displayName = name, avatarUrl = null, emojis = emptyList())

    @Test
    fun `fetches the accounts again when pulled down`() {
        session.interactions.favouritedBy = { _, _ ->
            Outcome.Success(Page(items = listOf(account(id = "1", name = "Alice")), next = null, previous = null))
        }
        val viewModel =
            EngagementViewModel(
                account = key.storageKey,
                postId = "3",
                kind = EngagementKind.Favourites,
                sessions = SessionProvider { session },
                log = compose.log,
            )
        compose.setContent {
            WiredTheme {
                EngagementRoute(
                    account = key.storageKey,
                    postId = "3",
                    kind = EngagementKind.Favourites,
                    onOpenProfile = { opened += it },
                    onBack = {},
                    viewModelFactory = viewModelFactory { initializer { viewModel } },
                )
            }
        }
        compose.waitUntilAtLeastOneExists(hasText("Alice"), timeoutMillis = WAIT_MILLIS)
        compose.onRoot().performTouchInput { swipeDown(startY = top + PULL_START, endY = bottom) }
        compose.waitUntil(timeoutMillis = WAIT_MILLIS) { session.interactions.calls.size == 2 }
        assertEquals(listOf("favouritedBy 3 null", "favouritedBy 3 null"), session.interactions.calls)
    }

    @Test
    fun `shows the accounts and opens the profile of the one tapped`() {
        val accounts = listOf(account(id = "1", name = "Alice"), account(id = "2", name = "Bob"))
        session.interactions.favouritedBy = { _, _ ->
            Outcome.Success(Page(items = accounts, next = null, previous = null))
        }
        val viewModel =
            EngagementViewModel(
                account = key.storageKey,
                postId = "3",
                kind = EngagementKind.Favourites,
                sessions = SessionProvider { session },
                log = compose.log,
            )
        compose.setContent {
            WiredTheme {
                EngagementRoute(
                    account = key.storageKey,
                    postId = "3",
                    kind = EngagementKind.Favourites,
                    onOpenProfile = { opened += it },
                    onBack = {},
                    viewModelFactory = viewModelFactory { initializer { viewModel } },
                )
            }
        }
        compose.waitUntilAtLeastOneExists(hasText("Alice"), timeoutMillis = WAIT_MILLIS)
        compose.onNodeWithText("Bob").performClick()
        assertEquals(listOf("2"), opened)
        assertEquals(listOf("favouritedBy 3 null"), session.interactions.calls)
    }
}

/** How long a test lets the view model do its work on its own threads before it gives up. */
private const val WAIT_MILLIS = 10_000L

/** How far below the top of the screen a pull starts, in pixels, to be clear of the heading. */
private const val PULL_START = 100f
