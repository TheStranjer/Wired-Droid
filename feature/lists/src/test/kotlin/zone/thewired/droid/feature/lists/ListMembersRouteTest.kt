package zone.thewired.droid.feature.lists

import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onNodeWithContentDescription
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
import zone.thewired.droid.core.protocol.session.Page
import zone.thewired.droid.core.testing.FakeAccountSession
import zone.thewired.droid.core.testing.SampleData
import zone.thewired.droid.feature.lists.ListsFixtures.ada
import zone.thewired.droid.feature.lists.ListsFixtures.bob
import zone.thewired.droid.feature.lists.ListsFixtures.carol
import kotlin.test.Test

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ListMembersRouteTest {
    @get:Rule
    val compose = WiredComposeRule()

    private val key = SampleData.accountKey()
    private val session = FakeAccountSession(key)

    private fun show() {
        session.lists.members = { _, _ -> Outcome.Success(Page(listOf(ada, bob), next = null, previous = null)) }
        session.lists.followedAccounts = { Outcome.Success(listOf(carol)) }
        session.lists.addMember = { _, _ -> Outcome.Success(Unit) }
        session.lists.removeMember = { _, _ -> Outcome.Success(Unit) }
        val viewModel =
            ListMembersViewModel(
                account = key.storageKey,
                listId = "7",
                sessions = SessionProvider { session },
                log = compose.log,
            )
        compose.setContent {
            WiredTheme {
                ListMembersRoute(
                    account = key.storageKey,
                    listId = "7",
                    title = "friends",
                    onBack = {},
                    onOpenProfile = {},
                    viewModelFactory = viewModelFactory { initializer { viewModel } },
                )
            }
        }
        compose.waitUntilAtLeastOneExists(hasText("Ada"), timeoutMillis = WAIT_MILLIS)
    }

    private fun loads(): Int = session.lists.calls.count { call -> call == "members 7 null" }

    @Test
    fun `loads the members`() {
        show()
        compose.waitUntilAtLeastOneExists(hasText("Bob"), timeoutMillis = WAIT_MILLIS)
    }

    @Test
    fun `adds a suggestion and loads the members again`() {
        show()
        compose.onNode(hasSetTextAction()).performTextInput("car")
        compose.onNodeWithContentDescription("search").performClick()
        compose.waitUntilAtLeastOneExists(hasContentDescription("add"), timeoutMillis = WAIT_MILLIS)
        compose.onNodeWithContentDescription("add").performClick()
        compose.waitUntil(timeoutMillis = WAIT_MILLIS) { "add 7 3" in session.lists.calls }
        compose.waitUntil(timeoutMillis = WAIT_MILLIS) { loads() == 2 }
    }

    @Test
    fun `removes a member`() {
        show()
        compose.onAllNodesWithContentDescription("remove")[0].performClick()
        compose.waitUntil(timeoutMillis = WAIT_MILLIS) { "remove 7 1" in session.lists.calls }
    }
}

/** How long a test lets the view model and the pager do their work before it gives up. */
private const val WAIT_MILLIS = 10_000L
