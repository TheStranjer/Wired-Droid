package zone.thewired.droid.feature.compose

import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.ExperimentalRoborazziApi
import com.github.takahirom.roborazzi.captureRoboImage
import com.github.takahirom.roborazzi.captureScreenRoboImage
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import zone.thewired.droid.core.composetesting.WiredComposeRule
import zone.thewired.droid.core.designsystem.theme.ThemeName
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import zone.thewired.droid.feature.compose.ComposeTestDoubles.now
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes

/** What the drafts list shows and what its buttons ask for. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h900dp")
class DraftsScreenTest {
    @get:Rule
    val compose = WiredComposeRule()

    private val calls = mutableListOf<String>()

    private val actions =
        DraftsActions(
            onResume = { calls += "resume $it" },
            onAskDelete = { calls += "delete $it" },
            onConfirmDelete = { calls += "confirm" },
            onCancelDelete = { calls += "cancel" },
            onBack = { calls += "back" },
        )

    private val three =
        DraftsUiState(
            drafts =
                listOf(
                    keptDraft("new", text = "a thought", savedAt = now - 5.minutes),
                    keptDraft("reply:7", text = " ", savedAt = now - 2.hours),
                    keptDraft("quote:q1", text = "about that", savedAt = now - 3.days),
                ),
            isLoading = false,
            accountHandle = "@me@example.com",
        )

    private fun show(state: DraftsUiState) {
        compose.setContent {
            WiredTheme(ThemeName.Wired) {
                DraftsScreen(state = state, now = now, actions = actions)
            }
        }
    }

    @Test
    fun `shows each draft with its kind, age and text`() {
        show(three)
        listOf("new post", "reply", "quote", "no text", "a thought", "about that", "5m", "2h", "3d").forEach {
            compose.onNodeWithText(it).assertIsDisplayed()
        }
        compose.onNodeWithText("> drafts").assertIsDisplayed()
        compose.onNodeWithText("@me@example.com").assertIsDisplayed()
        compose.onRoot().captureRoboImage()
    }

    @Test
    fun `resume and delete name the draft`() {
        show(three)
        compose.onAllNodesWithContentDescription("resume")[0].performClick()
        compose.onAllNodesWithContentDescription("delete")[1].performClick()
        assertEquals(listOf("resume new", "delete reply:7"), calls)
    }

    @Test
    fun `says when there are no drafts`() {
        show(DraftsUiState(isLoading = false))
        compose.onNodeWithText("no drafts. a post you leave in the composer waits here.").assertIsDisplayed()
        compose.onRoot().captureRoboImage()
    }

    @Test
    fun `shows progress while loading`() {
        show(DraftsUiState())
        compose.onNode(SemanticsMatcher.keyIsDefined(SemanticsProperties.ProgressBarRangeInfo)).assertIsDisplayed()
        compose.onNodeWithText("no drafts. a post you leave in the composer waits here.").assertDoesNotExist()
    }

    @OptIn(ExperimentalRoborazziApi::class)
    @Test
    fun `asks before deleting`() {
        show(three.copy(pendingDelete = "new"))
        compose.onNodeWithText("> delete this draft?").assertIsDisplayed()
        compose.onNodeWithText("it cannot be brought back.").assertIsDisplayed()
        captureScreenRoboImage()
        compose.onNode(hasContentDescription("delete") and hasAnyAncestor(isDialog())).performClick()
        compose.onNodeWithContentDescription("keep").performClick()
        assertEquals(listOf("confirm", "cancel"), calls)
    }

    @Test
    fun `back leaves`() {
        show(three)
        compose.onNodeWithContentDescription("back").performClick()
        assertEquals(listOf("back"), calls)
    }
}
