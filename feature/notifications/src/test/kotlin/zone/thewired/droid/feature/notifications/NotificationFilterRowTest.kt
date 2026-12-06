package zone.thewired.droid.feature.notifications

import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.annotation.GraphicsMode
import zone.thewired.droid.core.composetesting.WiredComposeRule
import zone.thewired.droid.core.designsystem.theme.ThemeName
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import kotlin.test.Test
import kotlin.test.assertEquals

private val LABELS =
    mapOf(
        NotificationFilter.All to "all",
        NotificationFilter.Mentions to "mentions",
        NotificationFilter.Boosts to "boosts",
        NotificationFilter.Favourites to "favourites",
        NotificationFilter.Follows to "follows",
        NotificationFilter.Polls to "polls",
        NotificationFilter.Reactions to "reactions",
    )

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class NotificationFilterRowTest {
    @get:Rule
    val compose = WiredComposeRule()

    private val picked = mutableListOf<NotificationFilter>()

    private fun show(selected: NotificationFilter) {
        compose.setContent {
            WiredTheme(ThemeName.Wired) {
                NotificationFilterRow(
                    filters = FilterChoices(NotificationFilter.entries),
                    selected = selected,
                    onSelect = { picked += it },
                )
            }
        }
    }

    @Test
    fun `shows every filter as a glyph with the chosen one lit`() {
        show(NotificationFilter.Follows)
        LABELS.forEach { (filter, label) ->
            val node = compose.onNodeWithContentDescription(label)
            node.assertExists()
            node.assert(hasClickAction())
            if (filter == NotificationFilter.Follows) node.assertIsSelected() else node.assertIsNotSelected()
        }
        compose.onNodeWithText("[all]").assertDoesNotExist()
    }

    @Test
    fun `tapping a glyph picks its filter`() {
        show(NotificationFilter.All)
        NotificationFilter.entries.forEach { filter ->
            compose.onNodeWithContentDescription(LABELS.getValue(filter)).performClick()
        }
        assertEquals<List<NotificationFilter>>(NotificationFilter.entries, picked)
    }
}
