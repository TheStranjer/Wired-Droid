package zone.thewired.droid.feature.notifications

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import kotlin.test.Test

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class NotificationFilterRowScreenshotTest {
    @get:Rule
    val compose = WiredComposeRule()

    @Test
    fun `draws the filter row in every theme`() {
        compose.setContent {
            Column {
                ThemeName.entries.forEach { theme ->
                    WiredTheme(theme) {
                        Box(Modifier.background(WiredTheme.colors.background)) {
                            NotificationFilterRow(
                                filters = FilterChoices(NotificationFilter.entries),
                                selected = NotificationFilter.Mentions,
                                onSelect = {},
                            )
                        }
                    }
                }
            }
        }
        compose.onRoot().captureRoboImage()
    }
}
