package zone.thewired.droid.feature.admin.users

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.paging.compose.collectAsLazyPagingItems
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.annotation.GraphicsMode
import zone.thewired.droid.core.composetesting.WiredComposeRule
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import zone.thewired.droid.core.protocol.admin.AdminUser
import zone.thewired.droid.core.protocol.admin.AdminUserOrigin
import zone.thewired.droid.core.protocol.admin.AdminUserQuery
import zone.thewired.droid.core.protocol.admin.AdminUserRole
import zone.thewired.droid.core.protocol.admin.AdminUserStatus
import zone.thewired.droid.core.testing.SampleData
import kotlin.test.Test
import kotlin.test.assertEquals

/** Tests what the users list shows and asks for. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class UsersScreenTest {
    /** The Compose rule, which reports what was on screen when a test fails. */
    @get:Rule
    val compose = WiredComposeRule()

    private val user = SampleData.adminUser("2")
    private val handle = "${user.author.handle}"
    private val opened = mutableListOf<String>()
    private val origins = mutableListOf<AdminUserOrigin>()
    private val statuses = mutableListOf<AdminUserStatus>()
    private val roles = mutableListOf<AdminUserRole>()
    private var searches = 0
    private var backs = 0

    private val actions =
        UsersActions(
            onBack = { backs++ },
            onSearch = { searches++ },
            onSelectOrigin = { origins += it },
            onSelectStatus = { statuses += it },
            onSelectRole = { roles += it },
            onOpen = { opened += it },
        )

    /** Shows the list of [shown], unfiltered. */
    private fun show(shown: List<AdminUser> = listOf(user)) {
        val data = UsersFixtures.loaded(shown)
        val searchText = TextFieldState()
        compose.setContent {
            val users = data.collectAsLazyPagingItems()
            WiredTheme {
                UsersScreen(
                    account = "@lain@wired.example",
                    query = AdminUserQuery(),
                    searchText = searchText,
                    users = users,
                    actions = actions,
                )
            }
        }
    }

    /** Scrolls to the filter button that reads [label] and taps it. */
    private fun tap(label: String) {
        compose.onNodeWithText(label).performScrollTo().performClick()
    }

    @Test
    fun `lists accounts with their badges`() {
        show(listOf(user.copy(isModerator = true, isApproved = false)))
        compose.onNodeWithText("> users").assertIsDisplayed()
        compose.onNodeWithText(handle).assertIsDisplayed()
        compose.onNodeWithText("[moderator]").assertIsDisplayed()
        // The filter button and the row's badge.
        compose.onAllNodesWithText("[pending]").assertCountEquals(2)
        compose.onNodeWithText("[admin]").assertDoesNotExist()
        compose.onNodeWithText("[limited]").assertDoesNotExist()
        compose.onNodeWithText("no accounts match.").assertDoesNotExist()
    }

    @Test
    fun `badges admins, deactivated and limited accounts`() {
        show(listOf(user.copy(isAdmin = true, isActive = false, isSilenced = true)))
        compose.onNodeWithText("[admin]").assertIsDisplayed()
        compose.onNodeWithText("[limited]").assertIsDisplayed()
        // The filter button and the row's badge.
        compose.onAllNodesWithText("[deactivated]").assertCountEquals(2)
    }

    @Test
    fun `tapping an account opens it`() {
        show()
        compose.onNodeWithText(handle).performClick()
        assertEquals(listOf("2"), opened)
    }

    @Test
    fun `searching runs the search`() {
        show()
        compose.onNodeWithText("[search]").performClick()
        assertEquals(1, searches)
    }

    @Test
    fun `the filters pick their choice`() {
        show(shown = emptyList())
        tap("[remote]")
        tap("[deactivated]")
        tap("[admins]")
        compose.onAllNodesWithText("[all]")[0].performScrollTo().performClick()
        assertEquals(listOf(AdminUserOrigin.Remote, AdminUserOrigin.Any), origins)
        assertEquals(listOf(AdminUserStatus.Deactivated), statuses)
        assertEquals(listOf(AdminUserRole.Admins), roles)
    }

    @Test
    fun `an empty list says so`() {
        show(shown = emptyList())
        compose.onNodeWithText("no accounts match.").assertIsDisplayed()
        compose.onNodeWithText("nothing here yet").assertDoesNotExist()
    }

    @Test
    fun `back leaves`() {
        show()
        compose.onNodeWithContentDescription("back").performClick()
        assertEquals(1, backs)
    }
}
