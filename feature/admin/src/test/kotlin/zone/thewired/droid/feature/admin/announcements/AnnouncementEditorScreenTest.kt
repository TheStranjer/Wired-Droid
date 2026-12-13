package zone.thewired.droid.feature.admin.announcements

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import zone.thewired.droid.core.composetesting.WiredComposeRule
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import zone.thewired.droid.core.protocol.session.SessionError
import java.time.ZoneId
import kotlin.test.Test
import kotlin.test.assertEquals

/** Tests what the announcement editor shows and asks for. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h900dp")
class AnnouncementEditorScreenTest {
    /** The Compose rule, which reports what was on screen when a test fails. */
    @get:Rule
    val compose = WiredComposeRule()

    /** What the screen asked for, in order. */
    private val asked = mutableListOf<String>()

    /** What the screen is showing. */
    private var state by mutableStateOf(AnnouncementEditorUiState())

    /** Actions that record what they are asked. */
    private val actions =
        AnnouncementEditorActions(
            onBack = { asked += "back" },
            onRetry = { asked += "retry" },
            onSetAllDay = { asked += "all day $it" },
            onSave = { asked += "save" },
            onDismissError = { asked += "dismiss error" },
        )

    /** Shows the editor with empty fields, editing when [isEditing], with times in UTC. */
    private fun show(isEditing: Boolean = false) {
        val fields = AnnouncementEditorFields(TextFieldState(), TextFieldState(), TextFieldState())
        compose.setContent {
            WiredTheme {
                AnnouncementEditorScreen(
                    account = "@lain@wired.example",
                    isEditing = isEditing,
                    state = state,
                    fields = fields,
                    actions = actions,
                    zone = ZoneId.of("UTC"),
                )
            }
        }
    }

    @Test
    fun `a new announcement says so`() {
        show()
        compose.onNodeWithText("> new announcement").assertIsDisplayed()
        compose.onNodeWithText("times are in UTC.").assertIsDisplayed()
        compose.onNodeWithContentDescription("back").performClick()
        assertEquals(listOf("back"), asked)
    }

    @Test
    fun `an edited announcement says so`() {
        show(isEditing = true)
        compose.onNodeWithText("> edit announcement").assertIsDisplayed()
    }

    @Test
    fun `save and the all-day switch go to the view model`() {
        show()
        compose.onNodeWithText("all day: only the dates count").performClick()
        compose.onNodeWithText("[save]").performClick()
        assertEquals(listOf("all day true", "save"), asked)
    }

    @Test
    fun `each problem shows its message`() {
        show()
        val messages =
            mapOf(
                AnnouncementProblem.EmptyText to "write something first.",
                AnnouncementProblem.UnreadableTime to "a time must look like 2026-12-24 18:00.",
                AnnouncementProblem.EndsBeforeStart to "it must end after it starts.",
            )
        AnnouncementProblem.entries.forEach { problem ->
            state = AnnouncementEditorUiState(problem = problem)
            compose.onNodeWithText(messages.getValue(problem)).assertIsDisplayed()
        }
        compose.onNodeWithContentDescription("dismiss").performClick()
        assertEquals(listOf("dismiss error"), asked)
    }

    @Test
    fun `a failed load offers a retry`() {
        state = AnnouncementEditorUiState(error = SessionError.NotFound)
        show(isEditing = true)
        compose.onNodeWithText("not found").assertIsDisplayed()
        compose.onNodeWithText("[retry]").performClick()
        assertEquals(listOf("retry"), asked)
    }

    @Test
    fun `the retry goes once something is typed`() {
        state = AnnouncementEditorUiState(error = SessionError.NotFound)
        show(isEditing = true)
        compose.onNodeWithText("what everyone should know").performTextInput("Hello")
        compose.onNodeWithText("[retry]").assertDoesNotExist()
    }

    @Test
    fun `a failed save of a new announcement offers no retry`() {
        state = AnnouncementEditorUiState(error = SessionError.Forbidden)
        show()
        compose.onNodeWithText("not allowed").assertIsDisplayed()
        compose.onNodeWithText("[retry]").assertDoesNotExist()
    }

    @Test
    fun `save waits while busy or loading`() {
        show()
        compose.onNodeWithText("[save]").assertIsEnabled()
        state = AnnouncementEditorUiState(isBusy = true)
        compose.onNodeWithText("[save]").assertIsNotEnabled()
        state = AnnouncementEditorUiState(isLoading = true)
        compose.onNodeWithText("[save]").assertIsNotEnabled()
    }
}
