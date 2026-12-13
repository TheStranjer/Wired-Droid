package zone.thewired.droid.feature.admin.announcements

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.paging.compose.collectAsLazyPagingItems
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import zone.thewired.droid.core.composetesting.WiredComposeRule
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import zone.thewired.droid.core.protocol.admin.AdminAnnouncement
import zone.thewired.droid.core.protocol.session.SessionError
import java.time.ZoneId
import kotlin.test.Test
import kotlin.test.assertEquals

/** Tests what the announcements list shows and asks for. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h900dp")
class AnnouncementsScreenTest {
    /** The Compose rule, which reports what was on screen when a test fails. */
    @get:Rule
    val compose = WiredComposeRule()

    /** What the screen asked for, in order. */
    private val asked = mutableListOf<String>()

    /** Actions that record what they are asked. */
    private val actions =
        AnnouncementsActions(
            onBack = { asked += "back" },
            onEdit = { asked += "edit ${it ?: "new"}" },
            onDelete = { asked += "delete $it" },
            onDismissError = { asked += "dismiss error" },
        )

    /** Shows the list of [shown] as [state] holds it, with times in UTC. */
    private fun show(
        shown: List<AdminAnnouncement> = AnnouncementsFixtures.announcements,
        state: AnnouncementsUiState = AnnouncementsUiState(),
    ) {
        val data = AnnouncementsFixtures.loaded(shown)
        compose.setContent {
            val announcements = data.collectAsLazyPagingItems()
            WiredTheme {
                AnnouncementsScreen(
                    account = "@lain@wired.example",
                    state = state,
                    announcements = announcements,
                    actions = actions,
                    zone = ZoneId.of("UTC"),
                )
            }
        }
    }

    /** Presses the first row's delete button. */
    private fun askToDelete() {
        compose.onAllNodesWithText("[delete]").onFirst().performClick()
    }

    @Test
    fun `shows each announcement and when it shows`() {
        show()
        compose.onNodeWithText("> announcements").assertIsDisplayed()
        compose.onNodeWithText("Maintenance tonight").assertIsDisplayed()
        compose.onNodeWithText("from 2026-12-24 18:00").assertIsDisplayed()
        compose.onNodeWithText("Welcome").assertIsDisplayed()
        compose.onNodeWithText("2026-12-01 00:00 to 2026-12-31 00:00").assertIsDisplayed()
        compose.onAllNodesWithText("[all day]").assertCountEquals(1)
        compose.onNodeWithText("Rules").assertIsDisplayed()
        compose.onNodeWithText("shows until deleted").assertIsDisplayed()
        compose.onNodeWithText("Sale").assertIsDisplayed()
        compose.onNodeWithText("until 2027-01-01 00:00").assertIsDisplayed()
    }

    @Test
    fun `back leaves`() {
        show()
        compose.onNodeWithContentDescription("back").performClick()
        assertEquals(listOf("back"), asked)
    }

    @Test
    fun `new and edit open the editor`() {
        show()
        compose.onNodeWithText("[new announcement]").performClick()
        compose.onAllNodesWithText("[edit]").onFirst().performClick()
        assertEquals(listOf("edit new", "edit 1"), asked)
    }

    @Test
    fun `deleting asks first`() {
        show()
        askToDelete()
        compose.onNodeWithText("> delete this announcement?").assertIsDisplayed()
        compose.onNodeWithText("nobody sees it any more.").assertIsDisplayed()
        compose.onNodeWithText("[never mind]").performClick()
        compose.onNodeWithText("> delete this announcement?").assertDoesNotExist()
        assertEquals(emptyList<String>(), asked)
        askToDelete()
        compose.onNode(hasText("[delete]") and hasAnyAncestor(isDialog())).performClick()
        compose.onNodeWithText("> delete this announcement?").assertDoesNotExist()
        assertEquals(listOf("delete 1"), asked)
    }

    @Test
    fun `buttons wait while busy`() {
        show(shown = AnnouncementsFixtures.announcements.take(1), state = AnnouncementsUiState(isBusy = true))
        compose.onNodeWithText("[edit]").assertIsNotEnabled()
        compose.onNodeWithText("[delete]").assertIsNotEnabled()
    }

    @Test
    fun `an error shows until dismissed`() {
        show(state = AnnouncementsUiState(error = SessionError.Forbidden))
        compose.onNodeWithText("not allowed").assertIsDisplayed()
        compose.onNodeWithContentDescription("dismiss").performClick()
        assertEquals(listOf("dismiss error"), asked)
    }

    @Test
    fun `an empty list says so`() {
        show(shown = emptyList())
        compose.onNodeWithText("no announcements. the server is quiet.").assertIsDisplayed()
        compose.onNodeWithText("nothing here yet").assertDoesNotExist()
    }
}
