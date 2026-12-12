package zone.thewired.droid.core.designsystem.component

import androidx.compose.ui.test.onRoot
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.annotation.GraphicsMode
import zone.thewired.droid.core.composetesting.WiredComposeRule
import kotlin.test.Test

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class TextScaleReadoutScreenshotTest {
    @get:Rule
    val compose = WiredComposeRule()

    @Test
    fun `draws the readout in every theme`() {
        compose.setContent { EveryTheme { TextScaleReadout(scale = 1.2f) } }
        compose.onRoot().captureRoboImage()
    }
}
