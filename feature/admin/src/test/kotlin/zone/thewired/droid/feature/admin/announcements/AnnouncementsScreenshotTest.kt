package zone.thewired.droid.feature.admin.announcements

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.paging.compose.collectAsLazyPagingItems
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
import zone.thewired.droid.core.protocol.admin.AdminAnnouncement
import java.time.ZoneId
import kotlin.test.Test

/** Draws the announcements list and its delete question. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h900dp")
class AnnouncementsScreenshotTest {
    /** The Compose rule, which reports what was on screen when a test fails. */
    @get:Rule
    val compose = WiredComposeRule()

    /** The theme being drawn. */
    private var theme by mutableStateOf(ThemeName.Wired)

    /** Actions that do nothing. */
    private val actions =
        AnnouncementsActions(
            onBack = {},
            onEdit = {},
            onDelete = {},
            onDismissError = {},
        )

    /** Shows the list of [shown] in the current theme, with times in UTC. */
    private fun show(shown: List<AdminAnnouncement>) {
        val data = AnnouncementsFixtures.loaded(shown)
        compose.setContent {
            val announcements = data.collectAsLazyPagingItems()
            WiredTheme(theme) {
                AnnouncementsScreen(
                    account = "@lain@wired.example",
                    state = AnnouncementsUiState(),
                    announcements = announcements,
                    actions = actions,
                    zone = ZoneId.of("UTC"),
                )
            }
        }
    }

    @Test
    fun `draws the announcements in every theme`() {
        show(AnnouncementsFixtures.announcements)
        ThemeName.entries.forEach { next ->
            theme = next
            compose.waitForIdle()
            compose.onRoot().captureRoboImage("build/outputs/roborazzi/Announcements_${next.name}.png")
        }
    }

    @Test
    fun `draws the empty announcements list`() {
        show(emptyList())
        compose.onRoot().captureRoboImage()
    }

    @OptIn(ExperimentalRoborazziApi::class)
    @Test
    fun `draws the delete question`() {
        show(AnnouncementsFixtures.announcements)
        compose.onAllNodesWithText("[delete]").onFirst().performClick()
        compose.onNodeWithText("> delete this announcement?").assertIsDisplayed()
        captureScreenRoboImage("build/outputs/roborazzi/Announcements_DeleteDialog.png")
    }
}
