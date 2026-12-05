package zone.thewired.droid.core.designsystem.overlay

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.runner.RunWith
import zone.thewired.droid.core.composetesting.WiredComposeRule
import kotlin.test.Test
import kotlin.test.assertEquals

@RunWith(AndroidJUnit4::class)
class OpenOverlaysTest {
    @get:Rule
    val compose = WiredComposeRule()

    @Test
    fun `is open while any overlay is in the composition`() {
        var shown by mutableIntStateOf(0)
        compose.setContent { repeat(shown) { OverlayPresence() } }

        fun isOpenWith(count: Int): Boolean {
            shown = count
            compose.waitForIdle()
            return OpenOverlays.isAnyOpen
        }

        assertEquals(false, isOpenWith(0))
        assertEquals(true, isOpenWith(2))
        assertEquals(true, isOpenWith(1))
        assertEquals(false, isOpenWith(0))
    }
}
