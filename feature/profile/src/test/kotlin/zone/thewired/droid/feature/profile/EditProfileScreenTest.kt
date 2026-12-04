package zone.thewired.droid.feature.profile

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.annotation.GraphicsMode
import zone.thewired.droid.core.composetesting.WiredComposeRule
import zone.thewired.droid.core.designsystem.theme.ThemeName
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import zone.thewired.droid.core.protocol.session.SessionError
import kotlin.test.Test
import kotlin.test.assertEquals

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class EditProfileScreenTest {
    @get:Rule
    val compose = WiredComposeRule()

    private val events = mutableListOf<String>()

    private val fields =
        EditProfileFields(
            displayName = TextFieldState("Lain"),
            note = TextFieldState("Present day"),
            rows =
                listOf(
                    FieldRow(name = TextFieldState("Site"), value = TextFieldState("example.com")),
                    FieldRow(name = TextFieldState("Lang"), value = TextFieldState("Kotlin")),
                ),
        )

    private val actions =
        EditProfileActions(
            onAddField = { events += "add" },
            onRemoveField = { events += "remove $it" },
            onChangeAvatar = { events += "avatar" },
            onChangeHeader = { events += "header" },
            onSave = { events += "save" },
            onCancel = { events += "cancel" },
        )

    private fun show(state: EditProfileUiState = EditProfileUiState(isLoading = false)) {
        compose.setContent {
            WiredTheme {
                EditProfileScreen(state = state, fields = fields, actions = actions, accountHandle = ACCOUNT_HANDLE)
            }
        }
    }

    @Test
    fun `shows the active account and cancels with back`() {
        show()
        compose.onNodeWithText(ACCOUNT_HANDLE).assertIsDisplayed()
        compose.onNodeWithContentDescription("back").performClick()
        assertEquals(listOf("cancel"), events)
    }

    @Test
    fun `shows the name, the bio and both fields`() {
        show()
        compose.onNodeWithText("> edit profile").assertIsDisplayed()
        compose.onNodeWithText("Lain").assertIsDisplayed()
        compose.onNodeWithText("Present day").assertIsDisplayed()
        compose.onNodeWithText("Site").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("example.com").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Lang").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Kotlin").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `shows both images and both buttons`() {
        show(EditProfileUiState(isLoading = false, avatarPreview = IMAGE_URL, headerPreview = IMAGE_URL))
        compose.onNodeWithContentDescription("header image").assertIsDisplayed()
        compose.onNodeWithContentDescription("avatar").assertIsDisplayed()
        compose.onNodeWithContentDescription("change header").assertIsDisplayed()
        compose.onNodeWithContentDescription("change avatar").assertIsDisplayed()
    }

    @Test
    fun `shows both images without a picture to load`() {
        show()
        compose.onNodeWithContentDescription("header image").assertIsDisplayed()
        compose.onNodeWithContentDescription("avatar").assertIsDisplayed()
    }

    @Test
    fun `reports the image buttons`() {
        show()
        compose.onNodeWithContentDescription("change avatar").performScrollTo().performClick()
        compose.onNodeWithContentDescription("change header").performScrollTo().performClick()
        assertEquals(listOf("avatar", "header"), events)
    }

    @Test
    fun `typing in the bio changes the note`() {
        show()
        compose.onNode(hasSetTextAction() and hasText("bio")).performTextInput("!")
        assertEquals("Present day!", fields.note.text.toString())
    }

    @Test
    fun `typing in a field changes its row`() {
        show()
        compose.onNode(hasSetTextAction() and hasText("content") and hasText("Kotlin")).performTextInput("!")
        val typed = fields.rows[1].value.text
        assertEquals("Kotlin!", typed.toString())
    }

    @Test
    fun `reports each button`() {
        show()
        compose.onNodeWithContentDescription("add field").performScrollTo().performClick()
        compose.onAllNodesWithContentDescription("remove")[1].performScrollTo().performClick()
        compose.onNodeWithContentDescription("save").performScrollTo().performClick()
        compose.onNodeWithContentDescription("back").performScrollTo().performClick()
        assertEquals(listOf("add", "remove 1", "save", "cancel"), events)
    }

    @Test
    fun `cannot add a field when there is no room`() {
        show(EditProfileUiState(isLoading = false, hasRoomForField = false))
        compose.onNodeWithContentDescription("add field").assertIsNotEnabled()
    }

    @Test
    fun `cannot save while saving`() {
        show(EditProfileUiState(isLoading = false, isSaving = true))
        compose.onNodeWithContentDescription("saving…").assertIsNotEnabled()
        compose.onNodeWithContentDescription("save").assertDoesNotExist()
    }

    @Test
    fun `cannot save while loading`() {
        show(EditProfileUiState(isLoading = true))
        compose.onNodeWithContentDescription("save").assertIsNotEnabled()
    }

    @Test
    fun `can save once loaded`() {
        show()
        compose.onNodeWithContentDescription("save").assertIsEnabled()
    }

    @Test
    fun `says why saving failed`() {
        show(EditProfileUiState(isLoading = false, error = SessionError.NotFound))
        compose.onNode(hasText("couldn’t save: ", substring = true)).performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `draws the form in every theme`() {
        var theme by mutableStateOf(ThemeName.Wired)
        compose.setContent {
            WiredTheme(theme) {
                EditProfileScreen(
                    state = EditProfileUiState(isLoading = false, avatarPreview = IMAGE_URL, headerPreview = IMAGE_URL),
                    fields = fields,
                    actions = actions,
                    accountHandle = ACCOUNT_HANDLE,
                )
            }
        }
        ThemeName.entries.forEach { next ->
            theme = next
            compose.waitForIdle()
            compose.onRoot().captureRoboImage("build/outputs/roborazzi/EditProfileScreen_${next.name}.png")
        }
    }
}

/** An image address the tests show; nothing is fetched from it. */
private const val IMAGE_URL = "https://img.test/lain.png"

/** The active account's handle the header shows. */
private const val ACCOUNT_HANDLE = "@me@example.social"
