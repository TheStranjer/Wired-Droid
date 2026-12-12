package zone.thewired.droid.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.onRoot
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.annotation.GraphicsMode
import zone.thewired.droid.core.composetesting.WiredComposeRule
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import kotlin.test.Test

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class TextScaleFrameScreenshotTest {
    @get:Rule
    val compose = WiredComposeRule()

    @Test
    fun `draws text at three sizes`() {
        compose.setContent {
            WiredTheme {
                Column(Modifier.background(WiredTheme.colors.background)) {
                    listOf(0.75f, 1f, 2f).forEach { scale ->
                        TextScaleFrame(scale = scale) {
                            Text(
                                text = "text",
                                style = MaterialTheme.typography.bodyMedium,
                                color = WiredTheme.colors.foreground,
                            )
                        }
                    }
                }
            }
        }
        compose.onRoot().captureRoboImage()
    }
}
