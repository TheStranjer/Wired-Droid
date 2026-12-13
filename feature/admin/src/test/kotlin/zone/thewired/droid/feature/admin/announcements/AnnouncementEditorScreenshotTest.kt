package zone.thewired.droid.feature.admin.announcements

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.onRoot
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import zone.thewired.droid.core.composetesting.WiredComposeRule
import zone.thewired.droid.core.designsystem.theme.ThemeName
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import java.time.ZoneId
import kotlin.test.Test

/** Draws the announcement editor. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h900dp")
class AnnouncementEditorScreenshotTest {
    /** The Compose rule, which reports what was on screen when a test fails. */
    @get:Rule
    val compose = WiredComposeRule()

    /** The theme being drawn. */
    private var theme by mutableStateOf(ThemeName.Wired)

    /** Actions that do nothing. */
    private val actions =
        AnnouncementEditorActions(
            onBack = {},
            onRetry = {},
            onSetAllDay = {},
            onSave = {},
            onDismissError = {},
        )

    /** Shows a filled editor as [state] holds it, in the current theme, with times in UTC. */
    private fun show(state: AnnouncementEditorUiState) {
        val fields =
            AnnouncementEditorFields(
                text = TextFieldState("Maintenance tonight"),
                starts = TextFieldState("2026-12-24 18:00"),
                ends = TextFieldState("2026-12-25 18:00"),
            )
        compose.setContent {
            WiredTheme(theme) {
                AnnouncementEditorScreen(
                    account = "@lain@wired.example",
                    isEditing = true,
                    state = state,
                    fields = fields,
                    actions = actions,
                    zone = ZoneId.of("UTC"),
                )
            }
        }
    }

    @Test
    fun `draws the filled editor in every theme`() {
        show(AnnouncementEditorUiState(isAllDay = true))
        ThemeName.entries.forEach { next ->
            theme = next
            compose.waitForIdle()
            compose.onRoot().captureRoboImage("build/outputs/roborazzi/AnnouncementEditor_${next.name}.png")
        }
    }

    @Test
    fun `draws an unreadable time`() {
        show(AnnouncementEditorUiState(problem = AnnouncementProblem.UnreadableTime))
        compose.onRoot().captureRoboImage("build/outputs/roborazzi/AnnouncementEditor_UnreadableTime.png")
    }
}
