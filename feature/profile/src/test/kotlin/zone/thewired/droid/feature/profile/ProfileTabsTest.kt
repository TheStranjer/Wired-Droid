package zone.thewired.droid.feature.profile

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.onNodeWithContentDescription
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
import zone.thewired.droid.core.protocol.session.AccountPostsFilter
import kotlin.test.Test
import kotlin.test.assertEquals

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h900dp")
class ProfileTabsTest {
    @get:Rule
    val compose = WiredComposeRule()

    private val picked = mutableListOf<AccountPostsFilter>()

    private fun show(
        selected: AccountPostsFilter = AccountPostsFilter.Posts,
        theme: ThemeName = ThemeName.Wired,
    ) {
        compose.setContent {
            WiredTheme(theme) {
                Box(Modifier.background(WiredTheme.colors.background)) {
                    ProfileTabs(selected = selected, onSelect = { picked += it })
                }
            }
        }
    }

    private fun capture(theme: ThemeName) {
        show(theme = theme)
        compose.onRoot().captureRoboImage()
    }

    @Test
    fun `shows four tabs and marks the selected one`() {
        show(selected = AccountPostsFilter.WithReplies)
        compose.onNodeWithContentDescription("replies").assertIsDisplayed().assertIsSelected()
        compose.onNodeWithContentDescription("posts").assertIsDisplayed().assertIsNotSelected()
        compose.onNodeWithContentDescription("media").assertIsDisplayed().assertIsNotSelected()
        compose.onNodeWithContentDescription("pinned").assertIsDisplayed().assertIsNotSelected()
    }

    @Test
    fun `clicking a tab reports its filter`() {
        show()
        compose.onNodeWithContentDescription("media").performClick()
        assertEquals(listOf(AccountPostsFilter.Media), picked)
    }

    @Test
    fun `draws the tabs in the wired theme`() = capture(ThemeName.Wired)

    @Test
    fun `draws the tabs in the lain theme`() = capture(ThemeName.Lain)

    @Test
    fun `draws the tabs in the bnet theme`() = capture(ThemeName.Bnet)
}
