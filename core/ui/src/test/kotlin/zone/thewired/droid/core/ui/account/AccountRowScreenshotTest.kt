package zone.thewired.droid.core.ui.account

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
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
import zone.thewired.droid.core.ui.post.PostFixtures
import kotlin.test.Test

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class AccountRowScreenshotTest {
    @get:Rule
    val compose = WiredComposeRule()

    // The emoji image does not load under Robolectric; the picture shows the space reserved for it.
    @Test
    fun `draws an account row in every theme`() {
        var theme by mutableStateOf(ThemeName.Wired)
        compose.setContent {
            WiredTheme(theme) {
                Box(Modifier.background(WiredTheme.colors.background)) {
                    AccountRow(account = PostFixtures.erin, onClick = {})
                }
            }
        }
        ThemeName.entries.forEach { next ->
            theme = next
            compose.waitForIdle()
            compose.onRoot().captureRoboImage("build/outputs/roborazzi/AccountRow_${next.name}.png")
        }
    }
}
