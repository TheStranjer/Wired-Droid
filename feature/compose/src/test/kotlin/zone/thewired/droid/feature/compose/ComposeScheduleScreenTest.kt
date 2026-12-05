package zone.thewired.droid.feature.compose

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import zone.thewired.droid.core.composetesting.WiredComposeRule
import zone.thewired.droid.core.designsystem.theme.ThemeName
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import zone.thewired.droid.feature.compose.ComposeTestDoubles.now
import java.time.ZoneId
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Instant

/** The schedule button, its pickers and the line that shows a schedule. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h900dp")
class ComposeScheduleScreenTest {
    @get:Rule
    val compose = WiredComposeRule()

    private val picked = mutableListOf<Instant>()
    private var clears = 0

    private val actions =
        ComposeActions(
            fields = ComposeFields(text = TextFieldState(), spoiler = TextFieldState()),
            onToggleSpoiler = {},
            onToggleMarkdown = {},
            onSelectVisibility = {},
            onSelectLanguage = {},
            onToggleRecipient = {},
            onSend = {},
            onDismissSendFailure = {},
            onClose = {},
            media = ComposeTestDoubles.mediaActions(),
            poll = ComposeTestDoubles.pollActions(),
            schedule = ScheduleActions(onPick = { picked += it }, onClear = { clears++ }),
            reply = ComposeTestDoubles.replyActions(),
        )

    private fun show(state: ComposeUiState = ComposeUiState()) {
        actions.fields.text.setTextAndPlaceCursorAtEnd(state.text)
        compose.setContent {
            val snackbar = remember { SnackbarHostState() }
            WiredTheme(ThemeName.Wired) {
                Box(Modifier.background(WiredTheme.colors.background)) {
                    ComposeScreen(
                        state = state,
                        now = now,
                        actions = actions,
                        snackbar = snackbar,
                        zone = ZoneId.of("UTC"),
                    )
                }
            }
        }
    }

    @Test
    fun `shows the schedule with a clear button`() {
        show(ComposeUiState(text = "hi", scheduledAt = Instant.parse("2026-12-05T10:00:00Z")))
        compose.onNodeWithText("scheduled for 2026-12-05 10:00").assertIsDisplayed()
        compose.onNodeWithContentDescription("send later").assertIsDisplayed()
        compose.onRoot().captureRoboImage()
        compose.onNodeWithText("[clear]").performClick()
        assertEquals(1, clears)
    }

    @Test
    fun `picks the earliest time by default`() {
        show()
        compose.onNodeWithContentDescription("schedule").performClick()
        compose.onNodeWithContentDescription("next").performClick()
        compose.onNodeWithContentDescription("set").performClick()
        assertEquals(listOf(earliestSchedule(now)), picked)
        compose.onNodeWithContentDescription("set").assertDoesNotExist()
    }

    @Test
    fun `cancelling the date leaves no schedule`() {
        show()
        compose.onNodeWithContentDescription("schedule").performClick()
        compose.onNodeWithContentDescription("never mind").performClick()
        compose.onNodeWithContentDescription("next").assertDoesNotExist()
        assertEquals(emptyList(), picked)
    }

    @Test
    fun `cancelling the time leaves no schedule`() {
        show()
        compose.onNodeWithContentDescription("schedule").performClick()
        compose.onNodeWithContentDescription("next").performClick()
        compose.onNodeWithContentDescription("never mind").performClick()
        compose.onNodeWithContentDescription("set").assertDoesNotExist()
        assertEquals(emptyList(), picked)
    }

    @Test
    fun `an edit cannot be scheduled`() {
        show(ComposeUiState(isLoadingEdit = true))
        compose.onNodeWithContentDescription("schedule").assertDoesNotExist()
    }
}
