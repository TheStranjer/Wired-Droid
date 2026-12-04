package zone.thewired.droid.feature.notifications

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onNodeWithText
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.annotation.GraphicsMode
import zone.thewired.droid.core.composetesting.WiredComposeRule
import zone.thewired.droid.core.designsystem.theme.ThemeName
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import zone.thewired.droid.core.model.FilterAction
import zone.thewired.droid.core.model.FilterContext
import zone.thewired.droid.core.model.NotificationType
import zone.thewired.droid.core.model.PostFilter
import kotlin.test.Test

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class NotificationRowTest {
    @get:Rule
    val compose = WiredComposeRule()

    /** Shows the row of a notification of [type] whose post the reader's [filters] matched. */
    private fun show(
        type: NotificationType,
        vararg filters: PostFilter,
    ) {
        val post = NotificationFixtures.post().copy(filters = filters.toList())
        compose.setContent {
            WiredTheme(ThemeName.Wired) {
                NotificationRow(
                    notification = NotificationFixtures.notification(type, post = post),
                    now = NotificationFixtures.now,
                    onAction = { _, _ -> },
                    onOpenAccount = {},
                )
            }
        }
    }

    @Test
    fun `collapses a mention a filter matches`() {
        show(NotificationType.Mention, WARNING_FILTER)
        compose.onNodeWithText("filtered: spoilers").assertIsDisplayed()
        compose.onNodeWithText("Hello notification 1").assertDoesNotExist()
    }

    @Test
    fun `hides a notification a hiding filter matches`() {
        show(NotificationType.Mention, HIDING_FILTER)
        compose.onNodeWithText("Iwakura mentioned you").assertDoesNotExist()
        compose.onNodeWithText("Hello notification 1").assertDoesNotExist()
    }

    @Test
    fun `hides a favourite of a filtered post too`() {
        show(NotificationType.Favourite, HIDING_FILTER)
        compose.onNodeWithText("Iwakura favourited").assertDoesNotExist()
        compose.onNodeWithText("Hello notification 1").assertDoesNotExist()
    }

    @Test
    fun `shows a notification without filters as before`() {
        show(NotificationType.Mention)
        compose.onNodeWithText("Iwakura mentioned you").assertIsDisplayed()
        compose.onNodeWithText("Hello notification 1").assertIsDisplayed()
        compose.onNodeWithText("filtered: spoilers").assertDoesNotExist()
    }
}

/** A filter of the reader's that collapses the posts it matches. */
private val WARNING_FILTER =
    PostFilter(
        id = "f1",
        title = "spoilers",
        action = FilterAction.Warn,
        contexts = setOf(FilterContext.Thread, FilterContext.Notifications),
    )

/** A filter of the reader's that hides the posts it matches. */
private val HIDING_FILTER =
    PostFilter(
        id = "f2",
        title = "politics",
        action = FilterAction.Hide,
        contexts = setOf(FilterContext.Thread, FilterContext.Notifications),
    )
