package zone.thewired.droid.core.designsystem.component

import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.runner.RunWith
import zone.thewired.droid.core.composetesting.WiredComposeRule
import kotlin.test.Test
import kotlin.test.assertEquals

@RunWith(AndroidJUnit4::class)
class TextScaleFrameTest {
    @get:Rule
    val compose = WiredComposeRule()

    @Test
    fun `multiplies the font scale and keeps the density`() {
        var outer: Density? = null
        var inner: Density? = null
        compose.setContent {
            outer = LocalDensity.current
            TextScaleFrame(scale = 1.5f) { inner = LocalDensity.current }
        }
        compose.waitForIdle()
        val around = checkNotNull(outer)
        val within = checkNotNull(inner)
        assertEquals(around.fontScale * 1.5f, within.fontScale)
        assertEquals(around.density, within.density)
    }
}
