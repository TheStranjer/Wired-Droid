package zone.thewired.droid.feature.profile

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
import kotlin.test.Test
import kotlin.test.assertEquals

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class FollowListRouteTest {
    @get:Rule
    val compose = WiredComposeRule()

    private val key = SampleData.accountKey()
    private val session = FakeAccountSession(account = key)
    private val opened = mutableListOf<String>()

    @Test
    fun `shows the accounts and opens a tapped one`() {
        val alice = SampleData.author("2").copy(displayName = "Alice", avatarUrl = null, emojis = emptyList())
        session.profiles.followers = { _, _ -> Outcome.Success(Page(listOf(alice), next = null, previous = null)) }
        val viewModel =
            FollowListViewModel(
                account = key.storageKey,
                accountId = "7",
                kind = FollowListKind.Followers,
                sessions = SessionProvider { session },
                log = compose.log,
            )
        compose.setContent {
            WiredTheme {
                FollowListRoute(
                    account = key.storageKey,
                    accountId = "7",
                    kind = FollowListKind.Followers,
                    onOpenProfile = { opened += it },
                    viewModelFactory = viewModelFactory { initializer { viewModel } },
                )
            }
        }
        compose.waitUntilAtLeastOneExists(hasText("Alice"), timeoutMillis = WAIT_MILLIS)
        compose.onNodeWithText("Alice").performClick()
        assertEquals(listOf("2"), opened)
        assertEquals(listOf("followers 7 null"), session.profiles.calls)
    }
}

/** How long a test waits for the accounts to show. */
private const val WAIT_MILLIS = 10_000L
