package zone.thewired.droid.feature.notifications

import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.annotation.GraphicsMode
import zone.thewired.droid.core.composetesting.WiredComposeRule
import zone.thewired.droid.core.designsystem.theme.ThemeName
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import kotlin.test.Test
import kotlin.test.assertEquals

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class NotificationFilterChipsTest {
    @get:Rule
    val compose = WiredComposeRule()

    private val picked = mutableListOf<NotificationFilter>()

    private fun show(selected: NotificationFilter) {
        compose.setContent {
            WiredTheme(ThemeName.Wired) {
                NotificationFilterChips(
                    filters = FilterChoices(NotificationFilter.entries),
                    selected = selected,
                    onSelect = { picked += it },
                )
            }
        }
    }

    @Test
    fun `shows every filter with the chosen one lit`() {
        show(NotificationFilter.Follows)
        listOf("all", "mentions", "boosts", "favourites", "follows", "polls", "reactions").forEach {
            compose.onNodeWithContentDescription(it).assertExists()
        }
        compose.onNodeWithContentDescription("follows").assertIsSelected()
        compose.onNodeWithContentDescription("all").assertIsNotSelected()
        compose.onRoot().captureRoboImage()
    }

    @Test
    fun `tapping a filter picks it`() {
        show(NotificationFilter.All)
        compose.onNodeWithContentDescription("mentions").performClick()
        assertEquals(listOf(NotificationFilter.Mentions), picked)
    }
}
