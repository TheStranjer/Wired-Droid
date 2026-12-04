package zone.thewired.droid.core.ui.post

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.onRoot
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.annotation.GraphicsMode
import zone.thewired.droid.core.composetesting.WiredComposeRule
import zone.thewired.droid.core.designsystem.theme.ThemeName
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import zone.thewired.droid.core.model.FilterAction
import zone.thewired.droid.core.model.FilterContext
import kotlin.test.Test

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class FilteredPostNoticeScreenshotTest {
    @get:Rule
    val compose = WiredComposeRule()

    private fun capture(theme: ThemeName) {
        compose.setContent {
            WiredTheme(theme) {
                Box(Modifier.background(WiredTheme.colors.background)) {
                    PostCard(
                        post = PostFixtures.post().copy(filters = listOf(PostFixtures.filter(FilterAction.Warn))),
                        now = PostFixtures.now,
                        onAction = {},
                        filterContext = FilterContext.Home,
                    )
                }
            }
        }
        compose.onRoot().captureRoboImage()
    }

    @Test
    fun `draws a collapsed filtered post in the wired theme`() = capture(ThemeName.Wired)

    @Test
    fun `draws a collapsed filtered post in the lain theme`() = capture(ThemeName.Lain)

    @Test
    fun `draws a collapsed filtered post in the bnet theme`() = capture(ThemeName.Bnet)
}
